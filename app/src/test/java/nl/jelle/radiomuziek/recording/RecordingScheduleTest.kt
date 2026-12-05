package nl.jelle.radiomuziek.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

/**
 * JVM unit tests voor B5:
 * Valideert de berekening van de volgende uitvoeringstijd voor ONCE, DAILY en WEEKLY
 * inclusief overgangen tussen zomertijd en wintertijd in maart en oktober.
 */
class RecordingScheduleTest {

    @Test
    fun testOnceFutureExecution() {
        val start = LocalDateTime.of(2026, 6, 1, 10, 0).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()
        val end = LocalDateTime.of(2026, 6, 1, 11, 0).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()

        val rule = RecordingRule(
            id = "rule_once_future",
            stationId = "radio-538",
            stationName = "Radio 538",
            programTitle = "Zomerhit",
            mode = RecordingMode.PROGRAMME,
            startEpochMs = start,
            endEpochMs = end,
            repeat = RecordingRepeat.ONCE
        )

        val checkTime = LocalDateTime.of(2026, 6, 1, 9, 30).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()
        val next = RecordingScheduler.calculateNextExecution(rule, checkTime)

        assertNotNull("Toekomstige eenmalige regel moet ingepland worden", next)
        assertEquals("Starttijd moet gelijk zijn", start, next?.first)
        assertEquals("Eindtijd moet gelijk zijn", end, next?.second)
    }

    @Test
    fun testOncePastExecutionReturnsNull() {
        val start = LocalDateTime.of(2026, 6, 1, 10, 0).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()
        val end = LocalDateTime.of(2026, 6, 1, 11, 0).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()

        val rule = RecordingRule(
            id = "rule_once_past",
            stationId = "radio-538",
            stationName = "Radio 538",
            programTitle = "Oud Programma",
            mode = RecordingMode.PROGRAMME,
            startEpochMs = start,
            endEpochMs = end,
            repeat = RecordingRepeat.ONCE
        )

        val checkTime = LocalDateTime.of(2026, 6, 1, 11, 30).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()
        val next = RecordingScheduler.calculateNextExecution(rule, checkTime)

        assertNull("Verlopen eenmalige regel mag geen volgende uitvoering hebben", next)
    }

    @Test
    fun testDailyExecutionDstMarchTransition() {
        // Zomertijdovergang in Nederland: laatste zondag van maart (29 maart 2026)
        // Klok gaat van 02:00 naar 03:00 (UTC+1 naar UTC+2).
        // Stel een dagelijkse regel in om 08:00 uur 's ochtends.
        val origStart = LocalDateTime.of(2026, 3, 28, 8, 0).atZone(ZONE_AMSTERDAM)
        val origEnd = LocalDateTime.of(2026, 3, 28, 9, 0).atZone(ZONE_AMSTERDAM)

        val rule = RecordingRule(
            id = "rule_daily_march",
            stationId = "npo-radio-2",
            stationName = "NPO Radio 2",
            programTitle = "Ochtendshow",
            mode = RecordingMode.TIMER,
            startEpochMs = origStart.toInstant().toEpochMilli(),
            endEpochMs = origEnd.toInstant().toEpochMilli(),
            repeat = RecordingRepeat.DAILY
        )

        // Controleer op zaterdag 28 maart om 12:00 (na de uitzending van vandaag)
        val checkTime = LocalDateTime.of(2026, 3, 28, 12, 0).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()
        val next = RecordingScheduler.calculateNextExecution(rule, checkTime)

        assertNotNull("Volgende uitvoering moet berekend worden", next)
        val nextZdt = Instant.ofEpochMilli(next!!.first).atZone(ZONE_AMSTERDAM)

        assertEquals("Volgende uitvoering moet op zondag 29 maart zijn", 29, nextZdt.dayOfMonth)
        assertEquals("Volgende uitvoering moet in maart zijn", 3, nextZdt.monthValue)
        assertEquals("Lokale tijd moet exact 08:00 blijven ondanks zomertijdwissel", 8, nextZdt.hour)
        assertEquals("Minuut moet 00 zijn", 0, nextZdt.minute)
        assertEquals("Zone offset op 29 maart 08:00 moet UTC+2 (zomertijd) zijn", ZoneOffset.ofHours(2), nextZdt.offset)
    }

