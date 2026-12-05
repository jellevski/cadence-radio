package nl.jelle.radiomuziek.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.delay
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.podcast.Podcast
import nl.jelle.radiomuziek.podcast.PodcastCategory
import nl.jelle.radiomuziek.podcast.PodcastEpisode
import nl.jelle.radiomuziek.recording.RecordingUtils
import nl.jelle.radiomuziek.ui.components.AlbumArtImage
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel

/**
 * Scherm voor het verkennen van de podcastcatalogus, favorieten, vastgepinde podcasts
 * en beheren van offline gedownloade afleveringen.
 *
 * Tabs:
 *  0 – Catalogus / zoeken (met categorie-chips)
 *  1 – Favorieten (opgeslagen + vastgepind)
 *  2 – Gedownload
 */
@UnstableApi
@Composable
fun PodcastsScreen(
    viewModel: MainViewModel,
    onOpenPodcast: (Podcast) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var episodeToDelete by remember { mutableStateOf<PodcastEpisode?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    val selectedCategory by viewModel.selectedPodcastCategory.collectAsState()
    val searchResults by viewModel.podcastSearchResults.collectAsState()
    val isSearching by viewModel.isSearchingPodcasts.collectAsState()
    val downloadedPodcasts by viewModel.downloadedPodcasts.collectAsState()
    val currentTitle by viewModel.currentTitle.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val favoritePodcastIds by viewModel.favoritePodcastIds.collectAsState()
    val pinnedPodcastIds by viewModel.pinnedPodcastIds.collectAsState()
    val savedPodcasts by viewModel.savedPodcasts.collectAsState()
    val lastPlayedItem by viewModel.lastPlayedItem.collectAsState()
    val episodeProgressMap by viewModel.podcastEpisodeProgress.collectAsState()
    val isCheckingPodcasts by viewModel.isCheckingPodcasts.collectAsState()

    // "Verder luisteren": het laatst gespeelde podcastitem met een bewaarde positie.
    val resumeEpisode = lastPlayedItem?.takeIf {
        it.mediaType == nl.jelle.radiomuziek.model.MediaType.PODCAST
    }
    val resumeProgress = resumeEpisode?.let { episodeProgressMap[it.id] }
    val showResumeCard = resumeEpisode != null &&
        resumeProgress != null &&
        resumeProgress.positionMs >= 10_000L &&
        !resumeProgress.isPlayed

    // Zoekactie met debounce van 350 ms
    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotEmpty()) {
            delay(350L)
            viewModel.searchPodcasts(searchQuery)
        } else {
            viewModel.selectPodcastCategory(selectedCategory)
        }
    }

    // Favorieten-tab: pinned bovenaan, daarna rest van opgeslagen podcasts
    val pinnedInSaved = savedPodcasts.filter { it.id in pinnedPodcastIds }
    val unpinnedFavorites = savedPodcasts.filter { it.id !in pinnedPodcastIds }

    Column(modifier = modifier.fillMaxSize()) {
        // 0. Verder luisteren — bovenaan, onafhankelijk van de gekozen tab
        if (showResumeCard && resumeEpisode != null && resumeProgress != null) {
            ResumeListeningCard(
                title = resumeEpisode.title,
                subtitle = resumeEpisode.subtitle,
                positionMs = resumeProgress.positionMs,
                durationMs = resumeProgress.durationMs.takeIf { it > 0L } ?: resumeEpisode.durationMs,
                isPlaying = isPlaying,
                onResume = {
                    viewModel.playPodcastEpisode(
                        PodcastEpisode(
                            id = resumeEpisode.id,
                            podcastId = "",
                            podcastTitle = resumeEpisode.subtitle,
                            title = resumeEpisode.title,
                            description = "",
                            pubDate = "",
                            audioUrl = resumeEpisode.uri,
                            durationMs = resumeEpisode.durationMs
                        ),
                        null
                    )
                },
                onOpenSettings = { showSettings = true },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // 1. Zoekbalk (alleen zichtbaar op catalogus-tab)
        if (selectedTab == 0) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(text = stringResource(R.string.podcast_search_hint)) },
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
                                contentDescription = stringResource(R.string.close)
                            )
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            )

            // Categorieën FilterChips
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(PodcastCategory.entries.toTypedArray()) { cat ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = {
                            searchQuery = ""
                            viewModel.selectPodcastCategory(cat)
                        },
                        label = { Text(text = stringResource(cat.labelResId)) }
                    )
                }
            }
        }

        // 2. Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(text = stringResource(R.string.podcast_tab_catalog)) },
                icon = { Icon(Icons.Default.Podcasts, contentDescription = null) }
            )

            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(text = stringResource(R.string.podcast_tab_favorites)) },
                icon = {
                    if (savedPodcasts.isNotEmpty()) {
                        BadgedBox(badge = { Badge { Text("${savedPodcasts.size}") } }) {
                            Icon(Icons.Default.Favorite, contentDescription = null)
                        }
                    } else {
                        Icon(Icons.Default.FavoriteBorder, contentDescription = null)
                    }
                }
            )

            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(text = stringResource(R.string.podcast_tab_downloads)) },
                icon = {
                    if (downloadedPodcasts.isNotEmpty()) {
                        BadgedBox(badge = { Badge { Text("${downloadedPodcasts.size}") } }) {
                            Icon(Icons.Default.DownloadDone, contentDescription = null)
                        }
                    } else {
                        Icon(Icons.Default.DownloadDone, contentDescription = null)
                    }
                }
            )
        }

        // Instellingenbalk: globale podcastinstellingen en handmatige controle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = { viewModel.checkPodcastsNow() }, enabled = !isCheckingPodcasts) {
                if (isCheckingPodcasts) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.podcast_settings_check_running))
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.podcast_settings_check_now))
                }
            }
            IconButton(onClick = { showSettings = true }) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.podcast_settings_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 3. Tab-inhoud
        when (selectedTab) {
            // ── Catalogus & zoeken ──────────────────────────────────────
            0 -> {
                if (isSearching) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.podcast_episodes_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (searchResults.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Podcasts,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.podcast_search_empty, searchQuery),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.podcast_search_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    "Zoekresultaten (${searchResults.size})"
                                } else {
                                    stringResource(R.string.podcast_featured_header)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }

                        items(searchResults, key = { it.id }) { podcast ->
                            PodcastListItem(
                                podcast = podcast,
                                isFavorite = podcast.id in favoritePodcastIds,
                                isPinned = podcast.id in pinnedPodcastIds,
                                onClick = { onOpenPodcast(podcast) },
                                onToggleFavorite = { viewModel.toggleFavoritePodcast(podcast.id) },
                                onTogglePin = { viewModel.togglePinnedPodcast(podcast.id) }
                            )
                        }
                    }
                }
            }

            // ── Favorieten / opgeslagen ──────────────────────────────────
            1 -> {
                if (savedPodcasts.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.podcast_favorites_empty),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.podcast_favorites_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Vastgepinde podcasts bovenaan
                        if (pinnedInSaved.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.podcast_pinned_header),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                            items(pinnedInSaved, key = { "pin_${it.id}" }) { podcast ->
                                PodcastListItem(
                                    podcast = podcast,
                                    isFavorite = podcast.id in favoritePodcastIds,
                                    isPinned = true,
                                    onClick = { onOpenPodcast(podcast) },
                                    onToggleFavorite = { viewModel.toggleFavoritePodcast(podcast.id) },
                                    onTogglePin = { viewModel.togglePinnedPodcast(podcast.id) }
                                )
                            }
                        }

                        // Overige opgeslagen podcasts
                        if (unpinnedFavorites.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.podcast_saved_header),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(
                                        top = if (pinnedInSaved.isNotEmpty()) 12.dp else 0.dp,
                                        bottom = 4.dp
                                    )
                                )
                            }
                            items(unpinnedFavorites, key = { "saved_${it.id}" }) { podcast ->
                                PodcastListItem(
                                    podcast = podcast,
                                    isFavorite = podcast.id in favoritePodcastIds,
                                    isPinned = false,
                                    onClick = { onOpenPodcast(podcast) },
                                    onToggleFavorite = { viewModel.toggleFavoritePodcast(podcast.id) },
                                    onTogglePin = { viewModel.togglePinnedPodcast(podcast.id) }
                                )
                            }
                        }
                    }
                }
            }

            // ── Gedownload ───────────────────────────────────────────────
            2 -> {
                if (downloadedPodcasts.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.DownloadDone,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.podcast_downloads_empty),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.podcast_downloads_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Text(
                                text = stringResource(R.string.podcast_downloads_header) + " (${downloadedPodcasts.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        items(downloadedPodcasts, key = { it.id }) { episode ->
                            val isCurrentPlaying = currentTitle == episode.title && isPlaying
                            DownloadedEpisodeItem(
                                episode = episode,
                                isPlaying = isCurrentPlaying,
                                onPlay = { viewModel.playPodcastEpisode(episode, null) },
                                onDelete = { episodeToDelete = episode }
                            )
                        }
                    }
                }
            }
        }
    }

    // Globale podcastinstellingen
    if (showSettings) {
        PodcastSettingsDialog(viewModel = viewModel, onDismiss = { showSettings = false })
    }

    // Bevestigingsdialoog voor verwijderen gedownloade aflevering
    if (episodeToDelete != null) {
        val target = episodeToDelete!!
        AlertDialog(
            onDismissRequest = { episodeToDelete = null },
            title = { Text(text = stringResource(R.string.podcast_delete_confirm_title)) },
            text = { Text(text = stringResource(R.string.podcast_delete_confirm_desc, target.title)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteDownloadedPodcastEpisode(target.id)
                    episodeToDelete = null
                }) {
                    Text(
                        text = stringResource(R.string.podcast_episode_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { episodeToDelete = null }) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        )
    }
}

/**
 * Kaart bovenaan het podcastscherm die het laatst beluisterde item toont met een
 * voortgangsbalk en een directe hervatknop.
 */
@Composable
private fun ResumeListeningCard(
    title: String,
    subtitle: String,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onResume: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remaining = (durationMs - positionMs).coerceAtLeast(0L)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.podcast_continue_listening),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.podcast_progress_remaining, RecordingUtils.formatDuration(remaining)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(
                        R.string.podcast_resume_at,
                        RecordingUtils.formatDuration(positionMs)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(onClick = onResume) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.podcast_episode_resume))
                }
            }
        }
    }
}

