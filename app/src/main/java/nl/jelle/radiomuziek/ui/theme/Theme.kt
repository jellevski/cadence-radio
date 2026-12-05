package nl.jelle.radiomuziek.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import nl.jelle.radiomuziek.model.AccentColor
import nl.jelle.radiomuziek.model.AppFont
import nl.jelle.radiomuziek.model.Customization
import nl.jelle.radiomuziek.model.ThemeMode

/**
 * Volledig Material Design 3 Light Color Scheme voor Radio en Muziek.
 */
val LightColorScheme: ColorScheme = lightColorScheme(
    primary = md_theme_light_primary,
    onPrimary = md_theme_light_onPrimary,
    primaryContainer = md_theme_light_primaryContainer,
    onPrimaryContainer = md_theme_light_onPrimaryContainer,
    inversePrimary = md_theme_light_inversePrimary,
    secondary = md_theme_light_secondary,
    onSecondary = md_theme_light_onSecondary,
    secondaryContainer = md_theme_light_secondaryContainer,
    onSecondaryContainer = md_theme_light_onSecondaryContainer,
    tertiary = md_theme_light_tertiary,
    onTertiary = md_theme_light_onTertiary,
    tertiaryContainer = md_theme_light_tertiaryContainer,
    onTertiaryContainer = md_theme_light_onTertiaryContainer,
    background = md_theme_light_background,
    onBackground = md_theme_light_onBackground,
    surface = md_theme_light_surface,
    onSurface = md_theme_light_onSurface,
    surfaceVariant = md_theme_light_surfaceVariant,
    onSurfaceVariant = md_theme_light_onSurfaceVariant,
    surfaceTint = md_theme_light_surfaceTint,
    inverseSurface = md_theme_light_inverseSurface,
    inverseOnSurface = md_theme_light_inverseOnSurface,
    outline = md_theme_light_outline,
    outlineVariant = md_theme_light_outlineVariant,
    error = md_theme_light_error,
    onError = md_theme_light_onError,
    errorContainer = md_theme_light_errorContainer,
    onErrorContainer = md_theme_light_onErrorContainer,
    scrim = md_theme_light_scrim
)

/**
 * Volledig Material Design 3 Dark Color Scheme voor Radio en Muziek.
 * Donker grafiet met cyaan/groene accenten voor een hoogwaardige audio-ervaring.
 */
val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = md_theme_dark_primary,
    onPrimary = md_theme_dark_onPrimary,
    primaryContainer = md_theme_dark_primaryContainer,
    onPrimaryContainer = md_theme_dark_onPrimaryContainer,
    inversePrimary = md_theme_dark_inversePrimary,
    secondary = md_theme_dark_secondary,
    onSecondary = md_theme_dark_onSecondary,
    secondaryContainer = md_theme_dark_secondaryContainer,
    onSecondaryContainer = md_theme_dark_onSecondaryContainer,
    tertiary = md_theme_dark_tertiary,
    onTertiary = md_theme_dark_onTertiary,
    tertiaryContainer = md_theme_dark_tertiaryContainer,
    onTertiaryContainer = md_theme_dark_onTertiaryContainer,
    background = md_theme_dark_background,
    onBackground = md_theme_dark_onBackground,
    surface = md_theme_dark_surface,
    onSurface = md_theme_dark_onSurface,
    surfaceVariant = md_theme_dark_surfaceVariant,
    onSurfaceVariant = md_theme_dark_onSurfaceVariant,
    surfaceTint = md_theme_dark_surfaceTint,
    inverseSurface = md_theme_dark_inverseSurface,
    inverseOnSurface = md_theme_dark_inverseOnSurface,
    outline = md_theme_dark_outline,
    outlineVariant = md_theme_dark_outlineVariant,
    error = md_theme_dark_error,
    onError = md_theme_dark_onError,
    errorContainer = md_theme_dark_errorContainer,
    onErrorContainer = md_theme_dark_onErrorContainer,
    scrim = md_theme_dark_scrim
)

/**
 * Hoofdthema van Radio en Muziek met volledige ondersteuning voor:
 * - Licht en Donker thema (grafiet basis met cyaan/groene accenten)
 * - Material You Dynamic Color (Android 12+, API 31+) die dag/nacht volgt
 * - Thema-keuze via [ThemeMode] (SYSTEM, LIGHT, DARK, DYNAMIC)
 * - Personalisatie via [Customization]: accentkleur, hoekradius, lettergrootte,
 *   compacte modus en animaties
 */
