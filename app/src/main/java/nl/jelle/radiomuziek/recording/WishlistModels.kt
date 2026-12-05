package nl.jelle.radiomuziek.recording

import nl.jelle.radiomuziek.util.SearchUtils
import java.util.UUID

/**
 * Model voor een item op de wishlist (gewenste artiest en/of nummer).
 */
data class WishlistItem(
    val id: String = UUID.randomUUID().toString(),
    val artist: String = "",
    val title: String = "",
    val enabled: Boolean = true,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val matchCount: Int = 0,
    val lastMatchedEpochMs: Long? = null
) {
    /**
     * Controleert of dit wishlist-item overeenkomt met de opgegeven stream-metadata.
     * Ondersteunt diverse formaten (losse artiest/titel of gecombineerde titel zoals "Artiest - Nummer").
     * Werkt hoofdletterongevoelig en diakriet-tolerant via [SearchUtils].
     */
    fun matches(streamTitle: String?, streamArtist: String?): Boolean {
        if (!enabled) return false
        val cleanArtist = artist.trim()
        val cleanTitle = title.trim()
        if (cleanArtist.isEmpty() && cleanTitle.isEmpty()) return false

        val sTitle = streamTitle?.trim().orEmpty()
        val sArtist = streamArtist?.trim().orEmpty()
        if (sTitle.isEmpty() && sArtist.isEmpty()) return false

        // 1. Zowel artiest als titel opgegeven in wishlist
        return if (cleanArtist.isNotEmpty() && cleanTitle.isNotEmpty()) {
            val artistMatches = SearchUtils.matches(sArtist, cleanArtist) || SearchUtils.matches(sTitle, cleanArtist)
            val titleMatches = SearchUtils.matches(sTitle, cleanTitle)
            artistMatches && titleMatches
        }
        // 2. Alleen artiest opgegeven (neem elk nummer van deze artiest op)
        else if (cleanArtist.isNotEmpty()) {
            SearchUtils.matches(sArtist, cleanArtist) || SearchUtils.matches(sTitle, cleanArtist)
        }
        // 3. Alleen titel opgegeven (neem dit nummer op ongeacht de uitvoerende artiest)
        else {
            SearchUtils.matches(sTitle, cleanTitle) || SearchUtils.matches(sArtist, cleanTitle)
        }
    }
}

/**
 * Model voor een opgenomen wishlist-segment (audiobestand).
 */
data class RecordedWishlistFile(
    val id: String = UUID.randomUUID().toString(),
    val wishlistItemId: String? = null,
    val artist: String,
    val title: String,
    val stationName: String,
    val stationId: String? = null,
    val filePath: String,
    val uriString: String,
    val dateEpochMs: Long = System.currentTimeMillis(),
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L
) {
    fun toRecordedFile(): RecordedFile {
        return RecordedFile(
            id = id,
            title = "$artist - $title",
            stationName = stationName,
            filePath = filePath,
            uriString = uriString,
            dateEpochMs = dateEpochMs,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            isWishlist = true,
            wishlistArtist = artist,
            wishlistTitle = title
        )
    }
}

/**
 * Status van een eventueel actieve wishlist auto-opname.
 */
data class WishlistRecordingState(
    val isRecording: Boolean = false,
    val wishlistItem: WishlistItem? = null,
    val stationId: String? = null,
    val stationName: String = "",
    val artist: String = "",
    val title: String = "",
    val startEpochMs: Long = 0L,
    val durationMs: Long = 0L,
    val bytesRecorded: Long = 0L,
    val filePath: String? = null,
    val errorMessage: String? = null
)
