package com.diecastgarage.net

import com.diecastgarage.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

enum class NetError { NotConfigured, Network, Auth, RateLimited, TooLarge, Server }

class NetException(val error: NetError) : Exception(error.name)

data class ScanMatch(
    val castingId: String,
    val name: String,
    val year: Int?,
    val toyNumber: String?,
    val series: String?,
    val confidence: Int,
)

data class ScanAlternative(val castingId: String, val name: String, val year: Int?, val confidence: Int)

data class ScanResult(
    val match: ScanMatch?,
    val alternatives: List<ScanAlternative>,
    val source: String,
    val needsConfirmation: Boolean,
    val notice: String?,
    val guess: String?,
)

/** Client for the Worker's POST /v1/scan. Everything is multipart: optional jpeg, OCR text, barcode. */
class ScanApi(private val auth: AuthClient) {

    suspend fun scan(jpeg: ByteArray?, ocrText: String, barcode: String?): ScanResult {
        val token = auth.accessToken()
        return try {
            post(token, jpeg, ocrText, barcode)
        } catch (e: NetException) {
            if (e.error != NetError.Auth) throw e
            // The token was rejected (clock skew, revoked session): sign in again once and retry.
            auth.invalidate()
            post(auth.accessToken(), jpeg, ocrText, barcode)
        }
    }

    private suspend fun post(token: String, jpeg: ByteArray?, ocrText: String, barcode: String?): ScanResult =
        withContext(Dispatchers.IO) {
            val boundary = "dcg-" + UUID.randomUUID()
            val body = ByteArrayOutputStream().apply {
                fun text(name: String, value: String) {
                    write("--$boundary\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n$value\r\n".toByteArray())
                }
                if (ocrText.isNotBlank()) text("ocr_text", ocrText)
                if (!barcode.isNullOrBlank()) text("barcode", barcode)
                if (jpeg != null) {
                    write("--$boundary\r\nContent-Disposition: form-data; name=\"image\"; filename=\"scan.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n".toByteArray())
                    write(jpeg)
                    write("\r\n".toByteArray())
                }
                write("--$boundary--\r\n".toByteArray())
            }.toByteArray()

            val conn = try {
                (URL(BuildConfig.API_BASE_URL.trimEnd('/') + "/v1/scan").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10_000
                    // The vision step can take several seconds; the Worker falls back on its own after that.
                    readTimeout = 40_000
                    doOutput = true
                    setFixedLengthStreamingMode(body.size)
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                }
            } catch (e: java.io.IOException) {
                throw NetException(NetError.Network)
            }
            try {
                conn.outputStream.use { it.write(body) }
                val code = conn.responseCode
                when {
                    code == 401 -> throw NetException(NetError.Auth)
                    code == 413 -> throw NetException(NetError.TooLarge)
                    code == 429 -> throw NetException(NetError.RateLimited)
                    code !in 200..299 -> throw NetException(NetError.Server)
                }
                parse(JSONObject(conn.inputStream.bufferedReader().use { it.readText() }))
            } catch (e: java.io.IOException) {
                throw NetException(NetError.Network)
            } catch (e: org.json.JSONException) {
                throw NetException(NetError.Server)
            } finally {
                conn.disconnect()
            }
        }

    private fun parse(j: JSONObject): ScanResult {
        val m = j.optJSONObject("match")
        val alts = j.optJSONArray("alternatives")
        return ScanResult(
            match = m?.let {
                ScanMatch(
                    castingId = it.getString("casting_id"),
                    name = it.getString("name"),
                    year = it.optIntOrNull("year"),
                    toyNumber = it.optStringOrNull("toy_number"),
                    series = it.optStringOrNull("series"),
                    confidence = it.optInt("confidence"),
                )
            },
            alternatives = (0 until (alts?.length() ?: 0)).map { i ->
                val a = alts!!.getJSONObject(i)
                ScanAlternative(a.getString("casting_id"), a.getString("name"), a.optIntOrNull("year"), a.optInt("confidence"))
            },
            source = j.optString("source", "text"),
            needsConfirmation = j.optBoolean("needs_confirmation", true),
            notice = j.optStringOrNull("notice"),
            guess = j.optStringOrNull("guess"),
        )
    }

    private fun JSONObject.optIntOrNull(k: String): Int? = if (isNull(k) || !has(k)) null else optInt(k)
    private fun JSONObject.optStringOrNull(k: String): String? = if (isNull(k) || !has(k)) null else optString(k).ifBlank { null }
}
