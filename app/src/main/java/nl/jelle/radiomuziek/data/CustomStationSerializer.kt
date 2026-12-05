package nl.jelle.radiomuziek.data

import nl.jelle.radiomuziek.model.RadioGroup
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.model.StreamVariant
import nl.jelle.radiomuziek.recording.JsonMiniParser
import nl.jelle.radiomuziek.recording.JsonNode

/**
 * Zelfstandige serialisatie en deserialisatie voor RadioStation objecten (eigen zenders) in DataStore.
 * Werkt zonder externe JSON-bibliotheken en kan direct in pure JVM tests worden uitgevoerd.
 */
object CustomStationSerializer {

    fun serialize(station: RadioStation): String {
        return buildString {
            append("{")
            append("\"id\":").append(escapeString(station.id)).append(",")
            append("\"name\":").append(escapeString(station.name)).append(",")
            append("\"url\":").append(escapeString(station.url)).append(",")
            append("\"description\":").append(escapeString(station.description)).append(",")
            append("\"group\":").append(escapeString(station.group.name)).append(",")
            append("\"bitrate\":").append(station.bitrate).append(",")
            append("\"codec\":").append(escapeString(station.codec)).append(",")
            append("\"genres\":[")
            station.genres.forEachIndexed { index, genre ->
                if (index > 0) append(",")
                append(escapeString(genre))
            }
            append("],")
            append("\"variants\":[")
            station.variants.forEachIndexed { index, variant ->
                if (index > 0) append(",")
                append("{")
                append("\"url\":").append(escapeString(variant.url)).append(",")
                append("\"bitrate\":").append(variant.bitrate).append(",")
                append("\"codec\":").append(escapeString(variant.codec)).append(",")
                append("\"description\":").append(escapeString(variant.description))
                append("}")
            }
            append("]")
            append("}")
        }
    }

    fun serializeList(stations: List<RadioStation>): String {
        return buildString {
            append("[")
            stations.forEachIndexed { index, station ->
                if (index > 0) append(",")
                append(serialize(station))
            }
            append("]")
        }
    }

    fun deserialize(raw: String?): RadioStation? {
        if (raw.isNullOrBlank()) return null
        val node = try {
            JsonMiniParser.parse(raw) as? JsonNode.ObjectNode ?: return null
        } catch (_: Exception) {
            return null
        }
        return parseStationFromNode(node)
    }

    fun deserializeList(raw: String?): List<RadioStation> {
        if (raw.isNullOrBlank()) return emptyList()
        val node = try {
            JsonMiniParser.parse(raw) as? JsonNode.ArrayNode ?: return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }
        val list = mutableListOf<RadioStation>()
        for (i in 0 until node.size) {
            val obj = node[i] as? JsonNode.ObjectNode ?: continue
            parseStationFromNode(obj)?.let { list.add(it) }
        }
        return list
    }

    private fun parseStationFromNode(node: JsonNode.ObjectNode): RadioStation? {
        val id = node.getString("id") ?: return null
        val name = node.getString("name") ?: return null
        val url = node.getString("url") ?: return null
        val description = node.getString("description") ?: ""
        val groupStr = node.getString("group") ?: RadioGroup.NL.name
        val group = try {
            RadioGroup.valueOf(groupStr)
        } catch (_: Exception) {
            RadioGroup.NL
        }
        val bitrate = node.getLong("bitrate")?.toInt() ?: 0
        val codec = node.getString("codec") ?: ""

        val genres = mutableListOf<String>()
        val genresNode = node.getArray("genres")
        if (genresNode != null) {
            for (i in 0 until genresNode.size) {
                (genresNode[i] as? JsonNode.ValueNode)?.asString()?.let {
                    if (it.isNotBlank()) genres.add(it.trim())
                }
            }
        }

        val variants = mutableListOf<StreamVariant>()
        val variantsNode = node.getArray("variants")
        if (variantsNode != null) {
            for (i in 0 until variantsNode.size) {
                val vObj = variantsNode[i] as? JsonNode.ObjectNode ?: continue
                val vUrl = vObj.getString("url") ?: continue
                val vBitrate = vObj.getLong("bitrate")?.toInt() ?: 0
                val vCodec = vObj.getString("codec") ?: ""
                val vDesc = vObj.getString("description") ?: ""
                variants.add(StreamVariant(url = vUrl, bitrate = vBitrate, codec = vCodec, description = vDesc))
            }
        }

        return RadioStation(
            id = id,
            name = name,
            url = url,
            description = description,
            group = group,
            bitrate = bitrate,
            codec = codec,
            genres = genres,
            variants = variants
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
}
