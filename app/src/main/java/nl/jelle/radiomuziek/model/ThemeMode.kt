package nl.jelle.radiomuziek.model

import androidx.annotation.StringRes
import nl.jelle.radiomuziek.R

/**
 * Ondersteunde thema-modi voor de Material Design 3 / Material You herziening (Fase F14).
 * - SYSTEM: Volgt automatisch de dag- en nachtinstelling van het Android-systeem (app-eigen M3 kleurenpalet).
 * - LIGHT: Geforceerd licht thema (app-eigen M3 kleurenpalet).
 * - DARK: Geforceerd donker thema (app-eigen M3 kleurenpalet).
 * - DYNAMIC: Volgt systeem dag/nacht met Material You dynamische wallpaper-kleuren op Android 12+ (API 31+).
 */
enum class ThemeMode(
    @StringRes val labelResId: Int,
    @StringRes val descriptionResId: Int
) {
    SYSTEM(R.string.theme_mode_system, R.string.theme_mode_system_desc),
    LIGHT(R.string.theme_mode_light, R.string.theme_mode_light_desc),
    DARK(R.string.theme_mode_dark, R.string.theme_mode_dark_desc),
    DYNAMIC(R.string.theme_mode_dynamic, R.string.theme_mode_dynamic_desc);

    companion object {
        fun fromString(value: String?): ThemeMode {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SYSTEM
        }
    }
}
