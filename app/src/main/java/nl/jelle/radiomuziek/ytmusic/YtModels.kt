package nl.jelle.radiomuziek.ytmusic

/**
 * Datamodel voor een YouTube Music-nummer gevonden via InnerTube.
 *
 * @property videoId Unieke YouTube-video-identifier (bijv. "ALsvdSA9tOU").
 * @property title Titel van het nummer.
 * @property artists Hoofdartiest(en) afgeleid uit het eerste segment van de subregel.
 * @property album Albumnaam afgeleid uit het tweede segment van de subregel (leeg als er geen album is).
 * @property durationMs Duur in milliseconden (0 indien onbekend of niet parseerbaar).
 * @property thumbnailUrl URL naar de thumbnail met de hoogste beschikbare resolutie.
 * @property subtitle Volledige ongewijzigde subregel uit de zoekrespons (bijv. "Coldplay • Viva La Vida • 4:03").
 */
data class YtTrack(
    val videoId: String,
    val title: String,
    val artists: String,
    val album: String,
    val durationMs: Long,
    val thumbnailUrl: String,
    val subtitle: String,
)

/**
 * Representatie van een opgeloste directe audio-stream voor afspelen.
 *
 * @property url Directe HTTPS-stream-URL (GoogleVideo playback).
 * @property mimeType MIME-type van de audiostream (bijv. audio/mp4; codecs="mp4a.40.2").
 * @property bitrate Bitrate in bits per seconde (bijv. 131152).
 * @property contentLength Grootte van het audiobestand in bytes (0 indien onbekend).
 */
data class YtAudioStream(
    val url: String,
    val mimeType: String,
    val bitrate: Int,
    val contentLength: Long,
)

/**
 * Exception gegooid bij fouten in het YouTube Music-protocol, netwerkfouten of weigering door InnerTube.
 */
class YtMusicException(message: String) : Exception(message)

/**
 * Eén item in de YouTube Music-startpagina ("Snelle keuzes", mood-carrousels):
 * een afspeellijst, album of mix waar je op kunt tikken om door te bladeren.
 *
 * @property browseId InnerTube browseId van de playlist/album/mix (bijv. "VLRD...").
 * @property title Titel van de kaart (bijv. "Classic Easy Rock").
 * @property subtitle Subtekst (artiesten of beschrijving), kan leeg zijn.
 * @property thumbnailUrl URL naar de thumbnail met de hoogste beschikbare resolutie.
 */
data class YtHomeItem(
    val browseId: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String,
)

/**
 * Eén carrousel/sectie op de YouTube Music-startpagina (bijv. "Snelle keuzes",
 * "Rustgevende melodieën"), met de bijbehorende kaarten.
 *
 * @property title Koptekst van de sectie zoals InnerTube die teruggeeft.
 * @property items Kaarten binnen deze sectie, in bronvolgorde.
 */
data class YtHomeSection(
    val title: String,
    val items: List<YtHomeItem>,
)
