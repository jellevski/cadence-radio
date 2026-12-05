package nl.jelle.radiomuziek.ytmusic

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure parser voor InnerTube-responses (zoekresultaten en spelerresponses).
 * Geïsoleerd van netwerk en Android UI zodat deze direct in JVM-unittests getoetst kan worden.
 */
object YtResponseParser {

    private val TIME_REGEX = Regex("""^(\d+:)?\d{1,2}:\d{2}$""")

    /**
     * Parseert de JSON van een InnerTube WEB_REMIX zoekrespons naar een lijst van [YtTrack] objecten.
     * Doorzoekt de JSON-boom recursief naar alle [musicResponsiveListItemRenderer]-objecten.
     */
    fun parseSearchResponse(json: String): List<YtTrack> {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw YtMusicException("Ongeldige JSON in zoekrespons: ${e.message}")
        }
        val renderers = findResponsiveListItemRenderers(root)
        val tracks = ArrayList<YtTrack>(renderers.size)

        for (renderer in renderers) {
            val track = parseListItemRenderer(renderer)
            if (track != null) {
                tracks.add(track)
            }
        }
        return tracks
    }

    /**
     * Parseert de JSON van een InnerTube player-respons (bijv. IOS of ANDROID client)
     * en selecteert de beste audiostream conform de prioriteitsregels.
     */
    fun parsePlayerResponse(json: String): YtAudioStream {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw YtMusicException("Ongeldige JSON in playerrespons: ${e.message}")
        }

        val playability = root.optJSONObject("playabilityStatus")
        val status = playability?.optString("status").orEmpty()
        if (status != "OK") {
            val reason = playability?.optString("reason")?.takeIf { it.isNotBlank() }
                ?: if (status.isNotBlank()) "Status $status" else "Onbekende status"
            throw YtMusicException("YouTube Music weigert dit nummer: $reason")
        }

        val streamingData = root.optJSONObject("streamingData")
            ?: throw YtMusicException("YouTube Music streamingData ontbreekt in playerrespons")

        val adaptiveFormats = streamingData.optJSONArray("adaptiveFormats")
            ?: throw YtMusicException("YouTube Music adaptiveFormats ontbreekt in playerrespons")

        val audioFormats = ArrayList<FormatCandidate>()
        for (i in 0 until adaptiveFormats.length()) {
            val formatObj = adaptiveFormats.optJSONObject(i) ?: continue
            val url = formatObj.optString("url", "").trim()
            if (url.isEmpty()) {
                // Sla signatureCipher / cipher of lege url's over
                continue
            }
            val mimeType = formatObj.optString("mimeType", "")
            if (!mimeType.startsWith("audio/")) {
                continue
            }
            val itag = formatObj.optInt("itag", 0)
            val bitrate = formatObj.optInt("bitrate", 0)
            val contentLength = formatObj.optString("contentLength", "").toLongOrNull()
                ?: formatObj.optLong("contentLength", 0L)

            audioFormats.add(
                FormatCandidate(
                    itag = itag,
                    url = url,
                    mimeType = mimeType,
                    bitrate = bitrate,
                    contentLength = contentLength
                )
            )
        }

        if (audioFormats.isEmpty()) {
            throw YtMusicException("Geen geschikte audiostreams gevonden in playerrespons")
        }

        // Formaatkeuze conform bewezen specificatie:
        // 1. itag 140 (audio/mp4, AAC) als die er is;
        // 2. anders de audio/mp4-format met de hoogste bitrate;
        // 3. anders itag 251, dan 250, dan 249 (audio/webm opus);
        // 4. anders de audio-format met de hoogste bitrate.
        val chosen = audioFormats.firstOrNull { it.itag == 140 }
            ?: audioFormats.filter { it.mimeType.startsWith("audio/mp4") }.maxByOrNull { it.bitrate }
            ?: audioFormats.firstOrNull { it.itag == 251 }
            ?: audioFormats.firstOrNull { it.itag == 250 }
            ?: audioFormats.firstOrNull { it.itag == 249 }
            ?: audioFormats.maxByOrNull { it.bitrate }
            ?: throw YtMusicException("Geen geschikt audioformaat kunnen selecteren")

        return YtAudioStream(
            url = chosen.url,
            mimeType = chosen.mimeType,
            bitrate = chosen.bitrate,
            contentLength = chosen.contentLength
        )
    }

    private data class FormatCandidate(
        val itag: Int,
        val url: String,
        val mimeType: String,
        val bitrate: Int,
        val contentLength: Long
    )

    private fun parseListItemRenderer(renderer: JSONObject): YtTrack? {
        val flexCols = renderer.optJSONArray("flexColumns")

        // 1. videoId:
        // Eerste run met navigationEndpoint.watchEndpoint.videoId;
        // Val terug op overlay.musicItemThumbnailOverlayRenderer.content.musicPlayButtonRenderer.playNavigationEndpoint.watchEndpoint.videoId
        var videoId = extractVideoIdFromFlexColumns(flexCols)
        if (videoId.isNullOrBlank()) {
            videoId = renderer.optJSONObject("overlay")
                ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("musicPlayButtonRenderer")
                ?.optJSONObject("playNavigationEndpoint")
                ?.optJSONObject("watchEndpoint")
                ?.optString("videoId")
        }
        if (videoId.isNullOrBlank()) {
            videoId = renderer.optJSONObject("playlistItemData")?.optString("videoId")
        }
        if (videoId.isNullOrBlank()) {
            // Sla items zonder videoId over
            return null
        }

        // 2. titel: flexColumns[0].musicResponsiveListItemFlexColumnRenderer.text.runs[0].text
        val title = flexCols?.optJSONObject(0)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs")
            ?.optJSONObject(0)
            ?.optString("text")
            .orEmpty()

        // 3. subregel: alle text-waarden van flexColumns[1].musicResponsiveListItemFlexColumnRenderer.text.runs aaneen
        val col1Runs = flexCols?.optJSONObject(1)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs")

        val sb = StringBuilder()
        if (col1Runs != null) {
            for (i in 0 until col1Runs.length()) {
                val runObj = col1Runs.optJSONObject(i)
                val text = runObj?.optString("text").orEmpty()
                sb.append(text)
            }
        }
        val subtitle = sb.toString()

        // 4. artiest = eerste segment, album = tweede segment (als minstens 2 segmenten), duur = laatste segment dat op een tijd lijkt
        val segments = subtitle.split("•").map { it.trim() }.filter { it.isNotEmpty() }
        val artist = segments.firstOrNull().orEmpty()
        val timeSegment = segments.lastOrNull { TIME_REGEX.matches(it) }
        val durationMs = parseDurationMs(timeSegment)

        val album = if (segments.size >= 2) {
            val second = segments[1]
            if (second == timeSegment) "" else second
        } else {
            ""
        }

        // 5. thumbnail: thumbnail.musicThumbnailRenderer.thumbnail.thumbnails -> laatste element met de grootste url
        val thumbnails = renderer.optJSONObject("thumbnail")
            ?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")

        val thumbnailUrl = if (thumbnails != null && thumbnails.length() > 0) {
            thumbnails.optJSONObject(thumbnails.length() - 1)?.optString("url").orEmpty()
        } else {
            ""
        }

        return YtTrack(
            videoId = videoId,
            title = title,
            artists = artist,
            album = album,
            durationMs = durationMs,
            thumbnailUrl = thumbnailUrl,
            subtitle = subtitle
        )
    }

    private fun extractVideoIdFromFlexColumns(flexCols: JSONArray?): String? {
        if (flexCols == null) return null
        for (i in 0 until flexCols.length()) {
            val col = flexCols.optJSONObject(i)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            val runs = col?.optJSONObject("text")?.optJSONArray("runs") ?: continue
            for (r in 0 until runs.length()) {
                val runObj = runs.optJSONObject(r) ?: continue
                val vid = runObj.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("watchEndpoint")
                    ?.optString("videoId")
                if (!vid.isNullOrBlank()) {
                    return vid
                }
            }
        }
        return null
    }

    /**
     * Converteert een tijdweergave zoals "m:ss" of "h:mm:ss" naar milliseconden.
     * Retourneert 0L indien ongeldig of niet aanwezig.
     */
    fun parseDurationMs(timeStr: String?): Long {
        if (timeStr.isNullOrBlank()) return 0L
        val parts = timeStr.trim().split(":")
        return try {
            when (parts.size) {
                2 -> {
                    val minutes = parts[0].toLong()
                    val seconds = parts[1].toLong()
                    (minutes * 60 + seconds) * 1000L
                }
                3 -> {
                    val hours = parts[0].toLong()
                    val minutes = parts[1].toLong()
                    val seconds = parts[2].toLong()
                    (hours * 3600 + minutes * 60 + seconds) * 1000L
                }
                else -> 0L
            }
        } catch (_: Exception) {
            0L
        }
    }

    /**
     * Doorzoekt recursief de JSON-boom naar alle objecten onder de sleutel "musicResponsiveListItemRenderer".
     * Behoudt de exacte bronvolgorde.
     */
    fun findResponsiveListItemRenderers(node: Any?): List<JSONObject> {
        val result = mutableListOf<JSONObject>()
        fun traverse(current: Any?) {
            when (current) {
                is JSONObject -> {
                    val keys = current.keys()
                    while (keys.hasNext()) {
                        val key = keys.next().toString()
                        if (key == "musicResponsiveListItemRenderer") {
                            val renderer = current.optJSONObject(key)
                            if (renderer != null) {
                                result.add(renderer)
                            }
                        } else {
                            traverse(current.opt(key))
                        }
                    }
                }
                is JSONArray -> {
                    for (i in 0 until current.length()) {
                        traverse(current.opt(i))
                    }
                }
            }
        }
        traverse(node)
        return result
    }

    /**
     * Parseert de JSON van de InnerTube `browse` (browseId="FEmusic_home")
     * respons naar een lijst van carrousel-secties ("Snelle keuzes",
     * mood-afspeellijsten). Doorzoekt de JSON-boom recursief naar alle
     * [musicCarouselShelfRenderer]-objecten, in bronvolgorde.
     */
    fun parseHomeSections(json: String): List<YtHomeSection> {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw YtMusicException("Ongeldige JSON in home-respons: ${e.message}")
        }
        val shelves = findCarouselShelfRenderers(root)
        val sections = ArrayList<YtHomeSection>(shelves.size)
        for (shelf in shelves) {
            val title = shelf.optJSONObject("header")
                ?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
                ?.optJSONObject("title")
                ?.optJSONArray("runs")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
            val itemsJson = shelf.optJSONArray("contents") ?: continue
            val items = ArrayList<YtHomeItem>(itemsJson.length())
            for (i in 0 until itemsJson.length()) {
                val entry = itemsJson.optJSONObject(i) ?: continue
                val twoRow = entry.optJSONObject("musicTwoRowItemRenderer") ?: continue
                val item = parseTwoRowItemRenderer(twoRow) ?: continue
                items.add(item)
            }
            if (items.isNotEmpty()) {
                sections.add(YtHomeSection(title = title, items = items))
            }
        }
        return sections
    }

    private fun parseTwoRowItemRenderer(renderer: JSONObject): YtHomeItem? {
        val browseId = renderer.optJSONObject("navigationEndpoint")
            ?.optJSONObject("browseEndpoint")
            ?.optString("browseId")
            .orEmpty()
        if (browseId.isBlank()) return null

        val title = renderer.optJSONObject("title")
            ?.optJSONArray("runs")
            ?.optJSONObject(0)
            ?.optString("text")
            .orEmpty()

        val subtitleRuns = renderer.optJSONObject("subtitle")?.optJSONArray("runs")
        val subtitleBuilder = StringBuilder()
        if (subtitleRuns != null) {
            for (i in 0 until subtitleRuns.length()) {
                subtitleBuilder.append(subtitleRuns.optJSONObject(i)?.optString("text").orEmpty())
            }
        }

        val thumbnails = renderer.optJSONObject("thumbnailRenderer")
            ?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
        val thumbnailUrl = if (thumbnails != null && thumbnails.length() > 0) {
            thumbnails.optJSONObject(thumbnails.length() - 1)?.optString("url").orEmpty()
        } else {
            ""
        }

        return YtHomeItem(
            browseId = browseId,
            title = title,
            subtitle = subtitleBuilder.toString(),
            thumbnailUrl = thumbnailUrl,
        )
    }

    /**
     * Doorzoekt recursief de JSON-boom naar alle objecten onder de sleutel
     * "musicCarouselShelfRenderer", in bronvolgorde.
     */
    fun findCarouselShelfRenderers(node: Any?): List<JSONObject> {
        val result = mutableListOf<JSONObject>()
        fun traverse(current: Any?) {
            when (current) {
                is JSONObject -> {
                    val keys = current.keys()
                    while (keys.hasNext()) {
                        val key = keys.next().toString()
                        if (key == "musicCarouselShelfRenderer") {
                            val renderer = current.optJSONObject(key)
                            if (renderer != null) {
                                result.add(renderer)
                            }
                        } else {
                            traverse(current.opt(key))
                        }
                    }
                }
                is JSONArray -> {
                    for (i in 0 until current.length()) {
                        traverse(current.opt(i))
                    }
                }
            }
        }
        traverse(node)
        return result
    }
}

