package nl.jelle.radiomuziek.podcast

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import nl.jelle.radiomuziek.data.dataStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Repository voor het ophalen van podcastafleveringen via publieke RSS-feeds
 * en het beheren van lokaal gedownloade afleveringen in Jetpack DataStore.
 */
class PodcastRepository(private val context: Context) {

    companion object {
        private const val TAG = "PodcastRepository"
        private val feedRefreshMutexes = ConcurrentHashMap<String, Mutex>()
        private val feedCacheLock = Any()
        private val KEY_DOWNLOADED_EPISODES = stringPreferencesKey("pref_downloaded_podcast_episodes_json")

        @Volatile
        private var INSTANCE: PodcastRepository? = null

        fun getInstance(context: Context): PodcastRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PodcastRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private data class FeedCacheEntry(
        val timestamp: Long,
        val episodes: List<PodcastEpisode>,
        val requestedLimit: Int,
        val complete: Boolean
    ) {
        fun supports(limit: Int): Boolean = complete || (limit > 0 && limit <= requestedLimit)
    }

    private val feedCache = ConcurrentHashMap<String, FeedCacheEntry>()
    private val CACHE_TTL_MS = 10 * 60 * 1000L // 10 minuten

    // DataStore already caches committed preferences. Derive a single immutable map
    // from that snapshot instead of publishing clear/put or delayed collector snapshots.

    /**
     * Flow met alle lokaal opgeslagen/gedownloade podcastafleveringen.
     */
    val downloadedEpisodesFlow: Flow<List<PodcastEpisode>> = context.dataStore.data.map { preferences ->
        val rawJson = preferences[KEY_DOWNLOADED_EPISODES]
        deserializeEpisodes(rawJson)
    }

    suspend fun getDownloadedEpisodes(): List<PodcastEpisode> = withContext(Dispatchers.IO) {
        val preferences = context.dataStore.data.first()
        deserializeEpisodes(preferences[KEY_DOWNLOADED_EPISODES])
    }

    suspend fun getDownloadedEpisodesMap(): Map<String, PodcastEpisode> =
        getDownloadedEpisodes().associateBy { it.id }

    /**
     * Slaat een voltooide download atomair op in DataStore.
     */
    suspend fun saveDownloadedEpisode(episode: PodcastEpisode) = withContext(Dispatchers.IO) {
        val updatedEpisode = episode.copy(downloadStatus = PodcastDownloadStatus.DOWNLOADED)
        context.dataStore.edit { preferences ->
            val current = deserializeEpisodes(preferences[KEY_DOWNLOADED_EPISODES]).toMutableList()
            val index = current.indexOfFirst { it.id == episode.id }
            if (index >= 0) current[index] = updatedEpisode else current.add(0, updatedEpisode)
            preferences[KEY_DOWNLOADED_EPISODES] = serializeEpisodes(current)
        }
    }

    /**
     * Verwijdert een gedownloade aflevering fysiek van opslag en uit DataStore.
     */
    suspend fun deleteDownloadedEpisode(episodeId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            var removed: PodcastEpisode? = null
            context.dataStore.edit { preferences ->
                val current = deserializeEpisodes(preferences[KEY_DOWNLOADED_EPISODES])
                removed = current.find { it.id == episodeId }
                preferences[KEY_DOWNLOADED_EPISODES] = serializeEpisodes(current.filterNot { it.id == episodeId })
            }
            val target = removed ?: return@withContext false

            // Fysieke bestand verwijderen
            if (!target.localUri.isNullOrBlank()) {
                val uri = Uri.parse(target.localUri)
                if (uri.scheme == "file") {
                    val file = File(uri.path ?: "")
                    if (file.exists()) {
                        file.delete()
                    }
                } else if (uri.scheme == "content") {
                    try {
                        context.contentResolver.delete(uri, null, null)
                    } catch (_: Exception) {}
                }
            }


            true
        } catch (e: Exception) {
            Log.e(TAG, "Fout bij verwijderen podcastdownload", e)
            false
        }
    }

