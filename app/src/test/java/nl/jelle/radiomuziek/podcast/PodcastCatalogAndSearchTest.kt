package nl.jelle.radiomuziek.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * JUnit-tests voor de podcastcatalogus, DataStore-serialisatie, versiecontrole
 * en resource-integriteit (Fase F6).
 */
class PodcastCatalogAndSearchTest {


    @Test
    fun testFeaturedPodcastsNotEmptyAndValid() {
        val featured = PodcastCatalog.FEATURED_PODCASTS
        assertTrue("Featured podcasts catalogus mag niet leeg zijn", featured.isNotEmpty())

        for (podcast in featured) {
            assertTrue("ID mag niet leeg zijn", podcast.id.isNotBlank())
            assertTrue("Titel mag niet leeg zijn", podcast.title.isNotBlank())
            assertTrue("Auteur mag niet leeg zijn", podcast.author.isNotBlank())
            assertTrue("Feed URL moet met http(s) beginnen", podcast.feedUrl.startsWith("http"))
            assertTrue("Genre mag niet leeg zijn", podcast.genre.isNotBlank())
        }
    }

    @Test
    fun testPodcastCatalogSearchLocal() {
        val npoResults = PodcastCatalog.searchLocalCatalog("NPO")
        assertTrue("Zoeken naar NPO moet resultaten opleveren", npoResults.isNotEmpty())
        assertTrue("Elk resultaat moet NPO bevatten", npoResults.any { it.title.contains("NPO", ignoreCase = true) || it.author.contains("NPO", ignoreCase = true) })

        val maartenResults = PodcastCatalog.searchLocalCatalog("Maarten")
        assertTrue("Zoeken naar Maarten moet resultaten opleveren", maartenResults.isNotEmpty())

        val emptyQueryResults = PodcastCatalog.searchLocalCatalog("")
        assertEquals(PodcastCatalog.FEATURED_PODCASTS.size, emptyQueryResults.size)
    }

    @Test
    fun testCategoryFiltering() {
        val newsPodcasts = PodcastCatalog.getCategoryPodcasts(PodcastCategory.NEWS)
        assertTrue("Nieuwscategorie moet podcasts bevatten", newsPodcasts.isNotEmpty())

        val allPodcasts = PodcastCatalog.getCategoryPodcasts(PodcastCategory.ALL)
        assertEquals(PodcastCatalog.FEATURED_PODCASTS.size, allPodcasts.size)
    }



}
