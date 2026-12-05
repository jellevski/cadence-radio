package nl.jelle.radiomuziek.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM Unit tests voor de Wishlist data-modellen en herkenningslogica (Fase F5).
 */
class WishlistModelsTest {

    @Test
    fun testArtistAndTitleMatching() {
        val item = WishlistItem(
            artist = "Queen",
            title = "Bohemian Rhapsody",
            enabled = true
        )

        // 1. Gescheiden streamArtist en streamTitle
        assertTrue(item.matches(streamTitle = "Bohemian Rhapsody", streamArtist = "Queen"))

        // 2. Gecombineerde streamTitle ("Queen - Bohemian Rhapsody")
        assertTrue(item.matches(streamTitle = "Queen - Bohemian Rhapsody", streamArtist = null))
        assertTrue(item.matches(streamTitle = "Queen - Bohemian Rhapsody", streamArtist = ""))

        // 3. Substring in titel (bijv. live versie of remaster)
        assertTrue(item.matches(streamTitle = "Bohemian Rhapsody (2011 Remaster)", streamArtist = "Queen"))
        assertTrue(item.matches(streamTitle = "Queen - Bohemian Rhapsody (Live at Wembley)", streamArtist = null))

        // 4. Onjuiste artiest of titel mag NIET matchen
        assertFalse(item.matches(streamTitle = "Radio Ga Ga", streamArtist = "Queen"))
        assertFalse(item.matches(streamTitle = "Bohemian Rhapsody", streamArtist = "Panic! At The Disco"))
        assertFalse(item.matches(streamTitle = "Sky Radio Christmas", streamArtist = null))
    }

    @Test
    fun testArtistOnlyMatching() {
        // Gebruiker wil elk nummer van "Coldplay" opnemen
        val item = WishlistItem(
            artist = "Coldplay",
            title = "",
            enabled = true
        )

        assertTrue(item.matches(streamTitle = "Fix You", streamArtist = "Coldplay"))
        assertTrue(item.matches(streamTitle = "Yellow", streamArtist = "Coldplay"))
        assertTrue(item.matches(streamTitle = "Coldplay - Viva La Vida", streamArtist = null))
        assertTrue(item.matches(streamTitle = "Coldplay & BTS - My Universe", streamArtist = null))

        assertFalse(item.matches(streamTitle = "Flowers", streamArtist = "Miley Cyrus"))
    }

    @Test
    fun testTitleOnlyMatching() {
        // Gebruiker zoekt naar het nummer "Hotel California", ongeacht zender/artiest
        val item = WishlistItem(
            artist = "",
            title = "Hotel California",
            enabled = true
        )

        assertTrue(item.matches(streamTitle = "Hotel California", streamArtist = "Eagles"))
        assertTrue(item.matches(streamTitle = "Eagles - Hotel California", streamArtist = null))
        assertTrue(item.matches(streamTitle = "Hotel California (Acoustic Live)", streamArtist = null))

        assertFalse(item.matches(streamTitle = "Take It Easy", streamArtist = "Eagles"))
    }

    @Test
    fun testCaseInsensitiveAndDiacriticTolerance() {
        val item = WishlistItem(
            artist = "Beyoncé",
            title = "Déjà Vu",
            enabled = true
        )

        // Variaties met/zonder accenten en hoofdletters
        assertTrue(item.matches(streamTitle = "deja vu", streamArtist = "beyonce"))
        assertTrue(item.matches(streamTitle = "DÉJÀ VU", streamArtist = "BEYONCÉ"))
        assertTrue(item.matches(streamTitle = "Beyonce - Deja Vu", streamArtist = null))
        assertTrue(item.matches(streamTitle = "BEYONCÉ - DÉJÀ VU", streamArtist = null))
    }

    @Test
    fun testDisabledItemNeverMatches() {
        val item = WishlistItem(
            artist = "Queen",
            title = "Bohemian Rhapsody",
            enabled = false
        )

        assertFalse(item.matches(streamTitle = "Bohemian Rhapsody", streamArtist = "Queen"))
        assertFalse(item.matches(streamTitle = "Queen - Bohemian Rhapsody", streamArtist = null))
    }

    @Test
    fun testEmptyMetadataOrEmptyItemNeverMatches() {
        val emptyItem = WishlistItem(artist = "", title = "", enabled = true)
        assertFalse(emptyItem.matches("Queen - Bohemian Rhapsody", null))

        val normalItem = WishlistItem(artist = "Queen", title = "Bohemian Rhapsody", enabled = true)
        assertFalse(normalItem.matches(null, null))
        assertFalse(normalItem.matches("", ""))
        assertFalse(normalItem.matches("   ", "   "))
    }

    @Test
    fun testRecordedWishlistFileToRecordedFileConversion() {
        val recordedWishlist = RecordedWishlistFile(
            id = "wish_123",
            wishlistItemId = "item_1",
            artist = "Queen",
            title = "Bohemian Rhapsody",
            stationName = "NPO Radio 2",
            stationId = "npo-radio-2",
            filePath = "/sdcard/Android/data/files/Opnames/test.mp3",
            uriString = "file:///sdcard/Android/data/files/Opnames/test.mp3",
            dateEpochMs = 1700000000000L,
            durationMs = 354_000L,
            sizeBytes = 5_600_000L
        )

        val recordedFile = recordedWishlist.toRecordedFile()

        assertEquals("wish_123", recordedFile.id)
        assertEquals("Queen - Bohemian Rhapsody", recordedFile.title)
        assertEquals("NPO Radio 2", recordedFile.stationName)
        assertEquals(recordedWishlist.filePath, recordedFile.filePath)
        assertEquals(recordedWishlist.uriString, recordedFile.uriString)
        assertEquals(1700000000000L, recordedFile.dateEpochMs)
        assertEquals(354_000L, recordedFile.durationMs)
        assertEquals(5_600_000L, recordedFile.sizeBytes)
        assertTrue(recordedFile.isWishlist)
        assertEquals("Queen", recordedFile.wishlistArtist)
        assertEquals("Bohemian Rhapsody", recordedFile.wishlistTitle)
    }

    @Test
    fun testInitialWishlistRecordingState() {
        val state = WishlistRecordingState()
        assertFalse(state.isRecording)
        assertNull(state.wishlistItem)
        assertNull(state.stationId)
        assertEquals("", state.stationName)
        assertEquals("", state.artist)
        assertEquals("", state.title)
        assertEquals(0L, state.startEpochMs)
        assertEquals(0L, state.durationMs)
        assertEquals(0L, state.bytesRecorded)
        assertNull(state.filePath)
        assertNull(state.errorMessage)
    }
}
