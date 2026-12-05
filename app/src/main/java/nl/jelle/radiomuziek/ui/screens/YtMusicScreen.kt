package nl.jelle.radiomuziek.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.ui.home.HomeBadges
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel
import nl.jelle.radiomuziek.ytmusic.YtHomeItem
import nl.jelle.radiomuziek.ytmusic.YtHomeSection
import nl.jelle.radiomuziek.ytmusic.YtInnerTubeClient
import nl.jelle.radiomuziek.ytmusic.YtThumbnailCache
import nl.jelle.radiomuziek.ytmusic.YtTrack
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/**
 * Kleurpalet rechtstreeks afgeleid van de echte YouTube Music-app (donkere
 * modus): bijna-zwarte achtergrond, donkergrijze pills voor chips/invoer,
 * witte koppen, lichtgrijze subtekst. Rood (#FF0000) is in de bron zelf
 * slechts een klein accent (laadbalk, notificatie-stip) — niet de hoofdkleur
 * van het scherm. Dit palet geldt alleen binnen dit scherm, los van het
 * app-brede Material 3-thema, zodat YouTube Music zich als eigen bron
 * onderscheidt zonder de rest van de app te kleuren.
 */
private val YtBackground = Color(0xFF0F0F0F)
private val YtSurfacePill = Color(0xFF212121)
private val YtSurfacePillLight = Color(0xFF2A2A2A)
private val YtTextPrimary = Color(0xFFFFFFFF)
private val YtTextSecondary = Color(0xFFAAAAAA)
private val YtRed = Color(0xFFFF0000)

/**
 * UI-toestand voor het YouTube Music zoekscherm.
 */
private sealed interface YtSearchUiState {
    data object Idle : YtSearchUiState
    data object Loading : YtSearchUiState
    data class Success(val tracks: List<YtTrack>, val query: String) : YtSearchUiState
    data class Error(val message: String, val lastQuery: String) : YtSearchUiState
}

/**
 * UI-toestand voor de YouTube Music-startpagina (moods/afspeellijsten-carrousels),
 * zichtbaar zolang er niet gezocht wordt.
 */
private sealed interface YtHomeUiState {
    data object Loading : YtHomeUiState
    data class Success(val sections: List<YtHomeSection>) : YtHomeUiState
    data class Error(val message: String) : YtHomeUiState
}

/**
 * UI-toestand voor een geopende afspeellijst/mood-kaart vanaf de startpagina.
 */
private sealed interface YtPlaylistUiState {
    data object Loading : YtPlaylistUiState
    data class Success(val tracks: List<YtTrack>) : YtPlaylistUiState
    data class Error(val message: String) : YtPlaylistUiState
}

/**
 * Zelfstandig Compose-zoekscherm voor YouTube Music, visueel gespiegeld op de
 * echte app: donkere achtergrond, pill-vormige chips/zoekbalk, witte
 * typografie en vierkante albumhoes-achtige thumbnails met lichte afronding.
 *
 * @param onPlayTrack Callback wanneer een nummer wordt geselecteerd voor afspelen.
 * @param onOpenNowPlaying Callback om naar het 'Nu afspelen'-scherm te navigeren.
 * @param modifier Optionele Modifier.
 */
