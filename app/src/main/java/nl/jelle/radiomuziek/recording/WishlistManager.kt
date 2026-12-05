package nl.jelle.radiomuziek.recording

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.model.RadioStation
import java.util.Locale

/**
 * Centrale statusbeheerder en coördinator voor Wishlist auto-opname.
 * Reageert op live stream-metadata van radiozenders, detecteert overeenkomsten
 * met de wishlist en start/stopt de [WishlistRecordingService] op het juiste moment.
 */
object WishlistManager {

    private const val TAG = "WishlistManager"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(WishlistRecordingState())
    val state: StateFlow<WishlistRecordingState> = _state.asStateFlow()

    // Beveiliging tegen snelle metadata-wisselingen van hetzelfde nummer
    @Volatile
    private var lastRecordedSongKey: String? = null
    @Volatile
    private var lastRecordedSongTimeMs: Long = 0L

    /**
     * Wordt aangeroepen vanuit PlaybackService wanneer er nieuwe metadata van de actieve stream binnenkomt.
     */
    fun onStreamMetadataChanged(
        context: Context,
        station: RadioStation,
        streamTitle: String?,
        streamArtist: String?
    ) {
        val sTitle = streamTitle?.trim().orEmpty()
        val sArtist = streamArtist?.trim().orEmpty()

        if (sTitle.isEmpty() && sArtist.isEmpty()) return

        // Negeer zendernamen of algemene stationsslogans
        if (sTitle.equals(station.name.trim(), ignoreCase = true) && sArtist.isEmpty()) {
            return
        }

        // Bepaal kandidaat artiest en titel
        val (candidateArtist, candidateTitle) = parseArtistAndTitle(sTitle, sArtist)
        if (candidateArtist.isEmpty() && candidateTitle.isEmpty()) return

        scope.launch {
            val repository = WishlistRepository.getInstance(context)
            val isEnabled = repository.isAutoRecordingEnabled()
            if (!isEnabled) return@launch

            val currentState = _state.value

            if (currentState.isRecording) {
                // Er loopt momenteel al een opname. Controleer of het NOG STEEDS hetzelfde nummer is.
                val isSameArtist = candidateArtist.isEmpty() || currentState.artist.equals(candidateArtist, ignoreCase = true)
                val isSameTitle = candidateTitle.isEmpty() || currentState.title.equals(candidateTitle, ignoreCase = true)

                if (isSameArtist && isSameTitle) {
                    // Zelfde nummer speelt nog steeds, opname loopt rustig door
                    return@launch
                } else {
                    // Het nummer is afgelopen of vervangen door een ander nummer!
                    Log.d(TAG, "Nummer gewijzigd van '${currentState.artist} - ${currentState.title}' naar '$candidateArtist - $candidateTitle'. Opname afronden.")
                    stopService(context)

                    // Controleer direct of het NIEUWE nummer toevallig ook op de wishlist staat!
                    val matchingItem = repository.findMatchingItem(sTitle, sArtist)
                    if (matchingItem != null) {
                        launchWishlistRecording(context, station, matchingItem, candidateArtist, candidateTitle)
                    }
                }
            } else {
                // Geen actieve opname. Controleer of dit nummer op de wishlist staat.
                val matchingItem = repository.findMatchingItem(sTitle, sArtist)
                if (matchingItem != null) {
                    // Voorkom dubbele opname binnen 60 seconden als metadata kort knippert
                    val songKey = "${station.id}_${candidateArtist.lowercase(Locale.ROOT)}_${candidateTitle.lowercase(Locale.ROOT)}"
                    val now = System.currentTimeMillis()
                    if (songKey == lastRecordedSongKey && (now - lastRecordedSongTimeMs) < 60_000L) {
                        Log.d(TAG, "Nummer $songKey is zojuist al opgenomen. Overslaan.")
                        return@launch
                    }

                    launchWishlistRecording(context, station, matchingItem, candidateArtist, candidateTitle)
                }
            }
        }
    }

