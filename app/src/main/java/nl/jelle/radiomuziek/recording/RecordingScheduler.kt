package nl.jelle.radiomuziek.recording

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * Verantwoordelijk voor het berekenen van de volgende uitvoeringstijd in Europe/Amsterdam
 * en het inplannen van wekkers en opnameschema's via AlarmManager.
 */
object RecordingScheduler {

    const val ACTION_RECORDING_ALARM = "nl.jelle.radiomuziek.recording.ACTION_RECORDING_ALARM"
    const val ACTION_SNOOZE_ALARM = "nl.jelle.radiomuziek.recording.ACTION_SNOOZE_ALARM"
    const val ACTION_STOP_ALARM = "nl.jelle.radiomuziek.recording.ACTION_STOP_ALARM"

    const val EXTRA_RULE_ID = "extra_rule_id"
    const val EXTRA_STATION_ID = "extra_station_id"
    const val EXTRA_STATION_NAME = "extra_station_name"
    const val EXTRA_PROGRAM_TITLE = "extra_program_title"
    const val EXTRA_START_EPOCH_MS = "extra_start_epoch_ms"
    const val EXTRA_END_EPOCH_MS = "extra_end_epoch_ms"
    const val EXTRA_REPEAT = "extra_repeat"
    const val EXTRA_ACTION_TYPE = "extra_action_type"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"

    /**
     * Berekent de eerstvolgende (startEpochMs, endEpochMs) voor een regel na fromEpochMs.
     * Houdt rekening met de tijdzone Europe/Amsterdam en zomertijd-/wintertijdovergangen in maart en oktober.
     * Ondersteunt eenmalig, dagelijks, werkdagen (ma-vr), weekends (za-zo), wekelijks en aangepaste dagen.
     * Geeft null terug indien een eenmalige regel reeds verlopen is of als de regel uitgeschakeld is.
     */
    fun calculateNextExecution(
        rule: RecordingRule,
        fromEpochMs: Long,
        allowCurrent: Boolean = true
    ): Pair<Long, Long>? {
        if (!rule.enabled) return null

        val origStartZdt = Instant.ofEpochMilli(rule.startEpochMs).atZone(ZONE_AMSTERDAM)
        val durationMs = (rule.endEpochMs - rule.startEpochMs).coerceAtLeast(60_000L)
        val targetLocalTime = origStartZdt.toLocalTime()
        val origStartDate = origStartZdt.toLocalDate()

        return when (rule.repeat) {
            RecordingRepeat.ONCE -> {
                if (rule.executed) {
                    // Al gelopen (of gestart): een eenmalige regel mag niet opnieuw starten.
                    null
                } else if (rule.startEpochMs > fromEpochMs) {
                    Pair(rule.startEpochMs, rule.endEpochMs)
                } else if (allowCurrent && fromEpochMs < rule.endEpochMs) {
                    // Momenteel actief
                    Pair(rule.startEpochMs, rule.endEpochMs)
                } else {
                    null
                }
            }
            RecordingRepeat.DAILY -> {
                findNextRecurringExecution(
                    fromEpochMs = fromEpochMs,
                    startDate = origStartDate,
                    targetLocalTime = targetLocalTime,
                    durationMs = durationMs,
                    allowCurrent = allowCurrent,
                    dayFilter = { true }
                )
            }
            RecordingRepeat.WEEKDAYS -> {
                findNextRecurringExecution(
                    fromEpochMs = fromEpochMs,
                    startDate = origStartDate,
                    targetLocalTime = targetLocalTime,
                    durationMs = durationMs,
                    allowCurrent = allowCurrent,
                    dayFilter = { dayOfWeek -> dayOfWeek.value in 1..5 }
                )
            }
            RecordingRepeat.WEEKENDS -> {
                findNextRecurringExecution(
                    fromEpochMs = fromEpochMs,
                    startDate = origStartDate,
                    targetLocalTime = targetLocalTime,
                    durationMs = durationMs,
                    allowCurrent = allowCurrent,
                    dayFilter = { dayOfWeek -> dayOfWeek.value in 6..7 }
                )
            }
            RecordingRepeat.WEEKLY -> {
                val targetDayOfWeek = origStartZdt.dayOfWeek
                findNextRecurringExecution(
                    fromEpochMs = fromEpochMs,
                    startDate = origStartDate,
                    targetLocalTime = targetLocalTime,
                    durationMs = durationMs,
                    allowCurrent = allowCurrent,
                    dayFilter = { dayOfWeek -> dayOfWeek == targetDayOfWeek }
                )
            }
            RecordingRepeat.CUSTOM_DAYS -> {
                val daysSet = if (rule.selectedDaysOfWeek.isNotEmpty()) {
                    rule.selectedDaysOfWeek.toSet()
                } else {
                    setOf(origStartZdt.dayOfWeek.value)
                }
                findNextRecurringExecution(
                    fromEpochMs = fromEpochMs,
                    startDate = origStartDate,
                    targetLocalTime = targetLocalTime,
                    durationMs = durationMs,
                    allowCurrent = allowCurrent,
                    dayFilter = { dayOfWeek -> dayOfWeek.value in daysSet }
                )
            }
        }
    }

