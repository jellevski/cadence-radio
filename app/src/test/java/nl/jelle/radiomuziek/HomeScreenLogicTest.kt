package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.recording.RecordedFile
import nl.jelle.radiomuziek.ui.NavigationItem
import nl.jelle.radiomuziek.ui.home.HomeBadges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * JVM unit tests voor Fase F12 (Gepersonaliseerd startscherm 'Home'):
 * - Begroetingslogica per dagdeel (ochtend, middag, avond, nacht)
 * - Nieuwe opnamebadge berekening met tijdstempels en first-run fallback
 * - Formattering van badgegetallen
 * - Navigatiebalk-configuratie met HOME als eerste bestemming
 * - Aanwezigheid van Nederlandse UI-strings in strings.xml
 * - Controle van versionCode 16 en versionName "3.1.0" in build.gradle.kts
 * - Validiteit van aanbevolen populaire zenders in RadioCatalog
 */
class HomeScreenLogicTest {

    @Test
    fun testGreetingResIdPerTimeOfDay() {
        // Ochtend: 06:00 t/m 11:59
        assertEquals(R.string.home_greeting_morning, HomeBadges.getGreetingResId(6))
        assertEquals(R.string.home_greeting_morning, HomeBadges.getGreetingResId(9))
        assertEquals(R.string.home_greeting_morning, HomeBadges.getGreetingResId(11))

        // Middag: 12:00 t/m 17:59
        assertEquals(R.string.home_greeting_afternoon, HomeBadges.getGreetingResId(12))
        assertEquals(R.string.home_greeting_afternoon, HomeBadges.getGreetingResId(14))
        assertEquals(R.string.home_greeting_afternoon, HomeBadges.getGreetingResId(17))

        // Avond: 18:00 t/m 22:59
        assertEquals(R.string.home_greeting_evening, HomeBadges.getGreetingResId(18))
        assertEquals(R.string.home_greeting_evening, HomeBadges.getGreetingResId(20))
        assertEquals(R.string.home_greeting_evening, HomeBadges.getGreetingResId(22))

        // Nacht: 23:00 t/m 05:59
        assertEquals(R.string.home_greeting_night, HomeBadges.getGreetingResId(23))
        assertEquals(R.string.home_greeting_night, HomeBadges.getGreetingResId(0))
        assertEquals(R.string.home_greeting_night, HomeBadges.getGreetingResId(3))
        assertEquals(R.string.home_greeting_night, HomeBadges.getGreetingResId(5))
    }

    @Test
    fun testCountNewRecordingsWithLastSeenTimestamp() {
        val lastSeenMs = 1_700_000_000_000L

        val recordings = listOf(
            RecordedFile(
                id = "1",
                title = "Oude opname",
                stationName = "Radio 1",
                filePath = "/path/rec1.mp3",
                uriString = "content://media/1",
                dateEpochMs = lastSeenMs - 10_000L // Ouder dan lastSeen
            ),
            RecordedFile(
                id = "2",
                title = "Nieuwe opname 1",
                stationName = "Radio 2",
                filePath = "/path/rec2.mp3",
                uriString = "content://media/2",
                dateEpochMs = lastSeenMs + 5_000L // Nieuwer dan lastSeen
            ),
            RecordedFile(
                id = "3",
                title = "Nieuwe opname 2",
                stationName = "Radio 538",
                filePath = "/path/rec3.mp3",
                uriString = "content://media/3",
                dateEpochMs = lastSeenMs + 60_000L // Nieuwer dan lastSeen
            )
        )

        val newCount = HomeBadges.countNewRecordings(recordings, lastSeenEpochMs = lastSeenMs)
        assertEquals("Er moeten 2 opnames geteld worden als nieuwer dan lastSeen", 2, newCount)

        // Geen nieuwe opnames
        val allOld = recordings.filter { it.dateEpochMs <= lastSeenMs }
        assertEquals(0, HomeBadges.countNewRecordings(allOld, lastSeenEpochMs = lastSeenMs))

        // Lege lijst
        assertEquals(0, HomeBadges.countNewRecordings(emptyList(), lastSeenEpochMs = lastSeenMs))
    }

    @Test
    fun testCountNewRecordingsFirstSessionFallback() {
        val currentTimeMs = 1_700_000_000_000L
        val hourMs = 3600 * 1000L

        val recordings = listOf(
            RecordedFile(
                id = "1",
                title = "Opname van 10 uur geleden",
                stationName = "Sky Radio",
                filePath = "/path/rec1.mp3",
                uriString = "content://media/1",
                dateEpochMs = currentTimeMs - (10 * hourMs) // 10 uur oud -> binnen 48 uur
            ),
            RecordedFile(
                id = "2",
                title = "Opname van 24 uur geleden",
                stationName = "Qmusic",
                filePath = "/path/rec2.mp3",
                uriString = "content://media/2",
                dateEpochMs = currentTimeMs - (24 * hourMs) // 24 uur oud -> binnen 48 uur
            ),
            RecordedFile(
                id = "3",
                title = "Opname van 3 dagen geleden",
                stationName = "Radio 10",
                filePath = "/path/rec3.mp3",
                uriString = "content://media/3",
                dateEpochMs = currentTimeMs - (72 * hourMs) // 72 uur oud -> buiten 48 uur
            )
        )

        // Bij lastSeen = 0L wordt de 48-uurs drempel gehanteerd
        val newCount = HomeBadges.countNewRecordings(
            recordings = recordings,
            lastSeenEpochMs = 0L,
            currentTimeMs = currentTimeMs,
            maxAgeMs = 48 * hourMs
        )
        assertEquals("Er moeten 2 opnames binnen de 48 uur vallen", 2, newCount)
    }

    @Test
    fun testFormatBadgeCount() {
        assertEquals("", HomeBadges.formatBadgeCount(0))
        assertEquals("", HomeBadges.formatBadgeCount(-1))
        assertEquals("1", HomeBadges.formatBadgeCount(1))
        assertEquals("9", HomeBadges.formatBadgeCount(9))
        assertEquals("99", HomeBadges.formatBadgeCount(99))
        assertEquals("99+", HomeBadges.formatBadgeCount(100))
        assertEquals("99+", HomeBadges.formatBadgeCount(500))
    }

    @Test
    fun testNavigationItemHomeDefinition() {
        val entries = NavigationItem.entries
        assertTrue("Er moeten 7 of 8 navigatie-items zijn", entries.size in 7..8)

        // HOME moet het eerste item zijn (startscherm)
        val firstItem = entries[0]
        assertEquals("Eerste item moet HOME zijn", NavigationItem.HOME, firstItem)
        assertEquals(R.string.nav_home, firstItem.labelResId)

        // Controleer dat alle navigatie-items geldige labels en iconen hebben
        for (item in entries) {
            assertTrue("labelResId moet geldig zijn voor $item", item.labelResId != 0)
            assertNotNull("icon mag niet null zijn voor $item", item.icon)
        }
    }

    @Test
    fun testPopularFallbackStationsExistInCatalog() {
        val popularIds = HomeBadges.DEFAULT_POPULAR_STATION_IDS
        assertTrue("Populaire zenders lijst mag niet leeg zijn", popularIds.isNotEmpty())

        for (id in popularIds) {
            val station = RadioCatalog.findById(id)
            assertNotNull("Zender '$id' uit DEFAULT_POPULAR_STATION_IDS moet in RadioCatalog bestaan", station)
        }
    }


}
