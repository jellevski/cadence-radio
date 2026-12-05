package nl.jelle.radiomuziek.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.data.PreferencesRepository

/**
 * BroadcastReceiver voor BOOT_COMPLETED.
 * Hervat het laatst gespeelde item na herstart alleen als de gebruiker dit
 * expliciet heeft ingeschakeld in de instellingen (standaard UIT).
 */
@androidx.media3.common.util.UnstableApi
class BootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootReceiver"
        private const val BOOT_SETTLE_DELAY_MS = 2500L
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON" &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_TIME_CHANGED
        ) {
            return
        }
        Log.d(TAG, "Ontvangen actie: $action")
        val isBootAction = action == Intent.ACTION_BOOT_COMPLETED || action == "android.intent.action.QUICKBOOT_POWERON"

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val preferencesRepository = PreferencesRepository.getInstance(context)
                val isBootResumeEnabled = preferencesRepository.isResumeAfterRebootEnabled()

                // Herplan alle geplande wekkers en opnameregels na herstart via AlarmManager
                val recordingRepository = nl.jelle.radiomuziek.recording.RecordingRepository.getInstance(context)
                val rules = recordingRepository.getAllRules()
                Log.i(TAG, "Herstellen van ${rules.size} wekkers en planningen na herstart/tijdwijziging...")
                nl.jelle.radiomuziek.recording.RecordingScheduler.rescheduleAll(context, rules)

                // Werk de home-screen widgets bij met het laatst opgeslagen item
                nl.jelle.radiomuziek.widget.MediaWidgetManager.updateAllWidgets(context)

                if (isBootAction && isBootResumeEnabled) {
                    Log.i(TAG, "Hervatten na herstart is ingeschakeld; wachten op audiosysteem...")
                    delay(BOOT_SETTLE_DELAY_MS)
                    PlaybackService.startResume(context)
                    Log.i(TAG, "Hervatten na herstart succesvol geïnitieerd")
                } else if (isBootAction) {
                    Log.d(TAG, "Hervatten na herstart is uitgeschakeld (standaard); geen actie")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Fout bij verwerken van $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
