package nl.jelle.radiomuziek.cast

import android.content.Context
import com.google.android.gms.cast.framework.CastButtonFactory
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability

/**
 * Helper voor graceful degradation van Google Cast functionaliteit.
 * Voorkomt crashes en eindeloze initialisatie-pogingen op systemen zonder
 * Google Play Services (zoals standaard GrapheneOS).
 */
object CastAvailability {

    @Volatile
    private var isAvailable: Boolean? = null

    /**
     * Controleert eenmalig of Google Play Services en de Google Cast SDK beschikbaar zijn.
     * Het resultaat wordt gecached zodat er geen herhaalde pogingen plaatsvinden.
     */
    fun isCastAvailable(context: Context): Boolean {
        isAvailable?.let { return it }

        synchronized(this) {
            isAvailable?.let { return it }

            val available = try {
                val googleApiAvailability = GoogleApiAvailability.getInstance()
                val resultCode = googleApiAvailability.isGooglePlayServicesAvailable(context.applicationContext)
                if (resultCode != ConnectionResult.SUCCESS) {
                    false
                } else {
                    // Verifieer dat CastContext succesvol kan initialiseren zonder excepties
                    CastContext.getSharedInstance(context.applicationContext)
                    true
                }
            } catch (_: Throwable) {
                false
            }

            isAvailable = available
            return available
        }
    }

    /**
     * Geeft de beschikbare afspeelroutes (o.a. Chromecast-/Google-speakers) terug.
     *
     * We gebruiken bewust NIET `MediaRouteButton`: die crasht in een Compose-context met
     * "background can not be translucent: #0". De MediaRouter-routes werken wel gewoon.
     */
    fun availableRoutes(context: Context): List<androidx.mediarouter.media.MediaRouter.RouteInfo> {
        return try {
            androidx.mediarouter.media.MediaRouter.getInstance(context).routes.filter { it.isEnabled }
        } catch (t: Throwable) {
            android.util.Log.w("CastAvailability", "Routes ophalen mislukt", t)
            emptyList()
        }
    }

    /** Stuurt het afspelen naar de gekozen route (of terug naar het toestel zelf). */
    fun selectRoute(context: Context, route: androidx.mediarouter.media.MediaRouter.RouteInfo) {
        try {
            androidx.mediarouter.media.MediaRouter.getInstance(context).selectRoute(route)
        } catch (t: Throwable) {
            android.util.Log.w("CastAvailability", "Route selecteren mislukt", t)
        }
    }

    /** Naam van de route waar nu naartoe wordt afgespeeld (null = toestel zelf). */
    fun selectedRouteName(context: Context): String? {
        return try {
            androidx.mediarouter.media.MediaRouter.getInstance(context).selectedRoute?.name?.toString()
        } catch (t: Throwable) {
            null
        }
    }

    /**
     * Korte diagnostiek in gewone taal, zodat in de app te zien is WAAROM casten wel/niet kan.
     * Op GrapheneOS is dat meestal: geen (sandboxed) Google Play Services.
     */
    fun diagnostics(context: Context): String {
        val status = try {
            GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context.applicationContext)
        } catch (t: Throwable) {
            return "onbekende fout bij het controleren van Play Services"
        }
        if (status != ConnectionResult.SUCCESS) {
            val reason = when (status) {
                ConnectionResult.SERVICE_MISSING -> "Google Play Services is niet geinstalleerd"
                ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED -> "Play Services is te oud"
                ConnectionResult.SERVICE_DISABLED -> "Play Services is uitgeschakeld"
                ConnectionResult.SERVICE_INVALID -> "Play Services is ongeldig voor dit toestel"
                else -> "Play Services niet beschikbaar (code $status)"
            }
            return "niet beschikbaar - $reason"
        }
        return try {
            CastContext.getSharedInstance(context.applicationContext)
            "beschikbaar"
        } catch (t: Throwable) {
            "niet beschikbaar - Cast kon niet initialiseren (${t.javaClass.simpleName})"
        }
    }

    /**
     * Maakt de Cast-knop, of geeft null terug als dat niet lukt.
     *
     * MediaRouteButton leest `colorBackground` uit het thema en gooit
     * "background can not be translucent: #0" zodra die ontbreekt of transparant is (wat in
     * Compose gebeurt: de host-context heeft geen colorBackground). We forceren daarom een
     * eigen thema-attribuut en vangen alsnog alles af: een niet-te-tonen Cast-knop mag NOOIT
     * de hele app laten crashen.
     */
    fun createRouteButtonOrNull(context: Context): android.view.View? {
        return try {
            val themed = android.view.ContextThemeWrapper(
                context,
                nl.jelle.radiomuziek.R.style.CastButtonThemeFix
            )
            androidx.mediarouter.app.MediaRouteButton(themed).apply {
                CastButtonFactory.setUpMediaRouteButton(themed, this)
            }
        } catch (t: Throwable) {
            android.util.Log.w("CastAvailability", "Cast-knop kon niet worden aangemaakt", t)
            null
        }
    }

    /**
     * Geeft de gedeelde CastContext-instantie terug indien beschikbaar, of null bij afwezigheid.
     */
    fun getCastContext(context: Context): CastContext? {
        return if (isCastAvailable(context)) {
            try {
                CastContext.getSharedInstance(context.applicationContext)
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
    }
}