    @Test
    fun testDailyExecutionDstOctoberTransition() {
        // Wintertijdovergang in Nederland: laatste zondag van oktober (25 oktober 2026)
        // Klok gaat van 03:00 naar 02:00 (UTC+2 naar UTC+1).
        // Stel een dagelijkse regel in om 08:00 uur 's ochtends.
        val origStart = LocalDateTime.of(2026, 10, 24, 8, 0).atZone(ZONE_AMSTERDAM)
        val origEnd = LocalDateTime.of(2026, 10, 24, 9, 0).atZone(ZONE_AMSTERDAM)

        val rule = RecordingRule(
            id = "rule_daily_october",
            stationId = "npo-radio-1-nos",
            stationName = "NPO Radio 1",
            programTitle = "Nieuwsshow",
            mode = RecordingMode.TIMER,
            startEpochMs = origStart.toInstant().toEpochMilli(),
            endEpochMs = origEnd.toInstant().toEpochMilli(),
            repeat = RecordingRepeat.DAILY
        )

        // Controleer op zaterdag 24 oktober om 15:00 (na de uitzending van zaterdag)
        val checkTime = LocalDateTime.of(2026, 10, 24, 15, 0).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()
        val next = RecordingScheduler.calculateNextExecution(rule, checkTime)

        assertNotNull("Volgende uitvoering moet berekend worden", next)
        val nextZdt = Instant.ofEpochMilli(next!!.first).atZone(ZONE_AMSTERDAM)

        assertEquals("Volgende uitvoering moet op zondag 25 oktober zijn", 25, nextZdt.dayOfMonth)
        assertEquals("Volgende uitvoering moet in oktober zijn", 10, nextZdt.monthValue)
        assertEquals("Lokale tijd moet exact 08:00 blijven ondanks wintertijdwissel", 8, nextZdt.hour)
        assertEquals("Minuut moet 00 zijn", 0, nextZdt.minute)
        assertEquals("Zone offset op 25 oktober 08:00 moet UTC+1 (wintertijd) zijn", ZoneOffset.ofHours(1), nextZdt.offset)
    }

    @Test
    fun testWeeklyExecutionJumpsToNextWeek() {
        // Woensdag 14 oktober 2026 om 20:00
        val origStart = LocalDateTime.of(2026, 10, 14, 20, 0).atZone(ZONE_AMSTERDAM)
        val origEnd = LocalDateTime.of(2026, 10, 14, 22, 0).atZone(ZONE_AMSTERDAM)

        val rule = RecordingRule(
            id = "rule_weekly",
            stationId = "radio-538",
            stationName = "Radio 538",
            programTitle = "Dance Department",
            mode = RecordingMode.PROGRAMME,
            startEpochMs = origStart.toInstant().toEpochMilli(),
            endEpochMs = origEnd.toInstant().toEpochMilli(),
            repeat = RecordingRepeat.WEEKLY
        )

        // Controleer op donderdag 15 oktober (dag na woensdag)
        val checkTime = LocalDateTime.of(2026, 10, 15, 10, 0).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()
        val next = RecordingScheduler.calculateNextExecution(rule, checkTime)

        assertNotNull("Wekelijkse regel moet volgende woensdag inplannen", next)
        val nextZdt = Instant.ofEpochMilli(next!!.first).atZone(ZONE_AMSTERDAM)

        assertEquals("Moet volgende week woensdag 21 oktober zijn", 21, nextZdt.dayOfMonth)
        assertEquals("Uur moet exact 20:00 zijn", 20, nextZdt.hour)
        assertEquals("Minuut moet 00 zijn", 0, nextZdt.minute)
        assertEquals("Duur moet behouden blijven (2 uur)", 2 * 3600_000L, next.second - next.first)
    }

    /**
     * Regressietest: een eenmalige regel die al gestart is mag NOOIT opnieuw ingepland worden.
     * Zonder deze regel herstartte elke app-start de opname (start in het verleden, einde in de
     * toekomst) en bleef de regel eeuwig onder "Geplande opnames" staan.
     */
    @Test
    fun executedOnceRuleIsNotRescheduled() {
        val start = LocalDateTime.of(2026, 10, 31, 22, 54).atZone(ZONE_AMSTERDAM)
        val end = start.plusMinutes(15)
        val rule = RecordingRule(
            id = "rule_once",
            stationId = "npo-radio-2",
            stationName = "NPO Radio 2",
            programTitle = "Timer",
            mode = RecordingMode.TIMER,
            startEpochMs = start.toInstant().toEpochMilli(),
            endEpochMs = end.toInstant().toEpochMilli(),
            repeat = RecordingRepeat.ONCE
        )

        // Midden in het opnamevenster, nog niet uitgevoerd -> moet (eenmalig) actief zijn
        val duringWindow = start.plusMinutes(5).toInstant().toEpochMilli()
        assertNotNull("Onuitgevoerde regel mag actief zijn",
            RecordingScheduler.calculateNextExecution(rule, duringWindow))

        // Zodra hij als uitgevoerd gemarkeerd is, mag er niets meer ingepland worden
        assertNull("Uitgevoerde eenmalige regel mag niet opnieuw starten",
            RecordingScheduler.calculateNextExecution(rule.copy(executed = true), duringWindow))
        assertNull("Ook na het venster niets inplannen",
            RecordingScheduler.calculateNextExecution(rule.copy(executed = true), end.toInstant().toEpochMilli() + 1000))
    }

