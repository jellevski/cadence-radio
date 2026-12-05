package nl.jelle.radiomuziek.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JUnit-tests voor de podcast datamodellen, enums en categorieën (Fase F6).
 */
class PodcastModelsTest {

    @Test
    fun testPodcastCategoriesIntegrity() {
        val categories = PodcastCategory.entries
        assertEquals("Er moeten 8 podcastcategorieën zijn", 8, categories.size)

        for (cat in categories) {
            assertTrue("labelResId moet geldig zijn voor $cat", cat.labelResId != 0)
            assertTrue("searchTerms mag niet leeg zijn voor $cat", cat.searchTerms.isNotEmpty())
        }
    }

    @Test
    fun testPodcastDownloadStatusEnum() {
        val statuses = PodcastDownloadStatus.entries
        assertEquals(5, statuses.size)
        assertTrue(statuses.contains(PodcastDownloadStatus.NOT_DOWNLOADED))
        assertTrue(statuses.contains(PodcastDownloadStatus.QUEUED))
        assertTrue(statuses.contains(PodcastDownloadStatus.DOWNLOADING))
        assertTrue(statuses.contains(PodcastDownloadStatus.DOWNLOADED))
        assertTrue(statuses.contains(PodcastDownloadStatus.ERROR))
    }

    @Test
    fun testPodcastCreation() {
        val podcast = Podcast(
            id = "test_123",
            title = "Test Podcast",
            author = "Test Omroep",
            description = "Beschrijving van test podcast",
            feedUrl = "https://example.com/feed.xml",
            artworkUrl = "https://example.com/art.jpg",
            genre = "Nieuws",
            episodeCount = 42
        )

        assertEquals("test_123", podcast.id)
        assertEquals("Test Podcast", podcast.title)
        assertEquals("Test Omroep", podcast.author)
        assertEquals("https://example.com/feed.xml", podcast.feedUrl)
        assertEquals(42, podcast.episodeCount)
    }

    @Test
    fun testPodcastEpisodeCreation() {
        val episode = PodcastEpisode(
            id = "ep_1",
            podcastId = "test_123",
            podcastTitle = "Test Podcast",
            title = "Aflevering 1",
            description = "Eerste aflevering",
            pubDate = "31 jan 2017",
            pubDateEpochMs = 1485817200000L,
            duration = "26 min",
            durationMs = 1615000L,
            audioUrl = "https://example.com/audio.mp3",
            enclosureLength = 50000000L,
            artworkUrl = "https://example.com/ep.jpg",
            localUri = null,
            downloadStatus = PodcastDownloadStatus.NOT_DOWNLOADED
        )

        assertEquals("ep_1", episode.id)
        assertEquals("test_123", episode.podcastId)
        assertEquals("Aflevering 1", episode.title)
        assertEquals("https://example.com/audio.mp3", episode.audioUrl)
        assertEquals(PodcastDownloadStatus.NOT_DOWNLOADED, episode.downloadStatus)
    }

    @Test
    fun testDownloadProgressState() {
        val progress = PodcastDownloadProgress(
            episodeId = "ep_1",
            podcastId = "test_123",
            status = PodcastDownloadStatus.DOWNLOADING,
            progressPercent = 45,
            bytesDownloaded = 45000L,
            totalBytes = 100000L
        )

        assertEquals(45, progress.progressPercent)
        assertEquals(PodcastDownloadStatus.DOWNLOADING, progress.status)
        assertEquals(45000L, progress.bytesDownloaded)
    }

    @Test
    fun testEnrichWithDownloadsMapping() {
        val ep1 = PodcastEpisode(
            id = "ep_1",
            podcastId = "pod_1",
            podcastTitle = "Podcast 1",
            title = "Aflevering 1",
            description = "Desc 1",
            pubDate = "1 jan 2026",
            audioUrl = "https://example.com/1.mp3"
        )
        val ep2 = PodcastEpisode(
            id = "ep_2",
            podcastId = "pod_1",
            podcastTitle = "Podcast 1",
            title = "Aflevering 2",
            description = "Desc 2",
            pubDate = "2 jan 2026",
            audioUrl = "https://example.com/2.mp3"
        )
        val downloadedMap = mapOf(
            "ep_2" to ep2.copy(
                downloadStatus = PodcastDownloadStatus.DOWNLOADED,
                localUri = "file:///data/user/0/podcasts/ep_2.mp3"
            )
        )

        // Verrijk de lijst in het geheugen via de map (zoals PodcastRepository doet)
        val enriched = listOf(ep1, ep2).map { ep ->
            val dl = downloadedMap[ep.id]
            if (dl != null && !dl.localUri.isNullOrBlank()) {
                ep.copy(downloadStatus = PodcastDownloadStatus.DOWNLOADED, localUri = dl.localUri)
            } else {
                ep
            }
        }

        assertEquals(2, enriched.size)
        assertEquals(PodcastDownloadStatus.NOT_DOWNLOADED, enriched[0].downloadStatus)
        assertEquals(null, enriched[0].localUri)
        assertEquals(PodcastDownloadStatus.DOWNLOADED, enriched[1].downloadStatus)
        assertEquals("file:///data/user/0/podcasts/ep_2.mp3", enriched[1].localUri)
    }
}
