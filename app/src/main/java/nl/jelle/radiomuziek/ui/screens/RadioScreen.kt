package nl.jelle.radiomuziek.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.data.ValidationResult
import nl.jelle.radiomuziek.model.MediaType
import nl.jelle.radiomuziek.model.RadioGroup
import nl.jelle.radiomuziek.model.RadioStation
import nl.jelle.radiomuziek.ui.components.LastPlayedCard
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel
import nl.jelle.radiomuziek.util.CustomStationIdGenerator
import nl.jelle.radiomuziek.util.SearchUtils
import nl.jelle.radiomuziek.util.ShareUtils

/**
 * Scherm voor het weergeven en afspelen van internetradiozenders met categorische navigatie,
 * zender toevoegen/bewerken/verwijderen, multi-select genrefilters en diakriet-tolerante zoekfunctie.
 * Voldoet aan Fase 2 (Audials: RadioStationAddActivity & GlobalSearchControl).
 */
@UnstableApi
@Composable
fun RadioScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Landschap = telefoon in een autohouder: daar is verticale ruimte schaars.
    val isLandscape = LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val fabLandscapeHeader = isLandscape
    val currentTitle by viewModel.currentTitle.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isBuffering by viewModel.isBuffering.collectAsState()
    val radioErrorMessage by viewModel.radioErrorMessage.collectAsState()
    val currentMediaType by viewModel.currentMediaType.collectAsState()
    val lastPlayedItem by viewModel.lastPlayedItem.collectAsState()
    val favoriteStationIds by viewModel.favoriteStationIds.collectAsState()
    val customStations by viewModel.customStations.collectAsState()

    var selectedGroup by rememberSaveable { mutableStateOf(RadioGroup.NL) }
    var showFavoritesOnly by rememberSaveable { mutableStateOf(false) }
    var showCustomOnly by rememberSaveable { mutableStateOf(false) }
    var selectedGenres by rememberSaveable { mutableStateOf(setOf<String>()) }

    var searchInput by rememberSaveable { mutableStateOf("") }
    var debouncedQuery by rememberSaveable { mutableStateOf("") }

    var stationForRecording by remember { mutableStateOf<RadioStation?>(null) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var stationToEdit by remember { mutableStateOf<RadioStation?>(null) }
    var stationToDelete by remember { mutableStateOf<RadioStation?>(null) }

    // Debounce zoekterm (300 ms)
    LaunchedEffect(searchInput) {
        if (searchInput.isEmpty()) {
            debouncedQuery = ""
        } else {
            delay(300L)
            debouncedQuery = searchInput
        }
    }

    val allStations = remember(customStations) {
        RadioCatalog.STATIONS + customStations
    }

    // Beschikbare genres verzamelen uit de catalogus, gesorteerd op populariteit
    val availableGenres = remember(allStations) {
        allStations.flatMap { it.genres }
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }
    }

    // Groepstellingen inclusief eigen zenders
    val groupCounts = remember(customStations) {
        RadioCatalog.GROUPS.associateWith { group ->
            RadioCatalog.byGroup(group, includeCustom = true).size
        }
    }

    // Basislijst op basis van actieve land-/categorie-keuze
    val baseStations = remember(allStations, showFavoritesOnly, showCustomOnly, selectedGroup, favoriteStationIds, customStations) {
        when {
            showFavoritesOnly -> allStations.filter { it.id in favoriteStationIds }
            showCustomOnly -> customStations
            else -> RadioCatalog.byGroup(selectedGroup, includeCustom = true)
        }
    }

    // Gefilterde zenderlijst op basis van genrefilters en zoekterm
    val filteredStations = remember(baseStations, selectedGenres, debouncedQuery) {
        var result = baseStations

        // Multi-select genrefilter (OR matching)
        if (selectedGenres.isNotEmpty()) {
            result = result.filter { station ->
                station.genres.any { g ->
                    selectedGenres.any { selected -> selected.equals(g, ignoreCase = true) }
                }
            }
        }

        // Zoekfilter: naam, genre, land, beschrijving (case-insensitive & diakriet-tolerant)
        val trimmed = debouncedQuery.trim()
        if (trimmed.isNotEmpty()) {
            result = result.filter { station ->
                SearchUtils.matches(station.name, trimmed) ||
                    SearchUtils.matches(station.description, trimmed) ||
                    station.genres.any { SearchUtils.matches(it, trimmed) } ||
                    SearchUtils.matches(RadioCatalog.groupLabel(station.group), trimmed) ||
                    SearchUtils.matches(station.group.name, trimmed)
            }
        }

        result
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            LastPlayedCard(
                item = lastPlayedItem,
                onResumeClick = { viewModel.resumeLastPlayed() }
            )

            // Zoekveld bovenaan RadioScreen (GlobalSearchControl)
            OutlinedTextField(
                value = searchInput,
                onValueChange = { searchInput = it },
                placeholder = { Text(text = stringResource(R.string.radio_search_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchInput.isNotEmpty()) {
                        IconButton(onClick = {
                            searchInput = ""
                            debouncedQuery = ""
                        }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = stringResource(R.string.close)
                            )
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp)
            )

            // Land- en Hoofdcategorieën (Favorieten, Eigen zenders, NL, GB, US, Kerst)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Favorieten chip
                FilterChip(
                    selected = showFavoritesOnly,
                    onClick = {
                        showFavoritesOnly = !showFavoritesOnly
                        if (showFavoritesOnly) showCustomOnly = false
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (showFavoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (showFavoritesOnly) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    label = {
                        Text(text = stringResource(R.string.radio_filter_favorites, favoriteStationIds.size))
                    }
                )

                // Eigen zenders chip
                FilterChip(
                    selected = showCustomOnly,
                    onClick = {
                        showCustomOnly = !showCustomOnly
                        if (showCustomOnly) showFavoritesOnly = false
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Radio,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(text = stringResource(R.string.station_filter_custom, customStations.size))
                    }
                )

                // Vaste radiogroepen
                RadioCatalog.GROUPS.forEach { group ->
                    val count = groupCounts[group] ?: 0
                    FilterChip(
                        selected = !showFavoritesOnly && !showCustomOnly && selectedGroup == group,
                        onClick = {
                            showFavoritesOnly = false
                            showCustomOnly = false
                            selectedGroup = group
                        },
                        label = {
                            Text(text = "${RadioCatalog.groupLabel(group)} ($count)")
                        }
                    )
                }
            }

            // Genre-filters/chips (multi-select)
            if (availableGenres.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedGenres.isNotEmpty()) {
                        FilterChip(
                            selected = false,
                            onClick = { selectedGenres = emptySet() },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(text = stringResource(R.string.genre_filter_all)) }
                        )
                    }

                    availableGenres.take(30).forEach { genre ->
                        val isSelected = selectedGenres.contains(genre)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedGenres = if (isSelected) {
                                    selectedGenres - genre
                                } else {
                                    selectedGenres + genre
                                }
                            },
                            label = {
                                Text(text = genre.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() })
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }
            }

            // Foutmelding weergave bij verbindingsproblemen
            if (radioErrorMessage != null && currentMediaType == MediaType.RADIO) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = radioErrorMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            // Header met actieve categorie en aantal zenders.
            // In landschap weggelaten: de vaste koppen vreten daar ~70% van de
            // hoogte op, waardoor er van 324 zenders maar één zichtbaar blijft.
            // De categorie staat al in de geselecteerde chip erboven.
            if (!fabLandscapeHeader) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val title = when {
                        showFavoritesOnly -> stringResource(R.string.radio_filter_favorites, filteredStations.size)
                        showCustomOnly -> stringResource(R.string.station_filter_custom, filteredStations.size)
                        else -> RadioCatalog.groupLabel(selectedGroup)
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.radio_station_count, filteredStations.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Zenderlijst of nette lege staat
            if (filteredStations.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val emptyIcon = when {
                            debouncedQuery.isNotEmpty() -> Icons.Default.SearchOff
                            showFavoritesOnly -> Icons.Default.Star
                            selectedGenres.isNotEmpty() -> Icons.Default.FilterAlt
                            else -> Icons.Default.Radio
                        }

                        Icon(
                            imageVector = emptyIcon,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        val emptyText = when {
                            debouncedQuery.isNotEmpty() -> stringResource(R.string.search_empty_radio_query, debouncedQuery)
                            showFavoritesOnly -> stringResource(R.string.radio_empty_favorites)
                            showCustomOnly -> stringResource(R.string.station_empty_custom)
                            selectedGenres.isNotEmpty() -> stringResource(R.string.genre_empty_filter)
                            else -> stringResource(R.string.radio_empty_search)
                        }

                        Text(
                            text = emptyText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (debouncedQuery.isNotEmpty()) {
                            Button(
                                onClick = {
                                    searchInput = ""
                                    debouncedQuery = ""
                                }
                            ) {
                                Text(stringResource(R.string.search_clear))
                            }
                        } else if (selectedGenres.isNotEmpty()) {
                            Button(onClick = { selectedGenres = emptySet() }) {
                                Text(stringResource(R.string.genre_filter_all))
                            }
                        } else if (showCustomOnly) {
                            Button(
                                onClick = {
                                    stationToEdit = null
                                    showAddEditDialog = true
                                }
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.station_add_title))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredStations, key = { it.id }) { station ->
                        val isCurrentStation = currentTitle == station.name && currentMediaType == MediaType.RADIO
                        val isCurrentStationPlaying = isCurrentStation && isPlaying
                        val isFavorite = station.id in favoriteStationIds

                        RadioStationItem(
                            station = station,
                            isCurrent = isCurrentStation,
                            isPlaying = isCurrentStationPlaying,
                            isBuffering = isCurrentStation && isBuffering,
                            isFavorite = isFavorite,
                            onStationClick = {
                                if (isCurrentStationPlaying) {
                                    viewModel.togglePlayPause()
                                } else {
                                    viewModel.playRadioStation(station)
                                }
                            },
                            onFavoriteClick = {
                                viewModel.toggleFavoriteStation(station.id)
                            },
                            onShareClick = {
                                ShareUtils.shareRadioStation(context, station)
                            },
                            onRecordClick = if (station.group == RadioGroup.NL) {
                                { stationForRecording = station }
                            } else {
                                null
                            },
                            onEditClick = if (station.isCustom) {
                                {
                                    stationToEdit = station
                                    showAddEditDialog = true
                                }
                            } else {
                                null
                            },
                            onDeleteClick = if (station.isCustom) {
                                {
                                    stationToDelete = station
                                }
                            } else {
                                null
                            }
                        )
                    }

                    item {
                        // Ruimte voor FloatingActionButton onderaan
                        Spacer(modifier = Modifier.height(88.dp))
                    }
                }
            }
        }

        // FloatingActionButton voor Zender toevoegen (Audials: RadioStationAddActivity).
        // In landschap staat de FAB hoger: anders ligt hij bovenop de afspeelknop
        // van de eerste zenderkaart (telefoon in een autohouder).
        val fabLandscape = isLandscape
        FloatingActionButton(
            onClick = {
                stationToEdit = null
                showAddEditDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 16.dp,
                    bottom = if (fabLandscape) 72.dp else 16.dp
                ),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.station_add_title)
            )
        }

        // Programmagids opname bottom sheet
        if (stationForRecording != null) {
            RecordingBottomSheet(
                station = stationForRecording!!,
                viewModel = viewModel,
                onDismiss = { stationForRecording = null }
            )
        }

        // Zender toevoegen / bewerken dialoog
        if (showAddEditDialog) {
            AddEditStationDialog(
                stationToEdit = stationToEdit,
                onDismiss = {
                    showAddEditDialog = false
                    stationToEdit = null
                },
                onSave = { station ->
                    viewModel.saveCustomStation(station)
                    showAddEditDialog = false
                    stationToEdit = null
                },
                validateStream = { url ->
                    viewModel.validateStream(url)
                }
            )
        }

        // Bevestigingsdialoog voor verwijderen van eigen zender
        if (stationToDelete != null) {
            DeleteStationConfirmationDialog(
                station = stationToDelete!!,
                onConfirm = {
                    val id = stationToDelete!!.id
                    viewModel.deleteCustomStation(id)
                    stationToDelete = null
                },
                onDismiss = { stationToDelete = null }
            )
        }
    }
}

