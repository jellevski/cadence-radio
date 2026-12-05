package nl.jelle.radiomuziek.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Card
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.delay
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.model.AlbumSummary
import nl.jelle.radiomuziek.model.MediaType
import nl.jelle.radiomuziek.model.MusicViewMode
import nl.jelle.radiomuziek.model.SortOrder
import nl.jelle.radiomuziek.model.Playlist
import nl.jelle.radiomuziek.model.Track
import nl.jelle.radiomuziek.ui.components.AlbumArtImage
import nl.jelle.radiomuziek.ui.components.LastPlayedCard
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel
import java.util.Locale

/**
 * Scherm voor het weergeven, doorzoeken en sorteren van lokale muziekbestanden uit /sdcard/Music.
 * Voldoet aan functionele eis 2.
 */
@UnstableApi
@Composable
fun MusicScreen(
    viewModel: MainViewModel,
    onEditTrack: (Track) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tracks by viewModel.filteredTracks.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()
    val currentTitle by viewModel.currentTitle.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentMediaType by viewModel.currentMediaType.collectAsState()
    val lastPlayedItem by viewModel.lastPlayedItem.collectAsState()
    val favoriteTrackIds by viewModel.favoriteTrackIds.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val showMetadataArtwork by viewModel.showMetadataArtwork.collectAsState()
    val viewMode by viewModel.musicViewMode.collectAsState()
    val selectedGenres by viewModel.selectedMusicGenres.collectAsState()
    val availableGenres by viewModel.availableMusicGenres.collectAsState()
    val recentlyAdded by viewModel.recentlyAddedTracks.collectAsState()
    val albums by viewModel.musicAlbums.collectAsState()

    var showFavoritesOnly by rememberSaveable { mutableStateOf(false) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }

    // Aantal actieve filters, voor de badge op de filterknop.
    val activeFilterCount = (if (showFavoritesOnly) 1 else 0) + selectedGenres.size
    var searchInput by rememberSaveable { mutableStateOf(searchQuery) }
    var openedAlbum by remember { mutableStateOf<AlbumSummary?>(null) }

    // Debounce zoekinvoer naar ViewModel (300 ms)
    LaunchedEffect(searchInput) {
        if (searchInput.isEmpty()) {
            viewModel.setSearchQuery("")
        } else {
            delay(300L)
            viewModel.setSearchQuery(searchInput)
        }
    }

    val displayedTracks = remember(tracks, showFavoritesOnly, favoriteTrackIds) {
        if (showFavoritesOnly) {
            tracks.filter { it.id.toString() in favoriteTrackIds }
        } else {
            tracks
        }
    }

    val openAlbum = openedAlbum
    if (openAlbum != null) {
        AlbumDetailScreen(
            album = openAlbum,
            tracks = viewModel.tracksForAlbum(openAlbum),
            currentTitle = currentTitle,
            isPlaying = isPlaying,
            currentMediaType = currentMediaType,
            favoriteTrackIds = favoriteTrackIds,
            showArtwork = showMetadataArtwork,
            onBack = { openedAlbum = null },
            onTrackClick = { track, queue -> viewModel.playTrack(track, queue) },
            onFavoriteClick = { viewModel.toggleFavoriteTrack(it) },
            onEditClick = onEditTrack,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // ── Slanke kop: één zoekbalk + één filterknop ─────────────────────
        // Eerder stonden hier vier gestapelde rijen (laatst gespeeld, zoeken,
        // weergave, sorteren, genres). Die zijn nu één balk plus een sheet.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchInput,
                onValueChange = { searchInput = it },
                placeholder = { Text(text = stringResource(R.string.music_search_hint)) },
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
                            viewModel.setSearchQuery("")
                        }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = stringResource(R.string.close)
                            )
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp)
            )

            Box {
                IconButton(onClick = { showFilterSheet = true }) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = stringResource(R.string.music_filter_title),
                        tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (activeFilterCount > 0) {
                    Badge(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 4.dp)
                    ) {
                        Text(text = activeFilterCount.toString())
                    }
                }
            }
        }

        if (showFilterSheet) {
            MusicFilterSheet(
                viewMode = viewMode,
                sortOrder = sortOrder,
                favoritesOnly = showFavoritesOnly,
                favoriteCount = favoriteTrackIds.size,
                genres = availableGenres,
                selectedGenres = selectedGenres,
                onViewModeChange = { viewModel.setMusicViewMode(it) },
                onSortChange = { viewModel.setSortOrder(it) },
                onFavoritesChange = { showFavoritesOnly = it },
                onGenreToggle = { viewModel.toggleMusicGenre(it) },
                onClearGenres = { viewModel.setSelectedMusicGenres(emptySet()) },
                onDismiss = { showFilterSheet = false }
            )
        }

        // Actieve filters in één regel, met één tik alles wissen.
        if (activeFilterCount > 0 || viewMode == MusicViewMode.ALBUMS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (activeFilterCount > 0) {
                        stringResource(R.string.music_filter_active, activeFilterCount)
                    } else {
                        stringResource(R.string.music_view_albums)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (activeFilterCount > 0) {
                    TextButton(onClick = {
                        showFavoritesOnly = false
                        viewModel.setSelectedMusicGenres(emptySet())
                    }) {
                        Text(stringResource(R.string.music_clear_filters))
                    }
                }
            }
        }

        // "Onlangs toegevoegd": horizontaal scrollende rij, alleen op de Lijst-weergave
        // zonder actieve zoekopdracht/filter zodat het geen verwarrende subset lijkt.
        if (viewMode == MusicViewMode.LIST && recentlyAdded.isNotEmpty() && searchQuery.isBlank() &&
            !showFavoritesOnly && selectedGenres.isEmpty()
        ) {
            Text(
                text = stringResource(R.string.music_recently_added_header),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
            ) {
                items(recentlyAdded, key = { "recent-${it.id}" }) { track ->
                    RecentlyAddedCard(
                        track = track,
                        showArtwork = showMetadataArtwork,
                        onClick = { viewModel.playTrack(track, recentlyAdded) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        if (viewMode == MusicViewMode.ALBUMS) {
            if (albums.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.music_albums_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 150.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(albums, key = { "${it.album}-${it.albumArtist}" }) { album ->
                        AlbumCard(album = album, onClick = { openedAlbum = album })
                    }
                }
            }
            return@Column
        }

        if (displayedTracks.isEmpty()) {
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
                        searchQuery.isNotBlank() -> Icons.Default.SearchOff
                        showFavoritesOnly -> Icons.Default.Star
                        else -> Icons.Default.MusicNote
                    }

                    Icon(
                        imageVector = emptyIcon,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = if (showFavoritesOnly) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    val emptyText = when {
                        searchQuery.isNotBlank() -> stringResource(R.string.search_empty_music_query, searchQuery)
                        showFavoritesOnly -> stringResource(R.string.music_empty_favorites)
                        else -> stringResource(R.string.music_empty)
                    }

                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (searchQuery.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = {
                            searchInput = ""
                            viewModel.setSearchQuery("")
                        }) {
                            Text(stringResource(R.string.search_clear))
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayedTracks, key = { it.id }) { track ->
                    val isCurrentTrack = currentTitle == track.title && currentMediaType == MediaType.TRACK
                    val isCurrentTrackPlaying = isCurrentTrack && isPlaying
                    val isFavorite = track.id.toString() in favoriteTrackIds

                    TrackItem(
                        track = track,
                        isCurrent = isCurrentTrack,
                        isPlaying = isCurrentTrackPlaying,
                        isFavorite = isFavorite,
                        showArtwork = showMetadataArtwork,
                        onTrackClick = {
                            viewModel.playTrack(track, displayedTracks)
                        },
                        onFavoriteClick = {
                            viewModel.toggleFavoriteTrack(track.id.toString())
                        },
                        onEditClick = {
                            onEditTrack(track)
                        },
                        playlists = playlists,
                        onAddToPlaylist = { playlist ->
                            viewModel.addTrackToPlaylist(playlist.id, track.id)
                        }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackItem(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean = false,
    showArtwork: Boolean = true,
    onTrackClick: () -> Unit,
    onFavoriteClick: () -> Unit = {},
    onEditClick: () -> Unit = {},
    playlists: List<Playlist> = emptyList(),
    onAddToPlaylist: (Playlist) -> Unit = {}
) {
    var showMenu by remember { mutableStateOf(false) }
    var showPlaylistPicker by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .combinedClickable(
                onClick = onTrackClick,
                onLongClick = onEditClick
            ),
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
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArtImage(
                albumArtUri = if (showArtwork) track.albumArtUri else null,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(6.dp))
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist} - ${track.album}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (isCurrent && isPlaying) {
                Icon(
                    imageVector = Icons.Default.VolumeUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }

            Text(
                text = formatDuration(track.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.width(4.dp))

            // Favoriet knop (direct toggle)
            IconButton(
                onClick = onFavoriteClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add),
                    tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Menu knop voor metadata bewerken (Audials Play equivalent)
            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.edit_tags_menu_action),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.edit_tags_menu_action)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        onClick = {
                            showMenu = false
                            onEditClick()
                        }
                    )
                    if (playlists.isNotEmpty()) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(R.string.playlist_add_to)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.PlaylistAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                showMenu = false
                                showPlaylistPicker = true
                            }
                        )
                    }
                }
            }

            if (showPlaylistPicker) {
                AlertDialog(
                    onDismissRequest = { showPlaylistPicker = false },
                    title = { Text(stringResource(R.string.playlist_add_to)) },
                    text = {
                        Column {
                            playlists.forEach { playlist ->
                                TextButton(
                                    onClick = {
                                        onAddToPlaylist(playlist)
                                        showPlaylistPicker = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = playlist.name,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showPlaylistPicker = false }) {
                            Text(stringResource(R.string.cast_close))
                        }
                    }
                )
            }
        }
    }
}

