package nl.jelle.radiomuziek.ui.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.jelle.radiomuziek.audio.AudioEffectsManager
import nl.jelle.radiomuziek.cast.CastAvailability
import nl.jelle.radiomuziek.data.MusicRepository
import nl.jelle.radiomuziek.data.PreferencesRepository
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.data.StreamValidator
import nl.jelle.radiomuziek.data.StreamVariantSelector
import nl.jelle.radiomuziek.data.TrackMetadataRepository
import nl.jelle.radiomuziek.data.ValidationResult
import nl.jelle.radiomuziek.model.BitratePreference
import nl.jelle.radiomuziek.model.Customization
import nl.jelle.radiomuziek.model.EqualizerPreset
import nl.jelle.radiomuziek.model.EqualizerState
import nl.jelle.radiomuziek.model.MediaType
import nl.jelle.radiomuziek.model.MusicViewMode
import nl.jelle.radiomuziek.model.PlaybackItem
import nl.jelle.radiomuziek.util.M3uEntry
import nl.jelle.radiomuziek.util.M3uParser
import nl.jelle.radiomuziek.model.Playlist
import nl.jelle.radiomuziek.model.QueueEntry
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.model.RepeatState
import nl.jelle.radiomuziek.model.SaveMetadataResult
import nl.jelle.radiomuziek.model.SortOrder
import nl.jelle.radiomuziek.model.Track
import nl.jelle.radiomuziek.model.AlbumSummary
import nl.jelle.radiomuziek.model.TrackMetadata
import nl.jelle.radiomuziek.model.ThemeMode
import nl.jelle.radiomuziek.model.NowPlayingStyle
import nl.jelle.radiomuziek.podcast.Podcast
import nl.jelle.radiomuziek.podcast.PodcastCatalog
import nl.jelle.radiomuziek.podcast.PodcastCategory
import nl.jelle.radiomuziek.podcast.PodcastDownloadManager
import nl.jelle.radiomuziek.podcast.PodcastDownloadProgress
import nl.jelle.radiomuziek.podcast.PodcastEpisode
import nl.jelle.radiomuziek.podcast.PodcastRepository
import nl.jelle.radiomuziek.podcast.PodcastNewEpisodeChecker
import nl.jelle.radiomuziek.recording.ActiveRecordingState
import nl.jelle.radiomuziek.recording.EpgEntry
import nl.jelle.radiomuziek.recording.EpgRepository
import nl.jelle.radiomuziek.recording.MassRecordingManager
import nl.jelle.radiomuziek.recording.MassRecordingService
import nl.jelle.radiomuziek.recording.MassRecordingState
import nl.jelle.radiomuziek.recording.RecordedFile
import nl.jelle.radiomuziek.recording.RecordingRepository
import nl.jelle.radiomuziek.recording.RecordedWishlistFile
import nl.jelle.radiomuziek.recording.RecordingRule
import nl.jelle.radiomuziek.recording.RecordingScheduler
import nl.jelle.radiomuziek.recording.RecordingService
import nl.jelle.radiomuziek.recording.RecordingSortOrder
import nl.jelle.radiomuziek.recording.RecordingSource
import nl.jelle.radiomuziek.recording.RecordingSourceFilter
import nl.jelle.radiomuziek.recording.WishlistItem
import nl.jelle.radiomuziek.recording.WishlistManager
import nl.jelle.radiomuziek.recording.WishlistRecordingState
import nl.jelle.radiomuziek.recording.WishlistRepository
import android.os.Bundle
import nl.jelle.radiomuziek.service.PlaybackService
import nl.jelle.radiomuziek.service.PlaybackStateManager
import nl.jelle.radiomuziek.ui.home.HomeBadges
import nl.jelle.radiomuziek.ytmusic.YtInnerTubeClient
import nl.jelle.radiomuziek.ytmusic.YtTrack
import java.io.File
import java.time.LocalDate

/**
 * Centrale ViewModel voor de UI die via MediaController communiceert met PlaybackService,
 * de muziekbibliotheek filtert en sorteert, en instellingen beheert.
 */
