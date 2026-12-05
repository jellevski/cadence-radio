package nl.jelle.radiomuziek.service

import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.BuildConfig
import nl.jelle.radiomuziek.data.PreferencesRepository

/**
 * BroadcastReceiver voor het detecteren van gekoppelde Bluetooth-audioapparaten
 * en het automatisch hervatten van de laatst gespeelde media na 1,5 seconde.
 */
@androidx.media3.common.util.UnstableApi
class BluetoothReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BluetoothReceiver"
        const val ACTION_DEBUG_BT_CONNECTED = "nl.jelle.radiomuziek.DEBUG_BT_CONNECTED"
        private const val A2DP_ROUTE_SETTLE_DELAY_MS = 1500L
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        Log.d(TAG, "Ontvangen actie: $action")

        val isDebugTrigger = action == ACTION_DEBUG_BT_CONNECTED

        if (isDebugTrigger) {
            // Vereiste 6: Alleen uitvoeren als BuildConfig.DEBUG actief is
            if (!BuildConfig.DEBUG) {
                Log.w(TAG, "Debug broadcast genegeerd in release build")
                return
            }
            Log.i(TAG, "Debug Bluetooth-verbinding geactiveerd via $action")
        } else {
            val isAclConnected = action == BluetoothDevice.ACTION_ACL_CONNECTED
            val isA2dpConnected = action == BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED &&
                    intent.getIntExtra(BluetoothProfile.EXTRA_STATE, BluetoothProfile.STATE_DISCONNECTED) == BluetoothProfile.STATE_CONNECTED

            if (!isAclConnected && !isA2dpConnected) {
                // Geen verbindingsgebeurtenis (bijv. ontkoppelen): geen hervatting
                return
            }

            // Controleer of het apparaat gekoppeld (bonded) is
            val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }

            val isBonded = try {
                device?.bondState == BluetoothDevice.BOND_BONDED
            } catch (e: SecurityException) {
                Log.w(TAG, "Geen permissie om bondState te lezen", e)
                false
            }

            // Voor A2DP kan het apparaat ook al direct verbonden zijn
            if (!isBonded && !isA2dpConnected) {
                Log.d(TAG, "Apparaat is niet gekoppeld (BOND_BONDED); geen actie")
                return
            }
        }

        // Voer het hervatten asynchroon uit met een vertraging van ~1,5 seconde
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val preferencesRepository = PreferencesRepository.getInstance(context)

                // Controleer of de gebruiker Bluetooth-hervatten heeft ingeschakeld (standaard aan)
                if (!preferencesRepository.isBluetoothResumeEnabled()) {
                    Log.d(TAG, "Automatisch hervatten via Bluetooth is uitgeschakeld in instellingen")
                    return@launch
                }

                // Wacht ~1,5 seconde zodat de A2DP-audioroute gereed is
                delay(A2DP_ROUTE_SETTLE_DELAY_MS)

                // Hervat het laatst gespeelde item via de achtergrondservice
                PlaybackService.startResume(context)
                Log.i(TAG, "Hervatten getriggerd na Bluetooth audio-verbinding")
            } catch (e: Exception) {
                Log.e(TAG, "Fout bij automatisch hervatten via Bluetooth", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
