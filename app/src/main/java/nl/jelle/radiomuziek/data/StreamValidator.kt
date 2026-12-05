package nl.jelle.radiomuziek.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nl.jelle.radiomuziek.R
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.Locale

/**
 * Resultaat van de stream-validatie.
 */
sealed class ValidationResult {
    data class Success(val contentType: String?, val bytesRead: Long) : ValidationResult()
    data class Failure(val messageResId: Int, val detail: String? = null) : ValidationResult()
}

/**
 * Valideert radio-stream-URL's met een echte GET-check (volgt redirects;
 * accepteert HTTP 200 + audio-content-type of >50 KB audio-bytes).
 * Voldoet aan eis A (Audials: RadioStationAddActivity).
 */
object StreamValidator {

    private const val MAX_REDIRECTS = 5
    private const val CONNECT_TIMEOUT_MS = 10000
    private const val READ_TIMEOUT_MS = 10000
    private const val MIN_AUDIO_BYTES = 50 * 1024L // 50 KB

    suspend fun validateStream(urlString: String): ValidationResult = withContext(Dispatchers.IO) {
        val trimmed = urlString.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) && !trimmed.startsWith("https://", ignoreCase = true)) {
            return@withContext ValidationResult.Failure(R.string.station_add_error_invalid_protocol)
        }

        var currentUrl = trimmed
        var redirectCount = 0

        while (redirectCount <= MAX_REDIRECTS) {
            val parsedUrl = try {
                URL(currentUrl)
            } catch (e: Exception) {
                return@withContext ValidationResult.Failure(R.string.station_add_error_invalid_url, e.message)
            }

            var connection: HttpURLConnection? = null
            try {
                connection = (parsedUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15; RadioMuziek/2.3.0) StreamValidator/1.0")
                    setRequestProperty("Icy-MetaData", "1")
                    setRequestProperty("Accept", "*/*")
                }

                val responseCode = connection.responseCode

                // Volg HTTP-redirects (301, 302, 303, 307, 308)
                if (responseCode in listOf(301, 302, 303, 307, 308)) {
                    val location = connection.getHeaderField("Location")
                    if (location.isNullOrBlank()) {
                        return@withContext ValidationResult.Failure(R.string.station_add_error_redirect_failed)
                    }
                    val targetUrl = URL(parsedUrl, location).toString()
                    connection.disconnect()
                    currentUrl = targetUrl
                    redirectCount++
                    continue
                }

                if (responseCode != 200) {
                    return@withContext ValidationResult.Failure(
                        R.string.station_add_error_http_status,
                        responseCode.toString()
                    )
                }

                val contentType = connection.contentType?.lowercase(Locale.ROOT) ?: ""

                // Sluit webpagina's (HTML) direct uit
                if (contentType.contains("text/html") || contentType.contains("application/xhtml")) {
                    return@withContext ValidationResult.Failure(R.string.station_add_error_html_received)
                }

                val isAudioType = isAudioContentType(contentType)

                var totalBytesRead = 0L
                val buffer = ByteArray(8192)
                var inputStream: InputStream? = null

                try {
                    inputStream = connection.inputStream
                    while (true) {
                        val bytesRead = inputStream.read(buffer)
                        if (bytesRead == -1) break
                        totalBytesRead += bytesRead

                        // Accepteer 200 + audio-content-type zodra data binnenkomt
                        if (isAudioType && totalBytesRead > 1024) {
                            return@withContext ValidationResult.Success(contentType, totalBytesRead)
                        }

                        // Of als we > 50 KB audio-bytes hebben ingelezen (bv. bij application/octet-stream)
                        if (totalBytesRead >= MIN_AUDIO_BYTES) {
                            return@withContext ValidationResult.Success(contentType, totalBytesRead)
                        }
                    }
                } finally {
                    try {
                        inputStream?.close()
                    } catch (_: Exception) {}
                }

                // Stream stopte voor 50 KB
                if (isAudioType && totalBytesRead > 0) {
                    return@withContext ValidationResult.Success(contentType, totalBytesRead)
                }
                if (totalBytesRead >= MIN_AUDIO_BYTES) {
                    return@withContext ValidationResult.Success(contentType, totalBytesRead)
                }

                return@withContext ValidationResult.Failure(R.string.station_add_error_insufficient_bytes)

            } catch (e: UnknownHostException) {
                return@withContext ValidationResult.Failure(
                    R.string.station_add_error_unknown_host,
                    parsedUrl.host
                )
            } catch (e: SocketTimeoutException) {
                return@withContext ValidationResult.Failure(R.string.station_add_error_timeout)
            } catch (e: Exception) {
                return@withContext ValidationResult.Failure(
                    R.string.station_add_error_connection_failed,
                    e.localizedMessage ?: e.javaClass.simpleName
                )
            } finally {
                try {
                    connection?.disconnect()
                } catch (_: Exception) {}
            }
        }

        return@withContext ValidationResult.Failure(R.string.station_add_error_too_many_redirects)
    }

    private fun isAudioContentType(contentType: String): Boolean {
        if (contentType.startsWith("audio/")) return true
        if (contentType.contains("ogg") || contentType.contains("mpegurl") || contentType.contains("aacp")) return true
        if (contentType == "application/x-mpegurl" || contentType == "application/vnd.apple.mpegurl") return true
        return false
    }
}
