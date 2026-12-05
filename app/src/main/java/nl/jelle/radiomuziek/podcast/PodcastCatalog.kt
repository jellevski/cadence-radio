package nl.jelle.radiomuziek.podcast

import android.util.Log
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Publieke podcastcatalogus en zoekservice.
 * Gebruikt uitsluitend echte, publiek geverifieerde RSS-bronnen en de officiële
 * publieke iTunes Search API voor het zoeken op podcastnaam en categorie.
 */
object PodcastCatalog {

    private const val TAG = "PodcastCatalog"
    private const val ITUNES_SEARCH_URL = "https://itunes.apple.com/search"

    /**
     * Curated international catalog of verified, publicly reachable podcasts
     * spanning news, culture, science, stories, music, sports, and comedy.
     */
    val FEATURED_PODCASTS: List<Podcast> = listOf(
        Podcast(
            id = "bbc_global_news",
            title = "Global News Podcast",
            author = "BBC World Service",
            description = "The day's top stories from BBC News, published twice a day on weekdays and daily on weekends.",
            feedUrl = "https://podcasts.files.bbci.co.uk/p02nq0gn.rss",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/f1/4f/d1/f14fd1cf-7b5c-0bb7-683d-325c83bb089e/mza_17540730169954302156.jpg/600x600bb.jpg",
            genre = "News & Current Affairs",
            episodeCount = 3102
        ),
        Podcast(
            id = "npr_news_now",
            title = "NPR News Now",
            author = "NPR",
            description = "The latest news in five minutes, updated hourly from NPR.",
            feedUrl = "https://feeds.npr.org/500005/podcast.xml",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/27/a0/ab/27a0abb7-817f-d80c-4fed-6fd04d424333/mza_16804553558295235422.jpg/600x600bb.jpg",
            genre = "Daily News",
            episodeCount = 4
        ),
        Podcast(
            id = "npr_planet_money",
            title = "Planet Money",
            author = "NPR",
            description = "The economy explained through creative storytelling, business news, and policy.",
            feedUrl = "https://feeds.npr.org/510289/podcast.xml",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/85/df/53/85df5334-0fae-28a9-2bc4-b97b81061d0e/mza_10839245066228881011.jpg/600x600bb.jpg",
            genre = "Business & News",
            episodeCount = 710
        ),
        Podcast(
            id = "wnyc_radiolab",
            title = "Radiolab",
            author = "WNYC Studios",
            description = "Investigating big questions across science, philosophy, and human culture.",
            feedUrl = "https://feeds.simplecast.com/EmVW7VGp",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/2b/b2/4d/2bb24d28-f3bb-916f-6bf3-9e125ba5219b/mza_4476298389845914795.jpg/600x600bb.jpg",
            genre = "Science & Culture",
            episodeCount = 878
        ),
        Podcast(
            id = "darknet_diaries",
            title = "Darknet Diaries",
            author = "Jack Rhysider",
            description = "True stories from the dark side of the Internet, cybersecurity, and technology.",
            feedUrl = "https://podcast.darknetdiaries.com",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts122/v4/3a/80/a7/3a80a7db-5620-f77b-9935-016e61cc2fbc/mza_9399859904175514567.jpg/600x600bb.jpg",
            genre = "Technology & Stories",
            episodeCount = 197
        ),
        Podcast(
            id = "simplecast_99_percent_invisible",
            title = "99% Invisible",
            author = "Roman Mars",
            description = "A sound-rich exploration of the unnoticed architecture, arts, and design that shape our world.",
            feedUrl = "https://feeds.simplecast.com/BqbsxVfO",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/79/d0/35/79d035ea-9043-b43e-7380-33cd47bd968b/mza_2606971010425550919.jpg/600x600bb.jpg",
            genre = "Culture & Arts",
            episodeCount = 857
        ),
        Podcast(
            id = "simplecast_freakonomics_radio",
            title = "Freakonomics Radio",
            author = "Freakonomics Radio + Stitcher",
            description = "Discovering the hidden side of everything in society, economics, and everyday culture.",
            feedUrl = "https://feeds.simplecast.com/Y8lFbOT4",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts115/v4/f7/0c/c5/f70cc540-ce36-d96f-b111-c970aad5505c/mza_17703422762227531425.jpg/600x600bb.jpg",
            genre = "Society & Culture",
            episodeCount = 1024
        ),
        Podcast(
            id = "vox_criminal",
            title = "Criminal",
            author = "Vox Media Podcast Network",
            description = "Stories of people who've done wrong, been wronged, or gotten caught somewhere in the middle.",
            feedUrl = "https://feeds.megaphone.fm/VMP7924981569",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/bd/98/22/bd9822cc-b8e0-59de-5809-45926a0ee5f3/mza_2331604259390110897.jpeg/600x600bb.jpg",
            genre = "True Crime & Stories",
            episodeCount = 512
        ),
        Podcast(
            id = "dan_carlin_hardcore_history",
            title = "Dan Carlin's Hardcore History",
            author = "Dan Carlin",
            description = "Long-form deep dives into pivotal moments and stories from world history.",
            feedUrl = "https://feeds.feedburner.com/dancarlin/history?format=xml",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts115/v4/49/b7/eb/49b7eb32-8f08-6fac-aadb-2f002131fe5f/mza_15196161972010256532.jpg/600x600bb.jpg",
            genre = "History & Stories",
            episodeCount = 13
        ),
        Podcast(
            id = "song_exploder",
            title = "Song Exploder",
            author = "Hrishikesh Hirway",
            description = "Musicians take apart their songs and, piece by piece, tell the story of how they were made.",
            feedUrl = "https://feed.songexploder.net/SongExploder",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts221/v4/05/7b/35/057b3588-c74c-0334-d8ef-c6b8166d4afc/mza_12324100546486323942.jpg/600x600bb.jpg",
            genre = "Music",
            episodeCount = 383
        ),
        Podcast(
            id = "vulture_switched_on_pop",
            title = "Switched on Pop",
            author = "Vulture",
            description = "Musicologist Nate Sloan and songwriter Charlie Harding break down the making and meaning of pop music.",
            feedUrl = "https://feeds.megaphone.fm/switchedonpop",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/d0/23/60/d02360bb-d259-0b5a-9a36-191fc0b9ada7/mza_16956768187482662583.jpeg/600x600bb.jpg",
            genre = "Music & Pop",
            episodeCount = 564
        ),
        Podcast(
            id = "guardian_football_weekly",
            title = "Football Weekly",
            author = "The Guardian",
            description = "Insightful analysis and discussion covering Premier League, European, and international football.",
            feedUrl = "https://www.theguardian.com/football/series/footballweekly/podcast.xml",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/13/3b/31/133b319e-f63e-e834-14c0-365b5b5b164f/mza_1139718417983416843.jpg/600x600bb.jpg",
            genre = "Sports & Football",
            episodeCount = 527
        ),
        Podcast(
            id = "audioboom_no_such_thing_as_a_fish",
            title = "No Such Thing As A Fish",
            author = "No Such Thing As A Fish",
            description = "Weekly comedy panel show from the QI Elves sharing the most bizarre facts they learned this week.",
            feedUrl = "https://audioboom.com/channels/2399216.rss",
            artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/Podcasts211/v4/6f/9b/4c/6f9b4c39-3c1a-d7c7-9264-b0ed14579e08/mza_7947053701740283670.png/600x600bb.jpg",
            genre = "Comedy & Humor",
            episodeCount = 868
        ),
        Podcast(
            id = "npo_de_dag",
            title = "De Dag",
            author = "NPO Radio 1 / NOS",
            description = "Iedere werkdag een verdieping bij het nieuws van vandaag door NOS en NPO Radio 1 (Dutch).",
            feedUrl = "https://podcast.npo.nl/feed/de-dag.xml",
            artworkUrl = "https://podcast.npo.nl/data/thumb/de-dag.1400.8585e6e74b55200e4a654eef337073d5.jpg",
            genre = "News & Politics",
            episodeCount = 100
        ),
        Podcast(
            id = "buzzsprout_maarten_van_rossem",
            title = "Maarten van Rossem - De Podcast",
            author = "T-talks / Maarten van Rossem",
            description = "Historicus Maarten van Rossem analyseert maatschappelijke en politieke gebeurtenissen met scherpe humor en historische context (Dutch).",
            feedUrl = "https://feeds.buzzsprout.com/1043743.rss",
            artworkUrl = "https://storage.buzzsprout.com/i3p2zhbz4szcype0mxtev735re3a?.jpg",
            genre = "News & Society",
            episodeCount = 350
        )
    )

