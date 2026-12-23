package com.diecastgarage.net

import android.content.Context
import com.diecastgarage.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Supabase anonymous sign-in. The scan API needs a real Supabase JWT, and an anonymous account
 * gives every install one without asking the person to sign up. The session is kept in the app's
 * private storage (backups are switched off in the manifest). Only the public project URL and the
 * publishable key are used here; no secret key ever ships in the app.
 */
class AuthClient(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("auth", Context.MODE_PRIVATE)
    private val lock = Mutex()

    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.startsWith("https://") && BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()

    /** Returns a valid access token, signing in or refreshing when needed. Throws [NetException] on failure. */
    suspend fun accessToken(): String = lock.withLock {
        if (!isConfigured) throw NetException(NetError.NotConfigured)
        val token = prefs.getString("access", null)
        val expiresAt = prefs.getLong("expires_at", 0L)
        val now = System.currentTimeMillis() / 1000
        if (token != null && expiresAt - 60 > now) return token

        val refresh = prefs.getString("refresh", null)
        if (refresh != null) {
            val refreshed = runCatching { call("/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", refresh)) }
            val session = refreshed.getOrNull()
            if (session != null) return store(session)
            // A rejected refresh token means the session is gone: fall through and sign in again.
            // A network failure should not wipe the session, so only clear on an auth rejection.
            val err = refreshed.exceptionOrNull()
            if (err is NetException && err.error == NetError.Network) throw err
            prefs.edit().clear().apply()
        }
        store(call("/auth/v1/signup", JSONObject()))
    }

    /** Called when the Worker answers 401 so the next request signs in afresh. */
    fun invalidate() {
        prefs.edit().putLong("expires_at", 0L).apply()
    }

    private fun store(session: JSONObject): String {
        val access = session.optString("access_token")
        if (access.isBlank()) throw NetException(NetError.Auth)
        val expiresAt = if (session.has("expires_at")) session.getLong("expires_at")
        else System.currentTimeMillis() / 1000 + session.optLong("expires_in", 3600)
        prefs.edit()
            .putString("access", access)
            .putString("refresh", session.optString("refresh_token").ifBlank { null })
            .putLong("expires_at", expiresAt)
            .apply()
        return access
    }

    private suspend fun call(path: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val conn = try {
            (URL(BuildConfig.SUPABASE_URL.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                setRequestProperty("Content-Type", "application/json")
            }
        } catch (e: java.io.IOException) {
            throw NetException(NetError.Network)
        }
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = conn.responseCode
            if (code !in 200..299) throw NetException(if (code in 400..499) NetError.Auth else NetError.Server)
            JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } catch (e: java.io.IOException) {
            throw NetException(NetError.Network)
        } finally {
            conn.disconnect()
        }
    }
}
