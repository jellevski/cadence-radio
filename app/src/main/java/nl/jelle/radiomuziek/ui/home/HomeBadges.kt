package nl.jelle.radiomuziek.ui.home

import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.recording.RecordedFile

/**
 * Pure logica en hulpfuncties voor het gepersonaliseerde startscherm (Fase F12):
 * - Tijd-gebaseerde begroetingen (ochtend, middag, avond, nacht)
 * - Berekening van nieuwe opnamebadges op basis van tijdstempels
 * - Formattering van tellers en badges
 * - Standaard populaire zender-ID's voor aanbevelingen
 */
object HomeBadges {

    /**
     * Standaardlijst van populaire radiozenders ter inspiratie als er nog geen favorieten zijn.
     */
    val DEFAULT_POPULAR_STATION_IDS: List<String> = listOf(
        "npo-radio-1-nos",
        "npo-radio-2",
        "radio-538",
        "sky-radio",
        "qmusic",
        "radio-10"
    )

    /**
     * Berekent het aantal nieuwe opnames.
     *
     * @param recordings De lijst met beschikbare opnamebestanden
     * @param lastSeenEpochMs Tijdstip waarop de gebruiker het opnamescherm voor het laatst heeft geopend
     * @param currentTimeMs Huidig tijdstip (voor reproduceerbare unit tests)
     * @param maxAgeMs Maximale ouderdom voor een opname bij een eerste sessie (standaard 48 uur)
     * @return Het aantal nieuwe opnames (>= 0)
     */
    fun countNewRecordings(
        recordings: List<RecordedFile>,
        lastSeenEpochMs: Long,
        currentTimeMs: Long = System.currentTimeMillis(),
        maxAgeMs: Long = 48 * 3600 * 1000L
    ): Int {
        if (recordings.isEmpty()) return 0
        return if (lastSeenEpochMs > 0L) {
            recordings.count { it.dateEpochMs > lastSeenEpochMs }
        } else {
            recordings.count { rec ->
                val age = currentTimeMs - rec.dateEpochMs
                age in 0..maxAgeMs
            }
        }
    }

    /**
     * Bepaalt de stringresource voor de contextuele groet op basis van het uur van de dag (0-23).
     */
    fun getGreetingResId(hourOfDay: Int): Int {
        return when (hourOfDay) {
            in 6..11 -> R.string.home_greeting_morning
            in 12..17 -> R.string.home_greeting_afternoon
            in 18..22 -> R.string.home_greeting_evening
            else -> R.string.home_greeting_night
        }
    }

    /**
     * Formatteert een tellingswaarde voor weergave in een badge (bijv. "5", "99+").
     * Geeft een lege string terug bij getallen <= 0.
     */
    fun formatBadgeCount(count: Int, maxCount: Int = 99): String {
        return when {
            count <= 0 -> ""
            count > maxCount -> "$maxCount+"
            else -> count.toString()
        }
    }
}