    /**
     * Resultaat-wrapper voor podcast feeds met ondersteuning voor stale-while-revalidate.
     */
    data class FeedResult(
        val episodes: List<PodcastEpisode>,
        val isFromCache: Boolean,
        val isRefreshing: Boolean,
        val error: Throwable? = null
    )

    /**
     * Geeft gecachte afleveringen direct terug indien aanwezig in geheugen of op schijf.
     */
    suspend fun getCachedEpisodes(podcastId: String): List<PodcastEpisode>? = withContext(Dispatchers.IO) {
        readFeedCache(podcastId)?.let { enrichWithDownloads(it.episodes) }
    }

    private fun readFeedCache(podcastId: String): FeedCacheEntry? = synchronized(feedCacheLock) {
        feedCache[podcastId] ?: loadDiskCache(podcastId)?.also { feedCache[podcastId] = it }
    }

    fun isCacheFresh(podcastId: String): Boolean = readFeedCache(podcastId)?.let {
        System.currentTimeMillis() - it.timestamp < CACHE_TTL_MS
    } ?: false

    private fun List<PodcastEpisode>.limited(limit: Int): List<PodcastEpisode> =
        if (limit > 0) take(limit) else this

    // Serialize refresh + publication, so a short query cannot replace a larger
    // inventory or race the matching on-disk completeness metadata.
    private suspend fun refreshFeed(podcast: Podcast, maxEpisodes: Int): List<PodcastEpisode> =
        withContext(Dispatchers.IO) {
            feedRefreshMutexes.getOrPut(podcast.id) { Mutex() }.withLock {
                // Another repository instance may have published a larger inventory
                // since this instance populated its memory cache. Preserve disk capacity.
                val previous = synchronized(feedCacheLock) {
                    loadDiskCache(podcast.id) ?: feedCache[podcast.id]
                }
                val limit = if (maxEpisodes <= 0 || previous?.requestedLimit == 0) 0
                    else maxOf(maxEpisodes, previous?.requestedLimit ?: 0)
                val episodes = fetchFromNetwork(podcast, limit)
                if (episodes.isNotEmpty()) {
                    val entry = FeedCacheEntry(
                        System.currentTimeMillis(), episodes, limit,
                        complete = limit <= 0 || episodes.size < limit
                    )
                    synchronized(feedCacheLock) {
                        saveDiskCache(podcast.id, entry)
                        feedCache[podcast.id] = entry
                    }
                }
                episodes
            }
        }