/**
 * Dialoog met de globale podcastinstellingen: auto-download, aantal afleveringen,
 * wifi-only, meldingen en het controle-interval.
 */
@Composable
private fun PodcastSettingsDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val autoDownload by viewModel.podcastAutoDownloadEnabled.collectAsState()
    val autoCount by viewModel.podcastAutoDownloadCount.collectAsState()
    val wifiOnly by viewModel.podcastAutoDownloadWifiOnly.collectAsState()
    val notifications by viewModel.podcastNotificationsEnabled.collectAsState()
    val intervalHours by viewModel.podcastCheckIntervalHours.collectAsState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.podcast_settings_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingSwitchRow(
                    title = stringResource(R.string.podcast_settings_autodownload),
                    description = stringResource(R.string.podcast_settings_autodownload_desc),
                    checked = autoDownload,
                    onCheckedChange = { viewModel.setPodcastAutoDownloadEnabled(it) }
                )

                if (autoDownload) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.podcast_settings_count),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.setPodcastAutoDownloadCount(autoCount - 1) },
                            enabled = autoCount > 1
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = stringResource(R.string.action_decrease)
                            )
                        }
                        Text(
                            text = "$autoCount",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(
                            onClick = { viewModel.setPodcastAutoDownloadCount(autoCount + 1) },
                            enabled = autoCount < 10
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.action_increase)
                            )
                        }
                    }

                    SettingSwitchRow(
                        title = stringResource(R.string.podcast_settings_wifi_only),
                        description = stringResource(R.string.podcast_settings_wifi_only_desc),
                        checked = wifiOnly,
                        onCheckedChange = { viewModel.setPodcastAutoDownloadWifiOnly(it) }
                    )
                }

                HorizontalDivider()

                SettingSwitchRow(
                    title = stringResource(R.string.podcast_settings_notifications),
                    description = stringResource(R.string.podcast_settings_notifications_desc),
                    checked = notifications,
                    onCheckedChange = { viewModel.setPodcastNotificationsEnabled(it) }
                )

                HorizontalDivider()

                Text(
                    text = stringResource(R.string.podcast_settings_interval),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.podcast_settings_interval_desc),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Eenvoudige keuzelijst met vaste intervallen; 0 = alleen handmatig.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 3, 6, 12, 24).forEach { hours ->
                        FilterChip(
                            selected = intervalHours == hours,
                            onClick = { viewModel.setPodcastCheckIntervalHours(hours) },
                            label = {
                                Text(
                                    text = if (hours == 0) {
                                        stringResource(R.string.podcast_settings_interval_manual)
                                    } else {
                                        stringResource(R.string.podcast_settings_interval_hours, hours)
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.close))
            }
        }
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PodcastListItem(
    podcast: Podcast,
    isFavorite: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPinned) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArtImage(
                albumArtUri = podcast.artworkUrl,
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(8.dp)),
                placeholderIcon = {
                    Icon(
                        imageVector = Icons.Default.Podcasts,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = podcast.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = podcast.author,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (podcast.genre.isNotBlank()) {
                        Text(
                            text = podcast.genre,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (podcast.episodeCount > 0) {
                        Text(
                            text = "• ${stringResource(R.string.podcast_episodes_count, podcast.episodeCount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Vastzetten-knop
            IconButton(onClick = onTogglePin) {
                Icon(
                    imageVector = if (isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                    contentDescription = stringResource(
                        if (isPinned) R.string.podcast_unpin else R.string.podcast_pin
                    ),
                    tint = if (isPinned) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Favoriet-hartje
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = stringResource(
                        if (isFavorite) R.string.podcast_unfavorite else R.string.podcast_favorite
                    ),
                    tint = if (isFavorite) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun DownloadedEpisodeItem(
    episode: PodcastEpisode,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPlaying) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArtImage(
                albumArtUri = episode.artworkUrl,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp)),
                placeholderIcon = {
                    Icon(
                        imageVector = Icons.Default.Podcasts,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isPlaying) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = episode.podcastTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isPlaying) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    else MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (episode.pubDate.isNotBlank()) {
                        Text(
                            text = episode.pubDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (episode.duration.isNotBlank()) {
                        Text(
                            text = "• ${episode.duration}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (episode.enclosureLength > 0L) {
                        Text(
                            text = "• ${RecordingUtils.formatBytes(episode.enclosureLength)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            IconButton(onClick = onPlay) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.podcast_episode_play),
                    tint = if (isPlaying) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = stringResource(R.string.podcast_episode_delete),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
