package nl.jelle.radiomuziek.recording

/**
 * Lichtgewicht, zelfstandige JSON AST representatie.
 * Werkt betrouwbaar op zowel Android toestellen als in pure JVM unit tests zonder framework stubs.
 */
sealed class JsonNode {
    data class ObjectNode(val fields: Map<String, JsonNode>) : JsonNode() {
        fun getObject(key: String): ObjectNode? = fields[key] as? ObjectNode
        fun getArray(key: String): ArrayNode? = fields[key] as? ArrayNode
        fun getString(key: String): String? = (fields[key] as? ValueNode)?.asString()
        fun getLong(key: String): Long? = (fields[key] as? ValueNode)?.asLong()
        fun getBoolean(key: String): Boolean? = (fields[key] as? ValueNode)?.asBoolean()
    }

    data class ArrayNode(val elements: List<JsonNode>) : JsonNode() {
        val size: Int get() = elements.size
        operator fun get(index: Int): JsonNode = elements[index]
    }

    data class ValueNode(val raw: String) : JsonNode() {
        fun asString(): String {
            if (raw.startsWith("\"") && raw.endsWith("\"") && raw.length >= 2) {
                return unescape(raw.substring(1, raw.length - 1))
            }
            return raw
        }

        fun asLong(): Long? = raw.toLongOrNull()
        fun asBoolean(): Boolean? = raw.toBooleanStrictOrNull()

        private fun unescape(s: String): String {
            val sb = StringBuilder()
            var i = 0
            while (i < s.length) {
                val c = s[i]
                if (c == '\\' && i + 1 < s.length) {
                    when (val next = s[i + 1]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (i + 5 < s.length) {
                                val hex = s.substring(i + 2, i + 6)
                                hex.toIntOrNull(16)?.let { sb.append(it.toChar()) } ?: sb.append("u$hex")
                                i += 4
                            } else {
                                sb.append(next)
                            }
                        }
                        else -> sb.append(next)
                    }
                    i += 2
                } else {
                    sb.append(c)
                    i++
                }
            }
            return sb.toString()
        }
    }

    object NullNode : JsonNode()
}

/**
 * Zelfstandige recursieve JSON-parser zonder externe bibliotheken.
 */
object JsonMiniParser {

    fun parse(json: String): JsonNode {
        val reader = JsonReader(json.trim())
        return reader.parseValue()
    }

    private class JsonReader(private val src: String) {
        private var pos = 0

        fun parseValue(): JsonNode {
            skipWhitespace()
            if (pos >= src.length) return JsonNode.NullNode
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                else -> parseLiteral()
            }
        }

        private fun parseObject(): JsonNode.ObjectNode {
            pos++ // skip '{'
            val map = mutableMapOf<String, JsonNode>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return JsonNode.ObjectNode(map)
            }
            while (pos < src.length) {
                skipWhitespace()
                if (pos >= src.length || src[pos] != '"') break
                val key = parseRawString()
                skipWhitespace()
                if (pos < src.length && src[pos] == ':') {
                    pos++
                }
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == '}') {
                    pos++
                    break
                }
            }
            return JsonNode.ObjectNode(map)
        }

        private fun parseArray(): JsonNode.ArrayNode {
            pos++ // skip '['
            val list = mutableListOf<JsonNode>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return JsonNode.ArrayNode(list)
            }
            while (pos < src.length) {
                val value = parseValue()
                list.add(value)
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == ']') {
                    pos++
                    break
                }
            }
            return JsonNode.ArrayNode(list)
        }

        private fun parseString(): JsonNode.ValueNode {
            val start = pos
            pos++ // skip '"'
            var escape = false
            while (pos < src.length) {
                val c = src[pos]
                if (escape) {
                    escape = false
                } else if (c == '\\') {
                    escape = true
                } else if (c == '"') {
                    pos++
                    break
                }
                pos++
            }
            return JsonNode.ValueNode(src.substring(start, pos))
        }

        private fun parseRawString(): String {
            val node = parseString()
            return node.asString()
        }

        private fun parseLiteral(): JsonNode {
            val start = pos
            while (pos < src.length && src[pos] !in ",}] \t\r\n") {
                pos++
            }
            val raw = src.substring(start, pos).trim()
            if (raw == "null") return JsonNode.NullNode
            return JsonNode.ValueNode(raw)
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos] in " \t\r\n") {
                pos++
            }
        }
    }
}
