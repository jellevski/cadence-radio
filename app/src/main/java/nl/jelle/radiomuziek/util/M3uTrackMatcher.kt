package nl.jelle.radiomuziek.util

import nl.jelle.radiomuziek.model.Track
import java.util.Locale

/** Matches library metadata, not numeric MediaStore URI tails. Ambiguity is never guessed. */
object M3uTrackMatcher {
    fun match(entries: List<M3uEntry>, tracks: List<Track>): List<Long> {
        val library = tracks.distinctBy { it.id }
        val byUri = library.associateBy { it.contentUri }
        val byFileName = library.filter { !it.displayName.isNullOrBlank() }
            .groupBy { key(it.displayName.orEmpty()) }
        val byTitle = library.groupBy { key(it.title) }
        val byArtistTitle = library.groupBy { key("${it.artist} - ${it.title}") }

        fun matchTitle(candidates: List<Track>, title: String?): Track? {
            if (title.isNullOrBlank()) return null
            val normalized = key(title)
            val artistMatches = candidates.filter { key("${it.artist} - ${it.title}") == normalized }
            return if (artistMatches.isNotEmpty()) artistMatches.singleOrNull()
                else candidates.filter { key(it.title) == normalized }.singleOrNull()
        }

        return entries.mapNotNull { entry ->
            val exact = byUri[entry.location]
            if (exact != null) return@mapNotNull exact.id
            val candidates = byFileName[key(M3uParser.fileNameOf(entry.location))]
            if (candidates != null) {
                // A title can disambiguate equal filenames, but never select an unrelated track.
                return@mapNotNull (candidates.singleOrNull() ?: matchTitle(candidates, entry.title))?.id
            }
            val title = entry.title?.let(::key) ?: return@mapNotNull null
            val artistMatches = byArtistTitle[title]
            (if (artistMatches != null) artistMatches.singleOrNull() else byTitle[title]?.singleOrNull())?.id
        }.distinct()
    }

    private fun key(value: String): String = value.trim().lowercase(Locale.ROOT)
}
