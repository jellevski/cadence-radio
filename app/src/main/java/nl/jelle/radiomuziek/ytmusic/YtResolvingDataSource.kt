package nl.jelle.radiomuziek.ytmusic

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import java.io.IOException

/**
 * Databron voor de eigen speler die drie soorten bronnen aankan:
 *
 * 1. `ytmusic://audio/<videoId>` — YouTube Music. Probeert eerst de **progressieve**
 *    VISIONOS-route ([YtInnerTubeClient.resolveProgressiveBlocking]): een gewone
 *    googlevideo-URL die via [DefaultDataSource] met een normale Range-GET de
 *    **volledige track** levert, zonder po_token (gemeten 2026-11-14). Mislukt die
 *    route (bv. HTTP-fout of geen audioformaat), dan valt de bron terug op het
 *    oudere SABR/UMP-pad (zie [SabrSession]): dat levert zonder geaccepteerd
 *    attestation-token maar ±70s en stopt dan hard.
 * 2. Gewone http(s)-radiostromen en podcast-URL's — ongewijzigd via
 *    [DefaultDataSource].
 * 3. `content://`-URI's van lokale muziek — eveneens via [DefaultDataSource].
 *
 * De SABR-buffer is één aaneengesloten blok op absolute byte-offsets: elk segment
 * draagt zijn eigen `startRange` mee, dus een tweede sessie (na het einde van het
 * token-venster) sluit weer precies aan op wat de speler al gelezen heeft.
 * Zonder die uitlijning schuift de hele stroom één segment op en breekt de
 * extractor af met een `EOFException`.
 */
@OptIn(UnstableApi::class)
class YtStreamingDataSource(private val fallback: DataSource) : BaseDataSource(true) {

    private var delegate: DataSource? = null
    private var session: SabrSession? = null
    private var currentUri: Uri? = null
    private var sessionVideoId: String? = null

    /** Gebufferde bytes; `buffer[0]` staat op absolute offset [position]. */
    private var buffer = ByteArray(0)
    private var position = 0L
    private var bytesRemaining = C.LENGTH_UNSET.toLong()
    private var contentLength = 0L
    private var bitrate = 128_000

    /** Bytes die niet in de buffer staan maar wel in de track-offsets zitten (opvulling). */
    private var skipped = 0L
    private var seenInit = false
    private var emptyResponses = 0
    private var noByteFetches = 0

    /** Media-tijd waarop de huidige SABR-sessie begon (voor proactieve rotatie). */
    private var sessionStartMs = 0L

    /** Aantal sessies dat is geroteerd zonder dat er media binnenkwam (rem op de lus). */
    private var mediaRotations = 0

    /**
     * URL + MIME-type van de progressieve VISIONOS-stream voor het huidige nummer,
     * zodra die bepaald is. Blijft bewaard zodat een heropening (seek, of ExoPlayer
     * die de bron opnieuw opent tijdens het lezen) gewoon een nieuwe Range-GET op
     * dezelfde URL doet in plaats van opnieuw te resolven of naar SABR te vallen.
     */
    private var progressiveUrl: String? = null
    private var progressiveTried = false

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        val uriString = dataSpec.uri.toString()
        Log.i(TAG, "open pos=${dataSpec.position} len=${dataSpec.length} uri=$uriString")

        val videoId = YtInnerTubeClient.videoIdFromUri(uriString)
        if (videoId.isNullOrBlank()) {
            resetStream()
            currentUri = dataSpec.uri
            delegate = fallback
            val length = fallback.open(dataSpec)
            transferStarted(dataSpec)
            return length
        }

        currentUri = dataSpec.uri

        if (sessionVideoId != videoId) {
            resetStream()
            sessionVideoId = videoId
        }

        // Al bepaald dat dit nummer progressief kan: elke (her)open is gewoon een
        // nieuwe Range-GET op dezelfde URL, met de juiste startpositie.
        progressiveUrl?.let { url ->
            val spec = dataSpec.buildUpon()
                .setUri(Uri.parse(url))
                .setHttpRequestHeaders(mapOf("User-Agent" to YtInnerTubeClient.VISIONOS_USER_AGENT))
                .build()
            delegate = fallback
            val length = fallback.open(spec)
            transferStarted(dataSpec)
            return length
        }

