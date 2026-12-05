package nl.jelle.radiomuziek.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.Dialog
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.recording.RecordingMode
import nl.jelle.radiomuziek.recording.RecordingRepeat
import nl.jelle.radiomuziek.recording.RecordingRule
import nl.jelle.radiomuziek.recording.ScheduleActionType
import nl.jelle.radiomuziek.recording.ZONE_AMSTERDAM
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/**
 * Dialoogvenster voor het aanmaken of bewerken van een wekker of geplande opname.
 * Biedt volledige configuratie van zender, actietype (wekker/opname/beide),
 * tijdstip, datum, duur, herhaling en weekdagen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleEditorDialog(
    initialRule: RecordingRule? = null,
    preselectedStation: RadioStation? = null,
    onDismiss: () -> Unit,
    onSave: (RecordingRule) -> Unit
) {
    val context = LocalContext.current
    val allStations = remember { RadioCatalog.getAllStations() }

    // Geselecteerde zender
    var selectedStation by remember {
        val st = if (initialRule != null) {
            RadioCatalog.findById(initialRule.stationId)
        } else preselectedStation
        mutableStateOf(st ?: allStations.firstOrNull())
    }
    var showStationPicker by remember { mutableStateOf(false) }

    // Actietype (Wekker, Opname, Beide)
    var selectedActionType by remember {
        mutableStateOf(initialRule?.actionType ?: ScheduleActionType.ALARM)
    }

    // Tijdstip (Uur en Minuut)
    val initialTime = remember(initialRule) {
        if (initialRule != null) {
            val zdt = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(initialRule.startEpochMs), ZONE_AMSTERDAM)
            Pair(zdt.hour, zdt.minute)
        } else {
            val now = LocalTime.now(ZONE_AMSTERDAM).plusHours(1)
            Pair(now.hour, 0)
        }
    }
    var selectedHour by remember { mutableIntStateOf(initialTime.first) }
    var selectedMinute by remember { mutableIntStateOf(initialTime.second) }

    // Herhaling
    var selectedRepeat by remember {
        mutableStateOf(initialRule?.repeat ?: RecordingRepeat.WEEKDAYS)
    }

    // Geselecteerde weekdagen (1=Maandag t/m 7=Zondag)
    var selectedDays by remember {
        val initialDays = initialRule?.selectedDaysOfWeek?.toSet() ?: when (selectedRepeat) {
            RecordingRepeat.WEEKDAYS -> setOf(1, 2, 3, 4, 5)
            RecordingRepeat.WEEKENDS -> setOf(6, 7)
            RecordingRepeat.DAILY -> setOf(1, 2, 3, 4, 5, 6, 7)
            else -> emptySet()
        }
        mutableStateOf(initialDays)
    }

    // Datum offset (0 = Vandaag, 1 = Morgen, 2 = Overmorgen, etc.)
    val initialDateOffset = remember(initialRule) {
        if (initialRule != null) {
            val ruleDate = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(initialRule.startEpochMs), ZONE_AMSTERDAM).toLocalDate()
            val today = LocalDate.now(ZONE_AMSTERDAM)
            java.time.temporal.ChronoUnit.DAYS.between(today, ruleDate).toInt().coerceAtLeast(0)
        } else 0
    }
    var dateOffsetDays by remember { mutableIntStateOf(initialDateOffset) }

    // Duur in minuten
    val initialDuration = remember(initialRule) {
        if (initialRule != null) {
            ((initialRule.endEpochMs - initialRule.startEpochMs) / 60_000L).toInt().coerceAtLeast(15)
        } else 60
    }
    var selectedDurationMinutes by remember { mutableIntStateOf(initialDuration) }

    // Optionele titel
    var customTitle by remember { mutableStateOf(initialRule?.programTitle ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = if (initialRule == null) stringResource(R.string.schedule_dialog_title_new) else stringResource(R.string.schedule_dialog_title_edit),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 1. Actietype (Wekker, Opname, Beide) via Material 3 SegmentedButton
                Text(
                    text = stringResource(R.string.schedule_action_type_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SegmentedButton(
                        selected = selectedActionType == ScheduleActionType.ALARM,
                        onClick = { selectedActionType = ScheduleActionType.ALARM },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                        icon = { Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    ) {
                        Text(stringResource(R.string.schedule_action_alarm))
                    }
                    SegmentedButton(
                        selected = selectedActionType == ScheduleActionType.RECORDING,
                        onClick = { selectedActionType = ScheduleActionType.RECORDING },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                        icon = { Icon(Icons.Default.FiberManualRecord, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error) }
                    ) {
                        Text(stringResource(R.string.schedule_action_recording))
                    }
                    SegmentedButton(
                        selected = selectedActionType == ScheduleActionType.BOTH,
                        onClick = { selectedActionType = ScheduleActionType.BOTH },
                        shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3)
                    ) {
                        Text(stringResource(R.string.schedule_action_both))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Radiozender keuze
                Text(
                    text = stringResource(R.string.schedule_station_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showStationPicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.Radio,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = selectedStation?.name ?: stringResource(R.string.schedule_station_select),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Tijdstip selector (HH:mm)
                Text(
                    text = stringResource(R.string.schedule_time_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Uur kiezer
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = { selectedHour = (selectedHour + 1) % 24 }) {
                            Icon(Icons.Default.Add, contentDescription = "+1 uur")
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = String.format("%02d", selectedHour),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        IconButton(onClick = { selectedHour = (selectedHour + 23) % 24 }) {
                            Icon(Icons.Default.Remove, contentDescription = "-1 uur")
                        }
                    }

                    Text(
                        text = ":",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    // Minuut kiezer (stappen van 5)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = { selectedMinute = (selectedMinute + 5) % 60 }) {
                            Icon(Icons.Default.Add, contentDescription = "+5 min")
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = String.format("%02d", selectedMinute),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        IconButton(onClick = { selectedMinute = (selectedMinute + 55) % 60 }) {
                            Icon(Icons.Default.Remove, contentDescription = "-5 min")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 4. Herhaling
                Text(
                    text = stringResource(R.string.recording_timer_repeat),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedRepeat == RecordingRepeat.WEEKDAYS,
                            onClick = {
                                selectedRepeat = RecordingRepeat.WEEKDAYS
                                selectedDays = setOf(1, 2, 3, 4, 5)
                            },
                            label = { Text(stringResource(R.string.schedule_repeat_weekdays)) }
                        )
                        FilterChip(
                            selected = selectedRepeat == RecordingRepeat.DAILY,
                            onClick = {
                                selectedRepeat = RecordingRepeat.DAILY
                                selectedDays = setOf(1, 2, 3, 4, 5, 6, 7)
                            },
                            label = { Text(stringResource(R.string.recording_repeat_daily)) }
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
                            selected = selectedRepeat == RecordingRepeat.ONCE,
                            onClick = { selectedRepeat = RecordingRepeat.ONCE },
                            label = { Text(stringResource(R.string.recording_repeat_once)) }
                        )
                        FilterChip(
                            selected = selectedRepeat == RecordingRepeat.CUSTOM_DAYS,
                            onClick = { selectedRepeat = RecordingRepeat.CUSTOM_DAYS },
                            label = { Text(stringResource(R.string.schedule_repeat_custom_days)) }
                        )
                    }
                }

                // Weekdagen keuzeknoppen (Ma t/m Zo)
                if (selectedRepeat == RecordingRepeat.CUSTOM_DAYS || selectedRepeat == RecordingRepeat.WEEKDAYS || selectedRepeat == RecordingRepeat.WEEKENDS || selectedRepeat == RecordingRepeat.DAILY) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.schedule_days_header),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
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
                                modifier = Modifier
                                    .clickable {
                                        selectedRepeat = RecordingRepeat.CUSTOM_DAYS
                                        selectedDays = if (isSelected) {
                                            if (selectedDays.size > 1) selectedDays - dayNum else selectedDays
                                        } else {
                                            selectedDays + dayNum
                                        }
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

                // Datumkeuze voor eenmalig schema
                if (selectedRepeat == RecordingRepeat.ONCE) {
                    val today = remember { LocalDate.now(ZONE_AMSTERDAM) }
                    val selectedTargetDate = remember(dateOffsetDays) { today.plusDays(dateOffsetDays.toLong()) }
                    val customDateFormatter = remember { DateTimeFormatter.ofPattern("EEE d MMM", Locale("nl", "NL")) }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.schedule_date_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = dateOffsetDays == 0,
                            onClick = { dateOffsetDays = 0 },
                            label = { Text(stringResource(R.string.schedule_date_today)) }
                        )
                        FilterChip(
                            selected = dateOffsetDays == 1,
                            onClick = { dateOffsetDays = 1 },
                            label = { Text(stringResource(R.string.schedule_date_tomorrow)) }
                        )
                        FilterChip(
                            selected = dateOffsetDays == 2,
                            onClick = { dateOffsetDays = 2 },
                            label = { Text(stringResource(R.string.schedule_date_day_after_tomorrow)) }
                        )
                        if (dateOffsetDays > 2) {
                            FilterChip(
                                selected = true,
                                onClick = {
                                    val datePickerDialog = android.app.DatePickerDialog(
                                        context,
                                        { _, year, month, dayOfMonth ->
                                            val chosenDate = LocalDate.of(year, month + 1, dayOfMonth)
                                            val diff = java.time.temporal.ChronoUnit.DAYS.between(today, chosenDate).toInt().coerceAtLeast(0)
                                            dateOffsetDays = diff
                                        },
                                        selectedTargetDate.year,
                                        selectedTargetDate.monthValue - 1,
                                        selectedTargetDate.dayOfMonth
                                    )
                                    datePickerDialog.datePicker.minDate = System.currentTimeMillis() - 1000L
                                    datePickerDialog.show()
                                },
                                label = { Text(stringResource(R.string.schedule_date_custom_chip, customDateFormatter.format(selectedTargetDate))) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val datePickerDialog = android.app.DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    val chosenDate = LocalDate.of(year, month + 1, dayOfMonth)
                                    val diff = java.time.temporal.ChronoUnit.DAYS.between(today, chosenDate).toInt().coerceAtLeast(0)
                                    dateOffsetDays = diff
                                },
                                selectedTargetDate.year,
                                selectedTargetDate.monthValue - 1,
                                selectedTargetDate.dayOfMonth
                            )
                            datePickerDialog.datePicker.minDate = System.currentTimeMillis() - 1000L
                            datePickerDialog.show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.schedule_date_pick))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 5. Duur
                Text(
                    text = stringResource(R.string.schedule_duration_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                val durationOptions = remember(initialDuration) {
                    val defaultList = listOf(15, 30, 45, 60, 90, 120, 180)
                    if (defaultList.contains(initialDuration)) defaultList else (defaultList + initialDuration).sorted()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    durationOptions.take(4).forEach { mins ->
                        FilterChip(
                            selected = selectedDurationMinutes == mins,
                            onClick = { selectedDurationMinutes = mins },
                            label = { Text(stringResource(R.string.schedule_duration_mins, mins)) }
                        )
                    }
                }
                if (durationOptions.size > 4) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        durationOptions.drop(4).forEach { mins ->
                            FilterChip(
                                selected = selectedDurationMinutes == mins,
                                onClick = { selectedDurationMinutes = mins },
                                label = { Text(stringResource(R.string.schedule_duration_mins, mins)) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 6. Omschrijving / Titel (optioneel)
                Text(
                    text = stringResource(R.string.schedule_title_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    placeholder = { Text(stringResource(R.string.schedule_title_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Actieknoppen (Annuleren en Opslaan)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(text = stringResource(R.string.schedule_cancel_button))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val station = selectedStation ?: return@Button
                            val targetDate = LocalDate.now(ZONE_AMSTERDAM).plusDays(dateOffsetDays.toLong())
                            val targetTime = LocalTime.of(selectedHour, selectedMinute)
                            var startZdt = targetDate.atTime(targetTime).atZone(ZONE_AMSTERDAM)

                            // Als de gekozen tijd vandaag al verstreken is en herhaling is ONCE en offset is 0, schuif door naar morgen
                            val nowEpoch = System.currentTimeMillis()
                            if (selectedRepeat == RecordingRepeat.ONCE && dateOffsetDays == 0 && startZdt.toInstant().toEpochMilli() <= nowEpoch) {
                                startZdt = targetDate.plusDays(1).atTime(targetTime).atZone(ZONE_AMSTERDAM)
                            }

                            val startEpochMs = startZdt.toInstant().toEpochMilli()
                            val endEpochMs = startEpochMs + (selectedDurationMinutes * 60_000L)

                            val finalTitle = customTitle.trim().ifEmpty {
                                if (selectedActionType == ScheduleActionType.ALARM) {
                                    context.getString(R.string.schedule_default_alarm_title, station.name)
                                } else {
                                    null
                                }
                            }

                            val rule = RecordingRule(
                                id = initialRule?.id ?: UUID.randomUUID().toString(),
                                stationId = station.id,
                                stationName = station.name,
                                programTitle = finalTitle,
                                mode = RecordingMode.TIMER,
                                startEpochMs = startEpochMs,
                                endEpochMs = endEpochMs,
                                repeat = selectedRepeat,
                                executed = false,
                                actionType = selectedActionType,
                                selectedDaysOfWeek = selectedDays.toList().sorted(),
                                enabled = true
                            )
                            onSave(rule)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = stringResource(R.string.schedule_save_button))
                    }
                }
            }
        }
    }

    // Zender selectiedialoog
    if (showStationPicker) {
        StationPickerDialog(
            stations = allStations,
            selectedStationId = selectedStation?.id,
            onSelect = {
                selectedStation = it
                showStationPicker = false
            },
            onDismiss = { showStationPicker = false }
        )
    }
}

/**
 * Zender selectiedialoog met zoekfilter.
 */
@Composable
fun StationPickerDialog(
    stations: List<RadioStation>,
    selectedStationId: String?,
    onSelect: (RadioStation) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredStations = remember(searchQuery, stations) {
        if (searchQuery.isBlank()) {
            stations
        } else {
            val q = searchQuery.lowercase()
            stations.filter {
                it.name.lowercase().contains(q) ||
                it.genre.lowercase().contains(q) ||
                it.description.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.schedule_station_label),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.radio_search_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp)
                ) {
                    items(filteredStations, key = { it.id }) { station ->
                        val isSelected = station.id == selectedStationId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(station) }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = station.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = station.genre,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.schedule_cancel_button))
            }
        }
    )
}
