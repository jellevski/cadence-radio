package nl.jelle.radiomuziek.podcast

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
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
import nl.jelle.radiomuziek.recording.RecordingUtils
import nl.jelle.radiomuziek.ui.MainActivity
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Foreground Service voor het betrouwbaar downloaden van podcastafleveringen naar
 * lokale apparaatopslag (/sdcard/Music/Podcasts of app-opslag) met progressieve notificatie.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PodcastDownloadService : Service() {

    companion object {
        private const val TAG = "PodcastDownloadService"
        const val CHANNEL_ID = "radiomuziek_podcast_download_channel"
        const val NOTIFICATION_ID = 2101

        const val ACTION_START_DOWNLOAD = "nl.jelle.radiomuziek.podcast.ACTION_START_DOWNLOAD"
        const val ACTION_CANCEL_DOWNLOAD = "nl.jelle.radiomuziek.podcast.ACTION_CANCEL_DOWNLOAD"

        const val EXTRA_EPISODE_ID = "extra_episode_id"
        const val EXTRA_EPISODE_TITLE = "extra_episode_title"
        const val EXTRA_EPISODE_URL = "extra_episode_url"
        const val EXTRA_EPISODE_DURATION = "extra_episode_duration"
        const val EXTRA_EPISODE_DURATION_MS = "extra_episode_duration_ms"
        const val EXTRA_EPISODE_PUBDATE = "extra_episode_pubdate"
        const val EXTRA_EPISODE_PUBDATE_MS = "extra_episode_pubdate_ms"
        const val EXTRA_EPISODE_DESC = "extra_episode_desc"
        const val EXTRA_EPISODE_ARTWORK = "extra_episode_artwork"
        const val EXTRA_PODCAST_ID = "extra_podcast_id"
        const val EXTRA_PODCAST_TITLE = "extra_podcast_title"
        const val EXTRA_PODCAST_AUTHOR = "extra_podcast_author"
        const val EXTRA_PODCAST_FEED = "extra_podcast_feed"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private var wakeLock: PowerManager.WakeLock? = null
    private lateinit var notificationManager: NotificationManager
    private lateinit var repository: PodcastRepository

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        repository = PodcastRepository.getInstance(this)
        createNotificationChannel()

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "radiomuziek:podcast_download_lock").apply {
            setReferenceCounted(false)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        when (action) {
            ACTION_START_DOWNLOAD -> {
                val episodeId = intent.getStringExtra(EXTRA_EPISODE_ID) ?: return START_NOT_STICKY
                val episodeTitle = intent.getStringExtra(EXTRA_EPISODE_TITLE) ?: "Aflevering"
                val audioUrl = intent.getStringExtra(EXTRA_EPISODE_URL) ?: return START_NOT_STICKY
                val podcastId = intent.getStringExtra(EXTRA_PODCAST_ID) ?: ""
                val podcastTitle = intent.getStringExtra(EXTRA_PODCAST_TITLE) ?: "Podcast"
                val podcastAuthor = intent.getStringExtra(EXTRA_PODCAST_AUTHOR) ?: ""
                val duration = intent.getStringExtra(EXTRA_EPISODE_DURATION) ?: ""
                val durationMs = intent.getLongExtra(EXTRA_EPISODE_DURATION_MS, 0L)
                val pubDate = intent.getStringExtra(EXTRA_EPISODE_PUBDATE) ?: ""
                val pubDateMs = intent.getLongExtra(EXTRA_EPISODE_PUBDATE_MS, 0L)
                val description = intent.getStringExtra(EXTRA_EPISODE_DESC) ?: ""
                val artwork = intent.getStringExtra(EXTRA_EPISODE_ARTWORK)

                // Foreground MOET onmiddellijk worden gestart om crashes te voorkomen
                val initialNotification = buildDownloadNotification(
                    title = episodeTitle,
                    text = getString(R.string.podcast_downloading_from, podcastTitle),
                    progress = 0,
                    indeterminate = true,
                    episodeId = episodeId
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIFICATION_ID, initialNotification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                } else {
                    startForeground(NOTIFICATION_ID, initialNotification)
                }

                startDownloadJob(
                    episodeId = episodeId,
                    episodeTitle = episodeTitle,
                    audioUrl = audioUrl,
                    podcastId = podcastId,
                    podcastTitle = podcastTitle,
                    podcastAuthor = podcastAuthor,
                    duration = duration,
                    durationMs = durationMs,
                    pubDate = pubDate,
                    pubDateMs = pubDateMs,
                    description = description,
                    artwork = artwork
                )
            }
            ACTION_CANCEL_DOWNLOAD -> {
                val episodeId = intent.getStringExtra(EXTRA_EPISODE_ID)
                if (episodeId != null) {
                    cancelDownloadJob(episodeId)
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun startDownloadJob(
        episodeId: String,
        episodeTitle: String,
        audioUrl: String,
        podcastId: String,
        podcastTitle: String,
        podcastAuthor: String,
        duration: String,
        durationMs: Long,
        pubDate: String,
        pubDateMs: Long,
        description: String,
        artwork: String?
    ) {
        if (activeJobs.containsKey(episodeId)) return

        wakeLock?.acquire(1800_000L) // 30 minuten max

        val job = serviceScope.launch {
            var tempFile: File? = null
            var connection: HttpURLConnection? = null

            try {
                PodcastDownloadManager.updateProgress(
                    PodcastDownloadProgress(
                        episodeId = episodeId,
                        podcastId = podcastId,
                        status = PodcastDownloadStatus.DOWNLOADING,
                        progressPercent = 0
                    )
                )

                val url = URL(audioUrl)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 12000
                    readTimeout = 20000
                    setRequestProperty("User-Agent", "RadioMuziekApp/2.7.0")
                }

                val responseCode = connection.responseCode
                if (responseCode !in 200..299) {
                    throw IllegalStateException("Server gaf statuscode $responseCode")
                }

                val totalLength = connection.contentLengthLong

                // Tijdelijk part bestand
                val tempDir = cacheDir
                val safeSlug = RecordingUtils.toSlug(episodeTitle).take(40)
                tempFile = File(tempDir, "podcast_${podcastId}_${safeSlug}_${System.currentTimeMillis()}.part")

                var bytesReadTotal = 0L
                var lastProgressPercent = 0
                var lastNotificationUpdateMs = System.currentTimeMillis()

                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        var n: Int

                        while (input.read(buffer).also { n = it } != -1) {
                            if (!isActive) {
                                throw InterruptedException("Download geannuleerd")
                            }
                            output.write(buffer, 0, n)
                            bytesReadTotal += n

                            val percent = if (totalLength > 0L) {
                                ((bytesReadTotal * 100L) / totalLength).toInt().coerceIn(0, 100)
                            } else {
                                -1
                            }

                            val now = System.currentTimeMillis()
                            if (percent != lastProgressPercent || (now - lastNotificationUpdateMs) > 1000L) {
                                lastProgressPercent = percent
                                lastNotificationUpdateMs = now

                                PodcastDownloadManager.updateProgress(
                                    PodcastDownloadProgress(
                                        episodeId = episodeId,
                                        podcastId = podcastId,
                                        status = PodcastDownloadStatus.DOWNLOADING,
                                        progressPercent = if (percent >= 0) percent else 0,
                                        bytesDownloaded = bytesReadTotal,
                                        totalBytes = totalLength
                                    )
                                )

                                val notification = buildDownloadNotification(
                                    title = episodeTitle,
                                    text = if (percent >= 0) "$percent% • $podcastTitle" else "${RecordingUtils.formatBytes(bytesReadTotal)} • $podcastTitle",
                                    progress = if (percent >= 0) percent else 0,
                                    indeterminate = percent < 0,
                                    episodeId = episodeId
                                )
                                notificationManager.notify(NOTIFICATION_ID, notification)
                            }
                        }
                        output.flush()
                    }
                }

                // Opslaan in permanente opslag
                val savedUri = saveToPermanentStorage(
                    tempFile = tempFile,
                    episodeTitle = episodeTitle,
                    podcastTitle = podcastTitle,
                    podcastAuthor = podcastAuthor,
                    audioUrl = audioUrl
                )

                if (savedUri != null) {
                    val downloadedEpisode = PodcastEpisode(
                        id = episodeId,
                        podcastId = podcastId,
                        podcastTitle = podcastTitle,
                        title = episodeTitle,
                        description = description,
                        pubDate = pubDate,
                        pubDateEpochMs = pubDateMs,
                        duration = duration,
                        durationMs = durationMs,
                        audioUrl = audioUrl,
                        enclosureLength = bytesReadTotal,
                        artworkUrl = artwork,
                        localUri = savedUri.toString(),
                        downloadStatus = PodcastDownloadStatus.DOWNLOADED
                    )

                    repository.saveDownloadedEpisode(downloadedEpisode)

                    PodcastDownloadManager.updateProgress(
                        PodcastDownloadProgress(
                            episodeId = episodeId,
                            podcastId = podcastId,
                            status = PodcastDownloadStatus.DOWNLOADED,
                            progressPercent = 100,
                            bytesDownloaded = bytesReadTotal,
                            totalBytes = bytesReadTotal,
                            localUri = savedUri.toString()
                        )
                    )
                } else {
                    throw IllegalStateException("Kon gedownload bestand niet opslaan naar permanente opslag")
                }

            } catch (e: Exception) {
                if (e !is InterruptedException) {
                    Log.e(TAG, "Download mislukt voor $episodeTitle", e)
                    PodcastDownloadManager.updateProgress(
                        PodcastDownloadProgress(
                            episodeId = episodeId,
                            podcastId = podcastId,
                            status = PodcastDownloadStatus.ERROR,
                            errorMessage = e.message ?: "Downloadfout"
                        )
                    )
                }
            } finally {
                connection?.disconnect()
                tempFile?.let { if (it.exists()) it.delete() }
                activeJobs.remove(episodeId)

                checkStopSelf()
            }
        }

        activeJobs[episodeId] = job
    }

    private fun cancelDownloadJob(episodeId: String) {
        val job = activeJobs.remove(episodeId)
        job?.cancel()
        PodcastDownloadManager.removeProgress(episodeId)
        checkStopSelf()
    }

    private fun checkStopSelf() {
        if (activeJobs.isEmpty()) {
            try {
                if (wakeLock?.isHeld == true) wakeLock?.release()
            } catch (_: Exception) {}

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            stopSelf()
        }
    }

    private fun saveToPermanentStorage(
        tempFile: File,
        episodeTitle: String,
        podcastTitle: String,
        podcastAuthor: String,
        audioUrl: String
    ): Uri? {
        val ext = RecordingUtils.detectExtension(audioUrl, audioUrl)
        val mimeType = RecordingUtils.detectMimeType(ext)
        val safePodcastSlug = RecordingUtils.toSlug(podcastTitle)
        val safeEpisodeSlug = RecordingUtils.toSlug(episodeTitle)
        val fileName = "${safePodcastSlug}_${safeEpisodeSlug}_${System.currentTimeMillis()}.$ext"

        // 1. Probeer eerst MediaStore Audio (Music/Podcasts)
        try {
            val contentValues = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.TITLE, episodeTitle)
                put(MediaStore.Audio.Media.ALBUM, podcastTitle)
                put(MediaStore.Audio.Media.ARTIST, podcastAuthor.ifBlank { podcastTitle })
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/Podcasts")
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }

            val uri = contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                contentResolver.openOutputStream(uri)?.use { outStream ->
                    tempFile.inputStream().use { inStream ->
                        inStream.copyTo(outStream)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Audio.Media.IS_PENDING, 0)
                    contentResolver.update(uri, contentValues, null, null)
                }
                return uri
            }
        } catch (e: Exception) {
            Log.w(TAG, "MediaStore opslag voor podcast mislukt, val terug op app-opslag", e)
        }

        // 2. Terugval op getExternalFilesDir("Podcasts")
        try {
            val fallbackDir = getExternalFilesDir("Podcasts") ?: File(filesDir, "Podcasts")
            if (!fallbackDir.exists()) fallbackDir.mkdirs()
            val targetFile = File(fallbackDir, fileName)
            tempFile.copyTo(targetFile, overwrite = true)
            return Uri.fromFile(targetFile)
        } catch (e: Exception) {
            Log.e(TAG, "Fallback opslag podcast mislukt", e)
            return null
        }
    }

    private fun buildDownloadNotification(
        title: String,
        text: String,
        progress: Int,
        indeterminate: Boolean,
        episodeId: String
    ) = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.stat_sys_download)
        .setContentTitle(title)
        .setContentText(text)
        .setProgress(100, progress, indeterminate)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setContentIntent(
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
        .addAction(
            android.R.drawable.ic_menu_close_clear_cancel,
            getString(R.string.podcast_cancel_download),
            PendingIntent.getService(
                this,
                episodeId.hashCode(),
                Intent(this, PodcastDownloadService::class.java).apply {
                    action = ACTION_CANCEL_DOWNLOAD
                    putExtra(EXTRA_EPISODE_ID, episodeId)
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
        .build()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.podcast_download_channel)
            val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_LOW).apply {
                description = "Meldingen tijdens het downloaden van podcastafleveringen"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {}
        super.onDestroy()
    }
}
