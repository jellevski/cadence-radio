package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.util.CustomStationIdGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM Unit tests voor CustomStationIdGenerator (stabiele identificatie van eigen zenders).
 */
class CustomStationIdGeneratorTest {

    @Test
    fun testGeneratedIdHasUserPrefix() {
        val id = CustomStationIdGenerator.generateId("https://stream.example.com/audio.mp3")
        assertTrue("Eigen zender ID moet beginnen met 'user:'", id.startsWith("user:"))
        assertEquals("user: prefix + 40 hex tekens van SHA-1", 45, id.length)
    }

    @Test
    fun testIdIsDeterministicForSameUrl() {
        val url = "https://icecast.omroep.nl/radio1-bb-mp3"
        val id1 = CustomStationIdGenerator.generateId(url)
        val id2 = CustomStationIdGenerator.generateId(url)
        assertEquals("Zelfde URL moet exact hetzelfde stabiele ID opleveren", id1, id2)
    }

    @Test
    fun testIdTrimsAndIgnoresCase() {
        val urlWithSpaces = "  https://STREAM.example.com/audio.mp3  "
        val urlClean = "https://stream.example.com/audio.mp3"
        val id1 = CustomStationIdGenerator.generateId(urlWithSpaces)
        val id2 = CustomStationIdGenerator.generateId(urlClean)
        assertEquals("Whitespace en casing mogen het stabiele ID niet veranderen", id1, id2)
    }

    @Test
    fun testDifferentUrlsYieldDifferentIds() {
        val id1 = CustomStationIdGenerator.generateId("https://stream1.example.com/audio")
        val id2 = CustomStationIdGenerator.generateId("https://stream2.example.com/audio")
        assertNotEquals("Verschillende URL's moeten unieke ID's opleveren", id1, id2)
    }
}
