package nl.jelle.radiomuziek.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.model.AccentColor
import nl.jelle.radiomuziek.model.AppFont
import nl.jelle.radiomuziek.model.BitratePreference
import nl.jelle.radiomuziek.model.Customization
import nl.jelle.radiomuziek.model.EqualizerPreset
import nl.jelle.radiomuziek.model.EqualizerState
import nl.jelle.radiomuziek.model.PlaybackItem
import nl.jelle.radiomuziek.model.Playlist
import nl.jelle.radiomuziek.model.PlaylistSerializer
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.model.ThemeMode
import nl.jelle.radiomuziek.model.NowPlayingStyle

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "radiomuziek_preferences")

/**
 * Beheert persistente instellingen en het laatst gespeelde item via DataStore Preferences.
 */
class PreferencesRepository(private val context: Context) {

    companion object {
        private val KEY_LAST_PLAYED_ITEM = stringPreferencesKey("last_played_item_json")
        private val KEY_BT_RESUME_ENABLED = booleanPreferencesKey("pref_bt_resume_enabled")
        private val KEY_BOOT_RESUME_ENABLED = booleanPreferencesKey("pref_boot_resume_enabled")

        // Equalizer instellingen
        private val KEY_EQ_ENABLED = booleanPreferencesKey("pref_eq_enabled")
        private val KEY_EQ_PRESET = stringPreferencesKey("pref_eq_preset")
        private val KEY_EQ_BANDS = stringPreferencesKey("pref_eq_bands")
        private val KEY_EQ_BASS_BOOST = intPreferencesKey("pref_eq_bass_boost")
        private val KEY_EQ_VIRTUALIZER = intPreferencesKey("pref_eq_virtualizer")
        private val KEY_EQ_LOUDNESS = intPreferencesKey("pref_eq_loudness")

        // Favorieten / Wishlist
        private val KEY_FAVORITE_STATION_IDS = stringSetPreferencesKey("pref_favorite_station_ids")
        private val KEY_FAVORITE_TRACK_IDS = stringSetPreferencesKey("pref_favorite_track_ids")
        private val KEY_FAVORITE_PODCAST_IDS = stringSetPreferencesKey("pref_favorite_podcast_ids")
        private val KEY_PINNED_PODCAST_IDS = stringSetPreferencesKey("pref_pinned_podcast_ids")
        private val KEY_SAVED_PODCASTS_JSON = stringPreferencesKey("pref_saved_podcasts_json")
        private val KEY_PODCAST_SEEN_EPISODE_IDS = stringPreferencesKey("pref_podcast_seen_episode_ids_json")
        private val KEY_PODCAST_PLAYBACK_POSITIONS = stringPreferencesKey("pref_podcast_playback_positions_json")

        // Globale podcastinstellingen (auto-download, meldingen, controle-interval)
        private val KEY_PODCAST_AUTO_DOWNLOAD_ENABLED = booleanPreferencesKey("pref_podcast_autodownload_enabled")
        private val KEY_PODCAST_AUTO_DOWNLOAD_COUNT = intPreferencesKey("pref_podcast_autodownload_count")
        private val KEY_PODCAST_AUTO_DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("pref_podcast_autodownload_wifi_only")
        private val KEY_PODCAST_NOTIFICATIONS_ENABLED = booleanPreferencesKey("pref_podcast_notifications_enabled")
        private val KEY_PODCAST_CHECK_INTERVAL_HOURS = intPreferencesKey("pref_podcast_check_interval_hours")
        private val KEY_PODCAST_DOWNLOAD_ROAMING_ALLOWED = booleanPreferencesKey("pref_podcast_download_roaming_allowed")

        // Eigen zenders (DataStore, gescheiden van de vaste RadioCatalog)
        private val KEY_CUSTOM_STATIONS = stringPreferencesKey("pref_custom_stations_json")

        // Media- en streamvoorkeuren (Fase F3)
        private val KEY_BITRATE_PREFERENCE = stringPreferencesKey("pref_bitrate_preference")
        private val KEY_SHOW_METADATA_ARTWORK = booleanPreferencesKey("pref_show_metadata_artwork")
        private val KEY_PAUSE_ON_INTERRUPTION = booleanPreferencesKey("pref_pause_on_interruption")

        // Startscherm en opname-badges (Fase F12)
        private val KEY_LAST_SEEN_RECORDINGS_MS = longPreferencesKey("pref_last_seen_recordings_ms")

        // Material Design 3 / Material You Thema (Fase F14)
        private val KEY_THEME_MODE = stringPreferencesKey("pref_theme_mode")
        private val KEY_NOW_PLAYING_STYLE = stringPreferencesKey("pref_now_playing_style")
        private val KEY_NOW_PLAYING_ANIMATION = booleanPreferencesKey("pref_now_playing_animation")
        private val KEY_CROSSFADE_ENABLED = booleanPreferencesKey("pref_crossfade_enabled")
        private val KEY_CROSSFADE_DURATION_SECONDS = intPreferencesKey("pref_crossfade_duration_seconds")

        // Personalisatie (uiterlijk en indeling)
        private val KEY_ACCENT_COLOR = stringPreferencesKey("pref_accent_color")
        private val KEY_CORNER_RADIUS = intPreferencesKey("pref_corner_radius")
        private val KEY_FONT_SCALE = stringPreferencesKey("pref_font_scale")
        private val KEY_COMPACT_MODE = booleanPreferencesKey("pref_compact_mode")
        private val KEY_UI_ANIMATIONS = booleanPreferencesKey("pref_ui_animations")
        private val KEY_SHOW_NAV_LABELS = booleanPreferencesKey("pref_show_nav_labels")
        private val KEY_SHOW_MINI_PLAYER = booleanPreferencesKey("pref_show_mini_player")
        private val KEY_START_TAB = stringPreferencesKey("pref_start_tab")
        private val KEY_AMOLED_BLACK = booleanPreferencesKey("pref_amoled_black")
        private val KEY_APP_FONT = stringPreferencesKey("pref_app_font")
        private val KEY_GREETING_NAME = stringPreferencesKey("pref_greeting_name")
        private val KEY_SHOW_GREETING = booleanPreferencesKey("pref_show_greeting")
        private val KEY_REMEMBER_LAST_TAB = booleanPreferencesKey("pref_remember_last_tab")
        private val KEY_HAPTIC_FEEDBACK = booleanPreferencesKey("pref_haptic_feedback")
        private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("pref_dynamic_color")
        private val KEY_HOME_QUICK_ACCESS = booleanPreferencesKey("pref_home_quick_access")
        private val KEY_HOME_LAST_PLAYED = booleanPreferencesKey("pref_home_last_played")
        private val KEY_HOME_RECORDINGS = booleanPreferencesKey("pref_home_recordings")
        private val KEY_HOME_YT_MUSIC = booleanPreferencesKey("pref_home_yt_music")
        private val KEY_SLEEP_TIMER_DEFAULT = intPreferencesKey("pref_sleep_timer_default")
        private val KEY_CONFIRM_BEFORE_DELETE = booleanPreferencesKey("pref_confirm_before_delete")

        // Afspeellijsten (lokale muziek), opgeslagen als JSON
        private val KEY_PLAYLISTS_JSON = stringPreferencesKey("pref_playlists_json")

        @Volatile
        private var INSTANCE: PreferencesRepository? = null

        fun getInstance(context: Context): PreferencesRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PreferencesRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    init {
        // Laad bij initialisatie bestaande eigen zenders direct in de RadioCatalog-cache
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val preferences = context.dataStore.data.first()
                val rawJson = preferences[KEY_CUSTOM_STATIONS]
                val stations = CustomStationSerializer.deserializeList(rawJson)
                RadioCatalog.setCustomStations(stations)
            } catch (_: Exception) {}
        }
    }

    val lastPlayedItemFlow: Flow<PlaybackItem?> = context.dataStore.data.map { preferences ->
        val rawJson = preferences[KEY_LAST_PLAYED_ITEM]
        PlaybackStateSerializer.deserialize(rawJson)
    }

    suspend fun getLastPlayedItem(): PlaybackItem? {
        val preferences = context.dataStore.data.first()
        val rawJson = preferences[KEY_LAST_PLAYED_ITEM]
        return PlaybackStateSerializer.deserialize(rawJson)
    }

    suspend fun saveLastPlayedItem(item: PlaybackItem) {
        val serialized = PlaybackStateSerializer.serialize(item)
        context.dataStore.edit { preferences ->
            preferences[KEY_LAST_PLAYED_ITEM] = serialized
        }
    }

    suspend fun updateLastPlayedPosition(positionMs: Long) {
        val current = getLastPlayedItem() ?: return
        val updated = current.copy(positionMs = positionMs)
        saveLastPlayedItem(updated)
    }

    suspend fun clearLastPlayedItem() {
        context.dataStore.edit { preferences ->
            preferences.remove(KEY_LAST_PLAYED_ITEM)
        }
    }

    val bluetoothResumeEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_BT_RESUME_ENABLED] ?: true
    }

    suspend fun isBluetoothResumeEnabled(): Boolean {
        val preferences = context.dataStore.data.first()
        return preferences[KEY_BT_RESUME_ENABLED] ?: true
    }

    suspend fun setBluetoothResumeEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_BT_RESUME_ENABLED] = enabled
        }
    }

    val resumeAfterRebootEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_BOOT_RESUME_ENABLED] ?: false
    }

    suspend fun isResumeAfterRebootEnabled(): Boolean {
        val preferences = context.dataStore.data.first()
        return preferences[KEY_BOOT_RESUME_ENABLED] ?: false
    }

    suspend fun setResumeAfterRebootEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_BOOT_RESUME_ENABLED] = enabled
        }
    }

    // ==========================================
    // MEDIA- EN STREAMVOORKEUREN (FASE F3)
    // ==========================================

    val bitratePreferenceFlow: Flow<BitratePreference> = context.dataStore.data.map { preferences ->
        val id = preferences[KEY_BITRATE_PREFERENCE]
        BitratePreference.fromId(id)
    }.distinctUntilChanged() // Other DataStore edits must not restart a working radio fallback.

    suspend fun getBitratePreference(): BitratePreference {
        val preferences = context.dataStore.data.first()
        return BitratePreference.fromId(preferences[KEY_BITRATE_PREFERENCE])
    }

    suspend fun setBitratePreference(preference: BitratePreference) {
        context.dataStore.edit { preferences ->
            preferences[KEY_BITRATE_PREFERENCE] = preference.id
        }
    }

    val showMetadataArtworkFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_SHOW_METADATA_ARTWORK] ?: true
    }

    suspend fun isShowMetadataArtwork(): Boolean {
        val preferences = context.dataStore.data.first()
        return preferences[KEY_SHOW_METADATA_ARTWORK] ?: true
    }

    suspend fun setShowMetadataArtwork(show: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SHOW_METADATA_ARTWORK] = show
        }
    }

    val nowPlayingStyleFlow: Flow<NowPlayingStyle> = context.dataStore.data.map { preferences ->
        NowPlayingStyle.fromString(preferences[KEY_NOW_PLAYING_STYLE])
    }

    val nowPlayingAnimationFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_NOW_PLAYING_ANIMATION] ?: true
    }

    suspend fun setNowPlayingStyle(style: NowPlayingStyle) {
        context.dataStore.edit { preferences ->
            preferences[KEY_NOW_PLAYING_STYLE] = style.name
        }
    }

    suspend fun setNowPlayingAnimation(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_NOW_PLAYING_ANIMATION] = enabled
        }
    }

    // ── Afspeellijsten ─────────────────────────────────────────────────────
    val playlistsFlow: Flow<List<Playlist>> = context.dataStore.data.map { prefs ->
        PlaylistSerializer.deserialize(prefs[KEY_PLAYLISTS_JSON])
    }

    private suspend fun updatePlaylists(transform: (List<Playlist>) -> List<Playlist>) {
        context.dataStore.edit { prefs ->
            val current = PlaylistSerializer.deserialize(prefs[KEY_PLAYLISTS_JSON])
            prefs[KEY_PLAYLISTS_JSON] = PlaylistSerializer.serialize(transform(current))
        }
    }

    suspend fun createPlaylist(name: String): String {
        val id = "pl_" + java.util.UUID.randomUUID().toString().take(8)
        val cleanName = name.trim().ifBlank { "Afspeellijst" }
        updatePlaylists { list ->
            list + Playlist(id = id, name = cleanName)
        }
        return id
    }

    suspend fun renamePlaylist(playlistId: String, name: String) {
        val cleanName = name.trim().ifBlank { return }
        updatePlaylists { list ->
            list.map { if (it.id == playlistId) it.copy(name = cleanName) else it }
        }
    }

    suspend fun deletePlaylist(playlistId: String) {
        updatePlaylists { list -> list.filterNot { it.id == playlistId } }
    }

    /** Voegt een nummer toe; geeft false terug als het er al in zat. */
    suspend fun addTrackToPlaylist(playlistId: String, trackId: Long): Boolean {
        var added = false
        updatePlaylists { list ->
            list.map { playlist ->
                if (playlist.id != playlistId || trackId in playlist.trackIds) {
                    playlist
                } else {
                    added = true
                    playlist.copy(trackIds = playlist.trackIds + trackId)
                }
            }
        }
        return added
    }

    suspend fun addTracksToPlaylist(playlistId: String, trackIds: List<Long>) {
        updatePlaylists { list ->
            list.map { playlist ->
                if (playlist.id != playlistId) playlist
                else playlist.copy(trackIds = (playlist.trackIds + trackIds).distinct())
            }
        }
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: Long) {
        updatePlaylists { list ->
            list.map { playlist ->
                if (playlist.id != playlistId) playlist
                else playlist.copy(trackIds = playlist.trackIds - trackId)
            }
        }
    }

    // ── Personalisatie: één snapshot voor thema en indeling ─────────────────
    val customizationFlow: Flow<Customization> = context.dataStore.data.map { p ->
        Customization(
            accent = AccentColor.fromString(p[KEY_ACCENT_COLOR]),
            cornerRadiusDp = (p[KEY_CORNER_RADIUS] ?: 16)
                .coerceIn(Customization.MIN_RADIUS, Customization.MAX_RADIUS),
            fontScale = (p[KEY_FONT_SCALE]?.toFloatOrNull() ?: 1f)
                .coerceIn(Customization.MIN_FONT_SCALE, Customization.MAX_FONT_SCALE),
            compactMode = p[KEY_COMPACT_MODE] ?: false,
            animations = p[KEY_UI_ANIMATIONS] ?: true,
            showNavLabels = p[KEY_SHOW_NAV_LABELS] ?: true,
            showMiniPlayer = p[KEY_SHOW_MINI_PLAYER] ?: true,
            startTab = p[KEY_START_TAB]?.takeIf { it in Customization.START_TABS } ?: "HOME",
            amoledBlack = p[KEY_AMOLED_BLACK] ?: false,
            font = AppFont.fromString(p[KEY_APP_FONT]),
            greetingName = p[KEY_GREETING_NAME] ?: "",
            showGreeting = p[KEY_SHOW_GREETING] ?: true,
            rememberLastTab = p[KEY_REMEMBER_LAST_TAB] ?: false,
            hapticFeedback = p[KEY_HAPTIC_FEEDBACK] ?: true,
            dynamicColor = p[KEY_DYNAMIC_COLOR] ?: false,
            showHomeQuickAccess = p[KEY_HOME_QUICK_ACCESS] ?: true,
            showHomeLastPlayed = p[KEY_HOME_LAST_PLAYED] ?: true,
            showHomeRecordings = p[KEY_HOME_RECORDINGS] ?: true,
            showHomeYtMusic = p[KEY_HOME_YT_MUSIC] ?: true,
            sleepTimerDefaultMinutes = (p[KEY_SLEEP_TIMER_DEFAULT] ?: 30)
                .takeIf { it in Customization.SLEEP_TIMER_OPTIONS } ?: 30,
            confirmBeforeDelete = p[KEY_CONFIRM_BEFORE_DELETE] ?: true
        )
    }

    suspend fun setAccentColor(accent: AccentColor) {
        context.dataStore.edit { it[KEY_ACCENT_COLOR] = accent.name }
    }

    suspend fun setCornerRadius(dp: Int) {
        context.dataStore.edit {
            it[KEY_CORNER_RADIUS] = dp.coerceIn(Customization.MIN_RADIUS, Customization.MAX_RADIUS)
        }
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit {
            it[KEY_FONT_SCALE] = scale
                .coerceIn(Customization.MIN_FONT_SCALE, Customization.MAX_FONT_SCALE)
                .toString()
        }
    }

    suspend fun setCompactMode(enabled: Boolean) {
        context.dataStore.edit { it[KEY_COMPACT_MODE] = enabled }
    }

    suspend fun setUiAnimations(enabled: Boolean) {
        context.dataStore.edit { it[KEY_UI_ANIMATIONS] = enabled }
    }

    suspend fun setShowNavLabels(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_NAV_LABELS] = enabled }
    }

    suspend fun setShowMiniPlayer(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_MINI_PLAYER] = enabled }
    }

    suspend fun setStartTab(tab: String) {
        context.dataStore.edit { it[KEY_START_TAB] = tab }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AMOLED_BLACK] = enabled }
    }

    suspend fun setAppFont(font: AppFont) {
        context.dataStore.edit { it[KEY_APP_FONT] = font.name }
    }

    suspend fun setGreetingName(name: String) {
        context.dataStore.edit {
            it[KEY_GREETING_NAME] = name.take(Customization.MAX_GREETING_NAME)
        }
    }

    suspend fun setShowGreeting(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_GREETING] = enabled }
    }

    suspend fun setRememberLastTab(enabled: Boolean) {
        context.dataStore.edit { it[KEY_REMEMBER_LAST_TAB] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { it[KEY_HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setShowHomeQuickAccess(show: Boolean) {
        context.dataStore.edit { it[KEY_HOME_QUICK_ACCESS] = show }
    }

    suspend fun setShowHomeLastPlayed(show: Boolean) {
        context.dataStore.edit { it[KEY_HOME_LAST_PLAYED] = show }
    }

    suspend fun setShowHomeRecordings(show: Boolean) {
        context.dataStore.edit { it[KEY_HOME_RECORDINGS] = show }
    }

    suspend fun setShowHomeYtMusic(show: Boolean) {
        context.dataStore.edit { it[KEY_HOME_YT_MUSIC] = show }
    }

    suspend fun setSleepTimerDefault(minutes: Int) {
        context.dataStore.edit {
            it[KEY_SLEEP_TIMER_DEFAULT] = minutes.takeIf { m -> m in Customization.SLEEP_TIMER_OPTIONS }
                ?: 30
        }
    }

    suspend fun setConfirmBeforeDelete(confirm: Boolean) {
        context.dataStore.edit { it[KEY_CONFIRM_BEFORE_DELETE] = confirm }
    }


    // ── Fase C5: fade-overgang tussen lokale muziektracks ───────────────────
    // Vereenvoudigde fade (GEEN dual-player-crossfade): de huidige track faadt
    // lineair uit in de laatste N seconden vóór het einde; de volgende track
    // start op volume 1.0 (geen overlap tussen twee gelijktijdig spelende
    // tracks). Alleen van toepassing op lokale muziek (MediaType.TRACK), nooit
    // op radio/podcast — die hebben geen bekend "einde" om naar te faden.
    val crossfadeEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_CROSSFADE_ENABLED] ?: false
    }

    val crossfadeDurationSecondsFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[KEY_CROSSFADE_DURATION_SECONDS] ?: 3
    }

    suspend fun setCrossfadeEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_CROSSFADE_ENABLED] = enabled
        }
    }

    suspend fun setCrossfadeDurationSeconds(seconds: Int) {
        context.dataStore.edit { preferences ->
            preferences[KEY_CROSSFADE_DURATION_SECONDS] = seconds.coerceIn(1, 8)
        }
    }

    val pauseOnInterruptionFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_PAUSE_ON_INTERRUPTION] ?: true
    }

    suspend fun isPauseOnInterruption(): Boolean {
        val preferences = context.dataStore.data.first()
        return preferences[KEY_PAUSE_ON_INTERRUPTION] ?: true
    }

    suspend fun setPauseOnInterruption(pause: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_PAUSE_ON_INTERRUPTION] = pause
        }
    }

    // ==========================================
    // EQUALIZER INSTELLINGEN
    // ==========================================

    val equalizerStateFlow: Flow<EqualizerState> = context.dataStore.data.map { preferences ->
        val enabled = preferences[KEY_EQ_ENABLED] ?: false
        val presetStr = preferences[KEY_EQ_PRESET]
        val preset = EqualizerPreset.fromName(presetStr)
        val bandsStr = preferences[KEY_EQ_BANDS] ?: "0,0,0,0,0"
        val bands = bandsStr.split(",").mapNotNull { it.toIntOrNull() }.let { list ->
            if (list.size == 5) list else preset.defaultBands()
        }
        val bassBoost = preferences[KEY_EQ_BASS_BOOST] ?: 0
        val virtualizer = preferences[KEY_EQ_VIRTUALIZER] ?: 0
        val loudness = preferences[KEY_EQ_LOUDNESS] ?: 0

        EqualizerState(
            isEnabled = enabled,
            preset = preset,
            bands = bands,
            bassBoost = bassBoost,
            virtualizer = virtualizer,
            loudnessEnhancerGain = loudness
        )
    }

    suspend fun getEqualizerState(): EqualizerState {
        return equalizerStateFlow.first()
    }

    suspend fun saveEqualizerState(state: EqualizerState) {
        context.dataStore.edit { preferences ->
            preferences[KEY_EQ_ENABLED] = state.isEnabled
            preferences[KEY_EQ_PRESET] = state.preset.name
            preferences[KEY_EQ_BANDS] = state.bands.joinToString(",")
            preferences[KEY_EQ_BASS_BOOST] = state.bassBoost
            preferences[KEY_EQ_VIRTUALIZER] = state.virtualizer
            preferences[KEY_EQ_LOUDNESS] = state.loudnessEnhancerGain
        }
    }

    suspend fun setEqualizerEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_EQ_ENABLED] = enabled
        }
    }

    suspend fun setEqualizerPreset(preset: EqualizerPreset) {
        context.dataStore.edit { preferences ->
            preferences[KEY_EQ_PRESET] = preset.name
            if (preset != EqualizerPreset.CUSTOM) {
                preferences[KEY_EQ_BANDS] = preset.defaultBands().joinToString(",")
            }
        }
    }

    suspend fun setBandLevel(bandIndex: Int, levelDb: Int) {
        val current = getEqualizerState()
        val updatedBands = current.bands.toMutableList()
        if (bandIndex in updatedBands.indices) {
            updatedBands[bandIndex] = levelDb
            saveEqualizerState(current.copy(bands = updatedBands, preset = EqualizerPreset.CUSTOM))
        }
    }

    suspend fun setBassBoost(strength: Int) {
        context.dataStore.edit { preferences ->
            preferences[KEY_EQ_BASS_BOOST] = strength.coerceIn(0, 1000)
        }
    }

    suspend fun setVirtualizer(strength: Int) {
        context.dataStore.edit { preferences ->
            preferences[KEY_EQ_VIRTUALIZER] = strength.coerceIn(0, 1000)
        }
    }

    suspend fun setLoudnessGain(gainmB: Int) {
        context.dataStore.edit { preferences ->
            preferences[KEY_EQ_LOUDNESS] = gainmB.coerceIn(0, 1000)
        }
    }

    suspend fun resetEqualizer() {
        saveEqualizerState(
            EqualizerState(
                isEnabled = true,
                preset = EqualizerPreset.FLAT,
                bands = listOf(0, 0, 0, 0, 0),
                bassBoost = 0,
                virtualizer = 0,
                loudnessEnhancerGain = 0
            )
        )
    }

    // ==========================================
    // FAVORIETEN / WISHLIST
    // ==========================================

    val favoriteStationsFlow: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[KEY_FAVORITE_STATION_IDS] ?: emptySet()
    }

    suspend fun getFavoriteStationIds(): Set<String> {
        val preferences = context.dataStore.data.first()
        return preferences[KEY_FAVORITE_STATION_IDS] ?: emptySet()
    }

    suspend fun toggleFavoriteStation(stationId: String): Boolean {
        var isNowFavorite = false
        context.dataStore.edit { preferences ->
            val current = preferences[KEY_FAVORITE_STATION_IDS] ?: emptySet()
            isNowFavorite = !current.contains(stationId)
            preferences[KEY_FAVORITE_STATION_IDS] = if (isNowFavorite) current + stationId else current - stationId
        }
        return isNowFavorite
    }

    val favoriteTracksFlow: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[KEY_FAVORITE_TRACK_IDS] ?: emptySet()
    }

    suspend fun getFavoriteTrackIds(): Set<String> {
        val preferences = context.dataStore.data.first()
        return preferences[KEY_FAVORITE_TRACK_IDS] ?: emptySet()
    }

    suspend fun toggleFavoriteTrack(trackId: String): Boolean {
        var isNowFavorite = false
        context.dataStore.edit { preferences ->
            val current = preferences[KEY_FAVORITE_TRACK_IDS] ?: emptySet()
            isNowFavorite = !current.contains(trackId)
            preferences[KEY_FAVORITE_TRACK_IDS] = if (isNowFavorite) current + trackId else current - trackId
        }
        return isNowFavorite
    }

    suspend fun clearAllFavorites() {
        context.dataStore.edit { preferences ->
            preferences.remove(KEY_FAVORITE_STATION_IDS)
            preferences.remove(KEY_FAVORITE_TRACK_IDS)
        }
    }

    // ==========================================
    // PODCAST FAVORIETEN, PINS & ABONNEMENTEN
    // ==========================================

    val favoritePodcastIdsFlow: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[KEY_FAVORITE_PODCAST_IDS] ?: emptySet()
    }

    val pinnedPodcastIdsFlow: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[KEY_PINNED_PODCAST_IDS] ?: emptySet()
    }

    suspend fun toggleFavoritePodcast(podcastId: String): Boolean {
        var isNowFavorite = false
        context.dataStore.edit { preferences ->
            val current = preferences[KEY_FAVORITE_PODCAST_IDS] ?: emptySet()
            isNowFavorite = !current.contains(podcastId)
            preferences[KEY_FAVORITE_PODCAST_IDS] = if (isNowFavorite) current + podcastId else current - podcastId
        }
        return isNowFavorite
    }

    suspend fun togglePinnedPodcast(podcastId: String): Boolean {
        var isNowPinned = false
        context.dataStore.edit { preferences ->
            val current = preferences[KEY_PINNED_PODCAST_IDS] ?: emptySet()
            isNowPinned = !current.contains(podcastId)
            preferences[KEY_PINNED_PODCAST_IDS] = if (isNowPinned) current + podcastId else current - podcastId
        }
        return isNowPinned
    }

    /**
     * Bewaart een podcast (abonnement) als JSON in DataStore zodat de nieuwe-afleveringen-checker
     * de feed-URL kan ophalen zonder de volledige catalogus te laden.
     */
    val savedPodcastsFlow: Flow<List<nl.jelle.radiomuziek.podcast.Podcast>> =
        context.dataStore.data.map { preferences ->
            deserializeSavedPodcasts(preferences[KEY_SAVED_PODCASTS_JSON])
        }

    suspend fun savePodcast(podcast: nl.jelle.radiomuziek.podcast.Podcast) {
        context.dataStore.edit { preferences ->
            val current = deserializeSavedPodcasts(preferences[KEY_SAVED_PODCASTS_JSON]).toMutableList()
            if (current.none { it.id == podcast.id }) {
                current.add(podcast)
                preferences[KEY_SAVED_PODCASTS_JSON] = serializeSavedPodcasts(current)
            }
        }
    }

    suspend fun removeSavedPodcast(podcastId: String) {
        context.dataStore.edit { preferences ->
            val current = deserializeSavedPodcasts(preferences[KEY_SAVED_PODCASTS_JSON])
                .filter { it.id != podcastId }
            preferences[KEY_SAVED_PODCASTS_JSON] = serializeSavedPodcasts(current)
        }
    }

    suspend fun isSavedPodcast(podcastId: String): Boolean {
        val prefs = context.dataStore.data.first()
        return deserializeSavedPodcasts(prefs[KEY_SAVED_PODCASTS_JSON]).any { it.id == podcastId }
    }

    /**
     * Houdt per podcast-ID de ID van de meest recent geziene aflevering bij.
     * De checker vergelijkt hiermee om duplicaat-notificaties te voorkomen.
     */
    suspend fun getSeenEpisodeIds(): Map<String, String> {
        val prefs = context.dataStore.data.first()
        return deserializeSeenEpisodeIds(prefs[KEY_PODCAST_SEEN_EPISODE_IDS])
    }

    suspend fun markEpisodeSeen(podcastId: String, episodeId: String) {
        markEpisodesSeen(podcastId, listOf(episodeId))
    }

    /**
     * Markeert meerdere afleveringen als gezien. De opslag is een gepipelijnde
     * lijst per podcast ("id1|id2|..."), zodat meerdere nieuwe afleveringen in
     * één ronde niet tot herhaalmeldingen leiden.
     */
    suspend fun markEpisodesSeen(podcastId: String, episodeIds: List<String>) {
        if (episodeIds.isEmpty()) return
        context.dataStore.edit { preferences ->
            val current = deserializeSeenEpisodeIds(preferences[KEY_PODCAST_SEEN_EPISODE_IDS]).toMutableMap()
            val existing = current[podcastId]?.split("|")?.filter { it.isNotBlank() }?.toList().orEmpty()
            // De aangeleverde ID's staan nieuwste-eerst. Beperk de lijst tot de 200
            // meest recente: take(200), niet takeLast — dat laatste zou juist de
            // nieuwste ID's weggooien en herhaalmeldingen veroorzaken.
            val merged = (episodeIds + existing).distinct().take(200)
            current[podcastId] = merged.joinToString("|")
            preferences[KEY_PODCAST_SEEN_EPISODE_IDS] = serializeSeenEpisodeIds(current)
        }
    }

    // ==========================================
    // PODCAST AFSPEELVOORTGANG (per aflevering)
    // ==========================================

    /** Opgeslagen afspeelpositie van één aflevering. */
    data class EpisodeProgress(
        val positionMs: Long,
        val durationMs: Long,
        val isPlayed: Boolean
    )

    /**
     * Flow met alle afspeelposities, gesleuteld op episode-ID.
     * UI's kunnen hierop collecten om "nog 12 min" of een voortgangsbalk te tonen.
     */
    val podcastEpisodeProgressFlow: Flow<Map<String, EpisodeProgress>> =
        context.dataStore.data.map { preferences ->
            deserializeEpisodeProgress(preferences[KEY_PODCAST_PLAYBACK_POSITIONS])
        }

    suspend fun getEpisodeProgress(): Map<String, EpisodeProgress> {
        val prefs = context.dataStore.data.first()
        return deserializeEpisodeProgress(prefs[KEY_PODCAST_PLAYBACK_POSITIONS])
    }

    suspend fun getEpisodeProgress(episodeId: String): EpisodeProgress? =
        getEpisodeProgress()[episodeId]

    /**
     * Slaat de afspeelpositie op. Wordt alleen aangeroepen bij een echte
     * positiewijziging, dus niet elke seconde (de tracker doet dat al).
     */
    suspend fun saveEpisodeProgress(
        episodeId: String,
        positionMs: Long,
        durationMs: Long,
        isPlayed: Boolean = false
    ) {
        context.dataStore.edit { preferences ->
            val current = deserializeEpisodeProgress(preferences[KEY_PODCAST_PLAYBACK_POSITIONS]).toMutableMap()
            val existing = current[episodeId]
            // Een aflevering blijft "beluisterd" staan, ook als de positie later terugspoelt.
            val played = isPlayed || (existing?.isPlayed ?: false)
            current[episodeId] = EpisodeProgress(
                positionMs = positionMs.coerceAtLeast(0L),
                durationMs = if (durationMs > 0L) durationMs else (existing?.durationMs ?: 0L),
                isPlayed = played
            )
            preferences[KEY_PODCAST_PLAYBACK_POSITIONS] = serializeEpisodeProgress(current)
        }
    }

    /** Markeert een aflevering als volledig beluisterd (of weer onbeluisterd). */
    suspend fun setEpisodePlayed(episodeId: String, played: Boolean) {
        context.dataStore.edit { preferences ->
            val current = deserializeEpisodeProgress(preferences[KEY_PODCAST_PLAYBACK_POSITIONS]).toMutableMap()
            val existing = current[episodeId] ?: EpisodeProgress(0L, 0L, false)
            current[episodeId] = existing.copy(isPlayed = played)
            preferences[KEY_PODCAST_PLAYBACK_POSITIONS] = serializeEpisodeProgress(current)
        }
    }

    /** Wist de bewaarde positie van één aflevering (bv. na verwijderen van de download). */
    suspend fun clearEpisodeProgress(episodeId: String) {
        context.dataStore.edit { preferences ->
            val current = deserializeEpisodeProgress(preferences[KEY_PODCAST_PLAYBACK_POSITIONS]).toMutableMap()
            if (current.remove(episodeId) != null) {
                preferences[KEY_PODCAST_PLAYBACK_POSITIONS] = serializeEpisodeProgress(current)
            }
        }
    }

    private fun serializeEpisodeProgress(map: Map<String, EpisodeProgress>): String {
        val obj = org.json.JSONObject()
        map.forEach { (id, p) ->
            obj.put(id, org.json.JSONObject().apply {
                put("positionMs", p.positionMs)
                put("durationMs", p.durationMs)
                put("isPlayed", p.isPlayed)
            })
        }
        return obj.toString()
    }

    private fun deserializeEpisodeProgress(raw: String?): Map<String, EpisodeProgress> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val result = mutableMapOf<String, EpisodeProgress>()
            for (id in obj.keys()) {
                val o = obj.optJSONObject(id) ?: continue
                result[id] = EpisodeProgress(
                    positionMs = o.optLong("positionMs", 0L),
                    durationMs = o.optLong("durationMs", 0L),
                    isPlayed = o.optBoolean("isPlayed", false)
                )
            }
            result
        } catch (_: Exception) { emptyMap() }
    }

    // ==========================================
    // GLOBALE PODCASTINSTELLINGEN
    // ==========================================

    val podcastAutoDownloadEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_PODCAST_AUTO_DOWNLOAD_ENABLED] ?: false
    }

    val podcastAutoDownloadCountFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[KEY_PODCAST_AUTO_DOWNLOAD_COUNT] ?: 3).coerceIn(1, 10)
    }

    val podcastAutoDownloadWifiOnlyFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_PODCAST_AUTO_DOWNLOAD_WIFI_ONLY] ?: true
    }

    val podcastNotificationsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_PODCAST_NOTIFICATIONS_ENABLED] ?: true
    }

    /** Controle-interval in uren; 0 betekent handmatig (geen periodieke controle). */
    val podcastCheckIntervalHoursFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[KEY_PODCAST_CHECK_INTERVAL_HOURS] ?: 6).coerceIn(0, 24)
    }

    suspend fun setPodcastAutoDownloadEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_PODCAST_AUTO_DOWNLOAD_ENABLED] = enabled }
    }

    suspend fun setPodcastAutoDownloadCount(count: Int) {
        context.dataStore.edit { it[KEY_PODCAST_AUTO_DOWNLOAD_COUNT] = count.coerceIn(1, 10) }
    }

    suspend fun setPodcastAutoDownloadWifiOnly(wifiOnly: Boolean) {
        context.dataStore.edit { it[KEY_PODCAST_AUTO_DOWNLOAD_WIFI_ONLY] = wifiOnly }
    }

    suspend fun setPodcastNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_PODCAST_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setPodcastCheckIntervalHours(hours: Int) {
        context.dataStore.edit { it[KEY_PODCAST_CHECK_INTERVAL_HOURS] = hours.coerceIn(0, 24) }
    }

    suspend fun isPodcastAutoDownloadEnabled(): Boolean =
        context.dataStore.data.first()[KEY_PODCAST_AUTO_DOWNLOAD_ENABLED] ?: false

    suspend fun getPodcastAutoDownloadCount(): Int =
        (context.dataStore.data.first()[KEY_PODCAST_AUTO_DOWNLOAD_COUNT] ?: 3).coerceIn(1, 10)

    suspend fun isPodcastAutoDownloadWifiOnly(): Boolean =
        context.dataStore.data.first()[KEY_PODCAST_AUTO_DOWNLOAD_WIFI_ONLY] ?: true

    suspend fun arePodcastNotificationsEnabled(): Boolean =
        context.dataStore.data.first()[KEY_PODCAST_NOTIFICATIONS_ENABLED] ?: true

    suspend fun getPodcastCheckIntervalHours(): Int =
        (context.dataStore.data.first()[KEY_PODCAST_CHECK_INTERVAL_HOURS] ?: 6).coerceIn(0, 24)

    private fun serializeSavedPodcasts(list: List<nl.jelle.radiomuziek.podcast.Podcast>): String {
        val array = org.json.JSONArray()
        for (p in list) {
            array.put(org.json.JSONObject().apply {
                put("id", p.id)
                put("title", p.title)
                put("author", p.author)
                put("description", p.description)
                put("feedUrl", p.feedUrl)
                if (p.artworkUrl != null) put("artworkUrl", p.artworkUrl)
                put("genre", p.genre)
                put("episodeCount", p.episodeCount)
                put("autoDownloadEnabled", p.autoDownloadEnabled)
                put("autoDownloadCount", p.autoDownloadCount)
                put("autoDownloadWifiOnly", p.autoDownloadWifiOnly)
                put("notificationsEnabled", p.notificationsEnabled)
            })
        }
        return array.toString()
    }

    private fun deserializeSavedPodcasts(raw: String?): List<nl.jelle.radiomuziek.podcast.Podcast> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = org.json.JSONArray(raw)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                nl.jelle.radiomuziek.podcast.Podcast(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    author = o.optString("author", ""),
                    description = o.optString("description", ""),
                    feedUrl = o.getString("feedUrl"),
                    artworkUrl = if (o.has("artworkUrl")) o.getString("artworkUrl") else null,
                    genre = o.optString("genre", ""),
                    episodeCount = o.optInt("episodeCount", 0),
                    autoDownloadEnabled = o.optBoolean("autoDownloadEnabled", false),
                    autoDownloadCount = o.optInt("autoDownloadCount", 3),
                    autoDownloadWifiOnly = o.optBoolean("autoDownloadWifiOnly", true),
                    notificationsEnabled = o.optBoolean("notificationsEnabled", true)
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    /**
     * Werkt de abonnementsinstellingen van een opgeslagen podcast bij.
     * Doet niets als de podcast niet is opgeslagen.
     */
    suspend fun updateSavedPodcastSettings(
        podcastId: String,
        transform: (nl.jelle.radiomuziek.podcast.Podcast) -> nl.jelle.radiomuziek.podcast.Podcast
    ) {
        context.dataStore.edit { preferences ->
            val current = deserializeSavedPodcasts(preferences[KEY_SAVED_PODCASTS_JSON])
            if (current.none { it.id == podcastId }) return@edit
            val updated = current.map { if (it.id == podcastId) transform(it) else it }
            preferences[KEY_SAVED_PODCASTS_JSON] = serializeSavedPodcasts(updated)
        }
    }

    private fun serializeSeenEpisodeIds(map: Map<String, String>): String {
        val obj = org.json.JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun deserializeSeenEpisodeIds(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            obj.keys().asSequence().associateWith { obj.getString(it) }
        } catch (_: Exception) { emptyMap() }
    }

    // ==========================================
    // EIGEN ZENDERS (DATASTORE)
    // ==========================================

    val customStationsFlow: Flow<List<RadioStation>> = context.dataStore.data.map { preferences ->
        val rawJson = preferences[KEY_CUSTOM_STATIONS]
        val stations = CustomStationSerializer.deserializeList(rawJson)
        RadioCatalog.setCustomStations(stations)
        stations
    }

    suspend fun getCustomStations(): List<RadioStation> {
        val preferences = context.dataStore.data.first()
        val rawJson = preferences[KEY_CUSTOM_STATIONS]
        val stations = CustomStationSerializer.deserializeList(rawJson)
        RadioCatalog.setCustomStations(stations)
        return stations
    }

    suspend fun saveCustomStation(station: RadioStation) {
        context.dataStore.edit { preferences ->
            val rawJson = preferences[KEY_CUSTOM_STATIONS]
            val current = CustomStationSerializer.deserializeList(rawJson).toMutableList()
            val existingIndex = current.indexOfFirst { it.id == station.id }
            if (existingIndex >= 0) {
                current[existingIndex] = station
            } else {
                current.add(station)
            }
            preferences[KEY_CUSTOM_STATIONS] = CustomStationSerializer.serializeList(current)
            RadioCatalog.setCustomStations(current)
        }
    }

    suspend fun deleteCustomStation(stationId: String) {
        context.dataStore.edit { preferences ->
            val rawJson = preferences[KEY_CUSTOM_STATIONS]
            val current = CustomStationSerializer.deserializeList(rawJson).filter { it.id != stationId }
            preferences[KEY_CUSTOM_STATIONS] = CustomStationSerializer.serializeList(current)

            // Verwijder ook direct uit favorieten indien aanwezig
            val favoriteStations = preferences[KEY_FAVORITE_STATION_IDS] ?: emptySet()
            if (favoriteStations.contains(stationId)) {
                preferences[KEY_FAVORITE_STATION_IDS] = favoriteStations - stationId
            }
            RadioCatalog.setCustomStations(current)
        }
    }

    // ==========================================
    // STARTSCHERM EN OPNAME-BADGES (FASE F12)
    // ==========================================

    val lastSeenRecordingsTimeFlow: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[KEY_LAST_SEEN_RECORDINGS_MS] ?: 0L
    }

    suspend fun getLastSeenRecordingsTime(): Long {
        val preferences = context.dataStore.data.first()
        return preferences[KEY_LAST_SEEN_RECORDINGS_MS] ?: 0L
    }

    suspend fun markRecordingsSeen(timestamp: Long = System.currentTimeMillis()) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LAST_SEEN_RECORDINGS_MS] = timestamp
        }
    }

    // ==========================================
    // THEMA EN MATERIAL DESIGN 3 (FASE F14)
    // ==========================================

    val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map { preferences ->
        ThemeMode.fromString(preferences[KEY_THEME_MODE])
    }

    suspend fun getThemeMode(): ThemeMode {
        val preferences = context.dataStore.data.first()
        return ThemeMode.fromString(preferences[KEY_THEME_MODE])
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { preferences ->
            preferences[KEY_THEME_MODE] = mode.name
        }
    }
}
