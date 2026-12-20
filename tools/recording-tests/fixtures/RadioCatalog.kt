package nl.jelle.radiomuziek.data
data class RadioStation(val id: String, val url: String, val codec: String = "mp3", val name: String = id)
object RadioCatalog {
    val stations = java.util.concurrent.ConcurrentHashMap<String, RadioStation>()
    fun findById(id: String) = stations[id]
    fun findByUrl(url: String) = stations.values.firstOrNull { it.url == url }
    fun getAllStations() = stations.values.toList()
}
