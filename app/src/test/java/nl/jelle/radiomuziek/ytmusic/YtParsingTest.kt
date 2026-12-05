package nl.jelle.radiomuziek.ytmusic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * JVM-unittests voor het parsen van InnerTube zoek- en playerresponses.
 * Gebruikt de echte JSON-fixtures search_coldplay.json en player_ios.json.
 */
class YtParsingTest {

    @Test
    fun testParseSearchResponseColdplay() {
        val resource = javaClass.classLoader!!.getResource("ytmusic/search_coldplay.json")
        assertNotNull("search_coldplay.json fixture ontbreekt op classpath", resource)
        val json = resource!!.readText()

        val results = YtInnerTubeClient.parseSearchResponse(json)

        // 1. 3 resultaten
        assertEquals(3, results.size)

        // 2. eerste titel "Viva La Vida" en videoId "ALsvdSA9tOU"
        assertEquals("Viva La Vida", results[0].title)
        assertEquals("ALsvdSA9tOU", results[0].videoId)

        // 3. artists bevat "Coldplay", durationMs == 243000
        assertTrue("artists moet 'Coldplay' bevatten", results[0].artists.contains("Coldplay"))
        assertEquals(243000L, results[0].durationMs)

        // 4. alle drie hebben een niet-lege thumbnailUrl die met "https://" begint
        for (track in results) {
            assertTrue(
                "thumbnailUrl van ${track.title} moet beginnen met https://",
                track.thumbnailUrl.isNotBlank() && track.thumbnailUrl.startsWith("https://")
            )
        }
    }

    @Test
    fun testParsePlayerResponseIos() {
        val resource = javaClass.classLoader!!.getResource("ytmusic/player_ios.json")
        assertNotNull("player_ios.json fixture ontbreekt op classpath", resource)
        val json = resource!!.readText()

        val stream = YtInnerTubeClient.parsePlayerResponse(json)

        // 1. mimeType begint met "audio/mp4"
        assertTrue(
            "mimeType moet beginnen met audio/mp4, maar was: ${stream.mimeType}",
            stream.mimeType.startsWith("audio/mp4")
        )

        // 2. itag-keuze is 140 (bitrate 131152)
        assertEquals(131152, stream.bitrate)

        // 3. url niet leeg
        assertTrue("url mag niet leeg zijn", stream.url.isNotBlank())

        // Extra controle op contentLength
        assertEquals(3924588L, stream.contentLength)
    }

    @Test
    fun testSearchResponseAdditionalTracks() {
        val resource = javaClass.classLoader!!.getResource("ytmusic/search_coldplay.json")
        val json = resource!!.readText()
        val results = YtInnerTubeClient.parseSearchResponse(json)

        // Tweede track (Walkman Hits)
        val track2 = results[1]
        assertEquals("Viva La Vida (Cover)", track2.title)
        assertEquals("BXtXsDC0GDI", track2.videoId)
        assertEquals("Walkman Hits", track2.artists)
        assertEquals("Viva La Vida (Cover)", track2.album)
        assertEquals(254000L, track2.durationMs)
        assertTrue(track2.thumbnailUrl.startsWith("https://"))

        // Derde track (Nate Fifield)
        val track3 = results[2]
        assertEquals("Viva La Vida (Jeté 2)", track3.title)
        assertEquals("_EDKDwdzZhY", track3.videoId)
        assertEquals("Nate Fifield", track3.artists)
        assertEquals("Pop Hits for Ballet Class, Vol. 2", track3.album)
        assertEquals(68000L, track3.durationMs)
        assertTrue(track3.thumbnailUrl.startsWith("https://"))
    }

    @Test
    fun testVideoIdFromUri() {
        assertEquals("ALsvdSA9tOU", YtInnerTubeClient.videoIdFromUri("ytmusic://audio/ALsvdSA9tOU"))
        assertEquals(null, YtInnerTubeClient.videoIdFromUri("https://music.youtube.com/watch?v=123"))
        assertEquals(null, YtInnerTubeClient.videoIdFromUri("ytmusic://audio/"))
        assertEquals(null, YtInnerTubeClient.videoIdFromUri(""))
    }

    @Test
    fun testDurationParsing() {
        assertEquals(243000L, YtResponseParser.parseDurationMs("4:03"))
        assertEquals(68000L, YtResponseParser.parseDurationMs("1:08"))
        assertEquals(254000L, YtResponseParser.parseDurationMs("4:14"))
        assertEquals(3661000L, YtResponseParser.parseDurationMs("1:01:01"))
        assertEquals(0L, YtResponseParser.parseDurationMs("ongeldig"))
        assertEquals(0L, YtResponseParser.parseDurationMs(null))
        assertEquals(0L, YtResponseParser.parseDurationMs(""))
    }

    @Test
    fun testPlayerResponseUnplayableThrowsException() {
        val errorJson = """
            {
                "playabilityStatus": {
                    "status": "UNPLAYABLE",
                    "reason": "Deze video is niet beschikbaar in jouw regio."
                }
            }
        """.trimIndent()

        try {
            YtInnerTubeClient.parsePlayerResponse(errorJson)
            fail("Moet YtMusicException gooien bij UNPLAYABLE status")
        } catch (e: YtMusicException) {
            assertTrue(e.message!!.contains("YouTube Music weigert dit nummer"))
            assertTrue(e.message!!.contains("Deze video is niet beschikbaar in jouw regio."))
        }
    }
}
