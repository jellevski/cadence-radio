package nl.jelle.radiomuziek.recording

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.data.PreferencesRepository
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.data.StreamVariantSelector
import nl.jelle.radiomuziek.ui.MainActivity
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Foreground Service voor het automatisch opnemen van een specifiek muzieksegment (wishlist-nummer)
 * vanaf een spelende internetradiostroom.
 *
 * BELANGRIJK: startForeground() wordt als ALLEREERSTE uitgevoerd in onStartCommand
 * om ForegroundServiceDidNotStartInTimeException onder Android 14/15 te voorkomen.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class WishlistRecordingService : Service() {

    companion object {
        private const val TAG = "WishlistRecService"
        const val CHANNEL_ID = "radiomuziek_wishlist_channel"
        const val NOTIFICATION_ID = 4001

        const val ACTION_START_WISHLIST_RECORDING = "nl.jelle.radiomuziek.recording.ACTION_START_WISHLIST_RECORDING"
        const val ACTION_STOP_WISHLIST_RECORDING = "nl.jelle.radiomuziek.recording.ACTION_STOP_WISHLIST_RECORDING"

        const val EXTRA_STATION_ID = "extra_station_id"
        const val EXTRA_STATION_NAME = "extra_station_name"
        const val EXTRA_STREAM_URL = "extra_stream_url"
        const val EXTRA_WISHLIST_ITEM_ID = "extra_wishlist_item_id"
        const val EXTRA_ARTIST = "extra_artist"
        const val EXTRA_TITLE = "extra_title"

        // Maximale opnameduur voor één radiotrack (15 minuten) als veiligheidslimiet
        private const val MAX_RECORDING_DURATION_MS = 15 * 60 * 1000L
        // Minimaal aantal bytes om als geldige audio-opname te bewaren (32 KB)
        private const val MIN_RECORDING_BYTES = 32_768L
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recordingJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    @Volatile
    private var isRecordingActive = false
    private var currentStationId: String = ""
    private var currentStationName: String = ""
    private var currentWishlistItemId: String? = null
    private var currentArtist: String = ""
    private var currentTitle: String = ""
    private var sessionStartTimeMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        when (action) {
            ACTION_START_WISHLIST_RECORDING -> {
                val stationId = intent.getStringExtra(EXTRA_STATION_ID) ?: ""
                val stationName = intent.getStringExtra(EXTRA_STATION_NAME) ?: ""
                val rawStreamUrl = intent.getStringExtra(EXTRA_STREAM_URL) ?: ""
                val wishlistItemId = intent.getStringExtra(EXTRA_WISHLIST_ITEM_ID)
                val artist = intent.getStringExtra(EXTRA_ARTIST) ?: ""
                val title = intent.getStringExtra(EXTRA_TITLE) ?: ""

                // startForeground() MOET als allereerste aanroep plaatsvinden
                val initialNotification = buildNotification(
                    title = getString(R.string.wishlist_notification_title),
                    text = getString(R.string.wishlist_notification_starting),
                    whenEpochMs = System.currentTimeMillis()
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, initialNotification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                } else {
                    startForeground(NOTIFICATION_ID, initialNotification)
                }

                startRecording(stationId, stationName, rawStreamUrl, wishlistItemId, artist, title)
            }
            ACTION_STOP_WISHLIST_RECORDING -> {
                stopRecording()
            }
        }

        return START_NOT_STICKY
    }

    private fun startRecording(
        stationId: String,
        stationName: String,
        rawStreamUrl: String,
        wishlistItemId: String?,
        artist: String,
        title: String
    ) {
        // Indien al actief met een vorig nummer, breek die eerst af
        if (isRecordingActive) {
            recordingJob?.cancel()
        }

        currentStationId = stationId
        currentStationName = stationName
        currentWishlistItemId = wishlistItemId
        currentArtist = artist
        currentTitle = title
        sessionStartTimeMs = System.currentTimeMillis()
        isRecordingActive = true

        acquireWakeLock()

        updateNotification(artist, title, stationName, sessionStartTimeMs)

        serviceScope.launch {
            val repo = WishlistRepository.getInstance(applicationContext)
            val wishlistItem = wishlistItemId?.let { id ->
                repo.getWishlistItems().firstOrNull { it.id == id }
            }
            WishlistManager.onRecordingStarted(
                wishlistItem = wishlistItem,
                stationId = stationId,
                stationName = stationName,
                artist = artist,
                title = title,
                startEpochMs = sessionStartTimeMs
            )
        }

        recordingJob = serviceScope.launch {
            recordStream(stationId, stationName, rawStreamUrl, wishlistItemId, artist, title)
        }
    }

    private suspend fun recordStream(
        stationId: String,
        stationName: String,
        rawStreamUrl: String,
        wishlistItemId: String?,
        artist: String,
        title: String
    ) {
        val startTime = sessionStartTimeMs

        // Bepaal de best passende stream-URL via bitrate-voorkeur
        val station = RadioCatalog.findById(stationId) ?: RadioCatalog.findByUrl(rawStreamUrl)
        val bitratePref = PreferencesRepository.getInstance(applicationContext).getBitratePreference()
        val streamUrl = if (station != null) {
            StreamVariantSelector.selectStreamUrl(station, bitratePref)
        } else {
            rawStreamUrl
        }

        val outputDir = getExternalFilesDir("Opnames") ?: File(filesDir, "Opnames")
        if (!outputDir.exists()) outputDir.mkdirs()

        val tempFile = File(outputDir, "wishlist_${startTime}_${UUID.randomUUID().toString().take(6)}.part")

        var bytesTotal = 0L
        var conn: HttpURLConnection? = null
        var inputStream: InputStream? = null
        var outputStream: FileOutputStream? = null
        var hasError = false
        var errorMessage: String? = null

        try {
            conn = openStreamConnection(streamUrl)
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                hasError = true
                errorMessage = "HTTP $code"
                Log.w(TAG, "Wishlist opname zender gaf HTTP $code")
            } else {
                inputStream = conn.inputStream
                outputStream = FileOutputStream(tempFile)

                val buffer = ByteArray(8192)
                var read: Int
                var lastProgressTime = System.currentTimeMillis()

                while (coroutineContext.isActive && isRecordingActive) {
                    val now = System.currentTimeMillis()
                    // Veiligheidslimiet: stop als het nummer langer dan 15 minuten duurt
                    if (now - startTime > MAX_RECORDING_DURATION_MS) {
                        Log.i(TAG, "Maximale wishlist opnameduur bereikt (15 min). Afronden.")
                        break
                    }

                    read = inputStream.read(buffer)
                    if (read == -1) break
                    outputStream.write(buffer, 0, read)
                    bytesTotal += read

                    if (now - lastProgressTime >= 1000L) {
                        lastProgressTime = now
                        WishlistManager.updateProgress(now - startTime, bytesTotal)
                    }
                }
                outputStream.flush()
            }
        } catch (_: CancellationException) {
            // Normaal gestopt (bijv. metadata gewijzigd of gebruiker tikte op stop)
        } catch (e: Exception) {
            Log.e(TAG, "Fout tijdens wishlist opname", e)
            hasError = true
            errorMessage = e.message
        } finally {
            try { outputStream?.close() } catch (_: Exception) {}
            try { inputStream?.close() } catch (_: Exception) {}
            try { conn?.disconnect() } catch (_: Exception) {}
        }

        val finalDuration = (System.currentTimeMillis() - startTime).coerceAtLeast(0L)
        var savedWishlistFile: RecordedWishlistFile? = null

        if (bytesTotal >= MIN_RECORDING_BYTES && tempFile.exists()) {
            val ext = RecordingUtils.detectExtension(station?.codec, streamUrl)
            val finalFilename = RecordingUtils.generateWishlistFilename(
                stationName = stationName,
                artist = artist,
                title = title,
                startEpochMs = startTime,
                codecOrUrl = ext
            )

            var finalFile = File(outputDir, finalFilename)
            if (finalFile.exists()) {
                finalFile = File(outputDir, "${finalFile.nameWithoutExtension}_${System.currentTimeMillis()}.${finalFile.extension}")
            }

            val renamed = tempFile.renameTo(finalFile)
            if (renamed) {
                val mimeType = RecordingUtils.detectMimeType(ext)
                try {
                    MediaScannerConnection.scanFile(
                        applicationContext,
                        arrayOf(finalFile.absolutePath),
                        arrayOf(mimeType),
                        null
                    )
                } catch (_: Exception) {}

                val recorded = RecordedWishlistFile(
                    id = finalFile.absolutePath.hashCode().toString(),
                    wishlistItemId = wishlistItemId,
                    artist = artist,
                    title = title,
                    stationName = stationName,
                    stationId = stationId,
                    filePath = finalFile.absolutePath,
                    uriString = Uri.fromFile(finalFile).toString(),
                    dateEpochMs = startTime,
                    durationMs = finalDuration,
                    sizeBytes = bytesTotal
                )

                // Sla op in WishlistRepository
                val wishlistRepo = WishlistRepository.getInstance(applicationContext)
                wishlistRepo.addRecordedWishlistFile(recorded)
                if (wishlistItemId != null) {
                    wishlistRepo.recordMatch(wishlistItemId)
                }

                // Sla ook op in de algemene RecordingRepository zodat het bestand in "Opgenomen" verschijnt
                RecordingRepository.getInstance(applicationContext).setLastRecordedFile(recorded.toRecordedFile())

                savedWishlistFile = recorded
                Log.i(TAG, "Wishlist opname voltooid: ${finalFile.name} ($bytesTotal bytes, ${finalDuration / 1000}s)")
            } else {
                tempFile.delete()
            }
        } else {
            Log.w(TAG, "Wishlist opname te kort of leeg ($bytesTotal bytes). Bestand verwijderd.")
            tempFile.delete()
        }

        WishlistManager.onRecordingStopped(savedWishlistFile)
        cleanupAndStop()
    }

    private fun stopRecording() {
        isRecordingActive = false
        recordingJob?.cancel()
    }

    private fun cleanupAndStop() {
        releaseWakeLock()
        isRecordingActive = false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun acquireWakeLock() {
        if (wakeLock == null) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RadioMuziek:WishlistRecWakeLock").apply {
                acquire(MAX_RECORDING_DURATION_MS + 60_000L)
            }
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {}
        wakeLock = null
    }

    private fun openStreamConnection(urlStr: String): HttpURLConnection {
        var currentUrl = urlStr
        var redirects = 0
        val maxRedirects = 5

        while (redirects < maxRedirects) {
            val url = URL(currentUrl)
            val conn = url.openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile) RadioMuziek/2.6.0")
            conn.setRequestProperty("Accept", "*/*")
            conn.setRequestProperty("Connection", "close")

            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (!location.isNullOrEmpty()) {
                    currentUrl = URL(url, location).toString()
                    redirects++
                    continue
                }
            }
            return conn
        }
        throw IOException("Te veel doorschakelingen voor stream-URL")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.wishlist_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notificaties voor automatische wishlist-opnames"
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(artist: String, title: String, stationName: String, startTime: Long) {
        val notification = buildNotification(
            title = getString(R.string.wishlist_notification_title),
            text = getString(R.string.wishlist_notification_text, artist, title, stationName),
            whenEpochMs = startTime
        )
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildNotification(title: String, text: String, whenEpochMs: Long): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, WishlistRecordingService::class.java).apply {
                action = ACTION_STOP_WISHLIST_RECORDING
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setGroup(nl.jelle.radiomuziek.service.RadioMediaNotificationProvider.NOTIFICATION_GROUP_RECORDINGS)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
            .setUsesChronometer(true)
            .setWhen(whenEpochMs)
            .setContentIntent(openAppIntent)
            .addAction(
                android.R.drawable.ic_media_pause,
                getString(R.string.wishlist_notification_stop),
                stopIntent
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    override fun onDestroy() {
        isRecordingActive = false
        releaseWakeLock()
        recordingJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }
}
