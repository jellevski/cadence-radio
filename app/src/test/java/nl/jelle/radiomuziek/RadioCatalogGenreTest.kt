package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.model.RadioGroup
import nl.jelle.radiomuziek.model.RadioStation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM Unit tests voor genre-integratie en beheer van eigen zenders in RadioCatalog.
 */
class RadioCatalogGenreTest {

    private val original168Ids = setOf(
        "100-nl", "100-nl-liefde", "100-nl-non-stop", "192-radio-hq", "arrow-bluesbox-radio", "arrow-caz",
        "arrow-classic-rock", "bnr-business-beats", "bnr-nieuwsradio", "concertzender-baroque",
        "concertzender-de-muzikant", "concertzender-geen-dag-zonder-bach", "concertzender-gregoriaans",
        "concertzender-jazz", "concertzender-oude-muziek", "dance-radio-amsterdam", "decibel-eurodance",
        "decibel-party", "feel-good-radio-107-6-fm", "funx-slow-jamz", "grand-prix-radio",
        "grand-prix-radio-classics", "grand-prix-radio-dance", "grolloo-radio", "hardcore-radio",
        "ice-radio-netherlands", "joy-radio", "kink-192k-mp3", "kink-90-s", "kink-classics",
        "kink-distortion", "kink-dna", "kink80s", "kx-classics", "l1-radio", "npo-3fm-alternative",
        "npo-3fm-serious-radio", "npo-funx-amsterdam-nl", "npo-funx-arab", "npo-funx-dance",
        "npo-funx-hip-hop", "npo-funx-latin", "npo-funx-nl", "npo-funx-reggae", "npo-radio-1-nos",
        "npo-radio-2", "npo-radio-4", "npo-radio-4-concerten", "npo-radio-5", "npo-sterren-nl",
        "oude-piraten-hits", "pinguin-aardschok", "pinguin-classics", "pinguin-indie", "pinguin-radio",
        "q-dance-radio", "qmusic", "qmusic-het-foute-uur", "qmusic-non-stop", "qmusic-thema", "radio-10",
        "radio-10-60-s-70-s-hits", "radio-538", "radio-538-hitzone", "radio-538-ibiza",
        "radio-538-nonstop", "radio-538-party", "radio-538-verr-ckte-stunde", "radio-decibel",
        "radio-m-utrecht", "radio-rijnmond", "radio-veronica", "radio-veronica-live", "radionl",
        "reformatorische-omroep", "rtv-noord-holland-nh-radio", "sky-radio", "sky-radio-90-s-hits",
        "sky-radio-christmas", "sky-radio-hits", "sky-radio-lounge", "sky-radio-lovesongs",
        "sky-radio-nice-easy", "sky-radio-smooth-hits", "slam", "slam-mixmarathon", "slam-non-stop",
        "sublime-live", "sublime-jazz", "sublime-soul-classics", "sublime-sunday-chill", "tukker-fm",
        "ujala-radio", "bbc-news", "bbc-radio-1", "bbc-radio-1-dance", "bbc-radio-1xtra", "bbc-radio-2",
        "bbc-radio-3", "bbc-radio-3-unwind", "bbc-radio-4", "bbc-radio-4-extra", "bbc-radio-5-live",
        "bbc-radio-6-music", "bbc-world-service", "british-comedy-1", "capital-dance", "capital-fm-london",
        "classic-fm-at-the-movies", "classic-fm-uk", "danceradiouk-dance-uk", "gold", "heart-80s",
        "heart-london-106-2-mp3", "jazz-london-radio", "lbc-london-news", "lbc-radio",
        "london-soul-radio", "radio-caroline", "radio-x", "smooth-chill", "smooth-radio", "102-7-kiis-fm",
        "181-fm-awesome-80-s", "181-fm-beatles", "181-fm-comedy-club", "181-fm-super-70s",
        "classic-vinyl-hd", "kopb-91-5-oregon-public-broadcasting-portland-or",
        "npr-24-hour-program-stream", "npr-newscast", "radio-paradise-main-mix-128-aac",
        "radio-paradise-mellow-mix-320k-aac", "radio-paradise-rock-mix-320k-aac",
        "smoothjazz-com-128k-mp3", "somafm-groove-salad-128k-mp3", "somafm-secret-agent-128k-mp3",
        "somafm-space-station-soma-128k-aac", "somafm-underground-80s-128k-mp3", "st-louis-classic-rock",
        "walm-old-time-radio", "wbbr-1130-bloomberg-radio-new-york-ny", "wbur-90-9-fm-boston-aac",
        "wcsp-90-1-c-span-radio-washington-dc", "wdcb-90-9-jazz-blues-chicago-il", "wnyc-93-9-fm",
        "z100-new-york-s-1-hit-music-station-whtz", "1000-christmashits", "181-fm-christmas-classics",
        "181-fm-christmas-oldies", "181-fm-christmas-smooth-jazz", "181-fm-christmas-soundtracks",
        "181-fm-christmas-standards", "181-fm-christmas-swing", "80s80s-christmas",
        "antenne-bayern-weihnachtshits", "christmas-fm", "christmas-fm-classical-carols",
        "classical-christmas-fm", "hit-radio-ffh-weihnachtsradio", "radio-santa-claus",
        "sky-radio-christmas-2", "smooth-christmas", "somafm-christmas-lounge-256k",
        "somafm-christmas-rocks", "traditional-christmas", "wqxr-holiday-channel", "your-classical-holiday"
    )

