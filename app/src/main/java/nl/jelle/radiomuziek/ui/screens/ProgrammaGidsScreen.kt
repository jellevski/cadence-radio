package nl.jelle.radiomuziek.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.recording.EpgEntry
import nl.jelle.radiomuziek.recording.EpgRepository
import nl.jelle.radiomuziek.recording.EpgTimeFormatter
import nl.jelle.radiomuziek.recording.RecordingMode
import nl.jelle.radiomuziek.recording.RecordingRepeat
import nl.jelle.radiomuziek.recording.RecordingRule
import nl.jelle.radiomuziek.recording.RecordingScheduler
import nl.jelle.radiomuziek.recording.ZONE_AMSTERDAM
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel
import java.time.LocalDate
import java.util.UUID

/**
 * Mogelijke statussen voor de weergave van het programmaschema.
 */
sealed interface GuideUiState {
    object Loading : GuideUiState
    data class Success(val entries: List<EpgEntry>) : GuideUiState
    object Empty : GuideUiState
    data class Error(val message: String?) : GuideUiState
}

/**
 * Ondersteunde dagen voor de EPG programmagids.
 */
enum class GuideDay(val labelResId: Int, val dayOffset: Long) {
    TODAY(R.string.guide_today, 0L),
    TOMORROW(R.string.guide_tomorrow, 1L),
    DAY_AFTER(R.string.guide_day_after, 2L)
}

/**
 * Scherm voor de programmagids (EPG): toont het uitzendschema per zender en per dag,
 * markeert de uitzending die "Nu" loopt, biedt direct opnemen per programma aan en
 * maakt direct luisteren naar de gekozen zender mogelijk.
 */
@OptIn(ExperimentalMaterial3Api::class)
@UnstableApi
@Composable
fun ProgrammaGidsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // 1. Zenderkeuze: alleen ondersteunde zenders uit de EPG-tabel, gemapt naar RadioCatalog,
    // ontdubbeld op stationsnaam en gesorteerd op alfabetische naam.
    val supportedStations = remember {
        EpgRepository.supportedStationIds()
            .mapNotNull { RadioCatalog.findById(it) }
            .distinctBy { it.name }
            .sortedBy { it.name }
    }

    var selectedStation by remember { mutableStateOf(supportedStations.firstOrNull()) }
    var selectedDay by remember { mutableStateOf(GuideDay.TODAY) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var uiState by remember { mutableStateOf<GuideUiState>(GuideUiState.Loading) }

    // 2. Haal het schema per gekozen zender en dag op via ViewModel
    LaunchedEffect(selectedStation?.id, selectedDay, refreshTrigger) {
        val station = selectedStation ?: return@LaunchedEffect
        uiState = GuideUiState.Loading
        try {
            val targetDate = LocalDate.now(ZONE_AMSTERDAM).plusDays(selectedDay.dayOffset)
            val schedule = viewModel.getEpgSchedule(station.id, targetDate)
            uiState = if (schedule.isEmpty()) {
                GuideUiState.Empty
            } else {
                GuideUiState.Success(schedule)
            }
        } catch (e: Exception) {
            // Geen exception naar UI laten ontsnappen
            uiState = GuideUiState.Error(e.message)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Titel
            Text(
                text = stringResource(R.string.guide_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Zenderselectie (horizontale rij FilterChips)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                supportedStations.forEach { station ->
                    FilterChip(
                        selected = selectedStation?.id == station.id,
                        onClick = { selectedStation = station },
                        label = { Text(text = station.name) }
                    )
                }
            }

            // Dagselectie: Vandaag, Morgen, Overmorgen via Material 3 SegmentedButton
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                val days = GuideDay.entries
                days.forEachIndexed { index, day ->
                    SegmentedButton(
                        selected = selectedDay == day,
                        onClick = { selectedDay = day },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = days.size)
                    ) {
                        Text(text = stringResource(day.labelResId))
                    }
                }
            }

            // Geselecteerde zender headerbalk met "Luister" en "Verversen" knoppen
            selectedStation?.let { station ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (station.description.isNotEmpty()) {
                                Text(
                                    text = station.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = { viewModel.playRadioStation(station) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = stringResource(R.string.guide_listen))
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            IconButton(onClick = { refreshTrigger++ }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.guide_retry),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Inhoudsgebied afhankelijk van UI-status
            when (val state = uiState) {
                is GuideUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(48.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.guide_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    GuideFooterHint()
                }

                is GuideUiState.Empty -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.guide_empty),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            OutlinedButton(onClick = { refreshTrigger++ }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(R.string.guide_retry))
                            }
                        }
                    }
                    GuideFooterHint()
                }

                is GuideUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.guide_error),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { refreshTrigger++ }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(R.string.guide_retry))
                            }
                        }
                    }
                    GuideFooterHint()
                }

                is GuideUiState.Success -> {
                    val currentStation = selectedStation
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(
                            items = state.entries,
                            key = { "${it.title}_${it.startEpochMs}" }
                        ) { entry ->
                            val nowMs = System.currentTimeMillis()
                            val isNow = EpgTimeFormatter.isNow(entry.startEpochMs, entry.endEpochMs, nowMs)

                            GuideEntryCard(
                                entry = entry,
                                isNow = isNow,
                                onRecord = {
                                    if (currentStation != null) {
                                        val rule = RecordingRule(
                                            id = UUID.randomUUID().toString(),
                                            stationId = currentStation.id,
                                            stationName = currentStation.name,
                                            programTitle = entry.title,
                                            mode = RecordingMode.PROGRAMME,
                                            startEpochMs = entry.startEpochMs,
                                            endEpochMs = entry.endEpochMs,
                                            repeat = RecordingRepeat.ONCE
                                        )
                                        viewModel.saveRecordingRule(rule)
                                        RecordingScheduler.scheduleRule(context, rule)
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(
                                                message = "${context.getString(R.string.guide_recorded)}: ${entry.title}",
                                                duration = SnackbarDuration.Short
                                            )
                                        }
                                    }
                                }
                            )
                        }

                        item {
                            GuideFooterHint()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Kaart die een individuele EPG-uitzending toont met tijdsbereik, programmatitel,
 * "Nu"-badge indien de uitzending momenteel loopt, en knop om de opname direct te plannen.
 */
@Composable
private fun GuideEntryCard(
    entry: EpgEntry,
    isNow: Boolean,
    onRecord: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeRange = remember(entry.startEpochMs, entry.endEpochMs) {
        EpgTimeFormatter.formatRange(entry.startEpochMs, entry.endEpochMs)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isNow) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            }
        ),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isNow) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.guide_now),
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = timeRange,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isNow) FontWeight.Bold else FontWeight.Medium,
                        color = if (isNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            OutlinedButton(
                onClick = onRecord,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FiberManualRecord,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.guide_record),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

/**
 * Kleine toelichting onderaan dat alleen NPO-zenders en Radio 538/Radio 10 een schema publiceren.
 */
@Composable
private fun GuideFooterHint(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.guide_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
