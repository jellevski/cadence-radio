package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.model.Playlist
import nl.jelle.radiomuziek.model.PlaylistSerializer
import nl.jelle.radiomuziek.util.M3uEntry
import nl.jelle.radiomuziek.util.M3uParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uParserTest {

    @Test
    fun `leest titel en duur uit EXTINF`() {
        val content = """
            #EXTM3U
            #EXTINF:215,Queen - Bohemian Rhapsody
            /muziek/Queen - Bohemian Rhapsody.mp3
            #EXTINF:180,Coldplay - Fix You
            content://media/external/audio/media/42
        """.trimIndent()

        val entries = M3uParser.parse(content)

        assertEquals(2, entries.size)
        assertEquals(215L, entries[0].durationSeconds)
        assertEquals("Queen - Bohemian Rhapsody", entries[0].title)
        assertEquals("/muziek/Queen - Bohemian Rhapsody.mp3", entries[0].location)
        assertEquals("content://media/external/audio/media/42", entries[1].location)
    }

    @Test
    fun `kaal m3u zonder EXTINF werkt ook`() {
        val entries = M3uParser.parse("/a/een.mp3\n/a/twee.mp3\n")
        assertEquals(2, entries.size)
        assertNull(entries[0].title)
        assertEquals("/a/een.mp3", entries[0].location)
    }

    @Test
    fun `negeert commentaar en windows-regeleinden`() {
        val entries = M3uParser.parse("#EXTM3U\r\n# een opmerking\r\n/a/een.mp3\r\n")
        assertEquals(1, entries.size)
        assertEquals("/a/een.mp3", entries[0].location)
    }

    @Test
    fun `schrijft een geldige m3u8 met -1 als duur onbekend is`() {
        val text = M3uParser.build(
            listOf(
                M3uEntry("/a/een.mp3", "Artiest - Een", 200),
                M3uEntry("content://x/2", "Twee", null)
            )
        )
        assertTrue(text.startsWith("#EXTM3U\n"))
        assertTrue(text.contains("#EXTINF:200,Artiest - Een\n/a/een.mp3"))
        assertTrue(text.contains("#EXTINF:-1,Twee\ncontent://x/2"))
    }

    @Test
    fun `rondgang parse-build blijft gelijk`() {
        val entries = listOf(M3uEntry("/a/een.mp3", "Een", 12), M3uEntry("/a/twee.mp3", null, null))
        val parsed = M3uParser.parse(M3uParser.build(entries))
        assertEquals(entries.size, parsed.size)
        assertEquals(entries[0].location, parsed[0].location)
        assertEquals(entries[0].title, parsed[0].title)
    }

    @Test
    fun `bestandsnaam uit pad en uit content-uri`() {
        assertEquals("Queen - Live.mp3", M3uParser.fileNameOf("/muziek/Queen - Live.mp3"))
        assertEquals(
            "Queen - Live.mp3",
            M3uParser.fileNameOf("content://media/external/audio/media/42/Queen%20-%20Live.mp3")
        )
        assertEquals("nummer.mp3", M3uParser.fileNameOf("file:///sdcard/Music/nummer.mp3?x=1"))
    }
}

class PlaylistSerializerTest {

    @Test
    fun `rondgang behoudt naam en nummers`() {
        val list = listOf(
            Playlist(id = "pl_1", name = "Rustig", trackIds = listOf(1L, 2L, 3L), createdAtMs = 5L),
            Playlist(id = "pl_2", name = "Werk", trackIds = emptyList(), createdAtMs = 9L)
        )
        val restored = PlaylistSerializer.deserialize(PlaylistSerializer.serialize(list))
        assertEquals(2, restored.size)
        assertEquals("Rustig", restored[0].name)
        assertEquals(listOf(1L, 2L, 3L), restored[0].trackIds)
        assertEquals(0, restored[1].trackCount)
    }

    @Test
    fun `lege of stukke json geeft lege lijst`() {
        assertEquals(0, PlaylistSerializer.deserialize(null).size)
        assertEquals(0, PlaylistSerializer.deserialize("").size)
        assertEquals(0, PlaylistSerializer.deserialize("{niet json").size)
    }
}