    /**
     * Zoekt in de gecureerde basiscollectie op zoekterm.
     */
    fun searchLocalCatalog(query: String): List<Podcast> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return FEATURED_PODCASTS
        return FEATURED_PODCASTS.filter {
            it.title.lowercase(Locale.US).contains(q) ||
                it.author.lowercase(Locale.US).contains(q) ||
                it.description.lowercase(Locale.US).contains(q) ||
                it.genre.lowercase(Locale.US).contains(q)
        }
    }

    /**
     * Filtert de lokale catalogus op categorie.
     */
    fun getCategoryPodcasts(category: PodcastCategory): List<Podcast> {
        if (category == PodcastCategory.ALL) return FEATURED_PODCASTS
        return FEATURED_PODCASTS.filter { podcast ->
            category.searchTerms.any { term ->
                podcast.genre.lowercase(Locale.US).contains(term) ||
                    podcast.title.lowercase(Locale.US).contains(term) ||
                    podcast.description.lowercase(Locale.US).contains(term)
            }
        }
    }

    /**
     * Maps the active device/app language to an iTunes Search storefront country code.
     */
    private fun defaultSearchCountry(): String =
        when (Locale.getDefault().language.lowercase(Locale.US)) {
            "nl" -> "nl"
            "en" -> "us"
            "es" -> "es"
            "de" -> "de"
            "fr" -> "fr"
            "it" -> "it"
            "pt" -> "br"
            "pl" -> "pl"
            "sv" -> "se"
            else -> "us"
        }

    /**
     * Zoekt podcasts op naam of trefwoord via de publieke iTunes Search API.
     * Retourneert uitsluitend resultaten met een geldige RSS feedUrl.
     */
    fun searchPublicPodcasts(
        query: String,
        limit: Int = 25,
        country: String = defaultSearchCountry()
    ): List<Podcast> {
        val q = query.trim()
        if (q.isEmpty()) return FEATURED_PODCASTS

        val results = mutableListOf<Podcast>()
        var connection: HttpURLConnection? = null

        try {
            val encodedQuery = URLEncoder.encode(q, "UTF-8")
            val resolvedCountry = URLEncoder.encode(
                country.trim().lowercase(Locale.US).ifEmpty { defaultSearchCountry() },
                "UTF-8"
            )
            val urlString = "$ITUNES_SEARCH_URL?media=podcast&country=$resolvedCountry&term=$encodedQuery&limit=$limit"
            val url = URL(urlString)

            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("User-Agent", "CadenceApp/7.4.0")
                setRequestProperty("Accept", "application/json")
            }

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val reader = BufferedReader(InputStreamReader(connection.inputStream, "UTF-8"))
                val responseText = reader.use { it.readText() }
                val json = JSONObject(responseText)
                val items = json.optJSONArray("results")

                if (items != null) {
                    for (i in 0 until items.length()) {
                        val item = items.getJSONObject(i)
                        val feedUrl = item.optString("feedUrl", "").trim()
                        if (feedUrl.isNotEmpty() && feedUrl.startsWith("http")) {
                            val id = item.optLong("collectionId", 0L).let {
                                if (it != 0L) it.toString() else "itunes_$i"
                            }
                            val title = item.optString("collectionName", item.optString("trackName", "Podcast")).trim()
                            val author = item.optString("artistName", "Unknown").trim()
                            val artwork = item.optString("artworkUrl600", item.optString("artworkUrl100", "")).ifEmpty { null }
                            val genre = item.optString("primaryGenreName", "General").trim()
                            val trackCount = item.optInt("trackCount", 0)

                            results.add(
                                Podcast(
                                    id = id,
                                    title = title,
                                    author = author,
                                    description = "$genre • $trackCount episodes",
                                    feedUrl = feedUrl,
                                    artworkUrl = artwork,
                                    genre = genre,
                                    episodeCount = trackCount
                                )
                            )
                        }
                    }
                }
            } else {
                Log.w(TAG, "iTunes search API response code: ${connection.responseCode}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fout bij zoeken via iTunes search API", e)
        } finally {
            connection?.disconnect()
        }

        // Als er online resultaten zijn, combineer met eventuele lokale matches
        return if (results.isNotEmpty()) {
            results
        } else {
            searchLocalCatalog(q)
        }
    }

    /**
     * Zoekt podcasts op categorie via de publieke iTunes API of lokale catalogus.
     */
    fun searchCategoryPodcasts(category: PodcastCategory): List<Podcast> {
        if (category == PodcastCategory.ALL) {
            return FEATURED_PODCASTS
        }
        val searchTerm = category.searchTerms.firstOrNull() ?: "podcast"
        val onlineResults = searchPublicPodcasts(searchTerm, limit = 20)
        return if (onlineResults.isNotEmpty()) {
            onlineResults
        } else {
            getCategoryPodcasts(category)
        }
    }
}
