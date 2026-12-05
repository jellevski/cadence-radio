package nl.jelle.radiomuziek.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.podcast.Podcast
import nl.jelle.radiomuziek.podcast.PodcastDownloadStatus
import nl.jelle.radiomuziek.podcast.PodcastEpisode
import nl.jelle.radiomuziek.recording.RecordingUtils
import nl.jelle.radiomuziek.ui.components.AlbumArtImage
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel
import nl.jelle.radiomuziek.util.ShareUtils

/**
 * Detailscherm voor een podcast met metadata, beschrijving en de lijst met
 * afleveringen inclusief inline streaming en downloadbeheer via foreground-service (Fase F6).
 */
@OptIn(ExperimentalMaterial3Api::class)
@UnstableApi
@Composable
fun PodcastDetailScreen(
    podcast: Podcast,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var episodes by remember { mutableStateOf<List<PodcastEpisode>>(emptyList()) }
    var displayedCount by rememberSaveable { mutableIntStateOf(150) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var isDescriptionExpanded by remember { mutableStateOf(false) }
    var isSettingsExpanded by rememberSaveable { mutableStateOf(false) }
    var episodeToDelete by remember { mutableStateOf<PodcastEpisode?>(null) }

    val currentTitle by viewModel.currentTitle.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentPositionMs by viewModel.currentPositionMs.collectAsState()
    val currentDurationMs by viewModel.currentDurationMs.collectAsState()
    val downloadProgressMap by viewModel.podcastDownloadProgress.collectAsState()
    val episodeProgressMap by viewModel.podcastEpisodeProgress.collectAsState()
    val downloadedEpisodes by viewModel.downloadedPodcasts.collectAsState()
    val favoritePodcastIds by viewModel.favoritePodcastIds.collectAsState()
    val pinnedPodcastIds by viewModel.pinnedPodcastIds.collectAsState()
    val savedPodcastIds = viewModel.savedPodcasts.collectAsState().value.map { it.id }.toSet()
    val savedPodcasts by viewModel.savedPodcasts.collectAsState()

    val isFavorite = podcast.id in favoritePodcastIds
    val isPinned = podcast.id in pinnedPodcastIds
    val isSaved = podcast.id in savedPodcastIds

    fun loadFeed(forceRefresh: Boolean = false) {
        scope.launch {
            if (episodes.isEmpty()) {
                isLoading = true
            } else {
                isRefreshing = true
            }
            hasError = false

            viewModel.getPodcastEpisodesFlow(podcast, forceRefresh).collect { result ->
                if (result.episodes.isNotEmpty()) {
                    episodes = result.episodes
                    hasError = false
                } else if (result.error != null && episodes.isEmpty()) {
                    hasError = true
                }

                isLoading = result.isRefreshing && episodes.isEmpty()
                isRefreshing = result.isRefreshing && episodes.isNotEmpty()
            }
        }
    }

    LaunchedEffect(podcast.id) {
        displayedCount = 150
        loadFeed(forceRefresh = false)
    }

    // Luister naar DataStore veranderingen voor gedownloade afleveringen
    LaunchedEffect(downloadedEpisodes) {
        val downloadedMap = downloadedEpisodes.associateBy { it.id }
        if (episodes.isNotEmpty()) {
            episodes = episodes.map { ep ->
                val dl = downloadedMap[ep.id]
                if (dl != null && !dl.localUri.isNullOrBlank()) {
                    ep.copy(downloadStatus = PodcastDownloadStatus.DOWNLOADED, localUri = dl.localUri)
                } else if (ep.downloadStatus == PodcastDownloadStatus.DOWNLOADED) {
                    ep.copy(downloadStatus = PodcastDownloadStatus.NOT_DOWNLOADED, localUri = null)
                } else {
                    ep
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = podcast.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    // Vastzetten
                    IconButton(onClick = { viewModel.togglePinnedPodcast(podcast.id) }) {
                        Icon(
                            imageVector = if (isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                            contentDescription = stringResource(
                                if (isPinned) R.string.podcast_unpin else R.string.podcast_pin
                            ),
                            tint = if (isPinned) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // Opslaan / abonneren
                    IconButton(onClick = {
                        if (isSaved) viewModel.removeSavedPodcast(podcast.id)
                        else viewModel.savePodcast(podcast)
                    }) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(
                                if (isSaved) R.string.podcast_unsubscribe else R.string.podcast_subscribe
                            ),
                            tint = if (isSaved) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // Vernieuwen
                    IconButton(
                        onClick = { loadFeed(forceRefresh = true) },
                        enabled = !isLoading && !isRefreshing
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.podcast_retry)
                            )
                        }
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Podcast Header Card met Afbeelding, Titel, Auteur en Beschrijving
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            AlbumArtImage(
                                albumArtUri = podcast.artworkUrl,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                placeholderIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Podcasts,
                                        contentDescription = null,
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = podcast.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = podcast.author,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                if (podcast.genre.isNotBlank()) {
                                    Text(
                                        text = podcast.genre,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (podcast.episodeCount > 0) {
                                    Text(
                                        text = stringResource(R.string.podcast_episodes_count, podcast.episodeCount),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (podcast.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = podcast.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (isDescriptionExpanded) Int.MAX_VALUE else 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (podcast.description.length > 120) {
                                Text(
                                    text = if (isDescriptionExpanded) stringResource(R.string.podcast_read_less) else stringResource(R.string.podcast_read_more),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clickable { isDescriptionExpanded = !isDescriptionExpanded }
                                        .padding(top = 4.dp)
                                )
                            }
                        }

                        // Abonnementsinstellingen: alleen zinvol als de podcast is opgeslagen.
                        if (isSaved) {
                            val savedPodcast = savedPodcasts.firstOrNull { it.id == podcast.id }
                            if (savedPodcast != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                SubscriptionSettings(
                                    podcast = savedPodcast,
                                    expanded = isSettingsExpanded,
                                    onToggleExpanded = { isSettingsExpanded = !isSettingsExpanded },
                                    onAutoDownloadChange = { viewModel.setPodcastAutoDownload(podcast.id, it) },
                                    onCountChange = { viewModel.setPodcastEpisodesToKeep(podcast.id, it) },
                                    onNotificationsChange = { viewModel.setPodcastNotifications(podcast.id, it) }
                                )
                            }
                        }
                    }
                }
            }

            // 2. Afleveringen Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val countText = if (episodes.size > displayedCount) {
                        stringResource(
                            R.string.podcast_episodes_header_limited,
                            minOf(displayedCount, episodes.size),
                            episodes.size
                        )
                    } else {
                        stringResource(R.string.podcast_episodes_header, episodes.size)
                    }
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Subtiele achtergrondverversings-indicator bij stale-while-revalidate
            if (isRefreshing && episodes.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.podcast_refreshing),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 3. Statusindicaties (Laden / Fout / Leeg)
            if (isLoading && episodes.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.podcast_episodes_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (hasError && episodes.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.podcast_episodes_error),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { loadFeed(forceRefresh = true) }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(R.string.podcast_retry))
                            }
                        }
                    }
                }
            } else if (episodes.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Podcasts,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.podcast_episodes_empty),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.podcast_episodes_empty_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            OutlinedButton(onClick = { loadFeed(forceRefresh = true) }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(R.string.podcast_retry))
                            }
                        }
                    }
                }
            } else {
                val visibleEpisodes = episodes.take(displayedCount)

                items(visibleEpisodes, key = { it.id }) { episode ->
                    val isCurrentEpisode = currentTitle == episode.title
                    val isEpisodePlaying = isCurrentEpisode && isPlaying
                    val downloadProgress = downloadProgressMap[episode.id]
                    // Voortgang uit de persistente map heeft voorrang op wat de feed meegaf,
                    // omdat de speler de werkelijke duur nauwkeuriger vaststelt.
                    val storedProgress = episodeProgressMap[episode.id]
                    val livePosition = if (isCurrentEpisode) currentPositionMs else 0L
                    val effectivePosition = if (isCurrentEpisode && livePosition > 0L) {
                        livePosition
                    } else {
                        storedProgress?.positionMs ?: episode.playbackPositionMs
                    }
                    val effectiveDuration = when {
                        isCurrentEpisode && currentDurationMs > 0L -> currentDurationMs
                        (storedProgress?.durationMs ?: 0L) > 0L -> storedProgress!!.durationMs
                        episode.playbackDurationMs > 0L -> episode.playbackDurationMs
                        else -> episode.durationMs
                    }
                    val isPlayed = storedProgress?.isPlayed ?: episode.isPlayed

                    EpisodeCard(
                        episode = episode,
                        podcast = podcast,
                        isPlaying = isEpisodePlaying,
                        downloadProgress = downloadProgress,
                        playbackPositionMs = effectivePosition,
                        playbackDurationMs = effectiveDuration,
                        isPlayed = isPlayed,
                        onPlayClick = {
                            if (isEpisodePlaying) {
                                viewModel.togglePlayPause()
                            } else {
                                viewModel.playPodcastEpisode(episode, podcast)
                            }
                        },
                        onPlayFromStart = {
                            viewModel.playPodcastEpisodeFromStart(episode, podcast)
                        },
                        onTogglePlayed = {
                            viewModel.setEpisodePlayed(episode.id, !isPlayed)
                        },
                        onDownloadClick = {
                            viewModel.downloadPodcastEpisode(episode, podcast)
                        },
                        onCancelDownload = {
                            viewModel.cancelPodcastDownload(episode.id)
                        },
                        onDeleteDownload = {
                            episodeToDelete = episode
                        },
                        onShareClick = {
                            ShareUtils.shareTrack(context, episode.title, podcast.title, episode.audioUrl)
                        }
                    )
                }

                if (episodes.size > displayedCount) {
                    item {
                        OutlinedButton(
                            onClick = { displayedCount += 50 },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    R.string.podcast_load_more_with_count,
                                    visibleEpisodes.size,
                                    episodes.size
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    // Bevestigingsdialoog voor het verwijderen van een aflevering
    if (episodeToDelete != null) {
        val target = episodeToDelete!!
        AlertDialog(
            onDismissRequest = { episodeToDelete = null },
            title = { Text(text = stringResource(R.string.podcast_delete_confirm_title)) },
            text = { Text(text = stringResource(R.string.podcast_delete_confirm_desc, target.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteDownloadedPodcastEpisode(target.id)
                        episodeToDelete = null
                    }
                ) {
                    Text(text = stringResource(R.string.podcast_episode_delete), color = MaterialTheme.colorScheme.error)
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
 * Uitklapbare abonnementsinstellingen onder de podcastheader: auto-download,
 * aantal afleveringen en meldingen. Alleen zichtbaar voor opgeslagen podcasts.
 */
@Composable
private fun SubscriptionSettings(
    podcast: Podcast,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onAutoDownloadChange: (Boolean) -> Unit,
    onCountChange: (Int) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onToggleExpanded)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.podcast_settings_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        if (expanded) {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            // Auto-download voor deze podcast
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.podcast_per_podcast_autodownload),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.podcast_per_podcast_autodownload_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = podcast.autoDownloadEnabled,
                    onCheckedChange = onAutoDownloadChange
                )
            }

            // Aantal afleveringen
            if (podcast.autoDownloadEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.podcast_settings_count),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onCountChange(podcast.autoDownloadCount - 1) },
                            enabled = podcast.autoDownloadCount > 1
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = stringResource(R.string.action_decrease)
                            )
                        }
                        Text(
                            text = stringResource(R.string.podcast_per_podcast_count, podcast.autoDownloadCount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(
                            onClick = { onCountChange(podcast.autoDownloadCount + 1) },
                            enabled = podcast.autoDownloadCount < 10
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.action_increase)
                            )
                        }
                    }
                }
            }

            // Meldingen voor deze podcast
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.podcast_per_podcast_notifications),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = podcast.notificationsEnabled,
                    onCheckedChange = onNotificationsChange
                )
            }
        }
    }
}