    /** Stale-while-revalidate, bounded on every emission including fallbacks. */
    fun getEpisodesFlow(
        podcast: Podcast,
        forceRefresh: Boolean = false,
        maxEpisodes: Int = PodcastFeedParser.DEFAULT_MAX_EPISODES
    ): Flow<FeedResult> = flow {
        val cached = withContext(Dispatchers.IO) { readFeedCache(podcast.id) }
        val needsRefresh = forceRefresh || cached == null || !cached.supports(maxEpisodes) ||
            System.currentTimeMillis() - cached.timestamp >= CACHE_TTL_MS
        if (cached != null) {
            emit(FeedResult(enrichWithDownloads(cached.episodes.limited(maxEpisodes)), true, needsRefresh))
            if (!needsRefresh) return@flow
        }
        val result = try {
            val fresh = refreshFeed(podcast, maxEpisodes)
            if (fresh.isNotEmpty()) {
                FeedResult(enrichWithDownloads(fresh.limited(maxEpisodes)), false, false)
            } else {
                FeedResult(enrichWithDownloads(cached?.episodes.orEmpty().limited(maxEpisodes)), cached != null, false)
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Netwerkfout bij ophalen podcast feed voor ${podcast.title}", e)
            val fallback = cached?.episodes ?: getDownloadedEpisodes().filter { it.podcastId == podcast.id }
            FeedResult(enrichWithDownloads(fallback.limited(maxEpisodes)), fallback.isNotEmpty(), false, e)
        }
        // Do not catch downstream collector exceptions and attempt a second emit.
        emit(result)
    }

    suspend fun fetchEpisodes(
        podcast: Podcast,
        forceRefresh: Boolean = false,
        maxEpisodes: Int = PodcastFeedParser.DEFAULT_MAX_EPISODES
    ): List<PodcastEpisode> = withContext(Dispatchers.IO) {
        val cached = readFeedCache(podcast.id)
        if (!forceRefresh && cached != null && cached.supports(maxEpisodes) &&
            System.currentTimeMillis() - cached.timestamp < CACHE_TTL_MS) {
            return@withContext enrichWithDownloads(cached.episodes.limited(maxEpisodes))
        }
        try {
            val fresh = refreshFeed(podcast, maxEpisodes)
            if (fresh.isNotEmpty()) return@withContext enrichWithDownloads(fresh.limited(maxEpisodes))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Netwerkfout bij ophalen podcast feed voor ${podcast.title}", e)
        }
        val fallback = cached?.episodes ?: getDownloadedEpisodes().filter { it.podcastId == podcast.id }
        enrichWithDownloads(fallback.limited(maxEpisodes))
    }

    /**
     * Netwerkoproep met verhoogde timeouts (connect 15s, read 45s) en streaming parsing
     * die afkapt na limit + marge om de app soepel te houden.
     */
    private fun fetchFromNetwork(podcast: Podcast, maxEpisodes: Int): List<PodcastEpisode> {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(podcast.feedUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000 // 15s (verhoogd voor grote feeds / trage mobiele netwerken)
                readTimeout = 45000    // 45s (ruim voldoende voor grote feeds zoals de-dag.xml)
                setRequestProperty("User-Agent", "RadioMuziekApp/3.5.0")
                setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml")
            }

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val parsed = connection.inputStream.use { stream ->
                    PodcastFeedParser.parse(
                        inputStream = stream,
                        podcastId = podcast.id,
                        fallbackTitle = podcast.title,
                        maxEpisodes = maxEpisodes
                    )
                }
                return parsed.episodes
            } else {
                throw java.io.IOException("HTTP ${connection.responseCode} bij ophalen podcastfeed")
            }
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Verrijkt afleveringen met lokale downloadstatus én bewaarde afspeelpositie.
     * Leest de download-mapping ÉÉN keer in het geheugen en mapt per aflevering
     * zonder herhaalde DataStore-toegang.
     */
    suspend fun enrichWithDownloads(episodes: List<PodcastEpisode>): List<PodcastEpisode> {
        if (episodes.isEmpty()) return emptyList()
        val downloads = getDownloadedEpisodesMap()
        val progress = runCatching {
            nl.jelle.radiomuziek.data.PreferencesRepository.getInstance(context).getEpisodeProgress()
        }.getOrDefault(emptyMap())
        return enrichWithDownloads(episodes, downloads, progress)
    }

    /**
     * Zuivere in-memory verrijking met een meegegeven mapping.
     */
    fun enrichWithDownloads(
        episodes: List<PodcastEpisode>,
        downloadsMap: Map<String, PodcastEpisode>,
        progressMap: Map<String, nl.jelle.radiomuziek.data.PreferencesRepository.EpisodeProgress> = emptyMap()
    ): List<PodcastEpisode> {
        if (episodes.isEmpty()) return episodes
        return episodes.map { ep ->
            val downloaded = downloadsMap[ep.id]
            val prog = progressMap[ep.id]
            var result = ep
            if (downloaded != null && !downloaded.localUri.isNullOrBlank()) {
                result = result.copy(
                    downloadStatus = PodcastDownloadStatus.DOWNLOADED,
                    localUri = downloaded.localUri
                )
            }
            if (prog != null) {
                result = result.copy(
                    playbackPositionMs = prog.positionMs,
                    playbackDurationMs = prog.durationMs,
                    isPlayed = prog.isPlayed
                )
            }
            result
        }
    }

    private fun getCacheFile(podcastId: String): File {
        val safeName = podcastId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val dir = File(context.cacheDir, "podcast_feed_cache")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return File(dir, "feed_$safeName.json")
    }

    private fun saveDiskCache(podcastId: String, entry: FeedCacheEntry) {
        try {
            val file = getCacheFile(podcastId)
            val json = JSONObject().apply {
                put("timestamp", entry.timestamp)
                put("requestedLimit", entry.requestedLimit)
                put("complete", entry.complete)
                put("episodes", JSONArray(serializeEpisodes(entry.episodes)))
            }
            val temporary = File(file.parentFile, "${file.name}.tmp")
            temporary.writeText(json.toString())
            if (!temporary.renameTo(file)) throw java.io.IOException("Could not publish feed cache")
        } catch (e: Exception) {
            Log.w(TAG, "Kon feed niet naar schijf cachen: ${e.message}")
        }
    }

    private fun loadDiskCache(podcastId: String): FeedCacheEntry? {
        try {
            val file = getCacheFile(podcastId)
            if (!file.exists()) return null
            val content = file.readText()
            if (content.isBlank()) return null
            val json = JSONObject(content)
            val timestamp = json.getLong("timestamp")
            val episodesArray = json.getJSONArray("episodes")
            val episodes = deserializeEpisodes(episodesArray.toString())
            // Older caches have no completeness proof: a larger request must revalidate.
            return FeedCacheEntry(timestamp, episodes,
                json.optInt("requestedLimit", episodes.size), json.optBoolean("complete", false))
        } catch (e: Exception) {
            Log.w(TAG, "Kon feed niet van schijf laden: ${e.message}")
            return null
        }
    }

    /**
     * Serialiseert de lijst gedownloade afleveringen naar JSON.
     */
    fun serializeEpisodes(episodes: List<PodcastEpisode>): String {
        val array = JSONArray()
        for (ep in episodes) {
            val obj = JSONObject().apply {
                put("id", ep.id)
                put("podcastId", ep.podcastId)
                put("podcastTitle", ep.podcastTitle)
                put("title", ep.title)
                put("description", ep.description)
                put("pubDate", ep.pubDate)
                put("pubDateEpochMs", ep.pubDateEpochMs)
                put("duration", ep.duration)
                put("durationMs", ep.durationMs)
                put("audioUrl", ep.audioUrl)
                put("enclosureLength", ep.enclosureLength)
                if (ep.artworkUrl != null) put("artworkUrl", ep.artworkUrl)
                if (ep.localUri != null) put("localUri", ep.localUri)
                put("downloadStatus", ep.downloadStatus.name)
            }
            array.put(obj)
        }
        return array.toString()
    }

    /**
     * Deserialiseert de JSON-string naar een lijst met [PodcastEpisode].
     */
    fun deserializeEpisodes(rawJson: String?): List<PodcastEpisode> {
        if (rawJson.isNullOrBlank()) return emptyList()
        val list = mutableListOf<PodcastEpisode>()
        try {
            val array = JSONArray(rawJson)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val statusStr = obj.optString("downloadStatus", PodcastDownloadStatus.DOWNLOADED.name)
                val status = try {
                    PodcastDownloadStatus.valueOf(statusStr)
                } catch (_: Exception) {
                    PodcastDownloadStatus.DOWNLOADED
                }

                list.add(
                    PodcastEpisode(
                        id = obj.getString("id"),
                        podcastId = obj.getString("podcastId"),
                        podcastTitle = obj.optString("podcastTitle", "Podcast"),
                        title = obj.getString("title"),
                        description = obj.optString("description", ""),
                        pubDate = obj.optString("pubDate", ""),
                        pubDateEpochMs = obj.optLong("pubDateEpochMs", 0L),
                        duration = obj.optString("duration", ""),
                        durationMs = obj.optLong("durationMs", 0L),
                        audioUrl = obj.getString("audioUrl"),
                        enclosureLength = obj.optLong("enclosureLength", 0L),
                        artworkUrl = if (obj.has("artworkUrl")) obj.getString("artworkUrl") else null,
                        localUri = if (obj.has("localUri")) obj.getString("localUri") else null,
                        downloadStatus = status
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fout bij deserialiseren podcastdownloads", e)
        }
        return list
    }
}
