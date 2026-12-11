package com.wifikey.app.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wifikey.app.SupabaseConfig
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

@Serializable
data class Profile(
    val credits: Int = 0,
    val phone: String = "",
    @SerialName("last_claim") val lastClaim: String? = null,
)

@Serializable
data class Pkg(
    val id: String = "",
    val credits: Int = 0,
    val price: Double = 0.0,
    val active: Boolean = true,
)

@Serializable
data class Order(
    val id: String = "",
    val credits: Int = 0,
    val price: Double = 0.0,
    val status: String = "pending",
    val reference: String = "",
    val method: String = "Nagad",
    @SerialName("amount_sent") val amountSent: Double? = null,
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class WifiRequest(
    val id: String = "",
    val ssid: String = "",
    val bssid: String? = null,
    val security: String = "WPA2",
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String = "",
)

data class ClaimResult(val success: Boolean, val credits: Int = 0, val message: String = "")

@Serializable
internal data class JsonSettings(val key: String = "", val value: String = "")

private val Context.creditDataStore: DataStore<Preferences> by preferencesDataStore(name = "credit")

class CreditRepository(context: Context, private val auth: AuthRepository) {

    private val app = context.applicationContext
    private val client = OkHttpClient.Builder().build()
    private val jsonType = "application/json".toMediaType()
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val profileKey = stringPreferencesKey("profile_json")
    private val unlockedKey = stringPreferencesKey("unlocked_json")
    private val hiddenSsidsKey = stringPreferencesKey("hidden_ssids_json")
    private val hiddenAppsKey = stringPreferencesKey("hidden_apps_json")
    private val stealthModeKey = booleanPreferencesKey("stealth_mode")
    private val packagesKey = stringPreferencesKey("packages_json")
    private val pendingUnlocksKey = stringPreferencesKey("pending_unlocks_json")
    private val nagadCachedKey = stringPreferencesKey("gateway_nagad")
    private val bkashCachedKey = stringPreferencesKey("gateway_bkash")
    private val rocketCachedKey = stringPreferencesKey("gateway_rocket")

    /* ---------- profile (offline-first: cache, then refresh) ---------- */

    suspend fun cachedProfile(): Profile? {
        val raw = app.creditDataStore.data.first()[profileKey] ?: return null
        return try { json.decodeFromString<Profile>(raw) } catch (e: Exception) { null }
    }

    suspend fun refreshProfile(offlineOk: Boolean = true): Profile? {
        val token = auth.freshAccessToken() ?: return if (offlineOk) cachedProfile() else null
        val body = rest("/profiles?select=credits,phone,last_claim", token, "GET") ?: return cachedProfile()
        val list = try { json.decodeFromString<List<Profile>>(body) } catch (e: Exception) { emptyList() }
        val prof = list.firstOrNull() ?: return cachedProfile()
        app.creditDataStore.edit { it[profileKey] = json.encodeToString(prof) }
        return prof
    }

    suspend fun setPhone(phone: String) {
        val token = auth.freshAccessToken() ?: return
        rpc("/rpc/set_my_phone", token, JSONObject().put("p_phone", phone).toString())
    }

    suspend fun claimDaily(): ClaimResult {
        val token = auth.freshAccessToken()
            ?: return ClaimResult(false, message = "offline — connect to claim")
        val body = rpc("/rpc/claim_daily_credit", token, JSONObject().toString())
        return parseClaim(body)
    }

    /* ---------- packages (cached locally, buy still online) ---------- */

    suspend fun cachedPackages(): List<Pkg> {
        val raw = app.creditDataStore.data.first()[packagesKey] ?: return emptyList()
        return try { json.decodeFromString<List<Pkg>>(raw) } catch (e: Exception) { emptyList() }
    }

    suspend fun packages(): List<Pkg> {
        val token = auth.freshAccessToken() ?: return cachedPackages()
        val body = rest("/packages?select=id,credits,price,active&active=eq.true&order=price.asc", token, "GET")
            ?: return cachedPackages()
        val list = try { json.decodeFromString<List<Pkg>>(body) } catch (e: Exception) { emptyList() }
        if (list.isNotEmpty()) {
            app.creditDataStore.edit { it[packagesKey] = json.encodeToString(list) }
        }
        return list
    }

    /* ---------- gateway receiver numbers (cached for offline display) ---------- */

    suspend fun nagadNumber(): String = gatewayNumber("nagad_number", nagadCachedKey)
    suspend fun bkashNumber(): String = gatewayNumber("bkash_number", bkashCachedKey)
    suspend fun rocketNumber(): String = gatewayNumber("rocket_number", rocketCachedKey)

    private suspend fun gatewayNumber(settingKey: String, cacheKey: androidx.datastore.preferences.core.Preferences.Key<String>): String {
        val cached = app.creditDataStore.data.first()[cacheKey]
        val token = auth.freshAccessToken() ?: return cached ?: ""
        val body = rest("/settings?select=value&key=eq.$settingKey", token, "GET") ?: return cached ?: ""
        val value = try {
            json.decodeFromString<List<JsonSettings>>(body).firstOrNull()?.value.orEmpty()
        } catch (e: Exception) { "" }
        if (value.isNotBlank()) app.creditDataStore.edit { it[cacheKey] = value }
        return value.ifBlank { cached ?: "" }
    }

    /* ---------- deposit orders (online only) ---------- */

    suspend fun buy(packageId: String, reference: String, amount: Double, method: String = "Nagad"): ClaimResult {
        val token = auth.freshAccessToken()
            ?: return ClaimResult(false, message = "offline — connect to buy diamonds")
        val payload = JSONObject()
            .put("p_package", packageId)
            .put("p_reference", reference)
            .put("p_amount", amount)
            .put("p_method", method)
            .toString()
        val body = rpc("/rpc/submit_order", token, payload)
        return parseClaim(body)
    }

    suspend fun orders(): List<Order> {
        val token = auth.freshAccessToken() ?: return emptyList()
        val body = rest("/orders?select=id,credits,price,status,reference,method,amount_sent,created_at&order=created_at.desc", token, "GET")
            ?: return emptyList()
        return try { json.decodeFromString<List<Order>>(body) } catch (e: Exception) { emptyList() }
    }

    suspend fun wifiRequests(): List<WifiRequest> {
        val token = auth.freshAccessToken() ?: return emptyList()
        val body = rest("/wifi_requests?select=id,ssid,bssid,security,status,created_at&order=created_at.desc", token, "GET")
            ?: return emptyList()
        return try { json.decodeFromString<List<WifiRequest>>(body) } catch (e: Exception) { emptyList() }
    }

    suspend fun submitWifi(ssid: String, bssid: String, password: String, security: String): ClaimResult {
        val token = auth.freshAccessToken()
            ?: return ClaimResult(false, message = "offline — connect to share")
        val payload = JSONObject()
            .put("p_ssid", ssid)
            .put("p_bssid", bssid)
            .put("p_password", password)
            .put("p_security", security)
            .toString()
        val body = rpc("/rpc/submit_wifi_request", token, payload)
        return parseClaim(body)
    }

    suspend fun requestPassword(ssid: String, bssid: String): ClaimResult {
        val token = auth.freshAccessToken()
            ?: return ClaimResult(false, message = "offline — connect to request")
        val payload = JSONObject()
            .put("p_ssid", ssid)
            .put("p_bssid", bssid)
            .toString()
        val body = rpc("/rpc/request_wifi_password", token, payload)
        return parseClaim(body)
    }

    /* ---------- unlock (online-first, offline fallback on local diamonds) ---------- */

    /**
     * Attempts the server-side unlock. Returns:
     *   true  -> server deducted 1 diamond, unlocked
     *   false -> server rejected (no balance)
     *   null  -> network failure (offline) — caller should fall back to offlineUnlock()
     */
    suspend fun spendUnlockOnline(): Boolean? {
        val token = auth.freshAccessToken() ?: return null
        return withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder().url(SupabaseConfig.URL + "/rest/v1/rpc/spend_unlock")
                    .header("apikey", SupabaseConfig.ANON_KEY)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .post("{}".toRequestBody(jsonType)).build()
                client.newCall(req).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    JSONObject(text).optBoolean("success", false)
                }
            } catch (e: IOException) {
                null // network down -> offline
            } catch (e: Exception) {
                false
            }
        }
    }

    /** Offline unlock: deducts 1 from the locally cached balance and queues the spend. */
    suspend fun offlineUnlock(ssid: String): ClaimResult {
        val prof = cachedProfile()
        val credits = prof?.credits ?: 0
        if (credits < 1) return ClaimResult(false, credits = credits, message = "no_balance")
        if (prof != null) {
            app.creditDataStore.edit { it[profileKey] = json.encodeToString(prof.copy(credits = credits - 1)) }
        }
        val pending = pendingUnlocks() + ssid
        app.creditDataStore.edit { it[pendingUnlocksKey] = json.encodeToString(pending) }
        return ClaimResult(true, credits = credits - 1, message = "unlocked (offline)")
    }

    suspend fun pendingUnlocks(): Set<String> {
        val raw = app.creditDataStore.data.first()[pendingUnlocksKey] ?: return emptySet()
        return try { json.decodeFromString<Set<String>>(raw) } catch (e: Exception) { emptySet() }
    }

    /** Pushes queued offline unlock spends to the server when back online. */
    suspend fun flushPendingUnlocks() {
        val pending = pendingUnlocks()
        if (pending.isEmpty()) return
        val remaining = pending.toMutableSet()
        for (ssid in pending) {
            when (spendUnlockOnline()) {
                true -> remaining.remove(ssid)
                false -> remaining.remove(ssid) // server said no balance — already counted locally
                null -> break // still offline, keep the rest queued
            }
        }
        app.creditDataStore.edit { it[pendingUnlocksKey] = json.encodeToString(remaining) }
        refreshProfile()
    }

    suspend fun submitReport(ssid: String, reason: String): ClaimResult {
        val token = auth.freshAccessToken()
            ?: return ClaimResult(false, message = "offline")
        val payload = JSONObject().put("p_ssid", ssid).put("p_reason", reason).toString()
        val body = rpc("/rpc/submit_report", token, payload)
        return parseClaim(body)
    }

    suspend fun unlockedSsids(): Set<String> {
        val raw = app.creditDataStore.data.first()[unlockedKey] ?: return emptySet()
        return try { json.decodeFromString<Set<String>>(raw) } catch (e: Exception) { emptySet() }
    }

    suspend fun markUnlocked(ssid: String) {
        val cur = unlockedSsids()
        app.creditDataStore.edit { it[unlockedKey] = json.encodeToString(cur + ssid) }
    }

    /* ---------- privacy / stealth / hide app & ssid lists ---------- */

    suspend fun hiddenSsids(): Set<String> {
        val raw = app.creditDataStore.data.first()[hiddenSsidsKey] ?: return emptySet()
        return try { json.decodeFromString<Set<String>>(raw) } catch (e: Exception) { emptySet() }
    }

    suspend fun toggleHiddenSsid(ssid: String): Set<String> {
        val cur = hiddenSsids()
        val updated = if (ssid in cur) cur - ssid else cur + ssid
        app.creditDataStore.edit { it[hiddenSsidsKey] = json.encodeToString(updated) }
        return updated
    }

    suspend fun clearHiddenSsids(): Set<String> {
        app.creditDataStore.edit { it[hiddenSsidsKey] = json.encodeToString(emptySet<String>()) }
        return emptySet()
    }

    suspend fun hiddenApps(): Set<String> {
        val raw = app.creditDataStore.data.first()[hiddenAppsKey] ?: return emptySet()
        return try { json.decodeFromString<Set<String>>(raw) } catch (e: Exception) { emptySet() }
    }

    suspend fun toggleHiddenApp(pkgName: String): Set<String> {
        val cur = hiddenApps()
        val updated = if (pkgName in cur) cur - pkgName else cur + pkgName
        app.creditDataStore.edit { it[hiddenAppsKey] = json.encodeToString(updated) }
        return updated
    }

    suspend fun stealthMode(): Boolean {
        return app.creditDataStore.data.first()[stealthModeKey] ?: false
    }

    suspend fun setStealthMode(enabled: Boolean) {
        app.creditDataStore.edit { it[stealthModeKey] = enabled }
    }

    private fun parseClaim(body: String): ClaimResult = try {
        val j = JSONObject(body)
        ClaimResult(
            j.optBoolean("success", false),
            j.optInt("credits", 0),
            j.optString("message", "")
        )
    } catch (e: Exception) {
        ClaimResult(false, message = "unexpected response")
    }

    private suspend fun rest(path: String, token: String, method: String, body: String? = null): String? =
        withContext(Dispatchers.IO) {
            try {
                val rb = Request.Builder().url(SupabaseConfig.URL + "/rest/v1" + path)
                    .header("apikey", SupabaseConfig.ANON_KEY)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                val req = if (method == "GET") rb.get().build()
                else rb.method(method, body?.toRequestBody(jsonType)).build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            } catch (e: Exception) {
                Log.w("CreditRepository", "rest failed", e)
                null
            }
        }

    private suspend fun rpc(path: String, token: String, body: String): String =
        withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder().url(SupabaseConfig.URL + "/rest/v1" + path)
                    .header("apikey", SupabaseConfig.ANON_KEY)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .post(body.toRequestBody(jsonType)).build()
                client.newCall(req).execute().use { resp -> resp.body?.string().orEmpty() }
            } catch (e: Exception) {
                Log.w("CreditRepository", "rpc failed", e)
                ""
            }
        }
}
