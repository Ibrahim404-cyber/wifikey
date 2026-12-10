package com.wifikey.app.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wifikey.app.SupabaseConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wifikey")

/** Result of comparing the server list against the local cache. */
data class PatchCheck(
    val server: List<WifiPassword>,
    val isPatch: Boolean,
    val newCount: Int,
)

class WifiRepository(private val context: Context) {

    private val client = OkHttpClient.Builder().build()
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    private val keyCache = stringPreferencesKey("cached_passwords")
    private val keySignature = stringPreferencesKey("cache_signature")

    suspend fun loadCache(): List<WifiPassword> {
        val raw = context.dataStore.data.first()[keyCache] ?: return emptyList()
        return try {
            json.decodeFromString<List<WifiPassword>>(raw)
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Fetch server list + tell whether it differs from what we have cached. */
    suspend fun check(): PatchCheck {
        val server = fetchActive()
        val cached = loadCache()
        val isPatch = cached.isNotEmpty() && signature(cached) != signature(server)
        return PatchCheck(server, isPatch, newCount(cached, server))
    }

    /** Persist a list as the accepted local state (offline cache). */
    suspend fun commit(list: List<WifiPassword>) {
        context.dataStore.edit { prefs ->
            prefs[keyCache] = json.encodeToString(list)
            prefs[keySignature] = signature(list)
        }
    }

    private suspend fun fetchActive(): List<WifiPassword> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("${SupabaseConfig.URL}/rest/v1/${SupabaseConfig.TABLE}?select=*&active=eq.true&order=ssid.asc")
            .header("apikey", SupabaseConfig.ANON_KEY)
            .header("Authorization", "Bearer ${SupabaseConfig.ANON_KEY}")
            .header("Accept", "application/json")
            .build()
        try {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w("WifiRepository", "sync HTTP ${resp.code}")
                    return@withContext emptyList()
                }
                val body = resp.body?.string().orEmpty()
                json.decodeFromString<List<WifiPassword>>(body)
            }
        } catch (e: Exception) {
            Log.w("WifiRepository", "sync failed", e)
            emptyList()
        }
    }

    private fun signature(list: List<WifiPassword>): String {
        val maxUpdated = list.maxOfOrNull { it.updatedAt } ?: "none"
        return "${list.size}|$maxUpdated"
    }

    private fun newCount(old: List<WifiPassword>, new: List<WifiPassword>): Int {
        if (old.isEmpty()) return new.size
        val byId = old.associateBy { it.id }
        return new.count { s ->
            val o = byId[s.id]
            o == null || o.updatedAt != s.updatedAt
        }
    }
}