    /** De uitgevoerd-status moet de opslag overleven (serialisatie round-trip). */
    @Test
    fun executedFlagSurvivesSerialization() {
        val rule = RecordingRule(
            id = "rule_flags",
            stationId = "radio-538",
            stationName = "Radio 538",
            programTitle = null,
            mode = RecordingMode.TIMER,
            startEpochMs = 1_800_000_000_000L,
            endEpochMs = 1_800_000_600_000L,
            repeat = RecordingRepeat.ONCE,
            executed = true
        )
        val restored = RecordingRuleSerializer.deserialize(RecordingRuleSerializer.serialize(rule))
        assertNotNull(restored)
        assertEquals(true, restored!!.executed)
    }

    /**
     * Fase F8: Valideert WEEKDAYS herhaling (maandag t/m vrijdag).
     * Op vrijdagmiddag na de uitzending moet de volgende wekker op maandagochtend vallen (zaterdag en zondag overslaan).
     */
    @Test
    fun testWeekdaysScheduleSkipsWeekend() {
        // Vrijdag 6 november 2026, wekker om 07:00 uur
        val origStart = LocalDateTime.of(2026, 11, 6, 7, 0).atZone(ZONE_AMSTERDAM)
        val origEnd = LocalDateTime.of(2026, 11, 6, 8, 0).atZone(ZONE_AMSTERDAM)

        val rule = RecordingRule(
            id = "rule_weekdays_friday",
            stationId = "npo-radio-1",
            stationName = "NPO Radio 1",
            programTitle = "Ochtendwekker",
            mode = RecordingMode.TIMER,
            startEpochMs = origStart.toInstant().toEpochMilli(),
            endEpochMs = origEnd.toInstant().toEpochMilli(),
            repeat = RecordingRepeat.WEEKDAYS,
            actionType = ScheduleActionType.ALARM
        )

        // Controleer op vrijdag 6 november om 12:00 uur (uitzending van vandaag al geweest)
        val checkTime = LocalDateTime.of(2026, 11, 6, 12, 0).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()
        val next = RecordingScheduler.calculateNextExecution(rule, checkTime)

        assertNotNull("Volgende werkdag moet berekend worden", next)
        val nextZdt = Instant.ofEpochMilli(next!!.first).atZone(ZONE_AMSTERDAM)

        // Moet maandag 9 november om 07:00 uur zijn
        assertEquals("Volgende datum moet maandag 9 november zijn", 9, nextZdt.dayOfMonth)
        assertEquals("Maand moet november zijn", 11, nextZdt.monthValue)
        assertEquals("Uur moet 07:00 zijn", 7, nextZdt.hour)
        assertEquals("Minuut moet 00 zijn", 0, nextZdt.minute)
    }

    /**
     * Fase F8: Valideert WEEKENDS herhaling (zaterdag en zondag).
     * Op zondagmiddag moet de volgende wekker op zaterdagochtend vallen (maandag t/m vrijdag overslaan).
     */
    @Test
    fun testWeekendsScheduleSkipsWeekdays() {
        // Zondag 8 november 2026, wekker om 09:30 uur
        val origStart = LocalDateTime.of(2026, 11, 8, 9, 30).atZone(ZONE_AMSTERDAM)
        val origEnd = LocalDateTime.of(2026, 11, 8, 10, 30).atZone(ZONE_AMSTERDAM)

        val rule = RecordingRule(
            id = "rule_weekends_sunday",
            stationId = "sky-radio",
            stationName = "Sky Radio",
            programTitle = "Weekendwekker",
            mode = RecordingMode.TIMER,
            startEpochMs = origStart.toInstant().toEpochMilli(),
            endEpochMs = origEnd.toInstant().toEpochMilli(),
            repeat = RecordingRepeat.WEEKENDS,
            actionType = ScheduleActionType.ALARM
        )

        // Controleer op zondag 8 november om 14:00 uur
        val checkTime = LocalDateTime.of(2026, 11, 8, 14, 0).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()
        val next = RecordingScheduler.calculateNextExecution(rule, checkTime)

        assertNotNull("Volgende weekenddag moet berekend worden", next)
        val nextZdt = Instant.ofEpochMilli(next!!.first).atZone(ZONE_AMSTERDAM)

        // Moet zaterdag 14 november om 09:30 uur zijn
        assertEquals("Volgende datum moet zaterdag 14 november zijn", 14, nextZdt.dayOfMonth)
        assertEquals("Uur moet 09:30 zijn", 9, nextZdt.hour)
        assertEquals("Minuut moet 30 zijn", 30, nextZdt.minute)
    }

