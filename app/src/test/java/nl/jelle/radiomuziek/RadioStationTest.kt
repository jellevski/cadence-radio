package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.model.RadioGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.URI

/**
 * JVM unit tests voor de uitgebreide radiocatalogus.
 * Valideert categorisering, zenderaantallen, unieke ID's, beveiligde endpoints/allowlist,
 * legacy URL-ondersteuning en data-integriteit.
 */
class RadioStationTest {

    private val expectedLegacyUrls = setOf(
        "https://icecast.omroep.nl/radio1-bb-mp3",
        "https://icecast.omroep.nl/radio2-bb-mp3",
        "https://playerservices.streamtheworld.com/api/livestream-redirect/RADIO538.mp3",
        "https://playerservices.streamtheworld.com/api/livestream-redirect/SKYRADIO.mp3",
        "https://playerservices.streamtheworld.com/api/livestream-redirect/QMUSIC.mp3"
    )

    private fun loadAllowedCleartextDomains(): Set<String> {
        val possiblePaths = listOf(
            File("src/main/res/xml/network_security_config.xml"),
            File("app/src/main/res/xml/network_security_config.xml")
        )
        val file = possiblePaths.firstOrNull { it.exists() }
            ?: throw IllegalStateException("network_security_config.xml niet gevonden op relatief pad")

        val xmlContent = file.readText()
        val domainRegex = Regex("""<domain[^>]*>([^<]+)</domain>""")
        return domainRegex.findAll(xmlContent)
            .map { it.groupValues[1].trim() }
            .toSet()
    }

    @Test
    fun testAllFourGroupsExistAndAreNotEmpty() {
        val groups = RadioCatalog.GROUPS
        assertEquals("Er moeten exact 4 radiogroepen zijn (NL, GB, US, XMAS)", 4, groups.size)
        assertEquals(listOf(RadioGroup.NL, RadioGroup.GB, RadioGroup.US, RadioGroup.XMAS), groups)

        for (group in groups) {
            val stationsInGroup = RadioCatalog.byGroup(group)
            assertTrue("Groep ${group.name} mag niet leeg zijn", stationsInGroup.isNotEmpty())
        }
    }

    @Test
    fun testTotalStationsAtLeast120() {
        val total = RadioCatalog.STATIONS.size
        assertTrue(
            "Totaal aantal zenders moet minstens 120 zijn (gevonden: $total)",
            total >= 120
        )
    }

    @Test
    fun testTotalStationsExactly1077AndGroupCounts() {
        val stations = RadioCatalog.STATIONS
        assertEquals("Totaal aantal zenders moet exact 1077 zijn", 1077, stations.size)
        assertEquals(324, RadioCatalog.byGroup(RadioGroup.NL, includeCustom = false).size)
        assertEquals(323, RadioCatalog.byGroup(RadioGroup.GB, includeCustom = false).size)
        assertEquals(342, RadioCatalog.byGroup(RadioGroup.US, includeCustom = false).size)
        assertEquals(88, RadioCatalog.byGroup(RadioGroup.XMAS, includeCustom = false).size)
    }

    @Test
    fun testAllStationIdsAreUniqueAndNotEmpty() {
        val stations = RadioCatalog.STATIONS
        val seenIds = mutableSetOf<String>()

        for (station in stations) {
            assertTrue("ID van zender '${station.name}' mag niet leeg zijn", station.id.isNotBlank())
            assertTrue("ID '${station.id}' moet uniek zijn in catalogus", seenIds.add(station.id))
        }
    }

    @Test
    fun testAllUrlsAreHttpsOrInCleartextAllowlist() {
        val allowedDomains = loadAllowedCleartextDomains()
        assertTrue("Cleartext allowlist in network_security_config.xml mag niet leeg zijn", allowedDomains.isNotEmpty())

        for (station in RadioCatalog.STATIONS) {
            val url = station.url
            if (url.startsWith("https://")) {
                continue
            }

            val host = URI(url).host
            assertNotNull("URL '$url' voor zender '${station.name}' moet een geldige host hebben", host)

            val isAllowed = allowedDomains.any { allowed ->
                host == allowed || host.endsWith(".$allowed")
            }

            assertTrue(
                "Host '$host' van HTTP-stream '$url' voor '${station.name}' moet in network_security_config.xml staan",
                isAllowed
            )
        }
    }

    @Test
    fun testOriginalFiveOfficialUrlsArePresent() {
        val actualUrls = RadioCatalog.STATIONS.map { it.url }.toSet()
        for (expectedUrl in expectedLegacyUrls) {
            assertTrue(
                "Oorspronkelijke officiële URL moet aanwezig zijn: $expectedUrl",
                actualUrls.contains(expectedUrl)
            )
        }
    }

    @Test
    fun testEveryDescriptionIsNotEmpty() {
        for (station in RadioCatalog.STATIONS) {
            assertTrue(
                "Beschrijving van zender '${station.name}' mag niet leeg zijn",
                station.description.isNotBlank()
            )
        }
    }

    @Test
    fun testLegacyIdLookup() {
        val legacyIds = listOf("npo_radio_1", "npo_radio_2", "radio_538", "sky_radio", "qmusic")
        for (id in legacyIds) {
            val station = RadioCatalog.findById(id)
            assertNotNull("Legacy ID '$id' moet vindbaar blijven via RadioCatalog.findById", station)
        }
    }

    @Test
    fun testSearchFunctionality() {
        val resultsNl = RadioCatalog.search("NPO", RadioGroup.NL)
        assertTrue("Zoeken op 'NPO' in NL moet zenders opleveren", resultsNl.isNotEmpty())

        val allResults = RadioCatalog.search("classic", null)
        assertTrue("Zoeken over alle groepen naar 'classic' moet resultaten opleveren", allResults.isNotEmpty())
    }
}
