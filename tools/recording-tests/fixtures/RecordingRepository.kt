package nl.jelle.radiomuziek.recording
import android.content.Context
import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.*
val ZONE_AMSTERDAM = java.time.ZoneId.of("Europe/Amsterdam")
class RecordingRepository {
    @Volatile var active = ActiveRecordingState()
    val recorded = CopyOnWriteArrayList<RecordedFile>()
    @Volatile var indexGate: CompletableDeferred<Unit>? = null
    @Volatile var failIndex = false
    var indexEntered = CountDownLatch(1)
    fun setActiveRecording(state: ActiveRecordingState) { active = state }
    fun clearActiveRecording() { active = ActiveRecordingState() }
    suspend fun setLastRecordedFile(file: RecordedFile) {
        indexEntered.countDown()
        indexGate?.await()
        if (failIndex) throw java.io.IOException("fixture index failure")
        recorded += file
    }
    companion object {
        @Volatile var instance = RecordingRepository()
        fun getInstance(context: Context) = instance
    }
}
