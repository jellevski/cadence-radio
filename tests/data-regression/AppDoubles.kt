package nl.jelle.radiomuziek.data
import android.content.Context
val Context.dataStore get()=testStore
object RadioCatalog { data class Station(val name:String,val id:String); fun getAllStations():List<Station> = emptyList() }
class PreferencesRepository {
 data class EpisodeProgress(val positionMs:Long,val durationMs:Long,val isPlayed:Boolean)
 suspend fun getEpisodeProgress():Map<String,EpisodeProgress> = emptyMap()
 companion object { fun getInstance(context:Context)=PreferencesRepository() }
}
