package nl.jelle.radiomuziek.recording
import android.content.Context
import android.net.Uri
object RecordingResultsProvider { val CONTENT_URI=Uri.parse("content://recording/results") }
class RecordingService {
 companion object {
 const val ACTION_START_RECORDING="start"
 const val EXTRA_RULE_ID="rule"; const val EXTRA_STATION_ID="station"
 const val EXTRA_STATION_NAME="station_name"; const val EXTRA_PROGRAM_TITLE="title"
 const val EXTRA_START_EPOCH_MS="start_ms"; const val EXTRA_END_EPOCH_MS="end_ms"
 }
}
object RecordingScheduler {
 const val ACTION_RECORDING_ALARM="nl.jelle.radiomuziek.recording.ACTION_RECORDING_ALARM"
 const val ACTION_SNOOZE_ALARM="nl.jelle.radiomuziek.recording.ACTION_SNOOZE_ALARM"
 const val ACTION_STOP_ALARM="nl.jelle.radiomuziek.recording.ACTION_STOP_ALARM"
 const val EXTRA_RULE_ID="extra_rule_id"; const val EXTRA_STATION_ID="extra_station_id"
 const val EXTRA_STATION_NAME="extra_station_name"; const val EXTRA_PROGRAM_TITLE="extra_program_title"
 const val EXTRA_START_EPOCH_MS="extra_start_epoch_ms"; const val EXTRA_END_EPOCH_MS="extra_end_epoch_ms"
 const val EXTRA_ACTION_TYPE="extra_action_type"; const val EXTRA_SNOOZE_MINUTES="extra_snooze_minutes"
 val calls=java.util.concurrent.CopyOnWriteArrayList<Pair<RecordingRule,Long>>()
 fun scheduleSnooze(context:Context,ruleId:String,stationId:String,stationName:String,programTitle:String?,snoozeMinutes:Int) {}
 val scheduled=java.util.concurrent.ConcurrentHashMap<String,RecordingRule>()
 var onSchedule:((RecordingRule)->Unit)?=null
 fun scheduleRule(context:Context,rule:RecordingRule,fromEpochMs:Long=System.currentTimeMillis()) {
   calls.add(rule to fromEpochMs); onSchedule?.invoke(rule)
   // Only call ordering and payloads are modeled, not execution-time calculations.
   if(rule.enabled && !(rule.repeat==RecordingRepeat.ONCE && rule.executed)) scheduled[rule.id]=rule
 }
 fun cancelRule(context:Context,id:String) { scheduled.remove(id) }
}
val ZONE_AMSTERDAM=java.time.ZoneId.of("Europe/Amsterdam")
