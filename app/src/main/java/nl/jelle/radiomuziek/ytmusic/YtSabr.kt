package nl.jelle.radiomuziek.ytmusic

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Minimale implementatie van YouTube's server-ABR (UMP/SABR), zoals gemeten op
 * 2026-11-14: alleen `IOS`/`ANDROID`-clients leveren nog streams, en die streams
 * zijn "range query header"-URL's die maar één venster dekken. Volledige nummers
 * komen binnen via de UMP-endpoint (`serverAbrStreamingUrl`, `application/vnd.yt-ump`),
 * in blokken van ±20 s audio per verzoek.
 *
 * De protobuf-velden hieronder zijn afgeleid uit echte responses en met ffprobe
 * gevalideerd (AAC 44,1 kHz stereo, volledige duur).
 */
data class SabrBootstrap(
    val videoId: String,
    val streamingUrl: String,
    val ustreamerConfig: ByteArray,
    val clientId: Int,
    val clientVersion: String,
    val userAgent: String,
    val audioItag: Int,
    val audioLastModified: Long,
    val audioXtags: String?,
    val videoItag: Int,
    val videoLastModified: Long,
    val videoHeight: Int,
    val durationMs: Long,
    val contentLength: Long,
    val audioBitrate: Int = 128_000,
    val poToken: ByteArray? = null,
)

/** Eén UMP-deel uit de SABR-respons. */
internal data class UmpPart(val type: Int, val payload: ByteArray)

/**
 * Eén media-segment uit een SABR-respons.
 *
 * [startRange] is de absolute byte-offset in de track (veld 6 van de media-header),
 * [startMs]/[durationMs] de plaats op de tijdlijn (velden 11/12). Zonder die twee
 * kun je de playhead niet laten meelopen en blijft de server na één venster
 * weigeren — dat was precies de fout die het afspelen op ±158 s liet stoppen.
 */
internal data class SabrSegment(
    val startRange: Long,
    val data: ByteArray,
    val sequenceNumber: Int = 0,
    val startMs: Long = 0L,
    val durationMs: Long = 0L,
    val isInit: Boolean = false,
) {
    val endMs: Long get() = startMs + durationMs
}

/** Wat de client volgens het laatste verzoek al binnen heeft (voor veld 3). */
internal data class SabrBuffered(
    val startTimeMs: Long,
    val durationMs: Long,
    val startSequence: Int,
    val endSequence: Int,
)

internal data class SabrChunk(
    val segments: List<SabrSegment>,
    val hasMore: Boolean,
    val playerTimeMs: Long,
    val buffered: SabrBuffered?,
    val protection: Boolean = false,
    /** Ruwe waarde van `STREAM_PROTECTION_STATUS` (1 = ok, >= 2 = attestation pending). */
    val protectionStatus: Long = 0L,
)

object Proto {
    fun varint(value: Long): ByteArray {
        var v = value
        val out = ByteArrayOutputStream()
        while (true) {
            val b = (v and 0x7F).toInt()
            v = v ushr 7
            if (v != 0L) out.write(b or 0x80) else {
                out.write(b)
                return out.toByteArray()
            }
        }
    }

    fun tag(field: Int, wire: Int): ByteArray = varint(((field.toLong() shl 3) or wire.toLong()))

    fun varintField(field: Int, value: Long): ByteArray =
        tag(field, 0) + varint(value)

    fun bytesField(field: Int, data: ByteArray): ByteArray =
        tag(field, 2) + varint(data.size.toLong()) + data

    fun floatField(field: Int, value: Float): ByteArray {
        val bits = java.lang.Float.floatToIntBits(value)
        return tag(field, 5) + byteArrayOf(
            (bits and 0xFF).toByte(),
            ((bits ushr 8) and 0xFF).toByte(),
            ((bits ushr 16) and 0xFF).toByte(),
            ((bits ushr 24) and 0xFF).toByte(),
        )
    }

