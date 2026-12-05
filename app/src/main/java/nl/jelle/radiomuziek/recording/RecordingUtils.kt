package nl.jelle.radiomuziek.recording

import java.text.Normalizer
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Hulpfuncties voor opnamebestandsnamen, slugs en mediatypen.
 */
object RecordingUtils {

    private val DATE_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm", Locale.US)

    /**
     * Zet een willekeurige titel of zendernaam om in een veilige URL-/bestandsnaam-slug.
     * Verwijdert diakrieten/accenten en vervangt niet-alfanumerieke tekens door koppeltekens.
     */
    fun toSlug(input: String?): String {
        if (input.isNullOrBlank()) return "onbekend"

        // Normaliseer Unicode (ontleed accenten van letters)
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
        val withoutAccents = normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")

        val slug = withoutAccents.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')

        return slug.ifEmpty { "onbekend" }
    }

    /**
     * Bepaalt de bestandsextensie (.mp3 of .aac) op basis van de codec of stream-URL.
     */
    fun detectExtension(codec: String?, url: String?): String {
        val codecLower = codec?.lowercase(Locale.US).orEmpty()
        val urlLower = url?.lowercase(Locale.US).orEmpty()

        return if (codecLower.contains("aac") || urlLower.contains(".aac") || urlLower.contains("aac")) {
            "aac"
        } else {
            "mp3"
        }
    }

    /**
     * Bepaalt het MIME-type op basis van de extensie.
     */
    fun detectMimeType(extension: String): String {
        return if (extension.equals("aac", ignoreCase = true)) {
            "audio/aac"
        } else {
            "audio/mpeg"
        }
    }

    /**
     * Genereert de bestandsnaam conform het vereiste format:
     * <zender-slug>_<programma-slug>_<yyyy-MM-dd_HHmm>.<ext>
     */
    fun generateFilename(
        stationName: String,
        programTitle: String?,
        startEpochMs: Long,
        codecOrUrl: String?
    ): String {
        val stationSlug = toSlug(stationName)
        val programSlug = if (programTitle.isNullOrBlank()) "timer" else toSlug(programTitle)

        val zonedDateTime = Instant.ofEpochMilli(startEpochMs).atZone(ZONE_AMSTERDAM)
        val dateString = DATE_TIME_FORMATTER.format(zonedDateTime)

        val ext = detectExtension(codecOrUrl, codecOrUrl)
        return "${stationSlug}_${programSlug}_${dateString}.$ext"
    }