@UnstableApi
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = PreferencesRepository.getInstance(application)
    private val musicRepository = MusicRepository(application)
    private val recordingRepository = RecordingRepository.getInstance(application)
    private val wishlistRepository = WishlistRepository.getInstance(application)
    private val epgRepository = EpgRepository()
    private val trackMetadataRepository = TrackMetadataRepository(application)
    private val podcastRepository = PodcastRepository.getInstance(application)

    val downloadedPodcasts: StateFlow<List<PodcastEpisode>> = podcastRepository.downloadedEpisodesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val podcastDownloadProgress: StateFlow<Map<String, PodcastDownloadProgress>> =
        PodcastDownloadManager.downloadProgressMap

    private val _podcastSearchResults = MutableStateFlow<List<Podcast>>(PodcastCatalog.FEATURED_PODCASTS)
    val podcastSearchResults: StateFlow<List<Podcast>> = _podcastSearchResults.asStateFlow()

    private val _isSearchingPodcasts = MutableStateFlow(false)
    val isSearchingPodcasts: StateFlow<Boolean> = _isSearchingPodcasts.asStateFlow()

    private val _selectedPodcastCategory = MutableStateFlow(PodcastCategory.ALL)
    val selectedPodcastCategory: StateFlow<PodcastCategory> = _selectedPodcastCategory.asStateFlow()

    // Podcast favorieten, pins en abonnementen
    val favoritePodcastIds: StateFlow<Set<String>> = preferencesRepository.favoritePodcastIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val pinnedPodcastIds: StateFlow<Set<String>> = preferencesRepository.pinnedPodcastIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val savedPodcasts: StateFlow<List<Podcast>> = preferencesRepository.savedPodcastsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var mediaController: MediaController? = null
    private var positionUpdateJob: Job? = null

    // UI Status van de speler
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentTitle = MutableStateFlow("")
    val currentTitle: StateFlow<String> = _currentTitle.asStateFlow()

    private val _currentSubtitle = MutableStateFlow("")
    val currentSubtitle: StateFlow<String> = _currentSubtitle.asStateFlow()

    private val _currentMediaId = MutableStateFlow<String?>(null)
    val currentMediaId: StateFlow<String?> = _currentMediaId.asStateFlow()

    private val _currentArtworkUri = MutableStateFlow<String?>(null)
    val currentArtworkUri: StateFlow<String?> = _currentArtworkUri.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _currentDurationMs = MutableStateFlow(0L)
    val currentDurationMs: StateFlow<Long> = _currentDurationMs.asStateFlow()

    private val _isShuffleEnabled = MutableStateFlow(false)
    val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled.asStateFlow()

    private val _repeatState = MutableStateFlow(RepeatState.OFF)
    val repeatState: StateFlow<RepeatState> = _repeatState.asStateFlow()

    // Gedeelde service statussen
    val isBuffering = PlaybackStateManager.isBuffering
    val radioErrorMessage = PlaybackStateManager.radioErrorMessage
    val radioRetryAttempt = PlaybackStateManager.radioRetryAttempt
    val currentMediaType = PlaybackStateManager.currentMediaType
    val sleepTimerState = PlaybackStateManager.sleepTimerState

    // DataStore flows
    val lastPlayedItem = preferencesRepository.lastPlayedItemFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val bluetoothResumeEnabled = preferencesRepository.bluetoothResumeEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val resumeAfterRebootEnabled = preferencesRepository.resumeAfterRebootEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // Equalizer status en hardwaremogelijkheden
    private val audioCapabilities = AudioEffectsManager.detectCapabilities()

    val equalizerState: StateFlow<EqualizerState> = preferencesRepository.equalizerStateFlow
        .map { state ->
            state.copy(
                isSupported = audioCapabilities.isSupported,
                minBandLevelDb = audioCapabilities.minBandLevelDb,
                maxBandLevelDb = audioCapabilities.maxBandLevelDb,
                bandFrequenciesHz = audioCapabilities.bandFrequenciesHz
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            EqualizerState(
                isSupported = audioCapabilities.isSupported,
                minBandLevelDb = audioCapabilities.minBandLevelDb,
                maxBandLevelDb = audioCapabilities.maxBandLevelDb,
                bandFrequenciesHz = audioCapabilities.bandFrequenciesHz
            )
        )

    // Favorieten / Wishlist flows
    val favoriteStationIds: StateFlow<Set<String>> = preferencesRepository.favoriteStationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val favoriteTrackIds: StateFlow<Set<String>> = preferencesRepository.favoriteTracksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    // Eigen zenders (DataStore, gescheiden van vaste RadioCatalog)
    val customStations: StateFlow<List<RadioStation>> = preferencesRepository.customStationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Alias voor customStations voor compatibiliteit met UI-schermen.
     */
    val stations: StateFlow<List<RadioStation>>
        get() = customStations

    // Directe lijst van favoriete radiozenders (voor Startscherm en overzichten)
    val favoriteStations: StateFlow<List<RadioStation>> = combine(
        favoriteStationIds,
        customStations
    ) { favIds, custom ->
        val all = RadioCatalog.STATIONS + custom
        all.filter { it.id in favIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Media- en streamvoorkeuren (Fase F3)
    val bitratePreference: StateFlow<BitratePreference> = preferencesRepository.bitratePreferenceFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BitratePreference.AUTO)

    val showMetadataArtwork: StateFlow<Boolean> = preferencesRepository.showMetadataArtworkFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val nowPlayingStyle: StateFlow<NowPlayingStyle> = preferencesRepository.nowPlayingStyleFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NowPlayingStyle.AURORA)

    val nowPlayingAnimation: StateFlow<Boolean> = preferencesRepository.nowPlayingAnimationFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    /** Uiterlijk en indeling: accentkleur, hoekradius, tekstschaal, indeling. */
    val customization: StateFlow<Customization> = preferencesRepository.customizationFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Customization())

    val crossfadeEnabledState: StateFlow<Boolean> = preferencesRepository.crossfadeEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val crossfadeDurationSeconds: StateFlow<Int> = preferencesRepository.crossfadeDurationSecondsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 3)

    val pauseOnInterruption: StateFlow<Boolean> = preferencesRepository.pauseOnInterruptionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    // Material Design 3 / Material You Thema (Fase F14)
    val themeMode: StateFlow<ThemeMode> = preferencesRepository.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    // Wishlist en auto-opname flows (Fase F5)
    val wishlistItems: StateFlow<List<WishlistItem>> = wishlistRepository.wishlistItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wishlistAutoRecordingEnabled: StateFlow<Boolean> = wishlistRepository.autoRecordingEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val recordedWishlistFiles: StateFlow<List<RecordedWishlistFile>> = wishlistRepository.recordedWishlistFilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wishlistRecordingState: StateFlow<WishlistRecordingState> = WishlistManager.state

    fun setBitratePreference(preference: BitratePreference) {
        viewModelScope.launch {
            preferencesRepository.setBitratePreference(preference)
        }
    }

    fun setShowMetadataArtwork(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowMetadataArtwork(show)
        }
    }

    fun setNowPlayingStyle(style: NowPlayingStyle) {
        viewModelScope.launch { preferencesRepository.setNowPlayingStyle(style) }
    }

    fun setNowPlayingAnimation(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNowPlayingAnimation(enabled) }
    }

    fun setCrossfadeEnabled(enabled: Boolean) {
        crossfadeEnabled = enabled
        viewModelScope.launch { preferencesRepository.setCrossfadeEnabled(enabled) }
    }

    fun setCrossfadeDurationSeconds(seconds: Int) {
        crossfadeDurationMs = seconds.coerceIn(1, 8) * 1000L
        viewModelScope.launch { preferencesRepository.setCrossfadeDurationSeconds(seconds) }
    }

    fun setPauseOnInterruption(pause: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPauseOnInterruption(pause)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    val isCurrentMediaFavorite: StateFlow<Boolean> = combine(
        _currentMediaId,
        _currentTitle,
        currentMediaType,
        favoriteStationIds,
        favoriteTrackIds
    ) { mediaId, title, type, favStations, favTracks ->
        when (type) {
            MediaType.RADIO -> {
                val station = if (!mediaId.isNullOrEmpty()) RadioCatalog.findById(mediaId) else RadioCatalog.search(title, null).firstOrNull()
                val id = station?.id ?: mediaId
                id != null && favStations.contains(id)
            }
            MediaType.TRACK -> {
                mediaId != null && favTracks.contains(mediaId)
            }
            else -> false
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // Cast status
    val castDeviceName = PlaybackStateManager.castDeviceName
    val isCastAvailable: Boolean = CastAvailability.isCastAvailable(application)

    // Opnamestatus en regels
    val recordingRules: StateFlow<List<RecordingRule>> = recordingRepository.rulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRecordingState: StateFlow<ActiveRecordingState> = recordingRepository.activeRecordingState

    private val _recordedFiles = MutableStateFlow<List<RecordedFile>>(emptyList())
    val recordedFiles: StateFlow<List<RecordedFile>> = _recordedFiles.asStateFlow()

    // Startscherm badges en nieuwe opnameteller (Fase F12)
    val lastSeenRecordingsTime: StateFlow<Long> = preferencesRepository.lastSeenRecordingsTimeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val newRecordingsCount: StateFlow<Int> = combine(
        _recordedFiles,
        preferencesRepository.lastSeenRecordingsTimeFlow
    ) { files, lastSeen ->
        HomeBadges.countNewRecordings(files, lastSeen)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Opnamebeheer zoek-, filter- en sorteertoestand (Fase F11)
    private val _recordingSearchQuery = MutableStateFlow("")
    val recordingSearchQuery: StateFlow<String> = _recordingSearchQuery.asStateFlow()

    private val _recordingSortOrder = MutableStateFlow(RecordingSortOrder.DATE_DESC)
    val recordingSortOrder: StateFlow<RecordingSortOrder> = _recordingSortOrder.asStateFlow()

    private val _recordingSourceFilter = MutableStateFlow(RecordingSourceFilter.ALL)
    val recordingSourceFilter: StateFlow<RecordingSourceFilter> = _recordingSourceFilter.asStateFlow()

    val filteredRecordedFiles: StateFlow<List<RecordedFile>> = combine(
        _recordedFiles,
        _recordingSearchQuery,
        _recordingSortOrder,
        _recordingSourceFilter
    ) { files, query, sortOrder, sourceFilter ->
        val filteredBySource = when (sourceFilter) {
            RecordingSourceFilter.ALL -> files
            RecordingSourceFilter.RADIO -> files.filter { it.source == RecordingSource.RADIO }
            RecordingSourceFilter.WISHLIST -> files.filter { it.source == RecordingSource.WISHLIST }
            RecordingSourceFilter.EXTERNAL -> files.filter { it.source == RecordingSource.EXTERNAL }
        }

        val filteredByQuery = if (query.isBlank()) {
            filteredBySource
        } else {
            val q = query.trim().lowercase(java.util.Locale.ROOT)
            filteredBySource.filter { file ->
                file.displayTitle.lowercase(java.util.Locale.ROOT).contains(q) ||
                        file.stationName.lowercase(java.util.Locale.ROOT).contains(q) ||
                        file.wishlistArtist?.lowercase(java.util.Locale.ROOT)?.contains(q) == true ||
                        file.wishlistTitle?.lowercase(java.util.Locale.ROOT)?.contains(q) == true ||
                        file.filePath.lowercase(java.util.Locale.ROOT).contains(q)
            }
        }

        when (sortOrder) {
            RecordingSortOrder.DATE_DESC -> filteredByQuery.sortedByDescending { it.dateEpochMs }
            RecordingSortOrder.DATE_ASC -> filteredByQuery.sortedBy { it.dateEpochMs }
            RecordingSortOrder.TITLE_ASC -> filteredByQuery.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayTitle })
            RecordingSortOrder.TITLE_DESC -> filteredByQuery.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.displayTitle })
            RecordingSortOrder.SIZE_DESC -> filteredByQuery.sortedByDescending { it.sizeBytes }
            RecordingSortOrder.DURATION_DESC -> filteredByQuery.sortedByDescending { it.durationMs }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Massa-opname status en geselecteerde zenders (Fase F4)
    val massRecordingState: StateFlow<MassRecordingState> = MassRecordingManager.state

    private val _selectedMassRecordingStationIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedMassRecordingStationIds: StateFlow<Set<String>> = _selectedMassRecordingStationIds.asStateFlow()

    // Lokale muziekbibliotheek
    private val _rawTracks = MutableStateFlow<List<Track>>(emptyList())
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.TITLE)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _musicViewMode = MutableStateFlow(MusicViewMode.LIST)
    val musicViewMode: StateFlow<MusicViewMode> = _musicViewMode.asStateFlow()

    private val _selectedMusicGenres = MutableStateFlow<Set<String>>(emptySet())
    val selectedMusicGenres: StateFlow<Set<String>> = _selectedMusicGenres.asStateFlow()

    val availableMusicGenres: StateFlow<List<String>> = _rawTracks
        .map { MusicRepository.availableGenres(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyAddedTracks: StateFlow<List<Track>> = _rawTracks
        .map { MusicRepository.recentlyAdded(it, limit = 20) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val musicAlbums: StateFlow<List<AlbumSummary>> = _rawTracks
        .map { MusicRepository.groupIntoAlbums(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredTracks: StateFlow<List<Track>> = combine(
        _rawTracks,
        _searchQuery,
        _sortOrder,
        _selectedMusicGenres
    ) { tracks, query, sort, genres ->
        val genreFiltered = MusicRepository.filterByGenres(tracks, genres)
        val sorted = musicRepository.sortTracks(genreFiltered, sort)
        musicRepository.filterTracks(sorted, query)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ── Afspeellijsten (lokale muziek) ─────────────────────────────────────
    val playlists: StateFlow<List<Playlist>> = preferencesRepository.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun createPlaylist(name: String, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch { onCreated(preferencesRepository.createPlaylist(name)) }
    }

    fun renamePlaylist(playlistId: String, name: String) {
        viewModelScope.launch { preferencesRepository.renamePlaylist(playlistId, name) }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch { preferencesRepository.deletePlaylist(playlistId) }
    }

    fun addTrackToPlaylist(playlistId: String, trackId: Long, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            onResult(preferencesRepository.addTrackToPlaylist(playlistId, trackId))
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: Long) {
        viewModelScope.launch { preferencesRepository.removeTrackFromPlaylist(playlistId, trackId) }
    }

    /** Zoekt de nummers van een lijst op in de actuele bibliotheek. */
    fun tracksOfPlaylist(playlist: Playlist): List<Track> {
        val byId = _rawTracks.value.associateBy { it.id }
        return playlist.trackIds.mapNotNull { byId[it] }
    }

    fun playPlaylist(playlist: Playlist) {
        val tracks = tracksOfPlaylist(playlist)
        if (tracks.isEmpty()) return
        playTrack(tracks.first(), tracks)
    }

    /**
     * Schrijft een lijst als M3U8 naar de gekozen locatie (SAF-URI). Geeft het
     * aantal geschreven nummers terug, of -1 bij een schrijffout.
     */
    fun exportPlaylistM3u(uri: Uri, playlist: Playlist, onDone: (Int) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val tracks = tracksOfPlaylist(playlist)
            val content = M3uParser.build(
                tracks.map { track ->
                    M3uEntry(
                        location = track.contentUri,
                        title = listOfNotNull(
                            track.artist.takeIf { it.isNotBlank() },
                            track.title
                        ).joinToString(" - "),
                        durationSeconds = track.durationMs / 1000
                    )
                }
            )
            val written = try {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                tracks.size
            } catch (_: Exception) {
                -1
            }
            withContext(Dispatchers.Main) { onDone(written) }
        }
    }

    /**
     * Leest een M3U/M3U8-bestand en maakt daar een nieuwe lijst van. Matchen
     * gebeurt op content-URI, dan op bestandsnaam en anders op titel.
     * [onDone] krijgt (gevonden, totaal) terug.
     */
    fun importPlaylistM3u(uri: Uri, listName: String, onDone: (Int, Int) -> Unit = { _, _ -> }) {
        viewModelScope.launch(Dispatchers.IO) {
            val text = try {
                getApplication<Application>().contentResolver
                    .openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            } catch (_: Exception) {
                null
            }
            if (text.isNullOrBlank()) {
                withContext(Dispatchers.Main) { onDone(0, 0) }
                return@launch
            }

            val entries = M3uParser.parse(text)
            val tracks = _rawTracks.value
            val byUri = tracks.associateBy { it.contentUri }
            val byFileName = tracks.associateBy { M3uParser.fileNameOf(it.contentUri).lowercase() }
            val byTitle = tracks.groupBy { it.title.lowercase() }

            val matched = entries.mapNotNull { entry ->
                byUri[entry.location]?.id
                    ?: byFileName[M3uParser.fileNameOf(entry.location).lowercase()]?.id
                    ?: entry.title?.let { title -> byTitle[title.lowercase()]?.firstOrNull()?.id }
            }.distinct()

            val id = preferencesRepository.createPlaylist(listName)
            preferencesRepository.addTracksToPlaylist(id, matched)
            withContext(Dispatchers.Main) { onDone(matched.size, entries.size) }
        }
    }

    init {
        initializeMediaController()
        loadMusic()
        loadRecordedFiles()
        rescheduleRecordingRules()

        // Synchroniseer de in-memory crossfade-vars (gebruikt in de hot path van
        // applyCrossfadeVolume, geen StateFlow-collect per tick) met de opgeslagen
        // voorkeur bij elke wijziging.
        viewModelScope.launch {
            crossfadeEnabledState.collect { crossfadeEnabled = it }
        }
        viewModelScope.launch {
            crossfadeDurationSeconds.collect { crossfadeDurationMs = it.coerceIn(1, 8) * 1000L }
        }
    }

    private fun initializeMediaController() {
        val context = getApplication<Application>()
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()

        controllerFuture.addListener(
            {
                try {
                    val controller = controllerFuture.get()
                    mediaController = controller
                    controller.addListener(PlayerListener())
                    syncPlayerState()
                } catch (_: Exception) {
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun loadMusic() {
        viewModelScope.launch {
            _rawTracks.value = musicRepository.loadTracks(_sortOrder.value)
        }
    }

    suspend fun getTrackMetadata(trackId: Long): TrackMetadata? {
        return trackMetadataRepository.getTrackMetadata(trackId)
    }

    suspend fun saveTrackMetadata(metadata: TrackMetadata): SaveMetadataResult {
        val result = trackMetadataRepository.updateTrackMetadata(metadata)
        if (result is SaveMetadataResult.Success) {
            // Direct muziekbibliotheek vernieuwen zodat de UI bijgewerkt wordt
            loadMusic()
            // Indien dit nummer momenteel speelt, werk ook de UI-status bij
            if (_currentMediaId.value == metadata.id.toString()) {
                _currentTitle.value = metadata.title
                _currentSubtitle.value = if (metadata.artist.isNotEmpty() && metadata.album.isNotEmpty()) {
                    "${metadata.artist} - ${metadata.album}"
                } else if (metadata.artist.isNotEmpty()) {
                    metadata.artist
                } else {
                    metadata.album
                }
            }
        }
        return result
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun setMusicViewMode(mode: MusicViewMode) {
        _musicViewMode.value = mode
    }

    fun setSelectedMusicGenres(genres: Set<String>) {
        _selectedMusicGenres.value = genres
    }

    fun toggleMusicGenre(genre: String) {
        _selectedMusicGenres.value = if (_selectedMusicGenres.value.any { it.equals(genre, ignoreCase = true) }) {
            _selectedMusicGenres.value.filterNot { it.equals(genre, ignoreCase = true) }.toSet()
        } else {
            _selectedMusicGenres.value + genre
        }
    }

    fun tracksForAlbum(album: AlbumSummary): List<Track> {
        return _rawTracks.value.filter {
            it.album == album.album && (it.albumArtist?.ifBlank { null } ?: it.artist) == album.albumArtist
        }
    }

    fun playRadioStation(station: RadioStation) {
        val controller = mediaController ?: return
        PlaybackStateManager.clearRadioError()
        PlaybackStateManager.setCurrentMediaType(MediaType.RADIO)

        val pref = bitratePreference.value
        val variant = StreamVariantSelector.selectStreamVariant(station, pref)
        val showArtwork = showMetadataArtwork.value

        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(station.name)
        if (showArtwork && station.description.isNotBlank()) {
            metadataBuilder.setArtist(station.description)
        }

        val mediaItem = MediaItem.Builder()
            .setMediaId(station.id)
            .setUri(Uri.parse(variant.url))
            .setMediaMetadata(metadataBuilder.build())
            .build()

        controller.setMediaItem(mediaItem)
        controller.prepare()
        controller.play()

        viewModelScope.launch {
            preferencesRepository.saveLastPlayedItem(
                PlaybackItem(
                    mediaType = MediaType.RADIO,
                    id = station.id,
                    title = station.name,
                    uri = variant.url,
                    positionMs = 0L,
                    subtitle = if (showArtwork) station.description else "",
                    durationMs = 0L
                )
            )
        }
    }

    fun playTrack(track: Track, queue: List<Track>) {
        val controller = mediaController ?: return
        PlaybackStateManager.clearRadioError()
        PlaybackStateManager.setCurrentMediaType(MediaType.TRACK)

        val showArtwork = showMetadataArtwork.value
        val mediaItems = queue.map { item ->
            MediaItem.Builder()
                .setMediaId(item.id.toString())
                .setUri(Uri.parse(item.contentUri))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(item.title)
                        .setArtist(if (showArtwork) item.artist else "")
                        .setAlbumTitle(if (showArtwork) item.album else "")
                        .apply {
                            if (showArtwork && item.albumArtUri != null) {
                                setArtworkUri(Uri.parse(item.albumArtUri))
                            }
                        }
                        .build()
                )
                .build()
        }

        val startIndex = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.prepare()
        controller.play()

        viewModelScope.launch {
            preferencesRepository.saveLastPlayedItem(
                PlaybackItem(
                    mediaType = MediaType.TRACK,
                    id = track.id.toString(),
                    title = track.title,
                    uri = track.contentUri,
                    positionMs = 0L,
                    subtitle = track.artist,
                    durationMs = track.durationMs
                )
            )
        }
    }

    /**
     * Start een YouTube Music-nummer en zet de volledige zoekresultaten als wachtrij.
     * De media-URI blijft een `ytmusic://audio/<videoId>`-verwijzing: de eigen
     * databron in [nl.jelle.radiomuziek.service.PlaybackService] vertaalt die op het
     * moment van afspelen naar een verse stream-URL, zodat verlopen URL's geen
     * bronfout opleveren.
     */
    fun playYtTrack(track: YtTrack, queue: List<YtTrack>) {
        val controller = mediaController ?: return
        PlaybackStateManager.clearRadioError()
        PlaybackStateManager.setCurrentMediaType(MediaType.YOUTUBE)

        val effectiveQueue = queue.ifEmpty { listOf(track) }
        val mediaItems = effectiveQueue.map { item ->
            val mediaUri = YtInnerTubeClient.YT_AUDIO_URI_PREFIX + item.videoId
            MediaItem.Builder()
                .setMediaId(mediaUri)
                .setUri(Uri.parse(mediaUri))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(item.title)
                        .setArtist(item.artists)
                        .setAlbumTitle(item.album)
                        .apply {
                            if (item.thumbnailUrl.isNotBlank()) {
                                setArtworkUri(Uri.parse(item.thumbnailUrl))
                            }
                        }
                        .build()
                )
                .build()
        }

        val startIndex = effectiveQueue.indexOfFirst { it.videoId == track.videoId }.coerceAtLeast(0)
        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.prepare()
        controller.play()

        viewModelScope.launch {
            preferencesRepository.saveLastPlayedItem(
                PlaybackItem(
                    mediaType = MediaType.YOUTUBE,
                    id = YtInnerTubeClient.YT_AUDIO_URI_PREFIX + track.videoId,
                    title = track.title,
                    uri = YtInnerTubeClient.YT_AUDIO_URI_PREFIX + track.videoId,
                    positionMs = 0L,
                    subtitle = track.artists,
                    durationMs = track.durationMs
                )
            )
        }
    }

    fun addYtTrackToQueue(track: YtTrack) {
        val controller = mediaController ?: return
        val mediaUri = YtInnerTubeClient.YT_AUDIO_URI_PREFIX + track.videoId
        val item = MediaItem.Builder()
            .setMediaId(mediaUri)
            .setUri(Uri.parse(mediaUri))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artists)
                    .setAlbumTitle(track.album)
                    .apply {
                        if (track.thumbnailUrl.isNotBlank()) {
                            setArtworkUri(Uri.parse(track.thumbnailUrl))
                        }
                    }
                    .build()
            )
            .build()
        controller.addMediaItem(item)
        if (!controller.isPlaying && controller.playbackState == Player.STATE_IDLE) {
            controller.prepare()
            controller.play()
        }
        bumpQueueVersion()
    }

    fun resumeLastPlayed() {
        val context = getApplication<Application>()
        PlaybackService.startResume(context)
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        if (currentMediaType.value == MediaType.TRACK) {
            controller.seekTo(positionMs)
            _currentPositionMs.value = positionMs
        }
    }

    fun skipToNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        }
    }

    fun skipToPrevious() {
        val controller = mediaController ?: return
        if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
    }

    // ── Fase C1: zichtbare wachtrij met drag-to-reorder ──────────────────────
    // Media3's Player houdt zelf al een interne playlist bij (mediaItemCount /
    // getMediaItemAt); hier wordt die alleen leesbaar en herordenbaar gemaakt
    // voor de UI via QueueBottomSheet. _queueVersion triggert een herlezing na
    // elke mutatie (toevoegen/verwijderen/herordenen/track-wissel) omdat Media3
    // geen Flow op de playlist zelf aanbiedt.
    private val _queueVersion = MutableStateFlow(0)

    private fun bumpQueueVersion() {
        _queueVersion.value += 1
    }

    val currentQueue: StateFlow<List<QueueEntry>> = combine(
        _queueVersion,
        _currentMediaId
    ) { _, _ ->
        readQueueFromController()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun readQueueFromController(): List<QueueEntry> {
        val controller = mediaController ?: return emptyList()
        val currentIndex = controller.currentMediaItemIndex
        return (0 until controller.mediaItemCount).map { index ->
            val item = controller.getMediaItemAt(index)
            QueueEntry(
                index = index,
                mediaId = item.mediaId,
                title = item.mediaMetadata.title?.toString().orEmpty(),
                subtitle = item.mediaMetadata.artist?.toString().orEmpty(),
                isCurrent = index == currentIndex
            )
        }
    }

    /**
     * Verplaatst een wachtrij-item van [from] naar [to] — zowel in Media3's eigen
     * playlist (zodat afspelen de nieuwe volgorde volgt) als impliciet in de UI
     * via de herlezing die bumpQueueVersion() triggert. Media3's moveMediaItem
     * clamped geen ongeldige indices, dus expliciet bounds-checken voorkomt een
     * IndexOutOfBoundsException bij een snelle dubbele drag-aanroep.
     */
    fun moveQueueItem(from: Int, to: Int) {
        val controller = mediaController ?: return
        val count = controller.mediaItemCount
        if (from !in 0 until count || to !in 0 until count || from == to) return
        controller.moveMediaItem(from, to)
        bumpQueueVersion()
    }

    /**
     * Verwijdert een item uit de wachtrij. Verwijderen van het huidig spelende
     * item laat Media3 automatisch doorschuiven naar het volgende item.
     */
    fun removeQueueItem(index: Int) {
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        controller.removeMediaItem(index)
        bumpQueueVersion()
    }

    /**
     * Springt direct naar een item in de wachtrij ("speel nu").
     */
    fun playQueueItem(index: Int) {
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        controller.seekTo(index, 0L)
        controller.play()
        bumpQueueVersion()
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        val newShuffle = !controller.shuffleModeEnabled
        controller.shuffleModeEnabled = newShuffle
        _isShuffleEnabled.value = newShuffle
    }

    fun toggleRepeat() {
        val controller = mediaController ?: return
        val nextMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        controller.repeatMode = nextMode
        _repeatState.value = when (nextMode) {
            Player.REPEAT_MODE_ALL -> RepeatState.ALL
            Player.REPEAT_MODE_ONE -> RepeatState.ONE
            else -> RepeatState.OFF
        }
    }

    fun setSleepTimer(minutes: Int) {
        val context = getApplication<Application>()
        val intent = Intent(context, PlaybackService::class.java).apply {
            action = PlaybackService.ACTION_SET_SLEEP_TIMER
            putExtra(PlaybackService.EXTRA_SLEEP_MINUTES, minutes)
        }
        context.startService(intent)
    }

    fun cancelSleepTimer() {
        val context = getApplication<Application>()
        val intent = Intent(context, PlaybackService::class.java).apply {
            action = PlaybackService.ACTION_CANCEL_SLEEP_TIMER
        }
        context.startService(intent)
    }

    fun setBluetoothResumeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBluetoothResumeEnabled(enabled)
        }
    }

    fun setResumeAfterRebootEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setResumeAfterRebootEnabled(enabled)
        }
    }

    fun clearLastPlayed() {
        viewModelScope.launch {
            preferencesRepository.clearLastPlayedItem()
        }
    }

    // ==========================================
    // EQUALIZER ACTIES
    // ==========================================

    fun setEqualizerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setEqualizerEnabled(enabled)
        }
    }

    fun setEqualizerPreset(preset: EqualizerPreset) {
        viewModelScope.launch {
            preferencesRepository.setEqualizerPreset(preset)
        }
    }

    fun setEqualizerBandLevel(bandIndex: Int, levelDb: Int) {
        viewModelScope.launch {
            preferencesRepository.setBandLevel(bandIndex, levelDb)
        }
    }

    fun setBassBoost(strength: Int) {
        viewModelScope.launch {
            preferencesRepository.setBassBoost(strength)
        }
    }

    fun setVirtualizer(strength: Int) {
        viewModelScope.launch {
            preferencesRepository.setVirtualizer(strength)
        }
    }

    fun setLoudnessGain(gainmB: Int) {
        viewModelScope.launch {
            preferencesRepository.setLoudnessGain(gainmB)
        }
    }

    fun resetEqualizer() {
        viewModelScope.launch {
            preferencesRepository.resetEqualizer()
        }
    }

    // ==========================================
    // FAVORIETEN / WISHLIST ACTIES
    // ==========================================

    fun toggleFavoriteStation(stationId: String) {
        viewModelScope.launch {
            preferencesRepository.toggleFavoriteStation(stationId)
        }
    }

    fun toggleFavoriteTrack(trackId: String) {
        viewModelScope.launch {
            preferencesRepository.toggleFavoriteTrack(trackId)
        }
    }

    fun toggleCurrentMediaFavorite() {
        val mediaId = _currentMediaId.value
        val title = _currentTitle.value
        when (currentMediaType.value) {
            MediaType.RADIO -> {
                val station = if (!mediaId.isNullOrEmpty()) RadioCatalog.findById(mediaId) else RadioCatalog.search(title, null).firstOrNull()
                val id = station?.id ?: mediaId
                if (id != null) {
                    toggleFavoriteStation(id)
                }
            }
            MediaType.TRACK -> {
                if (!mediaId.isNullOrEmpty()) {
                    toggleFavoriteTrack(mediaId)
                }
            }
            MediaType.YOUTUBE -> {
                if (!mediaId.isNullOrEmpty()) {
                    toggleFavoriteTrack(mediaId)
                }
            }
            MediaType.PODCAST -> {}
            null -> {}
        }
    }

    fun clearAllFavorites() {
        viewModelScope.launch {
            preferencesRepository.clearAllFavorites()
        }
    }

    // ==========================================
    // EIGEN ZENDERS (FASE 2)
    // ==========================================

    fun saveCustomStation(station: RadioStation) {
        viewModelScope.launch {
            preferencesRepository.saveCustomStation(station)
        }
    }

    fun deleteCustomStation(stationId: String) {
        viewModelScope.launch {
            preferencesRepository.deleteCustomStation(stationId)
        }
    }

    suspend fun validateStream(url: String): ValidationResult {
        return StreamValidator.validateStream(url)
    }

    fun rescheduleRecordingRules() {
        viewModelScope.launch {
            val rules = recordingRepository.getAllRules()
            RecordingScheduler.rescheduleAll(getApplication(), rules)
        }
    }

    fun loadRecordedFiles() {
        viewModelScope.launch {
            _recordedFiles.value = recordingRepository.loadRecordedFiles()
        }
    }

    fun saveRecordingRule(rule: RecordingRule) {
        viewModelScope.launch {
            recordingRepository.saveRule(rule)
        }
    }

    fun toggleRecordingRule(ruleId: String, enabled: Boolean) {
        viewModelScope.launch {
            recordingRepository.toggleRule(ruleId, enabled)
        }
    }

    fun deleteRecordingRule(ruleId: String) {
        viewModelScope.launch {
            val active = activeRecordingState.value
            if (active.isRecording && active.ruleId == ruleId) {
                stopActiveRecording()
            }
            recordingRepository.deleteRule(ruleId)
        }
    }

    fun stopActiveRecording() {
        val context = getApplication<Application>()
        val intent = Intent(context, RecordingService::class.java).apply {
            action = RecordingService.ACTION_STOP_RECORDING
        }
        context.startService(intent)
    }

    // ==========================================
    // Massa-opname methoden (Fase F4)
    // ==========================================

    fun toggleMassRecordingStation(stationId: String) {
        val current = _selectedMassRecordingStationIds.value
        _selectedMassRecordingStationIds.value = if (current.contains(stationId)) {
            current - stationId
        } else {
            current + stationId
        }
    }

    fun selectAllMassRecordingStations(stationIds: List<String>) {
        _selectedMassRecordingStationIds.value = stationIds.toSet()
    }

    fun clearMassRecordingSelection() {
        _selectedMassRecordingStationIds.value = emptySet()
    }

    fun startMassRecording(stationIds: Collection<String> = _selectedMassRecordingStationIds.value) {
        if (stationIds.isEmpty()) return
        val context = getApplication<Application>()
        val intent = Intent(context, MassRecordingService::class.java).apply {
            action = MassRecordingService.ACTION_START_MASS_RECORDING
            putStringArrayListExtra(MassRecordingService.EXTRA_STATION_IDS, ArrayList(stationIds))
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun stopMassRecording() {
        val context = getApplication<Application>()
        val intent = Intent(context, MassRecordingService::class.java).apply {
            action = MassRecordingService.ACTION_STOP_MASS_RECORDING
        }
        context.startService(intent)
    }

    fun stopMassRecordingStation(stationId: String) {
        val context = getApplication<Application>()
        val intent = Intent(context, MassRecordingService::class.java).apply {
            action = MassRecordingService.ACTION_STOP_STATION
            putExtra(MassRecordingService.EXTRA_STATION_ID, stationId)
        }
        context.startService(intent)
    }

    fun startSingleStationRecording(stationId: String) {
        val context = getApplication<Application>()
        val intent = Intent(context, MassRecordingService::class.java).apply {
            action = MassRecordingService.ACTION_START_STATION
            putExtra(MassRecordingService.EXTRA_STATION_ID, stationId)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    // ==========================================
    // WISHLIST ACTIES (FASE F5)
    // ==========================================

    fun addWishlistItem(artist: String, title: String) {
        val cleanArtist = artist.trim()
        val cleanTitle = title.trim()
        if (cleanArtist.isEmpty() && cleanTitle.isEmpty()) return

        val item = WishlistItem(
            artist = cleanArtist,
            title = cleanTitle,
            enabled = true
        )
        viewModelScope.launch {
            wishlistRepository.saveWishlistItem(item)
        }
    }

    fun deleteWishlistItem(itemId: String) {
        viewModelScope.launch {
            wishlistRepository.deleteWishlistItem(itemId)
        }
    }

    fun toggleWishlistItemEnabled(itemId: String) {
        viewModelScope.launch {
            wishlistRepository.toggleWishlistItemEnabled(itemId)
        }
    }

    fun setWishlistAutoRecordingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            wishlistRepository.setAutoRecordingEnabled(enabled)
            if (!enabled) {
                WishlistManager.stopCurrentRecording(getApplication())
            }
        }
    }

    fun stopWishlistRecording() {
        WishlistManager.stopCurrentRecording(getApplication())
    }

    fun deleteRecordedWishlistFile(file: RecordedWishlistFile) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                if (file.filePath.isNotEmpty()) {
                    val f = File(file.filePath)
                    if (f.exists()) f.delete()
                }
                if (file.uriString.startsWith("content://")) {
                    getApplication<Application>().contentResolver.delete(Uri.parse(file.uriString), null, null)
                }
            } catch (_: Exception) {}
            wishlistRepository.removeRecordedWishlistFile(file.id)
            wishlistRepository.removeRecordedWishlistFile(file.filePath)
            loadRecordedFiles()
        }
    }

    fun setRecordingSearchQuery(query: String) {
        _recordingSearchQuery.value = query
    }

    fun setRecordingSortOrder(sortOrder: RecordingSortOrder) {
        _recordingSortOrder.value = sortOrder
    }

    fun setRecordingSourceFilter(filter: RecordingSourceFilter) {
        _recordingSourceFilter.value = filter
    }

    fun renameRecordedFile(file: RecordedFile, newTitle: String, onResult: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val success = recordingRepository.renameRecordedFile(file, newTitle)
            if (success) {
                loadRecordedFiles()
            }
            onResult?.invoke(success)
        }
    }

    fun deleteRecordedFile(file: RecordedFile) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            recordingRepository.deleteRecordedFile(file)
            wishlistRepository.removeRecordedWishlistFile(file.id)
            wishlistRepository.removeRecordedWishlistFile(file.filePath)
            loadRecordedFiles()
        }
    }

    /**
     * Markeert alle opnames als gezien door de huidige tijdstempel op te slaan in DataStore.
     * Hierdoor verdwijnt de 'nieuw'-badge op het startscherm en in de navigatiebalk.
     */
    fun markRecordingsSeen() {
        viewModelScope.launch {
            preferencesRepository.markRecordingsSeen()
        }
    }

    fun addCurrentPlayingToWishlist(): String? {
        val title = _currentTitle.value.trim()
        val artist = _currentSubtitle.value.trim()
        if (title.isEmpty() && artist.isEmpty()) return null

        val (parsedArtist, parsedTitle) = WishlistManager.parseArtistAndTitle(title, artist)
        val finalArtist = parsedArtist.ifEmpty { artist }
        val finalTitle = parsedTitle.ifEmpty { title }

        addWishlistItem(finalArtist, finalTitle)
        return if (finalArtist.isNotEmpty() && finalTitle.isNotEmpty()) {
            "$finalArtist - $finalTitle"
        } else {
            finalArtist.ifEmpty { finalTitle }
        }
    }

    fun simulateWishlistMetadata(simulatedTitle: String, simulatedArtist: String?) {
        val currentMedia = _currentMediaId.value
        val station = currentMedia?.let { RadioCatalog.findById(it) }
            ?: PlaybackService.currentInstance?.currentRadioStation
            ?: RadioCatalog.STATIONS.firstOrNull()
            ?: return

        WishlistManager.simulateStreamMetadata(
            context = getApplication(),
            station = station,
            simulatedTitle = simulatedTitle,
            simulatedArtist = simulatedArtist
        )
    }

    suspend fun getEpgSchedule(stationId: String, date: LocalDate): List<EpgEntry> {
        return epgRepository.getSchedule(stationId, date)
    }

    fun playRecordedFile(file: RecordedFile) {
        val controller = mediaController ?: return
        PlaybackStateManager.clearRadioError()
        PlaybackStateManager.setCurrentMediaType(MediaType.TRACK)

        val mediaItem = MediaItem.Builder()
            .setMediaId(file.id)
            .setUri(Uri.parse(file.uriString))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(file.displayTitle)
                    .setArtist(file.stationName)
                    .build()
            )
            .build()

        controller.setMediaItem(mediaItem)
        controller.prepare()
        controller.play()

        viewModelScope.launch {
            preferencesRepository.saveLastPlayedItem(
                PlaybackItem(
                    mediaType = MediaType.TRACK,
                    id = file.id,
                    title = file.displayTitle,
                    uri = file.uriString,
                    positionMs = 0L,
                    subtitle = file.stationName,
                    durationMs = file.durationMs
                )
            )
        }
    }

    private fun syncPlayerState() {
        val controller = mediaController ?: return
        _isPlaying.value = controller.isPlaying
        _isShuffleEnabled.value = controller.shuffleModeEnabled
        _repeatState.value = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatState.ALL
            Player.REPEAT_MODE_ONE -> RepeatState.ONE
            else -> RepeatState.OFF
        }
        updateMetadata(controller.currentMediaItem)
        _currentPositionMs.value = controller.currentPosition.coerceAtLeast(0L)
        _currentDurationMs.value = controller.duration.coerceAtLeast(0L)

        if (controller.isPlaying) {
            startPositionTracker()
        }
    }

    private fun updateMetadata(mediaItem: MediaItem?) {
        if (mediaItem == null) {
            _currentMediaId.value = null
            _currentTitle.value = ""
            _currentSubtitle.value = ""
            _currentArtworkUri.value = null
            return
        }

        val showArtwork = showMetadataArtwork.value
        _currentMediaId.value = mediaItem.mediaId
        _currentTitle.value = mediaItem.mediaMetadata.title?.toString() ?: ""
        _currentSubtitle.value = if (showArtwork) mediaItem.mediaMetadata.artist?.toString() ?: "" else ""
        _currentArtworkUri.value = if (showArtwork) mediaItem.mediaMetadata.artworkUri?.toString() else null

        val isRadio = RadioCatalog.findById(mediaItem.mediaId) != null ||
                RadioCatalog.findByUrl(mediaItem.requestMetadata.mediaUri?.toString() ?: "") != null
        PlaybackStateManager.setCurrentMediaType(if (isRadio) MediaType.RADIO else MediaType.TRACK)
    }

    private fun startPositionTracker() {
        positionUpdateJob?.cancel()
        positionUpdateJob = viewModelScope.launch {
            while (isActive) {
                mediaController?.let { controller ->
                    if (controller.isPlaying) {
                        _currentPositionMs.value = controller.currentPosition.coerceAtLeast(0L)
                        _currentDurationMs.value = controller.duration.coerceAtLeast(0L)
                        applyCrossfadeVolume(controller)
                    }
                }
                delay(200L)
            }
        }
    }

    // ── Fase C5: vereenvoudigde fade (geen dual-player-crossfade) ──────────
    // Faadt de HUIDIGE player lineair naar 0 in de laatste crossfadeDurationMs
    // vóór het einde van een lokale track. Geen overlap met de volgende track
    // (geen twee players tegelijk) — de volgende track start op volume 1.0
    // via de reset in PlayerListener.onMediaItemTransition. Alleen actief voor
    // MediaType.TRACK; radio/podcast hebben geen bekend "einde" om naar te
    // faden en worden hier expliciet uitgesloten.
    private var crossfadeEnabled = false
    private var crossfadeDurationMs = 3000L

    private fun applyCrossfadeVolume(controller: MediaController) {
        if (!crossfadeEnabled || currentMediaType.value != MediaType.TRACK) {
            if (controller.volume < 1f) controller.volume = 1f
            return
        }
        val duration = controller.duration
        val position = controller.currentPosition
        if (duration <= 0L) return
        val remaining = duration - position
        if (remaining <= crossfadeDurationMs && remaining >= 0L) {
            val fraction = (remaining.toFloat() / crossfadeDurationMs.toFloat()).coerceIn(0f, 1f)
            controller.volume = fraction
        } else if (controller.volume < 1f) {
            controller.volume = 1f
        }
    }

    private fun stopPositionTracker() {
        positionUpdateJob?.cancel()
        positionUpdateJob = null
    }

    fun searchPodcasts(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isSearchingPodcasts.value = true
            try {
                val results = if (query.isBlank()) {
                    PodcastCatalog.getCategoryPodcasts(_selectedPodcastCategory.value)
                } else {
                    PodcastCatalog.searchPublicPodcasts(query)
                }
                _podcastSearchResults.value = results
            } catch (e: Exception) {
                _podcastSearchResults.value = PodcastCatalog.searchLocalCatalog(query)
            } finally {
                _isSearchingPodcasts.value = false
            }
        }
    }

    fun selectPodcastCategory(category: PodcastCategory) {
        _selectedPodcastCategory.value = category
        viewModelScope.launch(Dispatchers.IO) {
            _isSearchingPodcasts.value = true
            try {
                val results = PodcastCatalog.searchCategoryPodcasts(category)
                _podcastSearchResults.value = results
            } catch (e: Exception) {
                _podcastSearchResults.value = PodcastCatalog.getCategoryPodcasts(category)
            } finally {
                _isSearchingPodcasts.value = false
            }
        }
    }

    fun getPodcastEpisodesFlow(
        podcast: Podcast,
        forceRefresh: Boolean = false
    ): Flow<PodcastRepository.FeedResult> {
        return podcastRepository.getEpisodesFlow(podcast, forceRefresh)
    }

    suspend fun getPodcastEpisodes(podcast: Podcast, forceRefresh: Boolean = false): List<PodcastEpisode> {
        return podcastRepository.fetchEpisodes(podcast, forceRefresh)
    }

    /**
     * Speelt een aflevering bewust vanaf het begin, ongeacht een bewaarde positie.
     */
    fun playPodcastEpisodeFromStart(episode: PodcastEpisode, podcast: Podcast?) {
        viewModelScope.launch {
            preferencesRepository.clearEpisodeProgress(episode.id)
        }
        startPodcastPlayback(episode, podcast, forceStart = true)
    }

    fun playPodcastEpisode(episode: PodcastEpisode, podcast: Podcast?) {
        startPodcastPlayback(episode, podcast, forceStart = false)
    }

    private fun startPodcastPlayback(
        episode: PodcastEpisode,
        podcast: Podcast?,
        forceStart: Boolean
    ) {
        val controller = mediaController ?: return
        PlaybackStateManager.clearRadioError()
        PlaybackStateManager.setCurrentMediaType(MediaType.PODCAST)

        val uriToPlay = episode.localUri ?: episode.audioUrl
        val artUrl = episode.artworkUrl ?: podcast?.artworkUrl

        val mediaItem = MediaItem.Builder()
            .setMediaId(episode.id)
            .setUri(Uri.parse(uriToPlay))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(episode.title)
                    .setArtist(podcast?.author ?: episode.podcastTitle)
                    .setAlbumTitle(podcast?.title ?: episode.podcastTitle)
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    // Markeer dit item als podcast zodat de service het niet als
                    // muziektrack behandelt (crossfade) en de positie per aflevering bewaart.
                    .setExtras(Bundle().apply {
                        putBoolean(PlaybackService.EXTRA_IS_PODCAST, true)
                    })
                    .apply {
                        if (artUrl != null) {
                            setArtworkUri(Uri.parse(artUrl))
                        }
                    }
                    .build()
            )
            .build()

        // Hervatten waar de luisteraar gebleven was. Bij een (bijna) voltooide
        // aflevering start hij bewust opnieuw, anders lijkt de knop niets te doen.
        viewModelScope.launch {
            val saved = runCatching { preferencesRepository.getEpisodeProgress(episode.id) }.getOrNull()
            val resumeMs = when {
                forceStart -> 0L
                saved == null -> 0L
                saved.durationMs > 0L && saved.positionMs >= saved.durationMs - 15000L -> 0L
                saved.positionMs >= 10000L -> saved.positionMs
                else -> 0L
            }

            controller.setMediaItem(mediaItem, resumeMs)
            controller.prepare()
            controller.play()

            preferencesRepository.saveLastPlayedItem(
                PlaybackItem(
                    mediaType = MediaType.PODCAST,
                    id = episode.id,
                    title = episode.title,
                    uri = uriToPlay,
                    positionMs = resumeMs,
                    subtitle = podcast?.title ?: episode.podcastTitle,
                    durationMs = episode.durationMs
                )
            )
        }
    }

    fun downloadPodcastEpisode(episode: PodcastEpisode, podcast: Podcast) {
        PodcastDownloadManager.startDownload(getApplication(), episode, podcast)
    }

    fun cancelPodcastDownload(episodeId: String) {
        PodcastDownloadManager.cancelDownload(getApplication(), episodeId)
    }

    fun deleteDownloadedPodcastEpisode(episodeId: String) {
        viewModelScope.launch {
            podcastRepository.deleteDownloadedEpisode(episodeId)
        }
    }

    // ==========================================
    // PODCAST FAVORIETEN, PINS & ABONNEMENTEN
    // ==========================================

    fun toggleFavoritePodcast(podcastId: String) {
        viewModelScope.launch {
            preferencesRepository.toggleFavoritePodcast(podcastId)
        }
    }

    fun togglePinnedPodcast(podcastId: String) {
        viewModelScope.launch {
            preferencesRepository.togglePinnedPodcast(podcastId)
        }
    }

    /**
     * Voeg toe aan abonnementen én plan de nieuwe-afleveringen-checker als dit de eerste is.
     */
    fun savePodcast(podcast: Podcast) {
        viewModelScope.launch {
            val wasEmpty = savedPodcasts.value.isEmpty()
            preferencesRepository.savePodcast(podcast)
            // Sla de nieuwste aflevering direct op als baseline, zodat we niet
            // meteen een notificatie sturen voor iets wat de gebruiker al kent.
            // Let op: álle huidige afleveringen als gezien markeren, niet alleen de
            // nieuwste — anders meldt de checker de rest als "nieuw" bij de eerste
            // controle-ronde.
            try {
                val episodes = podcastRepository.fetchEpisodes(podcast, forceRefresh = false, maxEpisodes = 30)
                if (episodes.isNotEmpty()) {
                    preferencesRepository.markEpisodesSeen(podcast.id, episodes.map { it.id })
                }
            } catch (_: Exception) {}
            // Altijd (her)plannen: schedule() is idempotent en pakt ook een gewijzigd
            // interval of een nieuw abonnement mee.
            nl.jelle.radiomuziek.podcast.PodcastNewEpisodeChecker.schedule(getApplication())
        }
    }

    fun removeSavedPodcast(podcastId: String) {
        viewModelScope.launch {
            preferencesRepository.removeSavedPodcast(podcastId)
            if (savedPodcasts.value.isEmpty()) {
                nl.jelle.radiomuziek.podcast.PodcastNewEpisodeChecker.cancel(getApplication())
            }
        }
    }

    fun isSavedPodcastFlow(podcastId: String): kotlinx.coroutines.flow.Flow<Boolean> =
        preferencesRepository.savedPodcastsFlow.map { list -> list.any { it.id == podcastId } }

    // ==========================================
    // PODCASTINSTELLINGEN, AUTO-DOWNLOAD & VOORTGANG
    // ==========================================

    val podcastEpisodeProgress: StateFlow<Map<String, PreferencesRepository.EpisodeProgress>> =
        preferencesRepository.podcastEpisodeProgressFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val podcastAutoDownloadEnabled: StateFlow<Boolean> =
        preferencesRepository.podcastAutoDownloadEnabledFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val podcastAutoDownloadCount: StateFlow<Int> =
        preferencesRepository.podcastAutoDownloadCountFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 3)

    val podcastAutoDownloadWifiOnly: StateFlow<Boolean> =
        preferencesRepository.podcastAutoDownloadWifiOnlyFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val podcastNotificationsEnabled: StateFlow<Boolean> =
        preferencesRepository.podcastNotificationsEnabledFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val podcastCheckIntervalHours: StateFlow<Int> =
        preferencesRepository.podcastCheckIntervalHoursFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 6)

    fun setPodcastAutoDownloadEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setPodcastAutoDownloadEnabled(enabled) }
    }

    fun setPodcastAutoDownloadCount(count: Int) {
        viewModelScope.launch { preferencesRepository.setPodcastAutoDownloadCount(count) }
    }

    fun setPodcastAutoDownloadWifiOnly(wifiOnly: Boolean) {
        viewModelScope.launch { preferencesRepository.setPodcastAutoDownloadWifiOnly(wifiOnly) }
    }

    fun setPodcastNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setPodcastNotificationsEnabled(enabled) }
    }

    /** Zet het controle-interval en herplant direct het achtergrondalarm. */
    fun setPodcastCheckIntervalHours(hours: Int) {
        viewModelScope.launch {
            preferencesRepository.setPodcastCheckIntervalHours(hours)
            PodcastNewEpisodeChecker.schedule(getApplication())
        }
    }

    /** Per-podcast auto-download aan/uit. */
    fun setPodcastAutoDownload(podcastId: String, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSavedPodcastSettings(podcastId) {
                it.copy(autoDownloadEnabled = enabled)
            }
        }
    }

    fun setPodcastEpisodesToKeep(podcastId: String, count: Int) {
        viewModelScope.launch {
            preferencesRepository.updateSavedPodcastSettings(podcastId) {
                it.copy(autoDownloadCount = count.coerceIn(1, 10))
            }
        }
    }

    fun setPodcastNotifications(podcastId: String, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSavedPodcastSettings(podcastId) {
                it.copy(notificationsEnabled = enabled)
            }
        }
    }

    /** Markeert een aflevering handmatig als beluisterd of onbeluisterd. */
    fun setEpisodePlayed(episodeId: String, played: Boolean) {
        viewModelScope.launch { preferencesRepository.setEpisodePlayed(episodeId, played) }
    }

    /**
     * Voert de nieuwe-afleveringen-check nu uit in plaats van te wachten op het
     * achtergrondalarm. Geeft het aantal nieuwe afleveringen terug voor de UI.
     */
    private val _isCheckingPodcasts = MutableStateFlow(false)
    val isCheckingPodcasts: StateFlow<Boolean> = _isCheckingPodcasts.asStateFlow()

    fun checkPodcastsNow() {
        if (_isCheckingPodcasts.value) return
        viewModelScope.launch {
            _isCheckingPodcasts.value = true
            try {
                val saved = savedPodcasts.value
                for (podcast in saved) {
                    runCatching {
                        podcastRepository.fetchEpisodes(podcast, forceRefresh = true, maxEpisodes = 30)
                    }
                }
                // Laat het echte werk door de checker doen (meldingen + auto-download),
                // zodat handmatig en periodiek exact hetzelfde pad volgen.
                val ctx = getApplication<android.app.Application>()
                ctx.sendBroadcast(
                    android.content.Intent(ctx, PodcastNewEpisodeChecker::class.java).apply {
                        action = "nl.jelle.radiomuziek.CHECK_NEW_PODCAST_EPISODES"
                    }
                )
            } finally {
                _isCheckingPodcasts.value = false
            }
        }
    }

    override fun onCleared() {
        stopPositionTracker()
        mediaController?.release()
        super.onCleared()
    }

    private inner class PlayerListener : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (isPlaying) {
                startPositionTracker()
            } else {
                stopPositionTracker()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            updateMetadata(mediaItem)
            mediaController?.let {
                _currentPositionMs.value = it.currentPosition.coerceAtLeast(0L)
                _currentDurationMs.value = it.duration.coerceAtLeast(0L)
                // Fase C5: volume resetten na een faded afspeel-einde, anders blijft
                // de volgende track op het uitgefadede niveau staan.
                if (it.volume < 1f) it.volume = 1f
            }
            bumpQueueVersion()
        }

        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            bumpQueueVersion()
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            val showArtwork = showMetadataArtwork.value
            val titleStr = mediaMetadata.title?.toString()
            val artistStr = mediaMetadata.artist?.toString()
            if (!titleStr.isNullOrBlank()) {
                _currentTitle.value = titleStr
            }
            if (!artistStr.isNullOrBlank() && showArtwork) {
                _currentSubtitle.value = artistStr
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            mediaController?.let {
                _currentPositionMs.value = it.currentPosition.coerceAtLeast(0L)
                _currentDurationMs.value = it.duration.coerceAtLeast(0L)
            }
        }
    }
}
