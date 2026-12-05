package nl.jelle.radiomuziek.ytmusic

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-memory LruCache en loader voor YouTube Music thumbnail-bitmaps.
 * Beperkt geheugengebruik tot maximaal ~8 MB of maxMemory / 8.
 */
object YtThumbnailCache {

    private val maxCacheBytes: Int = run {
        val runtimeMax = (Runtime.getRuntime().maxMemory() / 8).toInt()
        val eightMb = 8 * 1024 * 1024
        val oneMb = 1024 * 1024
        minOf(eightMb, maxOf(oneMb, runtimeMax))
    }

    private val cache = object : LruCache<String, Bitmap>(maxCacheBytes) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return bitmap.byteCount
        }
    }

    /**
     * Haalt een gecachte bitmap op, of null indien niet in cache.
     */
    fun get(url: String): Bitmap? = synchronized(cache) {
        cache.get(url)
    }

    /**
     * Plaatst een bitmap handmatig in de cache.
     */
    fun put(url: String, bitmap: Bitmap) {
        synchronized(cache) {
            cache.put(url, bitmap)
        }
    }

    /**
     * Maakt de cache leeg.
     */
    fun clear() {
        synchronized(cache) {
            cache.evictAll()
        }
    }

    /**
     * Laadt een thumbnail via de cache of via HTTP.
     * Decodeert met BitmapFactory inSampleSize zodanig dat de bitmap nooit groter dan 2x [maxWidthPx] is.
     * Timeout is 5 seconden. Geeft null terug bij falen (geen crash).
     */
    suspend fun loadThumbnail(url: String, maxWidthPx: Int = 112): Bitmap? = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext null

        get(url)?.let { return@withContext it }

        var connection: HttpURLConnection? = null
        try {
            val u = URL(url)
            connection = (u.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                return@withContext null
            }

            val bytes = connection.inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) return@withContext null

            // 1. Alleen dimensies uitlezen
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOptions)

            val rawWidth = boundsOptions.outWidth
            val rawHeight = boundsOptions.outHeight
            if (rawWidth <= 0 || rawHeight <= 0) return@withContext null

            // 2. inSampleSize bepalen: nooit groter dan 2x maxWidthPx decoderen
            val maxTargetWidth = if (maxWidthPx > 0) maxWidthPx * 2 else rawWidth
            var sampleSize = 1
            if (rawWidth > maxTargetWidth && maxTargetWidth > 0) {
                while ((rawWidth / (sampleSize * 2)) >= maxTargetWidth) {
                    sampleSize *= 2
                }
            }

            // 3. Daadwerkelijke decode
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
            if (bitmap != null) {
                put(url, bitmap)
            }
            bitmap
        } catch (_: Throwable) {
            null
        } finally {
            try {
                connection?.disconnect()
            } catch (_: Throwable) {
                // Ignore disconnect errors
            }
        }
    }
}

/**
 * Top-level suspend functie voor het laden van een thumbnail via [YtThumbnailCache].
 */
suspend fun loadThumbnail(url: String, maxWidthPx: Int = 112): Bitmap? =
    YtThumbnailCache.loadThumbnail(url, maxWidthPx)