@Composable
fun YtMusicScreen(
    viewModel: MainViewModel,
    onPlayTrack: (YtTrack, List<YtTrack>) -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    var searchQuery by remember { mutableStateOf("") }
    var uiState by remember { mutableStateOf<YtSearchUiState>(YtSearchUiState.Idle) }
    var recentSearches by remember { mutableStateOf<List<String>>(emptyList()) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    var homeState by remember { mutableStateOf<YtHomeUiState>(YtHomeUiState.Loading) }
    var selectedPlaylist by remember { mutableStateOf<YtHomeItem?>(null) }
    var playlistState by remember { mutableStateOf<YtPlaylistUiState>(YtPlaylistUiState.Loading) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val lastPlayedItem by viewModel.lastPlayedItem.collectAsState()
    val favoriteTrackIds by viewModel.favoriteTrackIds.collectAsState()
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = stringResource(HomeBadges.getGreetingResId(hour))

    val shareTrack: (YtTrack) -> Unit = { track ->
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "https://music.youtube.com/watch?v=" + track.videoId + "\n" + track.title + " — " + track.artists,
            )
        }
        context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.share_action)))
    }

    val exampleSearches = remember {
        listOf("Coldplay", "Queen", "Adele", "Stromae", "Daft Punk", "ABBA")
    }

    // Laadt de startpagina (moods/afspeellijsten) één keer bij het openen van
    // dit scherm, net als de "Home"-tab van de echte app.
    LaunchedEffect(Unit) {
        homeState = try {
            val sections = YtInnerTubeClient.getHomeFeed()
            YtHomeUiState.Success(sections)
        } catch (e: Exception) {
            YtHomeUiState.Error(
                e.localizedMessage ?: e.message ?: context.getString(R.string.ytmusic_error_home)
            )
        }
    }

    val openPlaylist: (YtHomeItem) -> Unit = { item ->
        selectedPlaylist = item
        playlistState = YtPlaylistUiState.Loading
        scope.launch(Dispatchers.IO) {
            val result = try {
                YtPlaylistUiState.Success(YtInnerTubeClient.getPlaylistTracks(item.browseId))
            } catch (e: Exception) {
                YtPlaylistUiState.Error(
                    e.localizedMessage ?: e.message ?: context.getString(R.string.ytmusic_error_playlist)
                )
            }
            withContext(Dispatchers.Main) {
                playlistState = result
            }
        }
    }

    val performSearch: (String) -> Unit = { query ->
        val trimmed = query.trim()
        if (trimmed.isNotBlank()) {
            keyboardController?.hide()
            searchJob?.cancel()
            uiState = YtSearchUiState.Loading
            searchJob = scope.launch(Dispatchers.IO) {
                try {
                    val results = YtInnerTubeClient.search(trimmed)
                    withContext(Dispatchers.Main) {
                        recentSearches = (listOf(trimmed) + recentSearches.filterNot {
                            it.equals(trimmed, ignoreCase = true)
                        }).take(8)
                        uiState = YtSearchUiState.Success(results, trimmed)
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        val msg = e.localizedMessage ?: e.message
                            ?: context.getString(R.string.ytmusic_error_search)
                        uiState = YtSearchUiState.Error(msg, trimmed)
                    }
                }
            }
        }
    }

    val openedPlaylist = selectedPlaylist
    if (openedPlaylist != null) {
        YtPlaylistDetailScreen(
            playlist = openedPlaylist,
            state = playlistState,
            favoriteTrackIds = favoriteTrackIds,
            onBack = { selectedPlaylist = null },
            onPlayTrack = onPlayTrack,
            onAddToQueue = { viewModel.addYtTrackToQueue(it) },
            onToggleFavorite = {
                viewModel.toggleFavoriteTrack(YtInnerTubeClient.YT_AUDIO_URI_PREFIX + it.videoId)
            },
            onShare = shareTrack,
            modifier = modifier,
        )
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(YtBackground),
    ) {
        val isWide = maxWidth >= 600.dp
        val hPadding = if (isWide) 32.dp else 16.dp
        val contentMaxWidth = 840.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = contentMaxWidth)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = hPadding, vertical = 12.dp),
            ) {
        // Koptekst in de stijl van de echte app: groot, vet, wit, links uitgelijnd.
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.labelLarge,
                    color = YtTextSecondary,
                )
                Text(
                    text = "YouTube Music",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = YtTextPrimary,
                )
            }
            IconButton(onClick = onOpenNowPlaying) {
                Icon(
                    imageVector = Icons.Default.PlayCircle,
                    contentDescription = stringResource(R.string.nav_now_playing),
                    tint = YtTextPrimary,
                )
            }
        }

        // "Verder luisteren"-kaart: toont het laatst gespeelde item (lokaal
        // model, geen YouTube Music-specifieke data) zodat de gebruiker
        // direct kan hervatten zonder terug te navigeren — zelfde patroon
        // als de bestaande LastPlayedCard op Home, maar ingebed in dit
        // scherm omdat de referentie-layout de resume-kaart boven de moods
        // toont.
        val resumeItem = lastPlayedItem
        if (resumeItem != null && uiState is YtSearchUiState.Idle) {
            YtResumeCard(
                title = resumeItem.title,
                subtitle = resumeItem.subtitle.ifBlank { stringResource(R.string.ytmusic_resume_subtitle) },
                onClick = { viewModel.resumeLastPlayed() },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Pill-vormige zoekbalk: donkergrijze vulling, geen gekleurde rand —
        // exact zoals de zoekbalk/filterchips in de echte app.
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(stringResource(R.string.ytmusic_search_hint), color = YtTextSecondary)
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = YtTextSecondary,
                )
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.ytmusic_clear_search),
                            tint = YtTextSecondary,
                        )
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { performSearch(searchQuery) }),
            shape = RoundedCornerShape(28.dp),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = YtTextPrimary),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = YtSurfacePill,
                unfocusedContainerColor = YtSurfacePill,
                disabledContainerColor = YtSurfacePill,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = YtTextPrimary,
                focusedTextColor = YtTextPrimary,
                unfocusedTextColor = YtTextPrimary,
            ),
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Recente zoekopdrachten als grijze pill-chips (geen kleuraccent).
        if (recentSearches.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (recent in recentSearches) {
                    YtPillChip(
                        label = recent,
                        leadingIcon = Icons.Default.History,
                        onClick = {
                            searchQuery = recent
                            performSearch(recent)
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Toestandsweergave
        when (val state = uiState) {
            is YtSearchUiState.Idle -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 4.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        when (val home = homeState) {
                        is YtHomeUiState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = YtRed,
                                    trackColor = YtSurfacePill,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.ytmusic_loading_home),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = YtTextSecondary,
                                )
                            }
                        }

                        is YtHomeUiState.Error -> {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp),
                                    tint = YtTextSecondary,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.ytmusic_home_failed),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = YtTextSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        is YtHomeUiState.Success -> {
                            val moodSection = home.sections.firstOrNull()
                            val remainingSections = home.sections.drop(1)
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(20.dp),
                                contentPadding = PaddingValues(bottom = 16.dp),
                            ) {
                                if (moodSection != null && moodSection.items.isNotEmpty()) {
                                    item(key = "mood-grid") {
                                        YtMoodGrid(section = moodSection, onItemClick = openPlaylist)
                                    }
                                }
                                items(
                                    items = remainingSections,
                                    key = { it.title.ifBlank { it.hashCode().toString() } },
                                ) { section ->
                                    YtHomeCarousel(section = section, onItemClick = openPlaylist)
                                }
                                item(key = "tools-row") {
                                    YtToolsRow(
                                        onSurpriseMe = {
                                            val all = home.sections.flatMap { it.items }
                                            all.randomOrNull()?.let(openPlaylist)
                                        },
                                        onShuffleFavorites = {
                                            scope.launch(Dispatchers.IO) {
                                                val results = try {
                                                    YtInnerTubeClient.search("favorites")
                                                } catch (_: Exception) {
                                                    emptyList()
                                                }
                                                if (results.isNotEmpty()) {
                                                    withContext(Dispatchers.Main) {
                                                        onPlayTrack(results.random(), results)
                                                    }
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.ytmusic_search_examples),
                        style = MaterialTheme.typography.labelMedium,
                        color = YtTextSecondary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (example in exampleSearches) {
                            YtPillChip(
                                label = example,
                                onClick = {
                                    searchQuery = example
                                    performSearch(example)
                                },
                            )
                        }
                    }
                }
            }

            is YtSearchUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // De enige plek waar het YouTube-rood bewust als accent
                    // terugkomt — net als de rode laadbalk in de echte app.
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = YtRed,
                        trackColor = YtSurfacePill,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.ytmusic_search_tracks_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = YtTextSecondary,
                    )
                }
            }

            is YtSearchUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(YtSurfacePill)
                            .padding(16.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = YtTextSecondary,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = YtTextPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { performSearch(state.lastQuery) },
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = YtTextPrimary,
                                    contentColor = Color.Black,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.ytmusic_retry))
                            }
                        }
                    }
                }
            }

            is YtSearchUiState.Success -> {
                val results = state.tracks
                if (results.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.ytmusic_no_results, state.query),
                            style = MaterialTheme.typography.bodyLarge,
                            color = YtTextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Knop "Alles afspelen": witte pil op donker, net als
                        // de lichte knoppen in de echte app — geen rood vlak.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.ytmusic_results_count, results.size),
                                style = MaterialTheme.typography.labelLarge,
                                color = YtTextSecondary,
                            )
                            Button(
                                onClick = { onPlayTrack(results.first(), results) },
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = YtTextPrimary,
                                    contentColor = Color.Black,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.ytmusic_play_all), fontWeight = FontWeight.SemiBold)
                            }
                        }

                        // Resultatenlijst
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            contentPadding = PaddingValues(bottom = 16.dp),
                        ) {
                            items(
                                items = results,
                                key = { it.videoId },
                            ) { track ->
                                val trackMediaId = YtInnerTubeClient.YT_AUDIO_URI_PREFIX + track.videoId
                                YtTrackListItem(
                                    track = track,
                                    isFavorite = favoriteTrackIds.contains(trackMediaId),
                                    onClick = { onPlayTrack(track, results) },
                                    onAddToQueue = { viewModel.addYtTrackToQueue(track) },
                                    onToggleFavorite = { viewModel.toggleFavoriteTrack(trackMediaId) },
                                    onShare = { shareTrack(track) },
                                )
                            }
                        }
                    }
                }
            }
        }
            }
        }
    }
}

