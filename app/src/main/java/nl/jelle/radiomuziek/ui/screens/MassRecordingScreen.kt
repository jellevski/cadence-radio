package nl.jelle.radiomuziek.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.model.RadioGroup
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.recording.MassRecordingManager
import nl.jelle.radiomuziek.recording.MassRecordingState
import nl.jelle.radiomuziek.recording.StationRecordingProgress
import nl.jelle.radiomuziek.recording.StationRecordingStatus
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel
import nl.jelle.radiomuziek.util.SearchUtils

/**
 * Compose UI voor Fase F4: Massa-opname.
 * Biedt een overzicht om meerdere radiozenders te selecteren, parallel op te nemen,
 * live voortgang en duur per zender te monitoren, en per zender of gezamenlijk te stoppen.
 */
@UnstableApi
@Composable
fun MassRecordingTab(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val massRecordingState by viewModel.massRecordingState.collectAsState()
    val selectedStationIds by viewModel.selectedMassRecordingStationIds.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedGroupFilter by remember { mutableStateOf<RadioGroup?>(null) }
    var showOnlyCustom by remember { mutableStateOf(false) }

    val allStations = remember { RadioCatalog.getAllStations() }
    val customStations = remember { RadioCatalog.getCustomStations() }

    // Filter stations op basis van zoekterm en geselecteerde groep
    val filteredStations = remember(searchQuery, selectedGroupFilter, showOnlyCustom, allStations) {
        allStations.filter { station ->
            val matchesGroup = when {
                showOnlyCustom -> station.isCustom
                selectedGroupFilter != null -> station.group == selectedGroupFilter && !station.isCustom
                else -> true
            }
            val matchesSearch = if (searchQuery.isBlank()) {
                true
            } else {
                SearchUtils.matches(station.name, searchQuery) ||
                        SearchUtils.matches(station.description, searchQuery) ||
                        SearchUtils.matchesAny(station.genres, searchQuery)
            }
            matchesGroup && matchesSearch
        }
    }

    // Actieve zenders die momenteel opnemen of verbinden
    val activeStationsList = massRecordingState.stations.values.filter {
        it.status == StationRecordingStatus.RECORDING || it.status == StationRecordingStatus.CONNECTING
    }.sortedBy { it.startEpochMs }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Hoofdbedieningspaneel (start/stop en live statistieken)
        MassRecordingControlCard(
            massRecordingState = massRecordingState,
            selectedCount = selectedStationIds.size,
            onStartMassRecording = { viewModel.startMassRecording() },
            onStopAll = { viewModel.stopMassRecording() }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Zoekveld
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(text = stringResource(R.string.mass_recording_search_hint)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.search_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Categorie-/landchips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedGroupFilter == null && !showOnlyCustom,
                onClick = {
                    selectedGroupFilter = null
                    showOnlyCustom = false
                },
                label = { Text(text = stringResource(R.string.mass_recording_filter_all)) },
                colors = FilterChipDefaults.filterChipColors()
            )

            for (group in RadioCatalog.GROUPS) {
                FilterChip(
                    selected = selectedGroupFilter == group && !showOnlyCustom,
                    onClick = {
                        selectedGroupFilter = group
                        showOnlyCustom = false
                    },
                    label = { Text(text = RadioCatalog.groupLabel(group)) }
                )
            }

            if (customStations.isNotEmpty()) {
                FilterChip(
                    selected = showOnlyCustom,
                    onClick = {
                        showOnlyCustom = true
                        selectedGroupFilter = null
                    },
                    label = { Text(text = stringResource(R.string.station_filter_custom, customStations.size)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Selectie-actiebalk: Alles selecteren / Deselecteren
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.mass_recording_selected_count, selectedStationIds.size),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        viewModel.selectAllMassRecordingStations(filteredStations.map { it.id })
                    },
                    contentPadding = ButtonDefaults.TextButtonContentPadding
                ) {
                    Text(
                        text = stringResource(R.string.mass_recording_select_all),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (selectedStationIds.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { viewModel.clearMassRecordingSelection() },
                        contentPadding = ButtonDefaults.TextButtonContentPadding
                    ) {
                        Text(
                            text = stringResource(R.string.mass_recording_deselect_all),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Lijst met actieve opnames en zenders
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Sectie: Actief opnemende zenders
            if (activeStationsList.isNotEmpty()) {
                item(key = "header_active") {
                    Text(
                        text = stringResource(R.string.mass_recording_active_section, activeStationsList.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                    )
                }

                items(activeStationsList, key = { "active_${it.stationId}" }) { progress ->
                    ActiveStationRecordingCard(
                        progress = progress,
                        onStopStation = { viewModel.stopMassRecordingStation(progress.stationId) }
                    )
                }

                item(key = "divider_after_active") {
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }

            // Sectie: Alle zenders
            item(key = "header_stations") {
                Text(
                    text = stringResource(R.string.mass_recording_stations_section, filteredStations.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                )
            }

            if (filteredStations.isEmpty()) {
                item(key = "empty_stations") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.mass_recording_no_stations_found, searchQuery),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredStations, key = { it.id }) { station ->
                    val isSelected = selectedStationIds.contains(station.id)
                    val progress = massRecordingState.getStation(station.id)
                    val isStationRecording = progress?.status == StationRecordingStatus.RECORDING ||
                            progress?.status == StationRecordingStatus.CONNECTING

                    StationSelectionRow(
                        station = station,
                        isSelected = isSelected,
                        progress = progress,
                        isRecording = isStationRecording,
                        onToggleSelect = { viewModel.toggleMassRecordingStation(station.id) },
                        onStartStation = { viewModel.startSingleStationRecording(station.id) },
                        onStopStation = { viewModel.stopMassRecordingStation(station.id) }
                    )
                }
            }
        }
    }
}

/**
 * Hoofdbedieningskaart met start/stop knop en overzicht van live data.
 */
@Composable
private fun MassRecordingControlCard(
    massRecordingState: MassRecordingState,
    selectedCount: Int,
    onStartMassRecording: () -> Unit,
    onStopAll: () -> Unit
) {
    val isAnyRecording = massRecordingState.activeCount > 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isAnyRecording) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mass_recording_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isAnyRecording) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = if (isAnyRecording) {
                            stringResource(R.string.mass_recording_active_count, massRecordingState.activeCount)
                        } else {
                            stringResource(R.string.mass_recording_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isAnyRecording) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        }
                    )
                }

                if (isAnyRecording) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .padding(2.dp)
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.error
                        ) {}
                    }
                }
            }

            // Statistiekenbalk tijdens opname
            if (isAnyRecording) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(
                            R.string.mass_recording_total_bytes,
                            MassRecordingManager.formatBytes(massRecordingState.totalBytes)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    val elapsedMs = if (massRecordingState.startEpochMs > 0L) {
                        System.currentTimeMillis() - massRecordingState.startEpochMs
                    } else 0L

                    Text(
                        text = stringResource(
                            R.string.mass_recording_total_duration,
                            MassRecordingManager.formatDuration(elapsedMs)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Start / Stop knop
            if (isAnyRecording) {
                Button(
                    onClick = onStopAll,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.mass_recording_stop_all_count, massRecordingState.activeCount))
                }
            } else {
                Button(
                    onClick = onStartMassRecording,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = selectedCount > 0,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedCount > 0) {
                            stringResource(R.string.mass_recording_start_count, selectedCount)
                        } else {
                            stringResource(R.string.mass_recording_start)
                        }
                    )
                }
            }
        }
    }
}

