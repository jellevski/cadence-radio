package nl.jelle.radiomuziek.podcast

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Centrale singleton voor het beheren en observeren van actieve podcastdownloads.
 * Verbindt de achtergrondservice [PodcastDownloadService] met de UI.
 */
object PodcastDownloadManager {

    private val _downloadProgressMap = MutableStateFlow<Map<String, PodcastDownloadProgress>>(emptyMap())
    val downloadProgressMap: StateFlow<Map<String, PodcastDownloadProgress>> = _downloadProgressMap.asStateFlow()

    private val activeProgressInternal = ConcurrentHashMap<String, PodcastDownloadProgress>()

    /**
     * Start een download via [PodcastDownloadService].
     */
    fun startDownload(context: Context, episode: PodcastEpisode, podcast: Podcast) {
        val initialProgress = PodcastDownloadProgress(
            episodeId = episode.id,
            podcastId = podcast.id,
            status = PodcastDownloadStatus.QUEUED,
            progressPercent = 0,
            bytesDownloaded = 0L,
            totalBytes = episode.enclosureLength
        )
        updateProgress(initialProgress)

        val intent = Intent(context, PodcastDownloadService::class.java).apply {
            action = PodcastDownloadService.ACTION_START_DOWNLOAD
            putExtra(PodcastDownloadService.EXTRA_EPISODE_ID, episode.id)
            putExtra(PodcastDownloadService.EXTRA_EPISODE_TITLE, episode.title)
            putExtra(PodcastDownloadService.EXTRA_EPISODE_URL, episode.audioUrl)
            putExtra(PodcastDownloadService.EXTRA_EPISODE_DURATION, episode.duration)
            putExtra(PodcastDownloadService.EXTRA_EPISODE_DURATION_MS, episode.durationMs)
            putExtra(PodcastDownloadService.EXTRA_EPISODE_PUBDATE, episode.pubDate)
            putExtra(PodcastDownloadService.EXTRA_EPISODE_PUBDATE_MS, episode.pubDateEpochMs)
            putExtra(PodcastDownloadService.EXTRA_EPISODE_DESC, episode.description)
            putExtra(PodcastDownloadService.EXTRA_EPISODE_ARTWORK, episode.artworkUrl ?: podcast.artworkUrl)
            putExtra(PodcastDownloadService.EXTRA_PODCAST_ID, podcast.id)
            putExtra(PodcastDownloadService.EXTRA_PODCAST_TITLE, podcast.title)
            putExtra(PodcastDownloadService.EXTRA_PODCAST_AUTHOR, podcast.author)
            putExtra(PodcastDownloadService.EXTRA_PODCAST_FEED, podcast.feedUrl)
        }

        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (_: Exception) {
            updateProgress(
                initialProgress.copy(
                    status = PodcastDownloadStatus.ERROR,
                    errorMessage = "Kon achtergronddownload niet starten"
                )
            )
        }
    }

    /**
     * Annuleert een lopende download.
     */
    fun cancelDownload(context: Context, episodeId: String) {
        val intent = Intent(context, PodcastDownloadService::class.java).apply {
            action = PodcastDownloadService.ACTION_CANCEL_DOWNLOAD
            putExtra(PodcastDownloadService.EXTRA_EPISODE_ID, episodeId)
        }
        try {
            context.startService(intent)
        } catch (_: Exception) {}

        activeProgressInternal.remove(episodeId)
        _downloadProgressMap.value = HashMap(activeProgressInternal)
    }

    /**
     * Werk de voortgang bij vanuit [PodcastDownloadService].
     */
    fun updateProgress(progress: PodcastDownloadProgress) {
        activeProgressInternal[progress.episodeId] = progress
        _downloadProgressMap.value = HashMap(activeProgressInternal)
    }

    /**
     * Verwijdert een downloadstatus (bijvoorbeeld na voltooien of annuleren).
     */
    fun removeProgress(episodeId: String) {
        activeProgressInternal.remove(episodeId)
        _downloadProgressMap.value = HashMap(activeProgressInternal)
    }

    /**
     * Geeft de huidige downloadvoortgang terug voor een aflevering.
     */
    fun getProgress(episodeId: String): PodcastDownloadProgress? {
        return activeProgressInternal[episodeId]
    }
}
