package nl.jelle.radiomuziek.recording

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.alarm.AlarmRingHelper
import nl.jelle.radiomuziek.ui.AlarmRingActivity

/**
 * BroadcastReceiver die door AlarmManager wordt aangeroepen om een geplande radio-opname
 * en/of een radiowekker (AlarmRingActivity) te starten, alsmede snooze- en stopacties te verwerken.
 */
class RecordingReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "RecordingReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        Log.i(TAG, "onReceive ontvangen met action: $action")

        when (action) {
            RecordingScheduler.ACTION_RECORDING_ALARM -> {
                handleAlarmTrigger(context, intent)
            }
            RecordingScheduler.ACTION_SNOOZE_ALARM -> {
                handleSnoozeAction(context, intent)
            }
            RecordingScheduler.ACTION_STOP_ALARM -> {
                handleStopAction(context, intent)
            }
        }
    }

    private fun handleAlarmTrigger(context: Context, intent: Intent) {
        val ruleId = intent.getStringExtra(RecordingScheduler.EXTRA_RULE_ID) ?: return
        val stationId = intent.getStringExtra(RecordingScheduler.EXTRA_STATION_ID) ?: return
        val stationName = intent.getStringExtra(RecordingScheduler.EXTRA_STATION_NAME) ?: ""
        val programTitle = intent.getStringExtra(RecordingScheduler.EXTRA_PROGRAM_TITLE)
        val startEpochMs = intent.getLongExtra(RecordingScheduler.EXTRA_START_EPOCH_MS, System.currentTimeMillis())
        val endEpochMs = intent.getLongExtra(RecordingScheduler.EXTRA_END_EPOCH_MS, System.currentTimeMillis() + 3600_000L)
        val actionTypeStr = intent.getStringExtra(RecordingScheduler.EXTRA_ACTION_TYPE) ?: ScheduleActionType.RECORDING.name
        val actionType = try { ScheduleActionType.valueOf(actionTypeStr) } catch (_: Exception) { ScheduleActionType.RECORDING }

        // 1. Wekker functionaliteit (bij ALARM of BOTH): start het wekscherm en live radioweergave
        if (actionType == ScheduleActionType.ALARM || actionType == ScheduleActionType.BOTH) {
            AlarmRingHelper.startAlarmRing(
                context = context,
                ruleId = ruleId,
                stationId = stationId,
                stationName = stationName,
                programTitle = programTitle
            )
        }

        // 2. Opname functionaliteit (bij RECORDING of BOTH): start de achtergrond opnameservice
        if (actionType == ScheduleActionType.RECORDING || actionType == ScheduleActionType.BOTH) {
            val serviceIntent = Intent(context, RecordingService::class.java).apply {
                action = RecordingService.ACTION_START_RECORDING
                putExtra(RecordingService.EXTRA_RULE_ID, ruleId)
                putExtra(RecordingService.EXTRA_STATION_ID, stationId)
                putExtra(RecordingService.EXTRA_STATION_NAME, stationName)
                putExtra(RecordingService.EXTRA_PROGRAM_TITLE, programTitle)
                putExtra(RecordingService.EXTRA_START_EPOCH_MS, startEpochMs)
                putExtra(RecordingService.EXTRA_END_EPOCH_MS, endEpochMs)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }

        // 3. Status bijwerken & volgende uitvoering herplannen
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val repo = RecordingRepository.getInstance(context)
                val rule = repo.getAllRules().firstOrNull { it.id == ruleId }
                if (rule != null) {
                    if (rule.repeat == RecordingRepeat.ONCE) {
                        // Markeer als uitgevoerd zodat eenmalige wekkers niet blijven herstarten
                        repo.saveRule(rule.copy(executed = true))
                    } else {
                        // Plan de volgende toekomstige herhaling in via AlarmManager (minstens 1 minuut na het zojuist getriggerde tijdstip)
                        val nextFrom = maxOf(System.currentTimeMillis(), startEpochMs + 60_000L)
                        RecordingScheduler.scheduleRule(context, rule, fromEpochMs = nextFrom)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleSnoozeAction(context: Context, intent: Intent) {
        val ruleId = intent.getStringExtra(RecordingScheduler.EXTRA_RULE_ID) ?: ""
        val stationId = intent.getStringExtra(RecordingScheduler.EXTRA_STATION_ID) ?: ""
        val stationName = intent.getStringExtra(RecordingScheduler.EXTRA_STATION_NAME) ?: ""
        val programTitle = intent.getStringExtra(RecordingScheduler.EXTRA_PROGRAM_TITLE)
        val snoozeMinutes = intent.getIntExtra(RecordingScheduler.EXTRA_SNOOZE_MINUTES, 5)

        AlarmRingHelper.dismissAlarm(context)
        AlarmRingActivity.activeInstance?.finish()

        RecordingScheduler.scheduleSnooze(
            context = context,
            ruleId = ruleId,
            stationId = stationId,
            stationName = stationName,
            programTitle = programTitle,
            snoozeMinutes = snoozeMinutes
        )
    }

    private fun handleStopAction(context: Context, intent: Intent) {
        val ruleId = intent.getStringExtra(RecordingScheduler.EXTRA_RULE_ID) ?: ""
        AlarmRingHelper.dismissAlarm(context)
        AlarmRingActivity.activeInstance?.finish()

        if (ruleId.isNotBlank()) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    val repo = RecordingRepository.getInstance(context)
                    val rule = repo.getAllRules().firstOrNull { it.id == ruleId }
                    if (rule != null && rule.repeat == RecordingRepeat.ONCE) {
                        repo.saveRule(rule.copy(executed = true))
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
