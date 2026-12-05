package nl.jelle.radiomuziek.recording

/**
 * Zelfstandige serialisatie en deserialisatie voor Wishlist-modellen (WishlistItem en RecordedWishlistFile).
 * Functioneert zonder externe bibliotheken en zonder Android runtime dependencies in pure JVM unit tests.
 */
object WishlistSerializer {

    fun serializeWishlistItem(item: WishlistItem): String {
        return buildString {
            append("{")
            append("\"id\":").append(escapeString(item.id)).append(",")
            append("\"artist\":").append(escapeString(item.artist)).append(",")
            append("\"title\":").append(escapeString(item.title)).append(",")
            append("\"enabled\":").append(if (item.enabled) "true" else "false").append(",")
            append("\"createdAtEpochMs\":").append(item.createdAtEpochMs).append(",")
            append("\"matchCount\":").append(item.matchCount).append(",")
            if (item.lastMatchedEpochMs != null) {
                append("\"lastMatchedEpochMs\":").append(item.lastMatchedEpochMs)
            } else {
                append("\"lastMatchedEpochMs\":null")
            }
            append("}")
        }
    }

    fun deserializeWishlistItem(raw: String?): WishlistItem? {
        if (raw.isNullOrBlank()) return null
        val node = try {
            JsonMiniParser.parse(raw) as? JsonNode.ObjectNode ?: return null
        } catch (_: Exception) {
            return null
        }
        return parseWishlistItemFromNode(node)
    }

    fun serializeWishlist(items: List<WishlistItem>): String {
        return buildString {
            append("[")
            items.forEachIndexed { index, item ->
                if (index > 0) append(",")
                append(serializeWishlistItem(item))
            }
            append("]")
        }
    }

    fun deserializeWishlist(raw: String?): List<WishlistItem> {
        if (raw.isNullOrBlank()) return emptyList()
        val node = try {
            JsonMiniParser.parse(raw) as? JsonNode.ArrayNode ?: return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }
        val list = mutableListOf<WishlistItem>()
        for (i in 0 until node.size) {
            val obj = node[i] as? JsonNode.ObjectNode ?: continue
            parseWishlistItemFromNode(obj)?.let { list.add(it) }
        }
        return list
    }

    private fun parseWishlistItemFromNode(node: JsonNode.ObjectNode): WishlistItem? {
        val id = node.getString("id") ?: return null
        val artist = node.getString("artist").orEmpty()
        val title = node.getString("title").orEmpty()
        val enabled = node.getBoolean("enabled") ?: true
        val createdAtEpochMs = node.getLong("createdAtEpochMs") ?: System.currentTimeMillis()
        val matchCount = (node.getLong("matchCount") ?: 0L).toInt()
        val lastMatchedEpochMs = node.getLong("lastMatchedEpochMs")

        return WishlistItem(
            id = id,
            artist = artist,
            title = title,
            enabled = enabled,
            createdAtEpochMs = createdAtEpochMs,
            matchCount = matchCount,
            lastMatchedEpochMs = lastMatchedEpochMs
        )
    }

    fun serializeRecordedFile(file: RecordedWishlistFile): String {
        return buildString {
            append("{")
            append("\"id\":").append(escapeString(file.id)).append(",")
            if (file.wishlistItemId != null) {
                append("\"wishlistItemId\":").append(escapeString(file.wishlistItemId)).append(",")
            } else {
                append("\"wishlistItemId\":null,")
            }
            append("\"artist\":").append(escapeString(file.artist)).append(",")
            append("\"title\":").append(escapeString(file.title)).append(",")
            append("\"stationName\":").append(escapeString(file.stationName)).append(",")
            if (file.stationId != null) {
                append("\"stationId\":").append(escapeString(file.stationId)).append(",")
            } else {
                append("\"stationId\":null,")
            }
            append("\"filePath\":").append(escapeString(file.filePath)).append(",")
            append("\"uriString\":").append(escapeString(file.uriString)).append(",")
            append("\"dateEpochMs\":").append(file.dateEpochMs).append(",")
            append("\"durationMs\":").append(file.durationMs).append(",")
            append("\"sizeBytes\":").append(file.sizeBytes)
            append("}")
        }
    }

    fun deserializeRecordedFile(raw: String?): RecordedWishlistFile? {
        if (raw.isNullOrBlank()) return null
        val node = try {
            JsonMiniParser.parse(raw) as? JsonNode.ObjectNode ?: return null
        } catch (_: Exception) {
            return null
        }
        return parseRecordedFileFromNode(node)
    }

    fun serializeRecordedFileList(files: List<RecordedWishlistFile>): String {
        return buildString {
            append("[")
            files.forEachIndexed { index, file ->
                if (index > 0) append(",")
                append(serializeRecordedFile(file))
            }
            append("]")
        }
    }

    fun deserializeRecordedFileList(raw: String?): List<RecordedWishlistFile> {
        if (raw.isNullOrBlank()) return emptyList()
        val node = try {
            JsonMiniParser.parse(raw) as? JsonNode.ArrayNode ?: return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }
        val list = mutableListOf<RecordedWishlistFile>()
        for (i in 0 until node.size) {
            val obj = node[i] as? JsonNode.ObjectNode ?: continue
            parseRecordedFileFromNode(obj)?.let { list.add(it) }
        }
        return list
    }

    private fun parseRecordedFileFromNode(node: JsonNode.ObjectNode): RecordedWishlistFile? {
        val id = node.getString("id") ?: return null
        val wishlistItemId = node.getString("wishlistItemId")
        val artist = node.getString("artist") ?: return null
        val title = node.getString("title") ?: return null
        val stationName = node.getString("stationName") ?: return null
        val stationId = node.getString("stationId")
        val filePath = node.getString("filePath") ?: return null
        val uriString = node.getString("uriString") ?: return null
        val dateEpochMs = node.getLong("dateEpochMs") ?: 0L
        val durationMs = node.getLong("durationMs") ?: 0L
        val sizeBytes = node.getLong("sizeBytes") ?: 0L

        return RecordedWishlistFile(
            id = id,
            wishlistItemId = wishlistItemId,
            artist = artist,
            title = title,
            stationName = stationName,
            stationId = stationId,
            filePath = filePath,
            uriString = uriString,
            dateEpochMs = dateEpochMs,
            durationMs = durationMs,
            sizeBytes = sizeBytes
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
