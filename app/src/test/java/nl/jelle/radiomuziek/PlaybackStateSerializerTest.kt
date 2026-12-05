package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.data.PlaybackStateSerializer
import nl.jelle.radiomuziek.model.MediaType
import nl.jelle.radiomuziek.model.PlaybackItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * JVM unit tests voor functionele eis 4 en 9(b):
 * Valideert de round-trip serialisatie en deserialisatie van het laatst gespeelde item.
 */
class PlaybackStateSerializerTest {

    @Test
    fun testRadioItemRoundTrip() {
        val original = PlaybackItem(
            mediaType = MediaType.RADIO,
            id = "npo_radio_2",
            title = "NPO Radio 2",
            uri = "https://icecast.omroep.nl/radio2-bb-mp3",
            positionMs = 0L,
            subtitle = "Er is maar één NPO Radio 2",
            durationMs = 0L
        )

        val serialized = PlaybackStateSerializer.serialize(original)
        assertNotNull("Serialisatie mag niet leeg zijn", serialized)

        val deserialized = PlaybackStateSerializer.deserialize(serialized)
        assertNotNull("Deserialisatie moet slagen", deserialized)

        assertEquals("MediaType moet exact RADIO zijn", original.mediaType, deserialized?.mediaType)
        assertEquals("ID moet gelijk zijn", original.id, deserialized?.id)
        assertEquals("Titel moet gelijk zijn", original.title, deserialized?.title)
        assertEquals("URI moet gelijk zijn", original.uri, deserialized?.uri)
        assertEquals("Positie moet 0L zijn voor radio", original.positionMs, deserialized?.positionMs)
        assertEquals("Subtitle moet gelijk zijn", original.subtitle, deserialized?.subtitle)
        assertEquals("Duur moet 0L zijn voor radio", original.durationMs, deserialized?.durationMs)
    }

    @Test
    fun testTrackItemRoundTripWithPosition() {
        val original = PlaybackItem(
            mediaType = MediaType.TRACK,
            id = "42",
            title = "Bohemian Rhapsody",
            uri = "content://media/external/audio/media/42",
            positionMs = 154230L,
            subtitle = "Queen",
            durationMs = 354000L
        )

        val serialized = PlaybackStateSerializer.serialize(original)
        val deserialized = PlaybackStateSerializer.deserialize(serialized)

        assertNotNull("Deserialisatie moet slagen", deserialized)
        assertEquals("MediaType moet TRACK zijn", original.mediaType, deserialized?.mediaType)
        assertEquals("ID moet behouden blijven", original.id, deserialized?.id)
        assertEquals("Titel moet behouden blijven", original.title, deserialized?.title)
        assertEquals("Content URI moet behouden blijven", original.uri, deserialized?.uri)
        assertEquals("Positie in ms moet exact 154230L zijn", original.positionMs, deserialized?.positionMs)
        assertEquals("Artiest moet behouden blijven", original.subtitle, deserialized?.subtitle)
        assertEquals("Duur in ms moet behouden blijven", original.durationMs, deserialized?.durationMs)
    }

    @Test
    fun testSpecialCharactersAndQuotesHandling() {
        val original = PlaybackItem(
            mediaType = MediaType.TRACK,
            id = "999",
            title = "Don't Stop Me Now \"Live\", Feat. Guest & Friends",
            uri = "content://media/external/audio/media/999",
            positionMs = 82450L,
            subtitle = "Queen \\ Live Band",
            durationMs = 210000L
        )

        val serialized = PlaybackStateSerializer.serialize(original)
        val deserialized = PlaybackStateSerializer.deserialize(serialized)

        assertNotNull("Deserialisatie met speciale tekens moet slagen", deserialized)
        assertEquals("Titel met aanhalingstekens en komma's moet behouden blijven", original.title, deserialized?.title)
        assertEquals("Subtitle met backslashes moet behouden blijven", original.subtitle, deserialized?.subtitle)
        assertEquals("Positie moet correct zijn", original.positionMs, deserialized?.positionMs)
    }

    @Test
    fun testInvalidOrCorruptDataReturnsNull() {
        assertNull("Null invoer moet null opleveren", PlaybackStateSerializer.deserialize(null))
        assertNull("Lege string moet null opleveren", PlaybackStateSerializer.deserialize(""))
        assertNull("Willekeurige tekst zonder JSON-formaat moet null opleveren", PlaybackStateSerializer.deserialize("ongeldig"))
        assertNull("Onvolledige JSON moet null opleveren", PlaybackStateSerializer.deserialize("{\"mediaType\": \"UNKNOWN\"}"))
    }
}
