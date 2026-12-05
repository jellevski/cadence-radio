package nl.jelle.radiomuziek.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime

/**
 * JVM unit tests voor EpgTimeFormatter helpers:
 * - formatRange(startMs, endMs) formatteert naar "HH:mm - HH:mm" in Europe/Amsterdam, inclusief middernacht.
 * - isNow(startMs, endMs, nowMs) evalueert true binnen het interval en false ervoor/erna.
 * Geen afhankelijkheid van systeemtijd of Android-framework.
 */
class EpgTimeFormatterTest {

    @Test
    fun testFormatRangeDaytime() {
        // Vaste tijdstippen 14:00 - 16:00 in Europe/Amsterdam
        val startZdt = ZonedDateTime.of(2026, 11, 15, 14, 0, 0, 0, ZONE_AMSTERDAM)
        val endZdt = ZonedDateTime.of(2026, 11, 15, 16, 0, 0, 0, ZONE_AMSTERDAM)
        val startMs = startZdt.toInstant().toEpochMilli()
        val endMs = endZdt.toInstant().toEpochMilli()

        val formatted = EpgTimeFormatter.formatRange(startMs, endMs)
        assertEquals("14:00 - 16:00", formatted)
    }

    @Test
    fun testFormatRangeMidnightBoundary() {
        // Grensgeval rond middernacht: 23:30 - 00:30 in Europe/Amsterdam
        val startZdt = ZonedDateTime.of(2026, 11, 15, 23, 30, 0, 0, ZONE_AMSTERDAM)
        val endZdt = ZonedDateTime.of(2026, 11, 16, 0, 30, 0, 0, ZONE_AMSTERDAM)
        val startMs = startZdt.toInstant().toEpochMilli()
        val endMs = endZdt.toInstant().toEpochMilli()

        val formatted = EpgTimeFormatter.formatRange(startMs, endMs)
        assertEquals("23:30 - 00:30", formatted)
    }

    @Test
    fun testFormatRangeDaylightSavingTime() {
        // Zomertijd (CEST, UTC+2): 14:00 - 16:00
        val startZdt = ZonedDateTime.of(2026, 7, 15, 14, 0, 0, 0, ZONE_AMSTERDAM)
        val endZdt = ZonedDateTime.of(2026, 7, 15, 16, 0, 0, 0, ZONE_AMSTERDAM)
        val startMs = startZdt.toInstant().toEpochMilli()
        val endMs = endZdt.toInstant().toEpochMilli()

        val formatted = EpgTimeFormatter.formatRange(startMs, endMs)
        assertEquals("14:00 - 16:00", formatted)
    }

    @Test
    fun testIsNow() {
        val startZdt = ZonedDateTime.of(2026, 11, 15, 14, 0, 0, 0, ZONE_AMSTERDAM)
        val endZdt = ZonedDateTime.of(2026, 11, 15, 16, 0, 0, 0, ZONE_AMSTERDAM)
        val startMs = startZdt.toInstant().toEpochMilli()
        val endMs = endZdt.toInstant().toEpochMilli()

        // Vóór het tijdvak: false
        assertFalse("Vóór starttijd moet false zijn", EpgTimeFormatter.isNow(startMs, endMs, startMs - 1L))
        assertFalse("Ruim vóór starttijd moet false zijn", EpgTimeFormatter.isNow(startMs, endMs, startMs - 60_000L))

        // Precies op starttijd en binnen het tijdvak: true
        assertTrue("Precies op starttijd moet true zijn", EpgTimeFormatter.isNow(startMs, endMs, startMs))
        assertTrue("Net na starttijd moet true zijn", EpgTimeFormatter.isNow(startMs, endMs, startMs + 1000L))
        assertTrue("Halverwege moet true zijn", EpgTimeFormatter.isNow(startMs, endMs, (startMs + endMs) / 2))
        assertTrue("Vlak voor eindtijd moet true zijn", EpgTimeFormatter.isNow(startMs, endMs, endMs - 1L))

        // Precies op eindtijd en erna: false
        assertFalse("Precies op eindtijd moet false zijn", EpgTimeFormatter.isNow(startMs, endMs, endMs))
        assertFalse("Na eindtijd moet false zijn", EpgTimeFormatter.isNow(startMs, endMs, endMs + 1L))
        assertFalse("Ruim na eindtijd moet false zijn", EpgTimeFormatter.isNow(startMs, endMs, endMs + 60_000L))
    }
}
