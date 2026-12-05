package nl.jelle.radiomuziek.recording

import java.time.Instant
import java.time.format.DateTimeFormatter

/**
 * Pure helpers voor het formatteren en evalueren van EPG-tijdvakken in Europe/Amsterdam.
 * Bevat geen Android-afhankelijkheden zodat deze direct in JVM unit tests getest kan worden.
 */
object EpgTimeFormatter {

    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    /**
     * Formatteert start- en eindtijd naar het formaat "HH:mm - HH:mm" in de tijdzone Europe/Amsterdam.
     */
    fun formatRange(startMs: Long, endMs: Long): String {
        val startZdt = Instant.ofEpochMilli(startMs).atZone(ZONE_AMSTERDAM)
        val endZdt = Instant.ofEpochMilli(endMs).atZone(ZONE_AMSTERDAM)
        val startStr = timeFormatter.format(startZdt)
        val endStr = timeFormatter.format(endZdt)
        return "$startStr - $endStr"
    }

    /**
     * Controleert of [nowMs] valt binnen het tijdvak van [startMs] tot [endMs] (inclusief start, exclusief eind).
     */
    fun isNow(startMs: Long, endMs: Long, nowMs: Long): Boolean {
        return nowMs >= startMs && nowMs < endMs
    }
}
