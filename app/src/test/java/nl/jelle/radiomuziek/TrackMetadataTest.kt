package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.model.SaveMetadataResult
import nl.jelle.radiomuziek.model.TrackMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * JVM Unit tests voor TrackMetadata model, validatie, diffing en resultaat-afhandeling (Fase 7).
 */
class TrackMetadataTest {

    @Test
    fun testTrackMetadataModelCreation() {
        val uri = "content://media/external/audio/media/42"
        val metadata = TrackMetadata(
            id = 42L,
            title = "Bohemian Rhapsody",
            artist = "Queen",
            album = "A Night at the Opera",
            genre = "Rock",
            year = 1975,
            durationMs = 354000L,
            contentUri = uri,
            relativePath = "Music/Rock/",
            displayName = "queen_bohemian_rhapsody.mp3"
        )

        assertEquals(42L, metadata.id)
        assertEquals("Bohemian Rhapsody", metadata.title)
        assertEquals("Queen", metadata.artist)
        assertEquals("A Night at the Opera", metadata.album)
        assertEquals("Rock", metadata.genre)
        assertEquals(1975, metadata.year)
        assertEquals(354000L, metadata.durationMs)
        assertEquals(uri, metadata.contentUri)
        assertEquals("Music/Rock/", metadata.relativePath)
        assertEquals("queen_bohemian_rhapsody.mp3", metadata.displayName)
    }

    @Test
    fun testTrackMetadataCopyAndDiff() {
        val uri = "content://media/external/audio/media/100"
        val original = TrackMetadata(
            id = 100L,
            title = "Oud Nummer",
            artist = "Oude Artiest",
            album = "Oud Album",
            genre = "Pop",
            year = 2000,
            durationMs = 180000L,
            contentUri = uri
        )

        val updated = original.copy(
            title = "Nieuw Nummer",
            artist = "Nieuwe Artiest",
            year = 2024
        )

        assertNotEquals(original.title, updated.title)
        assertEquals("Nieuw Nummer", updated.title)
        assertEquals("Nieuwe Artiest", updated.artist)
        assertEquals(original.album, updated.album)
        assertEquals(original.genre, updated.genre)
        assertEquals(2024, updated.year)
        assertEquals(original.durationMs, updated.durationMs)
        assertEquals(original.id, updated.id)
    }

    @Test
    fun testYearParsingAndValidation() {
        // Geldig jaartal
        val validYearInput = "2023"
        val parsedValid = if (validYearInput.trim().isEmpty()) null else validYearInput.trim().toIntOrNull()
        assertEquals(2023, parsedValid)

        // Leeg jaartal (toegestaan, wist het jaartal)
        val emptyInput = "   "
        val parsedEmpty = if (emptyInput.trim().isEmpty()) null else emptyInput.trim().toIntOrNull()
        assertNull(parsedEmpty)

        // Ongeldig jaartal (tekst)
        val invalidInput = "abcd"
        val parsedInvalid = if (invalidInput.trim().isEmpty()) null else invalidInput.trim().toIntOrNull()
        assertNull(parsedInvalid)

        // Alleen cijfers controle (zoals in UI textfield)
        assertTrue("2024".all { it.isDigit() })
        assertFalse("202a".all { it.isDigit() })
    }

    @Test
    fun testDurationFormatting() {
        assertEquals("00:00", formatDurationForTest(0L))
        assertEquals("00:45", formatDurationForTest(45000L))
        assertEquals("03:15", formatDurationForTest(195000L))
        assertEquals("10:00", formatDurationForTest(600000L))
    }

    @Test
    fun testSaveMetadataResultTypes() {
        val success: SaveMetadataResult = SaveMetadataResult.Success
        assertTrue(success is SaveMetadataResult.Success)

        val permissionDenied: SaveMetadataResult = SaveMetadataResult.PermissionDenied("Geen schrijfrechten")
        assertTrue(permissionDenied is SaveMetadataResult.PermissionDenied)
        assertEquals("Geen schrijfrechten", (permissionDenied as SaveMetadataResult.PermissionDenied).message)

        val error: SaveMetadataResult = SaveMetadataResult.Error("I/O fout", RuntimeException("disk full"))
        assertTrue(error is SaveMetadataResult.Error)
        assertEquals("I/O fout", (error as SaveMetadataResult.Error).message)
        assertEquals("disk full", error.cause?.message)
    }

    @Test
    fun testHasMetadataChanges() {
        val base = TrackMetadata(
            id = 1L,
            title = "Track A",
            artist = "Artist A",
            album = "Album A",
            genre = "Rock",
            year = 2020,
            durationMs = 200000L,
            contentUri = "content://1"
        )

        // Geen wijzigingen
        val same = base.copy()
        assertFalse(hasChanges(base, same.title, same.artist, same.album, same.genre, same.year))

        // Alleen titel gewijzigd
        assertTrue(hasChanges(base, "Track B", base.artist, base.album, base.genre, base.year))

        // Alleen jaartal gewijzigd
        assertTrue(hasChanges(base, base.title, base.artist, base.album, base.genre, 2021))

        // Whitespace getrimd is gelijk
        assertFalse(hasChanges(base, "  Track A  ", " Artist A", base.album, base.genre, base.year))
    }

    private fun hasChanges(
        original: TrackMetadata,
        newTitle: String,
        newArtist: String,
        newAlbum: String,
        newGenre: String,
        newYear: Int?
    ): Boolean {
        return original.title != newTitle.trim() ||
                original.artist != newArtist.trim() ||
                original.album != newAlbum.trim() ||
                original.genre != newGenre.trim() ||
                original.year != newYear
    }

    private fun formatDurationForTest(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
