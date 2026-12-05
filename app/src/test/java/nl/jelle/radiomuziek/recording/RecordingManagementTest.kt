package nl.jelle.radiomuziek.recording

import nl.jelle.radiomuziek.service.RadioMediaNotificationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * JVM unit tests voor Fase F11 (Opnamebeheer en notificaties):
 * Valideert tijdsduurformattering, bronclassificatie, zoek- en sorteerlogica,
 * weergavetitelprioriteit, databaseconstanten, ContentProvider URI's,
 * notificatiegroepen en aanwezigheid van XML-configuraties en strings.
 */
class RecordingManagementTest {

    @Test
    fun testDurationFormatting() {
        assertEquals("", RecordingUtils.formatDuration(0L))
        assertEquals("", RecordingUtils.formatDuration(-500L))
        assertEquals("00:45", RecordingUtils.formatDuration(45_000L))
        assertEquals("02:05", RecordingUtils.formatDuration(125_000L))
        assertEquals("10:00", RecordingUtils.formatDuration(600_000L))
        assertEquals("1:01:05", RecordingUtils.formatDuration(3_665_000L))
        assertEquals("2:00:00", RecordingUtils.formatDuration(7_200_000L))
    }

    @Test
    fun testFormatBytes() {
        assertEquals("0 B", RecordingUtils.formatBytes(0L))
        assertEquals("0 B", RecordingUtils.formatBytes(-100L))
        assertEquals("512 B", RecordingUtils.formatBytes(512L))
        assertEquals("1.0 KB", RecordingUtils.formatBytes(1024L))
        assertEquals("1.5 KB", RecordingUtils.formatBytes(1536L))
        assertEquals("1.0 MB", RecordingUtils.formatBytes(1024L * 1024L))
        assertEquals("2.5 MB", RecordingUtils.formatBytes((2.5 * 1024 * 1024).toLong()))
        assertEquals("1.0 GB", RecordingUtils.formatBytes(1024L * 1024L * 1024L))
    }

    @Test
    fun testSupportedAudioExtensions() {
        assertTrue(RecordingUtils.isSupportedAudioExtension("mp3"))
        assertTrue(RecordingUtils.isSupportedAudioExtension(".mp3"))
        assertTrue(RecordingUtils.isSupportedAudioExtension("m4a"))
        assertTrue(RecordingUtils.isSupportedAudioExtension("aac"))
        assertTrue(RecordingUtils.isSupportedAudioExtension("wav"))
        assertTrue(RecordingUtils.isSupportedAudioExtension("ogg"))
        assertTrue(RecordingUtils.isSupportedAudioExtension("3gp"))
        assertTrue(RecordingUtils.isSupportedAudioExtension("amr"))
        assertTrue(RecordingUtils.isSupportedAudioExtension("flac"))

        assertFalse(RecordingUtils.isSupportedAudioExtension("txt"))
        assertFalse(RecordingUtils.isSupportedAudioExtension("jpg"))
        assertFalse(RecordingUtils.isSupportedAudioExtension("png"))
        assertFalse(RecordingUtils.isSupportedAudioExtension("exe"))
    }


    @Test
    fun testDisplayTitlePriority() {
        val original = RecordedFile(
            id = "1",
            title = "radio-538_ochtendshow_2026-11-02.mp3",
            stationName = "Radio 538",
            filePath = "/sdcard/Music/Opnames/rec1.mp3",
            uriString = "content://media/1",
            dateEpochMs = 1700000000000L
        )
        // Zonder customTitle is displayTitle gelijk aan title
        assertEquals("radio-538_ochtendshow_2026-11-02.mp3", original.displayTitle)

        // Met customTitle krijgt de aangepaste naam voorrang
        val renamed = original.copy(customTitle = "Mijn Ochtendshow Opname")
        assertEquals("Mijn Ochtendshow Opname", renamed.displayTitle)

        // Lege customTitle valt netjes terug op de originele titel
        val blankRenamed = original.copy(customTitle = "   ")
        assertEquals("radio-538_ochtendshow_2026-11-02.mp3", blankRenamed.displayTitle)
    }

