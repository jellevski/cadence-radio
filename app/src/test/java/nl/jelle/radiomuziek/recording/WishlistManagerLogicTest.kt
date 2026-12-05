package nl.jelle.radiomuziek.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

/**
 * JVM Unit tests voor de logica, bestandsnaamgeneratie en sessiebeheer van WishlistManager (Fase F5).
 */
class WishlistManagerLogicTest {

    @Before
    fun setUp() {
        WishlistManager.clear()
    }

    @Test
    fun testParseArtistAndTitle() {
        // 1. Gescheiden artiest en titel
        val (a1, t1) = WishlistManager.parseArtistAndTitle("Bohemian Rhapsody", "Queen")
        assertEquals("Queen", a1)
        assertEquals("Bohemian Rhapsody", t1)

        // 2. Gecombineerde titel met koppelstreep (" - ")
        val (a2, t2) = WishlistManager.parseArtistAndTitle("Queen - Bohemian Rhapsody", "")
        assertEquals("Queen", a2)
        assertEquals("Bohemian Rhapsody", t2)

        // 3. Meerdere koppelstrepen: splitst netjes op de eerste koppelstreep
        val (a3, t3) = WishlistManager.parseArtistAndTitle("Coldplay - Fix You - Live in Paris", "")
        assertEquals("Coldplay", a3)
        assertEquals("Fix You - Live in Paris", t3)

        // 4. Titel zonder koppelstreep en zonder artiest
        val (a4, t4) = WishlistManager.parseArtistAndTitle("JustATitle", "")
        assertEquals("", a4)
        assertEquals("JustATitle", t4)
    }

    @Test
    fun testGenerateWishlistFilename() {
        val ldt = LocalDateTime.of(2026, 11, 1, 23, 15)
        val epochMs = ldt.atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()

        val filename = RecordingUtils.generateWishlistFilename(
            stationName = "NPO Radio 2",
            artist = "Queen",
            title = "Bohemian Rhapsody",
            startEpochMs = epochMs,
            codecOrUrl = "MP3"
        )

        assertEquals("npo-radio-2_wishlist_queen_bohemian-rhapsody_2026-11-01_2315.mp3", filename)

        // AAC
        val filenameAac = RecordingUtils.generateWishlistFilename(
            stationName = "Sky Radio",
            artist = "Wham!",
            title = "Last Christmas",
            startEpochMs = epochMs,
            codecOrUrl = "AAC"
        )

        assertEquals("sky-radio_wishlist_wham_last-christmas_2026-11-01_2315.aac", filenameAac)
    }

    @Test
    fun testIsWishlistFilename() {
        assertTrue(RecordingUtils.isWishlistFilename("npo-radio-2_wishlist_queen_bohemian-rhapsody_2026-11-01_2315.mp3"))
        assertTrue(RecordingUtils.isWishlistFilename("sky-radio_wishlist_coldplay_yellow_2026-11-01.aac"))
        assertTrue(RecordingUtils.isWishlistFilename("wishlist_segment_12345.mp3"))

        assertFalse(RecordingUtils.isWishlistFilename("npo-radio-1-nos_massa_2026-11-01_2315.mp3"))
        assertFalse(RecordingUtils.isWishlistFilename("sky-radio_timer_2026-11-01_2315.mp3"))
        assertFalse(RecordingUtils.isWishlistFilename("regular_music_file.mp3"))
    }

    @Test
    fun testParseWishlistDetailsFromFilename() {
        val details = RecordingUtils.parseWishlistDetailsFromFilename(
            "npo-radio-2_wishlist_queen_bohemian-rhapsody_2026-11-01_2315.mp3"
        )
        assertNotNull(details)
        assertEquals("Queen", details?.first)
        assertEquals("Bohemian Rhapsody", details?.second)

        val details2 = RecordingUtils.parseWishlistDetailsFromFilename(
            "radio-538_wishlist_dua-lipa_levitating_2026-11-01_2315.aac"
        )
        assertNotNull(details2)
        assertEquals("Dua Lipa", details2?.first)
        assertEquals("Levitating", details2?.second)

        // Geen wishlist bestand
        assertNull(RecordingUtils.parseWishlistDetailsFromFilename("radio-538_massa_2026-11-01_2315.mp3"))
        assertNull(RecordingUtils.parseWishlistDetailsFromFilename(""))
    }

    @Test
    fun testWishlistManagerSessionLifecycle() {
        // 1. Beginstatus is IDLE
        val initial = WishlistManager.state.value
        assertFalse(initial.isRecording)
        assertEquals(0L, initial.bytesRecorded)
        assertEquals(0L, initial.durationMs)

        // 2. Start opname
        WishlistManager.onRecordingStarted(
            wishlistItem = WishlistItem(artist = "Queen", title = "Bohemian Rhapsody"),
            stationId = "npo-radio-2",
            stationName = "NPO Radio 2",
            artist = "Queen",
            title = "Bohemian Rhapsody",
            startEpochMs = 1000L
        )

        val started = WishlistManager.state.value
        assertTrue(started.isRecording)
        assertEquals("Queen", started.artist)
        assertEquals("Bohemian Rhapsody", started.title)
        assertEquals("NPO Radio 2", started.stationName)
        assertEquals(1000L, started.startEpochMs)

        // 3. Update progress
        WishlistManager.updateProgress(durationMs = 45_000L, bytesRecorded = 720_000L)
        val progressing = WishlistManager.state.value
        assertTrue(progressing.isRecording)
        assertEquals(45_000L, progressing.durationMs)
        assertEquals(720_000L, progressing.bytesRecorded)

        // 4. Stop opname
        val recordedFile = RecordedWishlistFile(
            id = "rec_1",
            artist = "Queen",
            title = "Bohemian Rhapsody",
            stationName = "NPO Radio 2",
            filePath = "/path/test.mp3",
            uriString = "file:///path/test.mp3",
            durationMs = 45_000L,
            sizeBytes = 720_000L
        )
        WishlistManager.onRecordingStopped(recordedFile)

        val stopped = WishlistManager.state.value
        assertFalse(stopped.isRecording)
        assertEquals("/path/test.mp3", stopped.filePath)

        // 5. Clear
        WishlistManager.clear()
        assertFalse(WishlistManager.state.value.isRecording)
        assertNull(WishlistManager.state.value.filePath)
    }

    @Test
    fun testFormatDuration() {
        assertEquals("00:00", WishlistManager.formatDuration(0L))
        assertEquals("00:00", WishlistManager.formatDuration(-100L))
        assertEquals("00:05", WishlistManager.formatDuration(5000L))
        assertEquals("00:59", WishlistManager.formatDuration(59000L))
        assertEquals("01:00", WishlistManager.formatDuration(60000L))
        assertEquals("03:45", WishlistManager.formatDuration(225000L))
        assertEquals("15:00", WishlistManager.formatDuration(900000L))
    }

    @Test
    fun testFormatBytes() {
        assertEquals("0 B", WishlistManager.formatBytes(0L))
        assertEquals("0 B", WishlistManager.formatBytes(-50L))
        assertEquals("512 B", WishlistManager.formatBytes(512L))
        assertEquals("1.0 KB", WishlistManager.formatBytes(1024L))
        assertEquals("1.5 KB", WishlistManager.formatBytes(1536L))
        assertEquals("1.0 MB", WishlistManager.formatBytes(1024 * 1024L))
        assertEquals("5.2 MB", WishlistManager.formatBytes((5.2 * 1024 * 1024).toLong()))
    }
}
