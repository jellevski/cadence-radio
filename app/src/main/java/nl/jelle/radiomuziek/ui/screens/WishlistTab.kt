package nl.jelle.radiomuziek.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.recording.RecordedWishlistFile
import nl.jelle.radiomuziek.recording.WishlistItem
import nl.jelle.radiomuziek.recording.WishlistManager
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel
import nl.jelle.radiomuziek.util.SearchUtils
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Compose UI scherm voor de Wishlist auto-opname tab (Fase F5).
 * Beheert gewenste artiesten/nummers, toont de live opnamestatus en
 * biedt een compleet overzicht van opgenomen wishlist-items met directe afspeel- en deelmogelijkheden.
 */
@UnstableApi
@Composable
fun WishlistTab(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val wishlistItems by viewModel.wishlistItems.collectAsState()
    val autoRecordingEnabled by viewModel.wishlistAutoRecordingEnabled.collectAsState()
    val recordedFiles by viewModel.recordedWishlistFiles.collectAsState()
    val recordingState by viewModel.wishlistRecordingState.collectAsState()

    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Gewenste nummers, 1 = Opgenomen items
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showSimulateDialog by remember { mutableStateOf(false) }

    var itemToDelete by remember { mutableStateOf<WishlistItem?>(null) }
    var fileToDelete by remember { mutableStateOf<RecordedWishlistFile?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Hoofdkaart: Uitleg en globale inschakel-switch
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.wishlist_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.wishlist_description),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.wishlist_auto_record_switch),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.wishlist_auto_record_switch_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        Switch(
                            checked = autoRecordingEnabled,
                            onCheckedChange = { viewModel.setWishlistAutoRecordingEnabled(it) }
                        )
                    }
                }
            }

            // Actieve opname statuskaart (indien bezig met auto-opname)
            AnimatedVisibility(visible = recordingState.isRecording) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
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
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.FiberManualRecord,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = stringResource(
                                        R.string.wishlist_active_recording_title,
                                        "${recordingState.artist} - ${recordingState.title}"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(
                                        R.string.wishlist_active_recording_station,
                                        recordingState.stationName
                                    ) + " • " +
                                            WishlistManager.formatDuration(recordingState.durationMs) + " • " +
                                            WishlistManager.formatBytes(recordingState.bytesRecorded),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        Button(
                            onClick = { viewModel.stopWishlistRecording() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.wishlist_active_recording_stop))
                        }
                    }
                }
            }

            // Sub-navigatie chips (Gewenste nummers vs Opgenomen items) & Actieknoppen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedSubTab == 0,
                        onClick = { selectedSubTab = 0 },
                        label = {
                            Text(text = stringResource(R.string.wishlist_tab_items, wishlistItems.size))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    FilterChip(
                        selected = selectedSubTab == 1,
                        onClick = { selectedSubTab = 1 },
                        label = {
                            Text(text = stringResource(R.string.wishlist_tab_recorded, recordedFiles.size))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Test simulatie knop
                    IconButton(
                        onClick = { showSimulateDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = stringResource(R.string.wishlist_simulate_button),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Toevoegen knop
                    Button(
                        onClick = { showAddDialog = true },
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = stringResource(R.string.wishlist_add_confirm))
                    }
                }
            }

            // Zoekbalk binnen de geselecteerde weergave
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                placeholder = { Text(text = stringResource(R.string.wishlist_filter_search_hint)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = stringResource(R.string.action_clear_field)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Content afhankelijk van de actieve subtab
            if (selectedSubTab == 0) {
                // Sectie 1: Lijst van gewenste artiesten/nummers
                val filteredItems = remember(wishlistItems, searchQuery) {
                    if (searchQuery.isBlank()) wishlistItems
                    else wishlistItems.filter {
                        SearchUtils.matches(it.artist, searchQuery) || SearchUtils.matches(it.title, searchQuery)
                    }
                }

                if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.wishlist_empty_items_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.wishlist_empty_items_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            WishlistItemRow(
                                item = item,
                                onToggleEnabled = { viewModel.toggleWishlistItemEnabled(item.id) },
                                onDelete = { itemToDelete = item }
                            )
                        }
                    }
                }
            } else {
                // Sectie 2: Overzicht van opgenomen wishlist-items
                val filteredRecordings = remember(recordedFiles, searchQuery) {
                    if (searchQuery.isBlank()) recordedFiles
                    else recordedFiles.filter {
                        SearchUtils.matches(it.artist, searchQuery) ||
                                SearchUtils.matches(it.title, searchQuery) ||
                                SearchUtils.matches(it.stationName, searchQuery)
                    }
                }

                if (filteredRecordings.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.AudioFile,
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.wishlist_empty_recorded_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.wishlist_empty_recorded_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredRecordings, key = { it.id }) { file ->
                            RecordedWishlistItemRow(
                                file = file,
                                onPlay = { viewModel.playRecordedFile(file.toRecordedFile()) },
                                onShare = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "audio/*"
                                        putExtra(Intent.EXTRA_STREAM, Uri.parse(file.uriString))
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(
                                            shareIntent,
                                            context.getString(R.string.recordings_share)
                                        )
                                    )
                                },
                                onDelete = { fileToDelete = file }
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }

    // Dialoog: Nieuw Wishlist-item toevoegen
    if (showAddDialog) {
        AddWishlistItemDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { artist, title ->
                viewModel.addWishlistItem(artist, title)
                showAddDialog = false
                scope.launch {
                    val label = if (artist.isNotEmpty() && title.isNotEmpty()) "$artist - $title" else artist.ifEmpty { title }
                    snackbarHostState.showSnackbar(context.getString(R.string.wishlist_added_from_now_playing, label))
                }
            }
        )
    }

    // Dialoog: Simulatie van zendermetadata voor testen
    if (showSimulateDialog) {
        SimulateMetadataDialog(
            wishlistItems = wishlistItems,
            onDismiss = { showSimulateDialog = false },
            onSimulate = { simTitle, simArtist ->
                showSimulateDialog = false
                viewModel.simulateWishlistMetadata(simTitle, simArtist)
            }
        )
    }

    // Bevestigingsdialoog voor het verwijderen van een wishlist-item
    itemToDelete?.let { item ->
        val label = if (item.artist.isNotEmpty() && item.title.isNotEmpty()) "${item.artist} - ${item.title}" else item.artist.ifEmpty { item.title }
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text(text = stringResource(R.string.wishlist_delete_item_title)) },
            text = { Text(text = stringResource(R.string.wishlist_delete_item_message, label)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteWishlistItem(item.id)
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(text = stringResource(R.string.station_delete_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text(text = stringResource(R.string.station_cancel))
                }
            }
        )
    }

    // Bevestigingsdialoog voor het verwijderen van een opgenomen bestand
    fileToDelete?.let { file ->
        val label = "${file.artist} - ${file.title}"
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            title = { Text(text = stringResource(R.string.wishlist_delete_file_title)) },
            text = { Text(text = stringResource(R.string.wishlist_delete_file_message, label)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteRecordedWishlistFile(file)
                        fileToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(text = stringResource(R.string.station_delete_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToDelete = null }) {
                    Text(text = stringResource(R.string.station_cancel))
                }
            }
        )
    }
}

