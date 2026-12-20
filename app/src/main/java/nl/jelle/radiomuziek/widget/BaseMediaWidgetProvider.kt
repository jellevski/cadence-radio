package nl.jelle.radiomuziek.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Basisklasse voor de vier home-screen widgets van Radio en Muziek.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
abstract class BaseMediaWidgetProvider(
    val variant: WidgetVariant
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        MediaWidgetManager.updateWidgets(context, appWidgetManager, appWidgetIds, variant)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == MediaWidgetManager.ACTION_UPDATE_WIDGETS) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, javaClass))
            if (ids.isNotEmpty()) {
                MediaWidgetManager.updateWidgets(context, appWidgetManager, ids, variant)
            }
        }
    }
}
