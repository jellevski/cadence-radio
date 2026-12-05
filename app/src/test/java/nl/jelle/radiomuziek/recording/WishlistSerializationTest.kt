package nl.jelle.radiomuziek.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM Unit tests voor JSON-serialisatie en -deserialisatie van Wishlist-modellen (Fase F5).
 */
class WishlistSerializationTest {

    @Test
    fun testSerializeAndDeserializeSingleWishlistItem() {
        val item = WishlistItem(
            id = "item_42",
            artist = "Dua Lipa",
            title = "Levitating",
            enabled = true,
            createdAtEpochMs = 1700000000000L,
            matchCount = 3,
            lastMatchedEpochMs = 1700005000000L
        )

        val json = WishlistSerializer.serializeWishlistItem(item)
        assertNotNull(json)
        assertTrue(json.contains("\"id\":\"item_42\""))
        assertTrue(json.contains("\"artist\":\"Dua Lipa\""))
        assertTrue(json.contains("\"title\":\"Levitating\""))
        assertTrue(json.contains("\"enabled\":true"))
        assertTrue(json.contains("\"matchCount\":3"))

        val deserialized = WishlistSerializer.deserializeWishlistItem(json)
        assertNotNull(deserialized)
        assertEquals("item_42", deserialized?.id)
        assertEquals("Dua Lipa", deserialized?.artist)
        assertEquals("Levitating", deserialized?.title)
        assertTrue(deserialized?.enabled == true)
        assertEquals(1700000000000L, deserialized?.createdAtEpochMs)
        assertEquals(3, deserialized?.matchCount)
        assertEquals(1700005000000L, deserialized?.lastMatchedEpochMs)
    }

    @Test
    fun testSerializeAndDeserializeWishlistList() {
        val items = listOf(
            WishlistItem(
                id = "item_1",
                artist = "Queen",
                title = "Bohemian Rhapsody",
                enabled = true,
                matchCount = 1
            ),
            WishlistItem(
                id = "item_2",
                artist = "ABBA",
                title = "Dancing Queen",
                enabled = false,
                matchCount = 0
            ),
            WishlistItem(
                id = "item_3",
                artist = "Coldplay",
                title = "",
                enabled = true,
                matchCount = 5
            )
        )

        val json = WishlistSerializer.serializeWishlist(items)
        val deserializedList = WishlistSerializer.deserializeWishlist(json)

        assertEquals(3, deserializedList.size)
        assertEquals("item_1", deserializedList[0].id)
        assertEquals("Queen", deserializedList[0].artist)
        assertEquals("Bohemian Rhapsody", deserializedList[0].title)
        assertTrue(deserializedList[0].enabled)
        assertEquals(1, deserializedList[0].matchCount)

        assertEquals("item_2", deserializedList[1].id)
        assertEquals("ABBA", deserializedList[1].artist)
        assertFalse(deserializedList[1].enabled)

        assertEquals("item_3", deserializedList[2].id)
        assertEquals("Coldplay", deserializedList[2].artist)
        assertEquals("", deserializedList[2].title)
        assertEquals(5, deserializedList[2].matchCount)
    }

    @Test
    fun testEmptyAndInvalidJsonWishlist() {
        assertEquals(emptyList<WishlistItem>(), WishlistSerializer.deserializeWishlist(null))
        assertEquals(emptyList<WishlistItem>(), WishlistSerializer.deserializeWishlist(""))
        assertEquals(emptyList<WishlistItem>(), WishlistSerializer.deserializeWishlist("   "))
        assertEquals(emptyList<WishlistItem>(), WishlistSerializer.deserializeWishlist("invalid json"))
        assertNull(WishlistSerializer.deserializeWishlistItem(null))
        assertNull(WishlistSerializer.deserializeWishlistItem(""))
    }

    @Test
    fun testSerializeAndDeserializeRecordedWishlistFile() {
        val file = RecordedWishlistFile(
            id = "rec_99",
            wishlistItemId = "item_1",
            artist = "Fleetwood Mac",
            title = "Dreams",
            stationName = "Sky Radio",
            stationId = "sky-radio",
            filePath = "/sdcard/Android/data/Opnames/sky-radio_wishlist_fleetwood-mac_dreams_2026-11-01.mp3",
            uriString = "content://media/external/audio/media/123",
            dateEpochMs = 1710000000000L,
            durationMs = 250_000L,
            sizeBytes = 4_000_000L
        )

        val json = WishlistSerializer.serializeRecordedFile(file)
        val deserialized = WishlistSerializer.deserializeRecordedFile(json)

        assertNotNull(deserialized)
        assertEquals("rec_99", deserialized?.id)
        assertEquals("item_1", deserialized?.wishlistItemId)
        assertEquals("Fleetwood Mac", deserialized?.artist)
        assertEquals("Dreams", deserialized?.title)
        assertEquals("Sky Radio", deserialized?.stationName)
        assertEquals("sky-radio", deserialized?.stationId)
        assertEquals(file.filePath, deserialized?.filePath)
        assertEquals(file.uriString, deserialized?.uriString)
        assertEquals(1710000000000L, deserialized?.dateEpochMs)
        assertEquals(250_000L, deserialized?.durationMs)
        assertEquals(4_000_000L, deserialized?.sizeBytes)
    }

    @Test
    fun testSerializeAndDeserializeRecordedFileList() {
        val files = listOf(
            RecordedWishlistFile(
                id = "f1",
                artist = "Queen",
                title = "Radio Ga Ga",
                stationName = "Radio 538",
                filePath = "/path/1.mp3",
                uriString = "file:///path/1.mp3"
            ),
            RecordedWishlistFile(
                id = "f2",
                artist = "Toto",
                title = "Africa",
                stationName = "Qmusic",
                filePath = "/path/2.mp3",
                uriString = "file:///path/2.mp3"
            )
        )

        val json = WishlistSerializer.serializeRecordedFileList(files)
        val list = WishlistSerializer.deserializeRecordedFileList(json)

        assertEquals(2, list.size)
        assertEquals("f1", list[0].id)
        assertEquals("Queen", list[0].artist)
        assertEquals("Radio Ga Ga", list[0].title)

        assertEquals("f2", list[1].id)
        assertEquals("Toto", list[1].artist)
        assertEquals("Africa", list[1].title)
    }
}
