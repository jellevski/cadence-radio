package nl.jelle.radiomuziek.ytmusic

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Zelfstandige client voor YouTube Music via de InnerTube API.
 * Biedt methoden voor het zoeken naar nummers en het opvragen van directe afspeelstreams.
 */
object YtInnerTubeClient {

    const val YT_AUDIO_URI_PREFIX = "ytmusic://audio/"

    private const val CHROME_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"

    /**
     * User-Agent waarmee de audioblokken bij googlevideo worden opgehaald.
     * Deze hoort bij de client waarmee de stream-URL is aangemaakt.
     */
    const val STREAM_USER_AGENT =
        "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)"

    /**
     * Zoals [STREAM_USER_AGENT], maar voor de VISIONOS-client (zie [resolveProgressiveBlocking]).
     * Deze client levert een **progressieve** audio-URL op (gewone Range-GET, volledige track,
     * geen SABR/UMP, geen po_token nodig) — gemeten 2026-11-14: itag 140, volledige duur,
     * terwijl IOS/ANDROID via SABR na ±70s stoppen zonder geaccepteerd attestation-token.
     */
    const val VISIONOS_USER_AGENT =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15"

    /** Maximale omvang van één googlevideo-verzoek (harde limiet van YouTube). */
    const val STREAM_CHUNK_BYTES = 1024L * 1024L

    /** Clientversie van de VISIONOS-InnerTube-client (gemeten 2026-11-14 via yt-dlp). */
    private const val VISIONOS_CLIENT_VERSION = "1.02"

    /** Terugvalwaarde voor `signatureTimestamp` als www.youtube.com niet bereikbaar is. */
    private const val STS_FALLBACK = 20767

    private const val CONFIG_TTL_MS = 6 * 60 * 60 * 1000L // 6 uur
    private const val AUDIO_CACHE_TTL_MS = 10 * 60 * 1000L // 10 minuten

    data class YtConfig(
        val apiKey: String,
        val clientVersion: String,
        val visitorData: String? = null,
    )

    @Volatile
    private var cachedConfig: YtConfig? = null

    @Volatile
    private var cachedConfigTime: Long = 0L

    /** Bezoeker-ID van YouTube Music; nodig om een po_token aan te vragen. */
    @Volatile
    private var visitorData: String? = null

    /**
     * `signatureTimestamp` van www.youtube.com (veld `STS` in de paginaconfiguratie).
     * Vereist voor de VISIONOS-player-aanroep; zonder deze waarde weigert YouTube
     * de respons niet, maar levert soms een leeg of ongeldig audioformaat.
     */
    @Volatile
    private var cachedSts: Int? = null

    @Volatile
    private var cachedStsTime: Long = 0L

    private val audioCache = ConcurrentHashMap<String, Pair<YtAudioStream, Long>>()

    private val sabrCache = ConcurrentHashMap<String, Pair<SabrBootstrap, Long>>()

    private data class SabrClient(
        val clientName: String,
        val clientVersion: String,
        val userAgent: String,
        val clientNumber: String,
        val extraFields: Map<String, Any>,
    )

    private val SABR_CLIENTS = listOf(
        SabrClient(
            clientName = "IOS",
            clientVersion = "20.10.4",
            userAgent = STREAM_USER_AGENT,
            clientNumber = "5",
            extraFields = mapOf(
                "deviceMake" to "Apple",
                "deviceModel" to "iPhone16,2",
                "osName" to "iPhone",
                "osVersion" to "18.3.2.22D82"
            )
        ),
        SabrClient(
            clientName = "ANDROID",
            clientVersion = "20.10.38",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
            clientNumber = "3",
            extraFields = mapOf(
                "osName" to "Android",
                "osVersion" to "14",
                "androidSdkVersion" to 34
            )
        ),
    )

    /**
     * Extraheert de videoId uit een interne ytmusic://audio/<id> URI.
     * Geeft null terug als de URI niet het verwachte prefix heeft of leeg is.
     */
    fun videoIdFromUri(uri: String): String? {
        return if (uri.startsWith(YT_AUDIO_URI_PREFIX)) {
            uri.removePrefix(YT_AUDIO_URI_PREFIX).takeIf { it.isNotBlank() }
        } else {
            null
        }
    }

