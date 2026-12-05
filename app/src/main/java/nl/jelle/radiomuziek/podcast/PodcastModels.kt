package nl.jelle.radiomuziek.podcast

import nl.jelle.radiomuziek.R

/**
 * Status van een gedownloade podcastaflevering.
 */
enum class PodcastDownloadStatus {
    NOT_DOWNLOADED,
    QUEUED,
    DOWNLOADING,
    DOWNLOADED,
    ERROR
}

/**
 * Voortgangsstatus van een actieve of voltooide podcastdownload.
 */
data class PodcastDownloadProgress(
    val episodeId: String,
    val podcastId: String,
    val status: PodcastDownloadStatus,
    val progressPercent: Int = 0,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val errorMessage: String? = null,
    val localUri: String? = null
)

/**
 * Categorieën voor het filteren en verkennen van publieke podcasts.
 */
enum class PodcastCategory(
    val labelResId: Int,
    val searchTerms: List<String>
) {
    ALL(R.string.podcast_cat_all, listOf("podcast", "top")),
    NEWS(R.string.podcast_cat_news, listOf("news", "politics", "current affairs")),
    CULTURE(R.string.podcast_cat_culture, listOf("culture", "society", "arts")),
    SCIENCE(R.string.podcast_cat_science, listOf("science", "technology", "tech")),
    STORIES(R.string.podcast_cat_stories, listOf("stories", "history", "true crime")),
    MUSIC(R.string.podcast_cat_music, listOf("music", "classical", "pop")),
    SPORTS(R.string.podcast_cat_sports, listOf("sports", "football", "soccer")),
    COMEDY(R.string.podcast_cat_comedy, listOf("comedy", "humor"))
}

/**
 * Datamodel voor een podcastkanaal uit de catalogus of zoekopdracht.
 */
data class Podcast(
    val id: String,
    val title: String,
    val author: String,
    val description: String,
    val feedUrl: String,
    val artworkUrl: String? = null,
    val genre: String = "",
    val episodeCount: Int = 0,
    // Runtime-velden, niet opgeslagen in catalog maar gevuld vanuit PreferencesRepository
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    // Abonnementsinstellingen: gelden alleen voor opgeslagen podcasts
    val autoDownloadEnabled: Boolean = false,
    val autoDownloadCount: Int = 3,
    val autoDownloadWifiOnly: Boolean = true,
    val notificationsEnabled: Boolean = true
)

/**
 * Datamodel voor een aflevering van een podcast.
 */
data class PodcastEpisode(
    val id: String,
    val podcastId: String,
    val podcastTitle: String,
    val title: String,
    val description: String,
    val pubDate: String,
    val pubDateEpochMs: Long = 0L,
    val duration: String = "",
    val durationMs: Long = 0L,
    val audioUrl: String,
    val enclosureLength: Long = 0L,
    val artworkUrl: String? = null,
    val localUri: String? = null,
    val downloadStatus: PodcastDownloadStatus = PodcastDownloadStatus.NOT_DOWNLOADED,
    /** Afspeelpositie in ms, 0 = nog niet begonnen. */
    val playbackPositionMs: Long = 0L,
    /** Totale duur in ms zoals gemeten door de speler (nauwkeuriger dan de feed). */
    val playbackDurationMs: Long = 0L,
    /** true zodra de aflevering als volledig beluisterd is gemarkeerd. */
    val isPlayed: Boolean = false
)
