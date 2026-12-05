package nl.jelle.radiomuziek.recording

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val ZONE_AMSTERDAM: ZoneId = ZoneId.of("Europe/Amsterdam")

/**
 * Interface voor het ophalen van programmaschema's (EPG).
 */
interface EpgProvider {
    suspend fun getSchedule(stationId: String, date: LocalDate): List<EpgEntry>
}

/**
 * Adapter voor zenders op het Talpa-platform (Radio 538, Radio 10, Sky Radio, Radio Veronica).
 * Parsen van props.pageProps.initialSchedule uit __NEXT_DATA__.
 */
object TalpaEpgAdapter {

    fun parseJson(jsonString: String, targetDate: LocalDate? = null): List<EpgEntry> {
        val root = try {
            JsonMiniParser.parse(jsonString) as? JsonNode.ObjectNode ?: return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }

        val props = root.getObject("props") ?: return emptyList()
        val pageProps = props.getObject("pageProps") ?: return emptyList()
        val initialSchedule = pageProps.getArray("initialSchedule") ?: return emptyList()

        if (initialSchedule.size == 0) {
            return emptyList()
        }

        val entries = mutableListOf<EpgEntry>()

        for (i in 0 until initialSchedule.size) {
            val dayObj = initialSchedule[i] as? JsonNode.ObjectNode ?: continue
            val items = dayObj.getArray("items") ?: continue

            for (j in 0 until items.size) {
                val item = items[j] as? JsonNode.ObjectNode ?: continue
                val title = item.getString("title")?.trim() ?: continue
                val broadcastDate = item.getString("broadcastDate")?.trim() ?: continue
                val endTime = item.getString("endTime")?.trim() ?: continue

                if (title.isEmpty() || broadcastDate.isEmpty() || endTime.isEmpty()) {
                    continue
                }

                val startInstant = try {
                    Instant.parse(broadcastDate)
                } catch (_: Exception) {
                    continue
                }

                val startEpochMs = startInstant.toEpochMilli()
                val startZdt = startInstant.atZone(ZONE_AMSTERDAM)

                if (targetDate != null && startZdt.toLocalDate() != targetDate) {
                    continue
                }

                val endParts = endTime.split(":")
                if (endParts.size >= 2) {
                    val endH = endParts[0].toIntOrNull() ?: continue
                    val endM = endParts[1].toIntOrNull() ?: continue

                    var endZdt = startZdt.withHour(endH).withMinute(endM).withSecond(0).withNano(0)
                    if (!endZdt.isAfter(startZdt)) {
                        endZdt = endZdt.plusDays(1)
                    }
                    val endEpochMs = endZdt.toInstant().toEpochMilli()
                    entries.add(EpgEntry(title = title, startEpochMs = startEpochMs, endEpochMs = endEpochMs))
                }
            }
        }

        return entries.sortedBy { it.startEpochMs }
    }
}

/**
 * Adapter voor zenders op het NPO-platform (NPO Radio 1, 2, 3FM, Klassiek/Radio 4, Radio 5).
 * Parsen van props.pageProps.programmes uit __NEXT_DATA__.
 */
object NpoEpgAdapter {

    fun parseJson(jsonString: String, targetDate: LocalDate): List<EpgEntry> {
        val root = try {
            JsonMiniParser.parse(jsonString) as? JsonNode.ObjectNode ?: return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }

        val props = root.getObject("props") ?: return emptyList()
        val pageProps = props.getObject("pageProps") ?: return emptyList()
        val programmes = pageProps.getArray("programmes") ?: return emptyList()

        if (programmes.size == 0) {
            return emptyList()
        }

        val entries = mutableListOf<EpgEntry>()

        for (i in 0 until programmes.size) {
            val item = programmes[i] as? JsonNode.ObjectNode ?: continue
            val name = item.getString("name")?.trim() ?: continue
            val fromToTime = item.getString("fromToTime")?.trim() ?: continue

            if (name.isEmpty() || !fromToTime.contains("-")) {
                continue
            }

            val timeParts = fromToTime.split("-")
            if (timeParts.size < 2) continue

            val startParts = timeParts[0].trim().split(":")
            val endParts = timeParts[1].trim().split(":")

            if (startParts.size >= 2 && endParts.size >= 2) {
                val startH = startParts[0].toIntOrNull() ?: continue
                val startM = startParts[1].toIntOrNull() ?: continue
                val endH = endParts[0].toIntOrNull() ?: continue
                val endM = endParts[1].toIntOrNull() ?: continue

                val startZdt = targetDate.atTime(startH, startM).atZone(ZONE_AMSTERDAM)
                var endZdt = targetDate.atTime(endH, endM).atZone(ZONE_AMSTERDAM)
                if (!endZdt.isAfter(startZdt)) {
                    endZdt = endZdt.plusDays(1)
                }

                entries.add(
                    EpgEntry(
                        title = name,
                        startEpochMs = startZdt.toInstant().toEpochMilli(),
                        endEpochMs = endZdt.toInstant().toEpochMilli()
                    )
                )
            }
        }

        return entries.sortedBy { it.startEpochMs }
    }
}