    /** Leest een standaard protobuf-varint. */
    fun readVarint(data: ByteArray, start: Int, end: Int): Pair<Long, Int>? {
        var result = 0L
        var shift = 0
        var pos = start
        while (pos < end) {
            val b = data[pos].toInt() and 0xFF
            pos++
            result = result or ((b and 0x7F).toLong() shl shift)
            if (b and 0x80 == 0) return Pair(result, pos)
            shift += 7
            if (shift > 63) return null
        }
        return null
    }

    /** Leest een UMP-varint (prefix-gecodeerd, geen protobuf-varint). */
    fun readUmpVarint(data: ByteArray, start: Int, end: Int): Pair<Long, Int>? {
        if (start >= end) return null
        val first = data[start].toInt() and 0xFF
        val size = when {
            first < 0x80 -> 1
            first < 0xC0 -> 2
            first < 0xE0 -> 3
            first < 0xF0 -> 4
            else -> 5
        }
        if (end - start < size) return null
        fun b(i: Int) = (data[start + i].toInt() and 0xFF).toLong()
        val value = when (size) {
            1 -> first.toLong()
            2 -> (first and 0x3F) + 64 * b(1)
            3 -> (first and 0x1F) + 32 * (b(1) + 256 * b(2))
            4 -> (first and 0x0F) + 16 * (b(1) + 256 * (b(2) + 256 * b(3)))
            else -> b(1) + 256 * (b(2) + 256 * (b(3) + 256 * b(4)))
        }
        return Pair(value, start + size)
    }

    fun fields(data: ByteArray, from: Int = 0, to: Int = data.size): Map<Int, MutableList<Any>> {
        val result = HashMap<Int, MutableList<Any>>()
        var pos = from
        while (pos < to) {
            val tag = readVarint(data, pos, to) ?: break
            pos = tag.second
            val field = (tag.first ushr 3).toInt()
            when ((tag.first and 7L).toInt()) {
                0 -> {
                    val v = readVarint(data, pos, to) ?: break
                    pos = v.second
                    result.getOrPut(field) { mutableListOf() }.add(v.first)
                }

                2 -> {
                    val len = readVarint(data, pos, to) ?: break
                    pos = len.second
                    val adv = (pos + len.first).toInt()
                    if (adv > to || adv < pos) break
                    result.getOrPut(field) { mutableListOf() }
                        .add(data.copyOfRange(pos, adv))
                    pos = adv
                }

                5 -> {
                    if (pos + 4 > to) break
                    result.getOrPut(field) { mutableListOf() }.add(data.copyOfRange(pos, pos + 4))
                    pos += 4
                }

                1 -> {
                    if (pos + 8 > to) break
                    result.getOrPut(field) { mutableListOf() }.add(data.copyOfRange(pos, pos + 8))
                    pos += 8
                }

                else -> break
            }
        }
        return result
    }

    fun firstLong(fields: Map<Int, MutableList<Any>>, field: Int, default: Long = 0L): Long =
        (fields[field]?.firstOrNull() as? Long) ?: default

    fun firstBytes(fields: Map<Int, MutableList<Any>>, field: Int): ByteArray? =
        fields[field]?.firstOrNull() as? ByteArray
}

/**
 * Houdt de staat van één SABR-sessie bij: playbackCookie, playhead, buffered range
 * en of het init-segment al ontvangen is. Eén sessie hoort bij één nummer.
 *
 * Het gedrag volgt de referentie-implementatie (Metrolist/InnerTubeX):
 *
 * - `playerTimeMs` schuift op naar het **einde van elk ontvangen segment**. De
 *   server levert namelijk alleen media rond de opgegeven speeltijd; schuift die
 *   niet mee, dan ziet YouTube een buffer die ver voor de playhead uitloopt en
 *   stopt de stream na één venster (gemeten: ±80-160 s, daarna 0 bytes).
 * - De buffered range gaat mee als start + duur + segmentindices (velden 2-6),
 *   niet als "van 0 tot X". Een range die op 0 begint terwijl de playhead op
 *   150 s staat, laat de server het eerste deel als "nog niet gebufferd" zien.
 * - Elk verzoek krijgt een eigen `rn=`-parameter, zodat een herhaald verzoek niet
 *   als cache-treffer wordt behandeld.
 */