/**
 * Grijze pill-chip in de stijl van de filterchips op de echte YouTube Music
 * startpagina ("Podcasts", "Energise", "Relax"): donkergrijze vulling, witte
 * tekst, geen gekleurde rand.
 */
@Composable
private fun YtPillChip(
    label: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, color = YtTextPrimary) },
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = YtTextSecondary,
                )
            }
        },
        shape = RoundedCornerShape(50),
        colors = AssistChipDefaults.assistChipColors(
            containerColor = YtSurfacePill,
            labelColor = YtTextPrimary,
        ),
        border = null,
    )
}

/**
 * Individueel rij-item voor een YtTrack in de zoekresultaten, als vlakke rij
 * op de donkere achtergrond (geen eigen kaart/surface) — net als de
 * resultatenlijst in de echte app.
 */
@Composable
private fun YtTrackListItem(
    track: YtTrack,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onAddToQueue: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onShare: () -> Unit = {},
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val subtitleText = remember(track.artists, track.album) {
        if (track.album.isNotBlank()) {
            "${track.artists} • ${track.album}"
        } else {
            track.artists
        }
    }

    val durationText = remember(track.durationMs) {
        formatTrackDuration(track.durationMs)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YtThumbnailView(
            url = track.thumbnailUrl,
            contentDescription = track.title,
            modifier = Modifier.size(52.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = YtTextPrimary,
            )
            Text(
                text = subtitleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = YtTextSecondary,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (durationText.isNotEmpty()) {
            Text(
                text = durationText,
                style = MaterialTheme.typography.bodySmall,
                color = YtTextSecondary,
                modifier = Modifier.padding(end = 4.dp),
            )
        }
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = stringResource(R.string.action_play),
            tint = YtTextPrimary,
        )
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.more_options),
                    tint = YtTextSecondary,
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ytmusic_add_to_queue)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onAddToQueue()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (isFavorite) R.string.favorite_remove else R.string.favorite_add
                            )
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleFavorite()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.share_action)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onShare()
                    },
                )
            }
        }
    }
}