    /**
     * Publieke pure parseerfunctie voor zoekresponses.
     */
    fun parseSearchResponse(json: String): List<YtTrack> =
        YtResponseParser.parseSearchResponse(json)

    /**
     * Publieke pure parseerfunctie voor playerresponses.
     */
    fun parsePlayerResponse(json: String): YtAudioStream =
        YtResponseParser.parsePlayerResponse(json)
    /**
     * Haalt de actuele InnerTube configuratie op.
     * Gebruikt in-memory cache met een TTL van 6 uur. Probeert bij expiratie
     * de waarden uit https://music.youtube.com/ te lezen via regex.
     * Mislukt dat, dan wordt direct teruggevallen op [YtConfigDefaults].
     */
    fun getConfig(): YtConfig {
        val now = System.currentTimeMillis()
        val current = cachedConfig
        if (current != null && (now - cachedConfigTime) < CONFIG_TTL_MS) {
            return current
        }
        val fetched = fetchDynamicConfig()
        val resolved = fetched ?: YtConfig(
            apiKey = YtConfigDefaults.INNERTUBE_API_KEY,
            clientVersion = YtConfigDefaults.WEB_REMIX_CLIENT_VERSION,
        )
        cachedConfig = resolved
        cachedConfigTime = now
        return resolved
    }

