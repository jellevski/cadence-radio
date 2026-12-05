package nl.jelle.radiomuziek.i18n

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import java.util.Locale

/**
 * In-app taalkeuze, los van de systeemtaal van het toestel.
 *
 * Waarom een aparte [SharedPreferences]-opslag en niet DataStore: de taal
 * moet **synchroon** beschikbaar zijn in [android.app.Activity.attachBaseContext],
 * vóór de eerste resource-lookup. DataStore is asynchroon en zou de eerste
 * frame in de verkeerde taal renderen.
 *
 * De keuze wordt toegepast via [Context.createConfigurationContext] op de
 * **Activity**-context. Dat werkt op elke API 26+ (minSdk van deze app) en
 * dekt álle resources: strings, meervouden, datumnotatie en
 * [java.text.DateFormat].
 *
 * BELANGRIJK — waarom niet op de Application-context: het vervangen van de
 * applicatie-basiscontext breekt `androidx.startup` en
 * `androidx.lifecycle.ProcessLifecycleInitializer`, die
 * `context.applicationContext` hardcasten naar [android.app.Application]
 * (ClassCastException). Daarom wordt uitsluitend de Activity-context
 * omhuld; de app-context (notificaties, services) blijft de systeemtaal
 * volgen.
 */
object AppLanguage {

    private const val PREFS = "app_language"
    private const val KEY_TAG = "language_tag"

    /** Sentinel voor "volg de systeemtaal van het toestel". */
    const val SYSTEM = "system"

    /**
     * Beschikbare talen. De tag is de BCP-47-tag die in de Configuration
     * wordt gezet; [endonym] is de naam in de taal zelf (zoals gebruikelijk
     * in taalkeuzemenu's).
     */
    data class Language(
        val tag: String,
        val endonym: String,
    )

    val LANGUAGES: List<Language> = listOf(
        Language("nl", "Nederlands"),
        Language("en", "English"),
        Language("es", "Español"),
    )

    private fun prefs(context: Context): SharedPreferences {
        // Tijdens Application.attachBaseContext kan applicationContext nog
        // null zijn; val dan terug op de doorgegeven context zelf.
        val app = context.applicationContext ?: context
        return app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    /** De opgeslagen taaltag, of [SYSTEM] als de gebruiker niets koos. */
    fun getSavedTag(context: Context): String =
        prefs(context).getString(KEY_TAG, SYSTEM) ?: SYSTEM

    /** Slaat de keuze op. Neem daarna de Activity opnieuw aan (recreate). */
    fun setTag(context: Context, tag: String) {
        prefs(context).edit { putString(KEY_TAG, tag) }
    }

    /**
     * Bouwt een context waarin de opgeslagen taal is toegepast. Wordt in
     * `Activity.attachBaseContext` aangeroepen; geeft de context ongewijzigd
     * terug als de gebruiker "systeemtaal" koos, zodat Android het eigen
     * gedrag houdt.
     */
    fun wrap(context: Context): Context {
        val tag = getSavedTag(context)
        if (tag == SYSTEM) return context
        val locale = localeFor(tag) ?: return context
        val config = Configuration(context.resources.configuration)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocales(LocaleList(locale))
        } else {
            @Suppress("DEPRECATION")
            config.locale = locale
        }
        // createConfigurationContext geeft een context met de juiste
        // resources zonder de gedeelde Resources van de app te muteren, en
        // zonder de Application-binding te verbreken.
        return context.createConfigurationContext(config)
    }

    /** Vertaalt een taaltag naar een [Locale]; null bij onbekende tags. */
    private fun localeFor(tag: String): Locale? =
        when (tag) {
            "nl" -> Locale.forLanguageTag("nl-NL")
            "en" -> Locale.forLanguageTag("en-US")
            "es" -> Locale.forLanguageTag("es-ES")
            else -> null
        }
}