internal class SabrSession(private val bootstrap: SabrBootstrap) {

    private var cookie: ByteArray? = null
    private var initialized = false
    private var requestNumber = 0
    private var buffered: SabrBuffered? = null

    /** Einde van het laatst ontvangen segment, in ms. */
    var playerTimeMs = 0L
        private set

    val bitrate: Int get() = bootstrap.audioBitrate
    val durationMs: Long get() = bootstrap.durationMs

    /**
     * Zet de playhead voor een nieuwe sessie (na het einde van het token-venster).
     *
     * Het eerste verzoek gaat bewust als niet-geïnitialiseerd: met
     * `initialized = true` weigert de UMP-endpoint media vanaf een tijd > 0.
     */
    fun startAt(timeMs: Long) {
        playerTimeMs = timeMs.coerceAtLeast(0L)
        initialized = false
        buffered = null
        cookie = null
        requestNumber = 0
    }

    fun fetch(): SabrChunk {
        if (++requestNumber > MAX_REQUESTS) {
            throw IOException("SABR-sessie overschreed het maximum aantal verzoeken")
        }
        val body = encodeRequest(playerTimeMs, initialized, buffered)
        val raw = post(body, requestNumber)
        val parts = parseUmp(raw)

        val segments = ArrayList<SabrSegment>()
        var currentHeader: Header? = null
        var current = ByteArrayOutputStream()
        var hasMore = false
        var protection = false
        var protectionStatus = 0L

        fun flush() {
            val header = currentHeader
            if (header != null && current.size() > 0) {
                segments.add(
                    SabrSegment(
                        startRange = header.startRange,
                        data = current.toByteArray(),
                        sequenceNumber = header.sequenceNumber,
                        startMs = header.startMs,
                        durationMs = header.durationMs,
                        isInit = header.isInit,
                    )
                )
            }
            current = ByteArrayOutputStream()
            currentHeader = null
        }

        for (part in parts) {
            when (part.type) {
                MEDIA_HEADER -> {
                    flush()
                    currentHeader = parseHeader(part.payload)
                }

                MEDIA -> current.write(part.payload)

                MEDIA_END -> {
                    flush()
                    hasMore = true
                }

                NEXT_REQUEST_POLICY -> {
                    val f = Proto.fields(part.payload)
                    Proto.firstBytes(f, 7)?.let { cookie = it }
                }

                SABR_REDIRECT -> Unit

                STREAM_PROTECTION_STATUS -> {
                    val f = Proto.fields(part.payload)
                    // 1 = geaccepteerd; >= 2 = attestation vereist (pending). Let op:
                    // dit deel staat bij élke respons, ook bij een aantoonbaar goede.
                    protectionStatus = Proto.firstLong(f, 1, 0L)
                    if (protectionStatus >= PROTECTION_ATTESTATION_REQUIRED) protection = true
                }

                SABR_ERROR, RELOAD_PLAYER_RESPONSE -> {
                    throw IOException("SABR-fout in respons (deel " + part.type + ")")
                }
            }
        }
        flush()

        if (segments.isNotEmpty()) initialized = true

        // Playhead naar het einde van de ontvangen media, zoals de referentie doet.
        // (Gemeten: zonder playhead/buffered-range herhaalt de server oneindig
        // hetzelfde segment; met playhead/buffered levert hij ~70s en stopt dan op
        // de attestation-grens — maar dat is wél de enige manier om voorbij
        // segment 1 te komen.)
        for (segment in segments) {
            if (segment.endMs > playerTimeMs) playerTimeMs = segment.endMs
        }

        if (segments.isNotEmpty()) {
            val first = segments.first()
            val last = segments.last()
            val base = buffered
            buffered = SabrBuffered(
                startTimeMs = base?.startTimeMs ?: first.startMs,
                durationMs = (last.endMs - (base?.startTimeMs ?: first.startMs)).coerceAtLeast(0L),
                startSequence = base?.startSequence ?: first.sequenceNumber,
                endSequence = last.sequenceNumber,
            )
        }

        // De eerste respons begint met één opvulbyte vóór de fMP4-box (gemeten 2026-11-14).
        // Het wegknippen gebeurt in de databron, zodat de absolute byte-offsets
        // (startRange) van alle volgende segmenten mee gecorrigeerd worden.
        return SabrChunk(segments, hasMore, playerTimeMs, buffered, protection, protectionStatus)
    }

