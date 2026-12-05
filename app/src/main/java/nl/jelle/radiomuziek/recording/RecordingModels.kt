package nl.jelle.radiomuziek.recording

import java.time.LocalDate

/**
 * Representeert een programma-item uit de EPG (programmagids).
 */
data class EpgEntry(
    val title: String,
    val startEpochMs: Long,
    val endEpochMs: Long
)

/**
 * Modus voor een opnameregel: op basis van een EPG-programma of een handmatige timer.
 */
enum class RecordingMode {
    PROGRAMME,
    TIMER
}

/**
 * Doel/actietype van een gepland schema: radio-opname, radiowekker (alarm met wekscherm), of beide.
 */
enum class ScheduleActionType {
    RECORDING,
    ALARM,
    BOTH
}

/**
 * Herhalingspatroon voor een opnameregel of wekker.
 */
enum class RecordingRepeat {
    ONCE,
    DAILY,
    WEEKDAYS,
    WEEKENDS,
    WEEKLY,
    CUSTOM_DAYS
}

/**
 * Model voor een geplande opnameregel of radiowekker.
 */
data class RecordingRule(
    val id: String,
    val stationId: String,
    val stationName: String,
    val programTitle: String? = null,
    val mode: RecordingMode,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val repeat: RecordingRepeat,
    /** Eenmalige regel die al gelopen heeft mag niet opnieuw starten (bv. na herstart van de app). */
    val executed: Boolean = false,
    /** Actietype: opname (standaard), wekker (alarm met wekscherm), of wekker én opname */
    val actionType: ScheduleActionType = ScheduleActionType.RECORDING,
    /** Geselecteerde weekdagen (1=maandag t/m 7=zondag conform java.time.DayOfWeek.value) */
    val selectedDaysOfWeek: List<Int> = emptyList(),
    /** Ingeschakeld / geactiveerd (standaard true). */
    val enabled: Boolean = true
)

/**
 * Bron van de opname: gemaakt via geplande/handmatige radio, wishlist, massa-opname, of extern (buiten de app).
 */
enum class RecordingSource {
    RADIO,
    WISHLIST,
    MASS,
    EXTERNAL
}

/**
 * Sorteervolgorde voor het opnameoverzicht in de app.
 */
enum class RecordingSortOrder {
    DATE_DESC,
    DATE_ASC,
    TITLE_ASC,
    TITLE_DESC,
    SIZE_DESC,
    DURATION_DESC
}

/**
 * Filteropties voor opnames op basis van herkomst/bron.
 */
enum class RecordingSourceFilter {
    ALL,
    RADIO,
    WISHLIST,
    EXTERNAL
}

/**
 * Model voor een voltooid audio-opnamebestand (zowel in-app als extern gemaakt).
 */
data class RecordedFile(
    val id: String,
    val title: String,
    val stationName: String,
    val filePath: String,
    val uriString: String,
    val dateEpochMs: Long,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val isWishlist: Boolean = false,
    val wishlistArtist: String? = null,
    val wishlistTitle: String? = null,
    val source: RecordingSource = if (isWishlist) RecordingSource.WISHLIST else RecordingSource.RADIO,
    val customTitle: String? = null,
    val mimeType: String? = null
) {
    /**
     * Berekent de effectieve weergavetitel: een door de gebruiker gekozen naam (customTitle)
     * heeft voorrang op de oorspronkelijke titel.
     */
    val displayTitle: String
        get() = customTitle?.takeIf { it.isNotBlank() } ?: title
}

/**
 * Status van een eventueel lopende opname.
 */
data class ActiveRecordingState(
    val ruleId: String? = null,
    val stationName: String = "",
    val programTitle: String? = null,
    val startEpochMs: Long = 0L,
    val endEpochMs: Long = 0L,
    val isRecording: Boolean = false
)
