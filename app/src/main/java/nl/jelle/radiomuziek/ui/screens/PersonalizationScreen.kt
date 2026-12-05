package nl.jelle.radiomuziek.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.data.PreferencesRepository
import nl.jelle.radiomuziek.model.AccentColor
import nl.jelle.radiomuziek.model.AppFont
import nl.jelle.radiomuziek.model.Customization
import kotlin.math.roundToInt

/**
 * Volledige personalisatie van uiterlijk en indeling. Elke keuze wordt direct
 * opgeslagen in DataStore; het thema leest dezelfde snapshot, dus de app past
 * zich meteen aan zonder herstart.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalizationScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { PreferencesRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val customization by repo.customizationFlow.collectAsState(initial = Customization())

    val resetMessage = stringResource(R.string.personalization_reset_done)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.personalization_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = stringResource(R.string.personalization_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // ── Accentkleur ─────────────────────────────────────────────────
            Section(title = stringResource(R.string.personalization_accent)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AccentColor.entries.forEach { accent ->
                        AccentSwatch(
                            accent = accent,
                            selected = customization.accent == accent,
                            onClick = { scope.launch { repo.setAccentColor(accent) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // ── Thema-extra's ───────────────────────────────────────────────
            Section(title = stringResource(R.string.personalization_theme_extra)) {
                ToggleRow(
                    label = stringResource(R.string.personalization_amoled),
                    description = stringResource(R.string.personalization_amoled_desc),
                    checked = customization.amoledBlack,
                    onCheckedChange = { scope.launch { repo.setAmoledBlack(it) } }
                )
                ToggleRow(
                    label = stringResource(R.string.personalization_dynamic),
                    description = stringResource(R.string.personalization_dynamic_desc),
                    checked = customization.dynamicColor,
                    onCheckedChange = { scope.launch { repo.setDynamicColor(it) } }
                )

                Text(
                    text = stringResource(R.string.personalization_font),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AppFont.SYSTEM to R.string.personalization_font_system,
                        AppFont.SANS to R.string.personalization_font_sans,
                        AppFont.SERIF to R.string.personalization_font_serif,
                        AppFont.MONO to R.string.personalization_font_mono
                    ).forEach { (font, labelRes) ->
                        FilterChip(
                            selected = customization.font == font,
                            onClick = { scope.launch { repo.setAppFont(font) } },
                            label = { Text(stringResource(labelRes)) }
                        )
                    }
                }
            }

            // ── Vorm ────────────────────────────────────────────────────────
            Section(title = stringResource(R.string.personalization_shape)) {
                Text(
                    text = stringResource(
                        R.string.personalization_corner_radius,
                        customization.cornerRadiusDp
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = customization.cornerRadiusDp.toFloat(),
                    onValueChange = { value ->
                        scope.launch { repo.setCornerRadius(value.roundToInt()) }
                    },
                    valueRange = Customization.MIN_RADIUS.toFloat()..Customization.MAX_RADIUS.toFloat(),
                    steps = Customization.MAX_RADIUS - Customization.MIN_RADIUS - 1
                )
            }

            // ── Tekst ───────────────────────────────────────────────────────
            Section(title = stringResource(R.string.personalization_text)) {
                Text(
                    text = stringResource(
                        R.string.personalization_font_scale,
                        (customization.fontScale * 100).roundToInt()
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = customization.fontScale,
                    onValueChange = { value ->
                        scope.launch { repo.setFontScale(value) }
                    },
                    valueRange = Customization.MIN_FONT_SCALE..Customization.MAX_FONT_SCALE,
                    steps = 8
                )
            }

            // ── Indeling ────────────────────────────────────────────────────
            Section(title = stringResource(R.string.personalization_layout)) {
                ToggleRow(
                    label = stringResource(R.string.personalization_compact),
                    description = stringResource(R.string.personalization_compact_desc),
                    checked = customization.compactMode,
                    onCheckedChange = { scope.launch { repo.setCompactMode(it) } }
                )
                ToggleRow(
                    label = stringResource(R.string.personalization_nav_labels),
                    description = null,
                    checked = customization.showNavLabels,
                    onCheckedChange = { scope.launch { repo.setShowNavLabels(it) } }
                )
                ToggleRow(
                    label = stringResource(R.string.personalization_mini_player),
                    description = null,
                    checked = customization.showMiniPlayer,
                    onCheckedChange = { scope.launch { repo.setShowMiniPlayer(it) } }
                )

                Text(
                    text = stringResource(R.string.personalization_start_tab),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    startTabOptions().forEach { (key, labelRes) ->
                        FilterChip(
                            selected = customization.startTab == key,
                            onClick = { scope.launch { repo.setStartTab(key) } },
                            label = { Text(stringResource(labelRes)) }
                        )
                    }
                }

                ToggleRow(
                    label = stringResource(R.string.personalization_remember_tab),
                    description = stringResource(R.string.personalization_remember_tab_desc),
                    checked = customization.rememberLastTab,
                    onCheckedChange = { scope.launch { repo.setRememberLastTab(it) } }
                )
            }

            // ── Home-scherm ─────────────────────────────────────────────────
            Section(title = stringResource(R.string.personalization_home)) {
                ToggleRow(
                    label = stringResource(R.string.personalization_home_greeting),
                    description = null,
                    checked = customization.showGreeting,
                    onCheckedChange = { scope.launch { repo.setShowGreeting(it) } }
                )
                OutlinedTextField(
                    value = customization.greetingName,
                    onValueChange = { scope.launch { repo.setGreetingName(it) } },
                    label = { Text(stringResource(R.string.personalization_home_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ToggleRow(
                    label = stringResource(R.string.personalization_home_last_played),
                    description = null,
                    checked = customization.showHomeLastPlayed,
                    onCheckedChange = { scope.launch { repo.setShowHomeLastPlayed(it) } }
                )
                ToggleRow(
                    label = stringResource(R.string.personalization_home_ytmusic),
                    description = null,
                    checked = customization.showHomeYtMusic,
                    onCheckedChange = { scope.launch { repo.setShowHomeYtMusic(it) } }
                )
                ToggleRow(
                    label = stringResource(R.string.personalization_home_quick_access),
                    description = null,
                    checked = customization.showHomeQuickAccess,
                    onCheckedChange = { scope.launch { repo.setShowHomeQuickAccess(it) } }
                )
            }

            // ── Bediening ───────────────────────────────────────────────────
            Section(title = stringResource(R.string.personalization_controls)) {
                ToggleRow(
                    label = stringResource(R.string.personalization_haptics),
                    description = stringResource(R.string.personalization_haptics_desc),
                    checked = customization.hapticFeedback,
                    onCheckedChange = { scope.launch { repo.setHapticFeedback(it) } }
                )
                ToggleRow(
                    label = stringResource(R.string.personalization_confirm_delete),
                    description = stringResource(R.string.personalization_confirm_delete_desc),
                    checked = customization.confirmBeforeDelete,
                    onCheckedChange = { scope.launch { repo.setConfirmBeforeDelete(it) } }
                )

                Text(
                    text = stringResource(R.string.personalization_sleep_timer),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Customization.SLEEP_TIMER_OPTIONS.forEach { minutes ->
                        FilterChip(
                            selected = customization.sleepTimerDefaultMinutes == minutes,
                            onClick = { scope.launch { repo.setSleepTimerDefault(minutes) } },
                            label = { Text("$minutes min") }
                        )
                    }
                }
            }

            // ── Beweging ────────────────────────────────────────────────────
            Section(title = stringResource(R.string.personalization_motion)) {
                ToggleRow(
                    label = stringResource(R.string.personalization_animations),
                    description = stringResource(R.string.personalization_animations_desc),
                    checked = customization.animations,
                    onCheckedChange = { scope.launch { repo.setUiAnimations(it) } }
                )
            }

            TextButton(
                onClick = {
                    scope.launch {
                        repo.setAccentColor(Customization().accent)
                        repo.setCornerRadius(Customization().cornerRadiusDp)
                        repo.setFontScale(Customization().fontScale)
                        repo.setCompactMode(Customization().compactMode)
                        repo.setUiAnimations(Customization().animations)
                        repo.setShowNavLabels(Customization().showNavLabels)
                        repo.setShowMiniPlayer(Customization().showMiniPlayer)
                        repo.setStartTab(Customization().startTab)
                        snackbarHostState.showSnackbar(resetMessage)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.personalization_reset))
            }
        }
    }
}

private fun startTabOptions(): List<Pair<String, Int>> = listOf(
    "HOME" to R.string.nav_home,
    "RADIO" to R.string.nav_radio,
    "PODCASTS" to R.string.nav_podcasts,
    "MUSIC" to R.string.nav_music
)

@Composable
private fun Section(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        content()
    }
}

@Composable
private fun ToggleRow(
    label: String,
    description: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AccentSwatch(
    accent: AccentColor,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = Color(accent.argb)
    Box(
        modifier = modifier
            .size(40.dp)
            .background(color, CircleShape)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = if (color.luminance() > 0.5f) Color(0xFF10130F) else Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
