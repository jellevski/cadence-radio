package nl.jelle.radiomuziek.model

import nl.jelle.radiomuziek.R

/**
 * Type afspeelmedium.
 */
enum class MediaType {
    RADIO,
    TRACK,
    PODCAST,
    YOUTUBE
}

/**
 * Zendergroep / categorie voor radiozenders.
 */
enum class RadioGroup {
    NL,
    GB,
    US,
    XMAS
}

/**
 * Voorkeur voor bitrate van radiostromen.
 */
enum class BitratePreference(val id: String, val titleResId: Int) {
    AUTO("auto", R.string.bitrate_pref_auto_title),
    LOW("low", R.string.bitrate_pref_low_title),
    MEDIUM("medium", R.string.bitrate_pref_medium_title),
    HIGH("high", R.string.bitrate_pref_high_title);

    companion object {
        fun fromId(id: String?): BitratePreference = when (id?.lowercase()) {
            "low" -> LOW
            "medium" -> MEDIUM
            "high" -> HIGH
            else -> AUTO
        }
    }
}

/**
 * Variant van een radiostroom (bijv. alternatieve bitrate of codec).
 */
data class StreamVariant(
    val url: String,
    val bitrate: Int = 0,
    val codec: String = "",
    val description: String = ""
)

/**
 * Model voor een vooraf geconfigureerde internetradiozender.
 */
data class RadioStation(
    val id: String,
    val name: String,
    val url: String,
    val description: String,
    val group: RadioGroup,
    val bitrate: Int = 0,
    val codec: String = "",
    val genres: List<String> = emptyList(),
    val variants: List<StreamVariant> = emptyList()
) {
    constructor(
        id: String,
        name: String,
        description: String = "",
        streamUrl: String,
        group: RadioGroup = RadioGroup.NL,
        genres: List<String> = emptyList(),
        bitrate: Int = 0,
        codec: String = "",
        variants: List<StreamVariant> = emptyList()
    ) : this(
        id = id,
        name = name,
        url = streamUrl,
        description = description,
        group = group,
        bitrate = bitrate,
        codec = codec,
        genres = genres,
        variants = variants
    )

    /**
     * Alias voor streamUrl conform ShareUtils en audioservices.
     */
    val streamUrl: String
        get() = url

    /**
     * Geeft aan of dit een door de gebruiker toegevoegde zender is.
     * Eigen zenders hebben een stabiel ID dat begint met "user:".
     */
    val isCustom: Boolean
        get() = id.startsWith("user:")

    /**
     * Alias voor genres conform het radio-browser.info tags-concept.
     */
    val tags: List<String>
        get() = genres

    /**
     * Weergave van genres (of omschrijving als genres leeg zijn) voor compatibiliteit en compacte weergave.
     */
    val genre: String
        get() = if (genres.isNotEmpty()) genres.joinToString(", ") else description
}

/**
 * Model voor een lokaal muziekbestand gevonden via MediaStore.
 */
data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val contentUri: String,
    val albumArtUri: String?,
    val genre: String? = null,
    val year: Int? = null,
    val albumArtist: String? = null,
    val dateAddedSec: Long = 0L,
    val displayName: String? = null
)

/**
 * Samenvatting van een album, afgeleid van gegroepeerde [Track]s voor de
 * albumweergave in [nl.jelle.radiomuziek.ui.screens.MusicScreen] (weergavemodus
 * Albums). Geen eigen MediaStore-entiteit — puur gegroepeerd uit de tracklijst.
 */
data class AlbumSummary(
    val album: String,
    val albumArtist: String,
    val trackCount: Int,
    val totalDurationMs: Long,
    val albumArtUri: String?,
    val year: Int?
)

/**
 * Persistent model voor het laatst gespeelde item dat hervat kan worden.
 */
data class PlaybackItem(
    val mediaType: MediaType,
    val id: String,
    val title: String,
    val uri: String,
    val positionMs: Long = 0L,
    val subtitle: String = "",
    val durationMs: Long = 0L
)

/**
 * Sorteermogelijkheden voor lokale muziek.
 */
enum class SortOrder {
    TITLE,
    ARTIST,
    ALBUM
}

/**
 * Weergavemodus voor het Muziek-scherm: platte tracklijst of gegroepeerd per album.
 */
enum class MusicViewMode {
    LIST,
    ALBUMS
}

/**
 * Eén item in de zichtbare wachtrij (Fase C1), afgeleid van Media3's interne
 * playlist voor QueueBottomSheet. Geen eigen persistente opslag — de bron van
 * waarheid blijft de Player zelf.
 */
data class QueueEntry(
    val index: Int,
    val mediaId: String,
    val title: String,
    val subtitle: String,
    val isCurrent: Boolean
)

/**
 * Herhaalmodus voor de wachtrij.
 */
enum class RepeatState {
    OFF,
    ALL,
    ONE
}

/**
 * Huidige status van de slaaptimer.
 */
data class SleepTimerState(
    val isActive: Boolean = false,
    val remainingMinutes: Int = 0
)
