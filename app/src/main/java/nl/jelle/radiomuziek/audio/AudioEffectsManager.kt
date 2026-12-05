package nl.jelle.radiomuziek.audio

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.util.Log
import nl.jelle.radiomuziek.model.EqualizerState
import kotlin.math.roundToInt

/**
 * Beheert de native audio-effecten van Android (android.media.audiofx):
 * Equalizer, BassBoost, Virtualizer en LoudnessEnhancer.
 *
 * Gekoppeld aan de audio-sessie van ExoPlayer (of globale sessie 0 als fallback).
 * Vangt alle mogelijke hardware- en permissiefouten netjes op zonder te crashen.
 */
class AudioEffectsManager(private val context: Context) {

    companion object {
        private const val TAG = "AudioEffectsManager"

        data class AudioCapabilities(
            val isSupported: Boolean,
            val minBandLevelDb: Int,
            val maxBandLevelDb: Int,
            val bandFrequenciesHz: List<Int>
        )

        /**
         * Controleert of de audiohardware van het toestel equalizer-effecten ondersteunt
         * en haalt de beschikbare frequentiebanden en dB-bereiken op.
         */
        fun detectCapabilities(): AudioCapabilities {
            var tempEqualizer: Equalizer? = null
            return try {
                tempEqualizer = Equalizer(0, 0)
                val numBands = tempEqualizer.numberOfBands.toInt()
                val range = tempEqualizer.bandLevelRange // [min_mB, max_mB]
                val minDb = (range[0] / 100).toInt()
                val maxDb = (range[1] / 100).toInt()
                val freqs = mutableListOf<Int>()
                for (i in 0 until numBands) {
                    val centerFreqmHz = tempEqualizer.getCenterFreq(i.toShort())
                    freqs.add((centerFreqmHz / 1000))
                }
                AudioCapabilities(
                    isSupported = numBands > 0,
                    minBandLevelDb = minDb,
                    maxBandLevelDb = maxDb,
                    bandFrequenciesHz = if (freqs.isNotEmpty()) freqs else listOf(60, 230, 910, 3600, 14000)
                )
            } catch (e: Throwable) {
                Log.w(TAG, "Audio hardware ondersteunt geen equalizer: ${e.message}")
                AudioCapabilities(
                    isSupported = false,
                    minBandLevelDb = -15,
                    maxBandLevelDb = 15,
                    bandFrequenciesHz = listOf(60, 230, 910, 3600, 14000)
                )
            } finally {
                try {
                    tempEqualizer?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private var currentSessionId: Int = -1
    private var isCastActive: Boolean = false
    private var isHardwareSupported: Boolean = true
    private var lastState: EqualizerState? = null

    private var minLevelmB: Short = -1500
    private var maxLevelmB: Short = 1500
    private var detectedFrequencies: List<Int> = listOf(60, 230, 910, 3600, 14000)

    val isSupported: Boolean
        get() = isHardwareSupported

    val bandFrequenciesHz: List<Int>
        get() = detectedFrequencies

    val minBandLevelDb: Int
        get() = (minLevelmB / 100).toInt()

    val maxBandLevelDb: Int
        get() = (maxLevelmB / 100).toInt()

    /**
     * Koppelt de audio-effecten aan de actieve audio-sessie van ExoPlayer.
     * Bij audioSessionId <= 0 of C.AUDIO_SESSION_ID_UNSET wordt teruggevallen op 0 (globale mix).
     */
    fun attachAudioSession(audioSessionId: Int) {
        val targetSessionId = if (audioSessionId > 0) audioSessionId else 0
        if (targetSessionId == currentSessionId && equalizer != null) {
            return
        }

        releaseEffects()
        currentSessionId = targetSessionId

        try {
            // 1. Equalizer initialiseren
            equalizer = Equalizer(0, targetSessionId).apply {
                val range = bandLevelRange
                if (range.size >= 2) {
                    minLevelmB = range[0]
                    maxLevelmB = range[1]
                }
                val numBands = numberOfBands.toInt()
                val freqs = mutableListOf<Int>()
                for (i in 0 until numBands) {
                    val mHz = getCenterFreq(i.toShort())
                    freqs.add(mHz / 1000)
                }
                if (freqs.isNotEmpty()) {
                    detectedFrequencies = freqs
                }
            }
            isHardwareSupported = true
        } catch (e: Throwable) {
            Log.w(TAG, "Equalizer kon niet worden gekoppeld aan sessie $targetSessionId: ${e.message}")
            equalizer = null
            isHardwareSupported = false
        }

        try {
            // 2. BassBoost initialiseren
            bassBoost = BassBoost(0, targetSessionId)
        } catch (e: Throwable) {
            Log.w(TAG, "BassBoost niet beschikbaar voor sessie $targetSessionId: ${e.message}")
            bassBoost = null
        }

        try {
            // 3. Virtualizer initialiseren
            virtualizer = Virtualizer(0, targetSessionId)
        } catch (e: Throwable) {
            Log.w(TAG, "Virtualizer niet beschikbaar voor sessie $targetSessionId: ${e.message}")
            virtualizer = null
        }

        try {
            // 4. LoudnessEnhancer initialiseren (API 19+)
            loudnessEnhancer = LoudnessEnhancer(targetSessionId)
        } catch (e: Throwable) {
            Log.w(TAG, "LoudnessEnhancer niet beschikbaar voor sessie $targetSessionId: ${e.message}")
            loudnessEnhancer = null
        }

        // Pas laatst bekende configuratie direct toe op de nieuwe sessie
        lastState?.let { applyState(it) }
    }

    /**
     * Past de equalizer-instellingen toe op de actieve audio-effecten.
     */
    fun applyState(state: EqualizerState) {
        lastState = state

        if (isCastActive) {
            // CastPlayer heeft geen lokale audiosessie; schakel alle effecten uit
            setEffectsEnabled(false)
            return
        }

        val enabled = state.isEnabled && isHardwareSupported
        setEffectsEnabled(enabled)

        if (!enabled) {
            return
        }

        // Equalizer frequentiebanden toepassen
        try {
            equalizer?.let { eq ->
                val numBands = eq.numberOfBands.toInt()
                val bands = state.bands
                for (i in 0 until minOf(numBands, bands.size)) {
                    val db = bands[i]
                    val mB = (db * 100).toShort().coerceIn(minLevelmB, maxLevelmB)
                    eq.setBandLevel(i.toShort(), mB)
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Fout bij instellen equalizer banden: ${e.message}")
        }

        // BassBoost sterkte (0..1000)
        try {
            bassBoost?.let { bb ->
                if (bb.strengthSupported) {
                    val strength = state.bassBoost.coerceIn(0, 1000).toShort()
                    bb.setStrength(strength)
                    bb.enabled = enabled && strength > 0
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Fout bij instellen BassBoost: ${e.message}")
        }

        // Virtualizer sterkte (0..1000)
        try {
            virtualizer?.let { virt ->
                if (virt.strengthSupported) {
                    val strength = state.virtualizer.coerceIn(0, 1000).toShort()
                    virt.setStrength(strength)
                    virt.enabled = enabled && strength > 0
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Fout bij instellen Virtualizer: ${e.message}")
        }

        // LoudnessEnhancer doelversterking (0..1000 mB)
        try {
            loudnessEnhancer?.let { le ->
                val gain = state.loudnessEnhancerGain.coerceIn(0, 1000)
                le.setTargetGain(gain)
                le.enabled = enabled && gain > 0
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Fout bij instellen LoudnessEnhancer: ${e.message}")
        }
    }

    /**
     * Markeert of Google Cast momenteel actief is.
     * Bij Cast actief worden audio-effecten lokaal uitgeschakeld.
     */
    fun setCastActive(active: Boolean) {
        if (isCastActive == active) return
        isCastActive = active
        if (active) {
            setEffectsEnabled(false)
        } else {
            lastState?.let { applyState(it) }
        }
    }

    private fun setEffectsEnabled(enabled: Boolean) {
        try { equalizer?.enabled = enabled } catch (_: Throwable) {}
        try { bassBoost?.enabled = enabled && (lastState?.bassBoost ?: 0) > 0 } catch (_: Throwable) {}
        try { virtualizer?.enabled = enabled && (lastState?.virtualizer ?: 0) > 0 } catch (_: Throwable) {}
        try { loudnessEnhancer?.enabled = enabled && (lastState?.loudnessEnhancerGain ?: 0) > 0 } catch (_: Throwable) {}
    }

    private fun releaseEffects() {
        try { equalizer?.release() } catch (_: Throwable) {}
        try { bassBoost?.release() } catch (_: Throwable) {}
        try { virtualizer?.release() } catch (_: Throwable) {}
        try { loudnessEnhancer?.release() } catch (_: Throwable) {}
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
    }

    /**
     * Geeft alle native audiofx bronnen vrij bij beëindiging van de service.
     */
    fun release() {
        releaseEffects()
        currentSessionId = -1
    }
}
