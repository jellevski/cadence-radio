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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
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
    private val sessionLock = Any()
    private var recordingJob: Job? = null
    private var recordingIo: RecordingIo? = null
    private var latestStartId = 0
    private var destroyed = false

    // Only the owning session may close these; the writer remains on the recording job.
    private class RecordingIo {
        @Volatile var connection: HttpURLConnection? = null
        @Volatile var input: InputStream? = null

        @Synchronized fun close() {
            try { connection?.disconnect() } catch (e: Exception) { Log.w(TAG, "Disconnect opname mislukt", e) }
            try { input?.close() } catch (e: Exception) { Log.w(TAG, "Sluiten opname-input mislukt", e) }
            connection = null
            input = null
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = synchronized(sessionLock) {
        latestStartId = startId
        when (intent?.action) {
            ACTION_START_RECORDING -> {
                val ruleId = intent.getStringExtra(EXTRA_RULE_ID) ?: ""
                val stationId = intent.getStringExtra(EXTRA_STATION_ID) ?: ""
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
        START_NOT_STICKY
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun startRecordingSession(
        ruleId: String,
        stationId: String,
        stationName: String,
        programTitle: String?,
        startEpochMs: Long,
        endEpochMs: Long
    ) {
        val previousJob = recordingJob
        val previousIo = recordingIo
        val io = RecordingIo()
        recordingIo = io
        // ATOMIC enters the finally block even when a queued replacement is stopped before dispatch.
        recordingJob = serviceScope.launch(start = CoroutineStart.ATOMIC) {
            val owner = currentCoroutineContext()[Job]!!
            var sessionWakeLock: PowerManager.WakeLock? = null
            try {
                // Cancellation must not skip the previous session's storage/indexing barrier.
                withContext(NonCancellable) { previousJob?.join() }
                currentCoroutineContext().ensureActive()
                synchronized(sessionLock) {
                    if (recordingJob !== owner || !owner.isActive || destroyed) throw CancellationException()
                    val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
                    sessionWakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RadioMuziek:RecordingWakeLock").apply {
                        val maxDuration = (endEpochMs - System.currentTimeMillis() + 120_000L).coerceAtLeast(60_000L)
                        acquire(maxDuration)
                    }
                    RecordingRepository.getInstance(this@RecordingService).setActiveRecording(
                        ActiveRecordingState(ruleId, stationName, programTitle, startEpochMs, endEpochMs, true)
                    )
                }
                recordStream(io, stationId, stationName, programTitle, startEpochMs, endEpochMs)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Opnamesessie mislukt", e)
            } finally {
                withContext(NonCancellable) {
                    io.close()
                    try { if (sessionWakeLock?.isHeld == true) sessionWakeLock?.release() }
                    catch (e: Exception) { Log.w(TAG, "Vrijgeven opname-wakelock mislukt", e) }
                    cleanupAndStop(owner)
                }
            }
        }
        cancelRecording(previousJob, previousIo)
    }

    private suspend fun recordStream(
        io: RecordingIo,
        stationId: String,
        stationName: String,
        programTitle: String?,
        startEpochMs: Long,
        endEpochMs: Long
    ) {
        val station = RadioCatalog.findById(stationId) ?: RadioCatalog.findByUrl(stationId)
        if (station == null) {
            Log.e(TAG, "Zender niet gevonden in catalogus: $stationId")
            return
        }

        val tempFile = File.createTempFile("rec_", ".part", cacheDir)

        var conn: HttpURLConnection? = null
        var inputStream: InputStream? = null
        var outputStream: FileOutputStream? = null

        try {
            val url = URL(station.url)
            conn = url.openConnection() as HttpURLConnection
            io.connection = conn
            currentCoroutineContext().ensureActive()
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile) RadioMuziek/1.0")

            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                Log.w(TAG, "HTTP respons niet OK voor stream ${station.url}: ${conn.responseCode}")
                return
            }

            inputStream = conn.inputStream
            io.input = inputStream
            currentCoroutineContext().ensureActive()
            outputStream = FileOutputStream(tempFile)

            val buffer = ByteArray(8192)
            var read: Int

            while (currentCoroutineContext().isActive && System.currentTimeMillis() < endEpochMs) {
                read = inputStream.read(buffer)
                if (read == -1) break
                outputStream.write(buffer, 0, read)
            }
            outputStream.flush()
        } catch (e: Exception) {
            Log.e(TAG, "Fout tijdens opnemen van stream", e)
        } finally {
            // Do not launch detached persistence: stop/replacement must join storage AND indexing.
            withContext(NonCancellable) {
                try { outputStream?.close() } catch (e: Exception) { Log.w(TAG, "Sluiten opname-output mislukt", e) }
                io.close()
                // A disconnect racing with connection setup may run before the socket opens.
                // The worker still closes its local references, even if the closer cleared the holder.
                try { conn?.disconnect() } catch (e: Exception) { Log.w(TAG, "Sluiten lokale opnameverbinding mislukt", e) }
                try { inputStream?.close() } catch (e: Exception) { Log.w(TAG, "Sluiten lokale opname-input mislukt", e) }
                try {
                    if (tempFile.length() > 0) {
                        finalizeRecording(tempFile, stationName, programTitle, startEpochMs, station.codec.ifEmpty { station.url })
                    } else {
                        tempFile.delete()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Opnamefinalisatie mislukt; herstelbestand behouden: ${tempFile.absolutePath}", e)
                }
            }
        }
    }

    private suspend fun finalizeRecording(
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
        var pendingUri: Uri? = null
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

            val mediaStoreCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
            val uri = contentResolver.insert(mediaStoreCollection, contentValues)
                ?: throw java.io.IOException("MediaStore insert gaf geen URI")
            pendingUri = uri
            val out = contentResolver.openOutputStream(uri)
                ?: throw java.io.IOException("MediaStore gaf geen outputstream")
            out.use { tempFile.inputStream().use { inp -> inp.copyTo(it) } }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Audio.Media.IS_PENDING, 0)
                if (contentResolver.update(uri, contentValues, null, null) != 1) {
                    throw java.io.IOException("MediaStore publicatie mislukt")
                }
            }
            savedUri = uri
            finalPath = "Music/Opnames/$filename"
        } catch (e: Exception) {
            Log.w(TAG, "MediaStore opslag mislukt, terugval op getExternalFilesDir", e)
            pendingUri?.let {
                try { contentResolver.delete(it, null, null) }
                catch (deleteError: Exception) { Log.w(TAG, "Opruimen onvolledige MediaStore-rij mislukt", deleteError) }
            }
        }

        // 2. Terugval op getExternalFilesDir("Opnames") indien MediaStore niet toegankelijk is
        if (savedUri == null) {
            try {
                val fallbackDir = getExternalFilesDir("Opnames") ?: File(filesDir, "Opnames")
                if (!fallbackDir.exists()) {
                    fallbackDir.mkdirs()
                }
                val targetFile = File(fallbackDir, filename)
                tempFile.copyTo(targetFile, overwrite = false)
                savedUri = Uri.fromFile(targetFile)
                finalPath = targetFile.absolutePath
            } catch (e: Exception) {
                Log.e(TAG, "Fallback opslag opnemen mislukt", e)
            }
        }

        val fileSize = tempFile.length()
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

            RecordingRepository.getInstance(applicationContext).setLastRecordedFile(recordedFile)
            tempFile.delete()
        } else {
            Log.e(TAG, "Opname niet opgeslagen; herstelbestand behouden: ${tempFile.absolutePath}")
        }
    }

    private fun cancelRecording(job: Job?, io: RecordingIo?) {
        job?.cancel()
        // disconnect/close may block; never do this on the service's main-thread callback.
        if (io != null) serviceScope.launch(NonCancellable) { io.close() }
    }

    private fun stopRecordingSession() {
        cancelRecording(recordingJob, recordingIo)
        if (recordingJob == null) cleanupAndStop(null)
    }

    private fun cleanupAndStop(owner: Job?) = synchronized(sessionLock) {
        // A's late finally must never clear B's state/foreground or release B's resources.
        if (recordingJob !== owner) return@synchronized
        recordingJob = null
        recordingIo = null
        RecordingRepository.getInstance(this).clearActiveRecording()
        if (!destroyed) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            stopSelfResult(latestStartId)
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
        synchronized(sessionLock) {
            destroyed = true
            cancelRecording(recordingJob, recordingIo)
            serviceScope.cancel()
        }
        // Each job's non-cancellable finally owns its I/O, persistence and wakelock release.
        super.onDestroy()
    }
}
