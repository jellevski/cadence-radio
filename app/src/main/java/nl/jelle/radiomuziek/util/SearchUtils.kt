package nl.jelle.radiomuziek.util

import java.text.Normalizer
import java.util.Locale

/**
 * Hulpfuncties voor hoofdletterongevoelige en diakriet-tolerante zoekopdrachten.
 * Voldoet aan eis B (Audials: GlobalSearchControl).
 */
object SearchUtils {

    private val DIACRITICS_REGEX = "\\p{InCombiningDiacriticalMarks}+".toRegex()

    /**
     * Normaliseert tekst naar kleine letters en verwijdert accenten/diakritische tekens
     * (bijv. "é" -> "e", "ü" -> "u", "ë" -> "e", "ô" -> "o").
     */
    fun normalize(text: String): String {
        if (text.isEmpty()) return ""
        val nfd = Normalizer.normalize(text, Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(nfd, "")
            .lowercase(Locale.ROOT)
            .trim()
    }

    /**
     * Controleert of [target] de zoekterm [query] bevat, case-insensitive en diakriet-tolerant.
     */
    fun matches(target: String, query: String): Boolean {
        val normQuery = normalize(query)
        if (normQuery.isEmpty()) return true
        val normTarget = normalize(target)
        return normTarget.contains(normQuery)
    }

    /**
     * Controleert of een van de elementen in [targets] de zoekterm [query] bevat.
     */
    fun matchesAny(targets: Iterable<String>, query: String): Boolean {
        val normQuery = normalize(query)
        if (normQuery.isEmpty()) return true
        return targets.any { matches(it, normQuery) }
    }

    /**
     * Controleert of [target] de zoekterm [query] bevat, case-insensitive en diakriet-tolerant.
     * Parameter-volgorde: (query, target).
     */
    fun matchesNormalized(query: String, target: String): Boolean {
        return matches(target, query)
    }
}
