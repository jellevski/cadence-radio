package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.model.EqualizerPreset
import nl.jelle.radiomuziek.model.EqualizerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests voor de Equalizer-logica en voorinstellingen (Fase 1).
 */
class EqualizerPresetTest {

    @Test
    fun testAllRequiredPresetsExist() {
        val presetNames = EqualizerPreset.entries.map { it.name }
        assertTrue("Preset FLAT moet bestaan", presetNames.contains("FLAT"))
        assertTrue("Preset ROCK moet bestaan", presetNames.contains("ROCK"))
        assertTrue("Preset POP moet bestaan", presetNames.contains("POP"))
        assertTrue("Preset JAZZ moet bestaan", presetNames.contains("JAZZ"))
        assertTrue("Preset CLASSICAL moet bestaan", presetNames.contains("CLASSICAL"))
        assertTrue("Preset BASS moet bestaan", presetNames.contains("BASS"))
        assertTrue("Preset VOCAL moet bestaan", presetNames.contains("VOCAL"))
        assertTrue("Preset CUSTOM moet bestaan", presetNames.contains("CUSTOM"))
    }

    @Test
    fun testPresetBandCountsAndRanges() {
        EqualizerPreset.entries.forEach { preset ->
            val bands = preset.defaultBands()
            assertEquals("Elke preset moet exact 5 banden definiëren", 5, bands.size)
            bands.forEach { db ->
                assertTrue(
                    "Band dB niveau $db voor $preset moet tussen -15 en +15 dB liggen",
                    db in -15..15
                )
            }
        }
    }

    @Test
    fun testFlatPresetAllZero() {
        val flatBands = EqualizerPreset.FLAT.defaultBands()
        assertEquals(listOf(0, 0, 0, 0, 0), flatBands)
    }

    @Test
    fun testFromNameFallback() {
        assertEquals(EqualizerPreset.ROCK, EqualizerPreset.fromName("ROCK"))
        assertEquals(EqualizerPreset.ROCK, EqualizerPreset.fromName("rock"))
        assertEquals(EqualizerPreset.POP, EqualizerPreset.fromName("PoP"))
        assertEquals(EqualizerPreset.FLAT, EqualizerPreset.fromName(null))
        assertEquals(EqualizerPreset.FLAT, EqualizerPreset.fromName("ONBEKEND"))
        assertEquals(EqualizerPreset.FLAT, EqualizerPreset.fromName(""))
    }

    @Test
    fun testEqualizerStateDefaults() {
        val defaultState = EqualizerState()
        assertFalse("Equalizer moet standaard uitgeschakeld zijn", defaultState.isEnabled)
        assertTrue("Equalizer moet standaard als ondersteund gemarkeerd zijn", defaultState.isSupported)
        assertEquals(EqualizerPreset.FLAT, defaultState.preset)
        assertEquals(listOf(0, 0, 0, 0, 0), defaultState.bands)
        assertEquals(0, defaultState.bassBoost)
        assertEquals(0, defaultState.virtualizer)
        assertEquals(0, defaultState.loudnessEnhancerGain)
        assertEquals(-15, defaultState.minBandLevelDb)
        assertEquals(15, defaultState.maxBandLevelDb)
    }
}
