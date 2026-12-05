package nl.jelle.radiomuziek.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * BroadcastReceiver die interactieve acties vanaf de home-screen widgets ontvangt
 * en doorstuurt naar MediaWidgetManager / PlaybackService.
 */
@androidx.media3.common.util.UnstableApi
class WidgetActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_PLAY_PAUSE = "nl.jelle.radiomuziek.widget.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "nl.jelle.radiomuziek.widget.ACTION_NEXT"
        const val ACTION_PREVIOUS = "nl.jelle.radiomuziek.widget.ACTION_PREVIOUS"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            ACTION_PLAY_PAUSE -> {
                MediaWidgetManager.handlePlayPause(context)
            }
            ACTION_NEXT -> {
                MediaWidgetManager.handleNext(context)
            }
            ACTION_PREVIOUS -> {
                MediaWidgetManager.handlePrevious(context)
            }
        }
    }
}
