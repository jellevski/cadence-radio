package nl.jelle.radiomuziek.util

/**
 * Eén regel uit een M3U/M3U8-bestand.
 *
 * [location] is de ruwe locatie uit het bestand: een bestandspad, een
 * `content://`-URI of een `http(s)`-URL. [title] en [durationSeconds] komen uit
 * de `#EXTINF`-regel en zijn optioneel (een kaal M3U-bestand heeft ze niet).
 */
data class M3uEntry(
    val location: String,
    val title: String? = null,
    val durationSeconds: Long? = null
)

/**
 * Leest en schrijft M3U/M3U8-afspeellijsten.
 *
 * Ondersteund: `#EXTM3U`-header, `#EXTINF:<duur>,<titel>`, commentaarregels en
 * zowel Unix- als Windows-regeleinden. Onbekende `#`-regels worden genegeerd;
 * een lege regel scheidt geen nummers (M3U kent geen blokstructuur).
 */
object M3uParser {

    fun parse(content: String): List<M3uEntry> {
        val entries = mutableListOf<M3uEntry>()
        var pendingTitle: String? = null
        var pendingDuration: Long? = null

        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim().trimStart('\uFEFF')
            when {
                line.isEmpty() -> Unit
                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val payload = line.substringAfter(':')
                    val durationPart = payload.substringBefore(',', "")
                    val titlePart = payload.substringAfter(',', "").trim()
                    pendingDuration = durationPart.trim().toDoubleOrNull()?.toLong()
                    pendingTitle = titlePart.ifBlank { null }
                }
                line.startsWith("#") -> Unit
                else -> {
                    entries += M3uEntry(
                        location = line,
                        title = pendingTitle,
                        durationSeconds = pendingDuration
                    )
                    pendingTitle = null
                    pendingDuration = null
                }
            }
        }
        return entries
    }

    fun build(entries: List<M3uEntry>): String {
        val sb = StringBuilder("#EXTM3U\n")
        entries.forEach { entry ->
            val duration = entry.durationSeconds ?: -1L
            val title = entry.title?.replace('\n', ' ')?.trim().orEmpty()
            sb.append("#EXTINF:").append(duration).append(',').append(title).append('\n')
            sb.append(entry.location).append('\n')
        }
        return sb.toString()
    }

    /**
     * Haalt de bestandsnaam uit een locatie: `/muziek/Queen - Live.mp3`,
     * `content://…/audio/123/Queen%20-%20Live.mp3` en `file:///…` geven alle drie
     * een bruikbare naam om op te matchen.
     */
    fun fileNameOf(location: String): String {
        val withoutQuery = location.substringBefore('?')
        val last = withoutQuery.replace('\\', '/').trimEnd('/').substringAfterLast('/')
        return try {
            // '+' is literal in URI paths, not a form-encoded space.
            java.net.URLDecoder.decode(last.replace("+", "%2B"), "UTF-8").trim()
        } catch (_: Exception) {
            last.trim()
        }
    }
}
