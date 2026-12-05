package nl.jelle.radiomuziek.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.ui.theme.LocalCustomization
import nl.jelle.radiomuziek.alarm.AlarmRingHelper
import nl.jelle.radiomuziek.recording.MassRecordingManager
import nl.jelle.radiomuziek.recording.RecordedFile
import nl.jelle.radiomuziek.recording.RecordingRepeat
import nl.jelle.radiomuziek.recording.RecordingRule
import nl.jelle.radiomuziek.recording.RecordingScheduler
import nl.jelle.radiomuziek.recording.RecordingSortOrder
import nl.jelle.radiomuziek.recording.RecordingSource
import nl.jelle.radiomuziek.recording.RecordingSourceFilter
import nl.jelle.radiomuziek.recording.RecordingUtils
import nl.jelle.radiomuziek.recording.ScheduleActionType
import nl.jelle.radiomuziek.recording.ZONE_AMSTERDAM
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel
import nl.jelle.radiomuziek.util.ShareUtils
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Hoofdscherm voor de tab "Opnames", bestaande uit vier secties:
 * "Planning & Wekkers" (met beheer/aanmaken/wekker), "Massa-opname", "Wishlist" en "Opgenomen".
 */
@UnstableApi
@Composable
fun RecordingsScreen(
    viewModel: MainViewModel,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab) } // 0 = Planning & Wekkers, 1 = Massa-opname, 2 = Wishlist, 3 = Opgenomen

    LaunchedEffect(initialTab) {
        selectedTab = initialTab
    }

    val recordingRules by viewModel.recordingRules.collectAsState()

    var showScheduleEditor by remember { mutableStateOf(false) }
    var ruleToEdit by remember { mutableStateOf<RecordingRule?>(null) }
    var scheduleFilter by remember { mutableIntStateOf(0) } // 0 = Alles, 1 = Wekkers, 2 = Opnames

    val visibleRules = recordingRules.filter { rule ->
        !rule.executed
    }.filter { rule ->
        when (scheduleFilter) {
            1 -> rule.actionType == ScheduleActionType.ALARM || rule.actionType == ScheduleActionType.BOTH
            2 -> rule.actionType == ScheduleActionType.RECORDING || rule.actionType == ScheduleActionType.BOTH
            else -> true
        }
    }
    val recordedFiles by viewModel.recordedFiles.collectAsState()
    val filteredRecordedFiles by viewModel.filteredRecordedFiles.collectAsState()
    val recordingSearchQuery by viewModel.recordingSearchQuery.collectAsState()
    val recordingSortOrder by viewModel.recordingSortOrder.collectAsState()
    val recordingSourceFilter by viewModel.recordingSourceFilter.collectAsState()
    val activeRecording by viewModel.activeRecordingState.collectAsState()
    val massRecordingState by viewModel.massRecordingState.collectAsState()
    val wishlistRecordingState by viewModel.wishlistRecordingState.collectAsState()

    var ruleToDelete by remember { mutableStateOf<RecordingRule?>(null) }
    var fileToDelete by remember { mutableStateOf<RecordedFile?>(null) }
    val confirmBeforeDelete = LocalCustomization.current.confirmBeforeDelete
    var fileToRename by remember { mutableStateOf<RecordedFile?>(null) }
    var renameText by remember { mutableStateOf("") }
    var showSortMenu by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val canScheduleExact = remember { RecordingScheduler.canScheduleExactAlarms(context) }

    LaunchedEffect(Unit) {
        viewModel.loadRecordedFiles()
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 8.dp
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(text = stringResource(R.string.recordings_tab_planner)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = stringResource(R.string.recordings_tab_mass))
                        if (massRecordingState.activeCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.error
                            ) {
                                Text(
                                    text = "${massRecordingState.activeCount}",
                                    color = MaterialTheme.colorScheme.onError,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = stringResource(R.string.recordings_tab_wishlist))
                        if (wishlistRecordingState.isRecording) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(8.dp)
                            ) {}
                        }
                    }
                }
            )
            Tab(
                selected = selectedTab == 3,
                onClick = {
                    selectedTab = 3
                    viewModel.loadRecordedFiles()
                },
                text = { Text(text = stringResource(R.string.recordings_tab_recorded)) }
            )
        }

        // Notificatiebanner wanneer massa-opname op de achtergrond loopt terwijl tab 0, 2 of 3 actief is
        if (selectedTab != 1 && massRecordingState.activeCount > 0) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedTab = 1 }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FiberManualRecord,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val elapsedMs = if (massRecordingState.startEpochMs > 0L) {
                            System.currentTimeMillis() - massRecordingState.startEpochMs
                        } else 0L
                        Text(
                            text = stringResource(
                                R.string.mass_recording_active_banner,
                                massRecordingState.activeCount,
                                MassRecordingManager.formatDuration(elapsedMs)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = stringResource(R.string.mass_recording_view_tab),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Notificatiebanner wanneer wishlist auto-opname op de achtergrond loopt terwijl tab 0, 1 of 3 actief is
        if (selectedTab != 2 && wishlistRecordingState.isRecording) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedTab = 2 }
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.FiberManualRecord,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.wishlist_badge)}: ${wishlistRecordingState.artist} - ${wishlistRecordingState.title} (${wishlistRecordingState.stationName})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.mass_recording_view_tab),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                // Sectie: Geplande opnames
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                // Waarschuwing indien exacte wekkers niet zijn toegestaan
                if (!canScheduleExact) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.recordings_exact_alarm_warning),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(
                                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                        context.startActivity(intent)
                                    }
                                ) {
                                    Text(text = stringResource(R.string.recordings_grant_exact_alarm))
                                }
                            }
                        }
                    }
                }

                // Actieve opnamestatus (indien bezig)
                if (activeRecording.isRecording) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FiberManualRecord,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.recordings_status_recording),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "${activeRecording.stationName} - ${activeRecording.programTitle ?: stringResource(R.string.recording_mode_timer)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Button(
                                onClick = { viewModel.stopActiveRecording() },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(text = stringResource(R.string.recordings_stop_recording))
                            }
                        }
                    }
                }

                // Bovenbalk: Filterchips en "Nieuwe planning / wekker" toevoegen
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        FilterChip(
                            selected = scheduleFilter == 0,
                            onClick = { scheduleFilter = 0 },
                            label = { Text(stringResource(R.string.schedule_filter_all, recordingRules.count { !it.executed })) }
                        )
                        FilterChip(
                            selected = scheduleFilter == 1,
                            onClick = { scheduleFilter = 1 },
                            label = {
                                Text(
                                    stringResource(
                                        R.string.schedule_filter_alarms,
                                        recordingRules.count { !it.executed && (it.actionType == ScheduleActionType.ALARM || it.actionType == ScheduleActionType.BOTH) }
                                    )
                                )
                            }
                        )
                        FilterChip(
                            selected = scheduleFilter == 2,
                            onClick = { scheduleFilter = 2 },
                            label = {
                                Text(
                                    stringResource(
                                        R.string.schedule_filter_recordings,
                                        recordingRules.count { !it.executed && (it.actionType == ScheduleActionType.RECORDING || it.actionType == ScheduleActionType.BOTH) }
                                    )
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            ruleToEdit = null
                            showScheduleEditor = true
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.schedule_add_button))
                    }
                }

                if (visibleRules.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Alarm,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.schedule_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.schedule_empty_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    ruleToEdit = null
                                    showScheduleEditor = true
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.schedule_add_button))
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(visibleRules, key = { it.id }) { rule ->
                            RecordingRuleItem(
                                rule = rule,
                                isCurrentlyRecording = activeRecording.isRecording && activeRecording.ruleId == rule.id,
                                onToggleEnabled = { isEnabled ->
                                    viewModel.toggleRecordingRule(rule.id, isEnabled)
                                },
                                onTestAlarm = {
                                    AlarmRingHelper.startAlarmRing(
                                        context = context,
                                        ruleId = rule.id,
                                        stationId = rule.stationId,
                                        stationName = rule.stationName,
                                        programTitle = rule.programTitle
                                    )
                                },
                                onClick = {
                                    ruleToEdit = rule
                                    showScheduleEditor = true
                                },
                                onDeleteClick = {
                                    ruleToDelete = rule
                                    showDeleteConfirmDialog = true
                                }
                            )
                        }
                    }
                }
                }
            }
            1 -> {
                // Sectie: Massa-opname (Fase F4)
                MassRecordingTab(viewModel = viewModel)
            }
            2 -> {
                // Sectie: Wishlist auto-opname (Fase F5)
                WishlistTab(viewModel = viewModel)
            }
            3 -> {
                // Sectie: Opgenomen bestanden (Fase F11: Volledig opnamebeheer)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Zoekbalk
                    OutlinedTextField(
                        value = recordingSearchQuery,
                        onValueChange = { viewModel.setRecordingSearchQuery(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        placeholder = { Text(text = stringResource(R.string.recordings_search_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (recordingSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setRecordingSearchQuery("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = stringResource(R.string.recordings_search_clear),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Filterchips op basis van herkomst / bron (Alles, Radio, Wishlist, Extern)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = recordingSourceFilter == RecordingSourceFilter.ALL,
                            onClick = { viewModel.setRecordingSourceFilter(RecordingSourceFilter.ALL) },
                            label = { Text(stringResource(R.string.recordings_filter_all, recordedFiles.size)) }
                        )
                        FilterChip(
                            selected = recordingSourceFilter == RecordingSourceFilter.RADIO,
                            onClick = { viewModel.setRecordingSourceFilter(RecordingSourceFilter.RADIO) },
                            label = {
                                Text(
                                    stringResource(
                                        R.string.recordings_filter_radio,
                                        recordedFiles.count { it.source == RecordingSource.RADIO }
                                    )
                                )
                            }
                        )
                        FilterChip(
                            selected = recordingSourceFilter == RecordingSourceFilter.WISHLIST,
                            onClick = { viewModel.setRecordingSourceFilter(RecordingSourceFilter.WISHLIST) },
                            label = {
                                Text(
                                    stringResource(
                                        R.string.recordings_filter_wishlist,
                                        recordedFiles.count { it.source == RecordingSource.WISHLIST }
                                    )
                                )
                            }
                        )
                        FilterChip(
                            selected = recordingSourceFilter == RecordingSourceFilter.EXTERNAL,
                            onClick = { viewModel.setRecordingSourceFilter(RecordingSourceFilter.EXTERNAL) },
                            label = {
                                Text(
                                    stringResource(
                                        R.string.recordings_filter_external,
                                        recordedFiles.count { it.source == RecordingSource.EXTERNAL }
                                    )
                                )
                            }
                        )
                    }

                    // Sorteeropties & Verversbalk
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            val sortLabel = when (recordingSortOrder) {
                                RecordingSortOrder.DATE_DESC -> stringResource(R.string.recordings_sort_date_desc)
                                RecordingSortOrder.DATE_ASC -> stringResource(R.string.recordings_sort_date_asc)
                                RecordingSortOrder.TITLE_ASC -> stringResource(R.string.recordings_sort_title_asc)
                                RecordingSortOrder.TITLE_DESC -> stringResource(R.string.recordings_sort_title_desc)
                                RecordingSortOrder.SIZE_DESC -> stringResource(R.string.recordings_sort_size_desc)
                                RecordingSortOrder.DURATION_DESC -> stringResource(R.string.recordings_sort_duration_desc)
                            }

                            OutlinedButton(
                                onClick = { showSortMenu = true },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sort,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${stringResource(R.string.recordings_sort_label)}: $sortLabel",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.recordings_sort_date_desc)) },
                                    onClick = {
                                        viewModel.setRecordingSortOrder(RecordingSortOrder.DATE_DESC)
                                        showSortMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.recordings_sort_date_asc)) },
                                    onClick = {
                                        viewModel.setRecordingSortOrder(RecordingSortOrder.DATE_ASC)
                                        showSortMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.recordings_sort_title_asc)) },
                                    onClick = {
                                        viewModel.setRecordingSortOrder(RecordingSortOrder.TITLE_ASC)
                                        showSortMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.recordings_sort_title_desc)) },
                                    onClick = {
                                        viewModel.setRecordingSortOrder(RecordingSortOrder.TITLE_DESC)
                                        showSortMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.recordings_sort_size_desc)) },
                                    onClick = {
                                        viewModel.setRecordingSortOrder(RecordingSortOrder.SIZE_DESC)
                                        showSortMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.recordings_sort_duration_desc)) },
                                    onClick = {
                                        viewModel.setRecordingSortOrder(RecordingSortOrder.DURATION_DESC)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (filteredRecordedFiles.size == 1) {
                                    stringResource(R.string.recordings_total_count_single)
                                } else {
                                    stringResource(R.string.recordings_total_count, filteredRecordedFiles.size)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            IconButton(
                                onClick = { viewModel.loadRecordedFiles() },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.recordings_rescan),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (recordedFiles.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.AudioFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.recordings_empty_recorded),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { viewModel.loadRecordedFiles() },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.recordings_rescan))
                                }
                            }
                        }
                    } else if (filteredRecordedFiles.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(64.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = if (recordingSearchQuery.isNotBlank()) {
                                        stringResource(R.string.recordings_empty_search, recordingSearchQuery)
                                    } else {
                                        stringResource(R.string.recordings_empty_filter)
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = {
                                        viewModel.setRecordingSearchQuery("")
                                        viewModel.setRecordingSourceFilter(RecordingSourceFilter.ALL)
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(stringResource(R.string.recordings_search_clear))
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredRecordedFiles, key = { it.id }) { file ->
                                RecordedFileItem(
                                    file = file,
                                    onPlayClick = { viewModel.playRecordedFile(file) },
                                    onRenameClick = {
                                        fileToRename = file
                                        renameText = file.displayTitle
                                    },
                                    onShareClick = {
                                        ShareUtils.shareRecordedFile(context, file)
                                    },
                                    onDeleteClick = {
                                        if (confirmBeforeDelete) {
                                            fileToDelete = file
                                        } else {
                                            viewModel.deleteRecordedFile(file)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Bevestigingsdialoog voor het verwijderen van een opnameregel
    if (showDeleteConfirmDialog && ruleToDelete != null) {
        val isRunning = activeRecording.isRecording && activeRecording.ruleId == ruleToDelete?.id
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(text = stringResource(R.string.recordings_delete_rule_title)) },
            text = {
                Text(
                    text = if (isRunning) {
                        stringResource(R.string.recordings_delete_active_recording_message)
                    } else {
                        stringResource(R.string.recordings_delete_rule_message)
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        ruleToDelete?.id?.let { viewModel.deleteRecordingRule(it) }
                        showDeleteConfirmDialog = false
                        ruleToDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.recordings_delete_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(text = stringResource(R.string.recordings_delete_cancel))
                }
            }
        )
    }

    // Hernoem-dialoog voor een opgenomen bestand (Fase F11)
    fileToRename?.let { file ->
        AlertDialog(
            onDismissRequest = { fileToRename = null },
            title = { Text(text = stringResource(R.string.recordings_rename_title)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        label = { Text(stringResource(R.string.recordings_rename_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val currentFile = fileToRename
                        if (currentFile != null && renameText.isNotBlank()) {
                            viewModel.renameRecordedFile(currentFile, renameText)
                        }
                        fileToRename = null
                    },
                    enabled = renameText.isNotBlank()
                ) {
                    Text(text = stringResource(R.string.recordings_rename_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToRename = null }) {
                    Text(text = stringResource(R.string.recordings_rename_cancel))
                }
            }
        )
    }

    // Bevestigingsdialoog voor het verwijderen van een opgenomen bestand
    fileToDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            title = { Text(text = stringResource(R.string.recordings_delete_title)) },
            text = { Text(text = stringResource(R.string.recordings_delete_message, file.displayTitle)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteRecordedFile(file)
                        fileToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(text = stringResource(R.string.recordings_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToDelete = null }) {
                    Text(text = stringResource(R.string.recordings_delete_cancel))
                }
            }
        )
    }

    // Dialoog voor het toevoegen of bewerken van een wekker / opnameplanning (Fase F8)
    if (showScheduleEditor) {
        ScheduleEditorDialog(
            initialRule = ruleToEdit,
            onDismiss = { showScheduleEditor = false },
            onSave = { rule ->
                viewModel.saveRecordingRule(rule)
                showScheduleEditor = false
            }
        )
    }
}

@Composable
fun RecordingRuleItem(
    rule: RecordingRule,
    isCurrentlyRecording: Boolean,
    onToggleEnabled: (Boolean) -> Unit = {},
    onTestAlarm: () -> Unit = {},
    onClick: () -> Unit = {},
    onDeleteClick: () -> Unit
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("EEEE d MMMM HH:mm", Locale("nl", "NL")) }
    val timeOnlyFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    val nextExecution = remember(rule) {
        RecordingScheduler.calculateNextExecution(rule, System.currentTimeMillis())
    }

    val disabledStr = stringResource(R.string.schedule_switch_disabled)
    val expiredStr = stringResource(R.string.schedule_expired)

    val dateFormatted = remember(nextExecution, rule.enabled, disabledStr, expiredStr) {
        if (!rule.enabled) {
            disabledStr
        } else if (nextExecution != null) {
            val zdt = Instant.ofEpochMilli(nextExecution.first).atZone(ZONE_AMSTERDAM)
            timeFormatter.format(zdt)
        } else {
            expiredStr
        }
    }

    val repeatLabel = when (rule.repeat) {
        RecordingRepeat.ONCE -> stringResource(R.string.recording_repeat_once)
        RecordingRepeat.DAILY -> stringResource(R.string.recording_repeat_daily)
        RecordingRepeat.WEEKDAYS -> stringResource(R.string.schedule_repeat_weekdays)
        RecordingRepeat.WEEKENDS -> stringResource(R.string.schedule_repeat_weekends)
        RecordingRepeat.WEEKLY -> stringResource(R.string.recording_repeat_weekly)
        RecordingRepeat.CUSTOM_DAYS -> {
            val dayNames = mapOf(1 to "Ma", 2 to "Di", 3 to "Wo", 4 to "Do", 5 to "Vr", 6 to "Za", 7 to "Zo")
            val daysStr = rule.selectedDaysOfWeek.sorted().mapNotNull { dayNames[it] }.joinToString(", ")
            if (daysStr.isNotBlank()) daysStr else stringResource(R.string.schedule_repeat_custom_days)
        }
    }

    val actionBadgeText = when (rule.actionType) {
        ScheduleActionType.ALARM -> stringResource(R.string.schedule_action_alarm)
        ScheduleActionType.RECORDING -> stringResource(R.string.schedule_action_recording)
        ScheduleActionType.BOTH -> stringResource(R.string.schedule_action_both)
    }

    val durationMins = ((rule.endEpochMs - rule.startEpochMs) / 60_000L).coerceAtLeast(1L)
    val startZdt = remember(rule.startEpochMs) {
        Instant.ofEpochMilli(rule.startEpochMs).atZone(ZONE_AMSTERDAM)
    }
    val startTimeStr = timeOnlyFormatter.format(startZdt)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentlyRecording) {
                MaterialTheme.colorScheme.primaryContainer
            } else if (!rule.enabled) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Badge voor actietype (Wekker, Opname, Beide)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when (rule.actionType) {
                            ScheduleActionType.ALARM -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            ScheduleActionType.RECORDING -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                            ScheduleActionType.BOTH -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (rule.actionType) {
                                    ScheduleActionType.ALARM -> Icons.Default.Alarm
                                    ScheduleActionType.RECORDING -> Icons.Default.FiberManualRecord
                                    ScheduleActionType.BOTH -> Icons.Default.NotificationsActive
                                },
                                contentDescription = null,
                                tint = when (rule.actionType) {
                                    ScheduleActionType.ALARM -> MaterialTheme.colorScheme.primary
                                    ScheduleActionType.RECORDING -> MaterialTheme.colorScheme.error
                                    ScheduleActionType.BOTH -> MaterialTheme.colorScheme.tertiary
                                },
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = actionBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when (rule.actionType) {
                                    ScheduleActionType.ALARM -> MaterialTheme.colorScheme.primary
                                    ScheduleActionType.RECORDING -> MaterialTheme.colorScheme.error
                                    ScheduleActionType.BOTH -> MaterialTheme.colorScheme.tertiary
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "$startTimeStr ($repeatLabel)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = rule.stationName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (rule.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!rule.programTitle.isNullOrBlank()) {
                    Text(
                        text = rule.programTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (rule.enabled) {
                            stringResource(R.string.schedule_next_execution_details, dateFormatted, durationMins)
                        } else {
                            stringResource(R.string.schedule_switch_disabled)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (rule.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Test wekker knop (indien wekker actief)
                if (rule.actionType == ScheduleActionType.ALARM || rule.actionType == ScheduleActionType.BOTH) {
                    IconButton(
                        onClick = onTestAlarm,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.schedule_test_alarm),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Aan/Uit schakelaar
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.recordings_delete_confirm),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RecordedFileItem(
    file: RecordedFile,
    onPlayClick: () -> Unit,
    onRenameClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null
) {
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm", Locale.US) }
    val formattedDate = remember(file.dateEpochMs) {
        val zdt = Instant.ofEpochMilli(file.dateEpochMs).atZone(ZONE_AMSTERDAM)
        dateFormatter.format(zdt)
    }

    val sizeMb = remember(file.sizeBytes) {
        val mb = file.sizeBytes.toDouble() / (1024 * 1024)
        String.format(Locale.US, "%.1f MB", mb)
    }

    val durationStr = remember(file.durationMs) {
        RecordingUtils.formatDuration(file.durationMs)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlayClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape),
                color = when (file.source) {
                    RecordingSource.WISHLIST -> MaterialTheme.colorScheme.primaryContainer
                    RecordingSource.EXTERNAL -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.secondaryContainer
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (file.source) {
                            RecordingSource.WISHLIST -> Icons.Default.MusicNote
                            RecordingSource.EXTERNAL -> Icons.Default.Mic
                            else -> Icons.Default.Radio
                        },
                        contentDescription = null,
                        tint = when (file.source) {
                            RecordingSource.WISHLIST -> MaterialTheme.colorScheme.onPrimaryContainer
                            RecordingSource.EXTERNAL -> MaterialTheme.colorScheme.onTertiaryContainer
                            else -> MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = file.displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (file.isWishlist) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.wishlist_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (file.source == RecordingSource.EXTERNAL) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.recordings_badge_external),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                val detailsText = buildString {
                    append(file.stationName)
                    append(" • ")
                    append(formattedDate)
                    append(" • ")
                    append(sizeMb)
                    if (durationStr.isNotEmpty()) {
                        append(" • ")
                        append(durationStr)
                    }
                }

                Text(
                    text = detailsText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onPlayClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.recordings_play),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onRenameClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.recordings_rename),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onShareClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = stringResource(R.string.recordings_share),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (onDeleteClick != null) {
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.recordings_delete_title),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
