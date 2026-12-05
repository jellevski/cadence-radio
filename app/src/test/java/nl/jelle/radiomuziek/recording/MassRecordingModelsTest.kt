package nl.jelle.radiomuziek.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM Unit tests voor de modellen en managers van Fase F4 (Massa-opname).
 */
class MassRecordingModelsTest {

    @Test
    fun testInitialMassRecordingState() {
        val state = MassRecordingState()
        assertFalse(state.isRecording)
        assertEquals(0, state.activeCount)
        assertEquals(0L, state.totalBytes)
        assertEquals(0L, state.startEpochMs)
        assertTrue(state.stations.isEmpty())
        assertNull(state.getStation("non_existing"))
        assertFalse(state.isStationActive("non_existing"))
    }

    @Test
    fun testActiveCountAndTotalBytesCalculation() {
        val stations = mapOf(
            "station1" to StationRecordingProgress(
                stationId = "station1",
                stationName = "NPO Radio 1",
                status = StationRecordingStatus.RECORDING,
                bytesRecorded = 2_000_000L,
                durationMs = 120_000L
            ),
            "station2" to StationRecordingProgress(
                stationId = "station2",
                stationName = "Sky Radio",
                status = StationRecordingStatus.CONNECTING,
                bytesRecorded = 500_000L,
                durationMs = 30_000L
            ),
            "station3" to StationRecordingProgress(
                stationId = "station3",
                stationName = "Radio 538",
                status = StationRecordingStatus.STOPPED,
                bytesRecorded = 5_000_000L,
                durationMs = 300_000L
            ),
            "station4" to StationRecordingProgress(
                stationId = "station4",
                stationName = "Qmusic",
                status = StationRecordingStatus.ERROR,
                bytesRecorded = 0L,
                errorMessage = "HTTP 404"
            )
        )

        val state = MassRecordingState(
            isRecording = true,
            startEpochMs = 1000L,
            stations = stations
        )

        // Alleen RECORDING en CONNECTING tellen als actief (station1 en station2)
        assertEquals(2, state.activeCount)
        // totalBytes is de som van alle stations (2M + 0.5M + 5M + 0 = 7.5M)
        assertEquals(7_500_000L, state.totalBytes)

        assertTrue(state.isStationActive("station1"))
        assertTrue(state.isStationActive("station2"))
        assertFalse(state.isStationActive("station3"))
        assertFalse(state.isStationActive("station4"))
        assertFalse(state.isStationActive("unknown"))

        assertNotNull(state.getStation("station1"))
        assertEquals("NPO Radio 1", state.getStation("station1")?.stationName)
    }

    @Test
    fun testFormatDuration() {
        assertEquals("00:00", MassRecordingManager.formatDuration(0L))
        assertEquals("00:00", MassRecordingManager.formatDuration(-500L))
        assertEquals("00:05", MassRecordingManager.formatDuration(5_000L))
        assertEquals("00:45", MassRecordingManager.formatDuration(45_000L))
        assertEquals("01:00", MassRecordingManager.formatDuration(60_000L))
        assertEquals("02:05", MassRecordingManager.formatDuration(125_000L))
        assertEquals("59:59", MassRecordingManager.formatDuration(3599_000L))
        assertEquals("01:00:00", MassRecordingManager.formatDuration(3600_000L))
        assertEquals("01:01:05", MassRecordingManager.formatDuration(3665_000L))
        assertEquals("02:15:30", MassRecordingManager.formatDuration(8130_000L))
    }

    @Test
    fun testFormatBytes() {
        assertEquals("0 B", MassRecordingManager.formatBytes(0L))
        assertEquals("0 B", MassRecordingManager.formatBytes(-100L))
        assertEquals("512 B", MassRecordingManager.formatBytes(512L))
        assertEquals("1.0 KB", MassRecordingManager.formatBytes(1024L))
        assertEquals("1.5 KB", MassRecordingManager.formatBytes(1536L))
        assertEquals("1.0 MB", MassRecordingManager.formatBytes(1024L * 1024L))
        assertEquals("2.5 MB", MassRecordingManager.formatBytes((2.5 * 1024 * 1024).toLong()))
        assertEquals("10.0 MB", MassRecordingManager.formatBytes(10L * 1024L * 1024L))
    }
}
