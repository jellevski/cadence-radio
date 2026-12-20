package nl.jelle.radiomuziek.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.media.utils.MediaConstants
import androidx.media3.cast.CastPlayer
import androidx.media3.cast.SessionAvailabilityListener
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.audio.AudioEffectsManager
import nl.jelle.radiomuziek.cast.CastAvailability
import nl.jelle.radiomuziek.data.MusicRepository
import nl.jelle.radiomuziek.data.PlaybackDataSourceFactory
import nl.jelle.radiomuziek.data.PreferencesRepository
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.data.StreamVariantSelector
import nl.jelle.radiomuziek.model.BitratePreference
import nl.jelle.radiomuziek.model.MediaType
import nl.jelle.radiomuziek.model.PlaybackItem
import nl.jelle.radiomuziek.model.SleepTimerState
import nl.jelle.radiomuziek.recording.RecordingRepository
import nl.jelle.radiomuziek.ui.MainActivity
import nl.jelle.radiomuziek.ytmusic.YtDataSources
import nl.jelle.radiomuziek.ytmusic.YtInnerTubeClient

/**
 * Media3 MediaLibraryService die ExoPlayer op de voorgrond uitvoert,
 * de mediabibliotheek aanbiedt aan Android Auto en systeem-browsers,
 * audio-focus beheert, meldingen toont, radio stream retries afhandelt en
 * persistentie van het laatst gespeelde item verzorgt.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaLibraryService() {

    companion object {
        const val CHANNEL_ID = "radiomuziek_playback_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_RESUME_LAST = "nl.jelle.radiomuziek.ACTION_RESUME_LAST"
        const val ACTION_PLAY_RADIO = "nl.jelle.radiomuziek.ACTION_PLAY_RADIO"
        const val ACTION_SET_SLEEP_TIMER = "nl.jelle.radiomuziek.ACTION_SET_SLEEP_TIMER"
        const val ACTION_CANCEL_SLEEP_TIMER = "nl.jelle.radiomuziek.ACTION_CANCEL_SLEEP_TIMER"
        const val ACTION_WIDGET_PLAY_PAUSE = "nl.jelle.radiomuziek.ACTION_WIDGET_PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "nl.jelle.radiomuziek.ACTION_WIDGET_NEXT"
        const val ACTION_WIDGET_PREVIOUS = "nl.jelle.radiomuziek.ACTION_WIDGET_PREVIOUS"

        const val EXTRA_STATION_ID = "extra_station_id"
        const val EXTRA_SLEEP_MINUTES = "extra_sleep_minutes"

        /** MediaMetadata-extrasleutel die een item als podcastaflevering markeert. */
        const val EXTRA_IS_PODCAST = "nl.jelle.radiomuziek.extra.IS_PODCAST"

        @Volatile
        var currentInstance: PlaybackService? = null
            private set

        fun startResume(context: Context) {
            val intent = Intent(context, PlaybackService::class.java).apply {
                action = ACTION_RESUME_LAST
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var player: ExoPlayer
    private var castPlayer: CastPlayer? = null
    private var mediaSession: MediaLibrarySession? = null
    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var musicRepository: MusicRepository
    private lateinit var recordingRepository: RecordingRepository
    private lateinit var autoMediaTreeProvider: AutoMediaTreeProvider
    private lateinit var audioEffectsManager: AudioEffectsManager
    private lateinit var audioAttributes: AudioAttributes

    @Volatile
    private var currentBitratePreference: BitratePreference = BitratePreference.AUTO
    @Volatile
    private var currentShowArtwork: Boolean = true
    @Volatile
    private var currentPauseOnInterruption: Boolean = true
    @Volatile
    var currentRadioStation: nl.jelle.radiomuziek.model.RadioStation? = null
        private set

    private var positionSaveJob: Job? = null
    private var radioRetryJob: Job? = null
    private var sleepTimerJob: Job? = null
    private val radioRecovery = RadioRecoveryPolicy(clockMs = SystemClock::elapsedRealtime)

    override fun onCreate() {
        super.onCreate()
        currentInstance = this
        nl.jelle.radiomuziek.ytmusic.YtPoToken.init(this)
        preferencesRepository = PreferencesRepository.getInstance(this)
        musicRepository = MusicRepository(this)
        recordingRepository = RecordingRepository.getInstance(this)
        autoMediaTreeProvider = AutoMediaTreeProvider(
            context = this,
            preferencesRepository = preferencesRepository,
            musicRepository = musicRepository,
            recordingRepository = recordingRepository
        )
        createNotificationChannel()

        audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(60_000, 300_000, 2_500, 5_000)
            .setBackBuffer(30_000, true)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(
                    PlaybackDataSourceFactory(this) { YtDataSources.factory(this) }
                )
            )
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(PlayerEventListener(player))

        // Initialiseer AudioEffectsManager voor Equalizer, BassBoost, Virtualizer en LoudnessEnhancer
        audioEffectsManager = AudioEffectsManager(this)
        serviceScope.launch {
            preferencesRepository.equalizerStateFlow.collect { state ->
                audioEffectsManager.applyState(state)
            }
        }

        // Reageer op veranderingen in audio-onderbrekingen (audio-focus beheer)
        serviceScope.launch {
            preferencesRepository.pauseOnInterruptionFlow.collect { pauseOnInterruption ->
                currentPauseOnInterruption = pauseOnInterruption
                player.setAudioAttributes(audioAttributes, pauseOnInterruption)
            }
        }

        // Reageer op veranderingen in bitrate-voorkeur en pas track selector / actieve stream aan
        serviceScope.launch {
            preferencesRepository.bitratePreferenceFlow.collect { preference ->
                val previousPreference = currentBitratePreference
                currentBitratePreference = preference
                val activePlayer = getActivePlayer()
                applyBitrateParameters(activePlayer, preference)

                val currentMediaItem = activePlayer.currentMediaItem ?: return@collect
                if (PlaybackStateManager.currentMediaType.value != MediaType.RADIO) return@collect
                val station = resolveRadioStation(currentMediaItem) ?: return@collect
                val targetVariant = StreamVariantSelector.selectStreamVariant(station, preference)
                val change = RadioBitratePreferenceChange.plan(
                    previous = previousPreference,
                    preference = preference,
                    currentUrl = currentMediaItem.localConfiguration?.uri?.toString(),
                    targetUrl = targetVariant.url,
                    playWhenReady = activePlayer.playWhenReady,
                    stopped = activePlayer.playbackState == Player.STATE_IDLE && activePlayer.playerError == null,
                    recovering = radioRecovery.hasPendingRetry || activePlayer.playerError != null
                ) ?: return@collect

                // Revoke the old URL's retry even when the new preference selects this same URL.
                cancelRadioRecovery()
                PlaybackStateManager.clearRadioError()
                if (!change.reload) return@collect

                // Preserve metadata and pause/stop intent; playRadioInternal always starts playback.
                if (!change.playWhenReady) activePlayer.pause()
                activePlayer.setMediaItem(currentMediaItem.buildUpon().setUri(Uri.parse(targetVariant.url)).build())
                if (change.prepare) activePlayer.prepare()
                if (change.playWhenReady) activePlayer.play()
            }
        }

        // Reageer op veranderingen in media metadata/albumhoes voorkeur
        serviceScope.launch {
            preferencesRepository.showMetadataArtworkFlow.collect { show ->
                currentShowArtwork = show
                nl.jelle.radiomuziek.widget.MediaWidgetManager.updateAllWidgets(this@PlaybackService)
            }
        }

        val initialSession = if (player.audioSessionId == C.AUDIO_SESSION_ID_UNSET) 0 else player.audioSessionId
        audioEffectsManager.attachAudioSession(initialSession)

        // Initialiseer CastPlayer indien Google Play Services en CastContext beschikbaar zijn
        if (CastAvailability.isCastAvailable(this)) {
            try {
                val castContext = CastAvailability.getCastContext(this)
                if (castContext != null) {
                    val cp = CastPlayer(castContext)
                    cp.setAudioAttributes(audioAttributes, false)
                    cp.addListener(PlayerEventListener(cp))
                    cp.setSessionAvailabilityListener(object : SessionAvailabilityListener {
                        override fun onCastSessionAvailable() {
                            val active = mediaSession?.player ?: player
                            val currentItem = active.currentMediaItem
                            val currentPos = active.currentPosition
                            val wasPlaying = active.playWhenReady

                            cancelRadioRecovery()
                            active.stop()
                            audioEffectsManager.setCastActive(true)
                            mediaSession?.setPlayer(cp)

                            if (currentItem != null) {
                                cp.setMediaItem(currentItem, currentPos)
                                cp.prepare()
                                if (wasPlaying) cp.play() else cp.pause()
                            }
                            val deviceName = castContext.sessionManager.currentCastSession?.castDevice?.friendlyName
                            PlaybackStateManager.setCastDeviceName(deviceName)
                        }

                        override fun onCastSessionUnavailable() {
                            val active = mediaSession?.player ?: cp
                            val currentItem = active.currentMediaItem
                            val currentPos = active.currentPosition
                            val wasPlaying = active.playWhenReady

                            cancelRadioRecovery()
                            cp.stop()
                            mediaSession?.setPlayer(player)
                            audioEffectsManager.setCastActive(false)
                            val activeSession = if (player.audioSessionId == C.AUDIO_SESSION_ID_UNSET) 0 else player.audioSessionId
                            audioEffectsManager.attachAudioSession(activeSession)

                            if (currentItem != null) {
                                player.setMediaItem(currentItem, currentPos)
                                player.prepare()
                                if (wasPlaying) player.play() else player.pause()
                            }
                            PlaybackStateManager.setCastDeviceName(null)
                        }
                    })
                    castPlayer = cp
                }
            } catch (_: Throwable) {
                castPlayer = null
            }
        }

        val notificationProvider = RadioMediaNotificationProvider(this)
        setMediaNotificationProvider(notificationProvider)

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val sessionExtras = Bundle().apply {
            putBoolean(MediaConstants.SESSION_EXTRAS_KEY_SLOT_RESERVATION_SKIP_TO_NEXT, true)
            putBoolean(MediaConstants.SESSION_EXTRAS_KEY_SLOT_RESERVATION_SKIP_TO_PREV, true)
        }

        mediaSession = MediaLibrarySession.Builder(this, player, MediaLibrarySessionCallback())
            .setSessionActivity(sessionActivityIntent)
            .setSessionExtras(sessionExtras)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaSession
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_RESUME_LAST -> {
                resumeLastPlayedItem()
            }
            ACTION_PLAY_RADIO -> {
                val stationId = intent.getStringExtra(EXTRA_STATION_ID)
                if (stationId != null) {
                    playRadioStationById(stationId)
                }
            }
            ACTION_SET_SLEEP_TIMER -> {
                val minutes = intent.getIntExtra(EXTRA_SLEEP_MINUTES, 0)
                if (minutes > 0) {
                    startSleepTimer(minutes)
                }
            }
            ACTION_CANCEL_SLEEP_TIMER -> {
                cancelSleepTimer()
            }
            ACTION_WIDGET_PLAY_PAUSE -> {
                togglePlayPause()
            }
            ACTION_WIDGET_NEXT -> {
                skipToNext()
            }
            ACTION_WIDGET_PREVIOUS -> {
                skipToPrevious()
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    fun getActivePlayer(): Player {
        return mediaSession?.player ?: player
    }

    fun togglePlayPause() {
        serviceScope.launch {
            val activePlayer = getActivePlayer()
            if (activePlayer.playWhenReady) {
                cancelRadioRecovery()
                activePlayer.pause()
            } else {
                if (activePlayer.currentMediaItem != null) {
                    if (activePlayer.playbackState == Player.STATE_IDLE || activePlayer.playerError != null) {
                        activePlayer.prepare()
                    }
                    activePlayer.play()
                } else {
                    resumeLastPlayedItem()
                }
            }
        }
    }

    fun skipToNext() {
        serviceScope.launch {
            val activePlayer = getActivePlayer()
            val currentType = PlaybackStateManager.currentMediaType.value
            val currentId = activePlayer.currentMediaItem?.mediaId?.removePrefix(AutoMediaTreeProvider.PREFIX_STATION)
            val isRadio = currentType == MediaType.RADIO ||
                    (currentId?.let { RadioCatalog.findById(it) != null } == true)

            if (isRadio) {
                val stations = RadioCatalog.getAllStations()
                val currentIndex = stations.indexOfFirst { it.id == currentId }
                val nextStation = if (currentIndex != -1 && currentIndex + 1 < stations.size) {
                    stations[currentIndex + 1]
                } else {
                    stations.firstOrNull()
                }
                if (nextStation != null) {
                    playRadioInternal(nextStation)
                }
            } else {
                if (activePlayer.hasNextMediaItem()) {
                    activePlayer.seekToNextMediaItem()
                }
            }
        }
    }

    fun skipToPrevious() {
        serviceScope.launch {
            val activePlayer = getActivePlayer()
            val currentType = PlaybackStateManager.currentMediaType.value
            val currentId = activePlayer.currentMediaItem?.mediaId?.removePrefix(AutoMediaTreeProvider.PREFIX_STATION)
            val isRadio = currentType == MediaType.RADIO ||
                    (currentId?.let { RadioCatalog.findById(it) != null } == true)

            if (isRadio) {
                val stations = RadioCatalog.getAllStations()
                val currentIndex = stations.indexOfFirst { it.id == currentId }
                val prevStation = if (currentIndex > 0) {
                    stations[currentIndex - 1]
                } else {
                    stations.lastOrNull()
                }
                if (prevStation != null) {
                    playRadioInternal(prevStation)
                }
            } else {
                if (activePlayer.hasPreviousMediaItem()) {
                    activePlayer.seekToPreviousMediaItem()
                } else {
                    activePlayer.seekTo(0L)
                }
            }
        }
    }

    fun stopPlaybackService() {
        cancelRadioRecovery()
        serviceScope.launch {
            val activePlayer = getActivePlayer()
            activePlayer.pause() // stop() alone can retain playWhenReady=true.
            activePlayer.stop()
            if (currentRadioStation != null) {
                nl.jelle.radiomuziek.recording.WishlistManager.onRadioPlaybackPausedOrStopped(this@PlaybackService)
                currentRadioStation = null
            }
            PlaybackStateManager.clearRadioError()
            stopPositionTicker()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
            nl.jelle.radiomuziek.widget.MediaWidgetManager.updateAllWidgets(this@PlaybackService, forcedIsPlaying = false)
        }
    }

    private fun resumeLastPlayedItem() {
        serviceScope.launch {
            val item = preferencesRepository.getLastPlayedItem() ?: return@launch
            val activePlayer = mediaSession?.player ?: player
            if (activePlayer.isPlaying) {
                return@launch
            }

            when (item.mediaType) {
                MediaType.RADIO -> {
                    val station = RadioCatalog.findById(item.id) ?: RadioCatalog.findByUrl(item.uri)
                    if (station != null) {
                        playRadioInternal(station)
                    }
                }
                MediaType.TRACK, MediaType.PODCAST, MediaType.YOUTUBE -> {
                    val isPodcast = item.mediaType == MediaType.PODCAST
                    val mediaItem = MediaItem.Builder()
                        .setMediaId(item.id)
                        .setUri(Uri.parse(item.uri))
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(item.title)
                                .setArtist(item.subtitle)
                                .apply {
                                    if (isPodcast) {
                                        setExtras(Bundle().apply {
                                            putBoolean(EXTRA_IS_PODCAST, true)
                                        })
                                    }
                                }
                                .build()
                        )
                        .build()

                    // Voor een podcast de per-aflevering bewaarde positie gebruiken;
                    // die is nauwkeuriger dan de laatste globale positie.
                    val resumeMs = if (isPodcast) {
                        val saved = runCatching {
                            preferencesRepository.getEpisodeProgress(item.id)
                        }.getOrNull()
                        when {
                            saved == null -> item.positionMs
                            saved.durationMs > 0L && saved.positionMs >= saved.durationMs - 15000L -> 0L
                            saved.positionMs >= 10000L -> saved.positionMs
                            else -> 0L
                        }
                    } else {
                        item.positionMs
                    }

                    activePlayer.setMediaItem(mediaItem, resumeMs)
                    activePlayer.prepare()
                    activePlayer.play()
                    PlaybackStateManager.setCurrentMediaType(item.mediaType)
                    PlaybackStateManager.clearRadioError()
                }
            }
        }
    }

    fun playRadioStationById(stationId: String) {
        val station = RadioCatalog.findById(stationId) ?: return
        playRadioInternal(station)
    }

    fun applyBitrateParameters(player: Player, preference: BitratePreference) {
        try {
            val currentParams = player.trackSelectionParameters
            val builder = currentParams.buildUpon()
            when (preference) {
                BitratePreference.LOW -> {
                    builder.setMaxAudioBitrate(96_000)
                    builder.setForceLowestBitrate(true)
                }
                BitratePreference.MEDIUM -> {
                    builder.setMaxAudioBitrate(192_000)
                    builder.setForceLowestBitrate(false)
                    builder.setForceHighestSupportedBitrate(false)
                }
                BitratePreference.HIGH -> {
                    builder.setMaxAudioBitrate(Int.MAX_VALUE)
                    builder.setForceLowestBitrate(false)
                    builder.setForceHighestSupportedBitrate(true)
                }
                BitratePreference.AUTO -> {
                    builder.setMaxAudioBitrate(Int.MAX_VALUE)
                    builder.setForceLowestBitrate(false)
                    builder.setForceHighestSupportedBitrate(false)
                }
            }
            player.trackSelectionParameters = builder.build()
        } catch (_: Throwable) {
            // Fallback als de speler track selection parameters niet ondersteunt
        }
    }

    private fun playRadioInternal(station: nl.jelle.radiomuziek.model.RadioStation) {
        if (currentRadioStation != null && currentRadioStation?.id != station.id) {
            nl.jelle.radiomuziek.recording.WishlistManager.onStationChanged(this, station)
        }
        currentRadioStation = station

        cancelRadioRecovery()
        PlaybackStateManager.clearRadioError()
        PlaybackStateManager.setCurrentMediaType(MediaType.RADIO)

        val selectedVariant = StreamVariantSelector.selectStreamVariant(station, currentBitratePreference)
        val activePlayer = mediaSession?.player ?: player
        applyBitrateParameters(activePlayer, currentBitratePreference)

        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(station.name)
        if (currentShowArtwork && station.description.isNotBlank()) {
            metadataBuilder.setArtist(station.description)
        }

        val mediaItem = MediaItem.Builder()
            .setMediaId(station.id)
            .setUri(Uri.parse(selectedVariant.url))
            .setMediaMetadata(metadataBuilder.build())
            .build()

        activePlayer.setMediaItem(mediaItem)
        activePlayer.prepare()
        activePlayer.play()

        serviceScope.launch {
            val playbackItem = PlaybackItem(
                mediaType = MediaType.RADIO,
                id = station.id,
                title = station.name,
                uri = selectedVariant.url,
                positionMs = 0L,
                subtitle = if (currentShowArtwork) station.description else "",
                durationMs = 0L
            )
            preferencesRepository.saveLastPlayedItem(playbackItem)
        }
    }

    private fun resolveRadioStation(item: MediaItem?): nl.jelle.radiomuziek.model.RadioStation? {
        if (item == null) return null
        val id = item.mediaId.removePrefix(AutoMediaTreeProvider.PREFIX_STATION)
        return RadioCatalog.findById(id)
            ?: item.localConfiguration?.uri?.toString()?.let(RadioCatalog::findByUrl)
    }

    private fun radioSnapshot(source: Player): RadioRecoveryPolicy.Snapshot {
        val item = source.currentMediaItem
        return RadioRecoveryPolicy.Snapshot(
            owner = source,
            item = item,
            stationId = resolveRadioStation(item)?.id,
            url = item?.localConfiguration?.uri?.toString().orEmpty(),
            playWhenReady = source.playWhenReady,
            isPlaying = source.isPlaying,
            stopped = source.playbackState == Player.STATE_IDLE && source.playerError == null
        )
    }

    private fun cancelRadioRecovery() {
        radioRecovery.cancelPending()
        radioRetryJob?.cancel()
        radioRetryJob = null
    }

    private fun syncRadioRecovery(source: Player) {
        if (source !== getActivePlayer()) return
        if (radioRecovery.observe(radioSnapshot(source))) {
            radioRetryJob?.cancel()
            radioRetryJob = null
        }
        if (radioRecovery.shouldClearVisibleError(radioSnapshot(source))) {
            // Do not keep a stale retry banner visible while the stream is playing.
            // The finite retry budget remains intact inside RadioRecoveryPolicy.
            PlaybackStateManager.clearRadioError()
        }
    }

    /** Terminal errors and clean radio EOF share one budget; Media3 owns in-load/HLS retries. */
    private fun handleRadioStreamEnd(source: Player) {
        if (source !== getActivePlayer()) return
        val station = resolveRadioStation(source.currentMediaItem) ?: return
        val snapshot = radioSnapshot(source)
        if (!snapshot.playWhenReady) return
        val retry = radioRecovery.onFailure(
            snapshot,
            StreamVariantSelector.getAvailableVariants(station).map { it.url }
        )
        if (retry == null) {
            if (!radioRecovery.hasPendingRetry && radioRecovery.attempts >= radioRecovery.maxAttempts) {
                PlaybackStateManager.setRadioError(getString(R.string.radio_error_failed), radioRecovery.maxAttempts)
            }
            return
        }
        PlaybackStateManager.setRadioError(
            getString(R.string.radio_retry_status, retry.attempt, radioRecovery.maxAttempts), retry.attempt
        )
        val failedItem = source.currentMediaItem ?: return
        radioRetryJob?.cancel()
        radioRetryJob = serviceScope.launch {
            delay(retry.delayMs)
            // Never fetch a different active player/item after the delay (radio A -> podcast B).
            if (!isActive || source !== getActivePlayer() || !radioRecovery.claim(retry, radioSnapshot(source))) {
                return@launch
            }
            val replacement = failedItem.buildUpon().setUri(Uri.parse(retry.url)).build()
            if (!radioRecovery.adoptRetryItem(retry, replacement)) return@launch
            radioRetryJob = null
            // Replacing also reopens clean EOF at the live edge instead of preparing an ended item.
            source.setMediaItem(replacement)
            source.prepare()
            source.play()
        }
    }

    private fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        PlaybackStateManager.setSleepTimerState(SleepTimerState(isActive = true, remainingMinutes = minutes))

        sleepTimerJob = serviceScope.launch {
            var remaining = minutes
            while (isActive && remaining > 0) {
                delay(60_000L)
                remaining--
                if (remaining > 0) {
                    PlaybackStateManager.setSleepTimerState(
                        SleepTimerState(isActive = true, remainingMinutes = remaining)
                    )
                } else {
                    PlaybackStateManager.setSleepTimerState(
                        SleepTimerState(isActive = false, remainingMinutes = 0)
                    )
                    val p = mediaSession?.player ?: player
                    p.pause()
                }
            }
        }
    }

    private fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        PlaybackStateManager.setSleepTimerState(SleepTimerState(isActive = false, remainingMinutes = 0))
    }

    private var lastSavedEpisodePositionMs = -1L

    private fun startPositionTicker() {
        positionSaveJob?.cancel()
        positionSaveJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val p = mediaSession?.player ?: player
                val mediaType = PlaybackStateManager.currentMediaType.value
                if (p.isPlaying && (mediaType == MediaType.TRACK || mediaType == MediaType.PODCAST)) {
                    if (mediaType == MediaType.PODCAST) {
                        // Per aflevering bewaren, in blokken van 5 s om DataStore-schrijfacties
                        // te beperken. De UI leest deze map voor de voortgangsbalk en resume.
                        val episodeId = p.currentMediaItem?.mediaId
                        val pos = p.currentPosition
                        if (episodeId != null && kotlin.math.abs(pos - lastSavedEpisodePositionMs) >= 5000L) {
                            lastSavedEpisodePositionMs = pos
                            val duration = p.duration.coerceAtLeast(0L)
                            val nearEnd = duration > 0L && pos >= duration - 10_000L
                            preferencesRepository.saveEpisodeProgress(
                                episodeId = episodeId,
                                positionMs = if (nearEnd) 0L else pos,
                                durationMs = duration,
                                isPlayed = nearEnd
                            )
                        }
                    } else {
                        preferencesRepository.updateLastPlayedPosition(p.currentPosition)
                    }
                }
            }
        }
    }

    private fun stopPositionTicker() {
        positionSaveJob?.cancel()
        positionSaveJob = null
        val mediaType = PlaybackStateManager.currentMediaType.value
        if (mediaType == MediaType.TRACK || mediaType == MediaType.PODCAST) {
            serviceScope.launch {
                val p = mediaSession?.player ?: player
                if (mediaType == MediaType.PODCAST) {
                    val episodeId = p.currentMediaItem?.mediaId
                    if (episodeId != null) {
                        val pos = p.currentPosition
                        val duration = p.duration.coerceAtLeast(0L)
                        val nearEnd = duration > 0L && pos >= duration - 10_000L
                        preferencesRepository.saveEpisodeProgress(
                            episodeId = episodeId,
                            positionMs = if (nearEnd) 0L else pos,
                            durationMs = duration,
                            isPlayed = nearEnd
                        )
                    }
                } else {
                    preferencesRepository.updateLastPlayedPosition(p.currentPosition)
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.app_name)
            val importance = NotificationManager.IMPORTANCE_LOW
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = "Media-afspeelbediening voor Radio en Muziek"
                setShowBadge(false)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        if (currentRadioStation != null) {
            nl.jelle.radiomuziek.recording.WishlistManager.onRadioPlaybackPausedOrStopped(this)
            currentRadioStation = null
        }
        if (currentInstance == this) {
            currentInstance = null
        }
        nl.jelle.radiomuziek.widget.MediaWidgetManager.updateAllWidgets(this, forcedIsPlaying = false)
        positionSaveJob?.cancel()
        radioRetryJob?.cancel()
        sleepTimerJob?.cancel()
        serviceScope.cancel()
        audioEffectsManager.release()

        mediaSession?.run {
            castPlayer?.release()
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    private inner class PlayerEventListener(private val source: Player) : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            if (source !== player || source !== getActivePlayer()) return
            val target = if (audioSessionId == C.AUDIO_SESSION_ID_UNSET) 0 else audioSessionId
            audioEffectsManager.attachAudioSession(target)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (source !== getActivePlayer()) return
            syncRadioRecovery(source)
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    PlaybackStateManager.setIsBuffering(true)
                }
                Player.STATE_READY -> {
                    PlaybackStateManager.setIsBuffering(false)
                    if (source === player) {
                        val target = if (player.audioSessionId == C.AUDIO_SESSION_ID_UNSET) 0 else player.audioSessionId
                        audioEffectsManager.attachAudioSession(target)
                    }
                }
                Player.STATE_ENDED -> {
                    PlaybackStateManager.setIsBuffering(false)
                    handleRadioStreamEnd(source)
                    if (currentRadioStation != null && radioRecovery.shouldNotifyWishlistOnTerminalState()) {
                        nl.jelle.radiomuziek.recording.WishlistManager.onRadioPlaybackPausedOrStopped(this@PlaybackService)
                    }
                }
                Player.STATE_IDLE -> {
                    PlaybackStateManager.setIsBuffering(false)
                    if (currentRadioStation != null && radioRecovery.shouldNotifyWishlistOnTerminalState()) {
                        nl.jelle.radiomuziek.recording.WishlistManager.onRadioPlaybackPausedOrStopped(this@PlaybackService)
                    }
                }
            }
            nl.jelle.radiomuziek.widget.MediaWidgetManager.updateAllWidgets(this@PlaybackService)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            syncRadioRecovery(source)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (source !== getActivePlayer()) return
            syncRadioRecovery(source)
            if (isPlaying) {
                startPositionTicker()
            } else {
                stopPositionTicker()
                if (currentRadioStation != null && radioRecovery.shouldNotifyWishlistOnTerminalState()) {
                    nl.jelle.radiomuziek.recording.WishlistManager.onRadioPlaybackPausedOrStopped(this@PlaybackService)
                }
            }
            nl.jelle.radiomuziek.widget.MediaWidgetManager.updateAllWidgets(this@PlaybackService)
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            if (source !== getActivePlayer()) return
            val station = currentRadioStation
            if (station != null) {
                val title = mediaMetadata.title?.toString()
                val artist = mediaMetadata.artist?.toString()
                nl.jelle.radiomuziek.recording.WishlistManager.onStreamMetadataChanged(
                    context = this@PlaybackService,
                    station = station,
                    streamTitle = title,
                    streamArtist = artist
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (source !== getActivePlayer()) return
            syncRadioRecovery(source)
            if (mediaItem == null) return
            nl.jelle.radiomuziek.widget.MediaWidgetManager.updateAllWidgets(this@PlaybackService)

            // Let op: bij MediaItem.Builder().setUri(...) staat de URI in localConfiguration,
            // NIET in requestMetadata.mediaUri. Die laatste is null en leverde een lege uri op
            // (FileDataSource: ENOENT) waardoor hervatten van muziek faalde.
            val currentUri = mediaItem.localConfiguration?.uri?.toString()
                ?: mediaItem.requestMetadata.mediaUri?.toString().orEmpty()
            val cleanStationId = mediaItem.mediaId.removePrefix(AutoMediaTreeProvider.PREFIX_STATION)
            val station = RadioCatalog.findById(cleanStationId)
                ?: RadioCatalog.findById(mediaItem.mediaId)
                ?: RadioCatalog.findByUrl(currentUri)
            if (station != null) {
                if (currentRadioStation != null && currentRadioStation?.id != station.id) {
                    nl.jelle.radiomuziek.recording.WishlistManager.onStationChanged(this@PlaybackService, station)
                }
                currentRadioStation = station
                PlaybackStateManager.setCurrentMediaType(MediaType.RADIO)
                serviceScope.launch {
                    val item = PlaybackItem(
                        mediaType = MediaType.RADIO,
                        id = station.id,
                        title = station.name,
                        uri = currentUri.ifBlank { station.url },
                        positionMs = 0L,
                        subtitle = if (currentShowArtwork) station.description else "",
                        durationMs = 0L
                    )
                    preferencesRepository.saveLastPlayedItem(item)
                }
            } else {
                if (currentRadioStation != null) {
                    nl.jelle.radiomuziek.recording.WishlistManager.onRadioPlaybackPausedOrStopped(this@PlaybackService)
                }
                currentRadioStation = null
                val isYoutubeItem = PlaybackStateManager.currentMediaType.value == MediaType.YOUTUBE ||
                    YtInnerTubeClient.videoIdFromUri(currentUri) != null
                // Een podcastaflevering heeft geenradio- of YouTube-URI maar moet ook niet
                // als muziektrack worden behandeld: dan zou crossfade toeslaan en zou de
                // afspeelpositie niet per aflevering worden bewaard.
                val isPodcastItem = mediaItem.mediaMetadata.extras
                    ?.getBoolean(EXTRA_IS_PODCAST, false) == true
                val resolvedType = when {
                    isPodcastItem -> MediaType.PODCAST
                    isYoutubeItem -> MediaType.YOUTUBE
                    else -> MediaType.TRACK
                }
                PlaybackStateManager.setCurrentMediaType(resolvedType)
                val title = mediaItem.mediaMetadata.title?.toString() ?: getString(R.string.unknown_title)
                val artist = if (currentShowArtwork) {
                    mediaItem.mediaMetadata.artist?.toString() ?: getString(R.string.unknown_artist)
                } else {
                    ""
                }
                val uri = mediaItem.localConfiguration?.uri?.toString().orEmpty()
                val p = mediaSession?.player ?: player
                val duration = p.duration.coerceAtLeast(0L)

                serviceScope.launch {
                    val item = PlaybackItem(
                        mediaType = resolvedType,
                        id = mediaItem.mediaId,
                        title = title,
                        uri = uri,
                        positionMs = p.currentPosition,
                        subtitle = artist,
                        durationMs = duration
                    )
                    preferencesRepository.saveLastPlayedItem(item)
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (source !== getActivePlayer()) return
            PlaybackStateManager.setIsBuffering(false)
            handleRadioStreamEnd(source)
        }
    }

    private inner class MediaLibrarySessionCallback : MediaLibrarySession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val connectionResult = super.onConnect(session, controller)
            val playerCommands = connectionResult.availablePlayerCommands.buildUpon()
                .add(Player.COMMAND_SEEK_TO_NEXT)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                .add(Player.COMMAND_SEEK_BACK)
                .add(Player.COMMAND_SEEK_FORWARD)
                .add(Player.COMMAND_STOP)
                .build()
            return MediaSession.ConnectionResult.accept(
                connectionResult.availableSessionCommands,
                playerCommands
            )
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: MediaLibraryService.LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val rootItem = autoMediaTreeProvider.getRootItem()
            val libraryParams = autoMediaTreeProvider.getRootLibraryParams(params)
            return Futures.immediateFuture(LibraryResult.ofItem(rootItem, libraryParams))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: MediaLibraryService.LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val future = com.google.common.util.concurrent.SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            serviceScope.launch {
                try {
                    val children = autoMediaTreeProvider.getChildren(parentId, page, pageSize)
                    future.set(LibraryResult.ofItemList(children, params))
                } catch (_: Exception) {
                    future.set(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE, params))
                }
            }
            return future
        }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val future = com.google.common.util.concurrent.SettableFuture.create<LibraryResult<MediaItem>>()
            serviceScope.launch {
                try {
                    val item = autoMediaTreeProvider.getItem(mediaId)
                    if (item != null) {
                        future.set(LibraryResult.ofItem(item, null))
                    } else {
                        future.set(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE))
                    }
                } catch (_: Exception) {
                    future.set(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE))
                }
            }
            return future
        }

        override fun onSearch(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            params: MediaLibraryService.LibraryParams?
        ): ListenableFuture<LibraryResult<Void>> {
            return Futures.immediateFuture(LibraryResult.ofVoid())
        }

        override fun onGetSearchResult(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            page: Int,
            pageSize: Int,
            params: MediaLibraryService.LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val future = com.google.common.util.concurrent.SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            serviceScope.launch {
                try {
                    val results = autoMediaTreeProvider.search(query, page, pageSize)
                    future.set(LibraryResult.ofItemList(results, params))
                } catch (_: Exception) {
                    future.set(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE, params))
                }
            }
            return future
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val future = com.google.common.util.concurrent.SettableFuture.create<MutableList<MediaItem>>()
            serviceScope.launch {
                val resolvedList = mutableListOf<MediaItem>()
                for (item in mediaItems) {
                    val resolved = autoMediaTreeProvider.resolvePlayableMediaItem(
                        item = item,
                        bitratePref = currentBitratePreference,
                        showArtwork = currentShowArtwork
                    )
                    if (resolved != null) {
                        resolvedList.add(resolved)
                    }
                }
                val activePlayer = getActivePlayer()
                applyBitrateParameters(activePlayer, currentBitratePreference)
                future.set(resolvedList)
            }
            return future
        }

        override fun onPlayerCommandRequest(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            playerCommand: Int
        ): Int {
            when (playerCommand) {
                Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> {
                    skipToNext()
                    return androidx.media3.session.SessionResult.RESULT_SUCCESS
                }
                Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> {
                    skipToPrevious()
                    return androidx.media3.session.SessionResult.RESULT_SUCCESS
                }
                Player.COMMAND_SEEK_BACK -> {
                    val p = getActivePlayer()
                    p.seekTo((p.currentPosition - 10_000L).coerceAtLeast(0L))
                    return androidx.media3.session.SessionResult.RESULT_SUCCESS
                }
                Player.COMMAND_SEEK_FORWARD -> {
                    val p = getActivePlayer()
                    val duration = if (p.duration > 0) p.duration else Long.MAX_VALUE
                    p.seekTo((p.currentPosition + 30_000L).coerceAtMost(duration))
                    return androidx.media3.session.SessionResult.RESULT_SUCCESS
                }
                Player.COMMAND_STOP -> {
                    stopPlaybackService()
                    return androidx.media3.session.SessionResult.RESULT_SUCCESS
                }
            }
            return super.onPlayerCommandRequest(session, controller, playerCommand)
        }

        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val future = com.google.common.util.concurrent.SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            serviceScope.launch {
                val item = preferencesRepository.getLastPlayedItem()
                if (item != null) {
                    val isPodcast = item.mediaType == MediaType.PODCAST
                    val mediaItem = MediaItem.Builder()
                        .setMediaId(item.id)
                        .setUri(Uri.parse(item.uri))
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(item.title)
                                .setArtist(item.subtitle)
                                .apply {
                                    if (isPodcast) {
                                        setExtras(Bundle().apply {
                                            putBoolean(EXTRA_IS_PODCAST, true)
                                        })
                                    }
                                }
                                .build()
                        )
                        .build()
                    val startPos = when {
                        item.mediaType == MediaType.RADIO -> 0L
                        isPodcast -> {
                            val saved = runCatching {
                                preferencesRepository.getEpisodeProgress(item.id)
                            }.getOrNull()
                            when {
                                saved == null -> item.positionMs
                                saved.durationMs > 0L && saved.positionMs >= saved.durationMs - 15000L -> 0L
                                else -> saved.positionMs
                            }
                        }
                        else -> item.positionMs
                    }
                    future.set(MediaSession.MediaItemsWithStartPosition(listOf(mediaItem), 0, startPos))
                } else {
                    future.set(MediaSession.MediaItemsWithStartPosition(emptyList(), 0, 0L))
                }
            }
            return future
        }
    }
}