/**
 * Kaart voor een afzonderlijk wishlist-item (artiest/nummer).
 */
@Composable
private fun WishlistItemRow(
    item: WishlistItem,
    onToggleEnabled: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape),
                color = if (item.enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = if (item.enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                val header = if (item.title.isNotEmpty() && item.artist.isNotEmpty()) {
                    "${item.artist} - ${item.title}"
                } else {
                    item.artist.ifEmpty { item.title }
                }

                Text(
                    text = header,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val matchText = if (item.matchCount == 0) {
                    stringResource(R.string.wishlist_match_count_zero)
                } else {
                    stringResource(R.string.wishlist_match_count_plural, item.matchCount)
                }

                Text(
                    text = matchText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = item.enabled,
                onCheckedChange = { onToggleEnabled() }
            )

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.wishlist_delete_item_title),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/**
 * Kaart voor een opgenomen wishlist-segment (overzicht van opgenomen items).
 */
@Composable
private fun RecordedWishlistItemRow(
    file: RecordedWishlistFile,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm", Locale.US) }
    val formattedDate = remember(file.dateEpochMs) {
        val zdt = Instant.ofEpochMilli(file.dateEpochMs).atZone(nl.jelle.radiomuziek.recording.ZONE_AMSTERDAM)
        dateFormatter.format(zdt)
    }

    val formattedDuration = remember(file.durationMs) {
        WishlistManager.formatDuration(file.durationMs)
    }

    val formattedSize = remember(file.sizeBytes) {
        WishlistManager.formatBytes(file.sizeBytes)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.AudioFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${file.artist} - ${file.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${file.stationName} • $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$formattedDuration • $formattedSize",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }

            IconButton(onClick = onPlay) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.action_play),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = stringResource(R.string.share_action),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.recordings_delete_confirm),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/**
 * Dialoogvenster voor het handmatig invoeren van een gewenste artiest en/of titel.
 */
@Composable
private fun AddWishlistItemDialog(
    onDismiss: () -> Unit,
    onConfirm: (artist: String, title: String) -> Unit
) {
    var artist by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val errorEmpty = stringResource(R.string.wishlist_add_error_empty)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.wishlist_add_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = artist,
                    onValueChange = {
                        artist = it
                        errorMessage = null
                    },
                    label = { Text(text = stringResource(R.string.wishlist_add_artist_label)) },
                    placeholder = { Text(text = stringResource(R.string.wishlist_add_artist_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMessage = null
                    },
                    label = { Text(text = stringResource(R.string.wishlist_add_title_label)) },
                    placeholder = { Text(text = stringResource(R.string.wishlist_add_title_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanA = artist.trim()
                    val cleanT = title.trim()
                    if (cleanA.length < 2 && cleanT.length < 2) {
                        errorMessage = errorEmpty
                    } else {
                        onConfirm(cleanA, cleanT)
                    }
                }
            ) {
                Text(text = stringResource(R.string.wishlist_add_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.wishlist_add_cancel))
            }
        }
    )
}

/**
 * Dialoogvenster voor het simuleren van streammetadata (handige test- & verificatiemogelijkheid).
 */
@Composable
private fun SimulateMetadataDialog(
    wishlistItems: List<WishlistItem>,
    onDismiss: () -> Unit,
    onSimulate: (title: String, artist: String?) -> Unit
) {
    var customTitle by remember { mutableStateOf("") }
    var customArtist by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.wishlist_simulate_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.wishlist_simulate_dialog_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Snelle selectie uit bestaande wishlist
                if (wishlistItems.isNotEmpty()) {
                    Text(
                        text = "Kies uit wishlist:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        wishlistItems.take(3).forEach { item ->
                            val label = if (item.artist.isNotEmpty() && item.title.isNotEmpty()) "${item.artist} - ${item.title}" else item.artist.ifEmpty { item.title }
                            OutlinedButton(
                                onClick = {
                                    customArtist = item.artist
                                    customTitle = item.title.ifEmpty { item.artist }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customArtist,
                    onValueChange = { customArtist = it },
                    label = { Text(stringResource(R.string.wishlist_simulate_artist)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    label = { Text(stringResource(R.string.wishlist_simulate_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (customTitle.isNotBlank() || customArtist.isNotBlank()) {
                        onSimulate(customTitle.trim(), customArtist.trim().ifEmpty { null })
                    }
                }
            ) {
                Text(text = stringResource(R.string.wishlist_simulate_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.wishlist_add_cancel))
            }
        }
    )
}