/**
 * Compacte kaart voor de "Onlangs toegevoegd"-rij op MusicScreen (horizontaal
 * scrollend, zelfde visuele taal als de favoriete-zenders-rij op Home).
 */
@Composable
private fun RecentlyAddedCard(
    track: Track,
    showArtwork: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.width(140.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            AlbumArtImage(
                albumArtUri = if (showArtwork) track.albumArtUri else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = track.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Kaart voor één album in de Albums-grid (weergavemodus Albums).
 */
@Composable
private fun AlbumCard(
    album: AlbumSummary,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            AlbumArtImage(
                albumArtUri = album.albumArtUri,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = album.album,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = album.albumArtist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val trackCountText = if (album.year != null) {
                stringResource(R.string.music_album_year_track_count, album.year, album.trackCount)
            } else {
                stringResource(R.string.music_album_track_count, album.trackCount)
            }
            Text(
                text = trackCountText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Detailscherm voor één album: platte tracklijst binnen dat album + "Album
 * afspelen"-knop die de queue met alle tracks van dit album vult. Zelfbevattend
 * scherm zonder eigen navigatieroute (zelfde patroon als YtPlaylistDetailScreen
 * binnen YtMusicScreen) — MusicScreen toont dit in plaats van zichzelf zolang
 * een album geopend is.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumDetailScreen(
    album: AlbumSummary,
    tracks: List<Track>,
    currentTitle: String,
    isPlaying: Boolean,
    currentMediaType: MediaType?,
    favoriteTrackIds: Set<String>,
    showArtwork: Boolean,
    onBack: () -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onFavoriteClick: (String) -> Unit,
    onEditClick: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.music_album_back)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = album.album,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = album.albumArtist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (tracks.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Button(onClick = { onTrackClick(tracks.first(), tracks) }) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.music_album_play_all))
                }
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(tracks, key = { it.id }) { track ->
                val isCurrentTrack = currentTitle == track.title && currentMediaType == MediaType.TRACK
                val isCurrentTrackPlaying = isCurrentTrack && isPlaying
                val isFavorite = track.id.toString() in favoriteTrackIds

                TrackItem(
                    track = track,
                    isCurrent = isCurrentTrack,
                    isPlaying = isCurrentTrackPlaying,
                    isFavorite = isFavorite,
                    showArtwork = showArtwork,
                    onTrackClick = { onTrackClick(track, tracks) },
                    onFavoriteClick = { onFavoriteClick(track.id.toString()) },
                    onEditClick = { onEditClick(track) }
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

/**
 * Filter- en sorteersheet. Houdt het hoofdscherm rustig: alles wat geen
 * dagelijkse handeling is, zit hier achter één knop.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MusicFilterSheet(
    viewMode: MusicViewMode,
    sortOrder: SortOrder,
    favoritesOnly: Boolean,
    favoriteCount: Int,
    genres: List<String>,
    selectedGenres: Set<String>,
    onViewModeChange: (MusicViewMode) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onFavoritesChange: (Boolean) -> Unit,
    onGenreToggle: (String) -> Unit,
    onClearGenres: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.music_filter_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = stringResource(R.string.music_view_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = viewMode == MusicViewMode.LIST,
                    onClick = { onViewModeChange(MusicViewMode.LIST) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text(stringResource(R.string.music_view_list)) }
                SegmentedButton(
                    selected = viewMode == MusicViewMode.ALBUMS,
                    onClick = { onViewModeChange(MusicViewMode.ALBUMS) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text(stringResource(R.string.music_view_albums)) }
            }

            Text(
                text = stringResource(R.string.music_sort_by),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = sortOrder == SortOrder.TITLE,
                    onClick = { onSortChange(SortOrder.TITLE) },
                    label = { Text(stringResource(R.string.music_sort_title)) }
                )
                FilterChip(
                    selected = sortOrder == SortOrder.ARTIST,
                    onClick = { onSortChange(SortOrder.ARTIST) },
                    label = { Text(stringResource(R.string.music_sort_artist)) }
                )
                FilterChip(
                    selected = sortOrder == SortOrder.ALBUM,
                    onClick = { onSortChange(SortOrder.ALBUM) },
                    label = { Text(stringResource(R.string.music_sort_album)) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.music_filter_favorites, favoriteCount),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = favoritesOnly, onCheckedChange = onFavoritesChange)
            }

            if (genres.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.music_genre_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedGenres.isEmpty(),
                        onClick = onClearGenres,
                        label = { Text(stringResource(R.string.music_genre_filter_all)) }
                    )
                    genres.forEach { genre ->
                        FilterChip(
                            selected = selectedGenres.any { it.equals(genre, ignoreCase = true) },
                            onClick = { onGenreToggle(genre) },
                            label = { Text(genre) }
                        )
                    }
                }
            }

            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.cast_close))
            }
        }
    }
}
