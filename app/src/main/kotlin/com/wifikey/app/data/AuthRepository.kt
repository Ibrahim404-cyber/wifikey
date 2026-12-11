package com.wifikey.app.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wifikey.app.SupabaseConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

private val Context.authStore: DataStore<Preferences> by preferencesDataStore(name = "auth")

data class UserSession(val phone: String, val accessToken: String)

data class AuthResult(val success: Boolean, val phone: String = "", val message: String = "")

class AuthRepository(private val context: Context) {

    private val client = OkHttpClient.Builder().build()
    private val json = "application/json".toMediaType()
    private val phoneKey = stringPreferencesKey("phone")
    private val tokenKey = stringPreferencesKey("access_token")
    private val refreshKey = stringPreferencesKey("refresh_token")
    private val expiresKey = longPreferencesKey("access_expires_at")
    private val refreshMutex = Mutex()

    /** "+88" + the 11 digits the user typed, e.g. "01712345678" -> "+8801712345678". */
    fun phoneDisplay(digits: String) = "+88$digits"

    /** Supabase account email is derived from the phone (keeps email/password auth). */
    private fun phoneEmail(digits: String) = "88$digits@wfkey.app"

    /** Returns the stored session regardless of expiry (used for phone + logout). */
    suspend fun currentSession(): UserSession? {
        val p = context.authStore.data.first()
        val t = p[tokenKey] ?: return null
        return UserSession(p[phoneKey] ?: "", t)
    }

    /**
     * Returns a *valid* access token for API calls. If the stored JWT is expired
     * (or expiring within 60s), it transparently refreshes it with the stored
     * refresh token first. This is what stops the "JWT expired" errors — callers
     * never see a stale/expired token. Returns null only when there is no session
     * at all or the refresh grant itself was rejected (session truly revoked).
     */
    suspend fun freshAccessToken(): String? {
        val p = context.authStore.data.first()
        val token = p[tokenKey] ?: return null
        val expiresAt = p[expiresKey] ?: 0L
        val now = System.currentTimeMillis() / 1000L
        if (expiresAt > now + 60L) return token
        // Expired (or about to) — refresh once, guarded so concurrent calls share one grant.
        return refreshMutex.withLock { refreshAccessToken() }
    }

    private suspend fun refreshAccessToken(): String? = withContext(Dispatchers.IO) {
        val p = context.authStore.data.first()
        val rt = p[refreshKey]
        val current = p[tokenKey]
        // If another coroutine already refreshed while we waited on the mutex, reuse it.
        val latestExpires = p[expiresKey] ?: 0L
        val now = System.currentTimeMillis() / 1000L
        if (latestExpires > now + 60L) return@withContext current

        if (rt.isNullOrBlank()) return@withContext null
        try {
            val body = JSONObject().put("refresh_token", rt).toString()
            val req = Request.Builder()
                .url(SupabaseConfig.URL + "/auth/v1/token?grant_type=refresh_token")
                .header("apikey", SupabaseConfig.ANON_KEY)
                .header("Content-Type", "application/json")
                .post(body.toRequestBody(json))
                .build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@use null
                val j = JSONObject(text)
                val at = j.optString("access_token")
                val newRt = j.optString("refresh_token").ifBlank { rt }
                val expiresIn = j.optLong("expires_in", 0L)
                val expiresAt = if (expiresIn > 0) {
                    System.currentTimeMillis() / 1000L + expiresIn
                } else {
                    j.optLong("expires_at", 0L)
                }
                if (at.isEmpty()) return@use null
                context.authStore.edit { prefs ->
                    prefs[tokenKey] = at
                    prefs[refreshKey] = newRt
                    if (expiresAt > 0) prefs[expiresKey] = expiresAt
                }
                at
            }
        } catch (e: Exception) {
            Log.w("AuthRepository", "token refresh failed", e)
            null
        }
    }

    suspend fun signUp(digits: String, password: String): AuthResult =
        post("/auth/v1/signup", digits, password)

    suspend fun signIn(digits: String, password: String): AuthResult =
        post("/auth/v1/token?grant_type=password", digits, password)

    suspend fun signOut() {
        val s = currentSession()
        if (s != null) withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder().url(SupabaseConfig.URL + "/auth/v1/logout")
                    .header("apikey", SupabaseConfig.ANON_KEY)
                    .header("Authorization", "Bearer ${s.accessToken}")
                    .post("".toRequestBody(json)).build()
                client.newCall(req).execute().close()
            } catch (e: Exception) {
                Log.w("AuthRepository", "logout failed", e)
            }
        }
        context.authStore.edit { it.clear() }
    }

    private suspend fun post(path: String, digits: String, password: String): AuthResult =
        withContext(Dispatchers.IO) {
            val email = phoneEmail(digits)
            val body = JSONObject().put("email", email).put("password", password).toString()
            val req = Request.Builder().url(SupabaseConfig.URL + path)
                .header("apikey", SupabaseConfig.ANON_KEY)
                .header("Content-Type", "application/json")
                .post(body.toRequestBody(json)).build()
            try {
                client.newCall(req).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        val j = JSONObject(text)
                        val at = j.optString("access_token")
                        val rt = j.optString("refresh_token")
                        val expiresIn = j.optLong("expires_in", 0L)
                        val expiresAt = if (expiresIn > 0) {
                            System.currentTimeMillis() / 1000L + expiresIn
                        } else {
                            j.optLong("expires_at", 0L)
                        }
                        val phone = phoneDisplay(digits)
                        if (at.isNotEmpty()) {
                            context.authStore.edit { p ->
                                p[phoneKey] = phone
                                p[tokenKey] = at
                                p[refreshKey] = rt
                                if (expiresAt > 0) p[expiresKey] = expiresAt
                            }
                        }
                        AuthResult(true, phone)
                    } else {
                        AuthResult(false, message = errMsg(text, resp.code))
                    }
                }
            } catch (e: Exception) {
                Log.w("AuthRepository", "auth call failed", e)
                AuthResult(false, message = "Network error — check internet")
            }
        }

    private fun errMsg(text: String, code: Int): String = try {
        val j = JSONObject(text)
        j.optString("msg").ifEmpty { j.optString("message").ifEmpty { "HTTP $code" } }
    } catch (e: Exception) {
        "HTTP $code"
    }
}