/**
 * Thumbnail-afbeelding geladen via [YtThumbnailCache]. Subtiel afgeronde
 * vierkante vorm, zoals de albumhoezen in de echte app (geen cirkel).
 */
@Composable
private fun YtThumbnailView(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    var bitmap by remember(url) { mutableStateOf<Bitmap?>(YtThumbnailCache.get(url)) }

    LaunchedEffect(url) {
        if (bitmap == null && url.isNotBlank()) {
            val loaded = withContext(Dispatchers.IO) {
                YtThumbnailCache.loadThumbnail(url, 112)
            }
            bitmap = loaded
        }
    }

    val currentBitmap = bitmap
    if (currentBitmap != null) {
        Image(
            bitmap = currentBitmap.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier.clip(RoundedCornerShape(6.dp)),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(6.dp))
                .background(YtSurfacePillLight),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = YtTextSecondary,
            )
        }
    }
}

/**
 * "Verder luisteren"-kaart (Fase D-vervolg, referentie-ontwerp van Jelle):
 * horizontale kaart met gradient-art-placeholder, titel/subtekst en een
 * rondeknop om het laatst gespeelde item te hervatten — zelfde data als de
 * bestaande LastPlayedCard op Home, hier ingebed in de YT Music-startpagina.
 */
@Composable
private fun YtResumeCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(YtSurfacePill)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF3A6EA5), Color(0xFF5A2D82)),
                    ),
                ),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = YtTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = YtTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(YtRed),
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = stringResource(R.string.ytmusic_resume_action),
                tint = Color.White,
            )
        }
    }
}