@Composable
fun RadioStationItem(
    station: RadioStation,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isFavorite: Boolean = false,
    onStationClick: () -> Unit,
    onFavoriteClick: () -> Unit = {},
    onShareClick: (() -> Unit)? = null,
    onRecordClick: (() -> Unit)? = null,
    onEditClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clickable(onClick = onStationClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (isFavorite) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        } else null,
        shape = RoundedCornerShape(12.dp),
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
                    .size(46.dp)
                    .clip(CircleShape),
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Radio,
                        contentDescription = null,
                        tint = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = station.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (station.isCustom) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.station_custom_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Text(
                    text = station.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (station.genres.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = station.genres.take(3).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isCurrent && isBuffering) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.radio_buffering),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Favoriet-knop
            IconButton(
                onClick = onFavoriteClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add),
                    tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Deel-knop (Fase F13: Android Share)
            if (onShareClick != null) {
                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = stringResource(R.string.share_station_action),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Bewerken-knop voor eigen zenders
            if (onEditClick != null) {
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.station_action_edit),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Verwijderen-knop voor eigen zenders
            if (onDeleteClick != null) {
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.station_action_delete),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (onRecordClick != null) {
                IconButton(
                    onClick = onRecordClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FiberManualRecord,
                        contentDescription = stringResource(R.string.recording_action_record),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 3.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                IconButton(
                    onClick = onStationClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_play),
                        tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}

/**
 * Dialoog voor het toevoegen of bewerken van een eigen radiozender.
 * Voert een echte GET-check uit en slaat pas op als de stream gevalideerd is.
 */
@Composable
fun AddEditStationDialog(
    stationToEdit: RadioStation?,
    onDismiss: () -> Unit,
    onSave: (RadioStation) -> Unit,
    validateStream: suspend (String) -> ValidationResult
) {
    var name by remember { mutableStateOf(stationToEdit?.name ?: "") }
    var url by remember { mutableStateOf(stationToEdit?.url ?: "") }
    var genreText by remember { mutableStateOf(stationToEdit?.genres?.joinToString(", ") ?: "") }
    var selectedGroup by remember { mutableStateOf(stationToEdit?.group ?: RadioGroup.NL) }

    var isValidating by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = { if (!isValidating) onDismiss() },
        title = {
            Text(
                text = stringResource(
                    if (stationToEdit == null) R.string.station_add_title else R.string.station_edit_title
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        validationError = null
                    },
                    label = { Text(stringResource(R.string.station_name_label)) },
                    placeholder = { Text(stringResource(R.string.station_name_hint)) },
                    singleLine = true,
                    enabled = !isValidating,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        validationError = null
                    },
                    label = { Text(stringResource(R.string.station_url_label)) },
                    placeholder = { Text(stringResource(R.string.station_url_hint)) },
                    singleLine = true,
                    enabled = !isValidating,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = genreText,
                    onValueChange = { genreText = it },
                    label = { Text(stringResource(R.string.station_genre_label)) },
                    placeholder = { Text(stringResource(R.string.station_genre_hint)) },
                    singleLine = true,
                    enabled = !isValidating,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = stringResource(R.string.station_country_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RadioCatalog.GROUPS.forEach { group ->
                        FilterChip(
                            selected = selectedGroup == group,
                            onClick = { if (!isValidating) selectedGroup = group },
                            label = { Text(RadioCatalog.groupLabel(group)) }
                        )
                    }
                }

                if (isValidating) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.station_validating),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedUrl = url.trim()

                    if (trimmedName.isEmpty()) {
                        validationError = context.getString(R.string.station_add_error_name_empty)
                        return@Button
                    }
                    if (trimmedUrl.isEmpty()) {
                        validationError = context.getString(R.string.station_add_error_url_empty)
                        return@Button
                    }

                    isValidating = true
                    validationError = null

                    scope.launch {
                        val result = validateStream(trimmedUrl)
                        isValidating = false
                        when (result) {
                            is ValidationResult.Success -> {
                                val id = stationToEdit?.id ?: CustomStationIdGenerator.generateId(trimmedUrl)
                                val parsedGenres = genreText.split(',')
                                    .map { it.trim().lowercase() }
                                    .filter { it.isNotEmpty() }

                                val station = RadioStation(
                                    id = id,
                                    name = trimmedName,
                                    url = trimmedUrl,
                                    description = if (parsedGenres.isNotEmpty()) {
                                        parsedGenres.joinToString(", ")
                                    } else {
                                        context.getString(R.string.station_custom_badge)
                                    },
                                    group = selectedGroup,
                                    bitrate = 0,
                                    codec = result.contentType?.substringAfter("audio/")?.uppercase() ?: "",
                                    genres = parsedGenres
                                )
                                onSave(station)
                            }
                            is ValidationResult.Failure -> {
                                validationError = if (result.detail != null) {
                                    context.getString(result.messageResId, result.detail)
                                } else {
                                    context.getString(result.messageResId)
                                }
                            }
                        }
                    }
                },
                enabled = !isValidating
            ) {
                Text(stringResource(R.string.station_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isValidating
            ) {
                Text(stringResource(R.string.station_cancel))
            }
        }
    )
}

/**
 * Bevestigingsdialoog voor het verwijderen van een eigen zender.
 */
@Composable
fun DeleteStationConfirmationDialog(
    station: RadioStation,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.station_delete_confirm_title)) },
        text = { Text(stringResource(R.string.station_delete_confirm_message, station.name)) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(stringResource(R.string.station_delete_confirm_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.station_cancel))
            }
        }
    )
}
