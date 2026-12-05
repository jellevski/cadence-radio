package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.data.StreamVariantSelector
import nl.jelle.radiomuziek.model.BitratePreference
import nl.jelle.radiomuziek.model.RadioGroup
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.model.StreamVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM Unit tests voor StreamVariantSelector (Fase F3).
 * Test de selectie van streamvarianten op basis van bitrate-voorkeuren
 * (laag, middel, hoog en zenderkeuze).
 */
class StreamVariantSelectorTest {

    @Test
    fun testAutoPreferenceReturnsStationDefaultUrl() {
        val npo1 = RadioCatalog.findById("npo-radio-1-nos")
        assertNotNull("NPO Radio 1 moet gevonden worden", npo1)
        val selectedAuto = StreamVariantSelector.selectStreamUrl(npo1!!, BitratePreference.AUTO)
        assertEquals("Bij AUTO moet altijd de basis-URL van de zender gekozen worden", npo1.url, selectedAuto)

        val arrow = RadioCatalog.findById("arrow-classic-rock")
        assertNotNull(arrow)
        val arrowAuto = StreamVariantSelector.selectStreamUrl(arrow!!, BitratePreference.AUTO)
        assertEquals(arrow.url, arrowAuto)
    }

    @Test
    fun testLowBitrateSelectsLowestBitrate() {
        val npo1 = RadioCatalog.findById("npo-radio-1-nos")
        assertNotNull(npo1)
        val lowVariant = StreamVariantSelector.selectStreamVariant(npo1!!, BitratePreference.LOW)
        assertEquals(32, lowVariant.bitrate)
        assertTrue(lowVariant.url.contains("sb-aac"))

        val arrow = RadioCatalog.findById("arrow-classic-rock")
        assertNotNull(arrow)
        val arrowLow = StreamVariantSelector.selectStreamVariant(arrow!!, BitratePreference.LOW)
        assertEquals(96, arrowLow.bitrate)

        val classicFm = RadioCatalog.findById("classic-fm-uk")
        assertNotNull(classicFm)
        val classicFmLow = StreamVariantSelector.selectStreamVariant(classicFm!!, BitratePreference.LOW)
        assertEquals(48, classicFmLow.bitrate)
    }

    @Test
    fun testHighBitrateSelectsHighestBitrate() {
        val npo1 = RadioCatalog.findById("npo-radio-1-nos")
        assertNotNull(npo1)
        val highVariant = StreamVariantSelector.selectStreamVariant(npo1!!, BitratePreference.HIGH)
        assertEquals(192, highVariant.bitrate)
        assertTrue(highVariant.url.contains("bb-mp3"))

        val arrow = RadioCatalog.findById("arrow-classic-rock")
        assertNotNull(arrow)
        val arrowHigh = StreamVariantSelector.selectStreamVariant(arrow!!, BitratePreference.HIGH)
        assertEquals(192, arrowHigh.bitrate)

        val classicFm = RadioCatalog.findById("classic-fm-uk")
        assertNotNull(classicFm)
        val classicFmHigh = StreamVariantSelector.selectStreamVariant(classicFm!!, BitratePreference.HIGH)
        assertEquals(128, classicFmHigh.bitrate)
    }

    @Test
    fun testMediumBitrateSelectsClosestTo128k() {
        val arrow = RadioCatalog.findById("arrow-classic-rock")
        assertNotNull(arrow)
        val arrowMedium = StreamVariantSelector.selectStreamVariant(arrow!!, BitratePreference.MEDIUM)
        // Arrow heeft 192 en 96; abs(192-128)=64, abs(96-128)=32 -> 96 ligt dichter bij 128
        assertEquals(96, arrowMedium.bitrate)

        val classicFm = RadioCatalog.findById("classic-fm-uk")
        assertNotNull(classicFm)
        val classicFmMedium = StreamVariantSelector.selectStreamVariant(classicFm!!, BitratePreference.MEDIUM)
        assertEquals(128, classicFmMedium.bitrate)
    }

    @Test
    fun testStationWithoutVariantsReturnsBaseUrl() {
        val singleStreamStation = RadioStation(
            id = "user:single-stream",
            name = "Enkele Stream Radio",
            url = "https://stream.single.nl/live.mp3",
            description = "Slechts één stream beschikbaar",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3"
        )

        for (pref in BitratePreference.entries) {
            val selectedUrl = StreamVariantSelector.selectStreamUrl(singleStreamStation, pref)
            assertEquals("Zonder alternatieven moet altijd de basis-URL worden gekozen", singleStreamStation.url, selectedUrl)
        }
    }


    @Test
    fun testFallbackSkipsFailedUrlsInAvailableOrder() {
        val station = RadioCatalog.findById("npo-radio-1-nos")
        assertNotNull(station)

        val fallback = StreamVariantSelector.getFallbackVariant(
            station = station!!,
            failedUrls = setOf(station.url)
        )

        assertNotNull("Er moet een alternatieve variant beschikbaar zijn", fallback)
        assertEquals("https://icecast.omroep.nl/radio1-bb-aac", fallback!!.url)
    }

    @Test
    fun testFallbackReturnsNullWhenAllVariantsFailed() {
        val station = RadioStation(
            id = "user:single-stream",
            name = "Enkele Stream Radio",
            url = "https://stream.single.nl/live.mp3",
            description = "Slechts één stream beschikbaar",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3"
        )

        val fallback = StreamVariantSelector.getFallbackVariant(
            station = station,
            failedUrls = setOf(station.url)
        )

        assertEquals("Zonder resterende variant mag geen fallback worden gekozen", null, fallback)
    }

    @Test
    fun testAllCatalogStationsResolveVariantsWithoutCrash() {
        val allStations = RadioCatalog.STATIONS
        for (station in allStations) {
            for (pref in BitratePreference.entries) {
                val variant = StreamVariantSelector.selectStreamVariant(station, pref)
                assertNotNull("Variant mag niet null zijn voor ${station.name}", variant)
                assertTrue("Variant URL mag niet leeg zijn voor ${station.name}", variant.url.isNotBlank())
            }
        }
    }
}
