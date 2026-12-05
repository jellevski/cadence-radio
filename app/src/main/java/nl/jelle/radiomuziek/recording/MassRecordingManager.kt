package nl.jelle.radiomuziek.recording

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Centrale manager en singleton StateFlow-houder voor de actieve massa-opnamesessie.
 * Houdt live voortgang bij per zender en biedt formattering voor UI-weergave.
 */
object MassRecordingManager {

    private val _state = MutableStateFlow(MassRecordingState())
    val state: StateFlow<MassRecordingState> = _state.asStateFlow()

    /**
     * Start een nieuwe globale massa-opnamesessie of markeert de sessie als actief.
     */
    @Synchronized
    fun startSession(startEpochMs: Long = System.currentTimeMillis()) {
        val current = _state.value
        _state.value = current.copy(
            isRecording = true,
            startEpochMs = if (current.isRecording && current.startEpochMs > 0) current.startEpochMs else startEpochMs
        )
    }

    /**
     * Werkt de status en voortgang van een zender bij in de state.
     */
    @Synchronized
    fun updateStation(progress: StationRecordingProgress) {
        val current = _state.value
        val updatedStations = current.stations.toMutableMap()
        updatedStations[progress.stationId] = progress

        val anyActive = updatedStations.values.any {
            it.status == StationRecordingStatus.RECORDING || it.status == StationRecordingStatus.CONNECTING
        }

        _state.value = current.copy(
            isRecording = anyActive,
            stations = updatedStations
        )
    }

    /**
     * Werkt alleen de duur en bytes bij van een actieve zender (voor periodieke voortgang).
     */
    @Synchronized
    fun updateProgress(stationId: String, durationMs: Long, bytesRecorded: Long) {
        val current = _state.value
        val existing = current.stations[stationId] ?: return
        val updatedStations = current.stations.toMutableMap()
        updatedStations[stationId] = existing.copy(
            durationMs = durationMs,
            bytesRecorded = bytesRecorded
        )
        _state.value = current.copy(stations = updatedStations)
    }

    /**
     * Verwijdert een zender uit het overzicht (bijv. na wissen van resultaten).
     */
    @Synchronized
    fun removeStation(stationId: String) {
        val current = _state.value
        val updatedStations = current.stations.toMutableMap()
        updatedStations.remove(stationId)
        val anyActive = updatedStations.values.any {
            it.status == StationRecordingStatus.RECORDING || it.status == StationRecordingStatus.CONNECTING
        }
        _state.value = current.copy(
            isRecording = anyActive,
            stations = updatedStations
        )
    }

    /**
     * Markeert de globale sessie als gestopt en zet resterende actieve zenders op STOPPED.
     */
    @Synchronized
    fun stopAll() {
        val current = _state.value
        val updatedStations = current.stations.toMutableMap()
        for ((id, progress) in updatedStations) {
            if (progress.status == StationRecordingStatus.RECORDING || progress.status == StationRecordingStatus.CONNECTING) {
                updatedStations[id] = progress.copy(status = StationRecordingStatus.STOPPED)
            }
        }
        _state.value = current.copy(
            isRecording = false,
            stations = updatedStations
        )
    }

    /**
     * Reset de volledige status naar de beginwaarde.
     */
    @Synchronized
    fun clear() {
        _state.value = MassRecordingState()
    }

    /**
     * Formatteert verstreken tijd in milliseconden naar HH:mm:ss of mm:ss.
     */
    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "00:00"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L

        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Formatteert byte-aantallen naar leesbare string (B, KB, MB).
     */
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> {
                val kb = bytes / 1024.0
                String.format(Locale.US, "%.1f KB", kb)
            }
            else -> {
                val mb = bytes / (1024.0 * 1024.0)
                String.format(Locale.US, "%.1f MB", mb)
            }
        }
    }
}
