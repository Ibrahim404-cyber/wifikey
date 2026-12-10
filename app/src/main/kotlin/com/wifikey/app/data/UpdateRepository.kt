package com.wifikey.app.data

import android.util.Log
import com.wifikey.app.SupabaseConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable
data class AppUpdate(
    @SerialName("version_code") val versionCode: Int = 0,
    @SerialName("version_name") val versionName: String = "",
    @SerialName("apk_url") val apkUrl: String = "",
    val force: Boolean = true,
)

class UpdateRepository {

    private val client = OkHttpClient.Builder().build()
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    /** Returns the admin-pushed update row (readable by everyone / anon). */
    suspend fun check(): AppUpdate? = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("${SupabaseConfig.URL}/rest/v1/app_update?select=version_code,version_name,apk_url,force&id=eq.1")
                .header("apikey", SupabaseConfig.ANON_KEY)
                .header("Authorization", "Bearer ${SupabaseConfig.ANON_KEY}")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val body = resp.body?.string().orEmpty()
                json.decodeFromString<List<AppUpdate>>(body).firstOrNull()
            }
        } catch (e: Exception) {
            Log.w("UpdateRepository", "check failed", e)
            null
        }
    }
}