    private data class Header(
        val startRange: Long,
        val sequenceNumber: Int,
        val startMs: Long,
        val durationMs: Long,
        val isInit: Boolean,
    )

    private fun parseHeader(payload: ByteArray): Header {
        val f = Proto.fields(payload)
        var startMs = Proto.firstLong(f, 11, 0L)
        var durationMs = Proto.firstLong(f, 12, 0L)
        if ((startMs == 0L || durationMs == 0L)) {
            val timeRange = Proto.firstBytes(f, 15)
            if (timeRange != null) {
                val tr = Proto.fields(timeRange)
                val timescale = Proto.firstLong(tr, 3, 0L)
                if (timescale > 0L) {
                    if (startMs == 0L) startMs = ticksToMs(Proto.firstLong(tr, 1, 0L), timescale)
                    if (durationMs == 0L) durationMs = ticksToMs(Proto.firstLong(tr, 2, 0L), timescale)
                }
            }
        }
        return Header(
            startRange = Proto.firstLong(f, 6, -1L),
            sequenceNumber = Proto.firstLong(f, 9, 0L).toInt(),
            startMs = startMs,
            durationMs = durationMs,
            isInit = Proto.firstLong(f, 8, 0L) != 0L,
        )
    }

    private fun ticksToMs(ticks: Long, timescale: Long): Long =
        (ticks / timescale) * 1000L + (ticks % timescale) * 1000L / timescale

    private fun encodeRequest(timeMs: Long, initialized: Boolean, buffered: SabrBuffered?): ByteArray {
        val out = ByteArrayOutputStream()
        val state = ByteArrayOutputStream()
        state.write(Proto.varintField(21, bootstrap.videoHeight.toLong()))
        if (timeMs > 0L) state.write(Proto.varintField(28, timeMs))
        state.write(Proto.varintField(34, 1))
        state.write(Proto.floatField(35, 1f))
        state.write(Proto.varintField(40, 1)) // audiomodus
        out.write(Proto.bytesField(1, state.toByteArray()))

        if (initialized) {
            out.write(Proto.bytesField(2, formatId(bootstrap.audioItag, bootstrap.audioLastModified, bootstrap.audioXtags)))
        }
        out.write(Proto.bytesField(2, formatId(bootstrap.videoItag, bootstrap.videoLastModified, null)))

        if (buffered != null && buffered.durationMs > 0L) {
            out.write(Proto.bytesField(3, bufferedRange(buffered)))
        }
        out.write(Proto.bytesField(3, discardRange(bootstrap.videoItag, bootstrap.videoLastModified)))
        out.write(Proto.bytesField(5, bootstrap.ustreamerConfig))
        out.write(Proto.bytesField(16, formatId(bootstrap.audioItag, bootstrap.audioLastModified, bootstrap.audioXtags)))
        out.write(Proto.bytesField(17, formatId(bootstrap.videoItag, bootstrap.videoLastModified, null)))

        val streaming = ByteArrayOutputStream()
        val clientInfo = ByteArrayOutputStream()
        clientInfo.write(Proto.varintField(16, bootstrap.clientId.toLong()))
        clientInfo.write(Proto.bytesField(17, bootstrap.clientVersion.toByteArray()))
        streaming.write(Proto.bytesField(1, clientInfo.toByteArray()))
        bootstrap.poToken?.let { streaming.write(Proto.bytesField(2, it)) }
        cookie?.let { streaming.write(Proto.bytesField(3, it)) }
        out.write(Proto.bytesField(19, streaming.toByteArray()))
        return out.toByteArray()
    }