    private fun findNextRecurringExecution(
        fromEpochMs: Long,
        startDate: LocalDate,
        targetLocalTime: LocalTime,
        durationMs: Long,
        allowCurrent: Boolean,
        dayFilter: (DayOfWeek) -> Boolean
    ): Pair<Long, Long>? {
        val fromZdt = Instant.ofEpochMilli(fromEpochMs).atZone(ZONE_AMSTERDAM)
        val fromDate = fromZdt.toLocalDate()
        val baseDate = if (fromDate.isBefore(startDate)) startDate else fromDate

        for (offset in 0..366) {
            val candidateDate = baseDate.plusDays(offset.toLong())
            if (candidateDate.isBefore(startDate)) continue

            if (dayFilter(candidateDate.dayOfWeek)) {
                val candidateStart = candidateDate.atTime(targetLocalTime).atZone(ZONE_AMSTERDAM)
                val candidateStartMs = candidateStart.toInstant().toEpochMilli()
                val candidateEndMs = candidateStartMs + durationMs

                if (candidateStartMs > fromEpochMs) {
                    return Pair(candidateStartMs, candidateEndMs)
                } else if (allowCurrent && fromEpochMs < candidateEndMs) {
                    return Pair(candidateStartMs, candidateEndMs)
                }
            }
        }
        return null
    }

    /**
     * Controleert of de app exacte wekkers mag inplannen op Android 12+ (API 31+).
     */
    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /**
     * Plant een regel (wekker of opname) in via AlarmManager.
     */
    fun scheduleRule(
        context: Context,
        rule: RecordingRule,
        fromEpochMs: Long = System.currentTimeMillis()
    ) {
        if (!rule.enabled) return

        val now = fromEpochMs
        // Voor het plannen van een wekker via AlarmManager moet de starttijd strikt in de toekomst liggen
        val nextTimes = calculateNextExecution(rule, now, allowCurrent = false) ?: return
        val (startMs, endMs) = nextTimes

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, RecordingReceiver::class.java).apply {
            action = ACTION_RECORDING_ALARM
            putExtra(EXTRA_RULE_ID, rule.id)
            putExtra(EXTRA_STATION_ID, rule.stationId)
            putExtra(EXTRA_STATION_NAME, rule.stationName)
            putExtra(EXTRA_PROGRAM_TITLE, rule.programTitle)
            putExtra(EXTRA_START_EPOCH_MS, startMs)
            putExtra(EXTRA_END_EPOCH_MS, endMs)
            putExtra(EXTRA_REPEAT, rule.repeat.name)
            putExtra(EXTRA_ACTION_TYPE, rule.actionType.name)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            rule.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = canScheduleExactAlarms(context)
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, startMs, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, startMs, pendingIntent)
            }
        } catch (se: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, startMs, pendingIntent)
        }
    }

    /**
     * Plant een eenmalig snooze-alarm in voor over [snoozeMinutes] minuten.
     */
    fun scheduleSnooze(
        context: Context,
        ruleId: String,
        stationId: String,
        stationName: String,
        programTitle: String?,
        snoozeMinutes: Int = 5
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAtMs = System.currentTimeMillis() + (snoozeMinutes * 60_000L)
        val endMs = triggerAtMs + 3600_000L

        val intent = Intent(context, RecordingReceiver::class.java).apply {
            action = ACTION_RECORDING_ALARM
            putExtra(EXTRA_RULE_ID, ruleId)
            putExtra(EXTRA_STATION_ID, stationId)
            putExtra(EXTRA_STATION_NAME, stationName)
            putExtra(EXTRA_PROGRAM_TITLE, programTitle)
            putExtra(EXTRA_START_EPOCH_MS, triggerAtMs)
            putExtra(EXTRA_END_EPOCH_MS, endMs)
            putExtra(EXTRA_REPEAT, RecordingRepeat.ONCE.name)
            putExtra(EXTRA_ACTION_TYPE, ScheduleActionType.ALARM.name)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ruleId.hashCode() + 9999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = canScheduleExactAlarms(context)
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
            }
        } catch (se: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
        }
    }

    /**
     * Annuleert een geplande wekker voor een regel.
     */
    fun cancelRule(context: Context, ruleId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, RecordingReceiver::class.java).apply {
            action = ACTION_RECORDING_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ruleId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }

        // Annuleer ook eventuele snooze voor deze regel
        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            ruleId.hashCode() + 9999,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (snoozeIntent != null) {
            alarmManager.cancel(snoozeIntent)
            snoozeIntent.cancel()
        }
    }

    /**
     * Herplant alle actieve regels (bijvoorbeeld na herstart van het toestel via BootReceiver of bij app-start).
     */
    fun rescheduleAll(context: Context, rules: List<RecordingRule>) {
        for (rule in rules) {
            if (rule.enabled) {
                scheduleRule(context, rule)
            }
        }
    }
}
