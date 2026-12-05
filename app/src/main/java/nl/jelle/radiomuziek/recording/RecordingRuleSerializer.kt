package nl.jelle.radiomuziek.recording

/**
 * Zelfstandige serialisatie en deserialisatie voor RecordingRule en lijsten van RecordingRules.
 * Functioneert zonder externe bibliotheken en zonder Android runtime dependencies in JVM tests.
 */
object RecordingRuleSerializer {

    fun serialize(rule: RecordingRule): String {
        return buildString {
            append("{")
            append("\"id\":").append(escapeString(rule.id)).append(",")
            append("\"stationId\":").append(escapeString(rule.stationId)).append(",")
            append("\"stationName\":").append(escapeString(rule.stationName)).append(",")
            if (rule.programTitle != null) {
                append("\"programTitle\":").append(escapeString(rule.programTitle)).append(",")
            } else {
                append("\"programTitle\":null,")
            }
            append("\"mode\":").append(escapeString(rule.mode.name)).append(",")
            append("\"startEpochMs\":").append(rule.startEpochMs).append(",")
            append("\"endEpochMs\":").append(rule.endEpochMs).append(",")
            append("\"repeat\":").append(escapeString(rule.repeat.name)).append(",")
            append("\"executed\":").append(if (rule.executed) "true" else "false").append(",")
            append("\"actionType\":").append(escapeString(rule.actionType.name)).append(",")
            append("\"enabled\":").append(if (rule.enabled) "true" else "false").append(",")
            append("\"selectedDaysOfWeek\":[")
            rule.selectedDaysOfWeek.forEachIndexed { idx, day ->
                if (idx > 0) append(",")
                append(day)
            }
            append("]")
            append("}")
        }
    }

    fun deserialize(raw: String?): RecordingRule? {
        if (raw.isNullOrBlank()) return null
        val node = try {
            JsonMiniParser.parse(raw) as? JsonNode.ObjectNode ?: return null
        } catch (_: Exception) {
            return null
        }
        return parseRuleFromNode(node)
    }

    fun serializeList(rules: List<RecordingRule>): String {
        return buildString {
            append("[")
            rules.forEachIndexed { index, rule ->
                if (index > 0) append(",")
                append(serialize(rule))
            }
            append("]")
        }
    }

    fun deserializeList(raw: String?): List<RecordingRule> {
        if (raw.isNullOrBlank()) return emptyList()
        val node = try {
            JsonMiniParser.parse(raw) as? JsonNode.ArrayNode ?: return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }
        val list = mutableListOf<RecordingRule>()
        for (i in 0 until node.size) {
            val obj = node[i] as? JsonNode.ObjectNode ?: continue
            parseRuleFromNode(obj)?.let { list.add(it) }
        }
        return list
    }

    private fun parseRuleFromNode(node: JsonNode.ObjectNode): RecordingRule? {
        val id = node.getString("id") ?: return null
        val stationId = node.getString("stationId") ?: return null
        val stationName = node.getString("stationName") ?: return null
        val programTitle = node.getString("programTitle")
        val modeStr = node.getString("mode") ?: return null
        val mode = try { RecordingMode.valueOf(modeStr) } catch (_: Exception) { return null }
        val startEpochMs = node.getLong("startEpochMs") ?: return null
        val endEpochMs = node.getLong("endEpochMs") ?: return null
        val repeatStr = node.getString("repeat") ?: return null
        val repeat = try { RecordingRepeat.valueOf(repeatStr) } catch (_: Exception) { return null }
        // Ontbreekt in oudere opgeslagen regels: dan is de regel nog niet uitgevoerd.
        val executed = node.getBoolean("executed") ?: false
        val actionTypeStr = node.getString("actionType")
        val actionType = if (actionTypeStr != null) {
            try { ScheduleActionType.valueOf(actionTypeStr) } catch (_: Exception) { ScheduleActionType.RECORDING }
        } else {
            ScheduleActionType.RECORDING
        }
        val enabled = node.getBoolean("enabled") ?: true
        val daysNode = node.getArray("selectedDaysOfWeek")
        val selectedDaysOfWeek = mutableListOf<Int>()
        if (daysNode != null) {
            for (i in 0 until daysNode.size) {
                val dayVal = (daysNode[i] as? JsonNode.ValueNode)?.asLong()?.toInt()
                if (dayVal != null) {
                    selectedDaysOfWeek.add(dayVal)
                }
            }
        }

        return RecordingRule(
            id = id,
            stationId = stationId,
            stationName = stationName,
            programTitle = programTitle,
            mode = mode,
            startEpochMs = startEpochMs,
            endEpochMs = endEpochMs,
            repeat = repeat,
            executed = executed,
            actionType = actionType,
            selectedDaysOfWeek = selectedDaysOfWeek,
            enabled = enabled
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
