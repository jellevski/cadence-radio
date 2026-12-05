package nl.jelle.radiomuziek.data

import nl.jelle.radiomuziek.model.RadioGroup
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.util.SearchUtils
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Volledige radiocatalogus met alle zenders uit de catalogus en beheer van eigen zenders.
 */
object RadioCatalog {

    /**
     * Alle ondersteunde radiogroepen in vaste volgorde.
     */
    val GROUPS: List<RadioGroup> = listOf(
        RadioGroup.NL,
        RadioGroup.GB,
        RadioGroup.US,
        RadioGroup.XMAS
    )

    /**
     * Map voor migratie van oude zender-ID's naar nieuwe ID's om bestaande "laatst gespeeld"-data te behouden.
     */
    val LEGACY_ID_MAP: Map<String, String> = mapOf(
        "npo_radio_1" to "npo-radio-1-nos",
        "npo_radio_2" to "npo-radio-2",
        "radio_538" to "radio-538",
        "sky_radio" to "sky-radio",
        "qmusic" to "qmusic"
    )

    /**
     * Geeft het Nederlandse label voor de opgegeven zendergroep.
     */
    fun groupLabel(group: RadioGroup): String = when (group) {
        RadioGroup.NL -> "Nederland"
        RadioGroup.GB -> "Verenigd Koninkrijk"
        RadioGroup.US -> "Verenigde Staten"
        RadioGroup.XMAS -> "Kerst"
    }

    /**
     * Dynamische in-memory cache voor eigen zenders toegevoegd door de gebruiker.
     */
    private val customStations = CopyOnWriteArrayList<RadioStation>()

    /**
     * Werkt de lijst van eigen zenders bij (aangeroepen vanuit PreferencesRepository).
     */
    fun setCustomStations(stations: List<RadioStation>) {
        customStations.clear()
        customStations.addAll(stations)
    }

    /**
     * Geeft een kopie van de huidige lijst met eigen zenders.
     */
    fun getCustomStations(): List<RadioStation> = customStations.toList()

    /**
     * Geeft alle zenders (vaste catalogus + eigen zenders).
     */
    fun getAllStations(): List<RadioStation> = STATIONS + customStations

    /**
     * Volledige lijst van gecontroleerde radiozenders.
     */
    val STATIONS: List<RadioStation> = stationsNlBlock1() +
        stationsNlBlock2() +
        stationsNlBlock3() +
        stationsGbBlock1() +
        stationsGbBlock2() +
        stationsGbBlock3() +
        stationsUsBlock1() +
        stationsUsBlock2() +
        stationsUsBlock3() +
        stationsXmasBlock1()

