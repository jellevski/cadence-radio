package nl.jelle.radiomuziek.service

import nl.jelle.radiomuziek.data.RadioCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * JVM unit tests voor Fase F10: Android Auto integratie.
 * Valideert de automotive-metadata, AndroidManifest-declaraties, intent-filters,
 * mediacategorie-constanten, pagineringslogica, zender-prefixafhandeling en strings.xml definities.
 */
class AndroidAutoMediaTest {

    private fun findProjectFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app/$relativePath"),
            File("../$relativePath")
        )
        return candidates.firstOrNull { it.exists() }
            ?: throw IllegalStateException("Bestand niet gevonden: $relativePath")
    }

    @Test
    fun testAutomotiveAppDescXmlStructure() {
        val file = findProjectFile("src/main/res/xml/automotive_app_desc.xml")
        val content = file.readText()

        assertTrue("automotive_app_desc.xml moet <automotiveApp> root tag bevatten", content.contains("<automotiveApp>"))
        assertTrue("automotive_app_desc.xml moet </automotiveApp> sluit tag bevatten", content.contains("</automotiveApp>"))
        assertTrue("automotive_app_desc.xml moet <uses name=\"media\" /> specificeren", content.contains("<uses name=\"media\" />"))
    }

    @Test
    fun testAndroidManifestAutoDeclarations() {
        val file = findProjectFile("src/main/AndroidManifest.xml")
        val content = file.readText()

        // 1. Automotive app descriptor meta-data
        assertTrue(
            "AndroidManifest.xml moet com.google.android.gms.car.application meta-data bevatten",
            content.contains("android:name=\"com.google.android.gms.car.application\"")
        )
        assertTrue(
            "com.google.android.gms.car.application moet verwijzen naar @xml/automotive_app_desc",
            content.contains("android:resource=\"@xml/automotive_app_desc\"")
        )

        // 2. Automotive small icon meta-data
        assertTrue(
            "AndroidManifest.xml moet com.google.android.gms.car.notification.SmallIcon meta-data bevatten",
            content.contains("android:name=\"com.google.android.gms.car.notification.SmallIcon\"")
        )
        assertTrue(
            "com.google.android.gms.car.notification.SmallIcon moet verwijzen naar @drawable/ic_notification",
            content.contains("android:resource=\"@drawable/ic_notification\"")
        )

        // 3. PlaybackService MediaLibraryService en MediaBrowserService intent-filters
        assertTrue(
            "PlaybackService moet intent-filter actie androidx.media3.session.MediaLibraryService declareren",
            content.contains("<action android:name=\"androidx.media3.session.MediaLibraryService\" />")
        )
        assertTrue(
            "PlaybackService moet intent-filter actie androidx.media3.session.MediaSessionService declareren",
            content.contains("<action android:name=\"androidx.media3.session.MediaSessionService\" />")
        )
        assertTrue(
            "PlaybackService moet intent-filter actie android.media.browse.MediaBrowserService declareren",
            content.contains("<action android:name=\"android.media.browse.MediaBrowserService\" />")
        )
    }

    @Test
    fun testAutoConstantsAndHierarchyIdentifiers() {
        assertEquals("root", AutoMediaTreeProvider.ROOT_ID)

        assertEquals("category_favorites", AutoMediaTreeProvider.CATEGORY_FAVORITES)
        assertEquals("category_radio", AutoMediaTreeProvider.CATEGORY_RADIO)
        assertEquals("category_music", AutoMediaTreeProvider.CATEGORY_MUSIC)
        assertEquals("category_recordings", AutoMediaTreeProvider.CATEGORY_RECORDINGS)
        assertEquals("category_recent", AutoMediaTreeProvider.CATEGORY_RECENT)

        assertEquals("radio_group_nl", AutoMediaTreeProvider.GROUP_NL)
        assertEquals("radio_group_gb", AutoMediaTreeProvider.GROUP_GB)
        assertEquals("radio_group_us", AutoMediaTreeProvider.GROUP_US)
        assertEquals("radio_group_xmas", AutoMediaTreeProvider.GROUP_XMAS)
        assertEquals("radio_group_custom", AutoMediaTreeProvider.GROUP_CUSTOM)

        assertEquals("station:", AutoMediaTreeProvider.PREFIX_STATION)
        assertEquals("track:", AutoMediaTreeProvider.PREFIX_TRACK)
        assertEquals("recording:", AutoMediaTreeProvider.PREFIX_RECORDING)
    }

    @Test
    fun testPaginationLogic() {
        val sampleList = (1..25).toList()

        // Pagina 0 met 10 items
        val page0 = AutoMediaTreeProvider.paginate(sampleList, page = 0, pageSize = 10)
        assertEquals(10, page0.size)
        assertEquals(1, page0.first())
        assertEquals(10, page0.last())

        // Pagina 1 met 10 items
        val page1 = AutoMediaTreeProvider.paginate(sampleList, page = 1, pageSize = 10)
        assertEquals(10, page1.size)
        assertEquals(11, page1.first())
        assertEquals(20, page1.last())

        // Pagina 2 met rest van 5 items
        val page2 = AutoMediaTreeProvider.paginate(sampleList, page = 2, pageSize = 10)
        assertEquals(5, page2.size)
        assertEquals(21, page2.first())
        assertEquals(25, page2.last())

        // Pagina 3 voorbij het einde van de lijst
        val page3 = AutoMediaTreeProvider.paginate(sampleList, page = 3, pageSize = 10)
        assertTrue("Pagina voorbij het bereik moet een lege lijst opleveren", page3.isEmpty())

        // Ongeldige paginagrootte (0 of negatief) geeft de volledige lijst terug
        val fullListZero = AutoMediaTreeProvider.paginate(sampleList, page = 0, pageSize = 0)
        assertEquals(25, fullListZero.size)

        val fullListNegative = AutoMediaTreeProvider.paginate(sampleList, page = -1, pageSize = 10)
        assertEquals(25, fullListNegative.size)
    }

    @Test
    fun testStationIdCleanAndPrefixHandling() {
        val stations = RadioCatalog.STATIONS
        assertTrue("Catalogus moet radiozenders bevatten", stations.isNotEmpty())

        for (station in stations.take(15)) {
            val prefixedId = "${AutoMediaTreeProvider.PREFIX_STATION}${station.id}"
            val cleanId = prefixedId.removePrefix(AutoMediaTreeProvider.PREFIX_STATION)
            assertEquals("Prefix verwijderen moet oorspronkelijke zender-ID herstellen", station.id, cleanId)

            val resolvedStation = RadioCatalog.findById(cleanId)
            assertNotNull("Zender '$cleanId' moet gevonden worden in RadioCatalog", resolvedStation)
            assertEquals(station.id, resolvedStation?.id)
        }
    }

    @Test
    fun testDefaultFavoriteStationFallbackIdsExistInCatalog() {
        val fallbackIds = listOf(
            "npo-radio-1-nos",
            "npo-radio-2",
            "radio-538",
            "sky-radio",
            "qmusic",
            "radio-10"
        )

        for (id in fallbackIds) {
            val station = RadioCatalog.findById(id)
            assertNotNull("Fallback radiozender met ID '$id' moet aanwezig zijn in RadioCatalog", station)
            assertTrue("Zendernaam mag niet leeg zijn", station!!.name.isNotBlank())
            assertTrue("Zender-URL mag niet leeg zijn", station.url.isNotBlank())
        }
    }

    @Test
    fun testAutoDutchStringsPresentInStringsXml() {
        val file = findProjectFile("src/main/res/values/strings.xml")
        val content = file.readText()

        val requiredStringKeys = listOf(
            "auto_media_root",
            "auto_tab_favorites",
            "auto_tab_radio",
            "auto_tab_music",
            "auto_tab_recordings",
            "auto_tab_recent",
            "auto_group_custom",
            "auto_favorites_fallback",
            "auto_live_radio",
            "settings_android_auto_status"
        )

        for (key in requiredStringKeys) {
            assertTrue(
                "strings.xml moet sleutel '$key' bevatten voor Android Auto",
                content.contains("name=\"$key\"")
            )
        }
    }
}
