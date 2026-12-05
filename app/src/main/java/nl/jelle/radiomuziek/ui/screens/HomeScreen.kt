package nl.jelle.radiomuziek.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarViewMonth
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.ui.theme.LocalCustomization
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.model.MediaType
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.recording.RecordedFile
import nl.jelle.radiomuziek.recording.RecordingSource
import nl.jelle.radiomuziek.recording.RecordingUtils
import nl.jelle.radiomuziek.ui.home.HomeBadges
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel
import nl.jelle.radiomuziek.util.ShareUtils
import java.util.Calendar

/**
 * Audio-gecentreerd startscherm ('Home') van de applicatie.
 * Biedt een overzichtelijke Material 3 interface met:
 * - Begroeting en snelle instellingentoegang
 * - Prominente huidige-spelerkaart voor actieve radio-weergave of hervatten
 * - Compacte snelacties voor navigatie naar alle app-secties
 * - Hoofdcontent: Favoriete radiozenders en recente opnames
 * Geen advertenties of tracking.
 */
@UnstableApi
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onNavigateToRadio: () -> Unit,
    onNavigateToRecordings: () -> Unit,
    onNavigateToMusic: () -> Unit,
    onNavigateToYtMusic: () -> Unit = {},
    onNavigateToGuide: () -> Unit,
    onNavigateToNowPlaying: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToEqualizer: () -> Unit,
    onNavigateToPodcasts: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    DefinitiveHomeScreen(
        viewModel = viewModel,
        onNavigateToRadio = onNavigateToRadio,
        onNavigateToRecordings = onNavigateToRecordings,
        onNavigateToMusic = onNavigateToMusic,
        onNavigateToYtMusic = onNavigateToYtMusic,
        onNavigateToGuide = onNavigateToGuide,
        onNavigateToNowPlaying = onNavigateToNowPlaying,
        onNavigateToSettings = onNavigateToSettings,
        onNavigateToEqualizer = onNavigateToEqualizer,
        onNavigateToPodcasts = onNavigateToPodcasts,
        modifier = modifier
    )
}

@UnstableApi
@Composable
private fun DefinitiveHomeScreen(
    viewModel: MainViewModel,
    onNavigateToRadio: () -> Unit,
    onNavigateToRecordings: () -> Unit,
    onNavigateToMusic: () -> Unit,
    onNavigateToYtMusic: () -> Unit,
    onNavigateToGuide: () -> Unit,
    onNavigateToNowPlaying: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToEqualizer: () -> Unit,
    onNavigateToPodcasts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentTitle by viewModel.currentTitle.collectAsState()
    val currentSubtitle by viewModel.currentSubtitle.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentMediaType by viewModel.currentMediaType.collectAsState()
    val lastPlayedItem by viewModel.lastPlayedItem.collectAsState()
    val favoriteStations by viewModel.favoriteStations.collectAsState()
    val recordedFiles by viewModel.recordedFiles.collectAsState()
    val newRecordingsCount by viewModel.newRecordingsCount.collectAsState()
    val stationCount = remember { RadioCatalog.getAllStations().size }
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = stringResource(HomeBadges.getGreetingResId(hour))
    val customization = LocalCustomization.current
    val greetingText = if (customization.greetingName.isNotBlank()) {
        "$greeting, ${customization.greetingName}"
    } else {
        greeting
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (customization.showGreeting) {
                    Text(greetingText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Text(stringResource(R.string.home_app_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.home_app_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onNavigateToSettings) {
                Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.nav_settings))
            }
        }

        if (customization.showHomeLastPlayed) {
        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onNavigateToNowPlaying),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isPlaying) stringResource(R.string.home_now_playing_label) else stringResource(R.string.home_last_played_label), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Icon(if (isPlaying) Icons.Default.Radio else Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(62.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Icon(when (currentMediaType) { MediaType.RADIO -> Icons.Default.Radio; MediaType.PODCAST -> Icons.Default.Podcasts; else -> Icons.Default.MusicNote }, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (isPlaying) currentTitle.ifBlank { stringResource(R.string.home_live_radio_fallback) } else lastPlayedItem?.title ?: stringResource(R.string.home_choose_something_hint), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (isPlaying) currentSubtitle.ifBlank { stringResource(R.string.home_open_player_hint) } else lastPlayedItem?.subtitle ?: stringResource(R.string.home_radio_music_podcasts_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { if (isPlaying) viewModel.togglePlayPause() else viewModel.resumeLastPlayed() }) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.play_last_played), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }

        }
        if (customization.showHomeYtMusic) {
        Card(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onNavigateToYtMusic),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F0F))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF212121)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.SmartDisplay, contentDescription = null, tint = Color(0xFFFF0000), modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_ytmusic_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(stringResource(R.string.home_ytmusic_subtitle), style = MaterialTheme.typography.bodyMedium, color = Color(0xFFAAAAAA), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = Color(0xFFAAAAAA))
            }
        }

        }
        if (customization.showHomeQuickAccess) {
        Text(stringResource(R.string.home_quick_access_header), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeFeatureTile(stringResource(R.string.nav_radio), Icons.Default.Radio, stationCount.toString(), onNavigateToRadio, Modifier.weight(1f))
            HomeFeatureTile(stringResource(R.string.nav_music), Icons.Default.LibraryMusic, stringResource(R.string.home_tile_sub_library), onNavigateToMusic, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeFeatureTile(stringResource(R.string.nav_podcasts), Icons.Default.Podcasts, stringResource(R.string.home_tile_sub_discover), onNavigateToPodcasts, Modifier.weight(1f))
            HomeFeatureTile(stringResource(R.string.nav_guide), Icons.Default.CalendarViewMonth, stringResource(R.string.home_tile_sub_today), onNavigateToGuide, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeFeatureTile(stringResource(R.string.nav_recordings), Icons.Default.FiberManualRecord, if (newRecordingsCount > 0) stringResource(R.string.home_badge_new, newRecordingsCount) else stringResource(R.string.home_tile_sub_manage), onNavigateToRecordings, Modifier.weight(1f))
            HomeFeatureTile(stringResource(R.string.equalizer_title), Icons.Default.Equalizer, stringResource(R.string.home_tile_sub_audio), onNavigateToEqualizer, Modifier.weight(1f))
        }

        }

        if (favoriteStations.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(stringResource(R.string.home_favorites_header), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.home_favorites_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onNavigateToRadio) { Text(stringResource(R.string.home_all_action)) }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                favoriteStations.take(8).forEach { station ->
                    Card(onClick = { viewModel.playRadioStation(station) }, modifier = Modifier.width(170.dp), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(station.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(station.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        Card(onClick = onNavigateToRecordings, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FiberManualRecord, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_recordings_header), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(if (recordedFiles.isEmpty()) stringResource(R.string.home_recordings_empty) else stringResource(R.string.home_recordings_count, recordedFiles.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Default.OpenInNew, contentDescription = null)
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun HomeFeatureTile(label: String, icon: ImageVector, detail: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(10.dp).size(22.dp))
            }
            Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@UnstableApi
@Composable
fun HomeCompactActionChip(
    label: String,
    icon: ImageVector,
    badgeText: String? = null,
    badgeColor: Color = MaterialTheme.colorScheme.primaryContainer,
    badgeTextColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.height(38.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (badgeText != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeTextColor,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}