        // Eerste keer voor dit nummer: progressieve VISIONOS-route proberen. Lukt
        // dat, dan speelt de volledige track zonder SABR/po_token (gemeten
        // 2026-11-14). Mislukt het, dan valt de bron één keer terug op SABR.
        if (!progressiveTried) {
            progressiveTried = true
            val progressive = try {
                YtInnerTubeClient.resolveProgressiveBlocking(videoId)
            } catch (error: Exception) {
                Log.w(TAG, "progressieve route mislukt (${error.message}), terugval naar SABR")
                null
            }
            if (progressive != null && progressive.url.isNotBlank()) {
                progressiveUrl = progressive.url
                val spec = dataSpec.buildUpon()
                    .setUri(Uri.parse(progressive.url))
                    .setHttpRequestHeaders(mapOf("User-Agent" to YtInnerTubeClient.VISIONOS_USER_AGENT))
                    .build()
                delegate = fallback
                val length = fallback.open(spec)
                Log.i(TAG, "progressief: url#" + (progressive.url.hashCode() and 0xffff) +
                    " mime=" + progressive.mimeType + " len=" + length)
                transferStarted(dataSpec)
                return length
            }
        }

        val start = dataSpec.position

        if (session == null) {
            // Nieuw nummer (of progressief mislukt): via SABR.
            val bootstrap = try {
                YtInnerTubeClient.resolveSabrBlocking(videoId)
            } catch (error: YtMusicException) {
                throw IOException(error.message, error)
            } catch (error: Exception) {
                throw IOException("YouTube Music-stream kon niet worden opgehaald", error)
            }
            contentLength = bootstrap.contentLength
            bitrate = bootstrap.audioBitrate
            Log.i(TAG, "bootstrap url#" + (bootstrap.streamingUrl.hashCode() and 0xffff) +
                " token=" + (bootstrap.poToken?.size ?: 0) + "B")
            session = SabrSession(bootstrap)
            sessionStartMs = 0L
            if (start > 0L) {
                session?.startAt(estimateMs(start))
                sessionStartMs = estimateMs(start)
            }
        } else if (start > position + buffer.size) {
            // Sprong vooruit buiten de buffer (seek): nieuwe sessie op die plek.
            session?.startAt(estimateMs(start))
            buffer = ByteArray(0)
            position = start
        } else if (start < position) {
            // Terugspoelen: de SABR-stroom kan alleen vooruit.
            session?.startAt(estimateMs(start))
            buffer = ByteArray(0)
            position = start
        } else if (start > position) {
            // Gewoon doorschuiven binnen de buffer.
            val drop = (start - position).toInt().coerceAtMost(buffer.size)
            buffer = if (drop >= buffer.size) ByteArray(0) else buffer.copyOfRange(drop, buffer.size)
            position += drop
        }

        bytesRemaining = when {
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            contentLength > 0L -> (contentLength - start).coerceAtLeast(0L)
            else -> C.LENGTH_UNSET.toLong()
        }
        transferStarted(dataSpec)
        return bytesRemaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        delegate?.let { return it.read(buffer, offset, length) }
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT

        while (this.buffer.isEmpty()) {
            if (!fill()) return C.RESULT_END_OF_INPUT
        }

        val limit = if (bytesRemaining == C.LENGTH_UNSET.toLong()) Long.MAX_VALUE else bytesRemaining
        val wanted = minOf(length.toLong(), limit, this.buffer.size.toLong()).toInt()
        System.arraycopy(this.buffer, 0, buffer, offset, wanted)