    private fun stationsNlBlock1(): List<RadioStation> = listOf(
        RadioStation(
            id = "100-nl",
            name = "100% NL",
            url = "https://stream.100p.nl/100pctnl.mp3",
            description = "Nederlandstalige pop en hits",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hollands", "pop", "hits")
        ),
        RadioStation(
            id = "100-nl-liefde",
            name = "100% NL Liefde",
            url = "https://www.mp3streams.nl/zender/100-nl-liefde/stream/105-aac-96",
            description = "Nederlandstalige liefdesliedjes",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("hollands", "liefde", "pop")
        ),
        RadioStation(
            id = "100-nl-non-stop",
            name = "100% NL Non-Stop",
            url = "https://stream.100p.nl/web02_mp3",
            description = "Non-stop Nederlandstalige muziek",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hollands", "pop", "non-stop")
        ),
        RadioStation(
            id = "192-radio-hq",
            name = "192 Radio (HQ)",
            url = "https://server-27.stream-server.nl:8192/stream",
            description = "Historische zeezender hits.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("60s", "70s", "oldies")
        ),
        RadioStation(
            id = "arrow-bluesbox-radio",
            name = "Arrow Bluesbox Radio",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/ARROWBLUESBOX.mp3",
            description = "Blues",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("blues", "rock")
        ),
        RadioStation(
            id = "arrow-caz",
            name = "Arrow CAZ!",
            url = "http://stream.arrowcaz.nl/caz128kmp3",
            description = "Classic rock en pop",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hits", "non-stop")
        ),
        RadioStation(
            id = "arrow-classic-rock",
            name = "Arrow Classic Rock",
            url = "http://stream.gal.io/arrow",
            description = "Rock- en bluesklassiekers.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("classic rock")
        ),
        RadioStation(
            id = "bnr-business-beats",
            name = "BNR Business Beats",
            url = "http://playerservices.streamtheworld.com/api/livestream-redirect/BNR_BUSINESS_BEATS.mp3",
            description = "Zakelijk nieuws met muziek",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("beats", "pop")
        ),
        RadioStation(
            id = "bnr-nieuwsradio",
            name = "BNR Nieuwsradio",
            url = "https://stream.bnr.nl/bnr_mp3_128_20",
            description = "Zakelijk nieuws en actualiteit",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("business", "news", "talk")
        ),
        RadioStation(
            id = "concertzender-baroque",
            name = "Concertzender Baroque",
            url = "http://streams.greenhost.nl:8080/barok",
            description = "Klassieke barokmuziek.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "concertzender-de-muzikant",
            name = "Concertzender De Muzikant",
            url = "http://streams.greenhost.nl:8080/amateurmuziek",
            description = "Focus op Nederlandse musici.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("klassiek", "cultuur")
        ),
        RadioStation(
            id = "concertzender-geen-dag-zonder-bach",
            name = "Concertzender Geen dag zonder Bach",
            url = "http://streams.greenhost.nl:8080/bach",
            description = "Non-stop muziek van Bach.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "concertzender-gregoriaans",
            name = "Concertzender Gregoriaans",
            url = "http://streams.greenhost.nl:8080/gregoriaans",
            description = "Gregoriaanse gezangen.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "concertzender-jazz",
            name = "Concertzender Jazz",
            url = "http://streams.greenhost.nl:8080/jazz",
            description = "Brede selectie aan jazzmuziek.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "concertzender-oude-muziek",
            name = "Concertzender Oude Muziek",
            url = "http://streams.greenhost.nl:8080/oudemuziek",
            description = "Historische klassieke muziek.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("baroque", "classical", "early music")
        ),
        RadioStation(
            id = "dance-radio-amsterdam",
            name = "Dance Radio Amsterdam",
            url = "http://stream.danceradio.nl:9920/",
            description = "Amsterdamse dance muziek.",
            group = RadioGroup.NL,
            bitrate = 185,
            codec = "MP3",
            genres = listOf("dance", "edm", "funk", "house", "rnb", "soul")
        ),
        RadioStation(
            id = "decibel-eurodance",
            name = "Decibel Eurodance",
            url = "https://22193.live.streamtheworld.com/DECIBELEURODANCE.mp3",
            description = "Eurodance uit de jaren 90",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("eurodance")
        ),
        RadioStation(
            id = "decibel-party",
            name = "Decibel Party!",
            url = "https://28503.live.streamtheworld.com/DECIBELIBIZA.mp3",
            description = "Feestmuziek en partyhits",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("party", "dance", "hits")
        ),
        RadioStation(
            id = "feel-good-radio-107-6-fm",
            name = "Feel Good Radio 107.6 FM",
            url = "http://live.feelgoodradio.eu:8344/stream",
            description = "Lokale zender met gouwe ouwe.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("oldies")
        ),
        RadioStation(
            id = "funx-slow-jamz",
            name = "FunX Slow Jamz",
            url = "https://icecast.omroep.nl/funx-slowjamz-bb-mp3",
            description = "Rustige r&b en soul",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("slow jamz")
        ),
        RadioStation(
            id = "grand-prix-radio",
            name = "Grand Prix Radio",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/GRAND_PRIX_RADIO.mp3",
            description = "Formule 1 en motorsport",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("autosport", "classics", "danceable hits")
        ),
        RadioStation(
            id = "grand-prix-radio-classics",
            name = "Grand Prix Radio Classics",
            url = "https://eu-player-redirect.streamtheworld.com/api/livestream-redirect/GPRCLASSICSAAC.aac?lsid=app%3Abrowser-1732200021666izj9zpla1",
            description = "Klassieke races en motorsport",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("rock", "classics", "motorsport")
        ),
        RadioStation(
            id = "grand-prix-radio-dance",
            name = "Grand Prix Radio Dance",
            url = "https://eu-playerservices.streamtheworld.com/api/livestream-redirect/GPRDANCEAAC.aac?lsid=app%3Abrowser-1711892652042l1lq6akqk",
            description = "Dance voor het raceweekend",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("dance", "electronic")
        ),
        RadioStation(
            id = "grolloo-radio",
            name = "Grolloo Radio",
            url = "https://uk1.streamingpulse.com/ssl/grollooradio",
            description = "Bluesmuziek uit Drenthe.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("americana", "blues", "cajun", "country", "nederpop", "soul")
        ),
        RadioStation(
            id = "hardcore-radio",
            name = "Hardcore Radio",
            url = "http://shoutcast1.hardcoreradio.nl/",
            description = "Harde dance en gabbermuziek.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("hardcore", "hardcore techno", "hard techno", "hardstyle", "frenchcore", "terrorcore")
        ),
        RadioStation(
            id = "ice-radio-netherlands",
            name = "Ice Radio Netherlands",
            url = "https://stream.iceradio.nl/iceradio",
            description = "Nederlandse alternatieve webradio.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("00s", "10s", "60s", "70s", "80s", "90s", "alternative", "blues", "classic rock", "grunge", "jazz", "no ads", "no playlist", "non-commercial", "oldies", "pop", "reggae", "rock")
        ),
        RadioStation(
            id = "joy-radio",
            name = "Joy Radio",
            url = "http://stream.joyradio.nl/joyradio",
            description = "Regionale hitzender in Noord-Nederland.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("dance")
        ),
        RadioStation(
            id = "kink-192k-mp3",
            name = "Kink 192k mp3",
            url = "https://22553.live.streamtheworld.com/KINK_SC",
            description = "Alternatieve rockmuziek.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("kink", "no alternative")
        ),
        RadioStation(
            id = "kink-90-s",
            name = "Kink 90's",
            url = "https://22343.live.streamtheworld.com/KINK_90S_SC",
            description = "Alternatieve muziek uit de jaren 90",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("90s", "alternative rock")
        ),
        RadioStation(
            id = "kink-classics",
            name = "KINK CLASSICS",
            url = "https://25243.live.streamtheworld.com/KINK_DNA_SC",
            description = "Alternatieve rockklassiekers.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("alternative classics", "non-stop")
        ),
        RadioStation(
            id = "kink-distortion",
            name = "KINK DISTORTION",
            url = "https://22723.live.streamtheworld.com/KINK_DISTORTIONAAC_SC",
            description = "Hardere alternatieve rock",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("rock")
        ),
        RadioStation(
            id = "kink-dna",
            name = "KINK DNA",
            url = "http://22713.live.streamtheworld.com/KINK_DNAAAC_SC",
            description = "Hoekige alternatieve rock",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("alternative classics", "non-stop")
        ),
        RadioStation(
            id = "kink80s",
            name = "KINK80s",
            url = "http://29043.live.streamtheworld.com/KINK_DNA_SC",
            description = "Alternatieve muziek uit de jaren 80",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("80's", "alternative", "classics")
        ),
        RadioStation(
            id = "kx-classics",
            name = "KX Classics",
            url = "https://mcp-1.streampanel.nl:8020/kxclassics_mp3",
            description = "Klassiekers gekozen door dj's.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("60s", "70s", "80s", "classic hits")
        ),
        RadioStation(
            id = "l1-radio",
            name = "L1 Radio",
            url = "https://d34pj260kw1xmk.cloudfront.net/icecast/l1/radio-bb-mp3",
            description = "Regionale zender voor Limburg.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("limburg", "lokaal", "nieuws", "regionaal")
        ),
        RadioStation(
            id = "npo-3fm-alternative",
            name = "NPO 3FM Alternative",
            url = "https://icecast.omroep.nl/3fm-alternative-mp3",
            description = "Uitsluitend alternatieve muziek.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("alternative", "indie", "pop", "rock")
        ),
        RadioStation(
            id = "npo-3fm-serious-radio",
            name = "NPO 3FM Serious Radio",
            url = "https://icecast.omroep.nl/3fm-bb-mp3",
            description = "Alternatieve pop en rock.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop")
        ),
        RadioStation(
            id = "npo-funx-amsterdam-nl",
            name = "NPO FunX Amsterdam NL",
            url = "http://icecast.omroep.nl/funx-amsterdam-bb-mp3",
            description = "Urban uit Amsterdam",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("urban", "hiphop", "rnb")
        ),
        RadioStation(
            id = "npo-funx-arab",
            name = "NPO Funx Arab",
            url = "https://icecast.omroep.nl/funx-arabfb-bb-mp3",
            description = "Arabische urban muziek.",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("arabic")
        ),
        RadioStation(
            id = "npo-funx-dance",
            name = "NPO FunX Dance",
            url = "http://icecast.omroep.nl/funx-dancefb-bb-mp3",
            description = "Dance en elektronische muziek",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("dance")
        ),
        RadioStation(
            id = "npo-funx-hip-hop",
            name = "NPO FunX Hip Hop",
            url = "https://icecast.omroep.nl/funx-hiphopfb-bb-mp3",
            description = "Nederlandse en internationale hiphop.",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("hiphop")
        ),
        RadioStation(
            id = "npo-funx-latin",
            name = "NPO FunX Latin",
            url = "https://icecast.omroep.nl/funx-latinfb-bb-mp3",
            description = "Latijns-Amerikaanse urban muziek.",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("latin")
        ),
        RadioStation(
            id = "npo-funx-nl",
            name = "NPO FunX NL",
            url = "https://icecast.omroep.nl/funx-bb-mp3",
            description = "Stedelijke muziek van eigen bodem.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("urban")
        ),
        RadioStation(
            id = "npo-funx-reggae",
            name = "NPO FunX Reggae",
            url = "https://icecast.omroep.nl/funx-reggaefb-bb-mp3",
            description = "Reggae, dancehall en afrobeats.",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("reggae")
        ),
        RadioStation(
            id = "npo-radio-1-nos",
            name = "NPO Radio 1 (NOS)",
            url = "https://icecast.omroep.nl/radio1-bb-mp3",
            description = "Nieuws, achtergronden en sport",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "mp3",
            genres = listOf("local news", "news")
        ),
        RadioStation(
            id = "npo-radio-2",
            name = "NPO Radio 2",
            url = "https://icecast.omroep.nl/radio2-bb-mp3",
            description = "Er is maar een NPO Radio 2",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "mp3",
            genres = listOf("evergreens", "talk")
        ),
        RadioStation(
            id = "npo-radio-4",
            name = "NPO Radio 4",
            url = "https://icecast.omroep.nl/radio4-bb-mp3",
            description = "Landelijke klassieke radiozender.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("classical", "klassiek")
        ),
        RadioStation(
            id = "npo-radio-4-concerten",
            name = "NPO Radio 4 - Concerten",
            url = "https://icecast.omroep.nl/radio4-eigentijds-mp3",
            description = "Registraties van klassieke concerten.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("classic", "classical", "opera")
        ),
        RadioStation(
            id = "npo-radio-5",
            name = "NPO Radio 5",
            url = "https://icecast.omroep.nl/radio5-bb-mp3",
            description = "Nostalgische muziek en informatie.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("60's", "70's", "80's", "evergreens")
        ),
        RadioStation(
            id = "npo-sterren-nl",
            name = "NPO Sterren NL",
            url = "https://www.mp3streams.nl/zender/npo-sterren-nl/stream/82-mp3-192",
            description = "Nederlandstalige muziek",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("hollands", "volksmuziek", "schlager")
        ),
        RadioStation(
            id = "oude-piraten-hits",
            name = "Oude Piraten Hits",
            url = "https://server-67.stream-server.nl:8910/stream",
            description = "Traditionele piratenmuziek.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("piratenhits")
        ),
        RadioStation(
            id = "pinguin-aardschok",
            name = "Pinguin Aardschok",
            url = "https://streams.pinguinradio.com/Aardschok192.mp3",
            description = "Hardrock en metal.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("alternative metal")
        ),
        RadioStation(
            id = "pinguin-classics",
            name = "Pinguin Classics",
            url = "https://streams.pinguinradio.com/PinguinClassics192.mp3",
            description = "Klassieke alternatieve rock.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("alternative")
        ),
        RadioStation(
            id = "pinguin-indie",
            name = "Pinguin Indie",
            url = "https://streams.pinguinradio.com/PinguinRadio192.mp3",
            description = "Onafhankelijke indie muziek.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("alternative", "alternative / indie", "indie", "indie pop", "indie rock")
        ),
        RadioStation(
            id = "pinguin-radio",
            name = "Pinguin Radio",
            url = "https://streams.pinguinradio.com/PinguinRadio320.mp3",
            description = "Alternatieve rock en pop.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("alternative", "indie")
        ),
        RadioStation(
            id = "q-dance-radio",
            name = "Q-Dance Radio",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/Q_DANCE.mp3",
            description = "Hardstyle en hard dance.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("hardcore", "hardstyle")
        ),
        RadioStation(
            id = "qmusic",
            name = "Qmusic",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/QMUSIC.mp3",
            description = "Q klinkt beter met jou",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "mp3",
            genres = listOf("##browserfriendly", "mix", "pop", "top 40")
        ),
        RadioStation(
            id = "qmusic-het-foute-uur",
            name = "Qmusic Het Foute Uur",
            url = "https://icecast-qmusicnl-cdp.triple-it.nl/Qmusic_nl_fouteuur_96.mp3",
            description = "Non-stop foute hits.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("party", "hits", "feest")
        ),
        RadioStation(
            id = "qmusic-non-stop",
            name = "Qmusic Non-Stop",
            url = "https://icecast-qmusicnl-cdp.triple-it.nl/Qmusic_nl_nonstop_96.mp3",
            description = "Non-stop hits",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("pop")
        ),
        RadioStation(
            id = "qmusic-thema",
            name = "QMUSIC THEMA",
            url = "https://stream.qmusic.nl/thema/mp3",
            description = "Wisselende themakanalen",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop music")
        ),
        RadioStation(
            id = "radio-10",
            name = "Radio 10",
            url = "http://playerservices.streamtheworld.com/api/livestream-redirect/RADIO10.mp3",
            description = "De grootste hits aller tijden.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("00's", "80's", "90's", "classic hits", "hits")
        ),
        RadioStation(
            id = "radio-10-60-s-70-s-hits",
            name = "Radio 10 60's & 70's Hits",
            url = "http://22713.live.streamtheworld.com/TLPSTR18_SC",
            description = "Hits uit jaren 60 en 70.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("60s", "70s")
        ),
        RadioStation(
            id = "radio-538",
            name = "Radio 538",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/RADIO538.mp3",
            description = "De beste hits en entertainment",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "mp3",
            genres = listOf("dance")
        ),
        RadioStation(
            id = "radio-538-hitzone",
            name = "Radio 538 Hitzone",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/TLPSTR11.mp3",
            description = "De grootste hits van nu",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hits")
        ),
        RadioStation(
            id = "radio-538-ibiza",
            name = "Radio 538 Ibiza",
            url = "http://29093.live.streamtheworld.com:3690/TLPSTR19_SC",
            description = "Dance en clubmuziek.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dance")
        ),
        RadioStation(
            id = "radio-538-nonstop",
            name = "Radio 538 Nonstop",
            url = "http://playerservices.streamtheworld.com/api/livestream-redirect/TLPSTR09.mp3",
            description = "Non-stop hits zonder presentatie",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hits", "non-stop", "top40")
        ),
        RadioStation(
            id = "radio-538-party",
            name = "Radio 538 Party",
            url = "http://22533.live.streamtheworld.com/TLPSTR16_SC",
            description = "Feestmuziek en partyhits",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("party")
        ),
        RadioStation(
            id = "radio-538-verr-ckte-stunde",
            name = "Radio 538 Verrückte Stunde",
            url = "http://22333.live.streamtheworld.com:3690/TLPSTR21_SC",
            description = "Duitstalige partyhits",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("party", "feest", "hits")
        ),
        RadioStation(
            id = "radio-decibel",
            name = "Radio Decibel",
            url = "https://28033.live.streamtheworld.com/RADIODECIBEL.mp3",
            description = "Dance en eurodance",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("eurodance")
        ),
        RadioStation(
            id = "radio-m-utrecht",
            name = "Radio M Utrecht",
            url = "https://d18rwjdhpr8dcw.cloudfront.net/icecast/rtvutrecht/radiomutrecht-bb-mp3",
            description = "Regionale zender voor provincie Utrecht.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("local news", "smooth")
        ),
        RadioStation(
            id = "radio-rijnmond",
            name = "Radio Rijnmond",
            url = "https://d2e9xgjjdd9cr5.cloudfront.net/icecast/rijnmond/radio-mp3",
            description = "Regionale zender voor Rijnmond.",
            group = RadioGroup.NL,
            bitrate = 160,
            codec = "MP3",
            genres = listOf("80s", "90s", "interviews", "music", "news", "regional news", "traffic news")
        ),
        RadioStation(
            id = "radio-veronica",
            name = "Radio Veronica",
            url = "https://19993.live.streamtheworld.com/VERONICA_SC",
            description = "Pop en rock uit het verleden.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop")
        ),
        RadioStation(
            id = "radio-veronica-live",
            name = "Radio Veronica Live",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/VERONICA.mp3",
            description = "Live rock en hits",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("oldies", "pirate radio")
        ),
        RadioStation(
            id = "radionl",
            name = "RADIONL",
            url = "https://stream.radionl.fm/radionl",
            description = "Nederlandstalige muziek van eigen bodem.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("gezellig", "hollands", "hollandse muziek", "nederlandstalig", "nederlandstalige muziek")
        ),
        RadioStation(
            id = "reformatorische-omroep",
            name = "Reformatorische omroep",
            url = "http://ro1.reformatorischeomroep.nl:8003/live",
            description = "Christelijke radiozender.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "rtv-noord-holland-nh-radio",
            name = "RTV Noord Holland (NH Radio)",
            url = "https://ice.cr6.streamzilla.xlcdn.com:8000/sz=nhnieuws=NHRadio_mp3",
            description = "Regionale zender voor Noord-Holland.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("regionaal", "nieuws", "pop")
        ),
        RadioStation(
            id = "sky-radio",
            name = "Sky Radio",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/SKYRADIO.mp3",
            description = "Feel good muziek, non-stop",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "mp3",
            genres = listOf("adult", "music", "variety")
        ),
        RadioStation(
            id = "sky-radio-90-s-hits",
            name = "Sky Radio 90's Hits",
            url = "http://22343.live.streamtheworld.com:80/SRGSTR05.mp3",
            description = "Hits uit de jaren 90",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("90s")
        ),
        RadioStation(
            id = "sky-radio-christmas",
            name = "Sky Radio Christmas",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/SRGSTR08.mp3",
            description = "Non-stop kerstmuziek.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music")
        ),
        RadioStation(
            id = "sky-radio-hits",
            name = "Sky Radio Hits",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/SRGSTR01.mp3?dist=skyradio_web&ttag=talpa_consent:0&gdpr=1&gdpr_consent=BO2svb6O2svb6ADABANLDTAAAAAxKAAA",
            description = "Non-stop hits van nu",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hits")
        ),
        RadioStation(
            id = "sky-radio-lounge",
            name = "Sky Radio Lounge",
            url = "http://22613.live.streamtheworld.com/SRGSTR07AAC_SC",
            description = "Lounge en chillout",
            group = RadioGroup.NL,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("lounge music")
        ),
        RadioStation(
            id = "sky-radio-lovesongs",
            name = "Sky Radio Lovesongs",
            url = "https://22613.live.streamtheworld.com/SRGSTR03AAC_SC",
            description = "Romantische popmuziek.",
            group = RadioGroup.NL,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("love songs")
        ),
        RadioStation(
            id = "sky-radio-nice-easy",
            name = "Sky Radio Nice & Easy",
            url = "http://playerservices.streamtheworld.com/api/livestream-redirect/SRGSTR07.mp3",
            description = "Rustige feel good muziek",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hits", "non-stop", "relax")
        ),
        RadioStation(
            id = "sky-radio-smooth-hits",
            name = "Sky Radio Smooth Hits",
            url = "http://22533.live.streamtheworld.com/SRGSTR15AAC_SC",
            description = "Smooth popklassiekers",
            group = RadioGroup.NL,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("smooth")
        ),
        RadioStation(
            id = "slam",
            name = "SLAM!",
            url = "https://stream.slam.nl/slam",
            description = "Dance, house en popmuziek.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dance", "electro", "house", "pop")
        ),
        RadioStation(
            id = "slam-mixmarathon",
            name = "Slam! Mixmarathon",
            url = "https://stream.radiocorp.nl/web13_mp3",
            description = "Non-stop dj-mixen.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dance", "electronic", "mix")
        ),
        RadioStation(
            id = "slam-non-stop",
            name = "SLAM! Non Stop",
            url = "https://stream.radiocorp.nl/web10_mp3",
            description = "Dance hits zonder presentatie.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dance", "electro", "house", "pop")
        ),
        RadioStation(
            id = "sublime-live",
            name = "Sublime - Live",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/SUBLIME.mp3?",
            description = "Funk, soul en jazzmuziek.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "sublime-jazz",
            name = "Sublime Jazz",
            url = "https://stream.sublime.nl/web21_mp3",
            description = "Jazz en soul",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic jazz", "jazz", "smooth jazz")
        ),
        RadioStation(
            id = "sublime-soul-classics",
            name = "Sublime Soul Classics",
            url = "https://stream.sublime.nl/web22_mp3",
            description = "Klassieke soul",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classics", "soul", "sublime")
        ),
        RadioStation(
            id = "sublime-sunday-chill",
            name = "Sublime Sunday Chill",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/WEB23_AAC.aac",
            description = "Rustige soul en jazz",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("chill")
        ),
        RadioStation(
            id = "tukker-fm",
            name = "Tukker FM",
            url = "https://stream.tukkerfm.nl/tukkerfm",
            description = "Regionale piraten- en volksmuziek.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("folk", "oldies", "piratenhits")
        ),
        RadioStation(
            id = "ujala-radio",
            name = "Ujala Radio",
            url = "https://stream2.ujala.nl/stream/2/listen.mp3",
            description = "Hindoestaanse zender.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("amsterdam-zuidoost", "bollywood")
        ),
        RadioStation(
            id = "all-oldies-channel",
            name = "All Oldies Channel",
            url = "https://radio.alloldieschannel.com:8000/stream",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("folk", "oldies", "pop", "rock")
        ),
        RadioStation(
            id = "soulradio",
            name = "SoulRadio",
            url = "https://22723.live.streamtheworld.com/SOULRADIOAAC_SC",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("soul")
        ),
        RadioStation(
            id = "sky-radio-80-s-hits",
            name = "Sky Radio 80's Hits",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/SRGSTR04.mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s")
        ),
        RadioStation(
            id = "pinguin-blues",
            name = "Pinguin Blues",
            url = "https://samcloud.spacial.com/api/listen?sid=93462&m=sc&rid=168006",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("blues", "blues rock", "pinguin radio")
        ),
        RadioStation(
            id = "sky-radio-101-fm",
            name = "Sky Radio 101 FM",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/SKYRADIOAAC.aac",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("soft pop")
        ),
        RadioStation(
            id = "deep-radio",
            name = "Deep Radio",
            url = "https://stream.deep.radio/hd",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("ambient", "dance", "deep house", "downtempo", "electronic", "house")
        ),
        RadioStation(
            id = "538-dance-departmetn",
            name = "538 Dance Departmetn",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/TLPSTR01.mp3",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dance", "house")
        ),
        RadioStation(
            id = "kink",
            name = "KINK",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/KINK.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "fantasy-italo-dance-90s-radio",
            name = "Fantasy Italo Dance 90s radio",
            url = "https://mscp2.live-streams.nl:8152/italodance",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("90s", "dance", "eurobeat", "italo", "italodance", "italohouse")
        ),
        RadioStation(
            id = "hi-on-line-lounge-radio",
            name = "Hi On Line Lounge Radio",
            url = "https://mediaserv33.live-streams.nl:8036/live",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("320kbps", "electronic", "lounge")
        ),
        RadioStation(
            id = "radio-continu",
            name = "Radio Continu",
            url = "https://stream.radiocontinu.nl/radiocontinu",
            description = "Nederlandstalige hits, levensliederen en piratenklassiekers.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("classics", "hollands", "variety")
        ),
        RadioStation(
            id = "intense-radio-we-love-dance-256k",
            name = "Intense Radio - We love Dance 256K",
            url = "https://secure.live-streams.nl/main",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("clubhouse", "dance", "electronic", "house", "melodic", "techno")
        ),
        RadioStation(
            id = "c-dance-retro",
            name = "C-Dance RETRO",
            url = "https://s45.myradiostream.com:18304/",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("dance", "house", "retro", "techno", "trance")
        ),
        RadioStation(
            id = "real-hardstyle-radio",
            name = "Real Hardstyle Radio",
            url = "https://stream.realhardstyle.nl/",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("early hardstyle", "euphoric hardstyle", "freestyle", "hardstyle", "jumpstyle", "raw")
        ),
        RadioStation(
            id = "sjeffm",
            name = "Sjeffm",
            url = "https://caster05.streampakket.com/proxy/8112/stream",
            description = "Populaire hits, muziek en entertainment (Weert).",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic hits 60s 70a 80s")
        ),
    )

    private fun stationsNlBlock2(): List<RadioStation> = listOf(
        RadioStation(
            id = "pure-lounge-radio-flac",
            name = "Pure Lounge Radio FLAC",
            url = "https://mscp4.live-streams.nl:8142/lounge.ogg",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "OGG",
            genres = listOf("1970s", "1980s", "70s", "80s", "disco", "funk")
        ),
        RadioStation(
            id = "npo-3fm",
            name = "NPO 3FM",
            url = "https://icecast.omroep.nl/3fm-bb-aac",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 64,
            codec = "AAC",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "golden-oldies-radio",
            name = "Golden Oldies Radio",
            url = "https://sonic.magicdragon.nl/8034/stream",
            description = "Populaire hits, muziek en entertainment (Rotterdam).",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "iskc-rock-radio",
            name = "ISKC Rock Radio",
            url = "https://mediaserv68.live-streams.nl:8012/RockRadio",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("progressive rock", "symphonic rock")
        ),
        RadioStation(
            id = "radio-stad-den-haag",
            name = "Radio Stad Den Haag",
            url = "http://94.228.133.3/",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("italo disco")
        ),
        RadioStation(
            id = "nashville-fm",
            name = "Nashville FM",
            url = "http://server-10.stream-server.nl:8300/",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("country")
        ),
        RadioStation(
            id = "jamm-fm",
            name = "JAMM FM",
            url = "http://stream.jammfm.nl:8221/",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("00s", "80s", "90s", "gospel", "hits", "nu-jazz")
        ),
        RadioStation(
            id = "slow-radio-gold",
            name = "Slow Radio Gold",
            url = "https://stream11.slowradio.com/",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("slow")
        ),
        RadioStation(
            id = "joe-70s-80s",
            name = "Joe 70s & 80s",
            url = "https://icecast-qmusicnl-cdp.triple-it.nl/Joe_nl_high.aac",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("70s", "80s", "non-stop")
        ),
        RadioStation(
            id = "the-great-american-songbook",
            name = "The Great American Songbook",
            url = "http://tgas.dyndns.org:8001/;",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic hits", "crooner", "entertainer", "great american songbook", "jazz")
        ),
        RadioStation(
            id = "joe",
            name = "JOE",
            url = "https://stream.joe.nl/joe/aachigh",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("70s", "80s", "90s", "hits")
        ),
        RadioStation(
            id = "perfectmoods-24-7-quality-lounge",
            name = "PerfectMoods – 24/7 Quality Lounge",
            url = "https://www.radioking.com/play/perfectmoods/104227",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("chillout", "lounge", "smooth jazz")
        ),
        RadioStation(
            id = "baars-classic-rock",
            name = "Baars classic Rock",
            url = "http://server-66.stream-server.nl:8840/",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("classic rock", "hard rock")
        ),
        RadioStation(
            id = "radio-caroline-259-mp3-320",
            name = "Radio Caroline 259 MP3 320",
            url = "https://happy.radiocaroline.nl/listen/classic_rock/radio320.mp3",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("classic rock")
        ),
        RadioStation(
            id = "kink-128k-aac",
            name = "KINK 128k aac",
            url = "https://25253.live.streamtheworld.com/KINKAAC_SC",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("alternative", "alternative rock", "indie", "indie pop", "indie rock")
        ),
        RadioStation(
            id = "slam-the-boom-room",
            name = "Slam! The Boom Room",
            url = "https://stream.radiocorp.nl/web12_aac",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("dance", "dj sets", "techno")
        ),
        RadioStation(
            id = "slam-dance-classics",
            name = "SLAM! DANCE CLASSICS",
            url = "https://stream.slam.nl/WEB15_MP3",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classics", "dance")
        ),
        RadioStation(
            id = "radio-10-non-stop",
            name = "Radio 10 non-stop",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/TLPSTR15.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("top hits")
        ),
        RadioStation(
            id = "iskc-blues-cafe",
            name = "ISKC Blues Cafe",
            url = "https://mediaserv68.live-streams.nl:8012/BluesCafe",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "radio-caroline-319-gold",
            name = "Radio Caroline 319 Gold",
            url = "http://www.rmgoldserver.eu:8313/",
            description = "Populaire hits, muziek en entertainment (Nederland).",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("offshore radio")
        ),
        RadioStation(
            id = "joe-mp3",
            name = "JOE mp3",
            url = "https://icecast-qmusicnl-cdp.triple-it.nl/Joe_nl.mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("70s", "80s", "90s", "hits")
        ),
        RadioStation(
            id = "radio-10-top-4000",
            name = "RADIO 10 TOP 4000",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/TLPSTR24.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop")
        ),
        RadioStation(
            id = "classicnl-opera",
            name = "Classicnl Opera",
            url = "https://classic.nl/streams/?s=opera",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("classical", "opera")
        ),
        RadioStation(
            id = "olympia-classics",
            name = "Olympia Classics",
            url = "https://streams.olympia-classics.nl/classics",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("1960s", "1970s", "1980s", "1990s", "60s", "70s")
        ),
        RadioStation(
            id = "hi-on-line-jazz-radio",
            name = "Hi On Line Jazz Radio",
            url = "http://mediaserv38.live-streams.nl:8006/",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("320kbps", "jazz")
        ),
        RadioStation(
            id = "italo-power",
            name = "Italo Power",
            url = "http://stream.radioitalopower.com:10018/italopower",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "hi-on-line-radio-jazz",
            name = "Hi On Line Radio - Jazz",
            url = "http://mediaserv38.live-streams.nl:8006/live",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "pureclassix-flac",
            name = "PureClassix #Flac",
            url = "http://mscp4.live-streams.nl:8140/flac.ogg",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 1411,
            codec = "OGG",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "slam-housuh-in-de-pauzuh",
            name = "SLAM! Housuh In De Pauzuh",
            url = "https://stream.slam.nl/WEB16_MP3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "hi-on-line-radio-classical",
            name = "Hi On Line Radio - Classical",
            url = "http://mediaserv30.live-streams.nl:8088/live",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "celtcast",
            name = "Celtcast",
            url = "https://caster04.streampakket.com/proxy/8982/CeltCast",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("celtic", "folk", "only music", "viking")
        ),
        RadioStation(
            id = "lx-classics",
            name = "LX Classics",
            url = "https://mcp-1.streampanel.nl:8020/lxclassics_mp3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("klassiek")
        ),
        RadioStation(
            id = "iskc-old-men-s-rock",
            name = "ISKC Old Men's Rock",
            url = "https://443-1.autopo.st/79/OldMenRock",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("classic rock", "oldies", "rock")
        ),
        RadioStation(
            id = "a-d-m-hardstyle-radio",
            name = "A.D.M. Hardstyle Radio",
            url = "https://kathy.torontocast.com:2450/stream",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("hardstyle")
        ),
        RadioStation(
            id = "radio-monique-963-gold",
            name = "Radio Monique 963 Gold",
            url = "http://www.rmgoldserver.eu:8963/",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("60s", "70s", "80s")
        ),
        RadioStation(
            id = "q-music-nederland",
            name = "Q music Nederland",
            url = "https://stream.qmusic.nl/qmusic/aachigh",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("pop")
        ),
        RadioStation(
            id = "qmusic-nederland",
            name = "QMUSIC NEDERLAND",
            url = "https://stream.qmusic.nl/qmusic/mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "rtv-oost-radio",
            name = "RTV Oost Radio",
            url = "https://streams.rtvoost.nl/audio/oost/mp3",
            description = "Nieuws, achtergronden en actualiteit.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("local news", "news", "regional programs", "variety")
        ),
        RadioStation(
            id = "omroep-brabant",
            name = "Omroep Brabant",
            url = "https://streaming.omroepbrabant.nl/mp3hq",
            description = "Nieuws, achtergronden en actualiteit.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("news", "omroep brabant", "regional radio")
        ),
        RadioStation(
            id = "freak31",
            name = "Freak31",
            url = "http://stream.freak31.com:8322/",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("house", "soulful house")
        ),
        RadioStation(
            id = "radio-noord",
            name = "Radio Noord",
            url = "https://media.rtvnoord.nl/icecast/rtvnoord/radio?.pls",
            description = "Nieuws, achtergronden en actualiteit.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("nieuws", "regio")
        ),
        RadioStation(
            id = "radio-noordvaarder-angel-healing",
            name = "Radio Noordvaarder Angel Healing",
            url = "http://www1.radionoordvaarder.nl:8000/;",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("instrumental", "new age")
        ),
        RadioStation(
            id = "echtepiraten-nl",
            name = "Echtepiraten.nl",
            url = "https://azuraserv3.live-streams.nl:8040/stream.mp3",
            description = "Nederlandstalige hits, levensliederen en piratenklassiekers.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("echtepiraten", "etherpiraten", "holland", "hollands", "piraten", "piratenhits")
        ),
        RadioStation(
            id = "dance-fm-the-beat-of-amsterdam",
            name = "DANCE.FM :: The Beat of Amsterdam ::",
            url = "https://streams.dancefm.net/mp3-hq",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("dance")
        ),
        RadioStation(
            id = "synthwave-city-fm-new",
            name = "Synthwave City FM - New",
            url = "https://synthwave-rex.radioca.st/stream",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "hi-on-line-radio-lounge",
            name = "Hi On Line Radio - Lounge",
            url = "https://mediaserv33.live-streams.nl:8036/stream",
            description = "Populaire hits, muziek en entertainment (Amsterdam).",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "airplay-radio",
            name = "Airplay Radio",
            url = "https://stream.and-stuff.nl:8443/live-airplay_320",
            description = "Populaire hits, muziek en entertainment (Overijssel).",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("local news", "variety")
        ),
        RadioStation(
            id = "reformatorische-omroep-radio-3",
            name = "Reformatorische Omroep Radio 3",
            url = "http://ro3.reformatorischeomroep.nl:8072/live",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("christelijk")
        ),
        RadioStation(
            id = "dancegroove-radio",
            name = "Dancegroove Radio",
            url = "http://server7.streamserver24.com:31435/",
            description = "Populaire hits, muziek en entertainment (Amsterdam).",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("boogie", "disco", "funk", "pop", "soul")
        ),
        RadioStation(
            id = "192-radio-veronica",
            name = "192 Radio Veronica",
            url = "http://server-14.stream-server.nl:8030/",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("oldies", "pirate radio")
        ),
        RadioStation(
            id = "omrop-fryslan-radio",
            name = "Omrop Fryslân Radio",
            url = "https://d3pvma9xb2775h.cloudfront.net/icecast/omropfryslan/radio.mp3",
            description = "Populaire hits, muziek en entertainment (Friesland).",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("regionaal")
        ),
        RadioStation(
            id = "sky-radio-nederland",
            name = "Sky Radio Nederland",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/SKYRADIO.mp3?dist=skyradio_web&amp;ttag=talpa_consent:1&amp;gdpr=1&amp;gdpr_consent=CPd5woAPd5woAADABBNLCcCsAP_AAEJAAAAAGgQGAAKgAXABAADIAIkATABNACeAGIANwAfgBAACMAHeAQgAi0BHAEdAJcATsArICKQF5gL2AYIA0ADBICYAFQALgAgABkAEQAJoATwAxAB-AEAAIwAd4BCACLQEcAR0AnYCKQF5gMEAKCQCQAKgAgABkAEQAJgATwB3gEcAXmKgBgBMAI4AvMZADACYARwBeY6AWABUAEAAMgAiABMACeAGIAd4BFgCOALzHAAgALgEIIQBAAmABiAHeARwkABAAuSgDABEACYAGIAd4BHAF5lIBYAFQAQAAyACIAEwAJ4AYgB3gEWAI4AvMoABAAuA.e8AAAAAAA7AA%22%20title=%22Sky%20Radio%20-%20Non-Stop%22",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "radio-caroline-259-gold",
            name = "Radio Caroline 259 Gold",
            url = "https://happy.radiocaroline.nl/listen/classic_rock/radio128.mp3",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("60s", "70s", "80s", "90s", "album rock", "classic rock")
        ),
        RadioStation(
            id = "radio-drenthe",
            name = "Radio Drenthe",
            url = "https://cdn.rtvdrenthe.nl/icecast/rtvdrenthe/rtvradio",
            description = "Populaire hits, muziek en entertainment (Drenthe).",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("regionaal")
        ),
        RadioStation(
            id = "soul-radio",
            name = "Soul Radio",
            url = "http://soulradio02.live-streams.nl/live",
            description = "Populaire hits, muziek en entertainment (Noord-Holland).",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "80s-alive",
            name = "80s Alive",
            url = "https://media2.hostin.cc/80s-alive.mp3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("80s", "new wave", "pop", "rock")
        ),
        RadioStation(
            id = "intergalactic-fm-disco-fetish",
            name = "INTERGALACTIC FM - Disco Fetish",
            url = "https://radio.intergalactic.fm/2",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "dutch-delite-drum-and-bass",
            name = "Dutch Delite Drum and Bass",
            url = "http://radio.dutchdelite.nl:8000/dnb",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("dnb", "drum n bass", "drum and bass", "drumbass", "liquid dnb", "neurofunk")
        ),
        RadioStation(
            id = "rtv-maastricht-107-5",
            name = "RTV Maastricht 107.5",
            url = "http://stream.rtvmaastricht.nl:8081/rtv/radio_audio/icecast.audio",
            description = "Populaire hits, muziek en entertainment (Limburg).",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("maastricht", "top40")
        ),
        RadioStation(
            id = "coastline",
            name = "Coastline",
            url = "http://81.169.223.8/",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("00s", "20s", "80s", "90s", "dance", "disco")
        ),
        RadioStation(
            id = "piraten-fm-top-stream-1",
            name = "Piraten.fm Top stream 1",
            url = "https://piraten.fm/top/1",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "538-top-50",
            name = "538 TOP 50",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/TLPSTR13AAC.aac",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("pop music", "top charts")
        ),
        RadioStation(
            id = "soundtrack-radio-station",
            name = "Soundtrack Radio Station",
            url = "https://quincy.torontocast.com:2410/stream",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("cinema", "classical", "film score", "instrumental", "movie", "soundtrack")
        ),
        RadioStation(
            id = "cream",
            name = "Cream",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/CREAM.mp3",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "classic-nl-soundtracks",
            name = "classic nl soundtracks",
            url = "https://stream.classic.nl/classicnl-soundtracks.mp3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("classical", "soundtracks")
        ),
        RadioStation(
            id = "xxl-stenders",
            name = "XXL Stenders",
            url = "https://mcp-1.streampanel.nl:8020/bonanza_mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "slow-radio",
            name = "Slow Radio",
            url = "https://stream1.slowradio.com/",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("misc")
        ),
        RadioStation(
            id = "piraten-fm-top-stream-2",
            name = "Piraten.fm top stream 2",
            url = "https://piraten.fm/top/2",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("etherpiraten", "geheimezender", "piratenhits")
        ),
        RadioStation(
            id = "old-men-s-radio",
            name = "Old Men's Radio",
            url = "https://server-10.stream-server.nl:8140/",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("60s", "70s")
        ),
        RadioStation(
            id = "indiexl",
            name = "IndieXL",
            url = "https://server-11.stream-server.nl:18438/",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 48,
            codec = "AAC+",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "olympia-classics-greatest-hits-of-the-60s-70s",
            name = "Olympia Classics - Greatest Hits Of The 60s 70s 80s & 90s",
            url = "https://streams.olympia-streams.nl/classics192",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "AAC",
            genres = listOf("klassiek", "pop", "hits")
        ),
        RadioStation(
            id = "italoradio-fm",
            name = "Italoradio.fm",
            url = "http://cc6.beheerstream.com:8102/stream",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("eirodance", "italo disco")
        ),
        RadioStation(
            id = "i-turn-radio",
            name = "i-turn radio",
            url = "https://live.i-turnradio.nl/live",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.NL,
            bitrate = 160,
            codec = "MP3",
            genres = listOf("320kbps", "classic hits", "disco", "funk", "pop", "rock")
        ),
        RadioStation(
            id = "radio-noordvaarder-reiki",
            name = "Radio Noordvaarder Reiki",
            url = "http://stream.radionoordvaarder.nl:8050/",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("healing", "new wave")
        ),
        RadioStation(
            id = "omroep-west",
            name = "Omroep West",
            url = "https://icecast.stream.bbvms.com/omroepwest_radio",
            description = "Populaire hits, muziek en entertainment (Zuid-Holland).",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "concertzender-x-rated",
            name = "Concertzender X-Rated",
            url = "http://streams.greenhost.nl:8080/concertzenderlive",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("ambient", "avant-garde", "electronics", "experimental", "industrial")
        ),
        RadioStation(
            id = "haarlem-shuffle-flac",
            name = "Haarlem Shuffle FLAC",
            url = "https://stream.tbmp.nl:8000/haarlemshuffle.flac",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "OGG",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "keizerstad-radio-80s",
            name = "Keizerstad Radio 80s",
            url = "http://server-06.stream-server.nl:8800/",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("80s", "pop")
        ),
        RadioStation(
            id = "only-80-s-radio",
            name = "Only 80's Radio",
            url = "https://server-28.stream-server.nl:8850/stream",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("80s", "disco", "italo disco", "pop music")
        ),
        RadioStation(
            id = "groot-nieuws-radio",
            name = "Groot Nieuws Radio",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/GNR.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("christian", "christian music")
        ),
        RadioStation(
            id = "radio-10-80-s-hits",
            name = "Radio 10 80's Hits",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/TLPSTR20.mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80", "80s", "the best of 80s")
        ),
        RadioStation(
            id = "concertzender",
            name = "Concertzender",
            url = "http://streams.greenhost.nl:8080/live",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "intergalactic-fm-cybernetic-broadcasting-syst",
            name = "INTERGALACTIC FM - Cybernetic Broadcasting System",
            url = "https://radio.intergalactic.fm/1",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "classic-nl",
            name = "Classic NL",
            url = "https://classic.nl/streams/?s=main",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("classical", "classical music", "neoclassical")
        ),
        RadioStation(
            id = "pinguin-world-music",
            name = "Pinguin World Music",
            url = "https://samcloud.spacial.com/api/listen?sid=98570&m=sc&rid=174387",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "hardstyle-fm",
            name = "Hardstyle FM",
            url = "https://stream.laut.fm/hardstylefm",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hardstyle")
        ),
        RadioStation(
            id = "amsterdam-funk-channel-afc",
            name = "Amsterdam Funk Channel (AFC)",
            url = "https://stream.afc.fm/",
            description = "Nederlandstalige hits, levensliederen en piratenklassiekers.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "AAC+",
            genres = listOf("hollands", "funk")
        ),
        RadioStation(
            id = "concertzender-november-music",
            name = "Concertzender November Music",
            url = "http://streams.greenhost.nl:8080/novembermusic",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "sterren-nl",
            name = "Sterren.nl",
            url = "https://icecast.omroep.nl/radio2-sterrennl-mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "desizone",
            name = "DesiZone",
            url = "http://www.desizone.nl:8000/",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("international")
        ),
        RadioStation(
            id = "danceableradio",
            name = "DANCEableRADIO",
            url = "https://s14.myradiostream.com:19580/stream",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("brandnew", "classic 90s", "dance", "disco", "electronic", "edm radioshows")
        ),
        RadioStation(
            id = "concertzender-orient-express",
            name = "Concertzender Oriënt Express",
            url = "http://streams.greenhost.nl:8080/orientexpress",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("world music")
        ),
        RadioStation(
            id = "amorfm",
            name = "AmorFM",
            url = "http://media155.streampartner.nl:8068/live",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "npo-2",
            name = "NPO 2",
            url = "https://icecast.omroep.nl/radio2-bb-aac",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 64,
            codec = "AAC",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "concertzender-folk-it",
            name = "Concertzender Folk it!",
            url = "http://streams.greenhost.nl:8080/folkit",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("folk", "world music")
        ),
        RadioStation(
            id = "538-classics",
            name = "538 Classics",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/TLPSTR08.mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("00s", "10s", "90s", "dance smashes", "throwbacks")
        ),
        RadioStation(
            id = "pinguin-on-the-rocks",
            name = "Pinguin On the Rocks",
            url = "https://streams.pinguinradio.com/PinguinOnTheRocks192.mp3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("rock")
        ),
        RadioStation(
            id = "concertzender-jazznotjazz",
            name = "Concertzender Jazznotjazz",
            url = "http://streams.greenhost.nl:8080/jazznotjazz",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "hardcore-power-radio",
            name = "Hardcore Power Radio",
            url = "https://hardcorepower.beheerstream.nl/8012/stream",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("gabber")
        ),
        RadioStation(
            id = "80-s-alive",
            name = "80's Alive",
            url = "https://stream.80sa.live/80s-alive.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("1980s")
        ),
        RadioStation(
            id = "radio-gelderland",
            name = "Radio Gelderland",
            url = "https://d2od87akyl46nm.cloudfront.net/icecast/omroepgelderland/radiogelderland",
            description = "Nieuws, achtergronden en actualiteit.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("1035", "news", "public radio")
        ),
        RadioStation(
            id = "falcon-radio",
            name = "Falcon Radio",
            url = "http://server-16.stream-server.nl:8926/;",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "wgrv-fm",
            name = "WGRV.FM",
            url = "https://caster08.streampakket.com/proxy/wgrv/stream",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("boogie", "funk", "rb", "soul")
        ),
        RadioStation(
            id = "00s-alive",
            name = "00s Alive",
            url = "https://stream.00sa.live/00s-alive.aac",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("00s", "dance", "hits", "pop")
        ),
        RadioStation(
            id = "studio040",
            name = "Studio040",
            url = "https://stream.studio040.nl/studio040.mp3",
            description = "Populaire hits, muziek en entertainment (Noord Brabant).",
            group = RadioGroup.NL,
            bitrate = 160,
            codec = "MP3",
            genres = listOf("pop")
        ),
        RadioStation(
            id = "alternative-rock-radio",
            name = "Alternative Rock Radio",
            url = "https://25243.live.streamtheworld.com/KINK_SC",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("alternative rock", "rock")
        ),
        RadioStation(
            id = "concertzender-hard-bop",
            name = "Concertzender - Hard Bop",
            url = "http://streams.greenhost.nl:8080/hardbop",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hard bop")
        ),
        RadioStation(
            id = "delta-piraat",
            name = "Delta Piraat",
            url = "http://stream.deltafm.nl:8125/;",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("delta fm", "piraat")
        ),
    )

    private fun stationsNlBlock3(): List<RadioStation> = listOf(
        RadioStation(
            id = "concertzender-utrecht-muziek",
            name = "Concertzender Utrecht Muziek",
            url = "http://streams.greenhost.nl:8080/vredenburg",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "radio-078-synth",
            name = "Radio 078 Synth",
            url = "http://54.36.89.71:8151/stream",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("berlin school", "electronic", "synth")
        ),
        RadioStation(
            id = "intergalactic-fm-the-dream-machine",
            name = "INTERGALACTIC FM - The Dream Machine",
            url = "https://radio.intergalactic.fm/3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "magic-fm",
            name = "Magic FM",
            url = "https://stream.magicfm.nl/magicfm",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("classics", "non-stop")
        ),
        RadioStation(
            id = "ice-radio",
            name = "ICE RADIO",
            url = "https://stream.iceradio.nl/iceradiohq?ver=30283",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("rock")
        ),
        RadioStation(
            id = "efteling-kids-radio",
            name = "Efteling Kids Radio",
            url = "http://28983.live.streamtheworld.com:3690/TLPSTR07_SC",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("children", "kids")
        ),
        RadioStation(
            id = "simone-fm",
            name = "Simone FM",
            url = "https://stream.simone.nl/simone",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "rock")
        ),
        RadioStation(
            id = "christelijke-omroep",
            name = "Christelijke Omroep",
            url = "https://primastream1.primareclame.nl:11231/",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("christian")
        ),
        RadioStation(
            id = "groot-nieuws-radio-blijde-klanken",
            name = "Groot Nieuws Radio Blijde Klanken",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/GNRBK.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("christelijk", "kerk- en koormuziek", "non stop")
        ),
        RadioStation(
            id = "npo-blend",
            name = "NPO BLEND",
            url = "https://icecast.omroep.nl/npoblend-bb-mp3",
            description = "Urban hits, hiphop beats en hedendaagse r&b.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("hiphop", "npo", "public radio", "rb", "soul")
        ),
        RadioStation(
            id = "heuvellandexpress",
            name = "Heuvellandexpress",
            url = "https://server-28.stream-server.nl:8840/stream",
            description = "Populaire hits, muziek en entertainment (Limburg).",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "concertzender-wereldmuziek",
            name = "Concertzender Wereldmuziek",
            url = "http://streams.greenhost.nl:8080/wereldmuziek",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("world music")
        ),
        RadioStation(
            id = "concertzender-filmmuziek",
            name = "Concertzender Filmmuziek",
            url = "http://streams.greenhost.nl:8080/film",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("soundtrack")
        ),
        RadioStation(
            id = "trance-21",
            name = "TRANCE 21",
            url = "https://mscp3.live-streams.nl:8022/radio",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "90s-alive",
            name = "90s Alive",
            url = "https://stream.90sa.live/90s-alive.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("1990s")
        ),
        RadioStation(
            id = "freez-fm",
            name = "Freez FM",
            url = "https://stream.freezfm.nl/freezfm",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "rock")
        ),
        RadioStation(
            id = "iskc-rock-radio-rpo-recent-prog-only",
            name = "ISKC Rock Radio RPO (Recent Prog Only)",
            url = "https://mediaserv68.live-streams.nl:8012/RockRadio2",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("neo-progressive rock", "progressive rock")
        ),
        RadioStation(
            id = "sublime",
            name = "Sublime",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/SUBLIME.mp3?dist=sublime_website",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "radio-caroline-259-aac-96",
            name = "Radio Caroline 259 AAC 96",
            url = "https://happy.radiocaroline.nl/listen/classic_rock/radio96.acc",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC",
            genres = listOf("classic rock")
        ),
        RadioStation(
            id = "piraten-fm-3",
            name = "Piraten.FM - 3",
            url = "https://piraten.fm/top/3",
            description = "Nederlandstalige hits, levensliederen en piratenklassiekers.",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("etherpiraten", "geheimezender", "piraten", "piratenhits")
        ),
        RadioStation(
            id = "alleen-klassiek",
            name = "Alleen Klassiek",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/SERVICE06.mp3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("klassiek")
        ),
        RadioStation(
            id = "waterstad-fm",
            name = "Waterstad FM",
            url = "https://stream.waterstadfm.nl/waterstadfm",
            description = "Populaire hits, muziek en entertainment (Friesland).",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "candelight",
            name = "Candelight",
            url = "https://22323.live.streamtheworld.com/CANDLELIGHT_SC",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "deep-dance-radio",
            name = "Deep Dance Radio",
            url = "https://cast1.torontocast.com:2205/stream",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("dance")
        ),
        RadioStation(
            id = "radio-538-dance-department",
            name = "Radio 538 Dance Department",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/TLPSTR01aac.m3u8",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("dance")
        ),
        RadioStation(
            id = "pinguin-pop",
            name = "Pinguin Pop",
            url = "https://samcloud.spacial.com/api/listen?sid=98586&m=sc&rid=174409",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pinguinradio", "pop")
        ),
        RadioStation(
            id = "soulshow-radio",
            name = "Soulshow Radio",
            url = "https://icecast-soulshow-cdp.triple-it.nl/soulshow_128.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "pinguin-groove",
            name = "Pinguin Groove",
            url = "https://samcloud.spacial.com/api/listen?sid=98587&m=sc&rid=174412",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "kerstradio-nl",
            name = "Kerstradio.nl",
            url = "https://mediacp.audiostreamen.nl:8168/stream",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "groot-nieuws-radio-non-stop",
            name = "Groot Nieuws Radio Non-Stop",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/GNRNONSTOP.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("non-stop", "worship")
        ),
        RadioStation(
            id = "pure-lounge-radio",
            name = "Pure Lounge Radio",
            url = "https://mscp4.live-streams.nl:8142/lounge.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "q-music",
            name = "Q-Music",
            url = "https://icecast-qmusicnl-cdp.triple-it.nl/Qmusic_nl_live_high.aac?aw_0_1st.playerId=redirect",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 95,
            codec = "AAC+",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "new-dance-radio",
            name = "New Dance Radio",
            url = "https://modspeedy.radioca.st/stream2",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("dance")
        ),
        RadioStation(
            id = "radio-olympia-100-piratenhits-en-nederlandsta",
            name = "Radio Olympia - 100% Piratenhits en Nederlandstalige muziek",
            url = "https://streams.olympia-streams.nl/olympia",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "concertzender-nieuwe-muziek",
            name = "Concertzender Nieuwe Muziek",
            url = "http://streams.greenhost.nl:8080/nieuwemuziek",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("adult contemporary")
        ),
        RadioStation(
            id = "frenchcore24fm-radio",
            name = "FRENCHCORE24FM Radio",
            url = "https://a8.asurahosting.com:7890/radio.mp3",
            description = "Populaire hits, muziek en entertainment (Zuid-Holland).",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("frenchcore")
        ),
        RadioStation(
            id = "rtv-noord",
            name = "RTV Noord",
            url = "https://media.rtvnoord.nl/icecast/rtvnoord/radio",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("groningen", "local radio", "stad en ommeland")
        ),
        RadioStation(
            id = "538-classics-aac",
            name = "538 Classics AAC",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/TLPSTR08AAC.aac",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("00s", "10s", "90s", "dance", "throwbacks")
        ),
        RadioStation(
            id = "538-90s-aac",
            name = "538 90s AAC",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/TLPSTR21AAC.aac",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("90s", "dance", "hits")
        ),
        RadioStation(
            id = "concertzender-raakvlakken",
            name = "Concertzender Raakvlakken",
            url = "http://streams.greenhost.nl:8080/raakvlakken",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "npo-radio5",
            name = "NPO Radio5",
            url = "https://icecast.omroep.nl/radio5-bb-aac",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 64,
            codec = "AAC",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "sky-lovesongs",
            name = "Sky LoveSongs",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/SRGSTR03.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("love songs")
        ),
        RadioStation(
            id = "candlelight",
            name = "Candlelight",
            url = "https://22713.live.streamtheworld.com/CANDLELIGHT_SC",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "extra-gold",
            name = "Extra Gold",
            url = "http://extragold.stream-server.nl/stream?type=http&nocache=124795",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("60s", "70s", "80s", "goldies")
        ),
        RadioStation(
            id = "538-party-mp3-stream",
            name = "538 Party (MP3 Stream)",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/TLPSTR16.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "riverside-radio",
            name = "Riverside Radio",
            url = "https://stream.and-stuff.nl:8443/riverside",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 2000,
            codec = "OGG",
            genres = listOf("misc")
        ),
        RadioStation(
            id = "iskc-hardrock-channel-speler",
            name = "ISKC Hardrock Channel Speler",
            url = "https://mediaserv68.live-streams.nl:8012/HardRockChannel",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("hard rock")
        ),
        RadioStation(
            id = "fantasy-italo-radio",
            name = "Fantasy Italo Radio",
            url = "https://italo.live-streams.nl:8000/stream",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "omroep-zeeland-radio",
            name = "Omroep Zeeland Radio",
            url = "https://d3isaxd2t6q8zm.cloudfront.net/icecast/omroepzeeland/omroepzeeland_radio",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classics", "folk", "local news", "pop", "regional", "regional radio")
        ),
        RadioStation(
            id = "qmusic-90-s-00-s",
            name = "Qmusic 90's & 00's",
            url = "https://stream.qmusic.nl/90s-00s/aaclow",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("00s", "90s", "hits")
        ),
        RadioStation(
            id = "iskc-rock-radio-xxl",
            name = "ISKC Rock Radio XXL",
            url = "http://mediaserv68.live-streams.nl:8012/XXL",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("rock")
        ),
        RadioStation(
            id = "blackwwod-fm",
            name = "Blackwwod FM",
            url = "http://server-24.stream-server.nl:8326/stream",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("00s", "80s", "90s", "hits")
        ),
        RadioStation(
            id = "slam-juize",
            name = "SLAM! Juize",
            url = "https://stream.slam.nl/WEB09_MP3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "nixxfm",
            name = "NixxFM",
            url = "https://mediacp.shoutcastradio.nl:8002/NixxFM.m3u",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("00s", "80s", "90s", "dance", "hollands", "pop")
        ),
        RadioStation(
            id = "radio-dance-90s-dance-music",
            name = "radio.DANCE 90s dance music",
            url = "https://radiodance.streamingmedia.it/audio.aac",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 321,
            codec = "AAC+",
            genres = listOf("1990s", "90s", "90s dance", "club dance", "dance", "dance music")
        ),
        RadioStation(
            id = "sunrisefm",
            name = "SunriseFM",
            url = "http://stream.sunrisefm.nl:9600/",
            description = "Nederlandstalige hits, levensliederen en piratenklassiekers.",
            group = RadioGroup.NL,
            bitrate = 131,
            codec = "MP3",
            genres = listOf("bollywood", "hollands", "hindi", "surinam", "urdu")
        ),
        RadioStation(
            id = "candlelight-radio",
            name = "Candlelight Radio",
            url = "https://candlelight.nl/candlelight.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("easy listening", "romantic")
        ),
        RadioStation(
            id = "christmas-hits-radio-nl",
            name = "Christmas Hits Radio NL",
            url = "https://stream06.dotpoint.nl:8006/stream",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("season", "seasonal", "kerst", "xmas rock")
        ),
        RadioStation(
            id = "radio-maria-nederland",
            name = "Radio Maria Nederland",
            url = "https://stream.radiomaria.nl/mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 160,
            codec = "MP3",
            genres = listOf("catholic", "catholic talk", "christian")
        ),
        RadioStation(
            id = "cool-dance-radio",
            name = "Cool Dance Radio",
            url = "https://stream.cooldanceradio.com/stream1/stream.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("cdr", "downtempo", "happy", "ibiza", "melodic house", "new music")
        ),
        RadioStation(
            id = "dance-fm",
            name = "Dance.FM",
            url = "https://streams.bigfm.de/bigfm-dance-64-aac",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("dance")
        ),
        RadioStation(
            id = "radion-veronica-top-1000-allertijden",
            name = "Radion Veronica Top 1000 AllerTijden",
            url = "https://28973.live.streamtheworld.com/WEB06_AAC.aac",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "olympia-radio",
            name = "Olympia Radio",
            url = "http://streams.olympia-radio.nl/olympia",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("piratenhits")
        ),
        RadioStation(
            id = "radio-unique-fm-hi-res",
            name = "RADIO UNIQUE FM /HI-RES",
            url = "https://hilversumdrie.beheerstream.nl/8038/stream",
            description = "Nederlandstalige hits, levensliederen en piratenklassiekers.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "AAC+",
            genres = listOf("adult contemporary", "hollands", "new country", "pop", "tipparade", "top40")
        ),
        RadioStation(
            id = "goud-van-oud",
            name = "Goud van Oud",
            url = "http://server-23.stream-server.nl:8118/stream",
            description = "Populaire hits, muziek en entertainment (Rotterdam).",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "concertzender-solta-a-franga",
            name = "Concertzender Solta a Franga",
            url = "http://streams.greenhost.nl:8080/slotaafranga",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("world music")
        ),
        RadioStation(
            id = "radio-monique-918",
            name = "RADIO MONIQUE 918",
            url = "https://radiomonique918.radioca.st/stream",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("offshore radio", "oldies")
        ),
        RadioStation(
            id = "hot-radio-hits",
            name = "Hot Radio Hits",
            url = "https://server-67.stream-server.nl:8400/",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "glow-fm",
            name = "Glow FM",
            url = "https://stream.glowfm.nl/glowfm.mp3",
            description = "Populaire hits, muziek en entertainment (Eindhoven).",
            group = RadioGroup.NL,
            bitrate = 160,
            codec = "MP3",
            genres = listOf("pop")
        ),
        RadioStation(
            id = "intergalactic-fm-cbs-tv",
            name = "Intergalactic FM | CBS TV",
            url = "https://intergalactic.tv/live/smil:tv.smil/playlist.m3u8",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 1692,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "kick-radio-80s-90s-hits",
            name = "Kick Radio - 80s & 90s Hits",
            url = "https://live.onlineradiostreaming.nl/kick",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("1980s", "1990s")
        ),
        RadioStation(
            id = "radio-10-disco-classics",
            name = "Radio 10 Disco Classics",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/TLPSTR23.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("disco", "disco funk", "euro disco")
        ),
        RadioStation(
            id = "ah-fm-electronic-dance-music-trance",
            name = "AH.FM: Electronic Dance Music | Trance",
            url = "https://eu.ah.fm/live",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("electronic", "trance")
        ),
        RadioStation(
            id = "4ever49radio",
            name = "4ever49radio",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/4EVER49.mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("70s", "80s", "90s")
        ),
        RadioStation(
            id = "radio-noordvaarder-healing-wellness",
            name = "Radio Noordvaarder Healing Wellness",
            url = "http://www1.radionoordvaarder.nl:8300/;",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("instrumental", "new age")
        ),
        RadioStation(
            id = "brightfm-kids",
            name = "BrightFM Kids",
            url = "http://str1.hollanddata.eu:8020/;",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("christian", "kids")
        ),
        RadioStation(
            id = "npo-klassiek",
            name = "NPO Klassiek",
            url = "https://icecast.omroep.nl/radio4-eigentijdsfb-mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "piratenpower",
            name = "Piratenpower",
            url = "https://stream.piratenpower.nl:8010/stream",
            description = "Nederlandstalige hits, levensliederen en piratenklassiekers.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("country music", "duits", "hollands")
        ),
        RadioStation(
            id = "jamm-fm-amsterdam",
            name = "Jamm FM Amsterdam",
            url = "https://ats.jammfm.nl/stream320.php",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "classicnl-mind-radio",
            name = "Classicnl Mind Radio",
            url = "https://classic.nl/streams/?s=mindradio",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("calm", "chillout", "new age", "relax", "smooth lounge")
        ),
        RadioStation(
            id = "radioachterhoek-nl",
            name = "Radioachterhoek.nl",
            url = "https://stream.radioachterhoek.nl/index.html?sid=1",
            description = "Populaire hits, muziek en entertainment (Gelderland).",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("english", "folk", "schlager", "volksmusik")
        ),
        RadioStation(
            id = "classicnl-soundtracks",
            name = "Classicnl Soundtracks",
            url = "https://classic.nl/streams/?s=soundtracks",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "radio-noordvaarder-healing",
            name = "Radio Noordvaarder Healing",
            url = "http://www1.radionoordvaarder.nl:8500/;",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("instrumental", "new age")
        ),
        RadioStation(
            id = "wild-fm",
            name = "WILD FM",
            url = "https://stream.wildfm.nl/wildfm.mp3",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("dance", "pop", "rock", "urban")
        ),
        RadioStation(
            id = "concertzender-radiophonics",
            name = "Concertzender Radiophonics",
            url = "http://streams.greenhost.nl:8080/radiophonics",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "classic-nl-original",
            name = "Classic nl original",
            url = "https://stream.classic.nl/classicnl.mp3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("classic", "classical")
        ),
        RadioStation(
            id = "concertgebouworkest-webradio",
            name = "Concertgebouworkest Webradio",
            url = "https://i2.cdn.jetstre.am:8000/sz=RCOLiveWebradio=mp3-192?token=574b9ab1904fb5420aa2eaeae31feff2&time=6703887c",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "all-day-jazz",
            name = "All Day Jazz",
            url = "https://mediaserv73.live-streams.nl:8027/stream",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "radio-sputnik",
            name = "Radio Sputnik",
            url = "http://radiosputnik.nl:8002/flac",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 0,
            codec = "OGG",
            genres = listOf("electronic", "house", "techno", "underground")
        ),
        RadioStation(
            id = "247spice-radio-amsterdam",
            name = "247Spice Radio Amsterdam",
            url = "https://stream.247streaming.live/247spice.mp3",
            description = "Nederlandstalige hits, levensliederen en piratenklassiekers.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("hollands")
        ),
        RadioStation(
            id = "radio-509-hilversum",
            name = "Radio 509 Hilversum",
            url = "http://22603.live.streamtheworld.com:3690/RADIO509AAC_SC",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("community radio", "hilversum")
        ),
        RadioStation(
            id = "team-fm-twente",
            name = "Team FM Twente",
            url = "https://audiostreamen.nl/twente",
            description = "Populaire hits, muziek en entertainment (Twente).",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "pyro-tec-retro",
            name = "Pyro-Tec Retro",
            url = "https://stream.zeno.fm/nqtl8hjdqzxvv",
            description = "Non-stop dance, clubhits en elektronische beats.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("club dance", "dance", "electronic", "eurodance", "house", "techno")
        ),
        RadioStation(
            id = "80-s-hitradio",
            name = "80's Hitradio",
            url = "https://s22.myradiostream.com/7728/listen.mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("80s")
        ),
        RadioStation(
            id = "epic-prog-radio",
            name = "Epic Prog Radio",
            url = "https://fra-pioneer08.dedicateware.com:3255/stream",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "classic-nl-mind-radio",
            name = "classic nl mind radio",
            url = "https://stream.classic.nl/classicnl-mindradio.mp3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.NL,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("classic hits", "classical", "opera", "opera mind")
        ),
        RadioStation(
            id = "razo-amsterdam",
            name = "RaZO Amsterdam",
            url = "https://s42.myradiostream.com/33512/listen.mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "twr-nl-richt-je-hart-op-god",
            name = "TWR.NL - Richt je hart op God",
            url = "https://twrnl.out.airtime.pro:8000/twrnl_a",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("christian")
        ),
        RadioStation(
            id = "concertzender-crosslinks",
            name = "Concertzender Crosslinks",
            url = "http://streams.greenhost.nl:8080/pop",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop")
        ),
        RadioStation(
            id = "brightfamilyradio",
            name = "BrightFamilyRadio",
            url = "http://str1.hollanddata.eu:8006/;",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("christian")
        ),
        RadioStation(
            id = "reformatorische-omroep-radio-2",
            name = "Reformatorische Omroep Radio 2",
            url = "http://ro2.reformatorischeomroep.nl:8003/live",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "radio-rijnmond-extra",
            name = "Radio Rijnmond Extra",
            url = "https://d2e9xgjjdd9cr5.cloudfront.net/icecast/rijnmond/radio-extra-mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("sport")
        ),
        RadioStation(
            id = "alles-plat",
            name = "Alles Plat",
            url = "https://mediacdn.rtvoost.nl/icecast/rtvoost/alles-plat-mp3",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("regionaal")
        ),
        RadioStation(
            id = "iskc-extreme-metal",
            name = "ISKC Extreme Metal",
            url = "https://mediaserv68.live-streams.nl:8012/ExtremeMetal",
            description = "Populaire hits, muziek en entertainment (Rotterdam).",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("metal rock")
        ),
        RadioStation(
            id = "hitzzz-das-radio",
            name = "Hitzzz das radio",
            url = "https://stream.hitzzz.nl/hitzzz",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "oldskoolradio",
            name = "Oldskoolradio",
            url = "https://caster08.streampakket.com/proxy/arjanhoo?mp=/stream",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.NL,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("1980s hits", "70s", "disco", "disco funk", "soul")
        ),
        RadioStation(
            id = "calypso-am-675",
            name = "Calypso AM 675",
            url = "http://178.19.116.3:8016/stream",
            description = "Populaire hits, muziek en entertainment.",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("polka", "schlager")
        ),
        RadioStation(
            id = "pure-classix-radio",
            name = "Pure Classix Radio",
            url = "http://mscp4.live-streams.nl:8140/live.mp3",
            description = "Populaire hits, muziek en entertainment (Zeeland).",
            group = RadioGroup.NL,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic hits 60s 70a 80s")
        ),
    )

    private fun stationsGbBlock1(): List<RadioStation> = listOf(
        RadioStation(
            id = "bbc-news",
            name = "BBC News",
            url = "http://as-hls-ww-live.akamaized.net/pool_53367543/live/ww/bbc_sounds_news/bbc_sounds_news.isml/bbc_sounds_news-audio%3d128000.norewind.m3u8",
            description = "Non-stop BBC-nieuws",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "HLS/AAC",
            genres = listOf("news")
        ),
        RadioStation(
            id = "bbc-radio-1",
            name = "BBC Radio 1",
            url = "http://a.files.bbci.co.uk/ms6/live/3441A116-B12E-4D2F-ACA8-C1984642FA4B/audio/simulcast/hls/nonuk/pc_hd_abr_v2/ak/bbc_radio_one.m3u8",
            description = "Populaire pop- en hitszender",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "HLS/AAC",
            genres = listOf("entertainment", "europe", "music", "pop", "pop rock", "rock")
        ),
        RadioStation(
            id = "bbc-radio-1-dance",
            name = "BBC Radio 1 Dance",
            url = "http://as-hls-ww-live.akamaized.net/pool_62063831/live/ww/bbc_radio_one_dance/bbc_radio_one_dance.isml/bbc_radio_one_dance-audio%3d128000.norewind.m3u8",
            description = "Dance en elektronische muziek",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "HLS/AAC",
            genres = listOf("dance", "pop")
        ),
        RadioStation(
            id = "bbc-radio-1xtra",
            name = "BBC Radio 1Xtra",
            url = "http://as-hls-ww-live.akamaized.net/pool_92079267/live/ww/bbc_1xtra/bbc_1xtra.isml/bbc_1xtra-audio%3d128000.norewind.m3u8",
            description = "Urban, hiphop en grime",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "HLS/AAC",
            genres = listOf("black music", "pop")
        ),
        RadioStation(
            id = "bbc-radio-2",
            name = "BBC Radio 2",
            url = "http://as-hls-ww-live.akamaized.net/pool_74208725/live/ww/bbc_radio_two/bbc_radio_two.isml/bbc_radio_two-audio%3d128000.norewind.m3u8",
            description = "Grootste Britse popzender",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "HLS/AAC",
            genres = listOf("adult contemporary")
        ),
        RadioStation(
            id = "bbc-radio-3",
            name = "BBC Radio 3",
            url = "http://as-hls-ww-live.akamaized.net/pool_23461179/live/ww/bbc_radio_three/bbc_radio_three.isml/bbc_radio_three-audio=320000.norewind.m3u8",
            description = "Klassieke muziek en cultuur",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "HLS/AAC",
            genres = listOf("arts", "classical", "culture", "drama", "jazz", "opera", "world music")
        ),
        RadioStation(
            id = "bbc-radio-3-unwind",
            name = "BBC Radio 3 Unwind",
            url = "http://as-hls-ww-live.akamaized.net/pool_30624046/live/ww/bbc_radio_three_unwind/bbc_radio_three_unwind.isml/bbc_radio_three_unwind-audio%3d128000.norewind.m3u8",
            description = "Rustige klassieke muziek",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "HLS/AAC",
            genres = listOf("classical", "relax", "unwind")
        ),
        RadioStation(
            id = "bbc-radio-4",
            name = "BBC Radio 4",
            url = "http://as-hls-ww-live.akamaized.net/pool_55057080/live/ww/bbc_radio_fourfm/bbc_radio_fourfm.isml/bbc_radio_fourfm-audio=320000.norewind.m3u8",
            description = "Nieuws, drama en documentaires",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "HLS/AAC",
            genres = listOf("comedy", "drama", "news", "talk")
        ),
        RadioStation(
            id = "bbc-radio-4-extra",
            name = "BBC Radio 4 Extra",
            url = "http://as-hls-ww-live.akamaized.net/pool_26173715/live/ww/bbc_radio_four_extra/bbc_radio_four_extra.isml/bbc_radio_four_extra-audio%3d128000.norewind.m3u8",
            description = "Archief: hoorspelen en comedy",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "HLS/AAC",
            genres = listOf("comedy", "drama", "entertainment")
        ),
        RadioStation(
            id = "bbc-radio-5-live",
            name = "BBC Radio 5 Live",
            url = "http://as-hls-ww-live.akamaized.net/pool_89021708/live/ww/bbc_radio_five_live/bbc_radio_five_live.isml/bbc_radio_five_live-audio%3d128000.norewind.m3u8",
            description = "Nieuws en live sport",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "HLS/AAC",
            genres = listOf("news", "sports", "talk")
        ),
        RadioStation(
            id = "bbc-radio-6-music",
            name = "BBC Radio 6 Music",
            url = "http://as-hls-ww-live.akamaized.net/pool_81827798/live/ww/bbc_6music/bbc_6music.isml/bbc_6music-audio%3d320000.norewind.m3u8",
            description = "Alternatief en muziekgeschiedenis",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "HLS/AAC",
            genres = listOf("alternative", "blues", "dance", "eclectic", "electronic", "experimental", "funk", "grime", "hip hop", "house", "indie", "jazz", "metal", "pop", "punk", "r&b", "reggae", "rock", "ska", "soul", "techno", "world")
        ),
        RadioStation(
            id = "bbc-world-service",
            name = "BBC World Service",
            url = "https://stream.live.vc.bbcmedia.co.uk/bbc_world_service",
            description = "Wereldwijde nieuwszender van de BBC.",
            group = RadioGroup.GB,
            bitrate = 56,
            codec = "MP3",
            genres = listOf("bbc")
        ),
        RadioStation(
            id = "british-comedy-1",
            name = "British Comedy 1",
            url = "http://streaming04.liveboxstream.uk:8077/stream",
            description = "Britse humor en comedy shows.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("comedy", "old time radio", "otr", "radio shows")
        ),
        RadioStation(
            id = "capital-dance",
            name = "Capital Dance",
            url = "https://icecast.thisisdax.com/CapitalDanceMP3",
            description = "Britse dance en elektronische hits.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dance", "dance music", "edm", "electronic dance music")
        ),
        RadioStation(
            id = "capital-fm-london",
            name = "Capital FM London",
            url = "https://media-ice.musicradio.com/CapitalMP3",
            description = "Populaire Britse hitzender uit Londen.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop")
        ),
        RadioStation(
            id = "classic-fm-at-the-movies",
            name = "Classic FM at the Movies",
            url = "https://media-sov.musicradio.com/ClassicFM-M-Movies",
            description = "Filmmuziek via Classic FM.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("classical", "film score", "movies")
        ),
        RadioStation(
            id = "classic-fm-uk",
            name = "Classic FM UK",
            url = "https://ice-the.musicradio.com/ClassicFMMP3",
            description = "Bekende Britse zender voor klassiek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "danceradiouk-dance-uk",
            name = "DanceRadioUK - Dance UK",
            url = "http://uk2.internet-radio.com:8024/stream",
            description = "Britse zender voor dancemuziek.",
            group = RadioGroup.GB,
            bitrate = 32,
            codec = "AAC+",
            genres = listOf("dance", "house", "trance")
        ),
        RadioStation(
            id = "gold",
            name = "Gold",
            url = "https://media-ssl.musicradio.com/GoldMP3",
            description = "Britse zender voor gouden ouwen.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic hits", "national", "oldies", "public radio", "variety")
        ),
        RadioStation(
            id = "heart-80s",
            name = "Heart 80s",
            url = "https://media-ssl.musicradio.com/Heart80sMP3",
            description = "Non-stop hits uit de jaren 80.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "national", "pop", "public radio", "variety")
        ),
        RadioStation(
            id = "heart-london-106-2-mp3",
            name = "Heart London 106.2 [MP3]",
            url = "https://ice-sov.musicradio.com/HeartLondonMP3",
            description = "Bekende feelgood popzender uit Londen.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("commercial", "hot adult contemporary", "london")
        ),
        RadioStation(
            id = "jazz-london-radio",
            name = "Jazz London Radio",
            url = "https://radio.canstream.co.uk:8075/live.mp3",
            description = "Jazzmuziek vanuit de Britse hoofdstad.",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "lbc-london-news",
            name = "LBC London News",
            url = "https://media-ice.musicradio.com/LBC1152",
            description = "Nieuws uit en voor Londen.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("news")
        ),
        RadioStation(
            id = "lbc-radio",
            name = "LBC Radio",
            url = "https://media-sov.musicradio.com/LBC973MP3Low",
            description = "Commerciële nieuws- en praatzender.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("political talk")
        ),
        RadioStation(
            id = "london-soul-radio",
            name = "London Soul Radio",
            url = "https://londonsoulradio.out.airtime.pro:8000/londonsoulradio_a",
            description = "Soulmuziek uit Londen.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("boogie woogie", "disco", "funk", "gospel", "groove", "jazz", "rare groove", "rnb", "slow jams", "slow jamz", "smooth jazz", "soul", "soulful house")
        ),
        RadioStation(
            id = "radio-caroline",
            name = "Radio Caroline",
            url = "http://78.129.202.200:8040/;",
            description = "Legendarische Britse zeezender.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("country", "pop", "rock")
        ),
        RadioStation(
            id = "radio-x",
            name = "Radio X",
            url = "https://media-the.musicradio.com/RadioXUK",
            description = "Britse zender voor alternatieve rock.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("indie", "pop")
        ),
        RadioStation(
            id = "smooth-chill",
            name = "Smooth Chill",
            url = "https://media-ssl.musicradio.com/ChillMP3",
            description = "Relaxte downtempo en chillout muziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("chillout", "national", "public radio", "smooth", "variety")
        ),
        RadioStation(
            id = "smooth-radio",
            name = "Smooth Radio",
            url = "https://media-the.musicradio.com/SmoothEastMids",
            description = "Relaxte pop en soul klassiekers.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("easy listening", "smooth", "soft music")
        ),
        RadioStation(
            id = "bbc-afrique-radio",
            name = "BBC Afrique Radio",
            url = "https://a.files.bbci.co.uk/media/live/manifesto/audio/simulcast/hls/nonuk/sbr_low/ak/bbc_afrique_radio.m3u8",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 101,
            codec = "AAC+",
            genres = listOf("africa", "afrique", "news", "talk")
        ),
        RadioStation(
            id = "bbc-news-hd-720p",
            name = "BBC News HD (720P)",
            url = "https://vs-hls-push-ww-live.akamaized.net/x=4/i=urn:bbc:pips:service:bbc_news_channel_hd/t=3840/v=pv14/b=5070016/main.m3u8",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("england", "english", "london", "news", "uk", "world news")
        ),
        RadioStation(
            id = "bbc-arabic-radio",
            name = "BBC Arabic Radio",
            url = "https://a.files.bbci.co.uk/media/live/manifesto/audio/simulcast/hls/nonuk/sbr_low/ak/bbc_arabic_radio.m3u8",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 101,
            codec = "AAC+",
            genres = listOf("arabic", "news", "talk")
        ),
        RadioStation(
            id = "virgin-radio-chilled",
            name = "Virgin Radio Chilled",
            url = "https://radio.virginradio.co.uk/stream-chilled?aw_0_1st.platform=vr-web",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "lbc-uk",
            name = "LBC UK",
            url = "https://media-ice.musicradio.com/LBCUK",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("news talk", "talk")
        ),
        RadioStation(
            id = "tmm-1",
            name = "TMM 1",
            url = "https://listen-msmn.sharp-stream.com/nme1.mp3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("alternative", "alternative rock", "garage", "indie", "indie pop", "indie rock")
        ),
        RadioStation(
            id = "lbc-london-national-stream",
            name = "LBC London (National stream)",
            url = "https://media-ice.musicradio.com/LBCUKMP3Low",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("news", "talk")
        ),
        RadioStation(
            id = "heart-70s",
            name = "Heart 70s",
            url = "https://media-ssl.musicradio.com/Heart70sMP3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("70s", "national", "pop", "public radio", "variety")
        ),
        RadioStation(
            id = "classic-fm",
            name = "Classic FM",
            url = "https://media-ice.musicradio.com/ClassicFMMP3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic fm", "classical")
        ),
        RadioStation(
            id = "heart-dance",
            name = "Heart Dance",
            url = "https://media-ssl.musicradio.com/HeartDanceMP3",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dance", "national", "pop", "public radio", "variety")
        ),
        RadioStation(
            id = "heart-90s",
            name = "Heart 90s",
            url = "https://media-ssl.musicradio.com/Heart90sMP3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("90s", "national", "pop", "public radio", "variety")
        ),
        RadioStation(
            id = "tmm-2",
            name = "TMM 2",
            url = "https://listen-msmn.sharp-stream.com/nme2.mp3",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("alternative", "hiphop", "electronic")
        ),
        RadioStation(
            id = "classic-fm-relax",
            name = "Classic FM Relax",
            url = "https://media-the.musicradio.com/ClassicFM-M-Relax",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "radiox-uk",
            name = "RadioX UK",
            url = "https://icecast.thisisdax.com/RadioXUKMP3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "virgin-radio-uk",
            name = "Virgin Radio UK",
            url = "https://radio.virginradio.co.uk/stream",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("00s", "80s", "90s", "information", "news", "pop")
        ),
        RadioStation(
            id = "lbc-london-london-stream-aac",
            name = "LBC London (London stream) AAC",
            url = "https://media-sov.musicradio.com/LBCLondon",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("london", "news", "talk")
        ),
        RadioStation(
            id = "heart-uk",
            name = "Heart UK",
            url = "https://media-ice.musicradio.com/HeartUKMP3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("adult contemporary", "national", "pop", "public radio", "variety")
        ),
        RadioStation(
            id = "best-smooth-jazz-uk",
            name = "BEST SMOOTH JAZZ - UK",
            url = "http://64.95.243.43:8002/stream",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "lbc-london-london-stream-mp3",
            name = "LBC London (London stream) MP3",
            url = "https://media-ice.musicradio.com/LBCLondonMP3Low",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("london", "news", "talk")
        ),
        RadioStation(
            id = "techno-fm",
            name = "Techno.FM",
            url = "http://stream.techno.fm/radio.mp3",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("techno")
        ),
        RadioStation(
            id = "love-radio-only-love-songs-70s80s90s",
            name = "LOVE.radio Only Love Songs 70s80s90s",
            url = "https://loveradio.streamingmedia.it/england",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 194,
            codec = "AAC+",
            genres = listOf("love", "love songs", "lovesongs", "romantic")
        ),
        RadioStation(
            id = "different-drumz-dnb-radio",
            name = "Different Drumz DnB Radio",
            url = "http://andromeda.shoutca.st:8031/",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "radio-x-manchester",
            name = "Radio X Manchester",
            url = "https://media-the.musicradio.com/RadioXManchester",
            description = "Britse radiozender met muziek en entertainment (North West).",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "gbnews",
            name = "GBNews",
            url = "https://listen-gbnews.sharp-stream.com/gbnews.mp3",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("news", "news talk", "talk")
        ),
        RadioStation(
            id = "chillout-ibiza-fm",
            name = "Chillout Ibiza FM",
            url = "https://edge3.peta.live365.net/b05055_128mp3",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("chillout", "relaxing")
        ),
        RadioStation(
            id = "exclusively-dire-straits",
            name = "Exclusively Dire Straits",
            url = "https://streaming.exclusive.radio/er/direstraits/icecast.audio",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("rock")
        ),
        RadioStation(
            id = "smooth-radio-london-102-2",
            name = "Smooth Radio London 102.2",
            url = "https://media-the.musicradio.com/SmoothLondonMP3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("adult contemporary", "middle of the road")
        ),
        RadioStation(
            id = "bbc-world-service-for-east-asia",
            name = "BBC World Service for East Asia",
            url = "https://stream.live.vc.bbcmedia.co.uk/bbc_world_service_east_asia",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 56,
            codec = "MP3",
            genres = listOf("news")
        ),
        RadioStation(
            id = "gold-am-1548-london",
            name = "Gold AM 1548 London",
            url = "https://media-ice.musicradio.com/GoldMP3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic hits", "london", "oldies")
        ),
        RadioStation(
            id = "radio-seva-novgorodsev",
            name = "Радио Сева (Radio Seva Novgorodsev)",
            url = "https://seva.ru/radio/stream",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("rock", "talk")
        ),
        RadioStation(
            id = "bbc-somali-radio",
            name = "BBC Somali Radio",
            url = "https://a.files.bbci.co.uk/media/live/manifesto/audio/simulcast/hls/nonuk/sbr_low/ak/bbc_somali_radio.m3u8",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 101,
            codec = "AAC+",
            genres = listOf("news", "somali", "talk")
        ),
        RadioStation(
            id = "radio-x-london-mp3",
            name = "Radio X London (MP3)",
            url = "https://media-the.musicradio.com/RadioXLondonMP3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "truckersfm",
            name = "TruckersFM",
            url = "https://radio.truckers.fm/",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop music", "top40", "variety")
        ),
        RadioStation(
            id = "heart",
            name = "Heart",
            url = "https://media-the.musicradio.com/HeartNorthLancsCumbria",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("oldies", "pop", "public radio", "variety")
        ),
        RadioStation(
            id = "naim-jazz",
            name = "Naim Jazz",
            url = "http://mscp3.live-streams.nl:8340/jazz-high.aac",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "AAC",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "dance-uk-radio-danceradiouk",
            name = "Dance UK Radio danceradiouk",
            url = "http://51.89.148.171:8022/stream",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("club", "dance", "house", "trance")
        ),
        RadioStation(
            id = "chill",
            name = "Chill",
            url = "https://media-ice.musicradio.com/ChillMP3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "linn-jazz",
            name = "Linn Jazz",
            url = "http://radio.linn.co.uk:8000/autodj",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "nts-radio-1",
            name = "NTS Radio 1",
            url = "https://stream-relay-geo.ntslive.net/stream",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("community radio", "dj sets", "eclectic", "freeform")
        ),
        RadioStation(
            id = "exclusively-supertramp",
            name = "Exclusively Supertramp",
            url = "https://streaming.exclusive.radio/er/supertramp/icecast.audio",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("rock")
        ),
        RadioStation(
            id = "linn-classical",
            name = "Linn Classical",
            url = "http://radio.linn.co.uk:8004/autodj",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "radio-caroline-aac-96-kbps",
            name = "Radio Caroline AAC 96 kbps",
            url = "http://78.129.202.200:8030/;",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.GB,
            bitrate = 104,
            codec = "AAC+",
            genres = listOf("rock")
        ),
        RadioStation(
            id = "lbc-news",
            name = "LBC News",
            url = "https://media-ssl.musicradio.com/LBCNewsUK",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("london", "news", "uk")
        ),
        RadioStation(
            id = "1mix-edm-radio",
            name = "1Mix EDM Radio",
            url = "http://fr1.1mix.co.uk:8060/",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("electronic", "trance")
        ),
        RadioStation(
            id = "radio-caroline-flashback",
            name = "Radio Caroline Flashback",
            url = "http://sc2.radiocaroline.net:10558/;",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("60s", "70s", "pop", "pop rock")
        ),
        RadioStation(
            id = "nonstopplay-dance-radio",
            name = "NonStopPlay Dance Radio",
            url = "http://stream.nonstopplay.co.uk/nsp-192k-mp3",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("dance")
        ),
        RadioStation(
            id = "britcom-2-pumpkin-fm",
            name = "BritCom 2 - Pumpkin FM",
            url = "https://cast2.asurahosting.com/proxy/britcom2/stream",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("british comedy", "comedy", "old time radio")
        ),
        RadioStation(
            id = "weymouth-rocks-medium-bitrate",
            name = "Weymouth Rocks (Medium Bitrate)",
            url = "http://cast1.asurahosting.com:8621/med",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.GB,
            bitrate = 96,
            codec = "AAC",
            genres = listOf("punk", "rock", "ska")
        ),
        RadioStation(
            id = "nts-radio-2",
            name = "NTS Radio 2",
            url = "https://stream-relay-geo.ntslive.net/stream2",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("community radio", "dj sets", "eclectic", "freeform")
        ),
        RadioStation(
            id = "exclusively-ac-dc",
            name = "Exclusively AC/DC",
            url = "https://streaming.exclusive.radio/er/acdc/icecast.audio",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic rock")
        ),
        RadioStation(
            id = "magic-radio-uk",
            name = "Magic Radio UK",
            url = "https://stream-mz.hellorayo.co.uk/magicnational.mp3?direct=true&aw_0_1st.playerid=BMUK_TuneIn&aw_0_1st.skey=7374499933&stationCode=mag",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 112,
            codec = "MP3",
            genres = listOf("00s", "70s", "80s", "90s", "adult", "adult hits")
        ),
        RadioStation(
            id = "soul-radio-only-classic-soul",
            name = "SOUL RADIO Only Classic Soul",
            url = "https://listen.soulradio.uk/uk",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 194,
            codec = "AAC+",
            genres = listOf("50s", "60s", "70s", "classic soul", "oldies", "soul")
        ),
        RadioStation(
            id = "1mix-radio-trance-uk-32kb-aac",
            name = "1Mix Radio - Trance (UK) 32kb aac+",
            url = "http://fr2.1mix.co.uk:9000/aacb",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 32,
            codec = "AAC+",
            genres = listOf("trance")
        ),
        RadioStation(
            id = "strange-radio-pumpkin-fm",
            name = "Strange Radio - Pumpkin FM",
            url = "https://cast2.asurahosting.com/proxy/strangeradio/stream",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("horror stories", "mystery", "sci-fi", "science fiction", "scifi", "space")
        ),
        RadioStation(
            id = "house-nation-uk",
            name = "House Nation UK",
            url = "https://streaming.radio.co/s06bd9d805/listen",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("house")
        ),
        RadioStation(
            id = "dnb-liquified",
            name = "DnB Liquified",
            url = "http://antares.dribbcast.com:5000/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("liquid dnb")
        ),
        RadioStation(
            id = "teenage-kicks-radio",
            name = "Teenage Kicks Radio",
            url = "https://onlineradiobox.com/json/fr/teenagekicks/play",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("new wave", "punk")
        ),
        RadioStation(
            id = "naim-radio-lossless-flac",
            name = "Naim Radio [lossless flac]",
            url = "http://mscp3.live-streams.nl:8360/flac.flac",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 160,
            codec = "OGG",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "naim-classical",
            name = "Naim Classical",
            url = "http://mscp3.live-streams.nl:8250/class-high.aac",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "AAC",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "uk-bass-radio",
            name = "UK Bass Radio",
            url = "https://www.ukbassradio.com/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("breakbeat hardcore", "drum and bass", "drumfunk", "dubstep", "garage", "hardcore")
        ),
        RadioStation(
            id = "trancepulse-fm",
            name = "TrancePulse FM",
            url = "http://live.trance.ie:8000/stream",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("trance", "trancepulse")
        ),
        RadioStation(
            id = "radio-x-classic-rock",
            name = "Radio X Classic Rock",
            url = "https://media-ice.musicradio.com/RadioXClassicRockMP3",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic rock", "rock")
        ),
        RadioStation(
            id = "1mix-radio-trance-uk-320kb-mp3",
            name = "1Mix Radio - Trance (UK) 320kb mp3",
            url = "http://fr2.1mix.co.uk:9000/320b",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("trance")
        ),
        RadioStation(
            id = "dubterrain",
            name = "DubTerrain",
            url = "http://ic2255.c471.fast-serv.com/listen",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dub", "dubstep")
        ),
        RadioStation(
            id = "the-groove",
            name = "The Groove",
            url = "http://uk7.internet-radio.com:8352/",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("70s", "80s", "disco", "funk", "soul")
        ),
        RadioStation(
            id = "britcom-1-british-comedy-radio-pumpkin-fm-otr",
            name = "BritCom 1 - British Comedy Radio (Pumpkin FM OTRN)",
            url = "https://cast2.asurahosting.com/proxy/britcom1/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "dance-attack-fm-danceattack-fm-128k-mp3",
            name = "Dance Attack FM (danceattack.fm) 128k MP3",
            url = "http://streaming04.liveboxstream.uk:8045/1",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("electronic", "house", "no ads", "progressive", "trance")
        ),
        RadioStation(
            id = "hearme-classic-hard-rock",
            name = "HearMe - Classic Hard Rock",
            url = "https://radio.hearme.fm:8250/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("classic hard rock")
        ),
        RadioStation(
            id = "england-heart-london-radio",
            name = "England - Heart London Radio",
            url = "https://ice-the.musicradio.com/HeartLondonMP3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "public", "rock")
        ),
        RadioStation(
            id = "boom-radio",
            name = "Boom Radio",
            url = "https://listen-boomradio.sharp-stream.com/65_boom_radio_live_128",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("oldies")
        ),
        RadioStation(
            id = "happy-hardcore",
            name = "Happy Hardcore",
            url = "https://audio-edge-3mayu.fra.h.radiomast.io/73055724-1141-41e2-a69b-24a6ca96c8e7",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("dj mixes", "electronic", "hardcore", "oldskool hardcore")
        ),
        RadioStation(
            id = "rokit-radio-science-fiction",
            name = "ROKiT Radio : Science Fiction",
            url = "http://streaming05.liveboxstream.uk:8110/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("old time radio", "otr", "science fiction")
        ),
        RadioStation(
            id = "1mix-radio-trance-1-uk-320kb-mp3",
            name = "1Mix Radio - Trance #1 (UK) 320kb mp3",
            url = "http://fr2.1mix.co.uk:9000/320",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("trance")
        ),
        RadioStation(
            id = "bbc-radio-london",
            name = "BBC Radio London",
            url = "https://as-hls-ww-live.akamaized.net/pool_98137350/live/ww/bbc_london/bbc_london.isml/bbc_london-audio%3d128000.norewind.m3u8",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("local news", "local radio", "london", "sports", "talk")
        ),
        RadioStation(
            id = "british-comedy-2",
            name = "British Comedy 2",
            url = "http://streaming05.liveboxstream.uk:8009/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("comeduy")
        ),
        RadioStation(
            id = "heart-essex-96-3-102-6",
            name = "Heart Essex 96.3 & 102.6",
            url = "https://ice-sov.musicradio.com/HeartEssexMP3",
            description = "Britse radiozender met muziek en entertainment (Essex).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hot adult contemporary")
        ),
        RadioStation(
            id = "heart-xmas",
            name = "Heart Xmas",
            url = "https://icecast.thisisdax.com/HeartXmasMP3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "paranormal-uk-radio",
            name = "Paranormal UK Radio",
            url = "https://s6.citrus3.com:8014/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "sonatica-classical-radio",
            name = "Sonatica Classical Radio",
            url = "http://orion.shoutca.st:8742/160",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.GB,
            bitrate = 160,
            codec = "MP3",
            genres = listOf("classical", "classical music")
        ),
    )

    private fun stationsGbBlock2(): List<RadioStation> = listOf(
        RadioStation(
            id = "slow-focus-nts",
            name = "Slow Focus | NTS",
            url = "https://stream-mixtape-geo.ntslive.net/mixtape",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("ambient", "drone", "relaxing")
        ),
        RadioStation(
            id = "kniteforce-radio",
            name = "Kniteforce Radio",
            url = "https://kniteforce.out.airtime.pro/kniteforce_a",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("drum  bass", "hardcore", "jungle")
        ),
        RadioStation(
            id = "radio-x-90s",
            name = "Radio X 90s",
            url = "https://media-ice.musicradio.com/RadioX90sMP3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("alternative", "alternative rock", "global", "indie", "indie rock", "rock")
        ),
        RadioStation(
            id = "britcom-3-british-comedy-radio-pumpkin-fm-otr",
            name = "BritCom 3 - British Comedy Radio (Pumpkin FM OTRN)",
            url = "https://cast2.asurahosting.com/proxy/britcom3/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "bbc-asian-network",
            name = "BBC Asian Network",
            url = "https://as-hls-ww-live.akamaized.net/pool_22108647/live/ww/bbc_asian_network/bbc_asian_network.isml/bbc_asian_network-audio%3d128000.norewind.m3u8",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("bhangra", "bollywood", "pop", "south asian music")
        ),
        RadioStation(
            id = "the-sound-of-trance",
            name = "The Sound Of Trance",
            url = "http://s1.thesoundoftrance.co.uk:8000/",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "classic-fm-calm",
            name = "Classic FM Calm",
            url = "https://media-ice.musicradio.com/ClassicFMCalmMP3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classical", "romantic")
        ),
        RadioStation(
            id = "virgin-radio-anthems",
            name = "Virgin Radio Anthems",
            url = "https://radio.virginradio.co.uk/stream-anthems",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("anthems", "national")
        ),
        RadioStation(
            id = "fun-kids",
            name = "Fun Kids",
            url = "https://listen-funkids.sharp-stream.com/funkids.mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kids")
        ),
        RadioStation(
            id = "talksport",
            name = "talkSPORT",
            url = "https://radio.talksport.com/stream",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 64,
            codec = "AAC",
            genres = listOf("news")
        ),
        RadioStation(
            id = "rokit-radio-british-comedy-1",
            name = "ROKit Radio : British Comedy 1",
            url = "https://streaming04.liveboxstream.uk/proxy/roksta14/stream",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("comedy", "old time radio", "otr", "radio shows", "uk comedy")
        ),
        RadioStation(
            id = "resonance-fm-104-4-london",
            name = "Resonance FM 104.4 - London",
            url = "http://stream.resonance.fm:8000/resonance",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("community radio", "experimental", "london")
        ),
        RadioStation(
            id = "24-7-psychedelic-rock",
            name = "24-7 Psychedelic Rock",
            url = "http://antares.dribbcast.com:4289/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("psychedelic rock")
        ),
        RadioStation(
            id = "box-uk",
            name = "box uk",
            url = "https://boxstream.danceradiouk.com/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "smooth-relax",
            name = "Smooth Relax",
            url = "https://icecast.thisisdax.com/SmoothRelaxMP3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("easy listening", "relaxing")
        ),
        RadioStation(
            id = "classic-fm-hd",
            name = "Classic FM HD",
            url = "https://ice-sov.musicradio.com/ClassicFMHD?hdauth=:2000000000:a290d4b39a16153061d4c743008b9fe8d424a7e5ec6469d40acf51fdcd336e80",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "AAC",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "bbc-radio-scotland",
            name = "BBC Radio Scotland",
            url = "https://as-hls-ww-live.akamaized.net/pool_43322914/live/ww/bbc_radio_scotland_fm/bbc_radio_scotland_fm.isml/bbc_radio_scotland_fm-audio%3d128000.norewind.m3u8",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("news", "sports", "talk")
        ),
        RadioStation(
            id = "24-7-the-60s",
            name = "24-7 The ’60s",
            url = "http://antares.dribbcast.com:4361/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "capital-chill",
            name = "Capital Chill",
            url = "https://media-ssl.musicradio.com/CapitalChill",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("chill", "chilled")
        ),
        RadioStation(
            id = "house-music-radio",
            name = "House Music Radio",
            url = "https://uk4-vn.mixstream.net/8128/listen.mp3",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("deep house", "house")
        ),
        RadioStation(
            id = "redroad-fm-102-4",
            name = "Redroad FM 102.4",
            url = "https://s45.myradiostream.com:13784/;",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("music is life", "oldies", "pop music", "variety")
        ),
        RadioStation(
            id = "60-north-radio",
            name = "60 NORTH RADIO",
            url = "https://r5.zetcast.net/flac",
            description = "Britse radiozender met muziek en entertainment (Scotland).",
            group = RadioGroup.GB,
            bitrate = 1411,
            codec = "OGG",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "nation-60s",
            name = "Nation 60s",
            url = "https://listen-nation.sharp-stream.com/nation60s.mp3",
            description = "Britse radiozender met muziek en entertainment (Scotland).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "giants-of-jazz-radio",
            name = "Giants of Jazz Radio",
            url = "https://streaming.radio.co/s297e618a7/listen",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("classic jazz", "jazz")
        ),
        RadioStation(
            id = "eric-clapton",
            name = "Eric Clapton",
            url = "https://streaming.exclusive.radio/er/ericclapton/icecast.audio",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("international")
        ),
        RadioStation(
            id = "cnn-uk",
            name = "CNN UK",
            url = "https://tunein.cdnstream1.com/2868_96.mp3",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("business", "business news", "education", "local news", "news", "ridwan")
        ),
        RadioStation(
            id = "kool-fm",
            name = "Kool FM",
            url = "https://admin.stream.rinse.fm/proxy/kool/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("breakbeat", "dancefloor", "drum and bass", "jump up", "jungle", "jungle hardcore")
        ),
        RadioStation(
            id = "moe-lofi",
            name = "MoE Lofi",
            url = "https://stream.zeno.fm/3u1qndyk8rhvv",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("chillout", "lofi", "lofi beats", "lofi hip hop")
        ),
        RadioStation(
            id = "diva-radio-funk-disco-music-paradise",
            name = "Diva Radio - Funk & Disco Music Paradise",
            url = "https://stream.deevaradio.net:10443/divaradiofunk",
            description = "Urban hits, hiphop beats en hedendaagse r&b.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("boogie", "disco", "funk", "rnb", "rap", "soul")
        ),
        RadioStation(
            id = "rokit-radio-british-comedy-2",
            name = "ROKit Radio : British Comedy 2",
            url = "https://streaming05.liveboxstream.uk/proxy/jondreas/stream",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("comedy", "old time radio", "otr", "radio shows", "uk comedy")
        ),
        RadioStation(
            id = "heart-fm-glasgow",
            name = "Heart FM Glasgow",
            url = "https://media-the.musicradio.com/HeartGlasgow?amsparams=playerid:UKRP;skey:1546958888&aw_0_req.gdpr=true&aw_0_1st.playerid=UKRP&amp;aw_0_1st.ts=1546958886&nmcuid=null&aw_0_1st.nmc=%5B%22%22%5D",
            description = "Britse radiozender met muziek en entertainment (Glasgow).",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "1mix-radio-house-uk-320kb-mp3",
            name = "1Mix Radio - House (UK) 320kb mp3",
            url = "http://fr2.1mix.co.uk:9000/320hb",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("house")
        ),
        RadioStation(
            id = "heart-suffolk",
            name = "Heart Suffolk",
            url = "https://ice-sov.musicradio.com/HeartSuffolkMP3",
            description = "Britse radiozender met muziek en entertainment (Suffolk).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "100-hip-hop-nts",
            name = "100% Hip Hop | NTS",
            url = "https://stream-mixtape-geo.ntslive.net/mixtape2",
            description = "Urban hits, hiphop beats en hedendaagse r&b.",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("hiphop")
        ),
        RadioStation(
            id = "boom-radio-uk",
            name = "Boom Radio UK",
            url = "https://listen-boomradio.sharp-stream.com/65_boom_radio_live_192",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "AAC",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "bbc-tv",
            name = "Bbc tv",
            url = "https://stream.live.vc.bbcmedia.co.uk/bbc_world_service?s=1619733260&e=1619747660&h=f8bc47f18c4b24de16cf2efa7951f91d",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 56,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "gb-news-uk-48k-eaac",
            name = "GB News (UK) 48k eAAC+",
            url = "https://listen-gbnews.sharp-stream.com/gbnews.aac",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("news", "news talk")
        ),
        RadioStation(
            id = "1mix-radio-edm-uk-32kb-aac",
            name = "1Mix Radio - EDM (UK) 32kb aac+",
            url = "http://fr2.1mix.co.uk:9000/aach",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 32,
            codec = "AAC+",
            genres = listOf("electronic")
        ),
        RadioStation(
            id = "nonstopplay-pure-dance",
            name = "NonStopPlay Pure Dance",
            url = "http://stream.nonstopplay.co.uk/nsppd-32k-aac",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC+",
            genres = listOf("dance", "hits")
        ),
        RadioStation(
            id = "cruiseone-radio",
            name = "CruiseOne Radio",
            url = "https://solid24.streamupsolutions.com/proxy/cmxicxxx?mp=/256kbps",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("electronic", "indie", "indie rock", "pop", "rock")
        ),
        RadioStation(
            id = "gb-news",
            name = "gb news",
            url = "https://listen-gbnews.sharp-stream.com/gbnews.aac?ref=RF",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 127,
            codec = "AAC+",
            genres = listOf("news")
        ),
        RadioStation(
            id = "virgin-radio",
            name = "Virgin Radio",
            url = "https://radio.virginradio.co.uk/stream?aw_0_1st.platform=vr-web",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "times-radio",
            name = "Times Radio",
            url = "https://timesradio.wireless.radio/stream",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 127,
            codec = "AAC",
            genres = listOf("news", "talk")
        ),
        RadioStation(
            id = "kiss-uk",
            name = "KISS UK",
            url = "https://live-kiss.sharp-stream.com/kiss100.mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 112,
            codec = "MP3",
            genres = listOf("bauer radio", "kiss", "kiss fm", "pop")
        ),
        RadioStation(
            id = "radio-essex",
            name = "Radio Essex",
            url = "https://stream.aiir.com/ujzy590c3stvv",
            description = "Britse radiozender met muziek en entertainment (Essex).",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("contemporary hits radio", "pop", "top 40 hits")
        ),
        RadioStation(
            id = "24-7-reggae",
            name = "24-7 Reggae",
            url = "http://antares.dribbcast.com:4346/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("reggae")
        ),
        RadioStation(
            id = "1mix-radio-trance-1-uk-32kb-aac",
            name = "1Mix Radio - Trance #1 (UK) 32kb aac+",
            url = "http://fr2.1mix.co.uk:9000/aac",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 32,
            codec = "AAC+",
            genres = listOf("trance")
        ),
        RadioStation(
            id = "joy-hits-uk",
            name = "Joy Hits UK",
            url = "https://joyhits.online/joyhitshq.mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("commercial free", "pop", "pop music")
        ),
        RadioStation(
            id = "smooth-country",
            name = "Smooth Country",
            url = "https://media-ssl.musicradio.com/SmoothCountry",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("country", "country music")
        ),
        RadioStation(
            id = "gold-london",
            name = "Gold London",
            url = "https://media-ssl.musicradio.com/Gold?isLoggedIn=false&dax_version=release_2019&dax_player=GlobalPlayer&dax_platform=Web&aisDelivery=streaming&listenerid=1612127423858_0.6253666805372976&aw_0_1st.playerid=GlobalPlayer&aw_0_1st.skey=1612127423&aw_0_req.userConsentV2=CPA5x3uPA5x3uAGABCENBLCgAAAAAAAAAATIAAAAAAAA.YAAAAAAAAAAA",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "classic-fm-movies",
            name = "Classic FM Movies",
            url = "https://media-ice.musicradio.com/ClassicFMMoviesMP3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classical", "film score", "movies")
        ),
        RadioStation(
            id = "street-sounds-radio",
            name = "Street Sounds Radio",
            url = "https://streaming.broadcastradio.com:10525/streetsd",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("funk", "jazz")
        ),
        RadioStation(
            id = "45-radio",
            name = "45 Radio",
            url = "https://stream1.themediasite.co.uk:7009/stream",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("60s", "70s", "80s", "90s")
        ),
        RadioStation(
            id = "rinse-uk",
            name = "Rinse UK",
            url = "https://admin.stream.rinse.fm/proxy/rinse_uk/stream",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("dance music", "dubstep", "garage", "grime", "house", "jungle")
        ),
        RadioStation(
            id = "funk2disco",
            name = "FUNK2DISCO",
            url = "https://stream.laut.fm/funk2disco",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("disco", "funk", "funk2disco")
        ),
        RadioStation(
            id = "liquid-dnb",
            name = "Liquid DnB",
            url = "https://antares.dribbcast.com/proxy/dave1/stream/",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dnb", "liquid dnb")
        ),
        RadioStation(
            id = "bbc-for-australasia",
            name = "BBC for Australasia",
            url = "https://stream.live.vc.bbcmedia.co.uk/bbc_world_service_australasia",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 56,
            codec = "MP3",
            genres = listOf("news")
        ),
        RadioStation(
            id = "offshore-music-radio",
            name = "Offshore Music Radio",
            url = "http://bitsmitter.com:8000/",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic rock", "oldies")
        ),
        RadioStation(
            id = "hypedem-reggae-radio",
            name = "HypeDem Reggae Radio",
            url = "https://mrwolfman2.radioca.st/;",
            description = "Britse radiozender met muziek en entertainment (Wolverhampton).",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "joyhits-uk-flac",
            name = "Joyhits UK FLAC",
            url = "https://joyhits.online/joyhits.flac.ogg",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "OGG",
            genres = listOf("dance hits", "pop", "pop hits")
        ),
        RadioStation(
            id = "bbc-arabic",
            name = "BBC Arabic",
            url = "https://stream.live.vc.bbcmedia.co.uk/bbc_arabic_radio",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 56,
            codec = "MP3",
            genres = listOf("news")
        ),
        RadioStation(
            id = "caroline-flashback",
            name = "Caroline Flashback",
            url = "http://sc2.radiocaroline.net:10558/;?type=http&nocache=69242",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("goldies", "pop rock")
        ),
        RadioStation(
            id = "surf-rock-radio",
            name = "Surf Rock Radio",
            url = "http://139.162.89.191:8020/radio.mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("surf", "surf rock")
        ),
        RadioStation(
            id = "intamixx-80s-90s-radio-uk",
            name = "Intamixx 80s 90s Radio UK",
            url = "https://radio.intamixx.uk:8443/radio2",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "90s", "dance", "drum and bass", "electronic", "funk")
        ),
        RadioStation(
            id = "bbc-live-news",
            name = "BBC Live News",
            url = "https://as-hls-ww-live.akamaized.net/pool_53367543/live/ww/bbc_sounds_news/bbc_sounds_news.isml/bbc_sounds_news-audio%3d48000.norewind.m3u8",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("news")
        ),
        RadioStation(
            id = "capital-fm-manchester",
            name = "Capital FM Manchester",
            url = "https://ice-the.musicradio.com/CapitalManchester",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("manchester", "pop")
        ),
        RadioStation(
            id = "djremix-club",
            name = "DjRemix Club",
            url = "http://curiosity.shoutca.st:8114/;",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("club dance", "dance", "dj mix", "house")
        ),
        RadioStation(
            id = "60s-swinging-radio",
            name = "60s Swinging Radio",
            url = "http://s2.xrad.io:8058/stream",
            description = "Britse radiozender met muziek en entertainment (Havant, Hampshire).",
            group = RadioGroup.GB,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("classic hits 60s 70a 80s", "israeli pop oldies", "sixties")
        ),
        RadioStation(
            id = "reprezent-radio",
            name = "Reprezent Radio",
            url = "https://radio.canstream.co.uk:8022/live.mp3",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("grime", "hiphop", "electronic")
        ),
        RadioStation(
            id = "soul-groove-radio",
            name = "Soul Groove Radio",
            url = "http://stream6.hippynet.co.uk:8023/automation",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("groove", "soul")
        ),
        RadioStation(
            id = "talksport-spanish",
            name = "talkSPORT spanish",
            url = "https://live.talksport.com/channel1m-es",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("sport", "talk")
        ),
        RadioStation(
            id = "london-music-radio",
            name = "London Music Radio",
            url = "https://radiobossrelay.radioca.st/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "dnb-station",
            name = "DnB station",
            url = "http://dnbstation.com:8005/listen.mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "linn-radio",
            name = "Linn Radio",
            url = "http://radio.linn.co.uk:8003/autodj",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "classic-fm-essential-classical",
            name = "Classic FM Essential Classical",
            url = "https://icecast.thisisdax.com/ClassicFM-M-Essential",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "radio-x-chilled",
            name = "Radio X Chilled",
            url = "https://media-ice.musicradio.com/RadioXChilledMP3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("alternative", "alternative rock", "chilled", "global", "indie", "indie rock")
        ),
        RadioStation(
            id = "greatest-hits-non-stop",
            name = "Greatest Hits Non-Stop",
            url = "https://s8.myradiostream.com/58238//listen.mp3",
            description = "Britse radiozender met muziek en entertainment (Scotland).",
            group = RadioGroup.GB,
            bitrate = 160,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "expansions-nts",
            name = "Expansions | NTS",
            url = "https://stream-mixtape-geo.ntslive.net/mixtape3",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "kicks-fm",
            name = "KICKS fm",
            url = "https://s6.citrus3.com:8452/stream",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 160,
            codec = "MP3",
            genres = listOf("general")
        ),
        RadioStation(
            id = "dire-straits",
            name = "Dire Straits",
            url = "https://stream.pcradio.ru/dire_straits-hi",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("discography")
        ),
        RadioStation(
            id = "classic-fm-video-game-music",
            name = "Classic FM Video Game Music",
            url = "https://icecast.thisisdax.com/ClassicFM-M-Gaming",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "birdsong-radio",
            name = "Birdsong Radio",
            url = "https://a1.radio.co/s5c5da6a36/listen",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "1940s-radio-hs-pumpkin-fm",
            name = "1940s Radio HS - Pumpkin FM",
            url = "https://cast2.asurahosting.com/proxy/1940sradio/stream",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("1930s", "1940s", "1950s", "40s", "50s", "big band")
        ),
        RadioStation(
            id = "totally-80s-radio",
            name = "Totally 80s Radio",
            url = "https://ukstream.radiohost.co.uk/listen/totally_80s_radio/radio.mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "capital-the-uk-s-no-1-hit-music-station",
            name = "CAPITAL - The UK's No.1 Hit Music Station",
            url = "https://media-ssl.musicradio.com/CapitalUK",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("capital", "capital fm", "contemporary hits radio", "dab", "england", "entertainment")
        ),
        RadioStation(
            id = "arfm",
            name = "ARfm",
            url = "http://108.163.245.230:9016/stream",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic rock", "hard rock", "metal", "melodic rock")
        ),
        RadioStation(
            id = "jfsr-jazz-funk-soul-radio",
            name = "JFSR - Jazz Funk Soul Radio",
            url = "https://s2.radio.co/s22ae5a8a6/listen",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "AAC",
            genres = listOf("funk", "jazz", "soul")
        ),
        RadioStation(
            id = "radio-jackie-hiend",
            name = "Radio Jackie (HiEnd)",
            url = "http://media.radiojackie.com:5873/",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "AAC+",
            genres = listOf("oldies", "pop", "rock")
        ),
        RadioStation(
            id = "resonance-extra",
            name = "Resonance Extra",
            url = "http://stream.resonance.fm:8000/resonance-extra",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("experimental", "global", "sound art")
        ),
        RadioStation(
            id = "now-80s",
            name = "Now 80s",
            url = "https://lightning-now80s-samsunguk.amagi.tv/playlist.m3u8",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 1020,
            codec = "AAC,H.264",
            genres = listOf("1980s", "80s", "classic hits", "retro")
        ),
        RadioStation(
            id = "davide-of-mimic",
            name = "Davide of MIMIC",
            url = "https://streaming04.liveboxstream.uk/proxy/davideof?mp=/stream",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "energy-fm-dance-music-radio",
            name = "Energy FM - Dance Music Radio",
            url = "https://radio.streemlion.com:1875/stream",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dance", "house", "trance")
        ),
        RadioStation(
            id = "24-7-dreamboats-and-petticoats",
            name = "24-7 Dreamboats And Petticoats",
            url = "http://antares.dribbcast.com:4231/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dreamboats and petticoats")
        ),
        RadioStation(
            id = "planet-rock-where-rock-lives",
            name = "PLANET ROCK: Where Rock Lives",
            url = "https://stream-mz.hellorayo.co.uk/planetrock.aac?direct=true&aw_0_1st.playerid=BMUK_Airable&aw_0_1st.skey=6778249992",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.GB,
            bitrate = 47,
            codec = "AAC+",
            genres = listOf("bauer radio", "classic rock", "dab", "digital radio", "england", "europe")
        ),
        RadioStation(
            id = "24-7-legends-classic-rock",
            name = "24-7 Legends Classic Rock",
            url = "http://antares.dribbcast.com:4330/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("legends classic rock")
        ),
        RadioStation(
            id = "pink-floyd",
            name = "Pink Floyd",
            url = "https://stream.pcradio.ru/Pink_Floyd-hi",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("discography")
        ),
        RadioStation(
            id = "box-uk-radio",
            name = "Box UK Radio",
            url = "https://boxstream.danceradiouk.com/stream/1/stream.mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "lyca-radio",
            name = "Lyca Radio",
            url = "https://ads-direct.sharp-stream.com/1458.mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "bedlamdnb",
            name = "BedlamDnB",
            url = "https://c11.radioboss.fm:8318/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "lite-radio",
            name = "Lite Radio",
            url = "https://ais-sa2.cdnstream1.com/2382_128.mp3?rp_source=1&=&&___cb=212916936695709",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("soft adult contemporary")
        ),
        RadioStation(
            id = "labr-love-a-brother-radio",
            name = "LABR Love a Brother Radio",
            url = "http://23.81.33.82:24914/stream",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("80s", "chillout", "dance", "deep house", "dj sets", "electronic")
        ),
        RadioStation(
            id = "rokit-radio-comedy-gold",
            name = "ROKit Radio : Comedy Gold",
            url = "https://streaming06.liveboxstream.uk/proxy/rokstar8/stream",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("comedy", "old time radio", "otr", "radio shows")
        ),
        RadioStation(
            id = "bbc-radio-ulster",
            name = "BBC Radio Ulster",
            url = "https://a.files.bbci.co.uk/ms6/live/3441A116-B12E-4D2F-ACA8-C1984642FA4B/audio/simulcast/hls/nonuk/audio_syndication_low_sbr_v1/aks/bbc_radio_ulster.m3u8",
            description = "Britse radiozender met muziek en entertainment (Northern Ireland).",
            group = RadioGroup.GB,
            bitrate = 101,
            codec = "AAC+",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "wrn-europe",
            name = "WRN Europe",
            url = "http://shoutcast.wrn.org:8026/",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("international", "news", "world radio")
        ),
        RadioStation(
            id = "4-to-the-floor-nts",
            name = "4 To The Floor | NTS",
            url = "https://stream-mixtape-geo.ntslive.net/mixtape5",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("disco", "house", "techno")
        ),
        RadioStation(
            id = "joy-hits-radio",
            name = "Joy Hits Radio",
            url = "https://joyhits.online/joyhits.aac",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "just-house-music",
            name = "Just House Music",
            url = "https://justhousemusic.radioca.st/stream",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "24-7-the-70s",
            name = "24-7 The 70s",
            url = "http://antares.dribbcast.com:4418/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("the 70s")
        ),
    )

    private fun stationsGbBlock3(): List<RadioStation> = listOf(
        RadioStation(
            id = "radio-central-24",
            name = "Radio Central 24",
            url = "http://138.201.52.248:8459/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("bhangra", "bollywood", "pakistani")
        ),
        RadioStation(
            id = "1mix-radio-edm-uk-192kb-mp3",
            name = "1Mix Radio - EDM (UK) 192kb mp3",
            url = "http://fr2.1mix.co.uk:9000/192h",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("electronic")
        ),
        RadioStation(
            id = "flashback-radio",
            name = "Flashback Radio",
            url = "https://live.flashbackcentral.co.uk/radio/8000/apple",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("00s", "90s", "dance", "pop", "rock")
        ),
        RadioStation(
            id = "bbc-radio-1-anthems",
            name = "BBC Radio 1 Anthems",
            url = "https://as-hls-ww-live.akamaized.net/pool_11351741/live/ww/bbc_radio_one_anthems/bbc_radio_one_anthems.isml/bbc_radio_one_anthems-audio%3d128000.norewind.m3u8",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("anthems", "pop")
        ),
        RadioStation(
            id = "rokit-radio-american-comedy",
            name = "ROKiT Radio : American Comedy",
            url = "http://streaming04.liveboxstream.uk:8162/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("american comedy", "old time radio", "otr")
        ),
        RadioStation(
            id = "smooth-radio-london-uk-48k-aac",
            name = "Smooth Radio (London, UK) 48k aac+",
            url = "https://media-the.musicradio.com/SmoothLondon",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("easy listening")
        ),
        RadioStation(
            id = "point-blank-fm-320kb",
            name = "Point Blank FM 320KB",
            url = "http://pointblankradio.co.uk:9002/stream",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("deep house", "house")
        ),
        RadioStation(
            id = "rokit-radio-classic-old-time-radio-shows",
            name = "ROKit Radio : Classic Old Time Radio Shows",
            url = "https://streaming04.liveboxstream.uk/proxy/roksta18/stream",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("comedy", "drama", "old time radio", "otr", "radio shows", "sitcom")
        ),
        RadioStation(
            id = "tonic-ska-radio",
            name = "Tonic Ska Radio",
            url = "https://eu10.fastcast4u.com/tonicska",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("ska")
        ),
        RadioStation(
            id = "fsn-world-news",
            name = "FSN World News",
            url = "https://www.fsnradionews.com/FSNNews/FSNWorldNews.mp3",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("news", "world news")
        ),
        RadioStation(
            id = "american-gold-pumpkin-fm",
            name = "American Gold - Pumpkin FM",
            url = "https://cast2.asurahosting.com/proxy/americangold/stream",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("1940s", "1950s", "1960s", "american", "cabaret", "old time radio")
        ),
        RadioStation(
            id = "q-radio-belfast",
            name = "Q Radio Belfast",
            url = "https://edge-audio-02-gos1.sharp-stream.com/qr967.mp3",
            description = "Britse radiozender met muziek en entertainment (Northern Ireland).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "hard-techno-radio",
            name = "Hard Techno Radio",
            url = "http://eilo.org:8000/hard",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "24-7-disco",
            name = "24-7 Disco",
            url = "https://antares.dribbcast.com/proxy/s8190/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "solid-gold-gem-am",
            name = "Solid Gold Gem AM",
            url = "http://4483.cloudrad.io:8130/;",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("classic rock", "oldies")
        ),
        RadioStation(
            id = "london-greek-radio-lgr",
            name = "London Greek Radio (LGR)",
            url = "http://eco.onestreaming.com:8203/stream",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("1033", "cyprus", "greece", "greek", "greek music", "greek radio")
        ),
        RadioStation(
            id = "psystream",
            name = "PsyStream",
            url = "http://radio.psymusic.co.uk:8040/radio1_192k.mp3",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "AAC",
            genres = listOf("progressive", "psychedelic", "psytrance", "trance")
        ),
        RadioStation(
            id = "bbc-radio-5-live-uk",
            name = "BBC Radio 5 Live (UK",
            url = "https://a.files.bbci.co.uk/ms6/live/3441A116-B12E-4D2F-ACA8-C1984642FA4B/audio/simulcast/hls/uk/audio_syndication_high_sbr_v1/ak/bbc_radio_five_live.m3u8",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 339,
            codec = "AAC",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "truckstopradio",
            name = "TruckStopRadio",
            url = "https://oreo.truckstopradio.co.uk/radio/8000/radio.mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "islands-fm",
            name = "Islands FM",
            url = "https://radio.canstream.co.uk:8040/live.mp3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("community radio", "country", "pop", "rock", "soul")
        ),
        RadioStation(
            id = "bbc-radio-one",
            name = "BBC Radio One",
            url = "https://a.files.bbci.co.uk/ms6/live/3441A116-B12E-4D2F-ACA8-C1984642FA4B/audio/simulcast/hls/nonuk/audio_syndication_low_sbr_v1/aks/bbc_radio_one.m3u8",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 101,
            codec = "AAC+",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "dandelion-radio",
            name = "Dandelion Radio",
            url = "http://solid41.streamupsolutions.com:9414/stream",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("alternative", "indie", "eclectic", "john peel")
        ),
        RadioStation(
            id = "rokit-radio-adventure-stories",
            name = "ROKit Radio : Adventure Stories",
            url = "https://streaming06.liveboxstream.uk/proxy/rokstar7/stream",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("adventure", "old time radio", "otr", "radio shows")
        ),
        RadioStation(
            id = "poolside-nts",
            name = "Poolside | NTS",
            url = "https://stream-mixtape-geo.ntslive.net/mixtape4",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("poolside", "soul")
        ),
        RadioStation(
            id = "matryoshka-fm",
            name = "Matryoshka.FM (Матрёшка)",
            url = "http://213.159.214.57:8000/matryoshka",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("international", "pop")
        ),
        RadioStation(
            id = "kaos-sound-pink-floyd-radio",
            name = "KAOS Sound - Pink Floyd Radio",
            url = "https://s3.myradiostream.com/:59506/stream/1/",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic rock", "rock")
        ),
        RadioStation(
            id = "nu-disco-funk-radio",
            name = "Nu Disco Funk Radio",
            url = "https://my.radiolize.com/radio/8090/radio.mp3",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("deep house", "disco", "electric", "funk")
        ),
        RadioStation(
            id = "aah-classical-radio-bach",
            name = "Aah Classical Radio - Bach",
            url = "https://radio.hearme.fm:9040/stream",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "heart-torbay-96-4",
            name = "Heart Torbay 96.4",
            url = "https://media-sov.musicradio.com/HeartTorbay",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("commercial", "hot adult contemporary")
        ),
        RadioStation(
            id = "dubplate-fm-dub-bass",
            name = "Dubplate.fm Dub &Bass",
            url = "https://sc2.dubplate.fm/radio/8000/dubandbass/uhifi",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "soul-central-radio",
            name = "Soul Central Radio",
            url = "http://65.21.202.84:8519/stream/",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "camfm-cambridge-university-student-radio",
            name = "camfm Cambridge University Student Radio",
            url = "https://stream.camfm.co.uk/camfm",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("campus radio", "university radio")
        ),
        RadioStation(
            id = "crime-incorporated-pumpkin-fm",
            name = "Crime Incorporated - Pumpkin FM",
            url = "https://cast2.asurahosting.com/proxy/crimeinc/stream",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("crime", "detective", "mystery", "old time radio", "police", "suspense")
        ),
        RadioStation(
            id = "fun-kids-junior",
            name = "Fun Kids Junior",
            url = "https://listen-funkids.sharp-stream.com/funkidsjunior.mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kids")
        ),
        RadioStation(
            id = "u105",
            name = "U105",
            url = "https://gbradio.cdn.tibus.net/U105?ref=rf",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 127,
            codec = "AAC",
            genres = listOf("charts", "classic hits", "contemporary hits", "local news", "oldies")
        ),
        RadioStation(
            id = "the-tube-nts",
            name = "The Tube | NTS",
            url = "https://stream-mixtape-geo.ntslive.net/mixtape26",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("avant-garde", "industrial", "minimal wave", "post-punk")
        ),
        RadioStation(
            id = "greatest-hits-radio-devon",
            name = "Greatest Hits Radio (Devon)",
            url = "https://edge-bauermz-03-gos2.sharp-stream.com/net2devon.mp3?aw_0_1st.skey=1602676850",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.GB,
            bitrate = 112,
            codec = "MP3",
            genres = listOf("1980s hits", "1990s hits", "pop music", "rock")
        ),
        RadioStation(
            id = "heart-sussex-102-4-103-5",
            name = "Heart Sussex 102.4 &103.5",
            url = "https://media-ice.musicradio.com/HeartSussexMP3?.mp3",
            description = "Britse radiozender met muziek en entertainment (Sussex).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("commercial", "hot adult contemporary")
        ),
        RadioStation(
            id = "america-s-greatest-70s-hits",
            name = "America's Greatest 70s Hits",
            url = "https://hydra.cdnstream.com/1823_128",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "memory-lane-nts",
            name = "Memory Lane | NTS",
            url = "https://stream-mixtape-geo.ntslive.net/mixtape6",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("garage rock", "psychedelic", "soul")
        ),
        RadioStation(
            id = "dnbradio-com",
            name = "DnBRadio.com",
            url = "https://fw.dnbradio.com/dnbradio_main.mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "24-7-rock-n-roll",
            name = "24-7 Rock ‘n’ Roll",
            url = "http://antares.dribbcast.com:4266/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("rock n roll")
        ),
        RadioStation(
            id = "gaydio-brighton",
            name = "Gaydio Brighton",
            url = "http://stream.gaydio.co.uk/gaydiosc.mp3",
            description = "Britse radiozender met muziek en entertainment (England).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "britasia-radio",
            name = "BritAsia Radio",
            url = "https://s4.radio.co/sfefce156f/listen",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "neon-radio-80s-90s-pop-dance",
            name = "Neon Radio - 80s & 90s Pop & Dance",
            url = "https://live.flashbackcentral.co.uk/radio/8050/tunein.mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hits 80s", "hits 90s", "pop music")
        ),
        RadioStation(
            id = "judas-priest",
            name = "Judas Priest",
            url = "https://stream.pcradio.ru/judas_priest-hi",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("discography")
        ),
        RadioStation(
            id = "easy-50s",
            name = "Easy 50s",
            url = "https://streaming.exclusive.radio/uber/easy50/icecast.audio",
            description = "Britse radiozender met muziek en entertainment (Swansea, Wales).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "capital-fm-aac",
            name = "Capital FM AAC",
            url = "https://ice-the.musicradio.com/Capital",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("top40")
        ),
        RadioStation(
            id = "the-voice-of-doom",
            name = "The Voice Of Doom",
            url = "https://streaming.galaxywebsolutions.com:9046/stream",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "AAC",
            genres = listOf("death metal", "doom metal", "gothic metal", "metal", "symphonic metal")
        ),
        RadioStation(
            id = "dclm-radio",
            name = "DCLM Radio",
            url = "https://airtime.dclm.org/radio/8000/live",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "soho-radio-london",
            name = "Soho Radio London",
            url = "https://sohoradiomusic.doughunt.co.uk:8010/128mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("culture", "eclectic", "variety")
        ),
        RadioStation(
            id = "labyrinth-nts",
            name = "Labyrinth | NTS",
            url = "https://stream-mixtape-geo.ntslive.net/mixtape31",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("breaks", "techno")
        ),
        RadioStation(
            id = "24-7-motown",
            name = "24-7 Motown",
            url = "http://antares.dribbcast.com:4237/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("motown")
        ),
        RadioStation(
            id = "actual-radio",
            name = "Actual Radio",
            url = "https://securestreams.autopo.st:1174/;",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "classic hits", "oldies")
        ),
        RadioStation(
            id = "field-recordings-nts",
            name = "Field Recordings | NTS",
            url = "https://stream-mixtape-geo.ntslive.net/mixtape23",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("field recording")
        ),
        RadioStation(
            id = "psychedelic-secret-radio",
            name = "Psychedelic Secret radio",
            url = "https://solid48.streamupsolutions.com/proxy/bglsokon?mp=/=stream",
            description = "Britse radiozender met muziek en entertainment (Manchester).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "rokit-radio-classic-crime-and-suspense",
            name = "ROKit Radio : Classic Crime and Suspense",
            url = "https://streaming04.liveboxstream.uk/proxy/roksta17/stream",
            description = "Britse radiozender met muziek en entertainment (London, England).",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("crime", "old time radio", "otr", "radio shows", "suspense")
        ),
        RadioStation(
            id = "world-radio-network-russian-wrn",
            name = "World Radio Network Russian (WRN)",
            url = "http://shoutcast.wrn.org:8025/WRN-R",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "bbc-radio-1-the-biggest-new-pop-and-all-day-v",
            name = "BBC RADIO 1 - The biggest new pop and all-day vibes",
            url = "https://a.files.bbci.co.uk/ms6/live/3441A116-B12E-4D2F-ACA8-C1984642FA4B/audio/simulcast/hls/nonuk/pc_hd_abr_v2/cf/bbc_radio_one.m3u8",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 101,
            codec = "AAC+",
            genres = listOf("971 fm", "997 fm", "bbc", "bbc radio 1", "dab", "england")
        ),
        RadioStation(
            id = "smooth-chill-uk-48k-aac",
            name = "Smooth Chill (UK) 48k AAC+",
            url = "https://icecast.thisisdax.com/SmoothChill",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("chill", "chillout", "easy listening", "limited commercials", "mobile")
        ),
        RadioStation(
            id = "gen-x-radio",
            name = "Gen X Radio",
            url = "https://s2.radio.co/sf25229e16/listen",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "AAC",
            genres = listOf("00s", "10s", "20s", "60s", "70s", "80s")
        ),
        RadioStation(
            id = "house-fusion-radio-uk",
            name = "House Fusion Radio (UK)",
            url = "https://housefusionradiouk.out.airtime.pro/housefusionradiouk_a",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("chillout", "deep", "disco", "funky", "house", "old skool")
        ),
        RadioStation(
            id = "easy-radio",
            name = "Easy Radio",
            url = "https://listen-nation.sharp-stream.com/breezyradiouk.mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("easy", "easy listening")
        ),
        RadioStation(
            id = "heart-norfolk-102-4",
            name = "Heart Norfolk 102.4",
            url = "https://ice-sov.musicradio.com/HeartNorfolkMP3",
            description = "Britse radiozender met muziek en entertainment (Norfolk).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("commercial", "hot adult contemporary")
        ),
        RadioStation(
            id = "ozzy-osbourne",
            name = "Ozzy Osbourne",
            url = "https://stream.pcradio.ru/ozzy_osbourne-hi",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("discography")
        ),
        RadioStation(
            id = "radioart-just-blues",
            name = "RadioArt: Just Blues",
            url = "https://live.radioart.com/fJust_blues.mp3",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.GB,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("blues")
        ),
        RadioStation(
            id = "past-perfect-radio",
            name = "Past Perfect Radio",
            url = "http://s2.xrad.io:8046/;",
            description = "Britse radiozender met muziek en entertainment (Wales).",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC+",
            genres = listOf("20s")
        ),
        RadioStation(
            id = "gaydio",
            name = "Gaydio",
            url = "http://stream.gaydio.co.uk/gaydionwhq.mp3",
            description = "Britse radiozender met muziek en entertainment (Manchester).",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "heart-musicals",
            name = "Heart Musicals",
            url = "https://media-ice.musicradio.com/HeartMusicalsMP3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("movies", "musicals")
        ),
        RadioStation(
            id = "boogaloo-radio",
            name = "Boogaloo Radio",
            url = "https://streams.radio.co/sb88c742f0/listen",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("brit pop", "indie rock")
        ),
        RadioStation(
            id = "banita-maxx-radio",
            name = "Banita Maxx Radio",
            url = "http://91.232.4.33:9454/stream",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("dance", "pop")
        ),
        RadioStation(
            id = "heart-south-wales",
            name = "Heart South Wales",
            url = "https://media-ssl.musicradio.com/HeartSouthWalesMP3",
            description = "Britse radiozender met muziek en entertainment (Wales).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("adult contemporary", "pop", "public radio", "south wales", "variety")
        ),
        RadioStation(
            id = "pink-noise-radio",
            name = "Pink Noise Radio",
            url = "http://uk1.internet-radio.com:8004/",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.GB,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("ambient", "chillout", "noise")
        ),
        RadioStation(
            id = "mi-soul",
            name = "Mi-Soul",
            url = "https://listen-misoul.sharp-stream.com/462_mi_soul_128_mp3",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "total-soul-uk-192kb-mp3",
            name = "Total Soul (UK) 192kb mp3",
            url = "https://onair7.xdevel.com/proxy/xautocloud_atvn_1069?mp=/;1/",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("80s", "disco", "soul")
        ),
        RadioStation(
            id = "the-prodigy",
            name = "The Prodigy",
            url = "https://stream.pcradio.ru/The_Prodigy-hi",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("discography")
        ),
        RadioStation(
            id = "boom-light",
            name = "Boom Light",
            url = "https://listen-boomradio.sharp-stream.com/65_boom_light_128_mp3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("decades")
        ),
        RadioStation(
            id = "pride-radio-90s",
            name = "Pride Radio 90s",
            url = "http://philae.shoutca.st:8807/stream",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("90s", "lgbt")
        ),
        RadioStation(
            id = "funkuradio",
            name = "FunkURadio",
            url = "https://furfmcou.radioca.st/stream",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("70s", "80s", "disco", "funk", "jazz", "rare groove")
        ),
        RadioStation(
            id = "bloomberg-dab-digital-radio-london",
            name = "Bloomberg DAB Digital Radio London",
            url = "https://bloomberg-live-prod-us-east-1.s3.amazonaws.com/rad/Channel-RAD-AWS-virginia-1/Source-RadUK-96-1_live.m3u8",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("business", "business news", "news")
        ),
        RadioStation(
            id = "diva-radio-disco",
            name = "Diva Radio Disco",
            url = "https://stream.deevaradio.net:10443/divaradiodisco",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "capital-fm-south-coast-103-2",
            name = "Capital FM South Coast 103.2",
            url = "https://media-ice.musicradio.com/CapitalSouthCoastMP3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("commercial", "pop", "south coast")
        ),
        RadioStation(
            id = "led-zeppelin",
            name = "Led Zeppelin",
            url = "https://stream.pcradio.ru/Led_Zeppelin-hi",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("discography")
        ),
        RadioStation(
            id = "24-7-party",
            name = "24-7 Party",
            url = "http://antares.dribbcast.com:4412/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("party")
        ),
        RadioStation(
            id = "trancetechnic-radio",
            name = "Trancetechnic Radio",
            url = "https://s11.ssl-stream.com/ssl/trancete?mp=/stream",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("acid house", "techno", "trance", "trancetechnic", "trancetechnic radio")
        ),
        RadioStation(
            id = "24-7-soul",
            name = "24-7 Soul",
            url = "http://antares.dribbcast.com:4456/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("soul")
        ),
        RadioStation(
            id = "24-7-blues-radio",
            name = "24/7 Blues Radio",
            url = "https://ec3.yesstreaming.net:3685/stream",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.GB,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("blues")
        ),
        RadioStation(
            id = "i-like-it-oldskool",
            name = "I Like It Oldskool",
            url = "https://ilikeitoldskool.radioca.st/stream",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("dance", "hardcore", "house", "jungle", "uk garage")
        ),
        RadioStation(
            id = "24-7-legends",
            name = "24-7 Legends",
            url = "http://antares.dribbcast.com:4295/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "heart-oxfordshire-102-6-97-4",
            name = "Heart Oxfordshire 102.6 & 97.4",
            url = "https://media-sov.musicradio.com/HeartOxfordshireMP3",
            description = "Britse radiozender met muziek en entertainment (Oxfordshire).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("commercial", "hot adult contemporary")
        ),
        RadioStation(
            id = "big-beat-radio",
            name = "Big Beat Radio",
            url = "https://s4.citrus3.com:8366/stream",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "AAC",
            genres = listOf("00s", "90s", "dance", "indie", "pop")
        ),
        RadioStation(
            id = "monocle-radio",
            name = "Monocle Radio",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/MONOCLE_24.mp3",
            description = "Nieuws, achtergronden en talkradio uit het VK.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("culture", "design", "entrepreneurship", "global", "live shows", "news")
        ),
        RadioStation(
            id = "nation-90s",
            name = "Nation 90s",
            url = "https://listen-nation.sharp-stream.com/nationradio90s.aac",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 47,
            codec = "AAC+",
            genres = listOf("90s", "dance", "pop", "rock")
        ),
        RadioStation(
            id = "hot-radio",
            name = "Hot Radio",
            url = "https://stream1.hippynet.co.uk/stream/hotradio/dorset",
            description = "Britse radiozender met muziek en entertainment (Dorset).",
            group = RadioGroup.GB,
            bitrate = 160,
            codec = "MP3",
            genres = listOf("00s", "2000s", "2010s", "2020s", "bournemouth", "community radio")
        ),
        RadioStation(
            id = "boot-boy-radio",
            name = "Boot Boy Radio",
            url = "https://streaming04.liveboxstream.uk/proxy/dwain?mp=/stream",
            description = "Britse radiozender met muziek en entertainment (Lowestoft, England).",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "AAC+",
            genres = listOf("punk", "reggae", "ska", "soul")
        ),
        RadioStation(
            id = "gem-radio-gold",
            name = "Gem Radio Gold",
            url = "https://gemradio.radioca.st/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hits", "pop", "top40")
        ),
        RadioStation(
            id = "select-radio",
            name = "Select Radio",
            url = "https://streaming05.liveboxstream.uk/proxy/selectr1/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "1mix-radio-edm-uk-320kb-mp3",
            name = "1Mix Radio - EDM (UK) 320kb mp3",
            url = "http://fr2.1mix.co.uk:9000/320h",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("electronic")
        ),
        RadioStation(
            id = "rokit-radio-1940s-radio",
            name = "ROKiT Radio : 1940s Radio",
            url = "http://streaming06.liveboxstream.uk:8256/stream",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("1940s", "old time radio", "otr")
        ),
        RadioStation(
            id = "capital-uk",
            name = "Capital UK",
            url = "https://icecast.thisisdax.com/CapitalUKMP3",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop")
        ),
        RadioStation(
            id = "station-x-northern-soul",
            name = "Station X - Northern Soul",
            url = "http://161.97.144.188:4000/",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("northern soul")
        ),
        RadioStation(
            id = "feelings-nts",
            name = "Feelings | NTS",
            url = "https://stream-mixtape-geo.ntslive.net/mixtape27",
            description = "Britse radiozender met muziek en entertainment (London).",
            group = RadioGroup.GB,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("boogie", "disco", "doo-wop", "gospel", "soul")
        ),
        RadioStation(
            id = "netil-radio",
            name = "Netil Radio",
            url = "https://netilradio.out.airtime.pro/netilradio_a",
            description = "Britse dance, club tracks en elektronische muziek.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("ambient", "beats", "breaks", "disco", "electronic", "hiphop")
        ),
        RadioStation(
            id = "classic-fm-hall-of-fame",
            name = "Classic FM Hall of Fame",
            url = "https://icecast.thisisdax.com/ClassicFM-M-HOF",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "heart-yorkshire",
            name = "Heart Yorkshire",
            url = "https://media-sov.musicradio.com/HeartYorkshire",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("pop")
        ),
        RadioStation(
            id = "80s-90s",
            name = "80s 90s",
            url = "http://radioradio.ddns.net:8000/8090",
            description = "Britse radiozender met muziek en entertainment.",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("pop")
        ),
        RadioStation(
            id = "unity-fm",
            name = "Unity FM",
            url = "http://live.canstream.co.uk:8000/unity.mp3",
            description = "Britse radiozender met muziek en entertainment (Birmingham).",
            group = RadioGroup.GB,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("birmingham", "islam")
        ),
    )

    private fun stationsUsBlock1(): List<RadioStation> = listOf(
        RadioStation(
            id = "102-7-kiis-fm",
            name = "102.7 KIIS FM",
            url = "https://stream.revma.ihrhls.com/zc185",
            description = "Populaire zender uit Los Angeles.",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("pop", "top 40")
        ),
        RadioStation(
            id = "181-fm-awesome-80-s",
            name = "181.FM - Awesome 80's",
            url = "http://listen.181fm.com/181-awesome80s_128k.mp3",
            description = "Amerikaanse eighties hitzender.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-beatles",
            name = "181.FM - Beatles",
            url = "http://listen.181fm.com/181-beatles_128k.mp3",
            description = "Uitsluitend muziek van The Beatles.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("beat", "oldies", "pop", "rock", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-comedy-club",
            name = "181.FM - Comedy Club",
            url = "https://listen.181fm.com/181-comedy_128k.mp3",
            description = "Amerikaanse stand-up comedy fragmenten.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("comedy", "talk", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-super-70s",
            name = "181.FM - Super 70s",
            url = "http://listen.181fm.com/181-70s_128k.mp3",
            description = "Amerikaanse zender voor seventies hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("70s", "waynesboro")
        ),
        RadioStation(
            id = "classic-vinyl-hd",
            name = "Classic Vinyl HD",
            url = "https://icecast.walmradio.com:8443/classic",
            description = "Klassieke rock vanaf vinylplaten.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("1930", "1940", "1950", "1960", "beautiful music", "big band", "classic hits", "crooners", "easy", "easy listening", "hd", "jazz", "light orchestral", "lounge", "oldies", "orchestral", "otr", "relaxation", "strings", "swing", "unwind", "walm")
        ),
        RadioStation(
            id = "kopb-91-5-oregon-public-broadcasting-portland-or",
            name = "KOPB 91.5 Oregon Public Broadcasting - Portland, OR",
            url = "http://stream1.opb.org/radio.mp3",
            description = "Publieke radio uit Oregon.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("apm", "culture", "news", "npr", "opb", "politics", "portland", "pri", "public", "talk")
        ),
        RadioStation(
            id = "npr-24-hour-program-stream",
            name = "NPR 24 Hour Program Stream",
            url = "https://npr-ice.streamguys1.com/live.mp3",
            description = "Amerikaanse publieke nieuwszender.",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("news", "news talk", "political", "political talk", "politics", "talk", "talk radio", "world news")
        ),
        RadioStation(
            id = "npr-newscast",
            name = "NPR Newscast",
            url = "https://pd.npr.org/anon.npr-mp3/npr/news/newscast.mp3",
            description = "Korte nieuwsbulletins van NPR.",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("news", "world news")
        ),
        RadioStation(
            id = "radio-paradise-main-mix-128-aac",
            name = "Radio Paradise Main Mix 128 AAC",
            url = "https://stream.radioparadise.com/aac-128",
            description = "Mix van rock, pop, wereldmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("california", "eclectic", "free", "internet", "non-commercial", "paradise", "radio")
        ),
        RadioStation(
            id = "radio-paradise-mellow-mix-320k-aac",
            name = "Radio Paradise Mellow Mix 320k AAC",
            url = "https://stream.radioparadise.com/mellow-320",
            description = "Rustige mix van akoestische muziek.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "AAC",
            genres = listOf("california", "alternative", "eclectic", "mellow", "free", "internet", "non-commercial")
        ),
        RadioStation(
            id = "radio-paradise-rock-mix-320k-aac",
            name = "Radio Paradise Rock Mix 320k AAC",
            url = "https://stream.radioparadise.com/rock-320",
            description = "Stevige en alternatieve rockmix.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "AAC",
            genres = listOf("california", "alternative", "eclectic", "rock", "free", "internet", "non-commercial")
        ),
        RadioStation(
            id = "smoothjazz-com-128k-mp3",
            name = "SmoothJazz.com 128k mp3",
            url = "https://smoothjazz.cdnstream1.com/2585_128.mp3",
            description = "Hedendaagse en soepele jazzmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("monterey", "smooth jazz")
        ),
        RadioStation(
            id = "somafm-groove-salad-128k-mp3",
            name = "SomaFM Groove Salad (128k MP3)",
            url = "https://ice2.somafm.com/groovesalad-128-mp3",
            description = "Relaxte ambient en downtempo beats.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("ambient", "chillout", "downtempo", "groove", "lounge", "sleep")
        ),
        RadioStation(
            id = "somafm-secret-agent-128k-mp3",
            name = "SomaFM Secret Agent (128k MP3)",
            url = "https://ice6.somafm.com/secretagent-128-mp3",
            description = "Spy jazz en lounge muziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("ambient", "downtempo", "jazz", "lounge", "samba", "sixties")
        ),
        RadioStation(
            id = "somafm-space-station-soma-128k-aac",
            name = "SomaFM Space Station Soma (128k AAC)",
            url = "https://ice5.somafm.com/spacestation-128-aac",
            description = "Ambient en elektronische ruimtemuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("ambient", "electronica", "mid-tempo")
        ),
        RadioStation(
            id = "somafm-underground-80s-128k-mp3",
            name = "SomaFM Underground 80s (128k MP3)",
            url = "https://ice2.somafm.com/u80s-128-mp3",
            description = "Alternatieve hits uit de jaren 80.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "new wave", "uk synthpop")
        ),
        RadioStation(
            id = "st-louis-classic-rock",
            name = "St Louis Classic Rock",
            url = "http://74.208.89.18:8000/SLCR_highdef.mp3;",
            description = "Klassieke rock uit Saint Louis.",
            group = RadioGroup.US,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("60s", "70er", "classic rock", "rock")
        ),
        RadioStation(
            id = "walm-old-time-radio",
            name = "WALM - Old Time Radio",
            url = "https://icecast.walmradio.com:8443/otr",
            description = "Klassieke Amerikaanse hoorspelen.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("78", "78-rpm", "78rpm", "classic", "comedy", "drama", "easy listening", "musical", "mystery", "old time radio", "otr", "sci-fi", "v-disc", "vintage", "walm")
        ),
        RadioStation(
            id = "wbbr-1130-bloomberg-radio-new-york-ny",
            name = "WBBR 1130 \"Bloomberg Radio\" New York, NY",
            url = "http://29308.live.streamtheworld.com/WBBRAMAAC_SC",
            description = "Zakelijk nieuws uit New York.",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "AAC+",
            genres = listOf("business news", "economic news")
        ),
        RadioStation(
            id = "wbur-90-9-fm-boston-aac",
            name = "WBUR 90.9 FM Boston [AAC+]",
            url = "http://wbur-sc.streamguys.com/wbur.aac",
            description = "Publieke omroep uit Boston.",
            group = RadioGroup.US,
            bitrate = 63,
            codec = "AAC",
            genres = listOf("news", "npr", "public", "talk")
        ),
        RadioStation(
            id = "wcsp-90-1-c-span-radio-washington-dc",
            name = "WCSP 90.1 \"C-SPAN Radio\" Washington, DC",
            url = "http://26183.live.streamtheworld.com:3690/CSPANRADIO_SC",
            description = "Amerikaanse politieke en publieke zaken.",
            group = RadioGroup.US,
            bitrate = 40,
            codec = "MP3",
            genres = listOf("current affairs", "national news", "news", "politics")
        ),
        RadioStation(
            id = "wdcb-90-9-jazz-blues-chicago-il",
            name = "WDCB 90.9 \"Jazz & Blues\" Chicago, IL",
            url = "http://wdcb-ice.streamguys.org/wdcb128",
            description = "Jazz en blues uit Chicago.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("blues", "chicago", "jazz")
        ),
        RadioStation(
            id = "wnyc-93-9-fm",
            name = "WNYC 93.9 FM",
            url = "https://fm939.wnyc.org/wnycfm.aac",
            description = "Publieke zender uit New York.",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "AAC+",
            genres = listOf("news")
        ),
        RadioStation(
            id = "z100-new-york-s-1-hit-music-station-whtz",
            name = "Z100 - New York's #1 Hit Music Station WHTZ",
            url = "https://stream.revma.ihrhls.com/zc1469",
            description = "Populaire hitzender uit New York.",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("iheart", "liberal", "pop")
        ),
        RadioStation(
            id = "977-country",
            name = ".977 Country",
            url = "https://26343.live.streamtheworld.com/977_COUNTRY_SC",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("country")
        ),
        RadioStation(
            id = "977-hitz",
            name = ".977 Hitz",
            url = "https://15313.live.streamtheworld.com/977_HITS_SC",
            description = "Amerikaans radiostation met muziek en hits (Florida).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hits", "top40")
        ),
        RadioStation(
            id = "radio-paradise-main-mix-eu-320k-aac",
            name = "Radio Paradise Main Mix (EU) 320k AAC",
            url = "https://stream-uk1.radioparadise.com/aac-320",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "AAC",
            genres = listOf("california", "eclectic", "non-commercial", "paradise")
        ),
        RadioStation(
            id = "adroit-jazz-underground",
            name = "Adroit Jazz Underground",
            url = "https://icecast.walmradio.com:8443/jazz",
            description = "Amerikaans radiostation met muziek en hits (Wisconsin).",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("avant-garde", "bebop", "big band", "bop", "combos", "adult contemporary")
        ),
        RadioStation(
            id = "christmas-vinyl-hd",
            name = "Christmas Vinyl HD",
            url = "https://icecast.walmradio.com:8443/christmas",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("christian", "kerst", "easy listening", "hd", "otr", "seasonal")
        ),
        RadioStation(
            id = "walm-hd",
            name = "WALM HD",
            url = "https://icecast.walmradio.com:8443/walm",
            description = "Amerikaans radiostation met muziek en hits (New York NY).",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("christian", "christian music", "contemporary christian", "jesus")
        ),
        RadioStation(
            id = "walm-2-hd",
            name = "WALM 2 HD",
            url = "https://icecast.walmradio.com:8443/walm2",
            description = "Amerikaans radiostation met muziek en hits (New York).",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("choral", "christian", "christian music", "classical music", "hymns", "orchestral")
        ),
        RadioStation(
            id = "101-smooth-jazz",
            name = "101 SMOOTH JAZZ",
            url = "https://jking.cdnstream1.com/b22139_128mp3",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("easy listening", "jazz", "smooth jazz")
        ),
        RadioStation(
            id = "181-fm-old-school-hiphop-rnb",
            name = "181.FM - Old School HipHop/RnB",
            url = "https://listen.181fm.com/181-oldschool_128k.mp3",
            description = "Urban hits, hiphop beats en hedendaagse r&b.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hiphop", "oldschool", "rnb", "waynesboro")
        ),
        RadioStation(
            id = "miami-beach-radio",
            name = "Miami Beach Radio",
            url = "https://streaming.radiostreamlive.com/miamibeachradio_devices",
            description = "Amerikaans radiostation met muziek en hits (Florida).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hits", "ocean drive", "rsl")
        ),
        RadioStation(
            id = "your-classical-relax",
            name = "Your Classical - Relax",
            url = "https://relax.stream.publicradio.org/relax.mp3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classical", "relax")
        ),
        RadioStation(
            id = "rockabilly-radio-net",
            name = "Rockabilly-radio.net",
            url = "http://lin3.ash.fast-serv.com:6026/stream_96",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("rockabilly")
        ),
        RadioStation(
            id = "somafm-poptron",
            name = "SomaFM PopTron",
            url = "https://ice2.somafm.com/poptron-128-mp3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("electropop", "indie", "synthpop")
        ),
        RadioStation(
            id = "voa-chinese-radio",
            name = "VOA Chinese Radio",
            url = "https://voa-ingest.akamaized.net/hls/live/2035206/151_124L/playlist.m3u8",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 140,
            codec = "AAC",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "somafm-left-coast-70s",
            name = "SomaFM Left Coast 70s",
            url = "https://ice2.somafm.com/seventies-320-mp3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("easy listening", "mellow album rock", "rock", "yacht rock")
        ),
        RadioStation(
            id = "somafm-indie-pop-rocks",
            name = "SomaFM Indie Pop Rocks!",
            url = "https://ice6.somafm.com/indiepop-128-aac",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("indie", "indie pop", "indie rock")
        ),
        RadioStation(
            id = "somafm-lush",
            name = "SomaFM Lush",
            url = "https://ice2.somafm.com/lush-128-mp3",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("electronic", "femalevocals", "lounge", "mellow", "vocal")
        ),
        RadioStation(
            id = "ambient-sleeping-pill",
            name = "Ambient Sleeping Pill",
            url = "https://radio.stereoscenic.com/asp-h",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.US,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("ambient", "meditation", "sleep")
        ),
        RadioStation(
            id = "frisky",
            name = "Frisky",
            url = "https://stream2.friskyradio.com/frisky_mp3_hi",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("electronic", "frisky", "new york city", "progressive")
        ),
        RadioStation(
            id = "classic-vinyl-hd-opus",
            name = "Classic Vinyl HD Opus",
            url = "https://icecast.walmradio.com:8443/classic_opus",
            description = "Amerikaans radiostation met muziek en hits (New York NY).",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "OGG",
            genres = listOf("1930", "1940", "1950", "1960", "beautiful music", "big band")
        ),
        RadioStation(
            id = "98-1-kbear",
            name = "98.1 KBEAR",
            url = "https://desertmountainbroadcasting.streamguys1.com/KYYA",
            description = "Amerikaans radiostation met muziek en hits (Montana).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "977-the-mix",
            name = ".977 The Mix",
            url = "http://26343.live.streamtheworld.com:3690/977_MIX_SC",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "90s", "hits", "today")
        ),
        RadioStation(
            id = "977-oldies",
            name = ".977 Oldies",
            url = "https://29318.live.streamtheworld.com/977_OLDIES_SC",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("oldies")
        ),
        RadioStation(
            id = "big-r-radio-80s-metal-fm",
            name = "Big R Radio - 80s Metal FM",
            url = "https://bigrradio.cdnstream1.com/5186_128",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "aor", "glam metal", "hair metal", "hard rock", "metal")
        ),
        RadioStation(
            id = "hard-rock-heaven",
            name = "Hard Rock Heaven",
            url = "https://hydra.cdnstream.com/1521_128",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "glam metal", "hair metal", "hard rock", "metal", "overland park")
        ),
        RadioStation(
            id = "181-fm-the-beat-hiphop-r-b",
            name = "181.FM - The Beat (HipHop/R&B)",
            url = "https://listen.181fm.com/181-beat_128k.mp3",
            description = "Urban hits, hiphop beats en hedendaagse r&b.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hiphop", "rnb", "urban", "waynesboro")
        ),
        RadioStation(
            id = "voa-learning-english",
            name = "VOA Learning English",
            url = "https://voa-ingest.akamaized.net/hls/live/2035234/160_342L/playlist.m3u8",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 140,
            codec = "AAC",
            genres = listOf("learn english", "learn language")
        ),
        RadioStation(
            id = "somafm-metal-detector",
            name = "SomaFM Metal Detector",
            url = "https://ice5.somafm.com/metal-128-aac",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("black metal", "doom metal", "post-punk", "progressive rock", "sludge", "stoner rock")
        ),
        RadioStation(
            id = "love-radio-only-love-songs-70s80s90s-www-love",
            name = "LOVE RADIO Only Love Songs 70s80s90s - www.love.radio",
            url = "http://shoutcast3.streamingmedia.it:3162/",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "AAC+",
            genres = listOf("70s", "80s", "90s", "easy listening", "love songs", "romantic")
        ),
        RadioStation(
            id = "infowars",
            name = "Infowars",
            url = "http://stream-mp3.infowars.com/",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("conspiracies", "conspiracy theories", "information", "news", "survivalism", "talk")
        ),
        RadioStation(
            id = "the-big-80s-station",
            name = "The Big 80s Station",
            url = "http://158.69.114.190:8065/;",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s")
        ),
        RadioStation(
            id = "bassdrive",
            name = "Bassdrive",
            url = "http://bassdrive.radioca.st:8702/",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("drum and bass")
        ),
        RadioStation(
            id = "nbc-news-radio",
            name = "NBC News Radio",
            url = "https://stream.revma.ihrhls.com/zc6043",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("news")
        ),
        RadioStation(
            id = "walm-old-time-radio-opus",
            name = "WALM - Old Time Radio Opus",
            url = "https://icecast.walmradio.com:8443/otr_opus",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "OGG",
            genres = listOf("78", "78-rpm", "78rpm", "classic", "comedy", "drama")
        ),
        RadioStation(
            id = "977-comedy",
            name = ".977 Comedy",
            url = "https://29318.live.streamtheworld.com/977_COMEDY_SC",
            description = "Amerikaans radiostation met muziek en hits (Florida).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("comedy")
        ),
        RadioStation(
            id = "radio-country-live-new-york",
            name = "Radio Country Live New York",
            url = "https://streaming.radiostreamlive.com/radiocountrylive_devices",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("country", "new york city", "rsl")
        ),
        RadioStation(
            id = "977-smooth-jazz",
            name = ".977 Smooth Jazz",
            url = "http://15693.live.streamtheworld.com:3690/977_SMOOJAZZ_SC",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("jazz", "smooth jazz")
        ),
        RadioStation(
            id = "181-fm-highway-181",
            name = "181.FM - Highway 181",
            url = "https://listen.181fm.com/181-highway_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic country", "waynesboro")
        ),
        RadioStation(
            id = "funky-radio-only-funk-music-60-s-70-s",
            name = "FUNKY RADIO - Only Funk Music (60's 70's)",
            url = "https://funkyradio.streamingmedia.it/play.mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("60s", "70s", "70s disco", "80s", "black", "black music")
        ),
        RadioStation(
            id = "radio-marti",
            name = "Radio Marti",
            url = "https://ocb01.akacast.akamaistream.net/7/365/437903/v1/ibb.akacast.akamaistream.net/ocb01",
            description = "Amerikaans radiostation met muziek en hits (Florida).",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("news talk", "talk show")
        ),
        RadioStation(
            id = "2000-fm-rnb-hip-hop",
            name = "2000 FM - RnB & Hip-Hop",
            url = "https://bigrradio.cdnstream1.com/5105_128",
            description = "Urban hits, hiphop beats en hedendaagse r&b.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hiphop", "rnb")
        ),
        RadioStation(
            id = "somafm-fluid",
            name = "SomaFM Fluid",
            url = "https://ice6.somafm.com/fluid-128-mp3",
            description = "Urban hits, hiphop beats en hedendaagse r&b.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("chilled trap", "future soul", "hiphop", "woozy electronica")
        ),
        RadioStation(
            id = "181-fm-80-s-country",
            name = "181.FM - 80's Country",
            url = "https://listen.181fm.com/181-80scountry_128k.mp3",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "country", "waynesboro")
        ),
        RadioStation(
            id = "radio-love-live-new-york",
            name = "Radio Love Live New York",
            url = "https://streaming.radiostreamlive.com/radiolovelive_devices",
            description = "Amerikaans radiostation met muziek en hits (New York).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("love songs", "new york city", "rsl")
        ),
        RadioStation(
            id = "z-92-miami-92-3-fm-wcmq-fm-spanish-broadcasti",
            name = "Z 92 (Miami) - 92.3 FM - WCMQ-FM - Spanish Broadcasting System - Miami, Florida",
            url = "https://liveaudio.lamusica.com/MIA_WCMQ_icy",
            description = "Amerikaans radiostation met muziek en hits (Florida).",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "AAC",
            genres = listOf("923 fm", "entretenimiento", "espaol", "estacin", "florida", "miami")
        ),
        RadioStation(
            id = "the-jazz-groove-east",
            name = "The Jazz Groove - East",
            url = "https://east-mp3-128.streamthejazzgroove.com/stream",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("cool jazz", "fusion", "jazz", "laid-back", "relax")
        ),
        RadioStation(
            id = "fox-news-radio",
            name = "Fox News Radio",
            url = "https://live.amperwave.net/direct/foxnewsradio-foxnewsradioaac-imc?source=fnr.web",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("news")
        ),
        RadioStation(
            id = "101-smooth-jazz-mellow-mix",
            name = "101 SMOOTH JAZZ MELLOW MIX",
            url = "https://streaming.live365.com/b48071_128mp3",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("easy listening", "mellow", "smooth jazz")
        ),
        RadioStation(
            id = "somafm-heavyweight-reggae",
            name = "SomaFM Heavyweight Reggae",
            url = "https://ice5.somafm.com/reggae-256-mp3",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("reggae", "rocksteady", "roots reggae", "ska")
        ),
        RadioStation(
            id = "181-fm-kickin-country",
            name = "181.FM - Kickin' Country",
            url = "https://listen.181fm.com/181-kickincountry_128k.mp3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("country", "pop", "rock", "waynesboro")
        ),
        RadioStation(
            id = "cryosleep",
            name = "Cryosleep",
            url = "http://streams.echoesofbluemars.org:8000/cryosleep",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("ambient", "calm", "nobeat", "sleep", "space")
        ),
        RadioStation(
            id = "70s-80s-disco-funk-modernsoul-boogie",
            name = "70s 80s Disco Funk ModernSoul Boogie",
            url = "https://discofunk.streamingmedia.it/usa",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("1970s", "1980s", "70s", "70er", "70s disco", "80")
        ),
        RadioStation(
            id = "nostalgie-new-york",
            name = "Nostalgie New York",
            url = "https://c32.radioboss.fm:8139/stream",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("60s", "70s", "80s", "90s", "classic hits", "classic rock")
        ),
        RadioStation(
            id = "metal-rock-radio",
            name = "metal rock radio",
            url = "https://kathy.torontocast.com:2800/;",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic rock", "metal", "rock")
        ),
        RadioStation(
            id = "181-fm-true-blues",
            name = "181.FM - True Blues",
            url = "https://listen.181fm.com/181-blues_128k.mp3",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("blues", "waynesboro")
        ),
        RadioStation(
            id = "smooth-jazz-24-7",
            name = "SMOOTH JAZZ 24/7",
            url = "https://jking.cdnstream1.com/b75154_128mp3",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("easy listening", "jazz", "smooth jazz")
        ),
        RadioStation(
            id = "frisky-deep",
            name = "Frisky Deep",
            url = "https://deep.friskyradio.com/friskydeep_aachi",
            description = "Amerikaans radiostation met muziek en hits (New York).",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("new york city")
        ),
        RadioStation(
            id = "somafm-drone-zone",
            name = "SomaFM Drone Zone",
            url = "https://ice2.somafm.com/dronezone-128-mp3",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("ambient", "atmospheric", "chillout", "drone")
        ),
        RadioStation(
            id = "hot-108-jamz",
            name = "Hot 108 JAMZ",
            url = "http://sc.hot108.com:4000/",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("rap hiphop rnb")
        ),
        RadioStation(
            id = "100hitz-top-40",
            name = "100hitz - Top 40",
            url = "https://pureplay.cdnstream1.com/6025_128.mp3?DIST=TuneIn&TGT=TuneIn&maxServers=2&gdpr=0&us_privacy=1YNY&partnertok=eyJhbGciOiJIUzI1NiIsImtpZCI6InR1bmVpbiIsInR5cCI6IkpXVCJ9.eyJ0cnVzdGVkX3BhcnRuZXIiOnRydWUsImlhdCI6MTYzMzk1NTI4MSwiaXNzIjoidGlzcnYifQ.cUMfsrk262BNjQXnfXkKBefQOqoRn2nweLrx5obNPhM",
            description = "Amerikaans radiostation met muziek en hits (Antelope, Ca).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("top40", "us")
        ),
        RadioStation(
            id = "music-lake-relaxation-music-meditation-focus-",
            name = "Music Lake - Relaxation Music, Meditation, Focus, Chill, Nature Sounds",
            url = "http://nap.casthost.net:8626/stream",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "msnbc",
            name = "MSNBC",
            url = "https://tunein.cdnstream1.com/3511_96.mp3",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("news")
        ),
        RadioStation(
            id = "181-fm-90-s-country",
            name = "181.FM - 90's Country",
            url = "https://listen.181fm.com/181-90scountry_128k.mp3",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("90s", "country", "waynesboro")
        ),
        RadioStation(
            id = "intra-nature-radio-meditation-nature-sounds-r",
            name = "intra Nature Radio - Meditation, Nature Sounds, Relaxation, Spa and Sleep Music",
            url = "http://nap.casthost.net:8793/stream",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "megarock-radio-320k",
            name = "Megarock Radio 320k",
            url = "https://stream3.megarockradio.net:80/",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("classic rock", "hard rock", "metal", "requests")
        ),
        RadioStation(
            id = "2000-fm-country",
            name = "2000 FM - Country",
            url = "https://bigrradio.cdnstream1.com/5103_128",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("country")
        ),
        RadioStation(
            id = "bob-s-ska-radio",
            name = "Bob's Ska Radio",
            url = "http://51.255.235.165:5528/stream",
            description = "Amerikaans radiostation met muziek en hits (Tacoma, Washington).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("punk", "reggae", "rocksteady", "ska")
        ),
        RadioStation(
            id = "radio-yar-live",
            name = "Radio Yar Live",
            url = "http://192.34.153.102:8000/RadioYAR.mp3",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "kqed-88-5-san-francisco-ca",
            name = "KQED 88.5 San Francisco, CA",
            url = "https://streams.kqed.org/kqedradio.m3u",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "MP3",
            genres = listOf("npr", "public radio", "san francisco")
        ),
        RadioStation(
            id = "181-fm-the-eagle-classic",
            name = "181.FM - The Eagle (Classic)",
            url = "https://listen.181fm.com/181-eagle_128k.mp3",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic rock", "waynesboro")
        ),
        RadioStation(
            id = "somafm-deep-space-one",
            name = "SomaFM Deep Space One",
            url = "https://ice6.somafm.com/deepspaceone-32-aac",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "AAC",
            genres = listOf("ambient", "electronic", "space")
        ),
        RadioStation(
            id = "my70sradio",
            name = "My70sRadio",
            url = "http://usa14.fastcast4u.com:5132/stream",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("70s", "chicago", "classic hits")
        ),
        RadioStation(
            id = "old-school-hip-hop-urbanradio-com",
            name = "Old School Hip Hop - Urbanradio.com",
            url = "https://hydra.cdnstream.com/1540_128",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "181-fm-80-s-hairband",
            name = "181.FM - 80's HairBand",
            url = "https://listen.181fm.com/181-hairband_128k.mp3",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "hair metal", "metal", "waynesboro")
        ),
        RadioStation(
            id = "somafm-boot-liquor",
            name = "SomaFM Boot Liquor",
            url = "https://ice6.somafm.com/bootliquor-320-mp3",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("americana", "country")
        ),
        RadioStation(
            id = "181-fm-90-s-alternative",
            name = "181.FM - 90's Alternative",
            url = "https://listen.181fm.com/181-90salt_128k.mp3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("90s", "alternative", "waynesboro")
        ),
        RadioStation(
            id = "wsm-650-nashville-tn",
            name = "WSM 650 Nashville, TN",
            url = "http://stream01048.westreamradio.com/wsm-am-mp3",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("country", "grand ole opry", "nashville")
        ),
        RadioStation(
            id = "ambient-modern",
            name = "Ambient Modern",
            url = "https://radio.stereoscenic.com/mod-h",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.US,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("ambient", "chillout", "non-commercial", "relaxation music", "relaxing")
        ),
        RadioStation(
            id = "181-fm-the-rock-hardrock",
            name = "181.FM - The Rock! (HardRock)",
            url = "https://listen.181fm.com/181-hardrock_128k.mp3",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hard rock", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-real-country",
            name = "181.FM - Real Country",
            url = "https://listen.181fm.com/181-realcountry_128k.mp3",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("country", "waynesboro")
        ),
        RadioStation(
            id = "kpfa",
            name = "KPFA",
            url = "https://streams.kpfa.org:8443/kpfa",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 120,
            codec = "MP3",
            genres = listOf("berkeley")
        ),
        RadioStation(
            id = "somafm-sonic-universe",
            name = "SomaFM Sonic Universe",
            url = "https://ice5.somafm.com/sonicuniverse-128-mp3",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("avant-garde", "eclectic", "jazz")
        ),
        RadioStation(
            id = "whisperings-solo-piano-radio",
            name = "Whisperings Solo Piano Radio",
            url = "http://pianosolo.streamguys.net/live",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("classical", "junction city")
        ),
        RadioStation(
            id = "truckers-radio-usa",
            name = "Truckers Radio USA",
            url = "https://streamer.radio.co/s81d30349a/low",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "AAC",
            genres = listOf("classic country", "country", "news", "talk", "truck-driving country")
        ),
        RadioStation(
            id = "today-s-hot-country",
            name = "Today's Hot Country",
            url = "http://ice.stream101.com:9016/stream",
            description = "Amerikaans radiostation met muziek en hits (Michigan).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic country", "grand rapids", "new country")
        ),
        RadioStation(
            id = "somafm-suburbs-of-goa",
            name = "SomaFM Suburbs of Goa",
            url = "https://ice5.somafm.com/suburbsofgoa-128-aac",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("desi-influenced asian", "world beats")
        ),
        RadioStation(
            id = "trap-radio-trap-radio",
            name = "TRAP RADIO TRAP.radio",
            url = "https://trapradio.streamingmedia.it/play",
            description = "Amerikaans radiostation met muziek en hits (New York).",
            group = RadioGroup.US,
            bitrate = 130,
            codec = "AAC+",
            genres = listOf("trap")
        ),
        RadioStation(
            id = "comedy-104-radiostorm",
            name = "Comedy 104 - Radiostorm",
            url = "https://ais-sa5.cdnstream1.com/b42761_64mp3",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("comedy")
        ),
        RadioStation(
            id = "100hitz-the-mix-80s-90s-today-s-hits",
            name = "100hitz The Mix - 80s 90s & Today's Hits",
            url = "http://pureplay.cdnstream1.com/6038_128.mp3?DIST=TuneIn&TGT=TuneIn&maxServers=2&gdpr=0&us_privacy=1YNY&partnertok=eyJhbGciOiJIUzI1NiIsImtpZCI6InR1bmVpbiIsInR5cCI6IkpXVCJ9.eyJ0cnVzdGVkX3BhcnRuZXIiOnRydWUsImlhdCI6MTYzMzk1Nzc4NCwiaXNzIjoidGlzcnYifQ.pcgS3hF5YBvvbD9rJO3OMBWPgEGE037nPVwPu4hamPY%22",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "90s", "todays hits")
        ),
    )

    private fun stationsUsBlock2(): List<RadioStation> = listOf(
        RadioStation(
            id = "somafm-beat-blender",
            name = "SomaFM Beat Blender",
            url = "https://ice5.somafm.com/beatblender-128-mp3",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("chillout", "deep house", "downtempo", "electronica")
        ),
        RadioStation(
            id = "classic-rock-109",
            name = "Classic Rock 109",
            url = "http://listen.classicrock109.com:10042/",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("rock", "classical")
        ),
        RadioStation(
            id = "your-classical-peaceful-piano",
            name = "Your Classical - Peaceful Piano",
            url = "https://peacefulpiano.stream.publicradio.org/peacefulpiano.mp3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "radio-paradise-rock-mix-flac",
            name = "Radio Paradise Rock Mix FLAC",
            url = "https://stream.radioparadise.com/rock-flac",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 1441,
            codec = "OGG",
            genres = listOf("california", "alternative", "eclectic", "rock", "non-commercial")
        ),
        RadioStation(
            id = "america-s-country",
            name = "America's Country",
            url = "https://ais-sa2.cdnstream1.com/1976_128.mp3",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("2000s country", "90s country", "americas country", "classic country", "country", "country music")
        ),
        RadioStation(
            id = "pulseedm-dance-music-radio",
            name = "PulseEDM Dance Music Radio",
            url = "http://pulseedm.cdnstream1.com:8124/1373_128",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dubstep", "electronic", "pop", "techno", "trance")
        ),
        RadioStation(
            id = "1-hits-80s",
            name = "#1 HITS 80s",
            url = "https://makri.cdnstream.com/1898_128",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("1980s", "80s", "80er", "annes 80", "hits 80s", "the best of 80s")
        ),
        RadioStation(
            id = "977-90s",
            name = ".977 90s",
            url = "http://26433.live.streamtheworld.com:3690/977_90_SC",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("90s")
        ),
        RadioStation(
            id = "the-ultimate-art-bell",
            name = "The Ultimate Art Bell",
            url = "https://stream.willstare.com:8450/",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "MP3",
            genres = listOf("art bell", "coast to coast am", "conspiracies", "conspiracy theories", "paranormal")
        ),
        RadioStation(
            id = "funky-corner-radio-usa",
            name = "_Funky Corner Radio (USA)",
            url = "https://ais-sa2.cdnstream1.com/2447_192.mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("70s", "70s disco", "80s", "black", "black music", "disco")
        ),
        RadioStation(
            id = "smooth-jazz-247-new",
            name = "Smooth Jazz 247 (new)",
            url = "https://streaming.live365.com/b75154_128mp3",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("smooth jazz")
        ),
        RadioStation(
            id = "frisky-chill",
            name = "Frisky Chill",
            url = "https://chill.friskyradio.com/friskychill_mp3_high",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("chillout", "electronic", "new york city")
        ),
        RadioStation(
            id = "977-jamz",
            name = ".977 Jamz",
            url = "http://15113.live.streamtheworld.com:3690/977_JAMZ_SC",
            description = "Urban hits, hiphop beats en hedendaagse r&b.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hiphop", "rnb", "soul")
        ),
        RadioStation(
            id = "christian-power-praise-dot-net",
            name = "Christian Power Praise Dot Net",
            url = "https://listen.christianrock.net/stream/13/",
            description = "Amerikaans radiostation met muziek en hits (Missouri).",
            group = RadioGroup.US,
            bitrate = 120,
            codec = "AAC",
            genres = listOf("christian", "praise", "worship", "christianpowerpraisenet", "cppdn")
        ),
        RadioStation(
            id = "indie-x-fm",
            name = "Indie X FM",
            url = "http://kathy.torontocast.com:2690/stream",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("alternative rock", "alternative wave", "electronic", "indie", "indie pop", "indie rock")
        ),
        RadioStation(
            id = "radio-paradise-mellow-mix-flac",
            name = "Radio Paradise Mellow Mix FLAC",
            url = "https://stream.radioparadise.com/mellow-flac",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 1441,
            codec = "OGG",
            genres = listOf("california", "alternative", "eclectic", "mellow", "non-commercial")
        ),
        RadioStation(
            id = "gotradio-top-40",
            name = "GotRadio - Top 40",
            url = "https://pureplay.cdnstream1.com/6024_128.mp3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("rock")
        ),
        RadioStation(
            id = "gotradio-90s-alternative",
            name = "GotRadio - 90s Alternative",
            url = "https://pureplay.cdnstream1.com/6039_128.mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("90s")
        ),
        RadioStation(
            id = "big-r-radio-80s-and-90s-pop-mix",
            name = "Big R Radio - 80s and 90s Pop Mix",
            url = "https://bigrradio.cdnstream1.com/5183_128",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "90s", "classic hits", "pop")
        ),
        RadioStation(
            id = "181-fm-classic-hits-181",
            name = "181.FM - Classic Hits 181",
            url = "https://listen.181fm.com/181-greatoldies_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic hits", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-classical-guitar",
            name = "181.FM - Classical Guitar",
            url = "https://listen.181fm.com/181-classicalguitar_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classical guitar", "guitar", "waynesboro")
        ),
        RadioStation(
            id = "radiostorm-comedy-104",
            name = "Radiostorm - Comedy 104",
            url = "https://streaming.live365.com/b42761_64mp3",
            description = "Amerikaans radiostation met muziek en hits (Kansas City KS).",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("comedy", "comedy scene", "speech", "spoken", "spoken word", "standup")
        ),
        RadioStation(
            id = "bloomberg-99-1-105-7-hd2",
            name = "Bloomberg 99.1/105.7 HD2",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/WBBRDCAAC.aac",
            description = "Amerikaans radiostation met muziek en hits (Bowie MD).",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "AAC+",
            genres = listOf("business news")
        ),
        RadioStation(
            id = "thegooshradio-deep-house",
            name = "Thegooshradio Deep House",
            url = "http://eu2.fastcast4u.com:3732/stream/1/",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("deep house", "electro deep", "electronic", "house", "remix", "vocal")
        ),
        RadioStation(
            id = "hd-radio-classic-rock",
            name = "hd radio - classic rock",
            url = "http://rosetta.shoutca.st:8352/stream",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic rock")
        ),
        RadioStation(
            id = "radiostorm-rock-104-classic-rock",
            name = "Radiostorm - Rock 104 - Classic Rock",
            url = "https://streaming.live365.com/b47785_128mp3",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("60s", "70s", "80s", "classic rock", "oldies", "rock")
        ),
        RadioStation(
            id = "dnb-edm",
            name = "DnB&EDM",
            url = "https://edmdnb.com:448/radio/8000/radio.mp3",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("chillstep", "dnb", "drum  bass", "drum and bass", "dubstep", "electronic")
        ),
        RadioStation(
            id = "the-independent-fm",
            name = "The Independent FM",
            url = "https://listen.radioking.com/radio/293701/stream/340084",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("indie", "indie music", "indie rock")
        ),
        RadioStation(
            id = "cool-jazz-florida",
            name = "Cool Jazz Florida",
            url = "http://162.244.80.20:6948/",
            description = "Amerikaans radiostation met muziek en hits (Florida).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("cool jazz")
        ),
        RadioStation(
            id = "kexp-90-3-seattle-wa",
            name = "KEXP 90.3 Seattle, WA",
            url = "http://live-mp3-128.kexp.org/kexp128.mp3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 134,
            codec = "AAC",
            genres = listOf("alternative rock", "indie", "public radio", "seattle", "variety")
        ),
        RadioStation(
            id = "1460-espn-deportes",
            name = "1460 ESPN Deportes",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/KENOAMAAC.aac",
            description = "Amerikaans radiostation met muziek en hits (Las Vegas NV).",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "AAC+",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "radiostorm-at-work-104",
            name = "Radiostorm - At Work 104",
            url = "https://streaming.live365.com/b30572_128mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("1970s", "70 80 hits", "70s", "70s soft rock", "80s soft rock", "adult hits")
        ),
        RadioStation(
            id = "181-fm-soul",
            name = "181.FM - Soul",
            url = "https://listen.181fm.com/181-soul_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("soul", "waynesboro")
        ),
        RadioStation(
            id = "nu-metal-radio",
            name = "Nu Metal Radio",
            url = "https://stream.revma.ihrhls.com/zc9483/hls.m3u8",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 24,
            codec = "AAC",
            genres = listOf("hard rock", "metal", "nu metal")
        ),
        RadioStation(
            id = "deeper-shades-of-house",
            name = "Deeper Shades Of House",
            url = "https://andromeda.housejunkie.ca:8000/radio.mp3",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dance", "deep house", "electronic")
        ),
        RadioStation(
            id = "radio-free-phoenix",
            name = "Radio Free Phoenix",
            url = "http://69.162.73.34:8124/;stream.nsv",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("60s", "70s", "80s", "90s", "alternative", "commercial free")
        ),
        RadioStation(
            id = "somafm-folk-forward",
            name = "SomaFM Folk Forward",
            url = "https://ice2.somafm.com/folkfwd-128-aac",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("alt-folk", "indie folk", "occasional folk classics")
        ),
        RadioStation(
            id = "somafm-seven-inch-soul",
            name = "SomaFM Seven Inch Soul",
            url = "https://ice6.somafm.com/7soul-128-mp3",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 160,
            codec = "MP3",
            genres = listOf("soul")
        ),
        RadioStation(
            id = "sfliny-alternative-80-s",
            name = "Sfliny Alternative 80's",
            url = "https://ec4.yesstreaming.net:2180/",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("80s", "new wave")
        ),
        RadioStation(
            id = "somafm-def-con-radio",
            name = "SomaFM DEF CON Radio",
            url = "https://ice2.somafm.com/defcon-128-aac",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("ambient", "chill", "defcon", "electronic", "hacker", "non-commercial")
        ),
        RadioStation(
            id = "fox-news",
            name = "Fox News",
            url = "https://247preview.foxnews.com/hls/live/2020027/fncv3preview/primary.m3u8",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 311,
            codec = "MP3",
            genres = listOf("fox news", "news")
        ),
        RadioStation(
            id = "motown-radio",
            name = "Motown Radio",
            url = "http://94.23.159.187:9990/;",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("motown", "oldies", "retro", "retro rb")
        ),
        RadioStation(
            id = "all-underground-hip-hop-radio",
            name = "All Underground Hip Hop Radio",
            url = "https://stream.radiojar.com/c1912tk5rtzuv",
            description = "Urban hits, hiphop beats en hedendaagse r&b.",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("hiphop")
        ),
        RadioStation(
            id = "antioch-otr",
            name = "Antioch OTR",
            url = "http://208.115.216.90:8000/listen",
            description = "Amerikaans radiostation met muziek en hits (Illinois).",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "salsa-one-radio",
            name = "Salsa One Radio",
            url = "http://server7.servistreaming.com:10006/stream",
            description = "Amerikaans radiostation met muziek en hits (Florida).",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("salsa")
        ),
        RadioStation(
            id = "red-state-talk-radio",
            name = "Red State Talk Radio",
            url = "https://s2.radio.co/s572ad25f7/listen",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("conservative talk", "constitutionalists", "libertarian")
        ),
        RadioStation(
            id = "cnn-international-audio",
            name = "CNN International Audio",
            url = "https://tunein.cdnstream1.com/3519_96.aac",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "AAC",
            genres = listOf("news", "tv audio", "world news", "world news channels")
        ),
        RadioStation(
            id = "radio-new-york-live",
            name = "Radio New York Live",
            url = "https://streaming.radiostreamlive.com/radionylive_devices",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "90s", "new york city", "pop", "rsl")
        ),
        RadioStation(
            id = "bananavision-star-trek",
            name = "Bananavision Star Trek",
            url = "http://bananavision.tv:8000/trekmobile.mp3",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("star trek", "television", "tv")
        ),
        RadioStation(
            id = "big-r-radio-golden-oldies",
            name = "Big R Radio - Golden Oldies",
            url = "https://bigrradio.cdnstream1.com/5198_128",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic hits", "oldies")
        ),
        RadioStation(
            id = "all-blues-radio",
            name = "All Blues Radio",
            url = "http://equinox.shoutca.st:8788/;",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("blues")
        ),
        RadioStation(
            id = "radiostorm-oldies-104",
            name = "Radiostorm - Oldies 104",
            url = "https://das-edge27-sa23-lax02.cdnstream.com/1076_128",
            description = "Amerikaans radiostation met muziek en hits (Kansas City KS).",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "181-fm-energy-98",
            name = "181.FM - Energy 98",
            url = "https://listen.181fm.com/181-energy98_128k.mp3",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dance", "house", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-the-mix",
            name = "181.FM - The Mix",
            url = "https://listen.181fm.com/181-themix_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic hits", "pop", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-lite-80-s",
            name = "181.FM - Lite 80's",
            url = "https://listen.181fm.com/181-lite80s_128k.mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "waynesboro")
        ),
        RadioStation(
            id = "iheart-radio-cafe",
            name = "iHeart Radio Café",
            url = "http://stream.revma.ihrhls.com/zc6951/hls.m3u8",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.US,
            bitrate = 24,
            codec = "AAC",
            genres = listOf("70s", "80s", "classic rock", "mellow album rock")
        ),
        RadioStation(
            id = "radio-paradise-main-mix-flac",
            name = "Radio Paradise Main Mix FLAC",
            url = "https://stream.radioparadise.com/flac",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 1441,
            codec = "OGG",
            genres = listOf("california", "eclectic", "non-commercial", "paradise")
        ),
        RadioStation(
            id = "best-net-radio-80s-metal",
            name = "Best Net Radio - 80s Metal",
            url = "https://bigrradio-edge1.cdnstream.com/5146_128",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("80s", "metal")
        ),
        RadioStation(
            id = "crooner-radio-frank-sinatra",
            name = "CROONER radio Frank Sinatra",
            url = "https://croonerradio_franksinatra.ice.infomaniak.ch/croonerradio-franksinatra-midfi.mp3",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "181-fm-fusion-jazz",
            name = "181.FM - Fusion Jazz",
            url = "https://listen.181fm.com/181-fusionjazz_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("fusion jazz", "waynesboro")
        ),
        RadioStation(
            id = "100hitz-hot-hitz",
            name = "100hitz Hot Hitz",
            url = "https://pureplay.cdnstream1.com/6027_128.mp3?DIST=TuneIn&TGT=TuneIn&maxServers=2&gdpr=0&us_privacy=1YNY&partnertok=eyJhbGciOiJIUzI1NiIsImtpZCI6InR1bmVpbiIsInR5cCI6IkpXVCJ9.eyJ0cnVzdGVkX3BhcnRuZXIiOnRydWUsImlhdCI6MTYzMzk1NjY1OSwiaXNzIjoidGlzcnYifQ.qFjTFowI3sAHS4IFwRsz-zxLYbgTlfZFse1AtCH642s",
            description = "Amerikaans radiostation met muziek en hits (Antelope, Ca).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "soma-fm-groove-salad-320k-aac-hls",
            name = "Soma FM Groove Salad 320K AAC HLS",
            url = "https://hls.somafm.com/hls/groovesalad/320k/program.m3u8",
            description = "Amerikaans radiostation met muziek en hits (San Francisco CA).",
            group = RadioGroup.US,
            bitrate = 320000,
            codec = "MP4",
            genres = listOf("groove", "somafm")
        ),
        RadioStation(
            id = "181-fm-good-time-oldies-radio",
            name = "181.FM - Good Time Oldies Radio",
            url = "https://listen.181fm.com/181-goodtime_128k.mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("oldies", "waynesboro")
        ),
        RadioStation(
            id = "best-net-radio-country-oldies",
            name = "Best Net Radio - Country Oldies",
            url = "https://bigrradio.cdnstream1.com/5158_128?listenerid=43889c39c8ecf4f87725056b0d737597&cb=179032.mp3",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic country")
        ),
        RadioStation(
            id = "hardradio-mp3",
            name = "HardRadio [MP3]",
            url = "http://144.217.29.205/",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("metal", "rock")
        ),
        RadioStation(
            id = "tu-94-9",
            name = "Tu 94.9",
            url = "https://stream.revma.ihrhls.com/zc577",
            description = "Amerikaans radiostation met muziek en hits (Miami Beach FL).",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("spanish")
        ),
        RadioStation(
            id = "80s-hits",
            name = "__80s HITS",
            url = "https://stream.laut.fm/80sexitos",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("70s", "80s", "90s", "disco", "romantic")
        ),
        RadioStation(
            id = "christian-talk-fm",
            name = "Christian Talk FM",
            url = "https://ample.radiojar.com/cm4by4kt2ceuv",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("christian talk", "political talk")
        ),
        RadioStation(
            id = "181-fm-reggae-roots",
            name = "181.FM - Reggae Roots",
            url = "http://listen.181fm.com/181-reggae_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("reggae", "waynesboro")
        ),
        RadioStation(
            id = "the-jazz-groove-west",
            name = "The Jazz Groove (West)",
            url = "https://west-aac-64.streamthejazzgroove.com/stream",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "AAC",
            genres = listOf("jazz", "laid-back jazz")
        ),
        RadioStation(
            id = "somafm-groove-salad-classic",
            name = "SomaFM Groove Salad Classic",
            url = "https://ice5.somafm.com/gsclassic-128-mp3",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.US,
            bitrate = 160,
            codec = "MP3",
            genres = listOf("ambient", "downtempo", "early 2000s")
        ),
        RadioStation(
            id = "cbs-news",
            name = "CBS News",
            url = "https://cbsn-us.cbsnstream.cbsnews.com/out/v1/55a8648e8f134e82a470f83d562deeca/master.m3u8",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 273,
            codec = "AAC",
            genres = listOf("cbs", "news")
        ),
        RadioStation(
            id = "hd-radio-classic-rock-usa-128k-mp3",
            name = "HD Radio - Classic Rock (USA) 128k mp3",
            url = "https://hdradioclassicrock-rfritschka.radioca.st/;",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic rock")
        ),
        RadioStation(
            id = "radio-paradise-world-etc-mix-320k-aac",
            name = "Radio Paradise World/Etc Mix 320k AAC",
            url = "https://stream.radioparadise.com/world-etc-320",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "AAC",
            genres = listOf("california", "eclectic", "world music", "non-commercial")
        ),
        RadioStation(
            id = "181-fm-power-181-top-40",
            name = "181.FM - Power 181 (Top 40)",
            url = "https://listen.181fm.com/181-power_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "top40", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-the-heart-love-songs",
            name = "181.FM - The Heart (Love Songs)",
            url = "https://listen.181fm.com/181-heart_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("love songs", "waynesboro")
        ),
        RadioStation(
            id = "mega-96-3-los-angeles-96-3-fm-kxol-fm-spanish",
            name = "Mega 96.3 (Los Angeles) - 96.3 FM - KXOL-FM - Spanish Broadcasting System - Los Angeles, California",
            url = "https://liveaudio.lamusica.com/LA_KXOL_icy",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("963 fm", "amrica", "california", "entretenimiento", "espaol", "estacin")
        ),
        RadioStation(
            id = "gangstaville-radio",
            name = "Gangstaville Radio",
            url = "https://stream.radio.co/s1cffd7347/listen",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hiphop", "indie", "miami", "rnb", "soul")
        ),
        RadioStation(
            id = "181-fm-rock-181",
            name = "181.FM - Rock 181",
            url = "https://listen.181fm.com/181-rock_128k.mp3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("rock", "waynesboro")
        ),
        RadioStation(
            id = "wwoz-90-7-new-orleans-la",
            name = "WWOZ 90.7 New Orleans, LA",
            url = "http://wwoz-sc.streamguys.com/wwoz-hi.mp3",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("blues", "jazz", "new orleans", "non-commercial")
        ),
        RadioStation(
            id = "wskq-mega-97-9",
            name = "WSKQ Mega 97.9",
            url = "https://liveaudio.lamusica.com/NY_WSKQ_icy?listenerid=94d1ac3bf877b65e4e17cd7e9bfec132&awparams=companionAds%3Atrue&aw_0_1st.version=1.1.12%3Ahtml5&aw_0_1st.playerid=lamusica.web.mobile&aw_0_1st.skey=1690194521&sw_bp=1",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "big-r-radio-country-gold",
            name = "Big R Radio - Country Gold",
            url = "https://bigrradio.cdnstream1.com/5195_128",
            description = "Amerikaans radiostation met muziek en hits (Washington).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic country")
        ),
        RadioStation(
            id = "181-fm-uk-top-40",
            name = "181.FM - UK top 40",
            url = "https://listen.181fm.com/181-uktop40_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "top40", "waynesboro")
        ),
        RadioStation(
            id = "infowars-aac-stream",
            name = "Infowars AAC Stream",
            url = "http://streams.infowars.com/alexjonesshow-aac",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "AAC+",
            genres = listOf("conspiracies", "conspiracy theories", "information", "news", "survivalism", "talk")
        ),
        RadioStation(
            id = "big-r-radio-70s-and-80s-pop-mix",
            name = "Big R Radio - 70s and 80s Pop Mix",
            url = "https://bigrradio.cdnstream1.com/5181_128",
            description = "Amerikaans radiostation met muziek en hits (Washington).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic hits", "pop")
        ),
        RadioStation(
            id = "radio-rock-on",
            name = "Radio Rock On",
            url = "https://streaming.radiostreamlive.com/radiorockon_devices",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic rock", "los angeles", "rsl")
        ),
        RadioStation(
            id = "christian-fm",
            name = "Christian FM",
            url = "https://stream.dar.fm/27203",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("christian", "christian contemporary")
        ),
        RadioStation(
            id = "fox-sports-radio-la",
            name = "Fox Sports Radio - LA",
            url = "https://stream.revma.ihrhls.com/zc4732",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("sports")
        ),
        RadioStation(
            id = "christian-rock-dot-net",
            name = "Christian Rock Dot Net",
            url = "https://listen.christianrock.net/stream/11/",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 120,
            codec = "AAC",
            genres = listOf("christian", "rock", "christian rock", "christianrocknet", "crdn")
        ),
        RadioStation(
            id = "disco-studio-54",
            name = "Disco Studio 54",
            url = "https://maiban00.radioca.st/stream",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("disco")
        ),
        RadioStation(
            id = "scott-shannon-s-true-oldies-channel",
            name = "Scott Shannon's True Oldies Channel",
            url = "https://streaming.live365.com/b92108_128mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("1950s", "1960s", "1970s", "50s", "60s", "70s")
        ),
        RadioStation(
            id = "wfmu-91-1-east-orange-nj",
            name = "WFMU 91.1 East Orange, NJ",
            url = "https://stream0.wfmu.org/freeform-high.aac",
            description = "Amerikaans radiostation met muziek en hits (New Jersey).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("east orange", "freeform", "jersey city", "new york city", "no ads", "non-commercial")
        ),
        RadioStation(
            id = "nyc-house-radio",
            name = "NYC House Radio",
            url = "http://www.ophanim.net:8400/;",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("electronic", "house")
        ),
        RadioStation(
            id = "purerock-us-america-s-pure-rock",
            name = "PureRock.US - America's Pure Rock",
            url = "http://rosetta.shoutca.st:8524/",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("americas pure rock", "hard rock", "metal", "new rock", "purerock", "the greaseman")
        ),
        RadioStation(
            id = "horror-theatre",
            name = "Horror Theatre",
            url = "https://ec4.yesstreaming.net:1230/stream",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "MP3",
            genres = listOf("old time radio")
        ),
        RadioStation(
            id = "radio-paradise-main-mix-eu-flac-meta",
            name = "Radio Paradise Main Mix (EU) FLAC+meta",
            url = "https://stream-uk1.radioparadise.com/flacm",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 1442,
            codec = "OGG",
            genres = listOf("california", "eclectic", "non-commercial", "paradise")
        ),
        RadioStation(
            id = "somafm-dub-step-beyond",
            name = "SomaFM Dub Step Beyond",
            url = "https://ice5.somafm.com/dubstep-128-mp3",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("deep bass", "dub", "dubstep")
        ),
        RadioStation(
            id = "gotradio-hip-hop-stop",
            name = "GotRadio Hip Hop Stop",
            url = "https://pureplay.cdnstream1.com/6041_128.mp3",
            description = "Urban hits, hiphop beats en hedendaagse r&b.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hiphop")
        ),
        RadioStation(
            id = "lofi-24-7",
            name = "Lofi 24/7",
            url = "https://usa9.fastcast4u.com/proxy/jamz?mp=/1",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("chillout", "lofi")
        ),
        RadioStation(
            id = "sfliny-70s-classic-rock",
            name = "Sfliny 70s Classic Rock",
            url = "https://ec4.yesstreaming.net:1740/",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("70s rock", "classic rock")
        ),
        RadioStation(
            id = "2000-fm-alternative-rock",
            name = "2000 FM - Alternative Rock",
            url = "https://bigrradio.cdnstream1.com/5101_128",
            description = "Amerikaans radiostation met muziek en hits (Washington).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("alternative rock")
        ),
        RadioStation(
            id = "station",
            name = "美国中文电台-旧金山",
            url = "http://radiokest.serverroom.us:6670/;?type=http&nocache=3295",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 48,
            codec = "MP3",
            genres = listOf("chinese", "news", "public radio")
        ),
        RadioStation(
            id = "bloomberg-radio-boston",
            name = "Bloomberg Radio Boston",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/WRCAAMAAC.aac",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 112,
            codec = "AAC+",
            genres = listOf("talk")
        ),
        RadioStation(
            id = "begoodradio-com-80s-metal",
            name = "Begoodradio.com 80s metal",
            url = "https://bigrradio.cdnstream1.com/5212_128",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("metal", "rock")
        ),
        RadioStation(
            id = "easy-hits-miami-south-florida",
            name = "Easy Hits Miami South Florida",
            url = "http://144.217.158.59:5140/;",
            description = "Amerikaans radiostation met muziek en hits (Florida, Miami).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "organlive-organ-music",
            name = "Organlive - Organ Music",
            url = "http://play.organlive.com:7000/192",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("classical", "organ")
        ),
        RadioStation(
            id = "wrvo-3-bbc-world-service-stream-oswego-ny",
            name = "WRVO-3 BBC World Service Stream - Oswego, NY",
            url = "http://29312.live.streamtheworld.com:3690/WRVOHD3_SC",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 24,
            codec = "MP3",
            genres = listOf("bbc", "low bandwidth", "news", "oswego", "world news")
        ),
        RadioStation(
            id = "werave-music-radio-01-dark-and-underground",
            name = "WeRave Music Radio 01 - Dark and Underground",
            url = "https://stream.zeno.fm/pjktyby8dn5tv",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("dance", "deep house", "electronic", "electronica", "house", "iconyc")
        ),
        RadioStation(
            id = "181-fm-techno-club",
            name = "181.FM - Techno Club",
            url = "https://listen.181fm.com/181-technoclub_128k.mp3",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("techno", "waynesboro")
        ),
        RadioStation(
            id = "100hitz-hip-hop",
            name = "100hitz - Hip Hop",
            url = "https://pureplay.cdnstream1.com/6042_128.mp3?DIST=TuneIn&TGT=TuneIn&maxServers=2&gdpr=0&us_privacy=1YNY&partnertok=eyJhbGciOiJIUzI1NiIsImtpZCI6InR1bmVpbiIsInR5cCI6IkpXVCJ9.eyJ0cnVzdGVkX3BhcnRuZXIiOnRydWUsImlhdCI6MTYzMzk1NzMwMSwiaXNzIjoidGlzcnYifQ.304XDmX1AZJCylkYdV5G8PlaYlNeCUPPYQBcPiVox7I",
            description = "Amerikaans radiostation met muziek en hits (Antelope, CA).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "red-state-talk-radio-encore",
            name = "Red State Talk Radio Encore",
            url = "https://s2.radio.co/sf03a6a4b2/listen",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("conservative talk", "libertarian")
        ),
        RadioStation(
            id = "24-7-comedy",
            name = "24/7 Comedy",
            url = "https://stream.revma.ihrhls.com/zc4902",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("comedy", "talk")
        ),
        RadioStation(
            id = "radio-shadow-rock-mix",
            name = "Radio Shadow Rock Mix",
            url = "http://162.244.80.131:8052/",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("adult album alternative", "indie", "indie rock", "pop", "rock")
        ),
        RadioStation(
            id = "3abn-radio",
            name = "3ABN Radio",
            url = "http://war.str3am.com:7180/live",
            description = "Amerikaans radiostation met muziek en hits (Illinois).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("children", "christian")
        ),
    )

    private fun stationsUsBlock3(): List<RadioStation> = listOf(
        RadioStation(
            id = "181-fm-true-r-b",
            name = "181.FM - True R&B",
            url = "https://listen.181fm.com/181-rnb_128k.mp3",
            description = "Urban hits, hiphop beats en hedendaagse r&b.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("rnb", "urban", "waynesboro")
        ),
        RadioStation(
            id = "100hitz-indie-rock",
            name = "100hitz - Indie Rock",
            url = "https://pureplay.cdnstream1.com/6056_64.aac?DIST=TuneIn&TGT=TuneIn&maxServers=2&gdpr=0&us_privacy=1YNY&partnertok=eyJhbGciOiJIUzI1NiIsImtpZCI6InR1bmVpbiIsInR5cCI6IkpXVCJ9.eyJ0cnVzdGVkX3BhcnRuZXIiOnRydWUsImlhdCI6MTYzMzk1ODAzMywiaXNzIjoidGlzcnYifQ.iRK4czQtolWgtNsj8Uy5lioP0EoZu1wCuvj2VwsCs3o",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("indie rock")
        ),
        RadioStation(
            id = "181-fm-mellow-gold",
            name = "181.FM - Mellow Gold",
            url = "https://listen.181fm.com/181-mellow_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic hits", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-classical-jazz",
            name = "181.FM - Classical Jazz",
            url = "https://listen.181fm.com/181-classicaljazz_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic jazz", "waynesboro")
        ),
        RadioStation(
            id = "fox-sports-1260",
            name = "Fox Sports 1260",
            url = "https://stream.revma.ihrhls.com/zc905",
            description = "Amerikaans radiostation met muziek en hits (Indianapolis IN).",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("sports")
        ),
        RadioStation(
            id = "chicago-house",
            name = "CHICAGO HOUSE",
            url = "https://stream.radio.co/sae989fe39/listen",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("electronic")
        ),
        RadioStation(
            id = "conyers-old-time-radio",
            name = "Conyers Old Time Radio",
            url = "https://s8.yesstreaming.net:17011/stream",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("kerst", "d-day", "halloween", "old time radio", "radio drama")
        ),
        RadioStation(
            id = "104-9-max-country",
            name = "104.9 Max Country",
            url = "https://ais-sa1.streamon.fm/7246_48k.aac",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 48,
            codec = "AAC+",
            genres = listOf("country")
        ),
        RadioStation(
            id = "erotica-lounge",
            name = "EROTICA LOUNGE",
            url = "https://stream.zeno.fm/89asra0sfa0uv",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("ambient", "chillout", "chilloutlounge", "jazz fusion", "nu jazz")
        ),
        RadioStation(
            id = "soul-radio-classics",
            name = "SOUL RADIO Classics",
            url = "https://listen.soulradio.us/us",
            description = "Amerikaans radiostation met muziek en hits (Washington, DC).",
            group = RadioGroup.US,
            bitrate = 194,
            codec = "AAC+",
            genres = listOf("classic soul", "soul")
        ),
        RadioStation(
            id = "2000-fm-top-40",
            name = "2000 FM - Top 40",
            url = "https://bigrradio.cdnstream1.com/5106_128",
            description = "Amerikaans radiostation met muziek en hits (Washington).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("top40")
        ),
        RadioStation(
            id = "outlaw-country-radio",
            name = "Outlaw Country Radio",
            url = "https://usa17.fastcast4u.com/proxy/kievradio?mp=/1",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "somafm-illinois-street-lounge",
            name = "SomaFM Illinois Street Lounge",
            url = "https://ice5.somafm.com/illstreet-128-mp3",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("bachelor", "lounge")
        ),
        RadioStation(
            id = "somafm-vaporwaves",
            name = "SomaFM Vaporwaves",
            url = "https://ice5.somafm.com/vaporwaves-128-aac",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("vaporwave")
        ),
        RadioStation(
            id = "soma-fm-groove-salad-320k-aac-hls-surround",
            name = "Soma FM Groove Salad 320K AAC HLS Surround",
            url = "https://hls.somafm.com/hls//gs-surround/program.m3u8",
            description = "Amerikaans radiostation met muziek en hits (San Francisco CA).",
            group = RadioGroup.US,
            bitrate = 326,
            codec = "AAC",
            genres = listOf("groove")
        ),
        RadioStation(
            id = "the-blaze-radio",
            name = "The Blaze radio",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/BLZE_1.mp3",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "real-punk-radio",
            name = "REAL PUNK RADIO",
            url = "http://149.56.155.73:8080/stream",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("punk", "rock", "ska")
        ),
        RadioStation(
            id = "frisky-radio",
            name = "Frisky Radio",
            url = "https://stream.frisky.friskyradio.com/mp3_low",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "somafm-mission-control",
            name = "SomaFM Mission Control",
            url = "https://ice2.somafm.com/missioncontrol-128-mp3",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("ambient", "experimental", "sounds", "space program")
        ),
        RadioStation(
            id = "bloomberg-am-new-york-ny",
            name = "Bloomberg AM New York, NY",
            url = "http://18003.live.streamtheworld.com:3690/WBBRNYAAC_SC",
            description = "Amerikaans radiostation met muziek en hits (New York NY).",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "AAC+",
            genres = listOf("business news")
        ),
        RadioStation(
            id = "hawaiian-rainbow",
            name = "Hawaiian Rainbow",
            url = "https://stream1.hawaiianrainbow.com/",
            description = "Amerikaans radiostation met muziek en hits (Hawaii).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("folklore", "hawaiian music")
        ),
        RadioStation(
            id = "somafm-cliqhop-idm",
            name = "SomaFM CliqHop IDM",
            url = "https://ice2.somafm.com/cliqhop-128-mp3",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("idm")
        ),
        RadioStation(
            id = "sfliny-pop",
            name = "Sfliny Pop",
            url = "https://ec4.yesstreaming.net:3800/",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("70s", "80s", "pop", "todays hits")
        ),
        RadioStation(
            id = "guerrilla-radio",
            name = "Guerrilla Radio",
            url = "http://s2.stationplaylist.com:9460/guerrilla",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("alternative", "indie", "metal", "punk", "rock")
        ),
        RadioStation(
            id = "non-stop-oldies",
            name = "Non-Stop Oldies",
            url = "https://ais-sa2.cdnstream1.com/2383_128.mp3",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("70s", "decades", "motown", "oldies", "oldies 50s60s", "soul  great rock n roll")
        ),
        RadioStation(
            id = "wda1",
            name = "WDA1",
            url = "http://wda1.phirefast.com/wda1-hi",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "your-classical-chamber-music",
            name = "Your Classical Chamber Music",
            url = "https://chambermusic.stream.publicradio.org/chambermusic.mp3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("chamber music", "classical")
        ),
        RadioStation(
            id = "big-r-radio-country-mix",
            name = "Big R Radio - Country Mix",
            url = "https://bigrradio.cdnstream1.com/5196_128",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("country")
        ),
        RadioStation(
            id = "know-91-1-minnesota-public-radio-news-minneap",
            name = "KNOW 91.1 Minnesota Public Radio News - Minneapolis-St. Paul, MN",
            url = "https://nis.stream.publicradio.org/nis.mp3",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("minneapolis", "minnesota public radio", "news", "npr", "public radio", "st paul")
        ),
        RadioStation(
            id = "2000-s-country-music-radio",
            name = "2000's Country Music Radio",
            url = "https://2.mystreaming.net/uber/cmr00scountry/icecast.audio",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "104-5-latino-hits",
            name = "104.5 Latino Hits",
            url = "https://stream.revma.ihrhls.com/zc4051",
            description = "Amerikaans radiostation met muziek en hits (San Antonio TX).",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("pop", "hits")
        ),
        RadioStation(
            id = "rock-fm-classic-rock",
            name = "ROCK FM Classic Rock",
            url = "https://audiotainment-sw.streamabc.net/atsw-classicrock-mp3-128-2538548?",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("hard rock", "metal", "rock")
        ),
        RadioStation(
            id = "wxrv-92-5-the-river-andover-ma",
            name = "WXRV \"92.5 The River\" Andover, MA",
            url = "http://72.13.83.130:8010/;.mp3",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("alternative", "andover", "boston")
        ),
        RadioStation(
            id = "radio-paradise-world-etc-mix-flac",
            name = "Radio Paradise World/Etc Mix FLAC",
            url = "https://stream.radioparadise.com/world-etc-flac",
            description = "Amerikaans radiostation met muziek en hits (California).",
            group = RadioGroup.US,
            bitrate = 1441,
            codec = "OGG",
            genres = listOf("california", "eclectic", "world music", "non-commercial")
        ),
        RadioStation(
            id = "cbn-news-radio",
            name = "CBN News Radio",
            url = "http://cbnradio.streamguys1.com/news-128K?app=cbnplayer",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 56,
            codec = "MP3",
            genres = listOf("christian", "news")
        ),
        RadioStation(
            id = "wqxr-new-york-public-radio-operavore-stream",
            name = "WQXR New York Public Radio \"Operavore\" Stream",
            url = "https://opera-stream.wqxr.org/operavore-tunein",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classical", "new york public radio", "opera")
        ),
        RadioStation(
            id = "boss-country-radio-the-greatest-country-music",
            name = "Boss Country Radio | The Greatest Country Music Legends Of All Time",
            url = "https://ais-sa2.cdnstream1.com/2365_128.mp3",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic country", "country", "country music")
        ),
        RadioStation(
            id = "cbn-cross-country-christmas",
            name = "CBN Cross Country Christmas",
            url = "http://cbnradio.streamguys1.com/country-christmas-128K?app=cbnplayer",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "country")
        ),
        RadioStation(
            id = "2000-fm-hard-rock",
            name = "2000 FM - Hard Rock",
            url = "https://bigrradio.cdnstream1.com/5104_128",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hard rock")
        ),
        RadioStation(
            id = "american-tamil-radio",
            name = "American Tamil Radio",
            url = "https://cp11.serverse.com/proxy/hgsmgluv?mp=/stream",
            description = "Amerikaans radiostation met muziek en hits (Calfornia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("tamil cinema music")
        ),
        RadioStation(
            id = "somafm-christmas-lounge-256k-us",
            name = "SomaFM Christmas Lounge 256k",
            url = "https://ice2.somafm.com/christmas-256-mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.US,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("chillout", "kerst")
        ),
        RadioStation(
            id = "minnesota-public-radio-classical-music-stream",
            name = "Minnesota Public Radio Classical Music Stream",
            url = "https://ycradio.stream.publicradio.org/ycradio.mp3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "big-r-radio-90s-alternative-rock",
            name = "Big R Radio - 90s Alternative Rock",
            url = "https://bigrradio.cdnstream1.com/5187_128",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("90s", "alternative rock")
        ),
        RadioStation(
            id = "181-fm-90-s-dance",
            name = "181.FM - 90's Dance",
            url = "https://listen.181fm.com/181-90sdance_128k.mp3",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("90s", "dance", "waynesboro")
        ),
        RadioStation(
            id = "sfliny-classic-rock",
            name = "Sfliny Classic Rock.",
            url = "https://ec4.yesstreaming.net:3770/",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.US,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("classic rock", "rock")
        ),
        RadioStation(
            id = "sunday-baroque",
            name = "Sunday Baroque",
            url = "http://wshu.streamguys.org/wshu-baroque",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("baroque", "classical")
        ),
        RadioStation(
            id = "hd-radio-the-blues",
            name = "HD Radio - The Blues",
            url = "https://haradioblues-rfritschka.radioca.st/",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "iheart2000s-radio",
            name = "iHeart2000s Radio",
            url = "https://stream.revma.ihrhls.com/zc6850/hls.m3u8",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 24,
            codec = "AAC",
            genres = listOf("2000er", "2000s")
        ),
        RadioStation(
            id = "your-classical-choral",
            name = "Your Classical - Choral",
            url = "https://choral.stream.publicradio.org/choral.mp3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("choir", "choral", "classical")
        ),
        RadioStation(
            id = "sfliny-70s-hits",
            name = "SFLINY 70S Hits",
            url = "https://ec4.yesstreaming.net:2270/",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("oldies", "pop", "the 70s", "top40")
        ),
        RadioStation(
            id = "wosu-89-7-npr-news",
            name = "WOSU 89.7 NPR News",
            url = "https://wosu.streamguys1.com/NPR_128",
            description = "Amerikaans radiostation met muziek en hits (Columbus OH).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("public radio")
        ),
        RadioStation(
            id = "radio-free-texas",
            name = "Radio Free Texas",
            url = "https://server10.reliastream.com/proxy/damiller?mp=/stream",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("americana", "country")
        ),
        RadioStation(
            id = "181-fm-christmas-gospel",
            name = "181.FM - Christmas Gospel",
            url = "https://listen.181fm.com/181-xgospel_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music", "gospel", "waynesboro")
        ),
        RadioStation(
            id = "wibc-93-1-indianapolis-in",
            name = "WIBC 93.1 Indianapolis, IN",
            url = "http://18503.live.streamtheworld.com:3690/WIBCFMAAC_SC",
            description = "Amerikaans radiostation met muziek en hits (Indiana).",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "AAC+",
            genres = listOf("indianapolis", "news talk")
        ),
        RadioStation(
            id = "echoes-of-bluemars",
            name = "Echoes of Bluemars",
            url = "http://streams.echoesofbluemars.org:8000/bluemars",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("ambient", "bluemars", "mars", "space")
        ),
        RadioStation(
            id = "wfyi-90-1-indianapolis-in",
            name = "WFYI 90.1 Indianapolis, IN",
            url = "https://wfyi-iad.streamguys1.com/live",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("bbc", "indianapolis", "news", "npr", "public radio", "talk")
        ),
        RadioStation(
            id = "comedy-old-time-radio-channel-mpir",
            name = "Comedy Old Time Radio channel - MPIR",
            url = "http://s3.voscast.com:8454/stream.mp3",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 24,
            codec = "MP3",
            genres = listOf("comedy")
        ),
        RadioStation(
            id = "hpr1-traditional-classic-country",
            name = "HPR1 Traditional Classic Country",
            url = "http://us2.maindigitalstream.com:7713/stream",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("country", "traditional country")
        ),
        RadioStation(
            id = "iheart80s-radio",
            name = "iHeart80s Radio",
            url = "https://stream.revma.ihrhls.com/zc5060/hls.m3u8",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 24,
            codec = "AAC",
            genres = listOf("80s", "hits", "pop")
        ),
        RadioStation(
            id = "kusc-91-5-los-angeles-ca",
            name = "KUSC 91.5 Los Angeles, CA",
            url = "https://16603.live.streamtheworld.com/KUSCAAC96_SC",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "AAC+",
            genres = listOf("classical", "los angeles", "public radio")
        ),
        RadioStation(
            id = "smooth-jazz",
            name = "Smooth Jazz",
            url = "https://smoothjazz.cdnstream1.com/2585_320.mp3",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("classical")
        ),
        RadioStation(
            id = "liberty-news-radio",
            name = "Liberty News Radio",
            url = "http://lin1.san.fast-serv.com:6048/stream.mp3",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("talk radio")
        ),
        RadioStation(
            id = "bates-fm-country-hodgepodge",
            name = "Bates FM - Country Hodgepodge",
            url = "https://bigrradio-edge1.cdnstream.com/5134_128",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("country")
        ),
        RadioStation(
            id = "kora-98-3-the-texas-country-original",
            name = "KORA 98.3 The Texas Country Original",
            url = "https://ais-sa1.streamon.fm/7410_48k.aac/playlist.m3u8?aw_0_1st.playerid=esPlayer&aw_0_1st.skey=1562173335",
            description = "De beste countrymuziek, bluegrass en Americana.",
            group = RadioGroup.US,
            bitrate = 48,
            codec = "AAC",
            genres = listOf("americana", "country", "red dirt", "texas", "texas country")
        ),
        RadioStation(
            id = "radio-paradise-rock-mix-flac-meta",
            name = "Radio Paradise Rock Mix FLAC+meta",
            url = "https://stream.radioparadise.com/rock-flacm",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 1442,
            codec = "OGG",
            genres = listOf("california", "alternative", "eclectic", "rock", "non-commercial")
        ),
        RadioStation(
            id = "power-105-1",
            name = "Power 105.1",
            url = "https://stream.revma.ihrhls.com/zc1481",
            description = "Amerikaans radiostation met muziek en hits (New York NY).",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("urban contemporary")
        ),
        RadioStation(
            id = "italo-disco-usa",
            name = "Italo Disco USA",
            url = "https://broadcast.miami/proxy/italodisco?mp=/stream/;",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("80s", "dj mixes", "dj remix", "italo disco")
        ),
        RadioStation(
            id = "106-1-kiss-fm-seattle",
            name = "106.1 KISS FM Seattle",
            url = "https://stream.revma.ihrhls.com/zc4257",
            description = "Amerikaans radiostation met muziek en hits (Tacoma WA).",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("pop", "top40")
        ),
        RadioStation(
            id = "free-fm-new-york",
            name = "Free FM New York",
            url = "https://rocafmadrid.radioca.st/",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("90s", "freefm", "pop", "80s", "pop music", "rock")
        ),
        RadioStation(
            id = "indiana-public-radio-wbst",
            name = "Indiana Public Radio WBST",
            url = "https://ipr.streamguys1.com/aac",
            description = "Amerikaans radiostation met muziek en hits (Indiana).",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "AAC",
            genres = listOf("npr", "public radio")
        ),
        RadioStation(
            id = "181-fm-vocal-jazz",
            name = "181.FM - Vocal Jazz",
            url = "https://listen.181fm.com/181-vocals_128k.mp3",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("jazz", "vocal jazz", "waynesboro")
        ),
        RadioStation(
            id = "wbgo-jazz-88-3-fm",
            name = "WBGO Jazz 88.3 FM",
            url = "https://ais-sa8.cdnstream1.com/3629_128.mp3",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "best-net-radio-classic-rock",
            name = "Best Net Radio - Classic Rock",
            url = "https://bigrradio.cdnstream1.com/5155_128?listenerid=43889c39c8ecf4f87725056b0d737597&cb=177794.mp3",
            description = "Tijdloze klassieke rockhits en legendarische gitaren.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("classic rock")
        ),
        RadioStation(
            id = "cbs-sports-radio-105-3",
            name = "CBS Sports Radio 105.3",
            url = "https://crystalout.surfernetwork.com:8001/KINB-FM_MP3",
            description = "Amerikaans radiostation met muziek en hits (Kingfisher OK).",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("sports")
        ),
        RadioStation(
            id = "radio-vision-cristiana-internacional",
            name = "Radio Visión Cristiana Internacional",
            url = "https://livestreamcdn.net:2000/stream/RadioVisionCristianaRadio/",
            description = "Amerikaans radiostation met muziek en hits (New Jersey).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christian", "cristiana", "gospel")
        ),
        RadioStation(
            id = "181-fm-acid-jazz",
            name = "181.FM - Acid Jazz",
            url = "https://listen.181fm.com/181-acidjazz_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("acid jazz", "waynesboro")
        ),
        RadioStation(
            id = "american-top-40",
            name = "American Top 40",
            url = "https://stream.revma.ihrhls.com/zc4802/hls.m3u8",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 24,
            codec = "AAC",
            genres = listOf("american top 40", "hits", "pop", "top40")
        ),
        RadioStation(
            id = "181-fm-rock-40-rock-roll",
            name = "181.FM - Rock 40 (Rock & Roll)",
            url = "https://listen.181fm.com/181-rock40_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("rocknroll", "waynesboro")
        ),
        RadioStation(
            id = "radio-paradise-mellow-mix-flac-meta",
            name = "Radio Paradise Mellow Mix FLAC+meta",
            url = "https://stream.radioparadise.com/mellow-flacm",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 1442,
            codec = "OGG",
            genres = listOf("california", "alternative", "eclectic", "mellow", "non-commercial")
        ),
        RadioStation(
            id = "fade-to-black-with-jimmy-church",
            name = "Fade to Black with Jimmy Church",
            url = "http://tc1.bahamatel.net:8268/",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 32,
            codec = "MP3",
            genres = listOf("paranormal")
        ),
        RadioStation(
            id = "super-throwback-party-radio",
            name = "Super Throwback Party Radio",
            url = "https://hestia.cdnstream.com/1543_128?cb=618512.mp3",
            description = "Urban hits, hiphop beats en hedendaagse r&b.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("hiphop", "party", "rnb")
        ),
        RadioStation(
            id = "wtop-103-5-fm",
            name = "WTOP 103.5 FM",
            url = "https://playerservices.streamtheworld.com/api/livestream-redirect/WTOPFM.mp3",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("news", "talk")
        ),
        RadioStation(
            id = "181-fm-chilled-out",
            name = "181.FM - Chilled Out",
            url = "https://listen.181fm.com/181-chilled_128k.mp3",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("chillout", "waynesboro")
        ),
        RadioStation(
            id = "cbn-classic-christian-radio",
            name = "CBN Classic Christian Radio",
            url = "https://streams.cbnradio.com/Classic-Christian-128K?app=cbnplayer",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("70s", "80s", "90s", "christian", "christian contemporary", "classic")
        ),
        RadioStation(
            id = "whyy-90-9-philadelphia-pa",
            name = "WHYY 90.9 Philadelphia, PA",
            url = "https://whyy.streamguys1.com/whyy-mp3",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("apm", "information", "news", "npr", "philadelphia", "pri")
        ),
        RadioStation(
            id = "sfliny-dance-music",
            name = "Sfliny Dance Music",
            url = "https://ec4.yesstreaming.net:3780/",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("club", "dance", "dance pop", "gay", "hi energy")
        ),
        RadioStation(
            id = "wbez-91-5-chicago-public-radio",
            name = "WBEZ 91.5 Chicago Public Radio",
            url = "https://stream.wbez.org/wbez128.mp3",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("chicago", "news", "npr", "public radio")
        ),
        RadioStation(
            id = "chillstep-info",
            name = "Chillstep.info",
            url = "http://chillstep.info:1984/listen.mp3",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("electronic")
        ),
        RadioStation(
            id = "wpat-fm-amor-93-1",
            name = "WPAT-FM Amor 93.1",
            url = "https://liveaudio.lamusica.com/NY_WPAT_icy",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("international")
        ),
        RadioStation(
            id = "181-fm-salsa",
            name = "181.FM - Salsa",
            url = "https://listen.181fm.com/181-salsa_128k.mp3",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("salsa", "waynesboro")
        ),
        RadioStation(
            id = "kpbs",
            name = "KPBS",
            url = "https://kpbs.streamguys1.com/kpbs-mp3",
            description = "Amerikaans radiostation met muziek en hits (San Diego CA).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("public radio")
        ),
        RadioStation(
            id = "iheart70s-radio",
            name = "iHeart70s Radio",
            url = "https://stream.revma.ihrhls.com/zc6843/hls.m3u8",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 24,
            codec = "AAC",
            genres = listOf("70s", "hits 70s", "the 70s")
        ),
        RadioStation(
            id = "wltw-litefm-106-7-fm-new-york-ny",
            name = "WLTW \"LiteFM\" 106.7 FM New York, NY",
            url = "https://stream.revma.ihrhls.com/zc1477",
            description = "Amerikaans radiostation met muziek en hits (New York).",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("adult contemporary", "iheart", "new york city", "soft rock")
        ),
        RadioStation(
            id = "hip-hop-workout-radio",
            name = "Hip Hop Workout Radio",
            url = "https://stream.revma.ihrhls.com/zc7785",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "90-5-wesa",
            name = "90.5 WESA",
            url = "https://ais-sa3.cdnstream1.com/2556_128.mp3",
            description = "Amerikaans radiostation met muziek en hits (Pennsylvania).",
            group = RadioGroup.US,
            bitrate = 56,
            codec = "MP3",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "the-disco-planet",
            name = "The Disco Planet",
            url = "https://broadcast.miami/proxy/thediscoplanet?mp=/stream/;",
            description = "Amerikaans radiostation met muziek en hits (Florida).",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("disco")
        ),
        RadioStation(
            id = "streamingsoundtracks-com-hi",
            name = "StreamingSoundtracks.com Hi",
            url = "https://www.streamingsoundtracks.com/modules/Listen/MP3-hi.pls",
            description = "Amerikaans radiostation met muziek en hits (Virginia).",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "AAC+",
            genres = listOf("movie", "richmond", "soundtrack")
        ),
        RadioStation(
            id = "100-3-kiss-fm",
            name = "100.3 KISS FM",
            url = "https://stream.revma.ihrhls.com/zc1629",
            description = "Amerikaans radiostation met muziek en hits (High Point NC).",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("pop", "top40")
        ),
        RadioStation(
            id = "radio-motown",
            name = "Radio Motown",
            url = "https://broadcast.miami/proxy/motown?mp=/stream/;",
            description = "Amerikaans radiostation met muziek en hits (Florida).",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("disco", "funk", "soul")
        ),
        RadioStation(
            id = "hot-93-5-old-school",
            name = "HOT 93.5 Old School",
            url = "https://stream.revma.ihrhls.com/zc6841",
            description = "Urban hits, hiphop beats en hedendaagse r&b.",
            group = RadioGroup.US,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("hiphop")
        ),
        RadioStation(
            id = "bluesflac",
            name = "bluesflac",
            url = "https://streams.radiomast.io/radioblues-flac",
            description = "De beste jazz, blues en ontspannen soulmuziek.",
            group = RadioGroup.US,
            bitrate = 1500,
            codec = "OGG",
            genres = listOf("jazz")
        ),
        RadioStation(
            id = "dogglounge",
            name = "Dogglounge",
            url = "https://dogglounge.com:8000/",
            description = "Amerikaans radiostation met muziek en hits (Minnesota).",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("deep house")
        ),
        RadioStation(
            id = "95-7-that-station",
            name = "95.7 That Station",
            url = "https://ais-sa8.cdnstream1.com/2749_64.aac",
            description = "Amerikaans radiostation met muziek en hits (North Carolina).",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("aaa", "adult contemporary", "alternative rock", "indie rock")
        ),
        RadioStation(
            id = "all-classical-portland",
            name = "All Classical Portland",
            url = "https://allclassical.streamguys1.com/ac96k",
            description = "Klassieke meesterwerken en orkestmuziek.",
            group = RadioGroup.US,
            bitrate = 96,
            codec = "AAC",
            genres = listOf("classical", "portland")
        ),
        RadioStation(
            id = "wbal-news-radio1090-baltimore-md",
            name = "WBAL \"News Radio1090\" Baltimore, MD",
            url = "http://18183.live.streamtheworld.com:3690/WBALAMAAC_SC",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 24,
            codec = "AAC+",
            genres = listOf("baltimore", "commercial", "news", "talk")
        ),
        RadioStation(
            id = "la-mega-97-9",
            name = "La Mega 97.9",
            url = "https://liveaudio.lamusica.com/NY_WSKQ_icy?source=TuneIn&bundle=tunein.com&lat=36.3933&long=-97.9158",
            description = "Amerikaans radiostation met muziek en hits.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("variety", "hits")
        ),
        RadioStation(
            id = "sfliny-70-s-and-80-s-hits",
            name = "Sfliny 70's and 80's Hits",
            url = "https://ec4.yesstreaming.net:2210/",
            description = "Goud van oud en de grootste hits uit vervlogen decennia.",
            group = RadioGroup.US,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("70s", "80s", "hits", "pop")
        ),
        RadioStation(
            id = "nexus-radio",
            name = "Nexus Radio",
            url = "http://stream1.nexusradio.fm/nexusdance.mp3",
            description = "Elektronische muziek, clubtracks en dancemixen.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("charts", "electronic", "hits", "nexus", "pop", "top40")
        ),
        RadioStation(
            id = "wntk-news-talk-99-7",
            name = "WNTK News Talk 99.7",
            url = "http://natrix.sugarrivermedia.com:8000/wntk",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("news", "talk")
        ),
        RadioStation(
            id = "big-r-radio-grunge-fm",
            name = "Big R Radio - Grunge FM",
            url = "http://bigrradio.cdnstream1.com/5200_128",
            description = "Alternatieve muziek, indiepop en rockklassiekers.",
            group = RadioGroup.US,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("alternative", "grunge")
        ),
        RadioStation(
            id = "christian-hard-rock-dot-net",
            name = "Christian Hard Rock Dot Net",
            url = "https://listen.christianrock.net/stream/15/",
            description = "Hardrock, heavy metal en gitaargeweld.",
            group = RadioGroup.US,
            bitrate = 120,
            codec = "AAC",
            genres = listOf("christian", "hard rock", "christian hard rock", "christianhardrocknet", "chrdn")
        ),
        RadioStation(
            id = "smooth-jazz-florida",
            name = "Smooth Jazz Florida",
            url = "https://streaming.live365.com/a57422",
            description = "Amerikaans radiostation met muziek en hits (Florida).",
            group = RadioGroup.US,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("smooth jazz")
        ),
        RadioStation(
            id = "a-m-ambient",
            name = "a.m. ambient",
            url = "https://radio.stereoscenic.com/ama-h",
            description = "Ontspannende lounge, chillout en achtergrondmuziek.",
            group = RadioGroup.US,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("ambient", "chillout", "relax")
        ),
        RadioStation(
            id = "rense-radio-network",
            name = "Rense Radio Network",
            url = "http://s9.voscast.com:9310/live",
            description = "Amerikaans nieuws, actualiteiten en achtergronden.",
            group = RadioGroup.US,
            bitrate = 64,
            codec = "MP3",
            genres = listOf("conservative", "conspiracy", "news", "talk")
        ),
    )

    private fun stationsXmasBlock1(): List<RadioStation> = listOf(
        RadioStation(
            id = "1000-christmashits",
            name = "1000 Christmashits",
            url = "https://1000christmashits.stream.laut.fm/1000christmashits",
            description = "Non-stop de populairste kersthits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music")
        ),
        RadioStation(
            id = "181-fm-christmas-classics",
            name = "181.FM - Christmas Classics",
            url = "https://listen.181fm.com/181-xtraditional_128k.mp3",
            description = "Klassieke en nostalgische kersthits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-christmas-oldies",
            name = "181.FM - Christmas Oldies",
            url = "https://listen.181fm.com/181-xoldies_128k.mp3",
            description = "Oude en vertrouwde kerstliedjes.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music", "classic hits", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-christmas-smooth-jazz",
            name = "181.FM - Christmas Smooth Jazz",
            url = "https://listen.181fm.com/181-xsmooth_128k.mp3",
            description = "Sfeervolle jazz voor de feestdagen.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music", "smooth jazz", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-christmas-soundtracks",
            name = "181.FM - Christmas Soundtracks",
            url = "https://listen.181fm.com/181-xsoundtrax_128k.mp3",
            description = "Filmmuziek met een kerstthema.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music", "soundtracks", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-christmas-standards",
            name = "181.FM - Christmas Standards",
            url = "https://listen.181fm.com/181-xstandards_128k.mp3",
            description = "De bekendste kerstklassiekers.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("adult standards", "christmas music", "waynesboro")
        ),
        RadioStation(
            id = "181-fm-christmas-swing",
            name = "181.FM - Christmas Swing",
            url = "https://listen.181fm.com/181-xswing_128k.mp3",
            description = "Swingende bigband en jazz kerstmuziek.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music", "jazz", "swing", "waynesboro")
        ),
        RadioStation(
            id = "80s80s-christmas",
            name = "80s80s Christmas",
            url = "http://streams.80s80s.de/christmas/mp3-192/streams.80s80s.de/",
            description = "Kersthits uit de jaren tachtig.",
            group = RadioGroup.XMAS,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("80s", "christmas music")
        ),
        RadioStation(
            id = "antenne-bayern-weihnachtshits",
            name = "Antenne Bayern - Weihnachtshits",
            url = "https://mp3channels.webradio.antenne.de/weihnachts-hits",
            description = "Beierse zender met populaire kerstmuziek.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music")
        ),
        RadioStation(
            id = "christmas-fm",
            name = "Christmas FM",
            url = "https://christmasfm.cdnstream1.com/2547_128.mp3?listenerId=esAdblock0724411&aw_0_1st.playerid=esPlayer&aw_0_1st.skey=1671316064&aw_0_req.gdpr=false",
            description = "Gezellige popmuziek voor de feestdagen.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music")
        ),
        RadioStation(
            id = "christmas-fm-classical-carols",
            name = "Christmas FM Classical & Carols",
            url = "https://christmasfm.cdnstream1.com/2549_64.aac",
            description = "Traditionele kerstliederen en klassiek.",
            group = RadioGroup.XMAS,
            bitrate = 64,
            codec = "AAC",
            genres = listOf("carols", "christmas", "classical")
        ),
        RadioStation(
            id = "classical-christmas-fm",
            name = "Classical Christmas FM",
            url = "https://christmasfm.cdnstream1.com/2550_128.mp3?aw_0_1st.playerid=esPlayer&aw_0_1st.skey=1605423292",
            description = "Klassieke muziek voor de kerst.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music")
        ),
        RadioStation(
            id = "hit-radio-ffh-weihnachtsradio",
            name = "Hit Radio FFH - Weihnachtsradio",
            url = "http://mp3.ffh.de/ffhchannels/hqspezial1.mp3",
            description = "Duitse zender vol kerstsfeer.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music")
        ),
        RadioStation(
            id = "radio-santa-claus",
            name = "Radio Santa Claus",
            url = "https://streaming.radiostreamlive.com/radiosantaclaus_devices",
            description = "Vanuit het dorp van de kerstman.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music", "helsinki", "rsl")
        ),
        RadioStation(
            id = "sky-radio-christmas-2",
            name = "Sky Radio Christmas",
            url = "http://playerservices.streamtheworld.com/api/livestream-redirect/SRGSTR08.mp3",
            description = "Non-stop kerstmuziek.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music")
        ),
        RadioStation(
            id = "smooth-christmas",
            name = "Smooth Christmas",
            url = "https://media-ice.musicradio.com/SmoothXmasMP3",
            description = "Ontspannen en soepele kerstmuziek.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music")
        ),
        RadioStation(
            id = "somafm-christmas-lounge-256k",
            name = "SomaFM Christmas Lounge 256k",
            url = "https://ice5.somafm.com/christmas-256-mp3",
            description = "Relaxte en loungy kerstmuziek.",
            group = RadioGroup.XMAS,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("chillout", "christmas")
        ),
        RadioStation(
            id = "somafm-christmas-rocks",
            name = "SomaFM Christmas Rocks!",
            url = "https://ice5.somafm.com/xmasrocks-128-mp3",
            description = "Alternatieve en rockende kerstnummers.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("alternative", "christmas", "indie", "rock")
        ),
        RadioStation(
            id = "traditional-christmas",
            name = "Traditional Christmas",
            url = "https://icecast.unitedradio.it/um033.mp3",
            description = "Traditionele en tijdloze kerstmuziek.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music", "mediaset")
        ),
        RadioStation(
            id = "wqxr-holiday-channel",
            name = "WQXR Holiday Channel",
            url = "https://stream.wqxr.org/qxr-special",
            description = "Klassieke kerstmuziek uit New York.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas", "christmas music", "holiday", "holiday music")
        ),
        RadioStation(
            id = "your-classical-holiday",
            name = "Your Classical - Holiday",
            url = "https://holiday.stream.publicradio.org/holiday_yc.mp3?cb=8282040137",
            description = "Prachtige klassieke kerstcomposities.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music", "classical", "holiday", "seasonal")
        ),
        RadioStation(
            id = "cbn-cross-country-christmas-xmas",
            name = "CBN Cross Country Christmas",
            url = "https://streams.cbnradio.com/christmas-128K?%20Title1=CBN%20Cross%20Country%20Christmas",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "country")
        ),
        RadioStation(
            id = "iheartradio-christmas",
            name = "iHeartRadio Christmas",
            url = "https://stream.revma.ihrhls.com/zc4596/hls.m3u8",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 24,
            codec = "AAC",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "christmas-radio-philippines-powered-by-www-am",
            name = "Christmas Radio Philippines - Powered By www.amfmph.net",
            url = "https://us1.amfmph.com/ssl/christmasradio?mp=/stream&1641738050672",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("kerst", "christmas music", "internet radio")
        ),
        RadioStation(
            id = "1-fm-always-christmas-radio",
            name = "1.FM - Always-Christmas Radio",
            url = "https://strm112.1.fm/christmas_mobile_mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "christmas-radio",
            name = "Christmas Radio",
            url = "https://xmasfm1.dmd2streaming.com/christmasradiofm-128.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christian contemporary", "christmas music", "classical", "country", "rnb")
        ),
        RadioStation(
            id = "0-n-christmas-on-radio",
            name = "- 0 N - Christmas on Radio",
            url = "https://0n-christmas.radionetz.de/0n-christmas.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "jazz", "oldies", "season", "weihnachten")
        ),
        RadioStation(
            id = "sfliny-spotlight-radio",
            name = "SFLINY Spotlight Radio",
            url = "https://ec4.yesstreaming.net:1940/",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 256,
            codec = "MP3",
            genres = listOf("kerst", "pop", "rock")
        ),
        RadioStation(
            id = "104-christmas-hits-radiostorm",
            name = "104 Christmas Hits (Radiostorm)",
            url = "https://hestia2.cdnstream.com/1077_64",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("kerst", "christmas music", "christmas rock", "christmas songs", "holiday music nov-dec", "merry christmas")
        ),
        RadioStation(
            id = "rmf-swieta",
            name = "RMF Swieta",
            url = "http://195.150.20.7/SWIETA",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "1-a-christmas-on-radio",
            name = "- 1 A - Christmas on Radio",
            url = "https://1a-christmas.radionetz.de/1a-christmas.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "jazz", "oldies", "season", "weihnachten")
        ),
        RadioStation(
            id = "the-christmas-channel-by-rautemusik-rm-fm",
            name = "__THE CHRISTMAS CHANNEL__ by rautemusik (rm.fm)",
            url = "https://christmas-high.rautemusik.fm/?ref=radiobrowser",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("balada", "baladas", "kerst", "christmas music", "seasonal", "weihnachten")
        ),
        RadioStation(
            id = "somafm-department-store-christmas",
            name = "SomaFM Department Store Christmas",
            url = "https://ice6.somafm.com/deptstore-128-aac",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("kerst")
        ),
        RadioStation(
            id = "christmas-radio-philippines",
            name = "Christmas Radio Philippines",
            url = "http://209.126.124.126:8888/stream",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("kerst")
        ),
        RadioStation(
            id = "rmf-koledy",
            name = "RMF Koledy",
            url = "http://31.192.216.7/KOLEDY",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "radio-nv",
            name = "Radio NV",
            url = "https://online-radio.nv.ua/radionv.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christian", "christmas music")
        ),
        RadioStation(
            id = "christmas-schlager-by-rautemusik-rm-fm",
            name = "__CHRISTMAS SCHLAGER__ by rautemusik (rm.fm)",
            url = "https://christmas-schlager-high.rautemusik.fm/?ref=radiobrowser",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("kerst", "christmas music", "discofox", "schlager", "schlagerhits", "weihnachten")
        ),
        RadioStation(
            id = "radio-bob-bobs-christmas-rock",
            name = "RADIO BOB! BOBs Christmas Rock",
            url = "https://streams.radiobob.de/bob-christmas/mp3-192/streams.radiobob.de/",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("kerst", "christmas music", "rock")
        ),
        RadioStation(
            id = "181-fm-christmas-mix",
            name = "181.FM - Christmas Mix",
            url = "https://listen.181fm.com/181-xmix_128k.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christmas music", "waynesboro")
        ),
        RadioStation(
            id = "antenne-bayern-weihnachts-hits",
            name = "Antenne Bayern Weihnachts-Hits",
            url = "https://stream.antenne.de/weihnachts-hits.aac",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "radio-xmas",
            name = "Radio Xmas",
            url = "http://www.radio-xmas.at:443/xmas?1512905036085",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "station-xmas",
            name = "Коледно радио",
            url = "https://play.global.audio/radio1-koledahi.aac",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("kerst", "hd")
        ),
        RadioStation(
            id = "p7-klem-aac-hq",
            name = "P7 Klem (AAC HQ)",
            url = "https://p7.p4groupaudio.com/P07_AH",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 191,
            codec = "AAC",
            genres = listOf("p4", "80s", "90s", "pop", "kerst")
        ),
        RadioStation(
            id = "love-101-fm",
            name = "Love 101 FM",
            url = "https://stream.zeno.fm/webzstrtpy5tv",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("kerst", "christian", "christian-gospel", "christmas music", "gospel", "religious")
        ),
        RadioStation(
            id = "christmas-chor-by-rautemusik-rm-fm",
            name = "__CHRISTMAS CHOR__ by rautemusik (rm.fm)",
            url = "https://christmas-chor-high.rautemusik.fm/?ref=radiobrowser",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("choral", "kerst", "christmas music", "church", "church of christ", "weihnachten")
        ),
        RadioStation(
            id = "christmas-piano-by-epic-piano",
            name = "CHRISTMAS PIANO by Epic Piano",
            url = "https://stream.epic-piano.com/christmas-piano?ref=radiobrowser",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("christian", "kerst", "classic", "classical", "classics", "instrumental")
        ),
        RadioStation(
            id = "181-fm-christmas-kountry",
            name = "181.FM - Christmas Kountry",
            url = "https://listen.181fm.com/181-xkkountry_128k.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christmas music", "country", "waynesboro")
        ),
        RadioStation(
            id = "1000-weihnachten",
            name = "1000 Weihnachten",
            url = "https://stream.laut.fm/1000weihnachten",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christmas music", "weihnachten")
        ),
        RadioStation(
            id = "181-fm-christmas-r-b",
            name = "181.FM - Christmas R&B",
            url = "https://listen.181fm.com/181-xtrue_128k.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christmas music", "rnb", "soul", "waynesboro")
        ),
        RadioStation(
            id = "radio-teddy-weihnachtslieder",
            name = "Radio Teddy - Weihnachtslieder",
            url = "https://streamtdy.ir-media-tec.com/weihnachtslieder/mp3-128/web/play.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("kerst", "children", "christmas music", "kids")
        ),
        RadioStation(
            id = "kinder-weihnacht",
            name = "Kinder-Weihnacht",
            url = "https://kinderweihnachtsradio.stream.laut.fm/kinderweihnachtsradio?uuid=c2551356-3548-91b4-7844-bf11ca90722b&t302=2026-11-01_23-56-14",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "children", "christmas music", "kids", "kinderlieder", "remagen")
        ),
        RadioStation(
            id = "weihnachtsmusik-fm-american-weihnachten",
            name = "Weihnachtsmusik.fm American Weihnachten",
            url = "https://streams.weihnachtsmusik.fm/broadway/mp3-192/streams.weihnachtsmusik.fm/",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "181-fm-christmas-rock",
            name = "181.FM - Christmas Rock",
            url = "https://listen.181fm.com/181-xrock_128k.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christmas music", "waynesboro")
        ),
        RadioStation(
            id = "cbn-radio-christmas",
            name = "CBN Radio Christmas",
            url = "https://streams.cbnradio.com/christmas-128K?%20Title1=CBN%20Christmas",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst")
        ),
        RadioStation(
            id = "somafm-xmas-in-frisco",
            name = "SomaFM Xmas in Frisco",
            url = "https://ice6.somafm.com/xmasinfrisko-64-aac",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 64,
            codec = "AAC",
            genres = listOf("kerst", "christmas music", "nsfw", "san francisco", "seasonal")
        ),
        RadioStation(
            id = "rmf-swieta-fakty",
            name = "RMF Swieta + FAKTY",
            url = "http://195.150.20.7/SWIETAF",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "antena-zagreb-xmas",
            name = "Antena Zagreb - Xmas",
            url = "http://live.antenazagreb.hr:8015/;",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("christmas music", "kerst")
        ),
        RadioStation(
            id = "181-fm-christmas-kids",
            name = "181.FM - Christmas Kids",
            url = "https://listen.181fm.com/181-xkids_128k.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "children", "christmas music", "kids", "waynesboro")
        ),
        RadioStation(
            id = "christmas-fm-non-stop",
            name = "Christmas FM Non-stop!",
            url = "https://xmas-node1.zip.wf/live.aac",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "AAC",
            genres = listOf("advent", "canti natalizi", "canzoni di natale", "carols", "chansons de nol", "kerst")
        ),
        RadioStation(
            id = "antenne-bayern-bayerische-weihnacht",
            name = "Antenne Bayern - Bayerische Weihnacht",
            url = "https://stream.antenne.de/bayerische-weihnacht/stream/mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "classical")
        ),
        RadioStation(
            id = "radio-zion-tijuana-540-am-xesurf-am-zion-mult",
            name = "Radio Zion (Tijuana) - 540 AM - XESURF-AM - Zion Multimedia - Tijuana, BC",
            url = "https://zionmultimedia.live/radio/8010/radio.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 96,
            codec = "MP3",
            genres = listOf("kerst", "540", "540 am", "baja california", "california", "christian")
        ),
        RadioStation(
            id = "diciembre-radio-colombia",
            name = "Diciembre Radio Colombia",
            url = "https://stream.zeno.fm/8mklmefaucjuv",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christmas music", "colombian music", "latino", "navidad", "popular")
        ),
        RadioStation(
            id = "outpost-radio-christmas-oldies-vip",
            name = "Outpost Radio - Christmas Oldies (VIP)",
            url = "http://christmasoldies.com/pvt102",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christmas music", "oldies")
        ),
        RadioStation(
            id = "christmas-by-rautemusik",
            name = "Christmas by Rautemusik",
            url = "https://christmas-high.rautemusik.fm/?upd-meta&upd-scheme=http&_art=dD0xNzkzNDg4NTA4JmQ9OGViNjk4YzdhMzhhMDEyMGUxZTU",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "coolfm-karacsonyi-dalok",
            name = "COOLFM Karácsonyi Dalok",
            url = "https://mediagw.e-tiger.net/stream/zc27",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music", "kerst")
        ),
        RadioStation(
            id = "polmax-koledy",
            name = "Polmax Kolędy",
            url = "https://stream.zeno.fm/vorzdeodup8uv",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 80,
            codec = "AAC",
            genres = listOf("kerst")
        ),
        RadioStation(
            id = "krasse-weihnachten-by-rautemusik-rm-fm",
            name = "__KRASSE WEIHNACHTEN__ by rautemusik (rm.fm)",
            url = "https://weihnachten-high.rautemusik.fm/?ref=radiobrowser",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("baladas", "kerst", "christmas music", "classic hits", "hits", "pop")
        ),
        RadioStation(
            id = "sfliny-christmas",
            name = "Sfliny Christmas",
            url = "https://ec4.yesstreaming.net:3790/",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 320,
            codec = "MP3",
            genres = listOf("kerst")
        ),
        RadioStation(
            id = "r-sa-weihnachtsradio",
            name = "R.SA Weihnachtsradio",
            url = "https://streams.rsa-sachsen.de/rsa-event01/mp3-192/streams.rsa-sachsen.de/",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "klassik-xmas",
            name = "Klassik Xmas",
            url = "https://stream.laut.fm/klassik-xmas",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("christmas music", "classical", "kerst")
        ),
        RadioStation(
            id = "epic-classical-classical-christmas",
            name = "EPIC CLASSICAL - Classical Christmas",
            url = "https://stream.epic-classical.com/classical-christmas",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("kerst", "christian", "christmas music", "classic", "classical", "klassik")
        ),
        RadioStation(
            id = "181-fm-christmas-spirit",
            name = "181.FM - Christmas Spirit",
            url = "https://listen.181fm.com/181-xspirit_128k.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christian contemporary", "christmas music", "waynesboro")
        ),
        RadioStation(
            id = "antenne-thuringen-weihnachtshits",
            name = "antenne Thüringen Weihnachtshits",
            url = "https://edge67.streamonkey.net/antthue-weihnachtshits/stream/mp3?aggregator=rewrite/",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "181-fm-christmas-fun",
            name = "181.FM - Christmas Fun",
            url = "https://listen.181fm.com/181-xfun_128k.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christmas music", "comedy", "waynesboro")
        ),
        RadioStation(
            id = "la-radio-de-noel",
            name = "La radio de Noël",
            url = "http://live1.jupinfo.fr:8000/radiodenoel",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 140,
            codec = "MP3",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "dein-weihnachts-radio",
            name = "Dein Weihnachts Radio",
            url = "https://rnrw.cast.addradio.de/rnrw-0185/deinevent/high/stream.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("kerst", "christmas music", "weihnachten")
        ),
        RadioStation(
            id = "klassik-radio-klassische-weihnachten",
            name = "Klassik Radio - Klassische Weihnachten",
            url = "https://klassikr.streamabc.net/klr_iy6mpimjwei_n5e7-aac-128-5331326?sABC=6758900q%230%23orq240r0103qo0337onr6o922140oq34%23&zrgnvq=13161515-30nq-42r4-no2p-42n979n7n853&ezfvq=fryrpg-jro&aw_0_1st.playerid=%26metaid%3D13161515-30ad-42e4-ab2c-42a979a7a853%26rmsid%3Dselect-web&amsparams=playerid:%26metaid%3D13161515-30ad-42e4-ab2c-42a979a7a853%26rmsid%3Dselect-web;skey:1733857293",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("kerst", "christmas music", "classical")
        ),
        RadioStation(
            id = "radio-paraiso-92-9-fm",
            name = "Radio Paraiso 92.9 FM",
            url = "https://stream.eleden.com:8240/wtpm.aac",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "AAC+",
            genres = listOf("kerst", "christian", "christmas music")
        ),
        RadioStation(
            id = "0nlineradio-american-christmas",
            name = "0nlineradio AMERICAN CHRISTMAS",
            url = "https://stream.0nlineradio.com/us-christmas?ref=radiobrowser",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("americana", "ballads", "christian", "christian contemporary", "christian music", "kerst")
        ),
        RadioStation(
            id = "rmf-koledy-fakty",
            name = "RMF Koledy + FAKTY",
            url = "http://31.192.216.7/KOLEDYF",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 64,
            codec = "AAC+",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "radio-lippe-welle-hamm-christmas",
            name = "Radio Lippe Welle Hamm - Christmas",
            url = "https://rnrw.cast.addradio.de/rnrw-016F/deinevent/high/stream.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("kerst", "christmas music", "pop")
        ),
        RadioStation(
            id = "antenne-niedersachsen-x-mas",
            name = "Antenne Niedersachsen X-Mas",
            url = "https://stream.antenne.com/antenne-nds-event01/mp3-192/linux/",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("ambient", "christmas music", "easy listening", "kerst", "instrumental", "pop")
        ),
        RadioStation(
            id = "crooner-radio-christmas",
            name = "Crooner Radio Christmas",
            url = "https://croonerradio_christmas.ice.infomaniak.ch/croonerradio-christmas-midfi.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "crooner radio")
        ),
        RadioStation(
            id = "tinder-radio-christmas-carols",
            name = "Tinder Radio - Christmas Carols",
            url = "https://streaming.exclusive.radio/er/christmascarols/icecast.audio",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christmas carols", "christmas music", "youradio")
        ),
        RadioStation(
            id = "181-fm-christmas-power",
            name = "181.FM - Christmas Power",
            url = "https://listen.181fm.com/181-xpower_128k.mp3",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christmas music", "waynesboro")
        ),
        RadioStation(
            id = "radio-psr-weihnachts-superhits",
            name = "RADIO PSR Weihnachts-Superhits",
            url = "https://regiocast.streamabc.net/regc-psrevent013140163-mp3-192-9512835?sABC=6nr6r689%230%23nq59s62359o2nr38nsp8150610pq18p9%23fgernzf.enqvbcfe.qr&aw_0_1st.playerid=streams.radiopsr.de&amsparams=playerid:streams.radiopsr.de;skey:1793517193",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 0,
            codec = "MP3",
            genres = listOf("advent", "kerst", "hits", "last christmas", "pop", "radio psr")
        ),
        RadioStation(
            id = "tannenbaumradio",
            name = "Tannenbaumradio",
            url = "https://stream.laut.fm/tannenbaumradio",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 128,
            codec = "MP3",
            genres = listOf("kerst", "christmas music")
        ),
        RadioStation(
            id = "radio-record-christmas-chill",
            name = "Radio Record Christmas Chill",
            url = "https://radiorecord.hostingradio.ru/christmaschill96.aacp",
            description = "Non-stop kerstmuziek en feestdagenhits.",
            group = RadioGroup.XMAS,
            bitrate = 0,
            codec = "AAC",
            genres = listOf("chill", "kerst")
        ),
    )

    /**
     * Geeft alle zenders die behoren tot de opgegeven groep, optioneel inclusief eigen zenders.
     */
    fun byGroup(group: RadioGroup, includeCustom: Boolean = true): List<RadioStation> {
        val staticList = STATIONS.filter { it.group == group }
        return if (includeCustom) {
            staticList + customStations.filter { it.group == group }
        } else {
            staticList
        }
    }

    /**
     * Zoekt zenders op naam, beschrijving, genre en land (case-insensitive en diakriet-tolerant).
     * Ondersteunt meervoudige genre-filtering (OR) en optionele groepselectie.
     */
    fun search(
        query: String,
        group: RadioGroup? = null,
        selectedGenres: Set<String> = emptySet(),
        includeCustom: Boolean = true
    ): List<RadioStation> {
        val baseList = if (group != null) {
            byGroup(group, includeCustom)
        } else {
            if (includeCustom) STATIONS + customStations else STATIONS
        }

        val genreFiltered = if (selectedGenres.isNotEmpty()) {
            baseList.filter { station ->
                station.genres.any { g ->
                    selectedGenres.any { selected -> selected.equals(g, ignoreCase = true) }
                }
            }
        } else {
            baseList
        }

        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return genreFiltered
        }

        return genreFiltered.filter { station ->
            SearchUtils.matches(station.name, trimmed) ||
                SearchUtils.matches(station.description, trimmed) ||
                station.genres.any { SearchUtils.matches(it, trimmed) } ||
                SearchUtils.matches(groupLabel(station.group), trimmed) ||
                SearchUtils.matches(station.group.name, trimmed)
        }
    }

    /**
     * Zoekt een zender op id, inclusief ondersteuning voor legacy id-migratie en eigen zenders.
     */
    fun findById(id: String): RadioStation? {
        val resolvedId = LEGACY_ID_MAP[id] ?: id
        return STATIONS.firstOrNull { it.id == resolvedId }
            ?: customStations.firstOrNull { it.id == resolvedId }
    }

    /**
     * Zoekt een zender op stream-URL, inclusief eigen zenders.
     */
    fun findByUrl(url: String): RadioStation? {
        return STATIONS.firstOrNull { it.url == url }
            ?: customStations.firstOrNull { it.url == url }
    }

    /**
     * Zoekt een zender op naam (case-insensitive), inclusief eigen zenders.
     */
    fun findByName(name: String): RadioStation? {
        val trimmed = name.trim()
        return STATIONS.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
            ?: customStations.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
    }
}
