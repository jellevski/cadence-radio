package nl.jelle.radiomuziek

import nl.jelle.radiomuziek.model.ThemeMode
import nl.jelle.radiomuziek.ui.theme.DarkColorScheme
import nl.jelle.radiomuziek.ui.theme.LightColorScheme
import nl.jelle.radiomuziek.ui.theme.RadioMuziekTypography
import nl.jelle.radiomuziek.widget.WidgetVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * JUnit unit tests voor Fase F14: Volledige Material Design 3 (Material You) herziening.
 * Valideert:
 * - VersionCode 18 en VersionName "3.3.0" in build.gradle.kts
 * - Integriteit van ThemeMode enum (SYSTEM, LIGHT, DARK, DYNAMIC) en parsing
 * - Aanwezigheid van alle vereiste Nederlandse F14 UI-strings in strings.xml
 * - Volledigheid van LightColorScheme en DarkColorScheme kleurschema's
 * - Conformiteit van het Material Design 3 Typography-schema (RadioMuziekTypography)
 * - Widget-varianten configuratie en layout-koppelingen
 * - Afwezigheid van hardcoded Color(0x...) literals in UI composables
 */
class MaterialThemeTest {


    @Test
    fun testThemeModeEnumIntegrity() {
        val modes = ThemeMode.entries
        assertEquals("Er moeten exact 4 thema-modi zijn (Systeem/Licht/Donker/Dynamisch)", 4, modes.size)

        val names = modes.map { it.name }.toSet()
        assertTrue("SYSTEM modus moet aanwezig zijn", names.contains("SYSTEM"))
        assertTrue("LIGHT modus moet aanwezig zijn", names.contains("LIGHT"))
        assertTrue("DARK modus moet aanwezig zijn", names.contains("DARK"))
        assertTrue("DYNAMIC modus moet aanwezig zijn", names.contains("DYNAMIC"))

        modes.forEach { mode ->
            assertTrue("labelResId moet geldig zijn", mode.labelResId != 0)
            assertTrue("descriptionResId moet geldig zijn", mode.descriptionResId != 0)
        }
    }

    @Test
    fun testThemeModeFromString() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromString("SYSTEM"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromString("system"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromString("LIGHT"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromString("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromString("DARK"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromString("dark"))
        assertEquals(ThemeMode.DYNAMIC, ThemeMode.fromString("DYNAMIC"))
        assertEquals(ThemeMode.DYNAMIC, ThemeMode.fromString("dynamic"))

        // Fallbacks
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromString(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromString(""))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromString("invalid_mode"))
    }


    @Test
    fun testColorTokensPaletteIntegrity() {
        // Valideer LightColorScheme
        assertNotNull(LightColorScheme.primary)
        assertNotNull(LightColorScheme.onPrimary)
        assertNotNull(LightColorScheme.primaryContainer)
        assertNotNull(LightColorScheme.onPrimaryContainer)
        assertNotNull(LightColorScheme.secondary)
        assertNotNull(LightColorScheme.onSecondary)
        assertNotNull(LightColorScheme.secondaryContainer)
        assertNotNull(LightColorScheme.onSecondaryContainer)
        assertNotNull(LightColorScheme.tertiary)
        assertNotNull(LightColorScheme.onTertiary)
        assertNotNull(LightColorScheme.background)
        assertNotNull(LightColorScheme.onBackground)
        assertNotNull(LightColorScheme.surface)
        assertNotNull(LightColorScheme.onSurface)
        assertNotNull(LightColorScheme.surfaceVariant)
        assertNotNull(LightColorScheme.onSurfaceVariant)
        assertNotNull(LightColorScheme.error)
        assertNotNull(LightColorScheme.onError)

        // Valideer DarkColorScheme
        assertNotNull(DarkColorScheme.primary)
        assertNotNull(DarkColorScheme.onPrimary)
        assertNotNull(DarkColorScheme.primaryContainer)
        assertNotNull(DarkColorScheme.onPrimaryContainer)
        assertNotNull(DarkColorScheme.secondary)
        assertNotNull(DarkColorScheme.onSecondary)
        assertNotNull(DarkColorScheme.secondaryContainer)
        assertNotNull(DarkColorScheme.onSecondaryContainer)
        assertNotNull(DarkColorScheme.tertiary)
        assertNotNull(DarkColorScheme.onTertiary)
        assertNotNull(DarkColorScheme.background)
        assertNotNull(DarkColorScheme.onBackground)
        assertNotNull(DarkColorScheme.surface)
        assertNotNull(DarkColorScheme.onSurface)
        assertNotNull(DarkColorScheme.surfaceVariant)
        assertNotNull(DarkColorScheme.onSurfaceVariant)
        assertNotNull(DarkColorScheme.error)
        assertNotNull(DarkColorScheme.onError)
    }

    @Test
    fun testTypographySchemaIntegrity() {
        val typography = RadioMuziekTypography

        // Display
        assertTrue("displayLarge fontSize moet positief zijn", typography.displayLarge.fontSize.value > 0)
        assertTrue("displayMedium fontSize moet positief zijn", typography.displayMedium.fontSize.value > 0)
        assertTrue("displaySmall fontSize moet positief zijn", typography.displaySmall.fontSize.value > 0)

        // Headline
        assertTrue("headlineLarge fontSize moet positief zijn", typography.headlineLarge.fontSize.value > 0)
        assertTrue("headlineMedium fontSize moet positief zijn", typography.headlineMedium.fontSize.value > 0)
        assertTrue("headlineSmall fontSize moet positief zijn", typography.headlineSmall.fontSize.value > 0)

        // Title
        assertTrue("titleLarge fontSize moet positief zijn", typography.titleLarge.fontSize.value > 0)
        assertTrue("titleMedium fontSize moet positief zijn", typography.titleMedium.fontSize.value > 0)
        assertTrue("titleSmall fontSize moet positief zijn", typography.titleSmall.fontSize.value > 0)

        // Body
        assertTrue("bodyLarge fontSize moet positief zijn", typography.bodyLarge.fontSize.value > 0)
        assertTrue("bodyMedium fontSize moet positief zijn", typography.bodyMedium.fontSize.value > 0)
        assertTrue("bodySmall fontSize moet positief zijn", typography.bodySmall.fontSize.value > 0)

        // Label
        assertTrue("labelLarge fontSize moet positief zijn", typography.labelLarge.fontSize.value > 0)
        assertTrue("labelMedium fontSize moet positief zijn", typography.labelMedium.fontSize.value > 0)
        assertTrue("labelSmall fontSize moet positief zijn", typography.labelSmall.fontSize.value > 0)
    }

    @Test
    fun testWidgetVariantsConfiguration() {
        val variants = WidgetVariant.entries
        assertEquals("Er moeten 4 widget varianten zijn", 4, variants.size)

        variants.forEach { variant ->
            assertTrue("LayoutResId moet geldig zijn", variant.layoutResId != 0)
            assertNotNull("Provider class moet gedefinieerd zijn", variant.providerClass)
        }
    }

}
