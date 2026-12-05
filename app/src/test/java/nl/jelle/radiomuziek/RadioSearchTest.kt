package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.data.MusicRepository
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.model.RadioGroup
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.model.Track
import nl.jelle.radiomuziek.util.SearchUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM Unit tests voor diakriet-tolerante, case-insensitive zoekopdrachten
 * en multi-genre filtering conform eis B en C (Audials: GlobalSearchControl).
 */
class RadioSearchTest {

    @Test
    fun testDiacriticToleranceAndCaseInsensitivity() {
        assertEquals("cafe", SearchUtils.normalize("Café"))
        assertEquals("verruckte", SearchUtils.normalize("Verrückte"))
        assertEquals("bjork", SearchUtils.normalize("Björk"))
        assertEquals("creme brulee", SearchUtils.normalize("Crème Brûlée"))
        assertEquals("een", SearchUtils.normalize("één"))

        assertTrue(SearchUtils.matches("Café del Mar", "cafe"))
        assertTrue(SearchUtils.matches("Radio 538 Verrückte Stunde", "verruckte"))
        assertTrue(SearchUtils.matches("Björk - Debut", "bjork"))
        assertTrue(SearchUtils.matches("NPO Radio 2 - Er is maar één NPO Radio 2", "een"))
        assertTrue(SearchUtils.matches("SLAM! Mixmarathon", "slam"))
    }

    @Test
    fun testRadioCatalogSearchByNameDescriptionAndCountry() {
        // Zoeken op zendernaam met diakrieten
        val verruckteResults = RadioCatalog.search("verruckte", null)
        assertTrue("Zoeken op 'verruckte' moet Radio 538 Verrückte Stunde vinden", verruckteResults.any { it.name.contains("Verrückte") })

        // Zoeken op land / grouplabel
        val nlResults = RadioCatalog.search("Nederland", null)
        assertTrue("Zoeken op land moet Nederlandse zenders vinden", nlResults.isNotEmpty())
        assertTrue(nlResults.all { it.group == RadioGroup.NL })

        // Zoeken op genre via vrije zoekbalk
        val danceResults = RadioCatalog.search("dance", null)
        assertTrue("Zoeken op 'dance' moet dancezenders opleveren", danceResults.isNotEmpty())
    }

    @Test
    fun testMultiGenreFiltering() {
        // Multi-selectie: zenders die pop OF rock hebben
        val popRockResults = RadioCatalog.search(
            query = "",
            group = null,
            selectedGenres = setOf("pop", "rock")
        )

        assertTrue("Multi-genre filter moet resultaten opleveren", popRockResults.isNotEmpty())
        for (station in popRockResults) {
            val hasMatchingGenre = station.genres.any {
                it.equals("pop", ignoreCase = true) || it.equals("rock", ignoreCase = true)
            }
            assertTrue("Zender '${station.name}' moet pop of rock bevatten", hasMatchingGenre)
        }
    }

    @Test
    fun testMusicFilteringDiacriticTolerant() {
        val tracks = listOf(
            Track(1L, "Café del Mar", "Energy 52", "Café Classics", 300000L, "content://1", null),
            Track(2L, "Joga", "Björk", "Homogenic", 305000L, "content://2", null),
            Track(3L, "Für Elise", "Ludwig van Beethoven", "Klassiek", 180000L, "content://3", null),
            Track(4L, "Gewoon Een Nummer", "Test Artiest", "Test Album", 200000L, "content://4", null)
        )

        // Mock contextloze repo filterTracks test (filterTracks heeft geen context nodig)
        val dummyRepo = object {
            fun filter(list: List<Track>, q: String): List<Track> {
                val trimmed = q.trim()
                if (trimmed.isEmpty()) return list
                return list.filter {
                    SearchUtils.matches(it.title, trimmed) ||
                        SearchUtils.matches(it.artist, trimmed) ||
                        SearchUtils.matches(it.album, trimmed)
                }
            }
        }

        val resCafe = dummyRepo.filter(tracks, "cafe")
        assertEquals(1, resCafe.size)
        assertEquals("Café del Mar", resCafe[0].title)

        val resBjork = dummyRepo.filter(tracks, "bjork")
        assertEquals(1, resBjork.size)
        assertEquals("Björk", resBjork[0].artist)

        val resFur = dummyRepo.filter(tracks, "fur")
        assertEquals(1, resFur.size)
        assertEquals("Für Elise", resFur[0].title)

        val resNone = dummyRepo.filter(tracks, "onbestaandzoekwoord")
        assertTrue(resNone.isEmpty())
    }
}
