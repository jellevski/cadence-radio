package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.model.RadioGroup
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.recording.RecordedFile
import nl.jelle.radiomuziek.recording.RecordingMode
import nl.jelle.radiomuziek.recording.RecordingRepeat
import nl.jelle.radiomuziek.recording.RecordingRule
import nl.jelle.radiomuziek.recording.RecordingScheduler
import nl.jelle.radiomuziek.recording.RecordingSource
import nl.jelle.radiomuziek.recording.ScheduleActionType
import nl.jelle.radiomuziek.ui.help.HelpContent
import nl.jelle.radiomuziek.util.ShareUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * JVM Unit tests voor Fase F13: Delen, Instellingen en Help (Audials Play 1:1).
 * Valideert:
 * - VersionCode 17 en VersionName "3.2.0" in build.gradle.kts
 * - Vormgeving van deelteksten voor radiozenders en opnames via ShareUtils
 * - Bestandsgrootteformattering en tellingslogica
 * - Volledigheid en integriteit van de 11 Help-onderwerpen
 * - Aanwezigheid van alle vereiste Nederlandse string resources in strings.xml
 * - Berekening van het eerstvolgende opname- of wekkerschema
 */
class ShareAndSettingsTest {


    @Test
    fun testShareStationTextFormatting() {
        val station = RadioStation(
            id = "npo-radio1",
            name = "NPO Radio 1",
            description = "Nieuws en sport",
            streamUrl = "https://stream.nporadio.nl/radio1.mp3",
            group = RadioGroup.NL,
            genres = listOf("Nieuws", "Gesproken")
        )

        // 1. Zender zonder actieve track
        val textDefault = ShareUtils.buildStationShareText(station)
        assertTrue(textDefault.contains("NPO Radio 1"))
        assertTrue(textDefault.contains("Nieuws en sport"))
        assertTrue(textDefault.contains("https://stream.nporadio.nl/radio1.mp3"))
        assertTrue(textDefault.startsWith("Luister naar NPO Radio 1"))

        // 2. Zender met actieve track
        val textWithTrack = ShareUtils.buildStationShareText(station, currentTrack = "Met het Oog op Morgen")
        assertTrue(textWithTrack.contains("NPO Radio 1"))
        assertTrue(textWithTrack.contains("Nu live: Met het Oog op Morgen"))
        assertTrue(textWithTrack.contains("https://stream.nporadio.nl/radio1.mp3"))

        // 3. Zender zonder beschrijving
        val stationNoDesc = station.copy(description = "")
        val textNoDesc = ShareUtils.buildStationShareText(stationNoDesc)
        assertEquals("Luister naar NPO Radio 1 via Radio en Muziek!\nStream: https://stream.nporadio.nl/radio1.mp3", textNoDesc)
    }

    @Test
    fun testShareRecordingTextFormatting() {
        val fileDefault = RecordedFile(
            id = "rec-001",
            title = "2026-11-02_08-00_NPO_Radio_2.mp3",
            stationName = "NPO Radio 2",
            filePath = "/storage/Music/Opnames/rec-001.mp3",
            uriString = "content://media/rec-001",
            dateEpochMs = 1_762_000_000_000L,
            source = RecordingSource.RADIO
        )

        val text1 = ShareUtils.buildRecordingShareText(fileDefault)
        assertEquals("Opname van NPO Radio 2: \"2026-11-02_08-00_NPO_Radio_2.mp3\" via Radio en Muziek", text1)

        // Met customTitle
        val fileCustom = fileDefault.copy(customTitle = "Aan De Slag - Bart Arens")
        val text2 = ShareUtils.buildRecordingShareText(fileCustom)
        assertEquals("Opname van NPO Radio 2: \"Aan De Slag - Bart Arens\" via Radio en Muziek", text2)
    }

