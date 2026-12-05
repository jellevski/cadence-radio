package nl.jelle.radiomuziek.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * Een eigen afspeellijst met lokale nummers. Alleen track-id's worden bewaard;
 * de metadata komt bij het tonen uit de mediabibliotheek, zodat een gewijzigde
 * tag geen dubbele of verouderde gegevens oplevert.
 */
data class Playlist(
    val id: String,
    val name: String,
    val trackIds: List<Long> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val trackCount: Int get() = trackIds.size
}

/**
 * JSON (de)serialisatie in dezelfde stijl als [nl.jelle.radiomuziek.data.CustomStationSerializer],
 * zodat de lijsten in DataStore passen zonder extra database.
 */
object PlaylistSerializer {

    fun serialize(list: List<Playlist>): String {
        val arr = JSONArray()
        list.forEach { playlist ->
            val obj = JSONObject()
            obj.put("id", playlist.id)
            obj.put("name", playlist.name)
            obj.put("createdAtMs", playlist.createdAtMs)
            val ids = JSONArray()
            playlist.trackIds.forEach { ids.put(it) }
            obj.put("trackIds", ids)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun deserialize(raw: String?): List<Playlist> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val idsArr = obj.optJSONArray("trackIds") ?: JSONArray()
                val ids = (0 until idsArr.length()).mapNotNull { idx ->
                    idsArr.optLong(idx).takeIf { it != 0L }
                }
                Playlist(
                    id = id,
                    name = obj.optString("name", ""),
                    trackIds = ids,
                    createdAtMs = obj.optLong("createdAtMs", 0L)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
