package nl.jelle.radiomuziek.recording
import android.content.Context
import android.net.Uri
object RecordingResultsProvider { val CONTENT_URI=Uri.parse("content://recording/results") }
object RecordingScheduler {
 val scheduled=java.util.concurrent.ConcurrentHashMap<String,RecordingRule>()
 var onSchedule:((RecordingRule)->Unit)?=null
 fun scheduleRule(context:Context,rule:RecordingRule) { onSchedule?.invoke(rule); scheduled[rule.id]=rule }
 fun cancelRule(context:Context,id:String) { scheduled.remove(id) }
}
val ZONE_AMSTERDAM=java.time.ZoneId.of("Europe/Amsterdam")