        this.buffer = if (wanted >= this.buffer.size) ByteArray(0) else this.buffer.copyOfRange(wanted, this.buffer.size)
        position += wanted
        if (bytesRemaining != C.LENGTH_UNSET.toLong()) bytesRemaining -= wanted
        bytesTransferred(wanted)
        return wanted
    }

    /**
     * Haalt één SABR-respons op en zet de segmenten op hun absolute byte-offset in
     * de buffer. Levert YouTube niets meer, dan wordt er geroteerd naar een nieuwe
     * sessie op de huidige speeltijd; de server levert namelijk per attestation-
     * venster maar een beperkte hoeveelheid media.
     */
    private fun fill(): Boolean {
        repeat(MAX_ATTEMPTS) { attempt ->
            val active = session ?: return false
            if (attempt > 0 && active === session && emptyResponses > 0) {
                // Korte adempauze: de server heeft even niets (protectie/attestation).
                runCatching { Thread.sleep(EMPTY_PAUSE_MS) }
            }
            val chunk = try {
                active.fetch()
            } catch (error: IOException) {
                if (attempt == MAX_ATTEMPTS - 1) throw error
                rotateSession()
                return@repeat
            }

            var added = 0
            for (segment in chunk.segments) {
                added += appendSegment(segment)
            }
            Log.i(
                TAG,
                "fetch: ${chunk.segments.size} segmenten, +$added B, pos=$position, buf=${buffer.size}, " +
                    "tijd=${chunk.playerTimeMs}ms, gebufferd=${chunk.buffered?.durationMs ?: 0}ms, " +
                    "protectie=${chunk.protectionStatus}"
            )
            if (added > 0) {
                emptyResponses = 0
                noByteFetches = 0
                mediaRotations = 0
                return true
            }

            if (chunk.segments.isNotEmpty()) {
                // Wel segmenten, geen bytes: dat is het init-segment van een nieuwe
                // sessie. Het volgende verzoek levert dan de media — niet roteren.
                noByteFetches++
                if (noByteFetches <= MAX_NO_BYTE_FETCHES) return true
                noByteFetches = 0
                Log.w(TAG, "geen bytes na $MAX_NO_BYTE_FETCHES verzoeken, roteren")
                return rotationGaveUp()
            }
            noByteFetches = 0

            emptyResponses++
            if (emptyResponses >= EMPTY_BEFORE_ROTATE) {
                emptyResponses = 0
                if (rotationGaveUp()) return false
            }
        }
        return false
    }

    /**
     * Draait een sessie die geen media meer levert, en geeft op na een maximum.
     *
     * Zonder die grens blijft de speler eeuwig in BUFFERING hangen: elke rotatie
     * levert alleen het init-segment, en de server weigert media zolang de
     * attestation niet klopt. Bij opgeven komt er een net einde van de stroom,
     * zodat de speler naar het volgende item gaat in plaats van te blijven hangen.
     *
     * @return true als het opgeven bereikt is (fill moet [false] teruggeven).
     */
    private fun rotationGaveUp(): Boolean {
        mediaRotations++
        if (mediaRotations > MAX_MEDIA_ROTATIONS) {
            Log.w(TAG, "opgeven: $MAX_MEDIA_ROTATIONS rotaties zonder media op $position bytes")
            return true
        }
        rotateSession()
        return false
    }

    /**
     * Plaatst één segment op zijn absolute offset.
     *
     * - Het allereerste segment kan één opvulbyte vóór de fMP4-box hebben; die
     *   wordt weggeknipt en als [skipped] onthouden, zodat alle volgende
     *   `startRange`-waarden blijven kloppen. Zonder die correctie lijkt elk
     *   volgend segment één byte te ver te liggen.
     * - Een tweede init-segment (na een rotatie) wordt overgeslagen: de `moov`
     *   hebben we dan al, en dubbel toevoegen breekt de extractor.
     * - Overlap met wat al in de buffer staat wordt weggeknipt. Bij een echt gat
     *   wordt het segment gewoon toegevoegd (fMP4-fragmenten zijn zelfstandig);
     *   de buffer leegmaken zou de al gelezen `moov` weggooien.
     */
    private fun appendSegment(segment: SabrSegment): Int {
        if (segment.data.isEmpty()) return 0
        var data = segment.data

        if (!seenInit) {
            seenInit = true
            val cut = leadingPadding(data)
            if (cut > 0) {
                skipped += cut.toLong()
                data = data.copyOfRange(cut, data.size)
            }
        } else if (segment.isInit) {
            return 0
        }

        val expected = position + buffer.size
        if (segment.startRange >= 0L) {
            val delta = (segment.startRange - skipped) - expected
            when {
                delta > 0L -> {
                    // Bytes die de server overslaat (opvulling) en die wij nooit krijgen:
                    // de mapping opschuiven, zodat volgende segmenten weer aansluiten.
                    skipped += delta
                    Log.w(TAG, "SABR-gat van $delta bytes (opgevuld)")
                }

                delta < 0L -> {
                    val overlap = (-delta).toInt()
                    if (overlap >= data.size) return 0
                    if (overlap > BIG_OVERLAP_BYTES) {
                        // Echt dubbel gezonden (na een rotatie): wegknippen.
                        data = data.copyOfRange(overlap, data.size)
                    } else {
                        // Kleine afwijking (< 4 kB) is offset-ruis: gewoon aansluiten.
                        skipped -= overlap
                    }
                }
            }
        }
        Log.d(TAG, "segment start=${segment.startRange} delta=${(segment.startRange - skipped) - expected} len=${data.size} seq=${segment.sequenceNumber} init=${segment.isInit}")

        buffer = if (buffer.isEmpty()) data else buffer + data
        return data.size
    }

    /** Aantal bytes vóór de `ftyp`-box (meestal 1); 0 als de stroom al schoon begint. */
    private fun leadingPadding(data: ByteArray): Int {
        for (i in 0 until minOf(data.size - 4, 64)) {
            if (data[i] == 'f'.code.toByte() && data[i + 1] == 't'.code.toByte() &&
                data[i + 2] == 'y'.code.toByte() && data[i + 3] == 'p'.code.toByte()
            ) {
                return maxOf(0, i - 4)
            }
        }
        return 0
    }

    /** Start een nieuwe SABR-sessie op de huidige positie (na het token-venster). */
    private fun rotateSession() {
        val videoId = sessionVideoId ?: return
        // Het oude token kan de reden zijn dat de server weigert; gooi het weg
        // zodat er een vers videoId-gebonden token gemint wordt.
        runCatching { YtInnerTubeClient.invalidateStreamToken(videoId) }
        val bootstrap = try {
            YtInnerTubeClient.resolveSabrBlocking(videoId, forceRefresh = true)
        } catch (error: Exception) {
            return
        }
        contentLength = bootstrap.contentLength
        bitrate = bootstrap.audioBitrate
        Log.i(TAG, "rotatie url#" + (bootstrap.streamingUrl.hashCode() and 0xffff) +
            " token=" + (bootstrap.poToken?.size ?: 0) + "B")
        val fresh = SabrSession(bootstrap)
        val herstart = estimateMs(position)
        fresh.startAt(herstart)
        sessionStartMs = herstart
        session = fresh
    }

    /** Speeltijd die bij byte-offset [bytes] hoort (CBR-schatting op de bitrate). */
    private fun estimateMs(bytes: Long): Long {
        val rate = if (bitrate > 0) bitrate else 128_000
        return (bytes * 8000L / rate).coerceAtLeast(0L)
    }

    override fun getUri(): Uri? = currentUri

    override fun close() {
        // Bewust geen resetStream(): ExoPlayer sluit en heropent de bron tijdens
        // het lezen van hetzelfde nummer. Opruimen gebeurt bij een nieuw nummer
        // of bij terugspoelen, in open().
        try {
            delegate?.close()
        } finally {
            delegate = null
        }
        transferEnded()
    }

    private fun resetStream() {
        buffer = ByteArray(0)
        position = 0L
        session = null
        sessionVideoId = null
        contentLength = 0L
        skipped = 0L
        seenInit = false
        emptyResponses = 0
        noByteFetches = 0
        mediaRotations = 0
        sessionStartMs = 0L
        progressiveUrl = null
        progressiveTried = false
    }

    private companion object {
        const val TAG = "YtDs"
        /** Pogingen binnen één leesactie voordat de bron opgeeft. */
        const val MAX_ATTEMPTS = 4
        /** Lege responsen voordat er naar een nieuwe sessie wordt geroteerd. */
        const val EMPTY_BEFORE_ROTATE = 2
        const val EMPTY_PAUSE_MS = 250L
        /** Kleinere overlap dan dit is offset-ruis, geen dubbel gezonden data. */
        const val BIG_OVERLAP_BYTES = 4096
        /** Responses met alleen een init-segment voordat we opnieuw roteren. */
        const val MAX_NO_BYTE_FETCHES = 4
        /** Rotaties zonder media voordat de bron opgeeft (voorkomt een eeuwige lus). */
        const val MAX_MEDIA_ROTATIONS = 8
    }
}

/** Fabriek die per speler een eigen [YtStreamingDataSource] maakt. */
@OptIn(UnstableApi::class)
class YtStreamingDataSourceFactory(context: Context) : DataSource.Factory {
    private val applicationContext = context.applicationContext
    private var shared: YtStreamingDataSource? = null

    override fun createDataSource(): DataSource {
        // Dezelfde instantie hergebruiken: ExoPlayer maakt per bron een DataSource
        // aan, maar de SABR-sessie (en dus de buffer) moet binnen één nummer
        // behouden blijven.
        val existing = shared ?: YtStreamingDataSource(
            DefaultDataSource.Factory(applicationContext).createDataSource()
        ).also { shared = it }
        return existing
    }
}

/** Houdt de aanroep `YtDataSources.factory(context)` in de service intact. */
@OptIn(UnstableApi::class)
object YtDataSources {
    fun factory(context: Context): DataSource.Factory = YtStreamingDataSourceFactory(context)
}