/**
 * Kaart voor een specifiek zender die momenteel actief opneemt of verbindt.
 */
@Composable
private fun ActiveStationRecordingCard(
    progress: StationRecordingProgress,
    onStopStation: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.FiberManualRecord,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = progress.stationName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.mass_recording_duration,
                            MassRecordingManager.formatDuration(progress.durationMs)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.mass_recording_bytes,
                            MassRecordingManager.formatBytes(progress.bytesRecorded)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (progress.status == StationRecordingStatus.CONNECTING) {
                    Text(
                        text = stringResource(R.string.mass_recording_status_connecting),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedButton(
                onClick = onStopStation,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                contentPadding = ButtonDefaults.ContentPadding
            ) {
                Text(text = stringResource(R.string.mass_recording_stop_station))
            }
        }
    }
}

/**
 * Rij voor een radiozender in de selectielijst met checkbox en optionele directe start/stop knop.
 */
@Composable
private fun StationSelectionRow(
    station: RadioStation,
    isSelected: Boolean,
    progress: StationRecordingProgress?,
    isRecording: Boolean,
    onToggleSelect: () -> Unit,
    onStartStation: () -> Unit,
    onStopStation: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleSelect),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isRecording) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() },
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = RadioCatalog.groupLabel(station.group),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (station.codec.isNotEmpty() || station.bitrate > 0) {
                        Text(
                            text = " • ${station.codec.ifEmpty { "Audio" }} ${if (station.bitrate > 0) "${station.bitrate} kbps" else ""}".trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }

                    if (station.isCustom) {
                        Text(
                            text = " • ${stringResource(R.string.station_custom_badge)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Statusaanduiding na eerdere opname
                if (progress != null && !isRecording) {
                    if (progress.status == StationRecordingStatus.STOPPED && progress.bytesRecorded > 0L) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${stringResource(R.string.mass_recording_status_stopped)} (${MassRecordingManager.formatBytes(progress.bytesRecorded)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else if (progress.status == StationRecordingStatus.ERROR) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = progress.errorMessage ?: stringResource(R.string.mass_recording_status_error),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Actieknop voor directe bediening van deze zender
            if (isRecording) {
                IconButton(onClick = onStopStation) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = stringResource(R.string.mass_recording_stop_station),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                IconButton(onClick = onStartStation) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.mass_recording_start_station),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
