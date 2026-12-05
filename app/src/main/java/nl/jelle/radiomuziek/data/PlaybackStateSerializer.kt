package nl.jelle.radiomuziek.data

import nl.jelle.radiomuziek.model.MediaType
import nl.jelle.radiomuziek.model.PlaybackItem

/**
 * Zelfstandige JSON-serialisatie en deserialisatie voor PlaybackItem,
 * direct uitvoerbaar in pure JVM tests zonder externe afhankelijkheden.
 */
object PlaybackStateSerializer {

    fun serialize(item: PlaybackItem): String {
        return buildString {
            append("{")
            append("\"mediaType\":").append(escapeString(item.mediaType.name)).append(",")
            append("\"id\":").append(escapeString(item.id)).append(",")
            append("\"title\":").append(escapeString(item.title)).append(",")
            append("\"uri\":").append(escapeString(item.uri)).append(",")
            append("\"positionMs\":").append(item.positionMs).append(",")
            append("\"subtitle\":").append(escapeString(item.subtitle)).append(",")
            append("\"durationMs\":").append(item.durationMs)
            append("}")
        }
    }

    fun deserialize(raw: String?): PlaybackItem? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            return null
        }
        val content = trimmed.substring(1, trimmed.length - 1).trim()
        if (content.isEmpty()) return null

        val map = mutableMapOf<String, String>()
        val pairs = splitTopLevelPairs(content)
        for (pair in pairs) {
            val colonIdx = pair.indexOf(':')
            if (colonIdx > 0) {
                val key = unescapeString(pair.substring(0, colonIdx).trim())
                val value = pair.substring(colonIdx + 1).trim()
                map[key] = value
            }
        }

        val typeStr = map["mediaType"]?.let { unescapeString(it) } ?: return null
        val mediaType = try {
            MediaType.valueOf(typeStr)
        } catch (_: IllegalArgumentException) {
            return null
        }

        val id = map["id"]?.let { unescapeString(it) } ?: return null
        val title = map["title"]?.let { unescapeString(it) } ?: return null
        val uri = map["uri"]?.let { unescapeString(it) } ?: return null
        val positionMs = map["positionMs"]?.toLongOrNull() ?: 0L
        val subtitle = map["subtitle"]?.let { unescapeString(it) } ?: ""
        val durationMs = map["durationMs"]?.toLongOrNull() ?: 0L

        return PlaybackItem(
            mediaType = mediaType,
            id = id,
            title = title,
            uri = uri,
            positionMs = positionMs,
            subtitle = subtitle,
            durationMs = durationMs
        )
    }

    private fun escapeString(value: String): String {
        val escaped = StringBuilder("\"")
        for (ch in value) {
            when (ch) {
                '\\' -> escaped.append("\\\\")
                '"' -> escaped.append("\\\"")
                '\n' -> escaped.append("\\n")
                '\r' -> escaped.append("\\r")
                '\t' -> escaped.append("\\t")
                else -> escaped.append(ch)
            }
        }
        escaped.append("\"")
        return escaped.toString()
    }

    private fun unescapeString(value: String): String {
        var str = value.trim()
        if (str.startsWith("\"") && str.endsWith("\"") && str.length >= 2) {
            str = str.substring(1, str.length - 1)
        }
        val sb = StringBuilder()
        var i = 0
        while (i < str.length) {
            val ch = str[i]
            if (ch == '\\' && i + 1 < str.length) {
                when (val next = str[i + 1]) {
                    '\\' -> sb.append('\\')
                    '"' -> sb.append('"')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    else -> sb.append(next)
                }
                i += 2
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    private fun splitTopLevelPairs(content: String): List<String> {
        val pairs = mutableListOf<String>()
        var inQuotes = false
        var escape = false
        val current = StringBuilder()
        for (ch in content) {
            if (escape) {
                current.append(ch)
                escape = false
            } else if (ch == '\\') {
                current.append(ch)
                escape = true
            } else if (ch == '"') {
                inQuotes = !inQuotes
                current.append(ch)
            } else if (ch == ',' && !inQuotes) {
                pairs.add(current.toString().trim())
                current.setLength(0)
            } else {
                current.append(ch)
            }
        }
        if (current.isNotEmpty()) {
            pairs.add(current.toString().trim())
        }
        return pairs
    }
}
