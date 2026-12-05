package nl.jelle.radiomuziek.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

/**
 * JVM Unit tests voor de logica, sessiebeheer en bestandsnaamherkenning van Massa-opname (Fase F4).
 */
class MassRecordingLogicTest {

    @Before
    fun setUp() {
        MassRecordingManager.clear()
    }

    @Test
    fun testParseStationNameFromCatalogFilename() {
        // NPO Radio 1 (NOS)
        val npo1 = RecordingUtils.parseStationNameFromFilename("npo-radio-1-nos_massa_2026-11-01_2315.mp3")
        assertEquals("NPO Radio 1 (NOS)", npo1)

        // Radio 538
        val r538 = RecordingUtils.parseStationNameFromFilename("radio-538_massa_2026-11-01_2315.mp3")
        assertEquals("Radio 538", r538)

        // Sky Radio
        val sky = RecordingUtils.parseStationNameFromFilename("sky-radio_massa_2026-11-01_2315.mp3")
        assertEquals("Sky Radio", sky)

        // Qmusic
        val qmusic = RecordingUtils.parseStationNameFromFilename("qmusic_massa_2026-11-01_2315.mp3")
        assertEquals("Qmusic", qmusic)

        // Arrow Classic Rock
        val arrow = RecordingUtils.parseStationNameFromFilename("arrow-classic-rock_massa_2026-11-01_2315.mp3")
        assertEquals("Arrow Classic Rock", arrow)
    }

    @Test
    fun testParseStationNameFromCustomOrUnknownSlug() {
        // Zender niet in catalogus, maar slug wordt netjes geformatteerd met hoofdletters
        val custom = RecordingUtils.parseStationNameFromFilename("lokale-omroep-amsterdam_massa_2026-11-01_2315.mp3")
        assertEquals("Lokale Omroep Amsterdam", custom)

        // Zonder extensie
        val noExt = RecordingUtils.parseStationNameFromFilename("mijn-piraten-station_massa_2026-11-01_2315")
        assertEquals("Mijn Piraten Station", noExt)

        // Ongeldige slugs
        assertNull(RecordingUtils.parseStationNameFromFilename(""))
        assertNull(RecordingUtils.parseStationNameFromFilename("onbekend_timer_2026-11-01_2315.mp3"))
    }

    @Test
    fun testGenerateFilenameForMassRecording() {
        val ldt = LocalDateTime.of(2026, 11, 1, 23, 15)
        val epochMs = ldt.atZone(ZONE_AMSTERDAM).toInstant().toEpochMilli()

        val filename = RecordingUtils.generateFilename(
            stationName = "Sky Radio",
            programTitle = "massa",
            startEpochMs = epochMs,
            codecOrUrl = "MP3"
        )

        assertEquals("sky-radio_massa_2026-11-01_2315.mp3", filename)

        // AAC
        val filenameAac = RecordingUtils.generateFilename(
            stationName = "100% NL Liefde",
            programTitle = "massa",
            startEpochMs = epochMs,
            codecOrUrl = "AAC+"
        )

        assertEquals("100-nl-liefde_massa_2026-11-01_2315.aac", filenameAac)
    }

    @Test
    fun testMassRecordingManagerSessionLifecycle() {
        // 1. Beginstatus is leeg
        assertEquals(0, MassRecordingManager.state.value.activeCount)
        assertFalse(MassRecordingManager.state.value.isRecording)

        // 2. Start sessie
        MassRecordingManager.startSession(1000L)
        assertTrue(MassRecordingManager.state.value.isRecording)
        assertEquals(1000L, MassRecordingManager.state.value.startEpochMs)

        // 3. Voeg station 1 toe (CONNECTING)
        MassRecordingManager.updateStation(
            StationRecordingProgress(
                stationId = "radio-538",
                stationName = "Radio 538",
                status = StationRecordingStatus.CONNECTING,
                startEpochMs = 1000L
            )
        )
        assertEquals(1, MassRecordingManager.state.value.activeCount)
        assertTrue(MassRecordingManager.state.value.isStationActive("radio-538"))

        // 4. Update station 1 naar RECORDING en voeg station 2 toe
        MassRecordingManager.updateStation(
            StationRecordingProgress(
                stationId = "radio-538",
                stationName = "Radio 538",
                status = StationRecordingStatus.RECORDING,
                startEpochMs = 1000L,
                bytesRecorded = 1024L
            )
        )
        MassRecordingManager.updateStation(
            StationRecordingProgress(
                stationId = "sky-radio",
                stationName = "Sky Radio",
                status = StationRecordingStatus.RECORDING,
                startEpochMs = 1000L,
                bytesRecorded = 2048L
            )
        )
        assertEquals(2, MassRecordingManager.state.value.activeCount)
        assertEquals(3072L, MassRecordingManager.state.value.totalBytes)

        // 5. Update periodieke voortgang van station 1
        MassRecordingManager.updateProgress("radio-538", durationMs = 5000L, bytesRecorded = 8192L)
        val st1 = MassRecordingManager.state.value.getStation("radio-538")
        assertNotNull(st1)
        assertEquals(5000L, st1?.durationMs)
        assertEquals(8192L, st1?.bytesRecorded)
        assertEquals(10240L, MassRecordingManager.state.value.totalBytes)

        // 6. Stop station 1 individueel (station 2 blijft opnemen)
        MassRecordingManager.updateStation(
            st1!!.copy(status = StationRecordingStatus.STOPPED)
        )
        assertEquals(1, MassRecordingManager.state.value.activeCount)
        assertTrue(MassRecordingManager.state.value.isRecording)
        assertFalse(MassRecordingManager.state.value.isStationActive("radio-538"))
        assertTrue(MassRecordingManager.state.value.isStationActive("sky-radio"))

        // 7. Stop alles
        MassRecordingManager.stopAll()
        assertEquals(0, MassRecordingManager.state.value.activeCount)
        assertFalse(MassRecordingManager.state.value.isRecording)

        // 8. Clear
        MassRecordingManager.clear()
        assertTrue(MassRecordingManager.state.value.stations.isEmpty())
    }

    @Test
    fun testParallelErrorIsolation() {
        // Twee stations starten
        MassRecordingManager.updateStation(
            StationRecordingProgress(
                stationId = "st_success",
                stationName = "Station Succesvol",
                status = StationRecordingStatus.RECORDING,
                bytesRecorded = 50_000L
            )
        )
        MassRecordingManager.updateStation(
            StationRecordingProgress(
                stationId = "st_fail",
                stationName = "Station Gefaald",
                status = StationRecordingStatus.CONNECTING,
                bytesRecorded = 0L
            )
        )

        assertEquals(2, MassRecordingManager.state.value.activeCount)

        // Station 2 krijgt een netwerkfout (HTTP 503)
        MassRecordingManager.updateStation(
            StationRecordingProgress(
                stationId = "st_fail",
                stationName = "Station Gefaald",
                status = StationRecordingStatus.ERROR,
                bytesRecorded = 0L,
                errorMessage = "HTTP 503"
            )
        )

        // Succesvol station draait ongestoord door
        assertEquals(1, MassRecordingManager.state.value.activeCount)
        assertTrue(MassRecordingManager.state.value.isStationActive("st_success"))
        assertFalse(MassRecordingManager.state.value.isStationActive("st_fail"))
        assertEquals("HTTP 503", MassRecordingManager.state.value.getStation("st_fail")?.errorMessage)
    }
}
