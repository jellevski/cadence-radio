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
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.ui.MainActivity
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Foreground service voor parallelle massa-opnames van meerdere radiozenders gelijktijdig.
 * Werkt met foregroundServiceType="dataSync", een PARTIAL_WAKE_LOCK en een eigen coroutine-gebaseerde
 * stream-pijplijn per zender. Schrijft rechtstreeks naar app-externe opslag (/Android/data/.../files/Opnames).
 *
 * BELANGRIJK: startForeground() wordt als ALLEREERSTE aangeroepen in de start-tak van onStartCommand
 * om ForegroundServiceDidNotStartInTimeException onder Android 14/15 te voorkomen.
 */
@androidx.media3.common.util.UnstableApi
class MassRecordingService : Service() {

    companion object {
        private const val TAG = "MassRecordingService"
        const val CHANNEL_ID = "radiomuziek_mass_recording_channel"
        const val NOTIFICATION_ID = 3001

        const val ACTION_START_MASS_RECORDING = "nl.jelle.radiomuziek.recording.ACTION_START_MASS_RECORDING"
        const val ACTION_STOP_MASS_RECORDING = "nl.jelle.radiomuziek.recording.ACTION_STOP_MASS_RECORDING"
        const val ACTION_STOP_STATION = "nl.jelle.radiomuziek.recording.ACTION_STOP_STATION"
        const val ACTION_START_STATION = "nl.jelle.radiomuziek.recording.ACTION_START_STATION"

        const val EXTRA_STATION_IDS = "extra_station_ids"
        const val EXTRA_STATION_ID = "extra_station_id"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeStationNames = ConcurrentHashMap<String, String>()

    private var wakeLock: PowerManager.WakeLock? = null
    private var sessionStartEpochMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        when (action) {
            ACTION_START_MASS_RECORDING -> {
                // startForeground() als EERSTE in de start-tak!
                val initialNotification = buildNotification(
                    title = getString(R.string.mass_recording_notification_title),
                    text = getString(R.string.mass_recording_starting),
                    activeCount = 0
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, initialNotification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                } else {
                    startForeground(NOTIFICATION_ID, initialNotification)
                }

                val stationIds = intent.getStringArrayListExtra(EXTRA_STATION_IDS) ?: arrayListOf()
                startMassRecording(stationIds)
            }
            ACTION_START_STATION -> {
                // startForeground() als EERSTE in de start-tak!
                val initialNotification = buildNotification(
                    title = getString(R.string.mass_recording_notification_title),
                    text = getString(R.string.mass_recording_starting),
                    activeCount = 0
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, initialNotification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                } else {
                    startForeground(NOTIFICATION_ID, initialNotification)
                }

                val stationId = intent.getStringExtra(EXTRA_STATION_ID)
                if (stationId != null) {
                    startSingleStation(stationId)
                }
            }
            ACTION_STOP_MASS_RECORDING -> {
                stopAllRecordings()
            }
            ACTION_STOP_STATION -> {
                val stationId = intent.getStringExtra(EXTRA_STATION_ID)
                if (stationId != null) {
                    stopSingleStation(stationId)
                }
            }
            else -> {
                if (activeJobs.isNotEmpty()) {
                    val notif = buildCurrentNotification()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        startForeground(NOTIFICATION_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                    } else {
                        startForeground(NOTIFICATION_ID, notif)
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        if (wakeLock == null) {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RadioMuziek:MassRecordingWakeLock").apply {
                acquire(8 * 3600_000L) // Veiligheidsmaximum 8 uur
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

    private fun startMassRecording(stationIds: List<String>) {
        if (stationIds.isEmpty()) {
            if (activeJobs.isEmpty()) {
                cleanupAndStop()
            }
            return
        }

        acquireWakeLock()
        if (sessionStartEpochMs == 0L) {
            sessionStartEpochMs = System.currentTimeMillis()
        }
        MassRecordingManager.startSession(sessionStartEpochMs)

        for (id in stationIds) {
            if (!activeJobs.containsKey(id)) {
                val station = RadioCatalog.findById(id) ?: RadioCatalog.findByUrl(id)
                if (station != null) {
                    launchStationRecording(station)
                } else {
                    Log.w(TAG, "Zender niet gevonden in catalogus voor massa-opname: $id")
                }
            }
        }

        updateNotification()
    }

    private fun startSingleStation(stationId: String) {
        if (activeJobs.containsKey(stationId)) return

        val station = RadioCatalog.findById(stationId) ?: RadioCatalog.findByUrl(stationId)
        if (station == null) {
            Log.w(TAG, "Zender niet gevonden: $stationId")
            if (activeJobs.isEmpty()) {
                cleanupAndStop()
            }
            return
        }

        acquireWakeLock()
        if (sessionStartEpochMs == 0L) {
            sessionStartEpochMs = System.currentTimeMillis()
        }
        MassRecordingManager.startSession(sessionStartEpochMs)

        launchStationRecording(station)
        updateNotification()
    }

    private fun launchStationRecording(station: RadioStation) {
        val stationId = station.id
        activeStationNames[stationId] = station.name

        val job = serviceScope.launch {
            recordStationStream(station)
        }
        activeJobs[stationId] = job
    }

    private suspend fun recordStationStream(station: RadioStation) {
        val stationId = station.id
        val stationName = station.name
        val startTime = System.currentTimeMillis()

        // Bepaal de stream-URL conform de bitrate-voorkeur van de gebruiker
        val bitratePref = PreferencesRepository.getInstance(applicationContext).getBitratePreference()
        val streamUrl = StreamVariantSelector.selectStreamUrl(station, bitratePref)

        // Schrijf naar app-externe opslag (/Android/data/.../files/Opnames)
        val outputDir = getExternalFilesDir("Opnames") ?: File(filesDir, "Opnames")
        if (!outputDir.exists()) {
            outputDir.mkdirs()
        }

        val stationSlug = RecordingUtils.toSlug(stationName)
        val tempFile = File(outputDir, "${stationSlug}_${startTime}_${UUID.randomUUID().toString().take(6)}.part")

        MassRecordingManager.updateStation(
            StationRecordingProgress(
                stationId = stationId,
                stationName = stationName,
                streamUrl = streamUrl,
                status = StationRecordingStatus.CONNECTING,
                startEpochMs = startTime,
                durationMs = 0L,
                bytesRecorded = 0L
            )
        )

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
                Log.w(TAG, "Zender $stationName gaf respons HTTP $code")
            } else {
                inputStream = conn.inputStream
                outputStream = FileOutputStream(tempFile)

                MassRecordingManager.updateStation(
                    StationRecordingProgress(
                        stationId = stationId,
                        stationName = stationName,
                        streamUrl = streamUrl,
                        status = StationRecordingStatus.RECORDING,
                        startEpochMs = startTime,
                        durationMs = 0L,
                        bytesRecorded = 0L
                    )
                )

                val buffer = ByteArray(8192)
                var read: Int
                var lastProgressTime = System.currentTimeMillis()

                while (coroutineContext.isActive && activeJobs.containsKey(stationId)) {
                    read = inputStream.read(buffer)
                    if (read == -1) break
                    outputStream.write(buffer, 0, read)
                    bytesTotal += read

                    val now = System.currentTimeMillis()
                    if (now - lastProgressTime >= 1000L) {
                        lastProgressTime = now
                        MassRecordingManager.updateProgress(stationId, now - startTime, bytesTotal)
                    }
                }
                outputStream.flush()
            }
        } catch (e: CancellationException) {
            // Normaal gestopt door gebruiker
        } catch (e: Exception) {
            Log.e(TAG, "Fout tijdens massa-opname van $stationName", e)
            hasError = true
            errorMessage = e.message ?: getString(R.string.station_add_error_connection_failed, "")
        } finally {
            try { outputStream?.close() } catch (_: Exception) {}
            try { inputStream?.close() } catch (_: Exception) {}
            try { conn?.disconnect() } catch (_: Exception) {}
        }

        // Afronden en opslaan van het bestand
        val finalDuration = (System.currentTimeMillis() - startTime).coerceAtLeast(0L)
        var finalFilePath: String? = null

        if (bytesTotal > 0L && tempFile.exists()) {
            val finalFilename = RecordingUtils.generateFilename(
                stationName = stationName,
                programTitle = "massa",
                startEpochMs = startTime,
                codecOrUrl = station.codec.ifEmpty { streamUrl }
            )
            var finalFile = File(outputDir, finalFilename)
            if (finalFile.exists()) {
                finalFile = File(outputDir, "${finalFile.nameWithoutExtension}_${System.currentTimeMillis()}.${finalFile.extension}")
            }

            val renamed = tempFile.renameTo(finalFile)
            if (renamed) {
                finalFilePath = finalFile.absolutePath
                val ext = RecordingUtils.detectExtension(station.codec, streamUrl)
                val mimeType = RecordingUtils.detectMimeType(ext)

                // Indexeer bestand in Android MediaStore
                try {
                    MediaScannerConnection.scanFile(
                        applicationContext,
                        arrayOf(finalFile.absolutePath),
                        arrayOf(mimeType),
                        null
                    )
                } catch (_: Exception) {}

                val recordedFile = RecordedFile(
                    id = finalFile.absolutePath.hashCode().toString(),
                    title = "$stationName - Massa-opname",
                    stationName = stationName,
                    filePath = finalFile.absolutePath,
                    uriString = Uri.fromFile(finalFile).toString(),
                    dateEpochMs = startTime,
                    durationMs = finalDuration,
                    sizeBytes = bytesTotal
                )
                RecordingRepository.getInstance(applicationContext).setLastRecordedFile(recordedFile)
            } else {
                finalFilePath = tempFile.absolutePath
            }
        } else {
            tempFile.delete()
        }

        val finalStatus = if (hasError && bytesTotal == 0L) {
            StationRecordingStatus.ERROR
        } else {
            StationRecordingStatus.STOPPED
        }

        MassRecordingManager.updateStation(
            StationRecordingProgress(
                stationId = stationId,
                stationName = stationName,
                streamUrl = streamUrl,
                status = finalStatus,
                startEpochMs = startTime,
                durationMs = finalDuration,
                bytesRecorded = bytesTotal,
                filePath = finalFilePath,
                errorMessage = errorMessage
            )
        )

        onStationFinished(stationId)
    }

    private fun onStationFinished(stationId: String) {
        activeJobs.remove(stationId)
        activeStationNames.remove(stationId)

        if (activeJobs.isEmpty()) {
            cleanupAndStop()
        } else {
            updateNotification()
        }
    }

    private fun stopSingleStation(stationId: String) {
        val job = activeJobs[stationId]
        if (job != null) {
            job.cancel()
        }
    }

    private fun stopAllRecordings() {
        for ((_, job) in activeJobs) {
            job.cancel()
        }
        activeJobs.clear()
        activeStationNames.clear()
        MassRecordingManager.stopAll()
        cleanupAndStop()
    }

    private fun cleanupAndStop() {
        releaseWakeLock()
        sessionStartEpochMs = 0L

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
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
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile) RadioMuziek/2.5.0")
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

    private fun updateNotification() {
        val activeCount = activeJobs.size
        if (activeCount == 0) return

        val notification = buildCurrentNotification()
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildCurrentNotification(): Notification {
        val activeCount = activeJobs.size
        val names = activeStationNames.values.joinToString(", ")
        val text = if (names.isNotEmpty()) names else getString(R.string.mass_recording_notification_text, activeCount)
        return buildNotification(
            title = getString(R.string.mass_recording_notification_title),
            text = text,
            activeCount = activeCount
        )
    }

    private fun buildNotification(title: String, text: String, activeCount: Int): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopAllIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MassRecordingService::class.java).apply {
                action = ACTION_STOP_MASS_RECORDING
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setGroup(nl.jelle.radiomuziek.service.RadioMediaNotificationProvider.NOTIFICATION_GROUP_RECORDINGS)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
            .setContentIntent(contentIntent)
            .addAction(
                android.R.drawable.ic_media_pause,
                getString(R.string.mass_recording_notification_stop_all),
                stopAllIntent
            )

        if (sessionStartEpochMs > 0L) {
            builder.setUsesChronometer(true)
            builder.setWhen(sessionStartEpochMs)
        }

        if (activeCount > 1) {
            builder.setSubText(getString(R.string.mass_recording_active_count, activeCount))
        }

        return builder.build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.mass_recording_notification_channel)
            val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_LOW).apply {
                description = "Meldingen tijdens het gelijktijdig opnemen van meerdere radiozenders"
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        for ((_, job) in activeJobs) {
            job.cancel()
        }
        activeJobs.clear()
        activeStationNames.clear()
        serviceScope.cancel()
        releaseWakeLock()
        super.onDestroy()
    }
}
