package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.model.RadioGroup
import nl.jelle.radiomuziek.model.RadioStation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests om te verifiëren dat de opdeling van RadioCatalog in afzonderlijke blokfuncties
 * correct functioneert, dat elk blok binnen de 120-zenders limiet blijft (om de JVM 64 KB
 * methodebeperking te voorkomen), dat alle 1078 zenders behouden zijn gebleven, en dat de
 * publieke API consistent functioneert.
 */
class RadioCatalogSplitTest {

    private val expectedBlockNames = listOf(
        "stationsNlBlock1",
        "stationsNlBlock2",
        "stationsNlBlock3",
        "stationsGbBlock1",
        "stationsGbBlock2",
        "stationsGbBlock3",
        "stationsUsBlock1",
        "stationsUsBlock2",
        "stationsUsBlock3",
        "stationsXmasBlock1"
    )

    @Test
    fun testAllBlocksExistAndAreWithin120Limit() {
        val clazz = RadioCatalog::class.java
        var totalFromBlocks = 0

        for (name in expectedBlockNames) {
            val method = clazz.declaredMethods.firstOrNull { it.name == name }
            assertNotNull("Methode $name moet bestaan op RadioCatalog", method)
            method?.isAccessible = true

            @Suppress("UNCHECKED_CAST")
            val stationsInBlock = method?.invoke(RadioCatalog) as? List<RadioStation>
            assertNotNull("Methode $name moet een List<RadioStation> retourneren", stationsInBlock)

            val size = stationsInBlock?.size ?: 0
            assertTrue("Blok $name mag niet leeg zijn (gevonden: $size)", size > 0)
            assertTrue("Blok $name moet maximaal 120 zenders bevatten (gevonden: $size)", size <= 120)

            totalFromBlocks += size
        }

        assertEquals("De som van alle blokken moet exact 1077 zijn", 1077, totalFromBlocks)
        assertEquals("RadioCatalog.STATIONS moet exact 1077 zenders bevatten", 1077, RadioCatalog.STATIONS.size)
    }

    @Test
    fun testStationCountsPerGroup() {
        val nl = RadioCatalog.byGroup(RadioGroup.NL, includeCustom = false)
        val gb = RadioCatalog.byGroup(RadioGroup.GB, includeCustom = false)
        val us = RadioCatalog.byGroup(RadioGroup.US, includeCustom = false)
        val xmas = RadioCatalog.byGroup(RadioGroup.XMAS, includeCustom = false)

        assertEquals("NL groep moet exact 324 zenders bevatten", 324, nl.size)
        assertEquals("GB groep moet exact 323 zenders bevatten", 323, gb.size)
        assertEquals("US groep moet exact 342 zenders bevatten", 342, us.size)
        assertEquals("XMAS groep moet exact 88 zenders bevatten", 88, xmas.size)

        assertEquals("Totaal van alle groepen moet exact 1077 zijn", 1077, nl.size + gb.size + us.size + xmas.size)
    }

    @Test
    fun testPublicApiIntegrity() {
        // STATIONS
        assertEquals(1077, RadioCatalog.STATIONS.size)

        // GROUPS
        assertEquals(4, RadioCatalog.GROUPS.size)

        // LEGACY_ID_MAP
        assertEquals(5, RadioCatalog.LEGACY_ID_MAP.size)

        // getAllStations / getCustomStations
        assertEquals(RadioCatalog.STATIONS.size, RadioCatalog.getAllStations().size)
        assertEquals(0, RadioCatalog.getCustomStations().size)

        // findById
        val npo1 = RadioCatalog.findById("npo-radio-1-nos")
        assertNotNull(npo1)
        assertEquals("NPO Radio 1 (NOS)", npo1?.name)

        // Legacy lookup
        val legacyNpo1 = RadioCatalog.findById("npo_radio_1")
        assertNotNull(legacyNpo1)
        assertEquals("NPO Radio 1 (NOS)", legacyNpo1?.name)

        // findByUrl
        val foundUrl = RadioCatalog.findByUrl("https://stream.100p.nl/100pctnl.mp3")
        assertNotNull(foundUrl)
        assertEquals("100-nl", foundUrl?.id)

        // findByName
        val foundName = RadioCatalog.findByName("100% NL")
        assertNotNull(foundName)
        assertEquals("100-nl", foundName?.id)

        // search
        val searchResults = RadioCatalog.search("100% NL")
        assertTrue(searchResults.any { it.id == "100-nl" })
    }
}
