package nl.jelle.radiomuziek.podcast

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * RSS 2.0 en iTunes Podcast Feed Parser.
 * Gebruikt Android's ingebouwde XmlPullParser voor snelle en streaming parsing
 * van podcast feeds zonder externe bibliotheken.
 */
object PodcastFeedParser {

    const val DEFAULT_FEED_LIMIT = 150
    const val DEFAULT_FEED_MARGIN = 100
    const val DEFAULT_MAX_EPISODES = DEFAULT_FEED_LIMIT + DEFAULT_FEED_MARGIN

    private val RFC1123_FORMATS = listOf(
        SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US),
        SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US),
        SimpleDateFormat("dd MMM yyyy HH:mm:ss Z", Locale.US),
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    )

    private val DUTCH_DISPLAY_DATE_FORMAT = SimpleDateFormat("d MMM yyyy", Locale("nl", "NL"))

    data class ParsedPodcastFeed(
        val title: String,
        val description: String,
        val author: String,
        val artworkUrl: String?,
        val episodes: List<PodcastEpisode>
    )

    /**
     * Parseert een RSS podcast feed stream naar [ParsedPodcastFeed].
     * Parseert streaming en stopt met verzamelen zodra [maxEpisodes] bereikt is,
     * om traagheid en geheugendruk bij grote feeds (bijv. 2000+ items) te voorkomen.
     */
    fun parse(
        inputStream: InputStream,
        podcastId: String,
        fallbackTitle: String = "",
        maxEpisodes: Int = DEFAULT_MAX_EPISODES
    ): ParsedPodcastFeed {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        val parser = factory.newPullParser()
        parser.setInput(inputStream, "UTF-8")

        var eventType = parser.eventType
        var inChannel = false
        var inItem = false

        var channelTitle = fallbackTitle
        var channelDescription = ""
        var channelAuthor = ""
        var channelArtworkUrl: String? = null

        // Item tijdelijke velden
        var itemTitle = ""
        var itemDescription = ""
        var itemPubDate = ""
        var itemPubEpochMs = 0L
        var itemDurationStr = ""
        var itemDurationMs = 0L
        var itemAudioUrl = ""
        var itemEnclosureLength = 0L
        var itemGuid = ""
        var itemArtworkUrl: String? = null

        val episodes = mutableListOf<PodcastEpisode>()

        while (eventType != XmlPullParser.END_DOCUMENT) {
            val tagName = parser.name?.lowercase(Locale.US)

            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (tagName) {
                        "channel" -> {
                            inChannel = true
                        }
                        "item" -> {
                            inItem = true
                            itemTitle = ""
                            itemDescription = ""
                            itemPubDate = ""
                            itemPubEpochMs = 0L
                            itemDurationStr = ""
                            itemDurationMs = 0L
                            itemAudioUrl = ""
                            itemEnclosureLength = 0L
                            itemGuid = ""
                            itemArtworkUrl = null
                        }
                        "title" -> {
                            val text = safeNextText(parser).trim()
                            if (inItem) {
                                if (itemTitle.isEmpty()) itemTitle = text
                            } else if (inChannel && channelTitle.isEmpty()) {
                                channelTitle = text
                            }
                        }
                        "description" -> {
                            val text = cleanHtml(safeNextText(parser))
                            if (inItem) {
                                if (itemDescription.isEmpty()) itemDescription = text
                            } else if (inChannel && channelDescription.isEmpty()) {
                                channelDescription = text
                            }
                        }
                        "summary" -> { // itunes:summary
                            val text = cleanHtml(safeNextText(parser))
                            if (inItem) {
                                if (itemDescription.isEmpty() || itemDescription.length < text.length) {
                                    itemDescription = text
                                }
                            } else if (inChannel && channelDescription.isEmpty()) {
                                channelDescription = text
                            }
                        }
                        "author" -> { // author of itunes:author
                            val text = safeNextText(parser).trim()
                            if (!inItem && inChannel && channelAuthor.isEmpty()) {
                                channelAuthor = text
                            }
                        }
                        "image" -> {
                            // Kan <itunes:image href="..."/> of <image><url>...</url></image> zijn
                            val href = parser.getAttributeValue(null, "href")
                            if (!href.isNullOrBlank()) {
                                if (inItem) {
                                    itemArtworkUrl = href
                                } else if (channelArtworkUrl == null) {
                                    channelArtworkUrl = href
                                }
                            }
                        }
                        "url" -> {
                            // Sub-element van <image>
                            if (!inItem && channelArtworkUrl == null) {
                                channelArtworkUrl = safeNextText(parser).trim()
                            }
                        }
                        "pubdate" -> {
                            val rawDate = safeNextText(parser).trim()
                            if (inItem) {
                                val (formatted, epochMs) = parsePubDate(rawDate)
                                itemPubDate = formatted
                                itemPubEpochMs = epochMs
                            }
                        }
                        "duration" -> { // itunes:duration
                            val rawDuration = safeNextText(parser).trim()
                            if (inItem) {
                                val (displayDur, durMs) = parseDuration(rawDuration)
                                itemDurationStr = displayDur
                                itemDurationMs = durMs
                            }
                        }
                        "enclosure" -> {
                            if (inItem) {
                                val url = parser.getAttributeValue(null, "url")
                                val length = parser.getAttributeValue(null, "length")?.toLongOrNull() ?: 0L
                                if (!url.isNullOrBlank()) {
                                    itemAudioUrl = url
                                    itemEnclosureLength = length
                                }
                            }
                        }
                        "guid" -> {
                            if (inItem) {
                                itemGuid = safeNextText(parser).trim()
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (tagName == "item") {
                        inItem = false
                        if (itemAudioUrl.isNotBlank()) {
                            val episodeId = if (itemGuid.isNotBlank()) {
                                itemGuid
                            } else {
                                "${podcastId}_${itemAudioUrl.hashCode()}"
                            }
                            val effectiveTitle = itemTitle.ifBlank { "Aflevering" }
                            episodes.add(
                                PodcastEpisode(
                                    id = episodeId,
                                    podcastId = podcastId,
                                    podcastTitle = channelTitle,
                                    title = effectiveTitle,
                                    description = itemDescription,
                                    pubDate = itemPubDate,
                                    pubDateEpochMs = itemPubEpochMs,
                                    duration = itemDurationStr,
                                    durationMs = itemDurationMs,
                                    audioUrl = itemAudioUrl,
                                    enclosureLength = itemEnclosureLength,
                                    artworkUrl = itemArtworkUrl ?: channelArtworkUrl
                                )
                            )
                            // Stop met streamen/verzamelen na limiet + marge voor maximale snelheid
                            if (maxEpisodes > 0 && episodes.size >= maxEpisodes) {
                                break
                            }
                        }
                    } else if (tagName == "channel") {
                        inChannel = false
                    }
                }
            }
            eventType = parser.next()
        }

        return ParsedPodcastFeed(
            title = channelTitle,
            description = channelDescription,
            author = channelAuthor,
            artworkUrl = channelArtworkUrl,
            episodes = episodes
        )
    }

    private fun safeNextText(parser: XmlPullParser): String {
        return try {
            parser.nextText() ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * Zet HTML-tags en HTML-entiteiten om in platte tekst.
     */
    fun cleanHtml(input: String): String {
        if (input.isBlank()) return ""
        return input
            .replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Parseert een RFC 822 / ISO datumstring naar leesbare Nederlandse datum en epoch ms.
     */
    fun parsePubDate(rawDate: String): Pair<String, Long> {
        if (rawDate.isBlank()) return Pair("", 0L)
        val cleaned = rawDate.trim()

        for (format in RFC1123_FORMATS) {
            try {
                // SimpleDateFormat mutates its Calendar and number parser during parse.
                val parsed = synchronized(format) { format.parse(cleaned) }
                if (parsed != null) {
                    val formatted = synchronized(DUTCH_DISPLAY_DATE_FORMAT) {
                        DUTCH_DISPLAY_DATE_FORMAT.format(parsed)
                    }
                    return Pair(formatted, parsed.time)
                }
            } catch (_: Exception) {}
        }

        // Terugval op een korte versie van de ruwe string als parsing niet slaagt
        val fallback = if (cleaned.length > 16) cleaned.substring(0, 16).trim() else cleaned
        return Pair(fallback, 0L)
    }

    /**
     * Parseert duur (bijv. "00:26:55", "26:55", of "1615" seconden) naar leesbare tekst en ms.
     */
    fun parseDuration(raw: String): Pair<String, Long> {
        val cleaned = raw.trim()
        if (cleaned.isBlank()) return Pair("", 0L)

        // Geval 1: Alleen seconden (bijv. "1615")
        val totalSecsDirect = cleaned.toLongOrNull()
        if (totalSecsDirect != null) {
            val minutes = totalSecsDirect / 60
            val display = if (minutes < 60) "${minutes} min" else "${minutes / 60}u ${minutes % 60}m"
            return Pair(display, totalSecsDirect * 1000L)
        }

        // Geval 2: "HH:mm:ss" of "mm:ss"
        val parts = cleaned.split(":")
        try {
            when (parts.size) {
                3 -> {
                    val h = parts[0].toLong()
                    val m = parts[1].toLong()
                    val s = parts[2].toLong()
                    val totalSec = h * 3600 + m * 60 + s
                    val display = if (h > 0) "${h}u ${m}m" else "${m} min"
                    return Pair(display, totalSec * 1000L)
                }
                2 -> {
                    val m = parts[0].toLong()
                    val s = parts[1].toLong()
                    val totalSec = m * 60 + s
                    return Pair("${m} min", totalSec * 1000L)
                }
            }
        } catch (_: Exception) {}

        return Pair(cleaned, 0L)
    }
}
