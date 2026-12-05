package nl.jelle.radiomuziek.model

/**
 * Accentkleuren voor de personalisatielaag. De waarde is de primaire kleur; het
 * thema leidt de bijbehorende container- en tekstkleuren daaruit af.
 */
enum class AccentColor(val argb: Long) {
    MINT(0xFF4CE0B7),
    OCEAN(0xFF3D9BE9),
    VIOLET(0xFF8C7CF0),
    SUNSET(0xFFFF8A5B),
    ROSE(0xFFF06292),
    LIME(0xFFA7D129),
    GOLD(0xFFE0B64C),
    GRAPHITE(0xFF8A94A8);

    companion object {
        fun fromString(value: String?): AccentColor =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MINT
    }
}

/** Lettertypefamilie voor de hele app. */
enum class AppFont {
    SYSTEM,
    SANS,
    SERIF,
    MONO;

    companion object {
        fun fromString(value: String?): AppFont =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SYSTEM
    }
}

/**
 * Alles wat de gebruiker aan het uiterlijk en de indeling kan aanpassen.
 * Eén snapshot uit DataStore, zodat het thema en de navigatie dezelfde waarden
 * gebruiken en er geen losse settings door de app zwerven.
 */
data class Customization(
    val accent: AccentColor = AccentColor.MINT,
    val cornerRadiusDp: Int = 16,
    val fontScale: Float = 1f,
    val compactMode: Boolean = false,
    val animations: Boolean = true,
    val showNavLabels: Boolean = true,
    val showMiniPlayer: Boolean = true,
    val startTab: String = "HOME",
    val amoledBlack: Boolean = false,
    val font: AppFont = AppFont.SYSTEM,
    val greetingName: String = "",
    val showGreeting: Boolean = true,
    val rememberLastTab: Boolean = false,
    val hapticFeedback: Boolean = true,
    val dynamicColor: Boolean = false,
    val showHomeQuickAccess: Boolean = true,
    val showHomeLastPlayed: Boolean = true,
    val showHomeRecordings: Boolean = true,
    val showHomeYtMusic: Boolean = true,
    val sleepTimerDefaultMinutes: Int = 30,
    val confirmBeforeDelete: Boolean = true
) {
    companion object {
        const val MIN_RADIUS = 0
        const val MAX_RADIUS = 28
        const val MIN_FONT_SCALE = 0.85f
        const val MAX_FONT_SCALE = 1.30f
        const val MAX_GREETING_NAME = 24
        val START_TABS = listOf("HOME", "RADIO", "PODCASTS", "MUSIC")
        val SLEEP_TIMER_OPTIONS = listOf(15, 30, 45, 60, 90)
    }
}