    private fun formatId(itag: Int, lastModified: Long, xtags: String?): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(Proto.varintField(1, itag.toLong()))
        if (lastModified > 0L) out.write(Proto.varintField(2, lastModified))
        if (!xtags.isNullOrEmpty()) out.write(Proto.bytesField(3, xtags.toByteArray()))
        return out.toByteArray()
    }

    /** Velden 1-6 van een buffered range: formaat, starttijd, duur, begin- en eindsegment. */
    private fun bufferedRange(range: SabrBuffered): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(Proto.bytesField(1, formatId(bootstrap.audioItag, bootstrap.audioLastModified, bootstrap.audioXtags)))
        if (range.startTimeMs > 0L) out.write(Proto.varintField(2, range.startTimeMs))
        out.write(Proto.varintField(3, range.durationMs))
        out.write(Proto.varintField(4, range.startSequence.toLong()))
        out.write(Proto.varintField(5, range.endSequence.toLong()))
        val timeRange = ByteArrayOutputStream()
        if (range.startTimeMs > 0L) timeRange.write(Proto.varintField(1, range.startTimeMs))
        timeRange.write(Proto.varintField(2, range.durationMs))
        timeRange.write(Proto.varintField(3, 1000))
        out.write(Proto.bytesField(6, timeRange.toByteArray()))
        return out.toByteArray()
    }

    private fun discardRange(itag: Int, lastModified: Long): ByteArray {
        val sentinel = 9007199254740991L
        val out = ByteArrayOutputStream()
        out.write(Proto.bytesField(1, formatId(itag, lastModified, null)))
        out.write(Proto.varintField(3, sentinel))
        out.write(Proto.varintField(4, sentinel))
        out.write(Proto.varintField(5, sentinel))
        val timeRange = ByteArrayOutputStream()
        timeRange.write(Proto.varintField(2, sentinel))
        timeRange.write(Proto.varintField(3, 1000))
        out.write(Proto.bytesField(6, timeRange.toByteArray()))
        return out.toByteArray()
    }

    private fun post(body: ByteArray, requestNumber: Int): ByteArray {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(withRequestNumber(bootstrap.streamingUrl, requestNumber)).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 25_000
                instanceFollowRedirects = true
                setRequestProperty("Content-Type", "application/x-protobuf")
                setRequestProperty("Accept", "application/vnd.yt-ump")
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("User-Agent", bootstrap.userAgent)
                setRequestProperty("Origin", "https://www.youtube.com")
                setRequestProperty("Referer", "https://www.youtube.com/")
            }
            conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IOException("SABR-endpoint gaf HTTP $code")
            }
            return conn.inputStream.use { it.readBytes() }
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    /** Elk verzoek krijgt een eigen `rn=`, zodat de CDN het niet als herhaling ziet. */
    private fun withRequestNumber(url: String, requestNumber: Int): String {
        val separator = if (url.contains('?')) '&' else '?'
        return url + separator + "rn=" + requestNumber
    }

    private fun parseUmp(data: ByteArray): List<UmpPart> {
        val parts = ArrayList<UmpPart>()
        var pos = 0
        while (pos < data.size) {
            val type = Proto.readUmpVarint(data, pos, data.size) ?: break
            val size = Proto.readUmpVarint(data, type.second, data.size) ?: break
            val start = size.second
            val end = (start + size.first).toInt()
            if (end > data.size || end < start) break
            parts.add(UmpPart(type.first.toInt(), data.copyOfRange(start, end)))
            pos = end
        }
        return parts
    }

    private companion object {
        const val MEDIA_HEADER = 20
        const val MEDIA = 21
        const val MEDIA_END = 22
        const val NEXT_REQUEST_POLICY = 35
        const val SABR_REDIRECT = 43
        const val SABR_ERROR = 44
        const val RELOAD_PLAYER_RESPONSE = 46
        const val STREAM_PROTECTION_STATUS = 58
        const val PROTECTION_ATTESTATION_REQUIRED = 2L
        const val MAX_REQUESTS = 5_000
    }
}
