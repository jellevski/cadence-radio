package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.model.RadioGroup
import nl.jelle.radiomuziek.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests voor Favorieten / Wishlist filter- en togglelogica (Fase 1).
 */
class FavoritesLogicTest {

    @Test
    fun testFavoriteToggleLogic() {
        var favorites = setOf("station_1", "station_2")

        // Verwijderen (toggle bestaand)
        favorites = if (favorites.contains("station_1")) favorites - "station_1" else favorites + "station_1"
        assertFalse("station_1 moet verwijderd zijn", favorites.contains("station_1"))
        assertEquals(setOf("station_2"), favorites)

        // Toevoegen (toggle nieuw)
        favorites = if (favorites.contains("station_3")) favorites - "station_3" else favorites + "station_3"
        assertTrue("station_3 moet toegevoegd zijn", favorites.contains("station_3"))
        assertEquals(setOf("station_2", "station_3"), favorites)
    }

    @Test
    fun testFilterStationsByFavorites() {
        val allStations = RadioCatalog.STATIONS
        assertTrue("Catalogus moet zenders bevatten", allStations.isNotEmpty())

        val favIds = setOf("npo-radio-2", "sky-radio", "radio-538")
        val favoriteStations = allStations.filter { it.id in favIds }

        assertEquals(3, favoriteStations.size)
        val resultIds = favoriteStations.map { it.id }.toSet()
        assertEquals(favIds, resultIds)
    }

    @Test
    fun testFilterTracksByFavorites() {
        val tracks = listOf(
            Track(1L, "Song A", "Artist 1", "Album 1", 180000L, "content://1", null),
            Track(2L, "Song B", "Artist 2", "Album 2", 200000L, "content://2", null),
            Track(3L, "Song C", "Artist 3", "Album 3", 220000L, "content://3", null)
        )

        val favTrackIds = setOf("1", "3")
        val favoriteTracks = tracks.filter { it.id.toString() in favTrackIds }

        assertEquals(2, favoriteTracks.size)
        assertEquals("Song A", favoriteTracks[0].title)
        assertEquals("Song C", favoriteTracks[1].title)
    }

    @Test
    fun testSearchWithinFavorites() {
        val favIds = setOf("npo-radio-1-nos", "npo-radio-2", "sky-radio")
        val favoriteStations = RadioCatalog.STATIONS.filter { it.id in favIds }

        val query = "sky"
        val searched = favoriteStations.filter {
            it.name.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true)
        }

        assertEquals(1, searched.size)
        assertEquals("sky-radio", searched.first().id)
    }
}
