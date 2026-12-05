package nl.jelle.radiomuziek.ytmusic

/**
 * Vastgelegde InnerTube-configuratie van de publieke YouTube Music-webclient.
 * Gemeten op 2026-11-13 uit de HTML van music.youtube.com; dient als terugvalwaarde
 * wanneer het ophalen van de actuele waarden mislukt.
 */
object YtConfigDefaults {
    const val INNERTUBE_API_KEY = "AIzaSyC9XL3ZjWddXya6X74dJoCTL-WEYFDNX30"
    const val WEB_REMIX_CLIENT_VERSION = "1.20261110.04.00"
}
