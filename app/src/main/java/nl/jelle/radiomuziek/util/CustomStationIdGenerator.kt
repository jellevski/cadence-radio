package nl.jelle.radiomuziek.util

import java.security.MessageDigest

/**
 * Genereert een stabiel, deterministisch ID voor eigen zenders (bijv. "user:<sha1(url)>").
 * Voldoet aan eis A zodat laatst-gespeeld en hervatten blijft werken na herstart van de app.
 */
object CustomStationIdGenerator {

    fun generateId(url: String): String {
        val normalizedUrl = url.trim().lowercase()
        val md = MessageDigest.getInstance("SHA-1")
        val bytes = md.digest(normalizedUrl.toByteArray(Charsets.UTF_8))
        val hex = bytes.joinToString("") { "%02x".format(it) }
        return "user:$hex"
    }
}
