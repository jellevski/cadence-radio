package nl.jelle.radiomuziek.ytmusic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests voor de UMP/protobuf-hulpjes van de YouTube Music-module.
 *
 * De varint- en framingfuncties zijn met de hand te toetsen; ze zijn het punt
 * waar de SABR-stroom stukloopt als er iets in de codering verandert.
 */
class SabrProtocolTest {

    @Test
    fun protobufVarintRoundtrip() {
        val values = listOf(0L, 1L, 127L, 128L, 300L, 16384L, 9007199254740991L)
        for (value in values) {
            val encoded = Proto.varint(value)
            val decoded = Proto.readVarint(encoded, 0, encoded.size)
            assertNotNull("varint $value moet decodeerbaar zijn", decoded)
            assertEquals("varint $value", value, decoded!!.first)
            assertEquals("lengte van varint $value", encoded.size, decoded.second)
        }
    }

    @Test
    fun umpVarintUsesPrefixCoding() {
        // 1-byte: 0x00..0x7F
        val one = byteArrayOf(0x2A)
        assertEquals(42L, Proto.readUmpVarint(one, 0, one.size)!!.first)
        // 2-byte: 0x80-0xBF prefix, waarde = (first & 0x3F) + 64 * next
        val two = byteArrayOf(0x80.toByte(), 0x01)
        assertEquals(64L, Proto.readUmpVarint(two, 0, two.size)!!.first)
        // 3-byte
        val three = byteArrayOf(0xC0.toByte(), 0x01, 0x00)
        assertEquals(32L, Proto.readUmpVarint(three, 0, three.size)!!.first)
    }

    @Test
    fun umpVarintRejectsTruncatedInput() {
        val truncated = byteArrayOf(0xC0.toByte(), 0x01)
        assertEquals(null, Proto.readUmpVarint(truncated, 0, truncated.size))
    }

    @Test
    fun fieldsParseNestedMessage() {
        // field 1 (varint) = 140, field 2 (bytes) = "nl"
        val payload = Proto.varintField(1, 140) + Proto.bytesField(2, "nl".toByteArray())
        val fields = Proto.fields(payload)
        assertEquals(140L, Proto.firstLong(fields, 1))
        assertTrue(String(Proto.firstBytes(fields, 2)!!).equals("nl"))
    }
}
