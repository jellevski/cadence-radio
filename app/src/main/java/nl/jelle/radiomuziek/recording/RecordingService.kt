package nl.jelle.radiomuziek.recording

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.MediaStore
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.ui.MainActivity
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Foreground service voor het progressief stream-opnemen van Nederlandse radiozenders.
 * Werkt met PARTIAL_WAKE_LOCK, streamt naar een tijdelijk .part bestand,
 * slaat het resultaat op in MediaStore.Audio (Music/Opnames) of de app-fallbackmap,
 * en registreert het bestand als laatste opname.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class RecordingService : Service() {

    companion object {
        private const val TAG = "RecordingService"
        const val CHANNEL_ID = "radiomuziek_recording_channel"
        const val NOTIFICATION_ID = 2001

        const val ACTION_START_RECORDING = "nl.jelle.radiomuziek.recording.ACTION_START_RECORDING"
        const val ACTION_STOP_RECORDING = "nl.jelle.radiomuziek.recording.ACTION_STOP_RECORDING"

        const val EXTRA_RULE_ID = "extra_rule_id"
        const val EXTRA_STATION_ID = "extra_station_id"
        const val EXTRA_STATION_NAME = "extra_station_name"
        const val EXTRA_PROGRAM_TITLE = "extra_program_title"
        const val EXTRA_START_EPOCH_MS = "extra_start_epoch_ms"
        const val EXTRA_END_EPOCH_MS = "extra_end_epoch_ms"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recordingJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    @Volatile private var isRecordingActive = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_RECORDING -> {
                val ruleId = intent.getStringExtra(EXTRA_RULE_ID) ?: ""
                val stationId = intent.getStringExtra(EXTRA_STATION_ID) ?: return START_NOT_STICKY
                val stationName = intent.getStringExtra(EXTRA_STATION_NAME) ?: ""
                val programTitle = intent.getStringExtra(EXTRA_PROGRAM_TITLE)
                val startEpochMs = intent.getLongExtra(EXTRA_START_EPOCH_MS, System.currentTimeMillis())
                val endEpochMs = intent.getLongExtra(EXTRA_END_EPOCH_MS, System.currentTimeMillis() + 3600_000L)

                // Foreground MOET direct gebeuren: starten we pas later (na netwerkwerk of na
                // het opruimen van een vorige sessie), dan haalt het systeem de service neer met
                // ForegroundServiceDidNotStartInTimeException en sterft het hele proces.
                startForeground(NOTIFICATION_ID, buildRecordingNotification(stationName, programTitle, startEpochMs))

                startRecordingSession(ruleId, stationId, stationName, programTitle, startEpochMs, endEpochMs)
            }
            ACTION_STOP_RECORDING -> {
                stopRecordingSession()
            }
        }
        return START_NOT_STICKY
    }

    private fun startRecordingSession(
        ruleId: String,
        stationId: String,
        stationName: String,
        programTitle: String?,
        startEpochMs: Long,
        endEpochMs: Long
    ) {
        stopRecordingSession(stopService = false)
        isRecordingActive = true

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RadioMuziek:RecordingWakeLock").apply {
            val maxDuration = (endEpochMs - System.currentTimeMillis() + 120_000L).coerceAtLeast(60_000L)
            acquire(maxDuration)
        }

        val notification = buildRecordingNotification(stationName, programTitle, startEpochMs)
        startForeground(NOTIFICATION_ID, notification)

        RecordingRepository.getInstance(this).setActiveRecording(
            ActiveRecordingState(
                ruleId = ruleId,
                stationName = stationName,
                programTitle = programTitle,
                startEpochMs = startEpochMs,
                endEpochMs = endEpochMs,
                isRecording = true
            )
        )

        recordingJob = serviceScope.launch {
            recordStream(stationId, stationName, programTitle, startEpochMs, endEpochMs)
        }
    }

    private suspend fun recordStream(
        stationId: String,
        stationName: String,
        programTitle: String?,
        startEpochMs: Long,
        endEpochMs: Long
    ) {
        val station = RadioCatalog.findById(stationId) ?: RadioCatalog.findByUrl(stationId)
        if (station == null) {
            Log.e(TAG, "Zender niet gevonden in catalogus: $stationId")
            stopSelf()
            return
        }

        val tempFile = File(cacheDir, "rec_${System.currentTimeMillis()}.part")
        var recordedBytesTotal = 0L

        var conn: HttpURLConnection? = null
        var inputStream: InputStream? = null
        var outputStream: FileOutputStream? = null

        try {
            val url = URL(station.url)
            conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile) RadioMuziek/1.0")

            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                Log.w(TAG, "HTTP respons niet OK voor stream ${station.url}: ${conn.responseCode}")
                return
            }

            inputStream = conn.inputStream
            outputStream = FileOutputStream(tempFile)

            val buffer = ByteArray(8192)
            var read: Int

            while (isRecordingActive && System.currentTimeMillis() < endEpochMs) {
                read = inputStream.read(buffer)
                if (read == -1) break
                outputStream.write(buffer, 0, read)
                recordedBytesTotal += read
            }
            outputStream.flush()
        } catch (e: Exception) {
            Log.e(TAG, "Fout tijdens opnemen van stream", e)
        } finally {
            try { outputStream?.close() } catch (_: Exception) {}
            try { inputStream?.close() } catch (_: Exception) {}
            try { conn?.disconnect() } catch (_: Exception) {}
        }

        if (recordedBytesTotal > 0 && tempFile.exists()) {
            finalizeRecording(tempFile, stationName, programTitle, startEpochMs, station.codec.ifEmpty { station.url })
        } else {
            tempFile.delete()
        }

        cleanupAndStop()
    }

    private fun finalizeRecording(
        tempFile: File,
        stationName: String,
        programTitle: String?,
        startEpochMs: Long,
        codecOrUrl: String
    ) {
        val filename = RecordingUtils.generateFilename(stationName, programTitle, startEpochMs, codecOrUrl)
        val ext = RecordingUtils.detectExtension(codecOrUrl, codecOrUrl)
        val mimeType = RecordingUtils.detectMimeType(ext)
        val title = programTitle ?: stationName

        var savedUri: Uri? = null
        var finalPath = ""

        // 1. Opslaan via MediaStore.Audio met Music/Opnames en IS_PENDING (Android 10+)
        try {
            val contentValues = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, filename)
                put(MediaStore.Audio.Media.TITLE, title)
                put(MediaStore.Audio.Media.ARTIST, stationName)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/Opnames")
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }

            val uri = contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                contentResolver.openOutputStream(uri)?.use { out ->
                    tempFile.inputStream().use { inp ->
                        inp.copyTo(out)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Audio.Media.IS_PENDING, 0)
                    contentResolver.update(uri, contentValues, null, null)
                }
                savedUri = uri
                finalPath = "Music/Opnames/$filename"
            }
        } catch (e: Exception) {
            Log.w(TAG, "MediaStore insert mislukt, terugval op getExternalFilesDir", e)
            savedUri = null
        }

        // 2. Terugval op getExternalFilesDir("Opnames") indien MediaStore niet toegankelijk is
        if (savedUri == null) {
            try {
                val fallbackDir = getExternalFilesDir("Opnames") ?: File(filesDir, "Opnames")
                if (!fallbackDir.exists()) {
                    fallbackDir.mkdirs()
                }
                val targetFile = File(fallbackDir, filename)
                tempFile.copyTo(targetFile, overwrite = true)
                savedUri = Uri.fromFile(targetFile)
                finalPath = targetFile.absolutePath
            } catch (e: Exception) {
                Log.e(TAG, "Fallback opslag opnemen mislukt", e)
            }
        }

        val fileSize = tempFile.length()
        tempFile.delete()

        if (savedUri != null) {
            val recordedFile = RecordedFile(
                id = filename.hashCode().toString(),
                title = title,
                stationName = stationName,
                filePath = finalPath,
                uriString = savedUri.toString(),
                dateEpochMs = System.currentTimeMillis(),
                durationMs = 0L,
                sizeBytes = fileSize
            )

            serviceScope.launch {
                RecordingRepository.getInstance(applicationContext).setLastRecordedFile(recordedFile)
            }
        }
    }

    private fun stopRecordingSession(stopService: Boolean = true) {
        isRecordingActive = false
        recordingJob?.cancel()
        cleanupAndStop(stopService)
    }

    /**
     * Ruimt de sessie op. [stopService] = false laat de service in leven: bij het STARTEN van
     * een nieuwe sessie mag stopSelf() niet gebeuren, anders is de service weg voordat
     * startForeground() is aangeroepen.
     */
    private fun cleanupAndStop(stopService: Boolean = true) {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {}
        wakeLock = null

        RecordingRepository.getInstance(this).clearActiveRecording()

        if (stopService) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            stopSelf()
        }
    }

    private fun buildRecordingNotification(
        stationName: String,
        programTitle: String?,
        startEpochMs: Long
    ) = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(getString(R.string.recordings_notification_title, stationName))
        .setContentText(programTitle ?: getString(R.string.recording_mode_timer))
        .setUsesChronometer(true)
        .setWhen(startEpochMs)
        .setOngoing(true)
        .setGroup(nl.jelle.radiomuziek.service.RadioMediaNotificationProvider.NOTIFICATION_GROUP_RECORDINGS)
        .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
        .setContentIntent(
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
        .addAction(
            android.R.drawable.ic_media_pause,
            getString(R.string.recordings_notification_stop),
            PendingIntent.getService(
                this,
                NOTIFICATION_ID,
                Intent(this, RecordingService::class.java).apply { action = ACTION_STOP_RECORDING },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
        .build()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.recordings_notification_channel)
            val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_LOW).apply {
                description = "Meldingen tijdens het opnemen van radio-uitzendingen"
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        isRecordingActive = false
        recordingJob?.cancel()
        serviceScope.cancel()
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {}
        super.onDestroy()
    }
}