    private fun fetchDynamicConfig(): YtConfig? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL("https://music.youtube.com/")
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
                setRequestProperty("User-Agent", CHROME_USER_AGENT)
                setRequestProperty("Accept-Language", "nl-NL,nl;q=0.9")
                setRequestProperty("Accept-Encoding", "identity")
            }
            if (conn.responseCode !in 200..299) return null
            val html = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }

            val apiKeyRegex = Regex(""""INNERTUBE_API_KEY":"([^"]+)"""")
            val versionRegex = Regex(""""INNERTUBE_CLIENT_VERSION":"([^"]+)"""")

            val apiKey = apiKeyRegex.find(html)?.groupValues?.getOrNull(1)
            val version = versionRegex.find(html)?.groupValues?.getOrNull(1)

            if (!apiKey.isNullOrBlank() && !version.isNullOrBlank()) {
                YtConfig(apiKey = apiKey, clientVersion = version)
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Haalt `signatureTimestamp` (`STS`) op uit de HTML van www.youtube.com, gecacht
     * voor 6 uur. De VISIONOS-player-aanroep heeft deze waarde nodig.
     */
    private fun getSts(): Int {
        val now = System.currentTimeMillis()
        cachedSts?.let { if (now - cachedStsTime < CONFIG_TTL_MS) return it }
        val fetched = fetchSts()
        val resolved = fetched ?: STS_FALLBACK
        cachedSts = resolved
        cachedStsTime = now
        return resolved
    }

    private fun fetchSts(): Int? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL("https://www.youtube.com/").openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
                setRequestProperty("User-Agent", CHROME_USER_AGENT)
                setRequestProperty("Accept-Encoding", "identity")
            }
            if (conn.responseCode !in 200..299) return null
            val html = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            Regex(""""STS"\s*:\s*(\d+)""").find(html)?.groupValues?.getOrNull(1)?.toIntOrNull()
        } catch (_: Throwable) {
            null
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Haalt een **progressieve** audiostream op via de VISIONOS-InnerTube-client.
     *
     * Dit is de bewezen oplossing voor de SABR-attestation-muur: VISIONOS levert een
     * gewone googlevideo-URL die een volledige `Range: bytes=0-`-GET toestaat (gemeten
     * 2026-11-14, itag 140, volledige track, geen po_token nodig). De IOS/ANDROID-SABR-
     * route stopt na ±70s zonder geaccepteerd attestation-token; deze route heeft dat
     * probleem niet omdat er geen SABR/UMP bij betrokken is.
     *
     * Mag NIET op de Android main-thread worden aangeroepen.
     */
    fun resolveProgressiveBlocking(videoId: String, forceRefresh: Boolean = false): YtAudioStream {
        val trimmedId = videoId.trim()
        if (trimmedId.isEmpty()) {
            throw YtMusicException("Lege videoId opgegeven voor progressieve resolve")
        }
        val now = System.currentTimeMillis()
        val cached = audioCache[trimmedId]
        if (!forceRefresh && cached != null && (now - cached.second) < AUDIO_CACHE_TTL_MS) {
            return cached.first
        }

        val visitor = ensureVisitorData()
        val sts = getSts()
        val body = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "VISIONOS")
                    put("clientVersion", VISIONOS_CLIENT_VERSION)
                    put("deviceMake", "Apple")
                    put("deviceModel", "RealityDevice17,1")
                    put("osName", "visionOS")
                    put("osVersion", "26.5.23O471")
                    put("hl", "en")
                    put("timeZone", "UTC")
                    put("utcOffsetMinutes", 0)
                })
            })
            put("videoId", trimmedId)
            put("playbackContext", JSONObject().apply {
                put("contentPlaybackContext", JSONObject().apply {
                    put("html5Preference", "HTML5_PREF_WANTS")
                    put("signatureTimestamp", sts)
                })
            })
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        }.toString()

        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", VISIONOS_USER_AGENT)
                setRequestProperty("X-YouTube-Client-Name", "101")
                setRequestProperty("X-YouTube-Client-Version", VISIONOS_CLIENT_VERSION)
                setRequestProperty("Origin", "https://www.youtube.com")
                setRequestProperty("Accept-Encoding", "identity")
                if (!visitor.isNullOrBlank()) setRequestProperty("X-Goog-Visitor-Id", visitor)
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
                writer.flush()
            }
            val responseCode = conn.responseCode
            if (responseCode !in 200..299) {
                throw YtMusicException("HTTP error $responseCode bij VISIONOS player")
            }
            val json = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            val stream = parsePlayerResponse(json)
            audioCache[trimmedId] = Pair(stream, now)
            return stream
        } catch (e: YtMusicException) {
            throw e
        } catch (e: Exception) {
            throw YtMusicException("Fout bij VISIONOS player: ${e.message}")
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Blokkerende zoekaanroep naar InnerTube.
     * Mag NIET op de Android main-thread worden aangeroepen.
     */
    fun searchBlocking(query: String): List<YtTrack> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        val config = getConfig()
        val endpointUrl = "https://music.youtube.com/youtubei/v1/search?key=${config.apiKey}&prettyPrint=false"

        val body = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", config.clientVersion)
                    put("hl", "nl")
                    put("gl", "NL")
                    put("originalUrl", "https://music.youtube.com")
                })
            })
            put("query", trimmed)
            put("params", "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D")
        }.toString()

        var conn: HttpURLConnection? = null
        try {
            val url = URL(endpointUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", CHROME_USER_AGENT)
                setRequestProperty("Accept-Language", "nl-NL,nl;q=0.9")
                setRequestProperty("Origin", "https://music.youtube.com")
                setRequestProperty("Referer", "https://music.youtube.com/")
                setRequestProperty("X-YouTube-Client-Name", "67")
                setRequestProperty("X-YouTube-Client-Version", config.clientVersion)
                setRequestProperty("Accept-Encoding", "identity")
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
                writer.flush()
            }

            val responseCode = conn.responseCode
            if (responseCode !in 200..299) {
                throw YtMusicException("HTTP error $responseCode bij YouTube Music zoeken")
            }

            val responseJson = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                reader.readText()
            }

            runCatching {
                val visitor = JSONObject(responseJson)
                    .optJSONObject("responseContext")
                    ?.optString("visitorData")
                if (!visitor.isNullOrBlank()) visitorData = visitor
            }
            return parseSearchResponse(responseJson)
        } catch (e: YtMusicException) {
            throw e
        } catch (e: Exception) {
            throw YtMusicException("Fout tijdens YouTube Music zoeken: ${e.message}")
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Blokkerende browse-aanroep naar InnerTube voor de YouTube Music-startpagina
     * (browseId "FEmusic_home"): levert de carrousel-secties met moods/afspeellijsten/mixen
     * zoals die ook in de officiële app op het Home-tabblad staan.
     * Mag NIET op de Android main-thread worden aangeroepen.
     */
    fun getHomeFeedBlocking(): List<YtHomeSection> {
        val config = getConfig()
        val endpointUrl = "https://music.youtube.com/youtubei/v1/browse?key=${config.apiKey}&prettyPrint=false"

        val body = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", config.clientVersion)
                    put("hl", "nl")
                    put("gl", "NL")
                    put("originalUrl", "https://music.youtube.com")
                })
            })
            put("browseId", "FEmusic_home")
        }.toString()

        var conn: HttpURLConnection? = null
        try {
            val url = URL(endpointUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", CHROME_USER_AGENT)
                setRequestProperty("Accept-Language", "nl-NL,nl;q=0.9")
                setRequestProperty("Origin", "https://music.youtube.com")
                setRequestProperty("Referer", "https://music.youtube.com/")
                setRequestProperty("X-YouTube-Client-Name", "67")
                setRequestProperty("X-YouTube-Client-Version", config.clientVersion)
                setRequestProperty("Accept-Encoding", "identity")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
                writer.flush()
            }
            val responseCode = conn.responseCode
            if (responseCode !in 200..299) {
                throw YtMusicException("HTTP error $responseCode bij YouTube Music startpagina")
            }
            val responseJson = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            return YtResponseParser.parseHomeSections(responseJson)
        } catch (e: YtMusicException) {
            throw e
        } catch (e: Exception) {
            throw YtMusicException("Fout bij laden van de YouTube Music-startpagina: ${e.message}")
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Blokkerende browse-aanroep die de nummers van een afspeellijst/album/mix ophaalt
     * (de kaarten uit [getHomeFeedBlocking] leiden naar hier via hun `browseId`).
     * Hergebruikt dezelfde [YtTrack]-parser als zoeken, want de respons bevat dezelfde
     * `musicResponsiveListItemRenderer`-structuur.
     * Mag NIET op de Android main-thread worden aangeroepen.
     */
    fun getPlaylistTracksBlocking(browseId: String): List<YtTrack> {
        val trimmed = browseId.trim()
        if (trimmed.isEmpty()) return emptyList()

        val config = getConfig()
        val endpointUrl = "https://music.youtube.com/youtubei/v1/browse?key=${config.apiKey}&prettyPrint=false"

        val body = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", config.clientVersion)
                    put("hl", "nl")
                    put("gl", "NL")
                    put("originalUrl", "https://music.youtube.com")
                })
            })
            put("browseId", trimmed)
        }.toString()

        var conn: HttpURLConnection? = null
        try {
            val url = URL(endpointUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", CHROME_USER_AGENT)
                setRequestProperty("Accept-Language", "nl-NL,nl;q=0.9")
                setRequestProperty("Origin", "https://music.youtube.com")
                setRequestProperty("Referer", "https://music.youtube.com/")
                setRequestProperty("X-YouTube-Client-Name", "67")
                setRequestProperty("X-YouTube-Client-Version", config.clientVersion)
                setRequestProperty("Accept-Encoding", "identity")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
                writer.flush()
            }
            val responseCode = conn.responseCode
            if (responseCode !in 200..299) {
                throw YtMusicException("HTTP error $responseCode bij laden van afspeellijst")
            }
            val responseJson = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            return parseSearchResponse(responseJson)
        } catch (e: YtMusicException) {
            throw e
        } catch (e: Exception) {
            throw YtMusicException("Fout bij laden van afspeellijst: ${e.message}")
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Blokkerende audiostream-resolve aanroep.
     * Probeert eerst de IOS-client, en valt bij falen eenmalig terug op de ANDROID-client.
     * Cached geslaagde streams gedurende 10 minuten.
     * Mag NIET op de Android main-thread worden aangeroepen.
     */
    fun resolveAudioBlocking(videoId: String, forceRefresh: Boolean = false): YtAudioStream {
        val trimmedId = videoId.trim()
        if (trimmedId.isEmpty()) {
            throw YtMusicException("Lege videoId opgegeven voor audio-resolve")
        }

        val now = System.currentTimeMillis()
        val cached = audioCache[trimmedId]
        if (!forceRefresh && cached != null && (now - cached.second) < AUDIO_CACHE_TTL_MS) {
            return cached.first
        }

        val config = getConfig()
        var lastException: YtMusicException? = null

        // 1. Eerste poging: IOS client
        try {
            val iosJson = fetchPlayerResponse(
                videoId = trimmedId,
                apiKey = config.apiKey,
                clientName = "IOS",
                clientVersion = "20.10.4",
                userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
                clientNumber = "5",
                extraClientFields = mapOf(
                    "deviceMake" to "Apple",
                    "deviceModel" to "iPhone16,2",
                    "osName" to "iPhone",
                    "osVersion" to "18.3.2.22D82"
                )
            )
            val stream = parsePlayerResponse(iosJson)
            audioCache[trimmedId] = Pair(stream, now)
            return stream
        } catch (e: YtMusicException) {
            lastException = e
        } catch (e: Exception) {
            lastException = YtMusicException("Fout bij IOS client player: ${e.message}")
        }

        // 2. Herhaal exact één keer met de ANDROID client
        try {
            val androidJson = fetchPlayerResponse(
                videoId = trimmedId,
                apiKey = config.apiKey,
                clientName = "ANDROID",
                clientVersion = "20.10.38",
                userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
                clientNumber = "3",
                extraClientFields = mapOf(
                    "osName" to "Android",
                    "osVersion" to "14",
                    "androidSdkVersion" to 34
                )
            )
            val stream = parsePlayerResponse(androidJson)
            audioCache[trimmedId] = Pair(stream, now)
            return stream
        } catch (e: YtMusicException) {
            throw e
        } catch (e: Exception) {
            throw lastException ?: YtMusicException("Fout bij ANDROID client player: ${e.message}")
        }
    }

    /** Gooit het aan dit nummer gebonden SABR-token weg (na een attestation-verval). */
    fun invalidateStreamToken(videoId: String) {
        if (videoId.isNotBlank()) YtPoToken.invalidate(videoId.trim())
    }

    /**
     * Haalt de SABR-bootstrap op voor een nummer: de UMP-endpoint, de
     * ustreamer-config, het audio- en wegwerpvideoformaat en de duur.
     * Werkt met de IOS-client (bewezen) en valt één keer terug op ANDROID.
     */
    fun resolveSabrBlocking(videoId: String, forceRefresh: Boolean = false): SabrBootstrap {
        val id = videoId.trim()
        if (id.isEmpty()) throw YtMusicException("Lege videoId opgegeven voor SABR-resolve")

        val now = System.currentTimeMillis()
        val cached = sabrCache[id]
        if (!forceRefresh && cached != null && (now - cached.second) < AUDIO_CACHE_TTL_MS) {
            return cached.first
        }

        val config = getConfig()
        var lastError: Exception? = null
        for ((clientName, clientVersion, ua, number, extra) in SABR_CLIENTS) {
            try {
                val json = fetchPlayerResponse(
                    videoId = id,
                    apiKey = config.apiKey,
                    clientName = clientName,
                    clientVersion = clientVersion,
                    userAgent = ua,
                    clientNumber = number,
                    extraClientFields = extra
                )
                val bootstrap = parseSabrBootstrap(json, id, number.toInt(), clientVersion, ua)
                sabrCache[id] = Pair(bootstrap, now)
                return bootstrap
            } catch (error: Exception) {
                lastError = error
            }
        }
        throw YtMusicException(
            "YouTube Music levert geen afspeelbare stream voor dit nummer: " +
                (lastError?.message ?: "onbekende fout")
        )
    }

    private fun parseSabrBootstrap(
        json: String,
        videoId: String,
        clientId: Int,
        clientVersion: String,
        userAgent: String,
    ): SabrBootstrap {
        val visitor = ensureVisitorData()
        // Twee bindingen, zoals de referentie-implementatie (InnerTubeX): het
        // player-request gebruikt een token op de bezoeker (playerBinding =
        // VISITOR_DATA), de mediastroom (SABR) een token op de **videoId**
        // (gvsBinding = VIDEO_ID). Met een bezoeker-token op de stroom stopt de
        // media na ±70-80 s op "attestation required" (gemeten).
        val streamToken = runCatching { YtPoToken.mint(videoId) }.getOrNull()
            ?: visitor?.let { runCatching { YtPoToken.mint(it) }.getOrNull() }
        val poTokenBytes = streamToken?.let { token ->
            runCatching {
                android.util.Base64.decode(
                    token.replace('-', '+').replace('_', '/'),
                    android.util.Base64.DEFAULT
                )
            }.getOrNull()
        }
        val root = try {
            JSONObject(json)
        } catch (error: Exception) {
            throw YtMusicException("Ongeldige JSON in playerrespons: ${error.message}")
        }
        val status = root.optJSONObject("playabilityStatus")?.optString("status").orEmpty()
        if (status != "OK") {
            val reason = root.optJSONObject("playabilityStatus")?.optString("reason").orEmpty()
            throw YtMusicException("YouTube Music weigert dit nummer: ${reason.ifBlank { status }}")
        }
        val streaming = root.optJSONObject("streamingData")
            ?: throw YtMusicException("YouTube Music: streamingData ontbreekt")
        val abrUrl = streaming.optString("serverAbrStreamingUrl")
        if (abrUrl.isBlank()) throw YtMusicException("YouTube Music: SABR-endpoint ontbreekt")
        val cfgBase64 = root.optJSONObject("playerConfig")
            ?.optJSONObject("mediaCommonConfig")
            ?.optJSONObject("mediaUstreamerRequestConfig")
            ?.optString("videoPlaybackUstreamerConfig")
            .orEmpty()
        if (cfgBase64.isBlank()) throw YtMusicException("YouTube Music: ustreamer-config ontbreekt")
        val cfg = android.util.Base64.decode(
            cfgBase64.replace('-', '+').replace('_', '/'),
            android.util.Base64.DEFAULT
        )

        val formats = streaming.optJSONArray("adaptiveFormats")
            ?: throw YtMusicException("YouTube Music: adaptiveFormats ontbreekt")
        var audio: JSONObject? = null
        var video: JSONObject? = null
        for (i in 0 until formats.length()) {
            val format = formats.optJSONObject(i) ?: continue
            val mime = format.optString("mimeType")
            if (mime.startsWith("audio/")) {
                if (format.optInt("itag") == 140) audio = format
                if (audio == null) audio = format
            } else {
                val height = format.optInt("height", 0)
                if (height > 0 && format.optLong("lastModified", 0L) > 0L) {
                    val current = video
                    if (current == null || height < current.optInt("height", 0)) video = format
                }
            }
        }
        val audioFormat = audio ?: throw YtMusicException("YouTube Music: geen audioformaat")
        val videoFormat = video ?: throw YtMusicException("YouTube Music: geen videoformaat om te negeren")
        val duration = audioFormat.optLong("approxDurationMs", 0L)
        val contentLength = audioFormat.optString("contentLength", "0").toLongOrNull() ?: 0L

        return SabrBootstrap(
            videoId = videoId,
            streamingUrl = abrUrl,
            ustreamerConfig = cfg,
            clientId = clientId,
            clientVersion = clientVersion,
            userAgent = userAgent,
            audioItag = audioFormat.optInt("itag"),
            audioLastModified = audioFormat.optLong("lastModified", 0L),
            audioXtags = audioFormat.optString("xtags").takeIf { it.isNotBlank() },
            videoItag = videoFormat.optInt("itag"),
            videoLastModified = videoFormat.optLong("lastModified", 0L),
            videoHeight = videoFormat.optInt("height", 144),
            durationMs = duration,
            contentLength = contentLength,
            audioBitrate = audioFormat.optInt("bitrate", 128_000),
            poToken = poTokenBytes,
        )
    }


    /**
     * Zorgt dat er een bezoeker-ID is. De zoekrespons levert die gratis mee;
     * is er nog geen zoekactie gedaan, dan doen we één minimale zoekopdracht.
     */
    private fun ensureVisitorData(): String? {
        visitorData?.let { return it }
        return try {
            searchBlocking("muziek")
            visitorData
        } catch (error: Exception) {
            null
        }
    }

    private fun fetchPlayerResponse(
        videoId: String,
        apiKey: String,
        clientName: String,
        clientVersion: String,
        userAgent: String,
        clientNumber: String,
        extraClientFields: Map<String, Any>,
    ): String {
        val visitor = ensureVisitorData()
        val poToken = visitor?.let { runCatching { nl.jelle.radiomuziek.ytmusic.YtPoToken.mint(it) }.getOrNull() }
        val endpointUrl = "https://music.youtube.com/youtubei/v1/player?key=$apiKey&prettyPrint=false"

        val body = JSONObject().apply {
            put("context", JSONObject().apply {
                val clientObj = JSONObject().apply {
                    put("clientName", clientName)
                    put("clientVersion", clientVersion)
                    put("hl", "nl")
                    put("gl", "NL")
                    put("originalUrl", "https://music.youtube.com")
                    if (!visitor.isNullOrBlank()) put("visitorData", visitor)
                    for ((k, v) in extraClientFields) {
                        put(k, v)
                    }
                }
                put("client", clientObj)
            })
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
            put("playbackContext", JSONObject().apply {
                put("contentPlaybackContext", JSONObject().apply {
                    put("html5Preference", "HTML5_PREF_WANTS")
                })
            })
            if (!poToken.isNullOrBlank()) {
                put("serviceIntegrityDimensions", JSONObject().apply {
                    put("poToken", poToken)
                })
            }
        }.toString()

        var conn: HttpURLConnection? = null
        try {
            val url = URL(endpointUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("X-YouTube-Client-Name", clientNumber)
                setRequestProperty("X-YouTube-Client-Version", clientVersion)
                setRequestProperty("Origin", "https://music.youtube.com")
                setRequestProperty("Referer", "https://music.youtube.com/")
                setRequestProperty("Accept-Encoding", "identity")
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
                writer.flush()
            }

            val responseCode = conn.responseCode
            if (responseCode !in 200..299) {
                throw YtMusicException("HTTP error $responseCode bij YouTube Music speler ($clientName)")
            }

            return BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                reader.readText()
            }
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Asynchrone zoekactie via coroutines op [Dispatchers.IO].
     */
    suspend fun search(query: String): List<YtTrack> = withContext(Dispatchers.IO) {
        searchBlocking(query)
    }

    /**
     * Asynchrone laadactie voor de YouTube Music-startpagina via coroutines op [Dispatchers.IO].
     */
    suspend fun getHomeFeed(): List<YtHomeSection> = withContext(Dispatchers.IO) {
        getHomeFeedBlocking()
    }

    /**
     * Asynchrone laadactie voor de nummers van een afspeellijst/album/mix via coroutines op [Dispatchers.IO].
     */
    suspend fun getPlaylistTracks(browseId: String): List<YtTrack> = withContext(Dispatchers.IO) {
        getPlaylistTracksBlocking(browseId)
    }

    /**
     * Asynchrone audio-resolve via coroutines op [Dispatchers.IO].
     */
    suspend fun resolveAudio(videoId: String): YtAudioStream = withContext(Dispatchers.IO) {
        resolveAudioBlocking(videoId)
    }

    /**
     * Maakt de in-memory audiostream-cache leeg.
     */
    fun clearCache() {
        audioCache.clear()
    }
}
