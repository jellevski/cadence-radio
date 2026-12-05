package nl.jelle.radiomuziek.service

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media.utils.MediaConstants
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaLibraryService.LibraryParams
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.data.MusicRepository
import nl.jelle.radiomuziek.data.PreferencesRepository
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.data.StreamVariantSelector
import nl.jelle.radiomuziek.model.BitratePreference
import nl.jelle.radiomuziek.model.MediaType
import nl.jelle.radiomuziek.model.RadioGroup
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.model.Track
import nl.jelle.radiomuziek.podcast.PodcastCatalog
import nl.jelle.radiomuziek.podcast.PodcastRepository
import nl.jelle.radiomuziek.recording.RecordedFile
import nl.jelle.radiomuziek.recording.RecordingRepository
import java.io.File

/**
 * Verzorgt de media-boomstructuur en -conversie voor Android Auto en systeem-mediabrowsers.
 * Biedt een overzichtelijke categorisatie (Favorieten, Radio, Lokale Muziek, Opnames en Recent)
 * met juiste automotive metadata, paginering, zoekmogelijkheden en URI-resolutie.
 */
@UnstableApi
class AutoMediaTreeProvider(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val musicRepository: MusicRepository,
    private val recordingRepository: RecordingRepository
) {

    companion object {
        const val ROOT_ID = "root"

        // Top-level tabbladen voor Android Auto
        const val CATEGORY_FAVORITES = "category_favorites"
        const val CATEGORY_RADIO = "category_radio"
        const val CATEGORY_MUSIC = "category_music"
        const val CATEGORY_RECORDINGS = "category_recordings"
        const val CATEGORY_RECENT = "category_recent"
        const val CATEGORY_PODCASTS = "category_podcasts"

        // Subcategorieën binnen Radio
        const val GROUP_NL = "radio_group_nl"
        const val GROUP_GB = "radio_group_gb"
        const val GROUP_US = "radio_group_us"
        const val GROUP_XMAS = "radio_group_xmas"
        const val GROUP_CUSTOM = "radio_group_custom"

        // Stabiele ID-prefixen voor afspeelbare items
        const val PREFIX_STATION = "station:"
        const val PREFIX_TRACK = "track:"
        const val PREFIX_RECORDING = "recording:"
        const val PREFIX_PODCAST = "podcast:"
        const val PREFIX_EPISODE = "episode:"

        /**
         * Pagineert een lijst van elementen op basis van de gevraagde pagina en paginagrootte.
         */
        fun <T> paginate(items: List<T>, page: Int, pageSize: Int): List<T> {
            if (pageSize <= 0 || page < 0) return items
            val fromIndex = page * pageSize
            if (fromIndex >= items.size) return emptyList()
            val toIndex = minOf(fromIndex + pageSize, items.size)
            return items.subList(fromIndex, toIndex)
        }
    }

    /**
     * Genereert het onzichtbare root-item van de mediabibliotheek.
     */
    fun getRootItem(): MediaItem {
        return MediaItem.Builder()
            .setMediaId(ROOT_ID)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(context.getString(R.string.auto_media_root))
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setFolderType(MediaMetadata.FOLDER_TYPE_MIXED)
                    .build()
            )
            .build()
    }

    /**
     * Stelt de root-parameters in met ondersteuning voor weergavestijlen (Grid vs List) en spraakgestuurd zoeken.
     */
    fun getRootLibraryParams(clientParams: LibraryParams? = null): LibraryParams {
        val extras = Bundle().apply {
            if (clientParams?.extras != null) {
                putAll(clientParams.extras)
            }
            putBoolean("android.media.browse.CONTENT_STYLE_SUPPORTED", true)
            putInt(
                MediaConstants.DESCRIPTION_EXTRAS_KEY_CONTENT_STYLE_BROWSABLE,
                MediaConstants.DESCRIPTION_EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM
            )
            putInt(
                MediaConstants.DESCRIPTION_EXTRAS_KEY_CONTENT_STYLE_PLAYABLE,
                MediaConstants.DESCRIPTION_EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM
            )
            putBoolean(MediaConstants.BROWSER_SERVICE_EXTRAS_KEY_SEARCH_SUPPORTED, true)
        }

        val builder = LibraryParams.Builder().setExtras(extras)
        if (clientParams != null) {
            builder.setRecent(clientParams.isRecent)
            builder.setOffline(clientParams.isOffline)
            builder.setSuggested(clientParams.isSuggested)
        }
        return builder.build()
    }

    /**
     * Haalt de onderliggende items (children) op voor een gegeven parentId met paginering.
     */
    suspend fun getChildren(parentId: String, page: Int, pageSize: Int): List<MediaItem> {
        val items = when (parentId) {
            ROOT_ID -> getRootCategories()
            CATEGORY_FAVORITES -> getFavoriteStations()
            CATEGORY_RADIO -> getRadioGroupCategories()
            GROUP_NL -> getStationsForGroup(RadioGroup.NL)
            GROUP_GB -> getStationsForGroup(RadioGroup.GB)
            GROUP_US -> getStationsForGroup(RadioGroup.US)
            GROUP_XMAS -> getStationsForGroup(RadioGroup.XMAS)
            GROUP_CUSTOM -> getCustomStations()
            CATEGORY_MUSIC -> getMusicTracks()
            CATEGORY_RECORDINGS -> getRecordedFiles()
            CATEGORY_RECENT -> getRecentItems()
            CATEGORY_PODCASTS -> getPodcastList()
            else -> if (parentId.startsWith(PREFIX_PODCAST)) {
                getPodcastEpisodes(parentId.removePrefix(PREFIX_PODCAST))
            } else emptyList()
        }
        return paginate(items, page, pageSize)
    }

    /**
     * Zoekt een specifiek item op basis van zijn mediaId.
     */
    suspend fun getItem(mediaId: String): MediaItem? {
        return when {
            mediaId == ROOT_ID -> getRootItem()
            mediaId in listOf(
                CATEGORY_FAVORITES,
                CATEGORY_RADIO,
                CATEGORY_MUSIC,
                CATEGORY_RECORDINGS,
                CATEGORY_RECENT
            ) -> {
                getRootCategories().find { it.mediaId == mediaId }
            }
            mediaId == CATEGORY_PODCASTS -> getRootCategories().find { it.mediaId == mediaId }
            mediaId.startsWith(PREFIX_PODCAST) -> {
                getPodcastList().find { it.mediaId == mediaId }
            }
            mediaId.startsWith(PREFIX_EPISODE) -> {
                val epId = mediaId.removePrefix(PREFIX_EPISODE)
                val repo = PodcastRepository.getInstance(context)
                val local = runCatching { repo.getDownloadedEpisodes() }
                    .getOrDefault(emptyList())
                    .find { it.id == epId }
                val found = local ?: PodcastCatalog.FEATURED_PODCASTS.firstNotNullOfOrNull { pod ->
                    runCatching { repo.fetchEpisodes(pod, false, 150) }
                        .getOrDefault(emptyList())
                        .find { it.id == epId }
                }
                found?.let { ep ->
                    val uri = ep.localUri?.takeIf { it.isNotBlank() } ?: ep.audioUrl
                    MediaItem.Builder()
                        .setMediaId(mediaId)
                        .apply { if (uri.isNotBlank()) setUri(uri) }
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(ep.title)
                                .setArtist(ep.podcastTitle)
                                .setIsBrowsable(false)
                                .setIsPlayable(true)
                                .setMediaType(MediaMetadata.MEDIA_TYPE_PODCAST_EPISODE)
                                .build()
                        )
                        .build()
                }
            }
            mediaId in listOf(GROUP_NL, GROUP_GB, GROUP_US, GROUP_XMAS, GROUP_CUSTOM) -> {
                getRadioGroupCategories().find { it.mediaId == mediaId }
            }
            mediaId.startsWith(PREFIX_STATION) -> {
                val stationId = mediaId.removePrefix(PREFIX_STATION)
                RadioCatalog.findById(stationId)?.let { stationToMediaItem(it) }
            }
            mediaId.startsWith(PREFIX_TRACK) -> {
                val trackId = mediaId.removePrefix(PREFIX_TRACK).toLongOrNull()
                trackId?.let { id ->
                    musicRepository.loadTracks().find { it.id == id }?.let { trackToMediaItem(it) }
                }
            }
            mediaId.startsWith(PREFIX_RECORDING) -> {
                val recId = mediaId.removePrefix(PREFIX_RECORDING)
                recordingRepository.loadRecordedFiles().find { it.id == recId }?.let { recordedFileToMediaItem(it) }
            }
            else -> {
                RadioCatalog.findById(mediaId)?.let { stationToMediaItem(it) }
            }
        }
    }

    /**
     * Doorzoekt de radiozenders en lokale muziekcollectie op basis van een trefwoord.
     */
    suspend fun search(query: String, page: Int, pageSize: Int): List<MediaItem> {
        if (query.isBlank()) return emptyList()
        val matchingStations = RadioCatalog.search(query).map { stationToMediaItem(it) }
        val allTracks = musicRepository.loadTracks()
        val matchingTracks = musicRepository.filterTracks(allTracks, query).map { trackToMediaItem(it) }
        val combined = matchingStations + matchingTracks
        return paginate(combined, page, pageSize)
    }

    /**
     * Vult een inkomend (lichtgewicht) MediaItem aan met de werkelijke audio-URI, bitrate en volledige metadata
     * zodat ExoPlayer de stream of het bestand direct kan afspelen.
     */
    suspend fun resolvePlayableMediaItem(
        item: MediaItem,
        bitratePref: BitratePreference,
        showArtwork: Boolean
    ): MediaItem? {
        val mediaId = item.mediaId

        // 0. Podcastaflevering (episode:xxx) — eerst, want een aflevering-id
        // mag niet als zender-id worden opgezocht.
        if (mediaId.startsWith(PREFIX_EPISODE)) {
            val resolved = getItem(mediaId) ?: return null
            // localConfiguration, niet requestMetadata: daar staat de URI niet in.
            val uri = resolved.localConfiguration?.uri ?: return null
            return item.buildUpon()
                .setMediaId(mediaId)
                .setUri(uri)
                .setMediaMetadata(resolved.mediaMetadata)
                .build()
        }

        // 1. Radiozender (station:xxx of raw station id)
        val cleanStationId = if (mediaId.startsWith(PREFIX_STATION)) {
            mediaId.removePrefix(PREFIX_STATION)
        } else {
            mediaId
        }
        val station = RadioCatalog.findById(cleanStationId)
        if (station != null) {
            val selectedVariant = StreamVariantSelector.selectStreamVariant(station, bitratePref)
            val metadataBuilder = MediaMetadata.Builder()
                .setTitle(station.name)
                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                .setIsPlayable(true)
                .setIsBrowsable(false)
            if (showArtwork && station.description.isNotBlank()) {
                metadataBuilder.setArtist(station.description)
            }
            return item.buildUpon()
                .setMediaId(station.id)
                .setUri(Uri.parse(selectedVariant.url))
                .setMediaMetadata(metadataBuilder.build())
                .build()
        }

        // 2. Lokale track (track:xxx)
        if (mediaId.startsWith(PREFIX_TRACK)) {
            val trackId = mediaId.removePrefix(PREFIX_TRACK).toLongOrNull()
            val track = if (trackId != null) {
                musicRepository.loadTracks().find { it.id == trackId }
            } else null

            if (track != null) {
                val metadataBuilder = MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                    .setIsPlayable(true)
                    .setIsBrowsable(false)
                if (showArtwork && track.albumArtUri != null) {
                    metadataBuilder.setArtworkUri(Uri.parse(track.albumArtUri))
                }
                return item.buildUpon()
                    .setMediaId(mediaId)
                    .setUri(Uri.parse(track.contentUri))
                    .setMediaMetadata(metadataBuilder.build())
                    .build()
            }
        }

        // 3. Opname (recording:xxx)
        if (mediaId.startsWith(PREFIX_RECORDING)) {
            val recId = mediaId.removePrefix(PREFIX_RECORDING)
            val rec = recordingRepository.loadRecordedFiles().find { it.id == recId }
            if (rec != null) {
                val uri = if (rec.uriString.isNotBlank()) {
                    Uri.parse(rec.uriString)
                } else {
                    Uri.fromFile(File(rec.filePath))
                }
                val metadataBuilder = MediaMetadata.Builder()
                    .setTitle(rec.title)
                    .setArtist(rec.stationName)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                    .setIsPlayable(true)
                    .setIsBrowsable(false)
                return item.buildUpon()
                    .setMediaId(mediaId)
                    .setUri(uri)
                    .setMediaMetadata(metadataBuilder.build())
                    .build()
            }
        }

        // 4. Heeft het item al een directe URI (bijvoorbeeld intern door de app klaargezet)?
        val existingUri = item.localConfiguration?.uri ?: item.requestMetadata.mediaUri
        if (existingUri != null) {
            return item
        }

        // 5. Fallback indien de mediaId zelf een geldige URI is
        if (mediaId.startsWith("http://") || mediaId.startsWith("https://") ||
            mediaId.startsWith("content://") || mediaId.startsWith("file://")
        ) {
            return item.buildUpon()
                .setUri(Uri.parse(mediaId))
                .build()
        }

        return null
    }

    /**
     * Maakt een browsable root-categorielabel aan.
     */
    private fun createCategoryItem(
        id: String,
        title: String,
        folderType: Int,
        mediaType: Int,
        iconRes: Int
    ): MediaItem {
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setFolderType(folderType)
                    .setMediaType(mediaType)
                    .setArtworkUri(getIconUri(iconRes))
                    .build()
            )
            .build()
    }

    /**
     * Geeft de 5 hoofdcategorieën van de app (tabs in Android Auto).
     */
    fun getRootCategories(): List<MediaItem> {
        return listOf(
            createCategoryItem(
                id = CATEGORY_FAVORITES,
                title = context.getString(R.string.auto_tab_favorites),
                folderType = MediaMetadata.FOLDER_TYPE_PLAYLISTS,
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS,
                iconRes = R.drawable.ic_widget_radio
            ),
            createCategoryItem(
                id = CATEGORY_RADIO,
                title = context.getString(R.string.auto_tab_radio),
                folderType = MediaMetadata.FOLDER_TYPE_GENRES,
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS,
                iconRes = R.drawable.ic_widget_radio
            ),
            createCategoryItem(
                id = CATEGORY_MUSIC,
                title = context.getString(R.string.auto_tab_music),
                folderType = MediaMetadata.FOLDER_TYPE_ALBUMS,
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_ALBUMS,
                iconRes = R.drawable.ic_widget_music_note
            ),
            createCategoryItem(
                id = CATEGORY_RECORDINGS,
                title = context.getString(R.string.auto_tab_recordings),
                folderType = MediaMetadata.FOLDER_TYPE_PLAYLISTS,
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
                iconRes = R.drawable.ic_widget_music_note
            ),
            createCategoryItem(
                id = CATEGORY_RECENT,
                title = context.getString(R.string.auto_tab_recent),
                folderType = MediaMetadata.FOLDER_TYPE_MIXED,
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
                iconRes = R.drawable.ic_widget_radio
            ),
            createCategoryItem(
                id = CATEGORY_PODCASTS,
                title = context.getString(R.string.auto_tab_podcasts),
                folderType = MediaMetadata.FOLDER_TYPE_MIXED,
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
                iconRes = R.drawable.ic_widget_music_note
            )
        )
    }

    /**
     * Geeft de subgroepen binnen de Radio-sectie (Nederland, VK, VS, Kerst, Eigen zenders).
     */
    fun getRadioGroupCategories(): List<MediaItem> {
        val categories = mutableListOf(
            createCategoryItem(
                id = GROUP_NL,
                title = context.getString(R.string.radio_group_nl),
                folderType = MediaMetadata.FOLDER_TYPE_GENRES,
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS,
                iconRes = R.drawable.ic_widget_radio
            ),
            createCategoryItem(
                id = GROUP_GB,
                title = context.getString(R.string.radio_group_gb),
                folderType = MediaMetadata.FOLDER_TYPE_GENRES,
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS,
                iconRes = R.drawable.ic_widget_radio
            ),
            createCategoryItem(
                id = GROUP_US,
                title = context.getString(R.string.radio_group_us),
                folderType = MediaMetadata.FOLDER_TYPE_GENRES,
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS,
                iconRes = R.drawable.ic_widget_radio
            ),
            createCategoryItem(
                id = GROUP_XMAS,
                title = context.getString(R.string.radio_group_xmas),
                folderType = MediaMetadata.FOLDER_TYPE_GENRES,
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS,
                iconRes = R.drawable.ic_widget_radio
            )
        )
        if (RadioCatalog.getCustomStations().isNotEmpty()) {
            categories.add(
                createCategoryItem(
                    id = GROUP_CUSTOM,
                    title = context.getString(R.string.auto_group_custom),
                    folderType = MediaMetadata.FOLDER_TYPE_GENRES,
                    mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS,
                    iconRes = R.drawable.ic_widget_radio
                )
            )
        }
        return categories
    }

    /**
     * Haalt de favoriete radiozenders op. Indien er nog geen favorieten gemarkeerd zijn,
     * wordt een fallback van populaire Nederlandse kwaliteitszenders aangeboden.
     */
    suspend fun getFavoriteStations(): List<MediaItem> {
        val favoriteIds = preferencesRepository.getFavoriteStationIds()
        val stations = if (favoriteIds.isNotEmpty()) {
            favoriteIds.mapNotNull { RadioCatalog.findById(it) }
        } else {
            val fallbackIds = listOf(
                "npo-radio-1-nos",
                "npo-radio-2",
                "radio-538",
                "sky-radio",
                "qmusic",
                "radio-10"
            )
            fallbackIds.mapNotNull { RadioCatalog.findById(it) }
        }
        return stations.map { stationToMediaItem(it) }
    }

    private fun getStationsForGroup(group: RadioGroup): List<MediaItem> {
        return RadioCatalog.byGroup(group, includeCustom = false).map { stationToMediaItem(it) }
    }

    private fun getCustomStations(): List<MediaItem> {
        return RadioCatalog.getCustomStations().map { stationToMediaItem(it) }
    }

    private suspend fun getMusicTracks(): List<MediaItem> {
        return musicRepository.loadTracks().map { trackToMediaItem(it) }
    }

    private suspend fun getRecordedFiles(): List<MediaItem> {
        return recordingRepository.loadRecordedFiles().map { recordedFileToMediaItem(it) }
    }

    private suspend fun getRecentItems(): List<MediaItem> {
        val item = preferencesRepository.getLastPlayedItem() ?: return emptyList()
        val mediaItem = when (item.mediaType) {
            MediaType.RADIO -> {
                val station = RadioCatalog.findById(item.id) ?: RadioCatalog.findByUrl(item.uri)
                if (station != null) {
                    stationToMediaItem(station)
                } else {
                    MediaItem.Builder()
                        .setMediaId("$PREFIX_STATION${item.id}")
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(item.title)
                                .setArtist(item.subtitle.ifBlank { context.getString(R.string.auto_live_radio) })
                                .setIsBrowsable(false)
                                .setIsPlayable(true)
                                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                                .setArtworkUri(getIconUri(R.drawable.ic_widget_radio))
                                .build()
                        )
                        .build()
                }
            }
            MediaType.TRACK -> {
                MediaItem.Builder()
                    .setMediaId("$PREFIX_TRACK${item.id}")
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(item.title)
                            .setArtist(item.subtitle.ifBlank { context.getString(R.string.unknown_artist) })
                            .setIsBrowsable(false)
                            .setIsPlayable(true)
                            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                            .setArtworkUri(getIconUri(R.drawable.ic_widget_music_note))
                            .build()
                    )
                    .build()
            }
            MediaType.YOUTUBE -> {
                MediaItem.Builder()
                    .setMediaId(item.id)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(item.title)
                            .setArtist(item.subtitle.ifBlank { context.getString(R.string.unknown_artist) })
                            .setIsBrowsable(false)
                            .setIsPlayable(true)
                            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                            .setArtworkUri(getIconUri(R.drawable.ic_widget_music_note))
                            .build()
                    )
                    .apply {
                        if (item.uri.isNotBlank()) setUri(Uri.parse(item.uri))
                    }
                    .build()
            }
            MediaType.PODCAST -> {
                val builder = MediaItem.Builder()
                    .setMediaId(item.id)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(item.title)
                            .setArtist(item.subtitle.ifBlank { context.getString(R.string.podcast_indicator) })
                            .setIsBrowsable(false)
                            .setIsPlayable(true)
                            .setMediaType(MediaMetadata.MEDIA_TYPE_PODCAST_EPISODE)
                            .setArtworkUri(getIconUri(R.drawable.ic_widget_music_note))
                            .build()
                    )
                if (item.uri.isNotBlank()) {
                    builder.setUri(Uri.parse(item.uri))
                }
                builder.build()
            }
        }
        return listOf(mediaItem)
    }

    /**
     * Converteert een RadioStation naar een MediaItem voor weergave in de Auto-UI.
     */
    fun stationToMediaItem(station: RadioStation): MediaItem {
        return MediaItem.Builder()
            .setMediaId("$PREFIX_STATION${station.id}")
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(station.name)
                    .setArtist(station.description.ifBlank { context.getString(R.string.auto_live_radio) })
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                    .setArtworkUri(getIconUri(R.drawable.ic_widget_radio))
                    .build()
            )
            .build()
    }

    /**
     * Converteert een lokale muziek Track naar een MediaItem.
     */
    fun trackToMediaItem(track: Track): MediaItem {
        val artUri = track.albumArtUri?.let { Uri.parse(it) } ?: getIconUri(R.drawable.ic_widget_music_note)
        return MediaItem.Builder()
            .setMediaId("$PREFIX_TRACK${track.id}")
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                    .setArtworkUri(artUri)
                    .build()
            )
            .build()
    }

    /**
     * Converteert een opgenomen radiobestand naar een MediaItem.
     */
    fun recordedFileToMediaItem(rec: RecordedFile): MediaItem {
        return MediaItem.Builder()
            .setMediaId("$PREFIX_RECORDING${rec.id}")
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(rec.displayTitle)
                    .setArtist(rec.stationName.ifBlank { context.getString(R.string.auto_tab_recordings) })
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                    .setArtworkUri(getIconUri(R.drawable.ic_widget_music_note))
                    .build()
            )
            .build()
    }

    /**
     * Podcastkanalen voor de auto: eerst kanalen met gedownloade afleveringen
     * (die spelen offline), daarna de uitgelichte catalogus.
     */
    private suspend fun getPodcastList(): List<MediaItem> {
        val repo = PodcastRepository.getInstance(context)
        val downloaded = runCatching { repo.getDownloadedEpisodes() }.getOrDefault(emptyList())
        val withDownloads = downloaded.map { it.podcastId }.distinct()
        val featured = PodcastCatalog.FEATURED_PODCASTS
        val ordered = featured.sortedByDescending { it.id in withDownloads }
        return ordered.map { pod ->
            val count = downloaded.count { it.podcastId == pod.id }
            MediaItem.Builder()
                .setMediaId("$PREFIX_PODCAST${pod.id}")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(pod.title)
                        .setArtist(
                            if (count > 0) context.getString(R.string.auto_podcast_downloaded, count)
                            else pod.author
                        )
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .setFolderType(MediaMetadata.FOLDER_TYPE_MIXED)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                        .setArtworkUri(
                            pod.artworkUrl?.let { Uri.parse(it) }
                                ?: getIconUri(R.drawable.ic_widget_music_note)
                        )
                        .build()
                )
                .build()
        }
    }

    /**
     * Afleveringen van een podcast. Gedownloade afleveringen komen eerst en
     * krijgen hun lokale URI mee, zodat ze zonder netwerk spelen.
     */
    private suspend fun getPodcastEpisodes(podcastId: String): List<MediaItem> {
        val repo = PodcastRepository.getInstance(context)
        val pod = PodcastCatalog.FEATURED_PODCASTS.find { it.id == podcastId } ?: return emptyList()
        val downloaded = runCatching { repo.getDownloadedEpisodes() }
            .getOrDefault(emptyList())
            .filter { it.podcastId == podcastId }
        val remote = runCatching { repo.fetchEpisodes(pod, forceRefresh = false, maxEpisodes = 150) }
            .getOrDefault(emptyList())
        val merged = (downloaded + remote.filterNot { r -> downloaded.any { it.id == r.id } })
            .take(150)
        return merged.map { ep ->
            val offline = !ep.localUri.isNullOrBlank()
            val uri = if (offline) ep.localUri else ep.audioUrl
            MediaItem.Builder()
                .setMediaId("$PREFIX_EPISODE${ep.id}")
                .apply { if (!uri.isNullOrBlank()) setUri(uri) }
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(ep.title)
                        .setArtist(ep.podcastTitle)
                        .setIsBrowsable(false)
                        .setIsPlayable(true)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_PODCAST_EPISODE)
                        .setArtworkUri(
                            ep.artworkUrl?.let { Uri.parse(it) }
                                ?: getIconUri(R.drawable.ic_widget_music_note)
                        )
                        .build()
                )
                .build()
        }
    }

    private fun getIconUri(drawableResId: Int): Uri {
        return Uri.parse("android.resource://${context.packageName}/$drawableResId")
    }
}
