package nl.jelle.radiomuziek.data

import nl.jelle.radiomuziek.model.BitratePreference
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.model.StreamVariant
import kotlin.math.abs

/**
 * Bepaalt de best passende streamvariant voor een radiozender op basis van
 * de ingestelde bitrate-voorkeur (laag, middel, hoog of zenderkeuze).
 */
object StreamVariantSelector {

    /**
     * Bekende geverifieerde alternatieve streamvarianten voor vaste cataloguszenders.
     * Hiermee kunnen zenders die meerdere bitrates aanbieden direct worden afgestemd
     * op de gewenste streamkwaliteit.
     */
    val CATALOG_VARIANTS: Map<String, List<StreamVariant>> = mapOf(
        "npo-radio-1-nos" to listOf(
            StreamVariant("https://icecast.omroep.nl/radio1-bb-mp3", 192, "MP3", "Hoog"),
            StreamVariant("https://icecast.omroep.nl/radio1-bb-aac", 64, "AAC", "Middel"),
            StreamVariant("https://icecast.omroep.nl/radio1-sb-aac", 32, "AAC", "Laag")
        ),
        "npo-radio-2" to listOf(
            StreamVariant("https://icecast.omroep.nl/radio2-bb-mp3", 192, "MP3", "Hoog"),
            StreamVariant("https://icecast.omroep.nl/radio2-bb-aac", 64, "AAC", "Middel"),
            StreamVariant("https://icecast.omroep.nl/radio2-sb-aac", 32, "AAC", "Laag")
        ),
        "npo-3fm" to listOf(
            StreamVariant("https://icecast.omroep.nl/3fm-bb-mp3", 192, "MP3", "Hoog"),
            StreamVariant("https://icecast.omroep.nl/3fm-bb-aac", 64, "AAC", "Middel"),
            StreamVariant("https://icecast.omroep.nl/3fm-sb-aac", 32, "AAC", "Laag")
        ),
        "npo-radio-4" to listOf(
            StreamVariant("https://icecast.omroep.nl/radio4-bb-mp3", 192, "MP3", "Hoog"),
            StreamVariant("https://icecast.omroep.nl/radio4-bb-aac", 64, "AAC", "Middel"),
            StreamVariant("https://icecast.omroep.nl/radio4-sb-aac", 32, "AAC", "Laag")
        ),
        "arrow-classic-rock" to listOf(
            StreamVariant("http://stream.gal.io/arrow", 192, "MP3", "Hoog"),
            StreamVariant("https://stream.player.arrow.nl/arrowcr", 96, "MP3", "Middel/Laag")
        ),
        "classic-fm-uk" to listOf(
            StreamVariant("http://ice-the.musicradio.com/ClassicFMMP3", 128, "MP3", "Middel/Hoog"),
            StreamVariant("http://media-the.musicradio.com/ClassicFM", 48, "AAC", "Laag")
        ),
        "npr-24-hour-program-stream" to listOf(
            StreamVariant("http://npr-ice.streamguys1.com/live.mp3", 96, "MP3", "Middel"),
            StreamVariant("http://npr-ice.streamguys1.com/live.aac", 64, "AAC", "Laag")
        )
    )

    /**
     * Geeft alle beschikbare streamvarianten voor een zender, inclusief de basis-URL
     * en eventuele catalogus- of zendereigen varianten (ontdubbeld op URL).
     */
    fun getAvailableVariants(station: RadioStation): List<StreamVariant> {
        val baseVariant = StreamVariant(
            url = station.url,
            bitrate = station.bitrate,
            codec = station.codec
        )
        val list = mutableListOf<StreamVariant>()
        list.add(baseVariant)

        // Voeg eventuele expliciete varianten van de zender zelf toe
        for (v in station.variants) {
            if (list.none { it.url == v.url }) {
                list.add(v)
            }
        }

        // Voeg bekende catalogusvarianten toe
        CATALOG_VARIANTS[station.id]?.let { extraVariants ->
            for (v in extraVariants) {
                if (list.none { it.url == v.url }) {
                    list.add(v)
                }
            }
        }

        return list
    }

    /**
     * Geeft de eerste beschikbare variant terug die nog niet gefaald heeft.
     * De volgorde blijft stabiel: eerst de basis-URL, daarna expliciete en catalogusvarianten.
     */
    fun getFallbackVariant(station: RadioStation, failedUrls: Set<String>): StreamVariant? {
        return getAvailableVariants(station)
            .firstOrNull { it.url !in failedUrls }
    }

    /**
     * Selecteert de best passende streamvariant voor de opgegeven zender en voorkeur.
     * Bij AUTO ("laat de keuze aan de zender") wordt altijd de standaard station.url gebruikt.
     */
    fun selectStreamVariant(station: RadioStation, preference: BitratePreference): StreamVariant {
        if (preference == BitratePreference.AUTO) {
            return StreamVariant(url = station.url, bitrate = station.bitrate, codec = station.codec)
        }

        val variants = getAvailableVariants(station)
        if (variants.size <= 1) {
            return variants.firstOrNull() ?: StreamVariant(station.url, station.bitrate, station.codec)
        }

        return when (preference) {
            BitratePreference.AUTO -> variants.first()
            BitratePreference.LOW -> {
                // Zoek variant met laagste bitrate > 0, of kleinste bitrate
                val withBitrate = variants.filter { it.bitrate > 0 }
                if (withBitrate.isNotEmpty()) {
                    withBitrate.minByOrNull { it.bitrate }!!
                } else {
                    variants.first()
                }
            }
            BitratePreference.MEDIUM -> {
                // Richtlijn ~128 kbps (kleinste afstand tot 128)
                val withBitrate = variants.filter { it.bitrate > 0 }
                if (withBitrate.isNotEmpty()) {
                    withBitrate.minByOrNull { abs(it.bitrate - 128) }!!
                } else {
                    variants.first()
                }
            }
            BitratePreference.HIGH -> {
                // Zoek variant met hoogste bitrate
                val withBitrate = variants.filter { it.bitrate > 0 }
                if (withBitrate.isNotEmpty()) {
                    withBitrate.maxByOrNull { it.bitrate }!!
                } else {
                    variants.first()
                }
            }
        }
    }

    /**
     * Selecteert direct de URL van de best passende streamvariant.
     */
    fun selectStreamUrl(station: RadioStation, preference: BitratePreference): String {
        return selectStreamVariant(station, preference).url
    }
}