    /**
     * Probeert de oorspronkelijke zendernaam te herleiden uit een gegenereerde opnamebestandsnaam.
     * Controleert eerst in RadioCatalog (vaste + eigen zenders) en valt anders terug op
     * een leesbaar gemaakte zender-slug.
     */
    fun parseStationNameFromFilename(filename: String): String? {
        val baseName = if (filename.contains(".")) filename.substringBeforeLast(".") else filename
        val parts = baseName.split("_")
        if (parts.isEmpty()) return null
        val stationSlug = parts[0]
        if (stationSlug.isEmpty() || stationSlug == "onbekend") return null

        val station = nl.jelle.radiomuziek.data.RadioCatalog.getAllStations().firstOrNull {
            toSlug(it.name) == stationSlug || toSlug(it.id) == stationSlug
        }
        if (station != null) return station.name

        return stationSlug.split("-").joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
        }
    }

    /**
     * Genereert een bestandsnaam voor een automatische wishlist-opname:
     * <zender-slug>_wishlist_<artiest-slug>_<titel-slug>_<yyyy-MM-dd_HHmm>.<ext>
     */
    fun generateWishlistFilename(
        stationName: String,
        artist: String,
        title: String,
        startEpochMs: Long,
        codecOrUrl: String?
    ): String {
        val stationSlug = toSlug(stationName)
        val artistSlug = toSlug(artist.ifBlank { "onbekend" })
        val titleSlug = toSlug(title.ifBlank { "nummer" })

        val zonedDateTime = Instant.ofEpochMilli(startEpochMs).atZone(ZONE_AMSTERDAM)
        val dateString = DATE_TIME_FORMATTER.format(zonedDateTime)

        val ext = detectExtension(codecOrUrl, codecOrUrl)
        return "${stationSlug}_wishlist_${artistSlug}_${titleSlug}_${dateString}.$ext"
    }

    /**
     * Bepaalt of een bestandsnaam afkomstig is van een wishlist-opname.
     */
    fun isWishlistFilename(filename: String): Boolean {
        return filename.contains("_wishlist_") || filename.startsWith("wishlist_")
    }

    /**
     * Ontleedt artiest en titel uit een wishlist-bestandsnaam:
     * <zender>_wishlist_<artiest>_<titel>_<datum>.<ext>
     */
    fun parseWishlistDetailsFromFilename(filename: String): Pair<String, String>? {
        val baseName = if (filename.contains(".")) filename.substringBeforeLast(".") else filename
        val parts = baseName.split("_")
        val wishlistIndex = parts.indexOf("wishlist")
        if (wishlistIndex == -1 || wishlistIndex + 2 >= parts.size) return null

        val rawArtist = parts[wishlistIndex + 1]
        val rawTitle = parts[wishlistIndex + 2]

        fun formatSlug(slug: String): String {
            return slug.split("-").joinToString(" ") { w ->
                w.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
            }
        }

        return Pair(formatSlug(rawArtist), formatSlug(rawTitle))
    }

    /**
     * Formatteert een tijdsduur in milliseconden naar een leesbare weergave:
     * "mm:ss" voor tijden onder het uur, of "u:mm:ss" voor langere opnames.
     */
    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return ""
        val totalSeconds = durationMs / 1000
        val seconds = totalSeconds % 60
        val minutes = (totalSeconds / 60) % 60
        val hours = totalSeconds / 3600
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Formatteert byte-aantallen naar een leesbare string (B, KB, MB, GB).
     */
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> {
                val kb = bytes / 1024.0
                String.format(Locale.US, "%.1f KB", kb)
            }
            bytes < 1024L * 1024L * 1024L -> {
                val mb = bytes / (1024.0 * 1024.0)
                String.format(Locale.US, "%.1f MB", mb)
            }
            else -> {
                val gb = bytes / (1024.0 * 1024.0 * 1024.0)
                String.format(Locale.US, "%.1f GB", gb)
            }
        }
    }

    /**
     * Bepaalt een veilige content:// URI om een opname te delen met externe apps.
     * Gebruikt FileProvider voor fysieke bestanden op de schijf om FileUriExposedException te voorkomen.
     */
    fun getShareableUri(context: android.content.Context, file: RecordedFile): android.net.Uri {
        if (file.uriString.startsWith("content://")) {
            return android.net.Uri.parse(file.uriString)
        }
        if (file.filePath.isNotBlank()) {
            val f = java.io.File(file.filePath)
            if (f.exists()) {
                return try {
                    androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        f
                    )
                } catch (_: Exception) {
                    android.net.Uri.parse(file.uriString)
                }
            }
        }
        return android.net.Uri.parse(file.uriString)
    }

    /**
     * Bepaalt of een bestandsextensie een ondersteund audioformaat is voor opname-import.
     */
    fun isSupportedAudioExtension(extension: String): Boolean {
        val ext = extension.lowercase(Locale.ROOT).trimStart('.')
        return ext in setOf("mp3", "m4a", "aac", "wav", "ogg", "3gp", "amr", "flac")
    }

    /**
     * Classificeert de herkomst (bron) van een gevonden opnamebestand en de bijbehorende zender-/bronnaam.
     */
    fun classifySource(
        filename: String,
        path: String,
        relativePath: String?,
        isWishlist: Boolean,
        mediaStoreArtist: String? = null
    ): Pair<RecordingSource, String> {
        if (isWishlist || isWishlistFilename(filename)) {
            val details = parseWishlistDetailsFromFilename(filename)
            val stationName = parseStationNameFromFilename(filename) ?: "Wishlist"
            return Pair(RecordingSource.WISHLIST, stationName)
        }

        val lowerPath = path.lowercase(Locale.ROOT)
        val lowerRel = (relativePath ?: "").lowercase(Locale.ROOT)
        val detectedStation = parseStationNameFromFilename(filename)

        val isInAppDirectory = lowerPath.contains("/music/opnames/") ||
                lowerPath.contains("nl.jelle.radiomuziek") ||
                lowerRel.contains("music/opnames")

        if (isInAppDirectory || detectedStation != null) {
            val station = detectedStation
                ?: if (!mediaStoreArtist.isNullOrBlank() && mediaStoreArtist != "<unknown>") mediaStoreArtist else "Radio"
            return Pair(RecordingSource.RADIO, station)
        }

        val externalArtist = if (!mediaStoreArtist.isNullOrBlank() && mediaStoreArtist != "<unknown>") {
            mediaStoreArtist
        } else {
            "Extern"
        }
        return Pair(RecordingSource.EXTERNAL, externalArtist)
    }
}
