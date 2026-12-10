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

    /** "+88" + the 11 digits the user typed, e.g. "01712345678" -> "+8801712345678". */
    fun phoneDisplay(digits: String) = "+88$digits"

    /** Supabase account email is derived from the phone (keeps email/password auth). */
    private fun phoneEmail(digits: String) = "88$digits@wfkey.app"

    suspend fun currentSession(): UserSession? {
        val p = context.authStore.data.first()
        val t = p[tokenKey] ?: return null
        return UserSession(p[phoneKey] ?: "", t)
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
                        val phone = phoneDisplay(digits)
                        if (at.isNotEmpty()) {
                            context.authStore.edit { p ->
                                p[phoneKey] = phone
                                p[tokenKey] = at
                                p[refreshKey] = rt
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
