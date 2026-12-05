package nl.jelle.radiomuziek.model

import nl.jelle.radiomuziek.R

/**
 * Beschikbare equalizer-voorinstellingen volgens specificatie:
 * Vlak, Rock, Pop, Jazz, Klassiek, Bas, Stem, plus Vrij (Aangepast).
 */
enum class EqualizerPreset(val titleResId: Int) {
    FLAT(R.string.eq_preset_flat),
    ROCK(R.string.eq_preset_rock),
    POP(R.string.eq_preset_pop),
    JAZZ(R.string.eq_preset_jazz),
    CLASSICAL(R.string.eq_preset_classical),
    BASS(R.string.eq_preset_bass),
    VOCAL(R.string.eq_preset_vocal),
    CUSTOM(R.string.eq_preset_custom);

    /**
     * Standaard dB-niveaus (-15..+15) voor 5 frequentiebanden (60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz).
     */
    fun defaultBands(): List<Int> = when (this) {
        FLAT -> listOf(0, 0, 0, 0, 0)
        ROCK -> listOf(5, 3, -1, 3, 5)
        POP -> listOf(-1, 2, 4, 2, -1)
        JAZZ -> listOf(3, 2, -1, 2, 4)
        CLASSICAL -> listOf(4, 3, -1, 2, 3)
        BASS -> listOf(6, 4, 1, 0, 0)
        VOCAL -> listOf(-3, 1, 5, 3, -1)
        CUSTOM -> listOf(0, 0, 0, 0, 0)
    }

    companion object {
        fun fromName(name: String?): EqualizerPreset {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: FLAT
        }
    }
}

/**
 * Datamodel voor de complete status van de equalizer en audio-effecten.
 * Persistent in DataStore en toegepast via AudioEffectsManager.
 */
data class EqualizerState(
    val isEnabled: Boolean = false,
    val isSupported: Boolean = true,
    val preset: EqualizerPreset = EqualizerPreset.FLAT,
    val bands: List<Int> = listOf(0, 0, 0, 0, 0), // 5 banden in dB (-15..+15)
    val bandFrequenciesHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val minBandLevelDb: Int = -15,
    val maxBandLevelDb: Int = 15,
    val bassBoost: Int = 0, // 0..1000
    val virtualizer: Int = 0, // 0..1000
    val loudnessEnhancerGain: Int = 0 // 0..1000 mB
)