    @Test
    fun testAllOriginal168StationsPreservedAndCatalogExpanded() {
        val stations = RadioCatalog.STATIONS
        assertTrue(
            "Catalogus moet flink uitgebreid zijn (minstens 1000 zenders, gevonden: ${stations.size})",
            stations.size >= 1000
        )
        assertEquals("Exacte catalogusomvang na verificatie moet 1077 zijn", 1077, stations.size)

        // Controleer dat ALLE oorspronkelijke 168 zenders 1-op-1 bewaard zijn
        val currentIds = stations.map { it.id }.toSet()
        for (origId in original168Ids) {
            assertTrue("Oorspronkelijke zender-ID '$origId' moet behouden blijven in de catalogus", currentIds.contains(origId))
        }

        for (station in stations) {
            assertNotNull("Genres lijst van '${station.name}' mag niet null zijn", station.genres)
            assertTrue("Genres alias 'tags' moet gelijk zijn aan genres", station.tags == station.genres)
        }

        val stationsWithTags = stations.count { it.genres.isNotEmpty() }
        assertTrue(
            "Het merendeel van de zenders moet geverifieerde tags uit radio-browser.info hebben (gevonden: $stationsWithTags)",
            stationsWithTags >= 1000
        )
    }

    @Test
    fun testCustomStationsManagementAndFindById() {
        val customStation = RadioStation(
            id = "user:test1234567890abcdef",
            name = "Mijn Piratenzender",
            url = "https://stream.piraat.nl/live",
            description = "Gezellige piratenmuziek",
            group = RadioGroup.NL,
            bitrate = 192,
            codec = "MP3",
            genres = listOf("hollands", "polka", "piraten")
        )

        // Voor toevoeging mag de zender niet vindbaar zijn
        RadioCatalog.setCustomStations(emptyList())
        assertNull(RadioCatalog.findById(customStation.id))

        // Na registratie moet findById en findByUrl hem direct vinden
        RadioCatalog.setCustomStations(listOf(customStation))
        val foundById = RadioCatalog.findById(customStation.id)
        assertNotNull("Eigen zender moet vindbaar zijn via findById", foundById)
        assertEquals("Mijn Piratenzender", foundById?.name)
        assertTrue(foundById?.isCustom == true)

        val foundByUrl = RadioCatalog.findByUrl(customStation.url)
        assertNotNull("Eigen zender moet vindbaar zijn via findByUrl", foundByUrl)
        assertEquals(customStation.id, foundByUrl?.id)

        // byGroup moet hem bevatten
        val nlStations = RadioCatalog.byGroup(RadioGroup.NL, includeCustom = true)
        assertTrue("byGroup moet de eigen zender bevatten", nlStations.any { it.id == customStation.id })

        val nlStationsWithoutCustom = RadioCatalog.byGroup(RadioGroup.NL, includeCustom = false)
        assertTrue("byGroup zonder custom mag hem niet bevatten", nlStationsWithoutCustom.none { it.id == customStation.id })

        // Opruimen
        RadioCatalog.setCustomStations(emptyList())
        assertNull(RadioCatalog.findById(customStation.id))
    }

    @Test
    fun testLegacyIdMapWorksAlongsideCustomStations() {
        // Controleer legacy ID resolutie
        val npo1 = RadioCatalog.findById("npo_radio_1")
        assertNotNull(npo1)
        assertEquals("npo-radio-1-nos", npo1?.id)

        val qmusic = RadioCatalog.findById("qmusic")
        assertNotNull(qmusic)
        assertEquals("qmusic", qmusic?.id)
    }
}
