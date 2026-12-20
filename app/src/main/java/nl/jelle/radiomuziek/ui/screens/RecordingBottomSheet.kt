package nl.jelle.radiomuziek.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.recording.EpgEntry
import nl.jelle.radiomuziek.recording.RecordingMode
import nl.jelle.radiomuziek.recording.RecordingRepeat
import nl.jelle.radiomuziek.recording.RecordingRule
import nl.jelle.radiomuziek.recording.ScheduleActionType
import nl.jelle.radiomuziek.recording.ZONE_AMSTERDAM
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Bottom Sheet voor het inplannen van opnames voor een Nederlandse radiozender.
 * Biedt keuze tussen EPG-programmaopname en handmatige timer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun RecordingBottomSheet(
    station: RadioStation,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Programma, 1 = Timer

    var isLoadingEpg by remember { mutableStateOf(true) }
    var epgEntries by remember { mutableStateOf<List<EpgEntry>>(emptyList()) }

    val today = remember { LocalDate.now(ZONE_AMSTERDAM) }

    LaunchedEffect(station.id) {
        isLoadingEpg = true
        epgEntries = viewModel.getEpgSchedule(station.id, today)
        isLoadingEpg = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.recording_sheet_title, station.name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(text = stringResource(R.string.recording_tab_programme)) },
                    icon = { Icon(imageVector = Icons.Default.CalendarToday, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(text = stringResource(R.string.recording_tab_timer)) },
                    icon = { Icon(imageVector = Icons.Default.Alarm, contentDescription = null) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedTab == 0) {
                // EPG Tab
                if (isLoadingEpg) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.recording_epg_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (epgEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.recording_epg_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { selectedTab = 1 }) {
                                Text(text = stringResource(R.string.recording_tab_timer))
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                    ) {
                        items(epgEntries) { entry ->
                            EpgEntryItem(
                                entry = entry,
                                onSelect = {
                                    val rule = RecordingRule(
                                        id = UUID.randomUUID().toString(),
                                        stationId = station.id,
                                        stationName = station.name,
                                        programTitle = entry.title,
                                        mode = RecordingMode.PROGRAMME,
                                        startEpochMs = entry.startEpochMs,
                                        endEpochMs = entry.endEpochMs,
                                        repeat = RecordingRepeat.ONCE
                                    )
                                    viewModel.saveRecordingRule(rule)
                                    Toast.makeText(context, context.getString(R.string.recording_saved_toast), Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            } else {
                // Timer Tab
                TimerRecordingForm(
                    station = station,
                    onSave = { rule ->
                        viewModel.saveRecordingRule(rule)
                        Toast.makeText(context, context.getString(R.string.recording_saved_toast), Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun EpgEntryItem(
    entry: EpgEntry,
    onSelect: () -> Unit
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val startStr = remember(entry.startEpochMs) {
        timeFormatter.format(Instant.ofEpochMilli(entry.startEpochMs).atZone(ZONE_AMSTERDAM))
    }
    val endStr = remember(entry.endEpochMs) {
        timeFormatter.format(Instant.ofEpochMilli(entry.endEpochMs).atZone(ZONE_AMSTERDAM))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$startStr - $endStr",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedButton(onClick = onSelect) {
            Icon(
                imageVector = Icons.Default.FiberManualRecord,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = stringResource(R.string.recording_action_record))
        }
    }
}

@Composable
fun TimerRecordingForm(
    station: RadioStation,
    onSave: (RecordingRule) -> Unit
) {
    var selectedActionType by remember { mutableStateOf(ScheduleActionType.RECORDING) }
    var selectedDurationMinutes by remember { mutableIntStateOf(60) }
    var selectedRepeat by remember { mutableStateOf(RecordingRepeat.ONCE) }
    var startOption by remember { mutableIntStateOf(0) } // 0 = Nu starten, 1 = Over 5 min, 2 = Over 15 min
    var selectedDays by remember { mutableStateOf<Set<Int>>(emptySet()) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Keuze voor actietype (Wekker, Opname, Beide)
        Text(
            text = stringResource(R.string.schedule_action_type_label),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedActionType == ScheduleActionType.RECORDING,
                onClick = { selectedActionType = ScheduleActionType.RECORDING },
                label = { Text(stringResource(R.string.schedule_action_recording)) }
            )
            FilterChip(
                selected = selectedActionType == ScheduleActionType.ALARM,
                onClick = { selectedActionType = ScheduleActionType.ALARM },
                label = { Text(stringResource(R.string.schedule_action_alarm)) }
            )
            FilterChip(
                selected = selectedActionType == ScheduleActionType.BOTH,
                onClick = { selectedActionType = ScheduleActionType.BOTH },
                label = { Text(stringResource(R.string.schedule_action_both)) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.recording_timer_start_time),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = startOption == 0,
                onClick = { startOption = 0 },
                label = { Text(stringResource(R.string.recording_start_now)) }
            )
            FilterChip(
                selected = startOption == 1,
                onClick = { startOption = 1 },
                label = { Text(stringResource(R.string.recording_start_5m)) }
            )
            FilterChip(
                selected = startOption == 2,
                onClick = { startOption = 2 },
                label = { Text(stringResource(R.string.recording_start_15m)) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.recording_timer_duration),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(15, 30, 60, 120).forEach { mins ->
                val label = when (mins) {
                    15 -> stringResource(R.string.recording_duration_15m)
                    30 -> stringResource(R.string.recording_duration_30m)
                    60 -> stringResource(R.string.recording_duration_60m)
                    else -> stringResource(R.string.recording_duration_120m)
                }
                FilterChip(
                    selected = selectedDurationMinutes == mins,
                    onClick = { selectedDurationMinutes = mins },
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.recording_timer_repeat),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedRepeat == RecordingRepeat.ONCE,
                    onClick = { selectedRepeat = RecordingRepeat.ONCE },
                    label = { Text(stringResource(R.string.recording_repeat_once)) }
                )
                FilterChip(
                    selected = selectedRepeat == RecordingRepeat.DAILY,
                    onClick = {
                        selectedRepeat = RecordingRepeat.DAILY
                        selectedDays = setOf(1, 2, 3, 4, 5, 6, 7)
                    },
                    label = { Text(stringResource(R.string.recording_repeat_daily)) }
                )
                FilterChip(
                    selected = selectedRepeat == RecordingRepeat.WEEKDAYS,
                    onClick = {
                        selectedRepeat = RecordingRepeat.WEEKDAYS
                        selectedDays = setOf(1, 2, 3, 4, 5)
                    },
                    label = { Text(stringResource(R.string.schedule_repeat_weekdays)) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedRepeat == RecordingRepeat.WEEKENDS,
                    onClick = {
                        selectedRepeat = RecordingRepeat.WEEKENDS
                        selectedDays = setOf(6, 7)
                    },
                    label = { Text(stringResource(R.string.schedule_repeat_weekends)) }
                )
                FilterChip(
                    selected = selectedRepeat == RecordingRepeat.WEEKLY,
                    onClick = { selectedRepeat = RecordingRepeat.WEEKLY },
                    label = { Text(stringResource(R.string.recording_repeat_weekly)) }
                )
                FilterChip(
                    selected = selectedRepeat == RecordingRepeat.CUSTOM_DAYS,
                    onClick = { selectedRepeat = RecordingRepeat.CUSTOM_DAYS },
                    label = { Text(stringResource(R.string.schedule_repeat_custom_days)) }
                )
            }
        }

        if (selectedRepeat == RecordingRepeat.CUSTOM_DAYS) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val dayLabels = listOf(
                    Pair(1, stringResource(R.string.day_mon_short)),
                    Pair(2, stringResource(R.string.day_tue_short)),
                    Pair(3, stringResource(R.string.day_wed_short)),
                    Pair(4, stringResource(R.string.day_thu_short)),
                    Pair(5, stringResource(R.string.day_fri_short)),
                    Pair(6, stringResource(R.string.day_sat_short)),
                    Pair(7, stringResource(R.string.day_sun_short))
                )
                dayLabels.forEach { (dayNum, label) ->
                    val isSelected = selectedDays.contains(dayNum)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable {
                            selectedDays = if (isSelected) selectedDays - dayNum else selectedDays + dayNum
                        }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                val now = System.currentTimeMillis()
                val delayMs = when (startOption) {
                    1 -> 5 * 60_000L
                    2 -> 15 * 60_000L
                    else -> 0L
                }
                val startMs = now + delayMs
                val endMs = startMs + (selectedDurationMinutes * 60_000L)

                val rule = RecordingRule(
                    id = UUID.randomUUID().toString(),
                    stationId = station.id,
                    stationName = station.name,
                    programTitle = null,
                    mode = RecordingMode.TIMER,
                    startEpochMs = startMs,
                    endEpochMs = endMs,
                    repeat = selectedRepeat,
                    actionType = selectedActionType,
                    selectedDaysOfWeek = selectedDays.toList().sorted(),
                    enabled = true
                )
                onSave(rule)
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(text = stringResource(R.string.recording_save_button))
        }
    }
}