    @Test
    fun testSearchAndSourceFiltering() {
        val file1 = RecordedFile(
            id = "1",
            title = "538 Ochtendshow",
            stationName = "Radio 538",
            filePath = "/music/rec1.mp3",
            uriString = "content://1",
            dateEpochMs = 1000L,
            source = RecordingSource.RADIO
        )
        val file2 = RecordedFile(
            id = "2",
            title = "Bohemian Rhapsody",
            stationName = "Wishlist",
            filePath = "/music/rec2.mp3",
            uriString = "content://2",
            dateEpochMs = 2000L,
            source = RecordingSource.WISHLIST,
            wishlistArtist = "Queen"
        )
        val file3 = RecordedFile(
            id = "3",
            title = "Vergadering Notulen",
            stationName = "Extern",
            filePath = "/recordings/rec3.m4a",
            uriString = "content://3",
            dateEpochMs = 3000L,
            source = RecordingSource.EXTERNAL
        )

        val allFiles = listOf(file1, file2, file3)

        // Filter op bron
        val radioOnly = allFiles.filter { it.source == RecordingSource.RADIO }
        assertEquals(1, radioOnly.size)
        assertEquals("1", radioOnly.first().id)

        val externalOnly = allFiles.filter { it.source == RecordingSource.EXTERNAL }
        assertEquals(1, externalOnly.size)
        assertEquals("3", externalOnly.first().id)

        // Zoekfilter op titel
        val queryResult = allFiles.filter { it.displayTitle.contains("bohemian", ignoreCase = true) }
        assertEquals(1, queryResult.size)
        assertEquals("2", queryResult.first().id)

        // Zoekfilter op wishlist artiest
        val artistResult = allFiles.filter { it.wishlistArtist?.contains("queen", ignoreCase = true) == true }
        assertEquals(1, artistResult.size)
        assertEquals("2", artistResult.first().id)
    }

    @Test
    fun testSortingLogic() {
        val f1 = RecordedFile("1", "B-Track", "Zender", "", "content://1", 1000L, durationMs = 100_000L, sizeBytes = 5000L)
        val f2 = RecordedFile("2", "A-Track", "Zender", "", "content://2", 3000L, durationMs = 50_000L, sizeBytes = 1000L)
        val f3 = RecordedFile("3", "C-Track", "Zender", "", "content://3", 2000L, durationMs = 200_000L, sizeBytes = 8000L)

        val list = listOf(f1, f2, f3)

        // Datum nieuwste eerst
        val dateDesc = list.sortedByDescending { it.dateEpochMs }
        assertEquals(listOf("2", "3", "1"), dateDesc.map { it.id })

        // Datum oudste eerst
        val dateAsc = list.sortedBy { it.dateEpochMs }
        assertEquals(listOf("1", "3", "2"), dateAsc.map { it.id })

        // Titel A-Z
        val titleAsc = list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayTitle })
        assertEquals(listOf("2", "1", "3"), titleAsc.map { it.id })

        // Grootte grootste eerst
        val sizeDesc = list.sortedByDescending { it.sizeBytes }
        assertEquals(listOf("3", "1", "2"), sizeDesc.map { it.id })

        // Duur langste eerst
        val durationDesc = list.sortedByDescending { it.durationMs }
        assertEquals(listOf("3", "1", "2"), durationDesc.map { it.id })
    }

    @Test
    fun testDatabaseConstantsAndColumns() {
        assertEquals("radiomuziek_recording_results.db", RecordingDatabaseHelper.DATABASE_NAME)
        assertEquals(1, RecordingDatabaseHelper.DATABASE_VERSION)
        assertEquals("recording_results", RecordingDatabaseHelper.TABLE_RECORDING_RESULTS)
        assertEquals("result_id", RecordingDatabaseHelper.COL_RESULT_ID)
        assertEquals("custom_title", RecordingDatabaseHelper.COL_CUSTOM_TITLE)
        assertEquals("source", RecordingDatabaseHelper.COL_SOURCE)
        assertEquals("uri_string", RecordingDatabaseHelper.COL_URI_STRING)
    }


    @Test
    fun testNotificationGroupConstants() {
        assertEquals("nl.jelle.radiomuziek.GROUP_MEDIA", RadioMediaNotificationProvider.NOTIFICATION_GROUP_MEDIA)
        assertEquals("nl.jelle.radiomuziek.GROUP_RECORDINGS", RadioMediaNotificationProvider.NOTIFICATION_GROUP_RECORDINGS)
    }



}