@Composable
fun RadioMuziekTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    customization: Customization = Customization(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemInDark = isSystemInDarkTheme()
    val isDynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemInDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.DYNAMIC -> systemInDark
    }

    // Dynamische kleuren: via de themamodus of als losse schakelaar in de
    // personalisatie (die wint, want dat is een expliciete keuze).
    val useDynamic = isDynamicAvailable &&
        (themeMode == ThemeMode.DYNAMIC || customization.dynamicColor)

    val baseScheme = when {
        useDynamic && isDynamicAvailable -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> DarkColorScheme
        else -> LightColorScheme
    }

    // Accentkleur overschrijft de primaire familie. Dynamische kleuren zijn een
    // bewuste gebruikerskeuze, dus die laten we met rust.
    val accentScheme = if (useDynamic && isDynamicAvailable) {
        baseScheme
    } else {
        baseScheme.withAccent(customization.accent, useDark)
    }
    // AMOLED: echte zwarte vlakken in het donkere thema (minder verbruik op OLED).
    val colorScheme = if (useDark && customization.amoledBlack) accentScheme.amoled() else accentScheme

    val radius = customization.cornerRadiusDp.dp
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(radius / 4),
        small = RoundedCornerShape(radius / 2),
        medium = RoundedCornerShape(radius),
        large = RoundedCornerShape(radius + 4.dp),
        extraLarge = RoundedCornerShape(radius + 12.dp)
    )

    // Lettergrootte en compacte modus via de dichtheid: zo schalen alle teksten
    // en afstanden mee zonder dat elk component apart aangepast hoeft te worden.
    val baseDensity = LocalDensity.current
    val compactFactor = if (customization.compactMode) 0.92f else 1f
    val density = Density(
        density = baseDensity.density * compactFactor,
        fontScale = baseDensity.fontScale * customization.fontScale
    )

    CompositionLocalProvider(
        LocalDensity provides density,
        LocalCustomization provides customization
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RadioMuziekTypography.withFont(customization.font),
            shapes = shapes,
            content = content
        )
    }
}

/** De actieve personalisatie, beschikbaar voor schermen die zich erop aanpassen. */
val LocalCustomization = staticCompositionLocalOf { Customization() }

/**
 * Zet de donkere vlakken op echt zwart voor AMOLED-schermen.
 */
private fun ColorScheme.amoled(): ColorScheme = copy(
    background = Color.Black,
    onBackground = Color(0xFFE8EBF0),
    surface = Color.Black,
    onSurface = Color(0xFFE8EBF0),
    surfaceVariant = Color(0xFF101010),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF070707),
    surfaceContainer = Color(0xFF0A0A0A),
    surfaceContainerHigh = Color(0xFF111111),
    surfaceContainerHighest = Color(0xFF161616)
)

/**
 * Past de gekozen lettertypefamilie toe op de hele typografieschaal.
 */
private fun Typography.withFont(font: AppFont): Typography {
    if (font == AppFont.SYSTEM) return this
    val family = when (font) {
        AppFont.SANS -> FontFamily.SansSerif
        AppFont.SERIF -> FontFamily.Serif
        AppFont.MONO -> FontFamily.Monospace
        AppFont.SYSTEM -> FontFamily.Default
    }
    return copy(
        displayLarge = displayLarge.copy(fontFamily = family),
        displayMedium = displayMedium.copy(fontFamily = family),
        displaySmall = displaySmall.copy(fontFamily = family),
        headlineLarge = headlineLarge.copy(fontFamily = family),
        headlineMedium = headlineMedium.copy(fontFamily = family),
        headlineSmall = headlineSmall.copy(fontFamily = family),
        titleLarge = titleLarge.copy(fontFamily = family),
        titleMedium = titleMedium.copy(fontFamily = family),
        titleSmall = titleSmall.copy(fontFamily = family),
        bodyLarge = bodyLarge.copy(fontFamily = family),
        bodyMedium = bodyMedium.copy(fontFamily = family),
        bodySmall = bodySmall.copy(fontFamily = family),
        labelLarge = labelLarge.copy(fontFamily = family),
        labelMedium = labelMedium.copy(fontFamily = family),
        labelSmall = labelSmall.copy(fontFamily = family)
    )
}

/**
 * Bouwt een kleurenschema met een eigen accentkleur. De tekstkleur op het accent
 * wordt op basis van de helderheid gekozen, zodat contrast altijd klopt.
 */
private fun ColorScheme.withAccent(accent: AccentColor, dark: Boolean): ColorScheme {
    val primary = Color(accent.argb)
    val onPrimary = if (primary.luminance() > 0.5f) Color(0xFF10130F) else Color.White
    val container = if (dark) {
        primary.copy(alpha = 0.24f).compositeOver(surface)
    } else {
        primary.copy(alpha = 0.18f).compositeOver(surface)
    }
    val onContainer = if (dark) Color(0xFFE8EBF0) else Color(0xFF10130F)
    return copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        inversePrimary = primary,
        surfaceTint = primary
    )
}