@Composable
private fun EpisodeCard(
    episode: PodcastEpisode,
    podcast: Podcast,
    isPlaying: Boolean,
    downloadProgress: nl.jelle.radiomuziek.podcast.PodcastDownloadProgress?,
    playbackPositionMs: Long,
    playbackDurationMs: Long,
    isPlayed: Boolean,
    onPlayClick: () -> Unit,
    onPlayFromStart: () -> Unit,
    onTogglePlayed: () -> Unit,
    onDownloadClick: () -> Unit,
    onCancelDownload: () -> Unit,
    onDeleteDownload: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    var showMoreActions by remember { mutableStateOf(false) }

    // Voortgang: alleen tonen als er echt iets te hervatten valt.
    val hasProgress = playbackPositionMs >= 10_000L && playbackDurationMs > 0L && !isPlayed
    val progressFraction = if (playbackDurationMs > 0L) {
        (playbackPositionMs.toFloat() / playbackDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remainingMs = (playbackDurationMs - playbackPositionMs).coerceAtLeast(0L)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isPlaying -> MaterialTheme.colorScheme.primaryContainer
                isPlayed -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Titel + statusbadges
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isPlaying -> MaterialTheme.colorScheme.onPrimaryContainer
                        isPlayed -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isPlayed) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = stringResource(R.string.podcast_progress_listened),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Metadata-regel: Datum • Duur • Grootte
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

            // Voortgangsbalk met resterende tijd
            if (hasProgress || isPlaying) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(
                            R.string.podcast_resume_at,
                            RecordingUtils.formatDuration(playbackPositionMs)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(
                            R.string.podcast_progress_remaining,
                            RecordingUtils.formatDuration(remainingMs)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Beschrijving (standaard max 2-3 regels, direct uitklapbaar bij tik)
            if (episode.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { isExpanded = !isExpanded }
                ) {
                    Text(
                        text = episode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (episode.description.length > 80) {
                        Text(
                            text = if (isExpanded) stringResource(R.string.podcast_read_less) else stringResource(R.string.podcast_read_more),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Actiebalk: Afspelen, Downloaden / Status, Delen
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Afspeelknop — label past zich aan op hervatten
                if (isPlaying) {
                    Button(
                        onClick = onPlayClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.podcast_episode_pause))
                    }
                } else {
                    FilledTonalButton(onClick = onPlayClick) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasProgress) {
                                stringResource(R.string.podcast_episode_resume)
                            } else {
                                stringResource(R.string.podcast_episode_play)
                            }
                        )
                    }
                }

                // Download status / actie
                val isDownloading = downloadProgress?.status == PodcastDownloadStatus.DOWNLOADING ||
                    downloadProgress?.status == PodcastDownloadStatus.QUEUED
                val isDownloaded = episode.downloadStatus == PodcastDownloadStatus.DOWNLOADED ||
                    downloadProgress?.status == PodcastDownloadStatus.DOWNLOADED

                Row(verticalAlignment = Alignment.CenterVertically) {
                    when {
                        isDownloading -> {
                            val percent = downloadProgress?.progressPercent ?: 0
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    text = if (percent > 0) "$percent%" else stringResource(R.string.podcast_episode_downloading),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(onClick = onCancelDownload, modifier = Modifier.size(28.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.podcast_cancel_download),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        isDownloaded -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.podcast_episode_downloaded),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(onClick = onDeleteDownload, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = stringResource(R.string.podcast_episode_delete),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        else -> {
                            OutlinedButton(onClick = onDownloadClick) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = stringResource(R.string.podcast_episode_download))
                            }
                        }
                    }

                    // Meer-acties: vanaf begin afspelen, beluisterd markeren, delen
                    Box {
                        IconButton(onClick = { showMoreActions = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.more_options),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreActions,
                            onDismissRequest = { showMoreActions = false }
                        ) {
                            if (hasProgress || isPlaying) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.podcast_play_from_start)) },
                                    leadingIcon = { Icon(Icons.Default.Replay, contentDescription = null) },
                                    onClick = {
                                        showMoreActions = false
                                        onPlayFromStart()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (isPlayed) R.string.podcast_mark_unplayed
                                            else R.string.podcast_mark_played
                                        )
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (isPlayed) Icons.Default.RadioButtonUnchecked else Icons.Default.CheckCircle,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showMoreActions = false
                                    onTogglePlayed()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.share_action)) },
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                onClick = {
                                    showMoreActions = false
                                    onShareClick()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
