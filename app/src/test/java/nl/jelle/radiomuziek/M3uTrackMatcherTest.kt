package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.model.Track
import nl.jelle.radiomuziek.util.M3uEntry
import nl.jelle.radiomuziek.util.M3uParser
import nl.jelle.radiomuziek.util.M3uTrackMatcher
import org.junit.Assert.assertEquals
import org.junit.Test

class M3uTrackMatcherTest {
    private fun track(id: Long = 42, title: String = "Live", artist: String = "Queen", file: String? = "Queen - Live.mp3") =
        Track(id, title, artist, "Album", 215_000, "content://media/external/audio/media/$id", null, displayName = file)

    @Test fun ordinaryExternalPlaylistMatchesRealMediaStoreDisplayName() {
        val entries = M3uParser.parse("#EXTM3U\n#EXTINF:215,Queen - Live\n/sdcard/Music/Queen - Live.mp3\n")
        assertEquals(listOf(42L), M3uTrackMatcher.match(entries, listOf(track())))
    }

    @Test fun relativeAndWindowsPathsUseDisplayName() {
        val tracks = listOf(track())
        for (path in listOf("Music/Queen - Live.mp3", "Queen - Live.mp3", "C:\\Music\\Queen - Live.mp3")) {
            assertEquals(path, listOf(42L), M3uTrackMatcher.match(listOf(M3uEntry(path)), tracks))
        }
    }

    @Test fun exactContentUriWinsOverConflictingExtinf() {
        val tracks = listOf(track(), track(43, "Other", "Artist", "Other.mp3"))
        assertEquals(listOf(42L), M3uTrackMatcher.match(listOf(M3uEntry(tracks[0].contentUri, "Artist - Other")), tracks))
    }

    @Test fun fileUrisDecodePercentEscapesButKeepLiteralPlus() {
        val plus = track(file = "Queen + Live.mp3")
        for (path in listOf("file:///Music/Queen%20+%20Live.mp3", "Queen + Live.mp3")) {
            assertEquals(path, listOf(42L), M3uTrackMatcher.match(listOf(M3uEntry(path)), listOf(plus)))
        }
    }

    @Test fun artistTitleExtinfMatchesWhenFileNameChanged() {
        assertEquals(listOf(42L), M3uTrackMatcher.match(listOf(M3uEntry("renamed.mp3", "Queen - Live")), listOf(track())))
    }

    @Test fun ambiguousFileNameNeverPicksAnArbitraryTrack() {
        val tracks = listOf(track(file = "Live.mp3"), track(43, artist = "Other", file = "Live.mp3"))
        assertEquals(emptyList<Long>(), M3uTrackMatcher.match(listOf(M3uEntry("Live.mp3")), tracks))
        assertEquals(listOf(42L), M3uTrackMatcher.match(listOf(M3uEntry("Live.mp3", "Queen - Live")), tracks))
    }

    @Test fun ambiguousTitleNeverPicksAnArbitraryTrack() {
        val tracks = listOf(track(), track(43, artist = "Other", file = "Other.mp3"))
        assertEquals(emptyList<Long>(), M3uTrackMatcher.match(listOf(M3uEntry("missing.mp3", "Live")), tracks))
    }

    @Test fun exportImportRoundTripPreservesOrderAndDeduplicates() {
        val tracks = listOf(track(), track(43, "Second", "Other", "Second.mp3"))
        val exported = M3uParser.build(listOf(tracks[1], tracks[0], tracks[1]).map { M3uEntry(it.contentUri, "${it.artist} - ${it.title}") })
        assertEquals(listOf(43L, 42L), M3uTrackMatcher.match(M3uParser.parse(exported), tracks))
    }

    @Test fun ambiguousArtistTitleDoesNotFallBackToAnUnrelatedBareTitle() {
        val tracks = listOf(
            track(42, file = "Live.mp3"),
            track(43, file = "Live.mp3"),
            track(44, "Queen - Live", "Other", "Live.mp3")
        )
        for (location in listOf("Music/Live.mp3", "Missing.mp3")) {
            assertEquals(location, emptyList<Long>(),
                M3uTrackMatcher.match(listOf(M3uEntry(location, "Queen - Live")), tracks))
        }
    }

    @Test fun emptyLibraryAndUnmatchedEntriesStayEmpty() {
        assertEquals(emptyList<Long>(), M3uTrackMatcher.match(listOf(M3uEntry("a.mp3")), emptyList()))
        assertEquals(emptyList<Long>(), M3uTrackMatcher.match(listOf(M3uEntry("missing.mp3")), listOf(track())))
    }
}
