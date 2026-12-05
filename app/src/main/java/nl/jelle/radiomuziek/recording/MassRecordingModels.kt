package nl.jelle.radiomuziek.recording

/**
 * Status van een individuele radiozender binnen een massa-opnamesessie.
 */
enum class StationRecordingStatus {
    IDLE,
    CONNECTING,
    RECORDING,
    STOPPED,
    ERROR
}

/**
 * Voortgang en gegevens van een individuele radiozender tijdens een opnamesessie.
 */
data class StationRecordingProgress(
    val stationId: String,
    val stationName: String,
    val streamUrl: String = "",
    val status: StationRecordingStatus = StationRecordingStatus.IDLE,
    val startEpochMs: Long = 0L,
    val durationMs: Long = 0L,
    val bytesRecorded: Long = 0L,
    val filePath: String? = null,
    val errorMessage: String? = null
)

/**
 * Globale status van de actieve massa-opnamesessie voor alle parallel opnemende zenders.
 */
data class MassRecordingState(
    val isRecording: Boolean = false,
    val startEpochMs: Long = 0L,
    val stations: Map<String, StationRecordingProgress> = emptyMap()
) {
    /** Aantal zenders dat momenteel daadwerkelijk audio opneemt of aan het verbinden is. */
    val activeCount: Int
        get() = stations.values.count {
            it.status == StationRecordingStatus.RECORDING || it.status == StationRecordingStatus.CONNECTING
        }

    /** Totaal aantal weggeschreven bytes over alle zenders in deze sessie. */
    val totalBytes: Long
        get() = stations.values.sumOf { it.bytesRecorded }

    /** Geeft aan of de opgegeven zender momenteel actief audio aan het opnemen is. */
    fun isStationActive(stationId: String): Boolean {
        val st = stations[stationId]?.status
        return st == StationRecordingStatus.RECORDING || st == StationRecordingStatus.CONNECTING
    }

    /** Haalt de huidige voortgang van een specifieke zender op. */
    fun getStation(stationId: String): StationRecordingProgress? = stations[stationId]
}