/**
 * Centrale EpgRepository die EpgProvider implementeert.
 * Bevat de expliciete tabelkoppeling tussen radiozenders en de betreffende platform-adapter + URL.
 */
class EpgRepository : EpgProvider {

    enum class Platform {
        TALPA,
        NPO
    }

    data class StationEpgConfig(
        val platform: Platform,
        val programmeringUrl: String
    )

    companion object {
        // Expliciete tabel van ondersteunde zenders en hun EPG platform + URL
        val STATION_CONFIG_TABLE: Map<String, StationEpgConfig> = mapOf(
            // Talpa-platform
            "radio-538" to StationEpgConfig(Platform.TALPA, "https://www.538.nl/programmering"),
            "radio_538" to StationEpgConfig(Platform.TALPA, "https://www.538.nl/programmering"),
            "radio-10" to StationEpgConfig(Platform.TALPA, "https://www.radio10.nl/programmering"),
            "sky-radio" to StationEpgConfig(Platform.TALPA, "https://www.skyradio.nl/programmering"),
            "sky_radio" to StationEpgConfig(Platform.TALPA, "https://www.skyradio.nl/programmering"),
            "radio-veronica" to StationEpgConfig(Platform.TALPA, "https://www.radioveronica.nl/programmering"),

            // NPO-platform
            "npo-radio-1-nos" to StationEpgConfig(Platform.NPO, "https://www.nporadio1.nl/gids"),
            "npo_radio_1" to StationEpgConfig(Platform.NPO, "https://www.nporadio1.nl/gids"),
            "npo-radio-2" to StationEpgConfig(Platform.NPO, "https://www.nporadio2.nl/programmering"),
            "npo_radio_2" to StationEpgConfig(Platform.NPO, "https://www.nporadio2.nl/programmering"),
            "npo-3fm-serious-radio" to StationEpgConfig(Platform.NPO, "https://www.npo3fm.nl/programmering"),
            "npo-3fm-alternative" to StationEpgConfig(Platform.NPO, "https://www.npo3fm.nl/programmering"),
            "npo-radio-4" to StationEpgConfig(Platform.NPO, "https://www.npoklassiek.nl/gids"),
            "npo-radio-4-concerten" to StationEpgConfig(Platform.NPO, "https://www.npoklassiek.nl/gids"),
            "npo-radio-5" to StationEpgConfig(Platform.NPO, "https://www.nporadio5.nl/programmering")
        )

        fun supportedStationIds(): Set<String> = STATION_CONFIG_TABLE.keys

        fun extractNextDataJson(html: String): String? {
            val regex = Regex("""<script[^>]*id=["']__NEXT_DATA__["'][^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
            val match = regex.find(html) ?: return null
            return match.groupValues[1].trim()
        }
    }

    fun supportedStationIds(): Set<String> = Companion.supportedStationIds()

    override suspend fun getSchedule(stationId: String, date: LocalDate): List<EpgEntry> = withContext(Dispatchers.IO) {
        val config = STATION_CONFIG_TABLE[stationId] ?: return@withContext emptyList()

        try {
            val html = fetchHtml(config.programmeringUrl) ?: return@withContext emptyList()
            val nextDataJson = extractNextDataJson(html) ?: return@withContext emptyList()

            when (config.platform) {
                Platform.TALPA -> TalpaEpgAdapter.parseJson(nextDataJson, date)
                Platform.NPO -> NpoEpgAdapter.parseJson(nextDataJson, date)
            }
        } catch (_: Throwable) {
            // Foutafhandeling: bij netwerkfouten of parse-fouten altijd een lege lijst teruggeven (geen exception naar UI)
            emptyList()
        }
    }

    private fun fetchHtml(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlStr)
            conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile) RadioMuziek/1.0")
            conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")

            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                return null
            }

            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                reader.readText()
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