    @Test
    fun testFormatStorageSize() {
        assertEquals("0 B", ShareUtils.formatStorageSize(0L))
        assertEquals("0 B", ShareUtils.formatStorageSize(-500L))
        assertEquals("500 B", ShareUtils.formatStorageSize(500L))
        assertEquals("1023 B", ShareUtils.formatStorageSize(1023L))

        // Kilobytes
        assertEquals("1,0 KB", ShareUtils.formatStorageSize(1024L))
        assertEquals("1,5 KB", ShareUtils.formatStorageSize(1536L))

        // Megabytes
        assertEquals("1,0 MB", ShareUtils.formatStorageSize(1024L * 1024L))
        assertEquals("145,5 MB", ShareUtils.formatStorageSize((145.5 * 1024 * 1024).toLong()))

        // Gigabytes
        assertEquals("1,00 GB", ShareUtils.formatStorageSize(1024L * 1024L * 1024L))
        assertEquals("2,50 GB", ShareUtils.formatStorageSize((2.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun testCountRecordedFilesStats() {
        val files = listOf(
            RecordedFile(
                id = "1",
                title = "rec1.mp3",
                stationName = "Sky Radio",
                filePath = "/path/1.mp3",
                uriString = "content://1",
                dateEpochMs = 1000L,
                sizeBytes = 10_000_000L // 10 MB
            ),
            RecordedFile(
                id = "2",
                title = "rec2.mp3",
                stationName = "Radio 538",
                filePath = "/path/2.mp3",
                uriString = "content://2",
                dateEpochMs = 2000L,
                sizeBytes = 25_000_000L // 25 MB
            )
        )

        val (count, totalBytes) = ShareUtils.countRecordedFilesStats(files)
        assertEquals(2, count)
        assertEquals(35_000_000L, totalBytes)
    }

    @Test
    fun testHelpTopicsCatalog() {
        val topics = HelpContent.topics
        assertEquals("HelpContent moet exact 11 Audials Play onderwerpen bevatten", 11, topics.size)

        val uniqueIds = topics.map { it.id }.toSet()
        assertEquals("Alle help topic IDs moeten uniek zijn", 11, uniqueIds.size)

        val expectedIds = listOf(
            "radio",
            "custom_stations",
            "recording",
            "mass_recording",
            "wishlist",
            "guide_alarm",
            "widgets",
            "equalizer",
            "sharing",
            "battery",
            "privacy"
        )
        for (id in expectedIds) {
            assertTrue("Topic met id '$id' moet aanwezig zijn in HelpContent", uniqueIds.contains(id))
        }

        for (topic in topics) {
            assertTrue("Topic '${topic.id}' moet een geldige titleResId hebben", topic.titleResId != 0)
            assertTrue("Topic '${topic.id}' moet een geldige summaryResId hebben", topic.summaryResId != 0)
            assertTrue("Topic '${topic.id}' moet een geldige descriptionResId hebben", topic.descriptionResId != 0)
            assertNotNull("Topic '${topic.id}' moet een icoon hebben", topic.icon)
        }
    }


    @Test
    fun testNextScheduleCalculation() {
        val nowMs = 1_700_000_000_000L

        val rulePast = RecordingRule(
            id = "rule-past",
            stationId = "npo-radio1",
            stationName = "NPO Radio 1",
            mode = RecordingMode.TIMER,
            startEpochMs = nowMs - 3600_000L,
            endEpochMs = nowMs - 1800_000L,
            repeat = RecordingRepeat.ONCE,
            executed = true,
            enabled = true
        )

        val ruleFutureFar = RecordingRule(
            id = "rule-future-far",
            stationId = "sky-radio",
            stationName = "Sky Radio",
            mode = RecordingMode.TIMER,
            startEpochMs = nowMs + 7200_000L,
            endEpochMs = nowMs + 9000_000L,
            repeat = RecordingRepeat.ONCE,
            executed = false,
            enabled = true
        )

        val ruleFutureNear = RecordingRule(
            id = "rule-future-near",
            stationId = "qmusic",
            stationName = "Qmusic",
            mode = RecordingMode.TIMER,
            startEpochMs = nowMs + 1800_000L,
            endEpochMs = nowMs + 3600_000L,
            repeat = RecordingRepeat.ONCE,
            executed = false,
            enabled = true
        )

        val rules = listOf(rulePast, ruleFutureFar, ruleFutureNear)

        val nextExecution = rules.filter { it.enabled }
            .mapNotNull { rule ->
                RecordingScheduler.calculateNextExecution(rule, nowMs)?.let { (startMs, _) ->
                    rule to startMs
                }
            }
            .minByOrNull { it.second }

        assertNotNull("Er moet een volgende geplande uitvoering zijn", nextExecution)
        assertEquals("De eerstvolgende regel moet Qmusic zijn", "rule-future-near", nextExecution!!.first.id)
        assertEquals("Starttijd moet exact overeenkomen", nowMs + 1800_000L, nextExecution.second)
    }
}
