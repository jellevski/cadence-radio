package regression
import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.Gate
import kotlinx.coroutines.*
import nl.jelle.radiomuziek.recording.*
import java.io.File

private fun alarmIntent(id:String,action:String)=Intent().apply {
 this.action=action
 putExtra(RecordingScheduler.EXTRA_RULE_ID,id)
 putExtra(RecordingScheduler.EXTRA_STATION_ID,"station")
 putExtra(RecordingScheduler.EXTRA_START_EPOCH_MS,System.currentTimeMillis()+600_000L)
 putExtra(RecordingScheduler.EXTRA_ACTION_TYPE,ScheduleActionType.ALARM.name)
}
suspend fun receiverRaces(root:File)=coroutineScope {
 val c=context(root); val repo=RecordingRepository.getInstance(c)
 val failures=mutableListOf<String>()
 fun expect(ok:Boolean,message:String){if(!ok) failures.add(message) else println("PASS $message")}
 for(action in listOf(RecordingScheduler.ACTION_RECORDING_ALARM,RecordingScheduler.ACTION_STOP_ALARM)) {
   for(edit in listOf(false,true)) {
     val id="receiver-$action-$edit"
     repo.saveRule(rule(id)); val receiver=RecordingReceiver()
     val gate=Gate(); c.testStore.receiverRead=gate
     receiver.onReceive(c,alarmIntent(id,action)); ReceiverMain.runCurrent()
     // Old production is now suspended AFTER the receiver captured its read.
     // Fixed production may finish atomically before this edit: both legal
     // orderings must preserve deletion and unrelated current fields.
     val readObserved=gate.entered.isCompleted
     if(edit) {
       val current=repo.getAllRules().first{it.id==id}
       repo.saveRule(current.copy(stationId="edited",stationName="Edited station",programTitle="New programme",startEpochMs=9000,endEpochMs=19000,enabled=false,actionType=ScheduleActionType.BOTH))
     } else repo.deleteRule(id)
     gate.release.complete(Unit); c.testStore.receiverRead=null; ReceiverMain.runCurrent()
     val actual=RecordingRepository(c).getAllRules().firstOrNull{it.id==id}
     if(edit) expect(actual?.let{it.executed && it.stationId=="edited" && it.stationName=="Edited station" && it.programTitle=="New programme" && it.startEpochMs==9000L && it.endEpochMs==19000L && !it.enabled && it.actionType==ScheduleActionType.BOTH}==true,"$action completion preserves field edits (read barrier=$readObserved): $actual")
     else expect(actual==null,"$action completion never resurrects deleted rule (read barrier=$readObserved)")
     expect(receiver.pendingResults.single().finished,"$action finishes async result")
     repo.deleteRule(id)
   }
 }
 // Also force the other ordering: edit/delete while delivery is queued,
 // before completion begins. Mark-by-ID must read the latest stored record.
 for(action in listOf(RecordingScheduler.ACTION_RECORDING_ALARM,RecordingScheduler.ACTION_STOP_ALARM)) {
   val key="queued-$action"; repo.saveRule(rule(key))
   val completion=RecordingReceiver(); completion.onReceive(c,alarmIntent(key,action))
   val edited=rule(key).copy(stationId="queued-edit",programTitle="Latest",enabled=false,selectedDaysOfWeek=listOf(2,4))
   repo.saveRule(edited); ReceiverMain.runCurrent()
   expect(RecordingRepository(c).getAllRules().first{it.id==key}==edited.copy(executed=true),"$action queued completion updates only executed in current record")
   repo.saveRule(rule(key)); completion.onReceive(c,alarmIntent(key,action)); repo.deleteRule(key); ReceiverMain.runCurrent()
   expect(RecordingRepository(c).getAllRules().none{it.id==key},"$action queued completion does not create missing rule")
 }
 // An already read recurring rule must not replace the most recent rule.
 val id="recurring-current"; repo.saveRule(rule(id).copy(repeat=RecordingRepeat.DAILY))
 val receiver=RecordingReceiver(); val gate=Gate(); c.testStore.receiverRead=gate
 receiver.onReceive(c,alarmIntent(id,RecordingScheduler.ACTION_RECORDING_ALARM)); ReceiverMain.runCurrent()
 val edited=repo.getAllRules().first{it.id==id}.copy(stationId="current",programTitle="Current fields",repeat=RecordingRepeat.WEEKDAYS)
 repo.saveRule(edited); gate.release.complete(Unit); c.testStore.receiverRead=null; ReceiverMain.runCurrent()
 expect(RecordingScheduler.scheduled[id]==edited,"recurring completion schedules current fields, not receiver snapshot")
 repo.deleteRule(id)
 // Block exactly inside the scheduler side effect, then request delete/disable
 // from a second repository. A mutex-free receiver schedules AFTER cancellation.
 for(delete in listOf(true,false)) {
   val key="reschedule-$delete"; repo.saveRule(rule(key).copy(repeat=RecordingRepeat.DAILY))
   val entered=java.util.concurrent.CountDownLatch(1); val release=java.util.concurrent.CountDownLatch(1)
   RecordingScheduler.onSchedule={r -> if(r.id==key){entered.countDown();check(release.await(5,java.util.concurrent.TimeUnit.SECONDS))}}
   val delivery=RecordingReceiver(); val intent=alarmIntent(key,RecordingScheduler.ACTION_RECORDING_ALARM)
   val minimumFrom=intent.getLongExtra(RecordingScheduler.EXTRA_START_EPOCH_MS,0L)+60_000L
   delivery.onReceive(c,intent)
   val worker=async(Dispatchers.IO){ReceiverMain.runCurrent()}
   try {
     check(withContext(Dispatchers.IO){entered.await(5,java.util.concurrent.TimeUnit.SECONDS)}){"receiver did not reach schedule barrier"}
     val change=async(start=CoroutineStart.UNDISPATCHED){if(delete) RecordingRepository(c).deleteRule(key) else RecordingRepository(c).toggleRule(key,false)}
     release.countDown(); worker.await(); change.await(); ReceiverMain.runCurrent()
     expect(!RecordingScheduler.scheduled.containsKey(key),"serialized recurring reschedule cannot undo ${if(delete) "delete" else "disable"}/cancel")
     expect(RecordingScheduler.calls.last{it.first.id==key}.second>=minimumFrom,"recurring reschedule preserves nextFrom lower bound")
     expect(delivery.pendingResults.single().finished,"recurring delivery finishes async result")
   } finally {release.countDown(); RecordingScheduler.onSchedule=null; worker.await()}
   repo.deleteRule(key)
 }
 val recurring="stop-recurring"; repo.saveRule(rule(recurring).copy(repeat=RecordingRepeat.DAILY))
 val calls=RecordingScheduler.calls.size; val stop=RecordingReceiver()
 stop.onReceive(c,alarmIntent(recurring,RecordingScheduler.ACTION_STOP_ALARM)); ReceiverMain.runCurrent()
 expect(RecordingScheduler.calls.size==calls,"stopping recurring alarm does not introduce rescheduling")
 expect(!repo.getAllRules().first{it.id==recurring}.executed,"stopping recurring alarm leaves executed unchanged")
 check(failures.isEmpty()){failures.joinToString("\n")}
}
