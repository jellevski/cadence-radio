package nl.jelle.radiomuziek.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests voor B5:
 * Valideert de serialisatie en deserialisatie van RecordingRule en lijsten van regels.
 */
class RecordingRuleTest {

    @Test
    fun testProgrammeRuleRoundTrip() {
        val original = RecordingRule(
            id = "rule_test_1",
            stationId = "radio-538",
            stationName = "Radio 538",
            programTitle = "LUCAS & STEVE \"Dance Show\", Live!",
            mode = RecordingMode.PROGRAMME,
            startEpochMs = 1793401200000L,
            endEpochMs = 1793404800000L,
            repeat = RecordingRepeat.ONCE
        )

        val json = RecordingRuleSerializer.serialize(original)
        assertNotNull("Serialisatie mag niet leeg zijn", json)

        val deserialized = RecordingRuleSerializer.deserialize(json)
        assertNotNull("Deserialisatie moet slagen", deserialized)

        assertEquals("ID moet gelijk zijn", original.id, deserialized?.id)
        assertEquals("StationId moet gelijk zijn", original.stationId, deserialized?.stationId)
        assertEquals("StationName moet gelijk zijn", original.stationName, deserialized?.stationName)
        assertEquals("ProgramTitle moet gelijk zijn", original.programTitle, deserialized?.programTitle)
        assertEquals("Mode moet PROGRAMME zijn", original.mode, deserialized?.mode)
        assertEquals("StartEpochMs moet gelijk zijn", original.startEpochMs, deserialized?.startEpochMs)
        assertEquals("EndEpochMs moet gelijk zijn", original.endEpochMs, deserialized?.endEpochMs)
        assertEquals("Repeat moet ONCE zijn", original.repeat, deserialized?.repeat)
    }

    @Test
    fun testTimerRuleWithNullProgramTitleRoundTrip() {
        val original = RecordingRule(
            id = "rule_test_2",
            stationId = "npo-radio-2",
            stationName = "NPO Radio 2",
            programTitle = null,
            mode = RecordingMode.TIMER,
            startEpochMs = 1793410000000L,
            endEpochMs = 1793417200000L,
            repeat = RecordingRepeat.DAILY
        )

        val json = RecordingRuleSerializer.serialize(original)
        val deserialized = RecordingRuleSerializer.deserialize(json)

        assertNotNull("Deserialisatie moet slagen", deserialized)
        assertNull("ProgramTitle moet null blijven", deserialized?.programTitle)
        assertEquals("Mode moet TIMER zijn", RecordingMode.TIMER, deserialized?.mode)
        assertEquals("Repeat moet DAILY zijn", RecordingRepeat.DAILY, deserialized?.repeat)
        assertEquals("StartEpochMs moet behouden blijven", original.startEpochMs, deserialized?.startEpochMs)
    }

    @Test
    fun testRuleListRoundTrip() {
        val rules = listOf(
            RecordingRule(
                id = "rule_a",
                stationId = "radio-10",
                stationName = "Radio 10",
                programTitle = "Top 4000",
                mode = RecordingMode.PROGRAMME,
                startEpochMs = 1000L,
                endEpochMs = 2000L,
                repeat = RecordingRepeat.ONCE
            ),
            RecordingRule(
                id = "rule_b",
                stationId = "sky-radio",
                stationName = "Sky Radio",
                programTitle = null,
                mode = RecordingMode.TIMER,
                startEpochMs = 3000L,
                endEpochMs = 4000L,
                repeat = RecordingRepeat.WEEKLY
            )
        )

        val json = RecordingRuleSerializer.serializeList(rules)
        val deserializedList = RecordingRuleSerializer.deserializeList(json)

        assertEquals("Aantal regels moet exact 2 zijn", 2, deserializedList.size)
        assertEquals(rules[0].id, deserializedList[0].id)
        assertEquals(rules[0].programTitle, deserializedList[0].programTitle)
        assertEquals(rules[1].id, deserializedList[1].id)
        assertNull(deserializedList[1].programTitle)
        assertEquals(RecordingRepeat.WEEKLY, deserializedList[1].repeat)
    }

    @Test
    fun testCorruptOrEmptyInputHandling() {
        assertNull("Null invoer moet null opleveren", RecordingRuleSerializer.deserialize(null))
        assertNull("Lege string moet null opleveren", RecordingRuleSerializer.deserialize(""))
        assertNull("Ongeldige JSON moet null opleveren", RecordingRuleSerializer.deserialize("niet json"))
        assertTrue("Lege lijst JSON levert lege lijst op", RecordingRuleSerializer.deserializeList("[]").isEmpty())
        assertTrue("Null lijst levert lege lijst op", RecordingRuleSerializer.deserializeList(null).isEmpty())
    }
}