/**
 * Vaste kleurenset voor de mood-tegels, cyclisch toegepast op de echte
 * InnerTube-items van de eerste homefeed-sectie — géén verzonnen moods, de
 * titels/browseIds komen rechtstreeks uit [YtInnerTubeClient.getHomeFeed].
 * Alleen de achtergrondkleuren zijn vast gekozen voor het grid-uiterlijk uit
 * de referentie-mockup.
 */
private val YtMoodTileColors = listOf(
    Color(0xFF3A6EA5), // focus-achtig blauw
    Color(0xFFD9482B), // energie-oranje
    Color(0xFF4F8A6F), // chill-groen
    Color(0xFFC99A2E), // onderweg-geel
    Color(0xFF5A2D82), // donker-paars
    Color(0xFFB5507A), // nostalgie-roze
)

/**
 * Mood-grid (Fase D-vervolg): de eerste sectie uit de echte YouTube Music
 * startpagina getoond als grid van gekleurde tegels i.p.v. een horizontale
 * rij met thumbnails — zelfde visuele taal als de referentie-mockup
 * (`music-home.html`), maar met de daadwerkelijke InnerTube-items (titel +
 * browseId), niet met verzonnen moodnamen.
 */
@Composable
private fun YtMoodGrid(
    section: YtHomeSection,
    onItemClick: (YtHomeItem) -> Unit,
) {
    Column {
        Text(
            text = stringResource(R.string.ytmusic_moods_header),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = YtTextPrimary,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns = max(1, floor(maxWidth / 150.dp).toInt())
            val rows = ceil(section.items.size.toFloat() / columns).toInt()
            val gridHeight = if (rows > 0) (rows * 84 + (rows - 1) * 10).dp else 0.dp
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 140.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(section.items, key = { it.browseId }) { item ->
                    val index = section.items.indexOf(item)
                    YtMoodTile(
                        item = item,
                        color = YtMoodTileColors[index % YtMoodTileColors.size],
                        onClick = { onItemClick(item) },
                    )
                }
            }
        }
    }
}

/**
 * Eén mood-tegel: vlak gekleurd vlak met titel + subtekst, zonder thumbnail —
 * net als de mood-knoppen in de referentie-mockup (`.mood`-klasse).
 */
@Composable
private fun YtMoodTile(
    item: YtHomeItem,
    color: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color)
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Column(modifier = Modifier.align(Alignment.BottomStart)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Onderste actierij (Fase D-vervolg): "Verras me" (speelt een willekeurig
 * item uit de echte homefeed) en "Shuffle geliefde nummers" — zelfde pill-
 * knoppen-stijl als de referentie-mockup (`.chip`/`.chip.main`).
 */
@Composable
private fun YtToolsRow(
    onSurpriseMe: () -> Unit,
    onShuffleFavorites: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AssistChip(
            onClick = onSurpriseMe,
            label = {
                Text(
                    stringResource(R.string.ytmusic_surprise_me),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = Color.White,
                )
            },
            shape = RoundedCornerShape(50),
            colors = AssistChipDefaults.assistChipColors(containerColor = YtRed),
            border = null,
        )
        YtPillChip(
            label = stringResource(R.string.ytmusic_shuffle_favorites),
            leadingIcon = Icons.Default.Shuffle,
            onClick = onShuffleFavorites,
        )
    }
}

