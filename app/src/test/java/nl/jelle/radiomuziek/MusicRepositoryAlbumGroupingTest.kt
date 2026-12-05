package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.data.MusicRepository
import nl.jelle.radiomuziek.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests voor de lokale-muziekindex-uitbreidingen in [MusicRepository]
 * (Fase B: albumgroepering, genrefilter, "onlangs toegevoegd"). Test de
 * context-vrije companion-object-functies direct, geen MediaStore/Robolectric nodig.
 */
class MusicRepositoryAlbumGroupingTest {

    private fun track(
        id: Long,
        title: String,
        artist: String,
        album: String,
        albumArtist: String? = null,
        genre: String? = null,
        year: Int? = null,
        dateAddedSec: Long = 0L,
        durationMs: Long = 180_000L,
        albumArtUri: String? = null
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        contentUri = "content://media/external/audio/media/$id",
        albumArtUri = albumArtUri,
        genre = genre,
        year = year,
        albumArtist = albumArtist,
        dateAddedSec = dateAddedSec
    )

    @Test
    fun `groupIntoAlbums telt trackcount en som van duur per album correct`() {
        val tracks = listOf(
            track(1, "Song A", "Queen", "Greatest Hits", albumArtist = "Queen", durationMs = 200_000L, albumArtUri = "art://1"),
            track(2, "Song B", "Queen", "Greatest Hits", albumArtist = "Queen", durationMs = 300_000L),
            track(3, "Song C", "Coldplay", "Parachutes", albumArtist = "Coldplay", durationMs = 250_000L)
        )

        val albums = MusicRepository.groupIntoAlbums(tracks)

        assertEquals(2, albums.size)
        val greatestHits = albums.first { it.album == "Greatest Hits" }
        assertEquals(2, greatestHits.trackCount)
        assertEquals(500_000L, greatestHits.totalDurationMs)
        assertEquals("art://1", greatestHits.albumArtUri)
        assertEquals("Queen", greatestHits.albumArtist)

        val parachutes = albums.first { it.album == "Parachutes" }
        assertEquals(1, parachutes.trackCount)
        assertEquals(250_000L, parachutes.totalDurationMs)
    }

    @Test
    fun `groupIntoAlbums gebruikt de laagste jaarwaarde binnen een album als representatief jaar`() {
        val tracks = listOf(
            track(1, "Intro", "Artiest", "Album X", albumArtist = "Artiest", year = 2010),
            track(2, "Track 2", "Artiest", "Album X", albumArtist = "Artiest", year = 2012),
            track(3, "Track 3", "Artiest", "Album X", albumArtist = "Artiest", year = null)
        )

        val albums = MusicRepository.groupIntoAlbums(tracks)

        assertEquals(1, albums.size)
        assertEquals(2010, albums.first().year)
    }

    @Test
    fun `groupIntoAlbums valt terug op artist als albumArtist leeg of null is`() {
        val tracks = listOf(
            track(1, "Solo", "Adele", "25", albumArtist = null)
        )

        val albums = MusicRepository.groupIntoAlbums(tracks)

        assertEquals("Adele", albums.first().albumArtist)
    }

    @Test
    fun `groupIntoAlbums sorteert albums alfabetisch case-insensitive`() {
        val tracks = listOf(
            track(1, "T1", "A1", "zebra album"),
            track(2, "T2", "A2", "Alpha Album")
        )

        val albums = MusicRepository.groupIntoAlbums(tracks)

        assertEquals(listOf("Alpha Album", "zebra album"), albums.map { it.album })
    }

    @Test
    fun `filterByGenres met lege selectie geeft alle tracks terug ongewijzigd`() {
        val tracks = listOf(
            track(1, "A", "X", "Y", genre = "Rock"),
            track(2, "B", "X", "Y", genre = null)
        )

        val result = MusicRepository.filterByGenres(tracks, emptySet())

        assertEquals(2, result.size)
    }

    @Test
    fun `filterByGenres sluit tracks zonder genre uit bij een actief filter`() {
        val tracks = listOf(
            track(1, "A", "X", "Y", genre = "Rock"),
            track(2, "B", "X", "Y", genre = null),
            track(3, "C", "X", "Y", genre = "Jazz")
        )

        val result = MusicRepository.filterByGenres(tracks, setOf("rock"))

        assertEquals(1, result.size)
        assertEquals(1L, result.first().id)
    }

    @Test
    fun `filterByGenres is case-insensitive`() {
        val tracks = listOf(track(1, "A", "X", "Y", genre = "ROCK"))

        val result = MusicRepository.filterByGenres(tracks, setOf("rock"))

        assertEquals(1, result.size)
    }

    @Test
    fun `availableGenres geeft unieke alfabetisch gesorteerde genres zonder null`() {
        val tracks = listOf(
            track(1, "A", "X", "Y", genre = "Rock"),
            track(2, "B", "X", "Y", genre = "Jazz"),
            track(3, "C", "X", "Y", genre = "rock"),
            track(4, "D", "X", "Y", genre = null)
        )

        val genres = MusicRepository.availableGenres(tracks)

        assertEquals(listOf("Jazz", "Rock"), genres)
    }

    @Test
    fun `recentlyAdded geeft de nieuwste N tracks aflopend op dateAddedSec`() {
        val tracks = listOf(
            track(1, "Oud", "X", "Y", dateAddedSec = 100L),
            track(2, "Nieuw", "X", "Y", dateAddedSec = 300L),
            track(3, "Midden", "X", "Y", dateAddedSec = 200L)
        )

        val recent = MusicRepository.recentlyAdded(tracks, limit = 2)

        assertEquals(listOf(2L, 3L), recent.map { it.id })
    }

    @Test
    fun `recentlyAdded zet tracks zonder dateAddedSec (0L) altijd achteraan`() {
        val tracks = listOf(
            track(1, "Zonder datum", "X", "Y", dateAddedSec = 0L),
            track(2, "Met datum", "X", "Y", dateAddedSec = 500L)
        )

        val recent = MusicRepository.recentlyAdded(tracks, limit = 10)

        assertEquals(2L, recent.first().id)
        assertEquals(1L, recent.last().id)
    }

    @Test
    fun `AlbumSummary jaar is null als geen enkele track in het album een jaar heeft`() {
        val tracks = listOf(track(1, "A", "X", "Y", year = null))

        val albums = MusicRepository.groupIntoAlbums(tracks)

        assertNull(albums.first().year)
    }
}
