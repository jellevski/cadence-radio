package nl.jelle.radiomuziek.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

/**
 * JVM unit tests voor B1 & B5:
 * Valideert EPG-parsing voor zowel Talpa- als NPO-platformen met echte JSON-fixtures,
 * inclusief lege initialSchedule (Sky Radio) en Radio Veronica (geen __NEXT_DATA__).
 */
class EpgParsingTest {

    // Echte JSON-respons fixture van het Talpa-platform
    private val talpaRealFixture = """
        {
          "props": {
            "pageProps": {
              "initialSchedule": [
                {
                  "day": "vrijdag",
                  "url": "/programmering/vrijdag",
                  "items": [
                    {
                      "type": "show",
                      "thumbnailUrl": "https://media.538.nl/images/lucas-steve.jpg",
                      "id": "item_12345",
                      "slug": "lucas-and-steve-radio",
                      "title": "LUCAS & STEVE",
                      "startTime": "00:00",
                      "broadcastDate": "2026-10-30T23:00:00.000Z",
                      "endTime": "01:00",
                      "showTime": "00:00 - 01:00",
                      "isLive": false,
                      "day": "zaterdag",
                      "dayShort": "za",
                      "url": "/programmering/lucas-and-steve",
                      "dayShort": "za"
                    }
                  ]
                }
              ]
            }
          }
        }
    """.trimIndent()

    // Fixture voor Sky Radio waarbij initialSchedule leeg is
    private val skyRadioEmptyScheduleFixture = """
        {
          "props": {
            "pageProps": {
              "initialSchedule": []
            }
          }
        }
    """.trimIndent()

    // Echte JSON-respons fixture van het NPO-platform
    private val npoRealFixture = """
        {
          "props": {
            "pageProps": {
              "programmes": [
                {
                  "active": false,
                  "fromToTime": "00:00 - 06:00",
                  "imageUrl": "https://images.nporadio2.nl/top2000.jpg",
                  "name": "Het NPO Radio 2 Top 2000 Dossier",
                  "presenters": "",
                  "url": "/uitzendingen/top-2000-dossier"
                }
              ]
            }
          }
        }
    """.trimIndent()

    @Test
    fun testTalpaParsingWithRealFixture() {
        val entries = TalpaEpgAdapter.parseJson(talpaRealFixture)
        assertEquals("Er moet exact 1 programma zijn geparseerd", 1, entries.size)

        val entry = entries[0]
        assertEquals("Programmatitel moet overeenkomen", "LUCAS & STEVE", entry.title)

        // broadcastDate is 2026-10-30T23:00:00.000Z
        val expectedStartInstant = Instant.parse("2026-10-30T23:00:00.000Z")
        assertEquals("Starttijd moet exact overeenkomen met broadcastDate UTC", expectedStartInstant.toEpochMilli(), entry.startEpochMs)

        // In Europe/Amsterdam is 2026-10-30T23:00:00Z gelijk aan 2026-10-31 00:00 (UTC+1, wintertijd)
        // endTime is "01:00" op 2026-10-31, dus duur is exact 1 uur (3600000 ms)
        val expectedDurationMs = 3600_000L
        assertEquals("Duur moet exact 1 uur zijn", expectedDurationMs, entry.endEpochMs - entry.startEpochMs)
        assertTrue("Eindtijd moet na starttijd liggen", entry.endEpochMs > entry.startEpochMs)
    }

    @Test
    fun testSkyRadioEmptyScheduleReturnsEmptyList() {
        val entries = TalpaEpgAdapter.parseJson(skyRadioEmptyScheduleFixture)
        assertNotNull("Resultaat mag niet null zijn", entries)
        assertTrue("Lege initialSchedule moet lege lijst opleveren (timer-terugval)", entries.isEmpty())
    }

    @Test
    fun testVeronicaHtmlWithoutNextDataReturnsEmptyList() {
        val htmlWithoutNextData = "<html><head><title>Radio Veronica</title></head><body><h1>Geen Next Data</h1></body></html>"
        val extracted = EpgRepository.extractNextDataJson(htmlWithoutNextData)
        assertEquals("HTML zonder __NEXT_DATA__ moet null opleveren", null, extracted)

        // Parsen van lege of ongeldige JSON moet een lege lijst opleveren
        val entries = TalpaEpgAdapter.parseJson(extracted ?: "")
        assertTrue("Geen __NEXT_DATA__ levert een lege lijst op", entries.isEmpty())
    }

    @Test
    fun testNpoParsingWithRealFixture() {
        val testDate = LocalDate.of(2026, 10, 31)
        val entries = NpoEpgAdapter.parseJson(npoRealFixture, testDate)
        assertEquals("Er moet exact 1 programma zijn geparseerd", 1, entries.size)

        val entry = entries[0]
        assertEquals("Programmanaam moet exact 'Het NPO Radio 2 Top 2000 Dossier' zijn", "Het NPO Radio 2 Top 2000 Dossier", entry.title)

        // fromToTime is "00:00 - 06:00" in Europe/Amsterdam op datum 2026-10-31
        val expectedStartZdt = testDate.atTime(0, 0).atZone(ZONE_AMSTERDAM)
        val expectedEndZdt = testDate.atTime(6, 0).atZone(ZONE_AMSTERDAM)

        assertEquals("StartEpochMs moet overeenkomen met 00:00 in Europe/Amsterdam", expectedStartZdt.toInstant().toEpochMilli(), entry.startEpochMs)
        assertEquals("EndEpochMs moet overeenkomen met 06:00 in Europe/Amsterdam", expectedEndZdt.toInstant().toEpochMilli(), entry.endEpochMs)
        assertEquals("Duur moet 6 uur zijn (21600000 ms)", 6 * 3600_000L, entry.endEpochMs - entry.startEpochMs)
    }

    @Test
    fun testMalformedJsonReturnsEmptyListGracefully() {
        val malformed = "{ this is not valid json }"
        val talpaResult = TalpaEpgAdapter.parseJson(malformed)
        assertTrue("Misvormde JSON bij Talpa levert een lege lijst op zonder exception", talpaResult.isEmpty())

        val npoResult = NpoEpgAdapter.parseJson(malformed, LocalDate.of(2026, 10, 31))
        assertTrue("Misvormde JSON bij NPO levert een lege lijst op zonder exception", npoResult.isEmpty())
    }

    @Test
    fun testHtmlExtractionRegex() {
        val sampleHtml = """
            <!DOCTYPE html>
            <html>
            <head>
              <script id="__NEXT_DATA__" type="application/json">{"props":{"pageProps":{"programmes":[]}}}</script>
            </head>
            <body></body>
            </html>
        """.trimIndent()

        val extracted = EpgRepository.extractNextDataJson(sampleHtml)
        assertNotNull("JSON-blok moet gevonden worden", extracted)
        assertEquals("{\"props\":{\"pageProps\":{\"programmes\":[]}}}", extracted)
    }
}