    /**
     * Fase F8: Valideert CUSTOM_DAYS herhaling (bijv. dinsdag en donderdag).
     */
    @Test
    fun testCustomDaysSchedule() {
        // Dinsdag 10 november 2026, 15:00 uur
        val origStart = LocalDateTime.of(2026, 11, 10, 15, 0).atZone(ZONE_AMSTERDAM)
        val origEnd = LocalDateTime.of(2026, 11, 10, 16, 0).atZone(ZONE_AMSTERDAM)

        val rule = RecordingRule(
            id = "rule_custom_days",
            stationId = "radio-538",
            stationName = "Radio 538",
            programTitle = "Middagprogramma",
            mode = RecordingMode.TIMER,
            startEpochMs = origStart.toInstant().toEpochMilli(),
            endEpochMs = origEnd.toInstant().toEpochMilli(),
            repeat = RecordingRepeat.CUSTOM_DAYS,
            selectedDaysOfWeek = listOf(2, 4) // Dinsdag (2) en Donderdag (4)
        )

        // Controleer op dinsdag 10 november om 17:00 (na de uitzending van dinsdag)
        val checkAfterTuesday = LocalDateTime.of(2026, 11, 10, 17, 0).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()
        val nextAfterTuesday = RecordingScheduler.calculateNextExecution(rule, checkAfterTuesday)

        assertNotNull("Volgende aangepaste dag moet donderdag zijn", nextAfterTuesday)
        val zdtThursday = Instant.ofEpochMilli(nextAfterTuesday!!.first).atZone(ZONE_AMSTERDAM)
        assertEquals("Moet donderdag 12 november zijn", 12, zdtThursday.dayOfMonth)
        assertEquals("Uur moet 15 zijn", 15, zdtThursday.hour)

        // Controleer op donderdag 12 november om 17:00 (na de uitzending van donderdag)
        val checkAfterThursday = LocalDateTime.of(2026, 11, 12, 17, 0).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()
        val nextAfterThursday = RecordingScheduler.calculateNextExecution(rule, checkAfterThursday)

        assertNotNull("Volgende aangepaste dag na donderdag moet dinsdag 17 nov zijn", nextAfterThursday)
        val zdtNextTuesday = Instant.ofEpochMilli(nextAfterThursday!!.first).atZone(ZONE_AMSTERDAM)
        assertEquals("Moet dinsdag 17 november zijn", 17, zdtNextTuesday.dayOfMonth)
    }

    /**
     * Fase F8: Valideert dat uitgeschakelde regels (enabled = false) null teruggeven.
     */
    @Test
    fun testDisabledRuleReturnsNull() {
        val origStart = LocalDateTime.of(2026, 11, 10, 8, 0).atZone(ZONE_AMSTERDAM)
        val rule = RecordingRule(
            id = "rule_disabled",
            stationId = "npo-radio-2",
            stationName = "NPO Radio 2",
            mode = RecordingMode.TIMER,
            startEpochMs = origStart.toInstant().toEpochMilli(),
            endEpochMs = origStart.plusHours(1).toInstant().toEpochMilli(),
            repeat = RecordingRepeat.DAILY,
            enabled = false
        )

        val checkTime = LocalDateTime.of(2026, 11, 10, 7, 0).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()
        val next = RecordingScheduler.calculateNextExecution(rule, checkTime)
        assertNull("Uitgeschakelde regel mag geen volgende uitvoering hebben", next)
    }