/**
 * Formatteert een duur in milliseconden naar "m:ss" of "h:mm:ss".
 */
private fun formatTrackDuration(durationMs: Long): String {
    if (durationMs <= 0L) return ""
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

/**
 * Eén carrousel-sectie van de YouTube Music-startpagina ("Snelle keuzes",
 * mood-afspeellijsten): koptekst + horizontaal scrollbare kaarten met
 * vierkante thumbnail, titel en subtekst — net als in de echte app.
 */
@Composable
private fun YtHomeCarousel(
    section: YtHomeSection,
    onItemClick: (YtHomeItem) -> Unit,
) {
    Column {
        if (section.title.isNotBlank()) {
            Text(
                text = section.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = YtTextPrimary,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                items = section.items,
                key = { it.browseId },
            ) { item ->
                YtHomeItemCard(item = item, onClick = { onItemClick(item) })
            }
        }
    }
}

/**
 * Eén kaart binnen een carrousel: vierkante, licht afgeronde thumbnail (geen
 * cirkel) met titel en subtekst eronder, zoals de "Speed dial"-kaarten in de
 * echte app.
 */
@Composable
private fun YtHomeItemCard(
    item: YtHomeItem,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(140.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        YtThumbnailView(
            url = item.thumbnailUrl,
            contentDescription = item.title,
            modifier = Modifier
                .width(140.dp)
                .height(140.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = YtTextPrimary,
        )
        if (item.subtitle.isNotBlank()) {
            Text(
                text = item.subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = YtTextSecondary,
            )
        }
    }
}

/**
 * Detailweergave van een afspeellijst/mood/mix die vanaf de startpagina is
 * geopend: koptekst met terugknop, "Alles afspelen" en de nummerslijst —
 * dezelfde donkere stijl als het hoofdscherm.
 */
@Composable
private fun YtPlaylistDetailScreen(
    playlist: YtHomeItem,
    state: YtPlaylistUiState,
    favoriteTrackIds: Set<String>,
    onBack: () -> Unit,
    onPlayTrack: (YtTrack, List<YtTrack>) -> Unit,
    onAddToQueue: (YtTrack) -> Unit,
    onToggleFavorite: (YtTrack) -> Unit,
    onShare: (YtTrack) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(YtBackground),
    ) {
        val isWide = maxWidth >= 600.dp
        val hPadding = if (isWide) 32.dp else 16.dp
        val contentMaxWidth = 840.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = contentMaxWidth)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = hPadding, vertical = 12.dp),
            ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = YtTextPrimary,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = YtTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (playlist.subtitle.isNotBlank()) {
                    Text(
                        text = playlist.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = YtTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        when (state) {
            is YtPlaylistUiState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = YtRed,
                        trackColor = YtSurfacePill,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.ytmusic_loading_tracks),
                        style = MaterialTheme.typography.bodyMedium,
                        color = YtTextSecondary,
                    )
                }
            }

            is YtPlaylistUiState.Error -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = YtTextSecondary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = YtTextPrimary,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            is YtPlaylistUiState.Success -> {
                val tracks = state.tracks
                if (tracks.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.ytmusic_empty_playlist),
                            style = MaterialTheme.typography.bodyLarge,
                            color = YtTextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.ytmusic_tracks_count, tracks.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = YtTextSecondary,
                        )
                        Button(
                            onClick = { onPlayTrack(tracks.first(), tracks) },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = YtTextPrimary,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.ytmusic_play_all), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        items(
                            items = tracks,
                            key = { it.videoId },
                        ) { track ->
                            val trackMediaId = YtInnerTubeClient.YT_AUDIO_URI_PREFIX + track.videoId
                            YtTrackListItem(
                                track = track,
                                isFavorite = favoriteTrackIds.contains(trackMediaId),
                                onClick = { onPlayTrack(track, tracks) },
                                onAddToQueue = { onAddToQueue(track) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onShare = { onShare(track) },
                            )
                        }
                    }
                }
            }
        }
            }
        }
    }
}
