package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.data.CustomStationSerializer
import nl.jelle.radiomuziek.model.RadioGroup
import nl.jelle.radiomuziek.model.RadioStation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM Unit tests voor CustomStationSerializer (serialisatie en deserialisatie van eigen zenders).
 */
class CustomStationSerializerTest {

    @Test
    fun testSerializeAndDeserializeSingleStation() {
        val original = RadioStation(
            id = "user:a1b2c3d4e5",
            name = "Mijn Lokale Radio",
            url = "https://stream.lokaal.nl/live.mp3",
            description = "Lokale omroep en nieuws",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "nieuws", "lokaal")
        )

        val json = CustomStationSerializer.serialize(original)
        assertTrue("JSON moet id bevatten", json.contains("\"id\":\"user:a1b2c3d4e5\""))
        assertTrue("JSON moet naam bevatten", json.contains("\"name\":\"Mijn Lokale Radio\""))
        assertTrue("JSON moet genres bevatten", json.contains("\"genres\":[\"pop\",\"nieuws\",\"lokaal\"]"))

        val restored = CustomStationSerializer.deserialize(json)
        assertNotNull("Gedeserialiseerde zender mag niet null zijn", restored)
        assertEquals(original.id, restored!!.id)
        assertEquals(original.name, restored.name)
        assertEquals(original.url, restored.url)
        assertEquals(original.description, restored.description)
        assertEquals(original.group, restored.group)
        assertEquals(original.bitrate, restored.bitrate)
        assertEquals(original.codec, restored.codec)
        assertEquals(original.genres, restored.genres)
        assertTrue(restored.isCustom)
    }

    @Test
    fun testSerializeAndDeserializeList() {
        val stations = listOf(
            RadioStation(
                id = "user:1111",
                name = "Station Eén",
                url = "https://stream1.nl/live",
                description = "Eerste zender",
                group = RadioGroup.NL,
                bitrate = 128,
                codec = "MP3",
                genres = listOf("dance", "house")
            ),
            RadioStation(
                id = "user:2222",
                name = "Station Twee",
                url = "https://stream2.co.uk/audio",
                description = "Tweede zender",
                group = RadioGroup.GB,
                bitrate = 256,
                codec = "AAC",
                genres = listOf("rock", "indie")
            )
        )

        val json = CustomStationSerializer.serializeList(stations)
        assertTrue("JSON moet starten met arrayhaakje", json.startsWith("["))
        assertTrue("JSON moet eindigen met arrayhaakje", json.endsWith("]"))

        val restoredList = CustomStationSerializer.deserializeList(json)
        assertEquals(2, restoredList.size)
        assertEquals("user:1111", restoredList[0].id)
        assertEquals("Station Eén", restoredList[0].name)
        assertEquals(listOf("dance", "house"), restoredList[0].genres)
        assertEquals("user:2222", restoredList[1].id)
        assertEquals(RadioGroup.GB, restoredList[1].group)
        assertEquals(listOf("rock", "indie"), restoredList[1].genres)
    }

    @Test
    fun testNullAndInvalidJsonHandling() {
        assertNull("Null invoer moet null opleveren", CustomStationSerializer.deserialize(null))
        assertNull("Lege string moet null opleveren", CustomStationSerializer.deserialize(""))
        assertNull("Ongeldige JSON moet null opleveren", CustomStationSerializer.deserialize("geen json"))

        assertTrue("Null lijst levert lege lijst op", CustomStationSerializer.deserializeList(null).isEmpty())
        assertTrue("Lege string levert lege lijst op", CustomStationSerializer.deserializeList("").isEmpty())
        assertTrue("Lege JSON array levert lege lijst op", CustomStationSerializer.deserializeList("[]").isEmpty())
        assertTrue("Ongeldige JSON array levert lege lijst op", CustomStationSerializer.deserializeList("corrupt").isEmpty())
    }

    @Test
    fun testSpecialCharactersEscaping() {
        val specialStation = RadioStation(
            id = "user:special",
            name = "Radio \"Rock & Roll\" \\ Hits",
            url = "https://stream.special.nl/audio?param=1&foo=bar",
            description = "Regel 1\nRegel 2\tTab",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("rock & roll", "70's")
        )

        val json = CustomStationSerializer.serialize(specialStation)
        val restored = CustomStationSerializer.deserialize(json)
        assertNotNull(restored)
        assertEquals(specialStation.name, restored!!.name)
        assertEquals(specialStation.description, restored.description)
        assertEquals(specialStation.url, restored.url)
        assertEquals(specialStation.genres, restored.genres)
    }
}
