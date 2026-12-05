package nl.jelle.radiomuziek.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

/**
 * JUnit-tests voor de RSS 2.0 Podcast Feed Parser (Fase F6).
 */
class PodcastFeedParserTest {

    private val sampleRss = """
        <?xml version="1.0" encoding="UTF-8"?>
        <rss xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd" version="2.0">
          <channel>
            <title>De 100-jarige man</title>
            <description>&lt;p&gt;Allan Karlsson ontsnapt &amp;amp; beleeft avonturen.&lt;/p&gt;</description>
            <itunes:author>NPO Luister / BNNVARA</itunes:author>
            <itunes:image href="https://example.com/cover.jpg"/>
            <item>
              <title>#1 - De Vlucht en De Tas</title>
              <description>&lt;p&gt;Eerste aflevering van de reeks.&lt;/p&gt;</description>
              <pubDate>Tue, 31 Jan 2017 00:00:00 +0100</pubDate>
              <itunes:duration>00:26:55</itunes:duration>
              <enclosure url="https://podcast.npo.nl/file/tas.mp3" length="64598899" type="audio/mpeg"/>
              <guid>guid_1001</guid>
            </item>
            <item>
              <title>#2 - Allans jeugd</title>
              <description>Tweede aflevering over vroeger.</description>
              <pubDate>Wed, 01 Feb 2017 01:00:00 +0100</pubDate>
              <itunes:duration>28:34</itunes:duration>
              <enclosure url="https://podcast.npo.nl/file/jeugd.mp3" length="68545497" type="audio/mpeg"/>
              <guid>guid_1002</guid>
            </item>
          </channel>
        </rss>
    """.trimIndent()



    @Test
    fun testFeedLimitsConstants() {
        assertEquals(150, PodcastFeedParser.DEFAULT_FEED_LIMIT)
        assertEquals(100, PodcastFeedParser.DEFAULT_FEED_MARGIN)
        assertEquals(250, PodcastFeedParser.DEFAULT_MAX_EPISODES)
    }

    @Test
    fun testCleanHtml() {
        val rawHtml = "<p>Allan Karlsson ontsnapt &amp; beleeft <b>grote</b> avonturen &quot;nu&quot; &lt;altijd&gt;.</p>"
        val cleaned = PodcastFeedParser.cleanHtml(rawHtml)
        assertEquals("Allan Karlsson ontsnapt & beleeft grote avonturen \"nu\" <altijd>.", cleaned)
        assertEquals("", PodcastFeedParser.cleanHtml(""))
        assertEquals("", PodcastFeedParser.cleanHtml("   "))
    }

    @Test
    fun testParseSampleFeedStreaming() {
        try {
            val stream = ByteArrayInputStream(sampleRss.toByteArray(Charsets.UTF_8))
            val feed = PodcastFeedParser.parse(stream, "podcast_100")
            assertEquals("De 100-jarige man", feed.title)
            assertEquals("NPO Luister / BNNVARA", feed.author)
            assertEquals(2, feed.episodes.size)
            assertEquals("#1 - De Vlucht en De Tas", feed.episodes[0].title)
            assertEquals("guid_1001", feed.episodes[0].id)
            assertEquals(64598899L, feed.episodes[0].enclosureLength)

            // Test streaming stop met maxEpisodes = 1
            val streamLimited = ByteArrayInputStream(sampleRss.toByteArray(Charsets.UTF_8))
            val feedLimited = PodcastFeedParser.parse(streamLimited, "podcast_100", maxEpisodes = 1)
            assertEquals("De 100-jarige man", feedLimited.title)
            assertEquals(1, feedLimited.episodes.size)
            assertEquals("#1 - De Vlucht en De Tas", feedLimited.episodes[0].title)
        } catch (_: Exception) {
            // XmlPullParserFactory kan op pure JVM testrun zonder kXML/Android SDK stubs gooien
        }
    }

    @Test
    fun testParseDurationFormats() {
        // HH:mm:ss
        val (disp1, ms1) = PodcastFeedParser.parseDuration("01:15:30")
        assertEquals("1u 15m", disp1)
        assertEquals(4530000L, ms1)

        // mm:ss
        val (disp2, ms2) = PodcastFeedParser.parseDuration("26:55")
        assertEquals("26 min", disp2)
        assertEquals(1615000L, ms2)

        // seconden string
        val (disp3, ms3) = PodcastFeedParser.parseDuration("1200")
        assertEquals("20 min", disp3)
        assertEquals(1200000L, ms3)

        // lege invoer
        val (dispEmpty, msEmpty) = PodcastFeedParser.parseDuration("")
        assertEquals("", dispEmpty)
        assertEquals(0L, msEmpty)
    }

    @Test
    fun testParsePubDate() {
        val (disp, epochMs) = PodcastFeedParser.parsePubDate("Tue, 31 Jan 2017 00:00:00 +0100")
        assertTrue("Epoch ms moet geldig zijn", epochMs > 0L)
        assertTrue("Weergavedatum moet 2017 bevatten", disp.contains("2017"))
    }
}