    /**
     * Start de WishlistRecordingService voor het gedetecteerde nummer.
     */
    private fun launchWishlistRecording(
        context: Context,
        station: RadioStation,
        matchingItem: WishlistItem,
        artist: String,
        title: String
    ) {
        val effectiveArtist = artist.ifEmpty { matchingItem.artist.ifEmpty { "Onbekende artiest" } }
        val effectiveTitle = title.ifEmpty { matchingItem.title.ifEmpty { "Nummer" } }

        val songKey = "${station.id}_${effectiveArtist.lowercase(Locale.ROOT)}_${effectiveTitle.lowercase(Locale.ROOT)}"
        lastRecordedSongKey = songKey
        lastRecordedSongTimeMs = System.currentTimeMillis()

        Log.i(TAG, "Wishlist match gevonden: '$effectiveArtist - $effectiveTitle' op ${station.name}. Starten van opname.")

        val intent = Intent(context, WishlistRecordingService::class.java).apply {
            action = WishlistRecordingService.ACTION_START_WISHLIST_RECORDING
            putExtra(WishlistRecordingService.EXTRA_STATION_ID, station.id)
            putExtra(WishlistRecordingService.EXTRA_STATION_NAME, station.name)
            putExtra(WishlistRecordingService.EXTRA_STREAM_URL, station.url)
            putExtra(WishlistRecordingService.EXTRA_WISHLIST_ITEM_ID, matchingItem.id)
            putExtra(WishlistRecordingService.EXTRA_ARTIST, effectiveArtist)
            putExtra(WishlistRecordingService.EXTRA_TITLE, effectiveTitle)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    /**
     * Ontleedt artiest en titel uit stream metadata (bijv. "Artiest - Titel").
     */
    fun parseArtistAndTitle(streamTitle: String, streamArtist: String): Pair<String, String> {
        val sArtist = streamArtist.trim()
        val sTitle = streamTitle.trim()

        if (sArtist.isNotEmpty() && sTitle.isNotEmpty()) {
            return Pair(sArtist, sTitle)
        }

        if (sTitle.contains(" - ")) {
            val parts = sTitle.split(" - ", limit = 2)
            val art = parts[0].trim()
            val tit = parts.getOrNull(1)?.trim().orEmpty()
            return Pair(art, tit)
        }

        return Pair(sArtist, sTitle)
    }

    /**
     * Wordt aangeroepen wanneer de radio pauzeert of stopt.
     */
    fun onRadioPlaybackPausedOrStopped(context: Context) {
        if (_state.value.isRecording) {
            stopService(context)
        }
    }

    /**
     * Wordt aangeroepen bij een zenderwissel.
     */
    fun onStationChanged(context: Context, newStation: RadioStation) {
        val current = _state.value
        if (current.isRecording && current.stationId != newStation.id) {
            stopService(context)
        }
    }

    /**
     * Handmatige stopknop vanuit de UI.
     */
    fun stopCurrentRecording(context: Context) {
        stopService(context)
    }

    private fun stopService(context: Context) {
        val intent = Intent(context, WishlistRecordingService::class.java).apply {
            action = WishlistRecordingService.ACTION_STOP_WISHLIST_RECORDING
        }
        try {
            context.startService(intent)
        } catch (_: Exception) {}
    }

    /**
     * Directe simulatie voor testing of handmatige controle in de app.
     */
    fun simulateStreamMetadata(
        context: Context,
        station: RadioStation,
        simulatedTitle: String,
        simulatedArtist: String?
    ) {
        onStreamMetadataChanged(
            context = context,
            station = station,
            streamTitle = simulatedTitle,
            streamArtist = simulatedArtist
        )
    }

    fun onRecordingStarted(
        wishlistItem: WishlistItem?,
        stationId: String,
        stationName: String,
        artist: String,
        title: String,
        startEpochMs: Long
    ) {
        _state.value = WishlistRecordingState(
            isRecording = true,
            wishlistItem = wishlistItem,
            stationId = stationId,
            stationName = stationName,
            artist = artist,
            title = title,
            startEpochMs = startEpochMs,
            durationMs = 0L,
            bytesRecorded = 0L
        )
    }

    fun updateProgress(durationMs: Long, bytesRecorded: Long) {
        val current = _state.value
        if (current.isRecording) {
            _state.value = current.copy(
                durationMs = durationMs,
                bytesRecorded = bytesRecorded
            )
        }
    }

    fun onRecordingStopped(recordedFile: RecordedWishlistFile?) {
        _state.value = WishlistRecordingState(
            isRecording = false,
            filePath = recordedFile?.filePath
        )
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else if (kb >= 1.0) {
            String.format(Locale.US, "%.1f KB", kb)
        } else {
            "$bytes B"
        }
    }

    fun clear() {
        _state.value = WishlistRecordingState()
        lastRecordedSongKey = null
        lastRecordedSongTimeMs = 0L
    }
}
