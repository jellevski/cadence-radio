package nl.jelle.radiomuziek.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/**
 * JVM unit tests voor B5:
 * Valideert bestandsnaamgeneratie conform <zender-slug>_<programma-slug>_<yyyy-MM-dd_HHmm>.<ext>
 * inclusief slug-transformatie en extensiedetectie.
 */
class RecordingFilenameTest {

    @Test
    fun testSlugGeneration() {
        assertEquals("radio-538", RecordingUtils.toSlug("Radio 538"))
        assertEquals("npo-radio-1-nos", RecordingUtils.toSlug("NPO Radio 1 (NOS)"))
        assertEquals("het-npo-radio-2-top-2000-dossier", RecordingUtils.toSlug("Het NPO Radio 2 Top 2000 Dossier"))
        assertEquals("lucas-steve", RecordingUtils.toSlug("LUCAS & STEVE"))
        assertEquals("verruckte-stunde", RecordingUtils.toSlug("Verrückte Stunde"))
        assertEquals("cafe-de-wereld", RecordingUtils.toSlug("Café de Wereld!"))
        assertEquals("onbekend", RecordingUtils.toSlug(""))
        assertEquals("onbekend", RecordingUtils.toSlug(null))
    }

    @Test
    fun testExtensionDetection() {
        assertEquals("mp3", RecordingUtils.detectExtension("MP3", "https://stream.mp3"))
        assertEquals("mp3", RecordingUtils.detectExtension("", "https://icecast.omroep.nl/radio1-bb-mp3"))
        assertEquals("aac", RecordingUtils.detectExtension("AAC", "https://stream.aac"))
        assertEquals("aac", RecordingUtils.detectExtension("AAC+", "https://www.mp3streams.nl/zender/stream/aac-96"))
        assertEquals("aac", RecordingUtils.detectExtension("", "https://player.com/stream.aac"))
    }

    @Test
    fun testGenerateFilenameWithProgramTitleMp3() {
        // 2026-10-31 om 14:30 in Europe/Amsterdam
        val ldt = LocalDateTime.of(2026, 10, 31, 14, 30)
        val epochMs = ldt.atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()

        val filename = RecordingUtils.generateFilename(
            stationName = "Radio 538",
            programTitle = "LUCAS & STEVE",
            startEpochMs = epochMs,
            codecOrUrl = "MP3"
        )

        assertEquals("radio-538_lucas-steve_2026-10-31_1430.mp3", filename)
    }

    @Test
    fun testGenerateFilenameTimerFallbackAac() {
        // 2026-03-15 om 09:05 in Europe/Amsterdam
        val ldt = LocalDateTime.of(2026, 3, 15, 9, 5)
        val epochMs = ldt.atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()

        val filename = RecordingUtils.generateFilename(
            stationName = "100% NL Liefde",
            programTitle = null, // Moet terugvallen op "timer"
            startEpochMs = epochMs,
            codecOrUrl = "AAC+"
        )

        assertEquals("100-nl-liefde_timer_2026-03-15_0905.aac", filename)
    }

    @Test
    fun testGenerateFilenameWithSpecialCharsInTitle() {
        val ldt = LocalDateTime.of(2026, 5, 20, 20, 0)
        val epochMs = ldt.atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()

        val filename = RecordingUtils.generateFilename(
            stationName = "NPO Radio 2",
            programTitle = "Het NPO Radio 2 Top 2000 Dossier: Special #1 / Best of!",
            startEpochMs = epochMs,
            codecOrUrl = "mp3"
        )

        assertTrue("Bestandsnaam moet eindigen op .mp3", filename.endsWith(".mp3"))
        assertTrue("Bestandsnaam moet beginnen met zender-slug", filename.startsWith("npo-radio-2_"))
        assertEquals("npo-radio-2_het-npo-radio-2-top-2000-dossier-special-1-best-of_2026-05-20_2000.mp3", filename)
    }
}