    /**
     * Fase F8: Valideert serialisatie en deserialisatie van ScheduleActionType (ALARM, BOTH, RECORDING)
     * inclusief selectedDaysOfWeek en enabled status.
     */
    @Test
    fun testActionTypeAndDaysSerialization() {
        val alarmRule = RecordingRule(
            id = "rule_alarm_f8",
            stationId = "npo-radio-1",
            stationName = "NPO Radio 1",
            programTitle = "Ochtendwekker",
            mode = RecordingMode.TIMER,
            startEpochMs = 1793400000000L,
            endEpochMs = 1793403600000L,
            repeat = RecordingRepeat.WEEKDAYS,
            actionType = ScheduleActionType.ALARM,
            selectedDaysOfWeek = listOf(1, 2, 3, 4, 5),
            enabled = true
        )
        val jsonAlarm = RecordingRuleSerializer.serialize(alarmRule)
        val restoredAlarm = RecordingRuleSerializer.deserialize(jsonAlarm)
        assertNotNull(restoredAlarm)
        assertEquals(ScheduleActionType.ALARM, restoredAlarm?.actionType)
        assertEquals(listOf(1, 2, 3, 4, 5), restoredAlarm?.selectedDaysOfWeek)
        assertEquals(true, restoredAlarm?.enabled)

        val bothRule = alarmRule.copy(
            id = "rule_both_f8",
            actionType = ScheduleActionType.BOTH,
            repeat = RecordingRepeat.CUSTOM_DAYS,
            selectedDaysOfWeek = listOf(2, 4, 6)
        )
        val jsonBoth = RecordingRuleSerializer.serialize(bothRule)
        val restoredBoth = RecordingRuleSerializer.deserialize(jsonBoth)
        assertNotNull(restoredBoth)
        assertEquals(ScheduleActionType.BOTH, restoredBoth?.actionType)
        assertEquals(listOf(2, 4, 6), restoredBoth?.selectedDaysOfWeek)
    }

    /**
     * Fase F8: Valideert dat herplanning na het afgaan van een wekker (met fromEpochMs >= startEpochMs + 60s)
     * de volgende geldige dag selecteert en niet opnieuw het huidige tijdstip kiest.
     */
    @Test
    fun testReschedulingNextSlotSkipsJustFiredTime() {
        // Maandag 9 november 2026, 07:00
        val mondayStart = LocalDateTime.of(2026, 11, 9, 7, 0).atZone(ZONE_AMSTERDAM)
        val mondayEnd = LocalDateTime.of(2026, 11, 9, 8, 0).atZone(ZONE_AMSTERDAM)

        val rule = RecordingRule(
            id = "rule_daily_reschedule",
            stationId = "radio-538",
            stationName = "Radio 538",
            programTitle = "Wekker",
            mode = RecordingMode.TIMER,
            startEpochMs = mondayStart.toInstant().toEpochMilli(),
            endEpochMs = mondayEnd.toInstant().toEpochMilli(),
            repeat = RecordingRepeat.DAILY,
            actionType = ScheduleActionType.ALARM
        )

        // Wekker gaat af om 07:00:00. Herplanning gebeurt met fromEpochMs = startMs + 60_000L (07:01)
        val triggerTimeMs = mondayStart.toInstant().toEpochMilli()
        val rescheduleFrom = triggerTimeMs + 60_000L
        val next = RecordingScheduler.calculateNextExecution(rule, rescheduleFrom, allowCurrent = false)

        assertNotNull("Volgende herhaling moet ingepland worden", next)
        val nextZdt = Instant.ofEpochMilli(next!!.first).atZone(ZONE_AMSTERDAM)
        assertEquals("Volgende datum moet dinsdag 10 november zijn", 10, nextZdt.dayOfMonth)
        assertEquals("Uur moet 07:00 blijven", 7, nextZdt.hour)
        assertEquals("Minuut moet 00 blijven", 0, nextZdt.minute)
    }

    /**
     * Fase F8: Valideert het inplannen van een eenmalige wekker of opname op een specifieke toekomstige kalenderdatum.
     */
    @Test
    fun testOnceFutureDateExecution() {
        // Zondag 20 december 2026, 14:30
        val targetDate = LocalDateTime.of(2026, 12, 20, 14, 30).atZone(ZONE_AMSTERDAM)
        val startMs = targetDate.toInstant().toEpochMilli()
        val endMs = startMs + (45 * 60_000L) // 45 minuten duur

        val rule = RecordingRule(
            id = "rule_once_future_date",
            stationId = "sky-radio",
            stationName = "Sky Radio",
            programTitle = "Kerstspecial",
            mode = RecordingMode.TIMER,
            startEpochMs = startMs,
            endEpochMs = endMs,
            repeat = RecordingRepeat.ONCE,
            actionType = ScheduleActionType.BOTH
        )

        val checkTime = LocalDateTime.of(2026, 11, 2, 10, 0).atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()
        val next = RecordingScheduler.calculateNextExecution(rule, checkTime)

        assertNotNull("Toekomstige datum moet correct gepland worden", next)
        assertEquals("Starttijd moet exact 20 dec 14:30 zijn", startMs, next?.first)
        assertEquals("Duur moet exact 45 minuten zijn", 45 * 60_000L, next!!.second - next.first)
    }
}
