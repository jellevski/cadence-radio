package nl.jelle.radiomuziek.podcast

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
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
        private val KEY_DOWNLOADED_EPISODES = stringPreferencesKey("pref_downloaded_podcast_episodes_json")

        @Volatile
        private var INSTANCE: PodcastRepository? = null

        fun getInstance(context: Context): PodcastRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PodcastRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    // In-memory feedcache (podcastId -> lijst met afleveringen + timestamp)
    private val feedCache = ConcurrentHashMap<String, Pair<Long, List<PodcastEpisode>>>()
    private val CACHE_TTL_MS = 10 * 60 * 1000L // 10 minuten

    // In-memory cache voor gedownloade afleveringen om dure herhaalde DataStore-toegang te voorkomen
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val downloadedEpisodesCache = ConcurrentHashMap<String, PodcastEpisode>()
    @Volatile
    private var isDownloadsCacheInitialized = false

    /**
     * Flow met alle lokaal opgeslagen/gedownloade podcastafleveringen.
     * LET OP: deze moet VÓÓR het init-blok staan, anders is hij nog null wanneer
     * de init-coroutine hem collect (race -> NullPointerException).
     */
    val downloadedEpisodesFlow: Flow<List<PodcastEpisode>> = context.dataStore.data.map { preferences ->
        val rawJson = preferences[KEY_DOWNLOADED_EPISODES]
        deserializeEpisodes(rawJson)
    }

    init {
        scope.launch {
            downloadedEpisodesFlow.collect { list ->
                downloadedEpisodesCache.clear()
                for (ep in list) {
                    downloadedEpisodesCache[ep.id] = ep
                }
                isDownloadsCacheInitialized = true
            }
        }
    }

    suspend fun getDownloadedEpisodes(): List<PodcastEpisode> = withContext(Dispatchers.IO) {
        val preferences = context.dataStore.data.first()
        val rawJson = preferences[KEY_DOWNLOADED_EPISODES]
        val episodes = deserializeEpisodes(rawJson)
        // Werk ook de in-memory map bij indien nog niet geïnitialiseerd
        if (!isDownloadsCacheInitialized) {
            downloadedEpisodesCache.clear()
            for (ep in episodes) {
                downloadedEpisodesCache[ep.id] = ep
            }
            isDownloadsCacheInitialized = true
        }
        episodes
    }

    /**
     * Haalt de gedownloade afleveringen ÉÉN keer op en bewaart deze in het geheugen
     * als ID-mapping, zodat afleveringenlijsten zonder herhaalde DataStore-lezingen
     * kunnen worden verrijkt.
     */
    suspend fun getDownloadedEpisodesMap(): Map<String, PodcastEpisode> = withContext(Dispatchers.IO) {
        if (!isDownloadsCacheInitialized) {
            getDownloadedEpisodes()
        }
        downloadedEpisodesCache
    }

    /**
     * Slaat een voltooide download op in DataStore en de geheugencache.
     */
    suspend fun saveDownloadedEpisode(episode: PodcastEpisode) = withContext(Dispatchers.IO) {
        val updatedEpisode = episode.copy(downloadStatus = PodcastDownloadStatus.DOWNLOADED)
        downloadedEpisodesCache[episode.id] = updatedEpisode

        val current = getDownloadedEpisodes().toMutableList()
        val index = current.indexOfFirst { it.id == episode.id }

        if (index >= 0) {
            current[index] = updatedEpisode
        } else {
            current.add(0, updatedEpisode)
        }

        context.dataStore.edit { preferences ->
            preferences[KEY_DOWNLOADED_EPISODES] = serializeEpisodes(current)
        }

        // Cache bijwerken
        feedCache[episode.podcastId]?.let { (timestamp, cachedEpisodes) ->
            val updated = cachedEpisodes.map {
                if (it.id == episode.id) updatedEpisode else it
            }
            feedCache[episode.podcastId] = Pair(timestamp, updated)
        }
    }

    /**
     * Verwijdert een gedownloade aflevering fysiek van opslag en uit DataStore.
     */
    suspend fun deleteDownloadedEpisode(episodeId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            downloadedEpisodesCache.remove(episodeId)
            val current = getDownloadedEpisodes().toMutableList()
            val target = current.find { it.id == episodeId } ?: return@withContext false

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

            current.removeAll { it.id == episodeId }

            context.dataStore.edit { preferences ->
                preferences[KEY_DOWNLOADED_EPISODES] = serializeEpisodes(current)
            }

            // Cache bijwerken
            feedCache[target.podcastId]?.let { (timestamp, cachedEpisodes) ->
                val updated = cachedEpisodes.map {
                    if (it.id == episodeId) it.copy(downloadStatus = PodcastDownloadStatus.NOT_DOWNLOADED, localUri = null) else it
                }
                feedCache[target.podcastId] = Pair(timestamp, updated)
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
        val cached = feedCache[podcastId] ?: loadDiskCache(podcastId)?.also { feedCache[podcastId] = it }
        cached?.second?.let { enrichWithDownloads(it) }
    }

    /**
     * Controleert of de cache nog binnen de TTL valt.
     */
    fun isCacheFresh(podcastId: String): Boolean {
        val mem = feedCache[podcastId]
        if (mem != null) {
            return (System.currentTimeMillis() - mem.first) < CACHE_TTL_MS
        }
        val disk = loadDiskCache(podcastId) ?: return false
        feedCache[podcastId] = disk
        return (System.currentTimeMillis() - disk.first) < CACHE_TTL_MS
    }

    /**
     * Stale-while-revalidate Flow:
     * 1. Toont direct gecachte afleveringen indien beschikbaar.
     * 2. Als de cache verouderd is of herladen geforceerd wordt, draait een netwerkverversing op de achtergrond.
     * 3. Bij succes worden de nieuwe afleveringen getoond.
     * 4. Bij netwerkfout blijft de gecachte data behouden en wordt de fout meegegeven.
     */
    fun getEpisodesFlow(
        podcast: Podcast,
        forceRefresh: Boolean = false,
        maxEpisodes: Int = PodcastFeedParser.DEFAULT_MAX_EPISODES
    ): Flow<FeedResult> = flow {
        val now = System.currentTimeMillis()
        val cached = feedCache[podcast.id] ?: withContext(Dispatchers.IO) { loadDiskCache(podcast.id) }?.also { feedCache[podcast.id] = it }
        val isFresh = cached != null && (now - cached.first) < CACHE_TTL_MS

        if (cached != null) {
            val enrichedCached = withContext(Dispatchers.IO) { enrichWithDownloads(cached.second) }
            val needsRefresh = forceRefresh || !isFresh
            emit(
                FeedResult(
                    episodes = enrichedCached,
                    isFromCache = true,
                    isRefreshing = needsRefresh,
                    error = null
                )
            )
            if (!needsRefresh) {
                return@flow
            }
        }

        try {
            val freshEpisodes = withContext(Dispatchers.IO) { fetchFromNetwork(podcast, maxEpisodes) }
            if (freshEpisodes.isNotEmpty()) {
                val updateTime = System.currentTimeMillis()
                feedCache[podcast.id] = Pair(updateTime, freshEpisodes)
                withContext(Dispatchers.IO) { saveDiskCache(podcast.id, updateTime, freshEpisodes) }
                val enrichedFresh = withContext(Dispatchers.IO) { enrichWithDownloads(freshEpisodes) }
                emit(
                    FeedResult(
                        episodes = enrichedFresh,
                        isFromCache = false,
                        isRefreshing = false,
                        error = null
                    )
                )
            } else if (cached != null) {
                emit(
                    FeedResult(
                        episodes = withContext(Dispatchers.IO) { enrichWithDownloads(cached.second) },
                        isFromCache = true,
                        isRefreshing = false,
                        error = null
                    )
                )
            } else {
                emit(
                    FeedResult(
                        episodes = emptyList(),
                        isFromCache = false,
                        isRefreshing = false,
                        error = null
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Netwerkfout bij ophalen podcast feed voor ${podcast.title}", e)
            if (cached != null) {
                emit(
                    FeedResult(
                        episodes = withContext(Dispatchers.IO) { enrichWithDownloads(cached.second) },
                        isFromCache = true,
                        isRefreshing = false,
                        error = e
                    )
                )
            } else {
                val fallbackList = getDownloadedEpisodes().filter { it.podcastId == podcast.id }
                if (fallbackList.isNotEmpty()) {
                    emit(
                        FeedResult(
                            episodes = withContext(Dispatchers.IO) { enrichWithDownloads(fallbackList) },
                            isFromCache = true,
                            isRefreshing = false,
                            error = e
                        )
                    )
                } else {
                    emit(
                        FeedResult(
                            episodes = emptyList(),
                            isFromCache = false,
                            isRefreshing = false,
                            error = e
                        )
                    )
                }
            }
        }
    }

    /**
     * Haalt afleveringen op voor een podcast via diens RSS feed-URL.
     * Koppelt gedownloade status aan de afleveringen.
     */
    suspend fun fetchEpisodes(
        podcast: Podcast,
        forceRefresh: Boolean = false,
        maxEpisodes: Int = PodcastFeedParser.DEFAULT_MAX_EPISODES
    ): List<PodcastEpisode> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cached = feedCache[podcast.id] ?: loadDiskCache(podcast.id)?.also { feedCache[podcast.id] = it }

        if (!forceRefresh && cached != null && (now - cached.first) < CACHE_TTL_MS) {
            return@withContext enrichWithDownloads(cached.second)
        }

        try {
            val fresh = fetchFromNetwork(podcast, maxEpisodes)
            if (fresh.isNotEmpty()) {
                feedCache[podcast.id] = Pair(now, fresh)
                withContext(Dispatchers.IO) { saveDiskCache(podcast.id, now, fresh) }
                return@withContext enrichWithDownloads(fresh)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Netwerkfout bij ophalen podcast feed voor ${podcast.title}", e)
            if (cached != null) {
                return@withContext enrichWithDownloads(cached.second)
            }
        }

        val fallbackList = cached?.second ?: getDownloadedEpisodes().filter { it.podcastId == podcast.id }
        enrichWithDownloads(fallbackList)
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

    private fun saveDiskCache(podcastId: String, timestamp: Long, episodes: List<PodcastEpisode>) {
        try {
            val file = getCacheFile(podcastId)
            val json = JSONObject().apply {
                put("timestamp", timestamp)
                put("episodes", JSONArray(serializeEpisodes(episodes)))
            }
            file.writeText(json.toString())
        } catch (e: Exception) {
            Log.w(TAG, "Kon feed niet naar schijf cachen: ${e.message}")
        }
    }

    private fun loadDiskCache(podcastId: String): Pair<Long, List<PodcastEpisode>>? {
        try {
            val file = getCacheFile(podcastId)
            if (!file.exists()) return null
            val content = file.readText()
            if (content.isBlank()) return null
            val json = JSONObject(content)
            val timestamp = json.getLong("timestamp")
            val episodesArray = json.getJSONArray("episodes")
            val episodes = deserializeEpisodes(episodesArray.toString())
            return Pair(timestamp, episodes)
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
