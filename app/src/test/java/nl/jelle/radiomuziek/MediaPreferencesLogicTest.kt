package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.data.CustomStationSerializer
import nl.jelle.radiomuziek.model.BitratePreference
import nl.jelle.radiomuziek.model.RadioGroup
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.model.StreamVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM Unit tests voor media-voorkeuren en serialisatielogica (Fase F3).
 */
class MediaPreferencesLogicTest {

    @Test
    fun testBitratePreferenceFromId() {
        assertEquals(BitratePreference.AUTO, BitratePreference.fromId("auto"))
        assertEquals(BitratePreference.LOW, BitratePreference.fromId("low"))
        assertEquals(BitratePreference.MEDIUM, BitratePreference.fromId("medium"))
        assertEquals(BitratePreference.HIGH, BitratePreference.fromId("high"))

        // Case-insensitivity
        assertEquals(BitratePreference.LOW, BitratePreference.fromId("LOW"))
        assertEquals(BitratePreference.MEDIUM, BitratePreference.fromId("Medium"))
        assertEquals(BitratePreference.HIGH, BitratePreference.fromId("HIGH"))

        // Null of onbekende string valt terug op AUTO (veilige fallback)
        assertEquals(BitratePreference.AUTO, BitratePreference.fromId(null))
        assertEquals(BitratePreference.AUTO, BitratePreference.fromId(""))
        assertEquals(BitratePreference.AUTO, BitratePreference.fromId("onbekend"))
    }

    @Test
    fun testRadioStationVariantsDefaultEmpty() {
        val station = RadioStation(
            id = "test-1",
            name = "Test Radio",
            url = "https://stream.test.nl/live",
            description = "Test beschrijving",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop")
        )
        assertNotNull(station.variants)
        assertTrue("Standaard moet variants een lege lijst zijn", station.variants.isEmpty())
    }

    @Test
    fun testCustomStationSerializerWithVariants() {
        val original = RadioStation(
            id = "user:variant-test",
            name = "Variant Station",
            url = "https://stream.variant.nl/main.mp3",
            description = "Zender met varianten",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("dance", "electronic"),
            variants = listOf(
                StreamVariant(url = "https://stream.variant.nl/low.aac", bitrate = 64, codec = "AAC", description = "Laag"),
                StreamVariant(url = "https://stream.variant.nl/high.mp3", bitrate = 320, codec = "MP3", description = "Hoog")
            )
        )

        val json = CustomStationSerializer.serialize(original)
        assertTrue(json.contains("\"variants\":["))
        assertTrue(json.contains("\"bitrate\":64"))
        assertTrue(json.contains("\"bitrate\":320"))

        val restored = CustomStationSerializer.deserialize(json)
        assertNotNull("Gedeserialiseerde zender mag niet null zijn", restored)
        assertEquals(original.id, restored!!.id)
        assertEquals(original.name, restored.name)
        assertEquals(original.url, restored.url)
        assertEquals(2, restored.variants.size)
        assertEquals("https://stream.variant.nl/low.aac", restored.variants[0].url)
        assertEquals(64, restored.variants[0].bitrate)
        assertEquals("AAC", restored.variants[0].codec)
        assertEquals("https://stream.variant.nl/high.mp3", restored.variants[1].url)
        assertEquals(320, restored.variants[1].bitrate)
    }

    @Test
    fun testCustomStationSerializerBackwardsCompatibility() {
        // JSON zonder "variants" veld (zoals opgeslagen in eerdere fasen)
        val legacyJson = """
            {
                "id": "user:legacy-station",
                "name": "Oude Zender",
                "url": "https://stream.legacy.nl/live",
                "description": "Zonder variants veld",
                "group": "NL",
                "bitrate": 128,
                "codec": "MP3",
                "genres": ["pop"]
            }
        """.trimIndent()

        val restored = CustomStationSerializer.deserialize(legacyJson)
        assertNotNull("Moet backwards-compatibel zijn met eerdere versies", restored)
        assertEquals("user:legacy-station", restored!!.id)
        assertEquals("Oude Zender", restored.name)
        assertNotNull(restored.variants)
        assertTrue("Variants moet leeg zijn bij ontbreken in JSON", restored.variants.isEmpty())
    }
}
