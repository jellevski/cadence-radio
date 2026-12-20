package nl.jelle.radiomuziek.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarViewMonth
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import nl.jelle.radiomuziek.R
import androidx.compose.animation.togetherWith
import nl.jelle.radiomuziek.ui.components.MiniPlayerBar
import nl.jelle.radiomuziek.ui.components.PermissionExplanationDialog
import nl.jelle.radiomuziek.ui.home.HomeBadges
import nl.jelle.radiomuziek.ui.screens.EditTrackTagsScreen
import nl.jelle.radiomuziek.ui.screens.EqualizerScreen
import nl.jelle.radiomuziek.ui.screens.HomeScreen
import nl.jelle.radiomuziek.ui.screens.MediaStreamsScreen
import nl.jelle.radiomuziek.ui.screens.MusicHubScreen
import nl.jelle.radiomuziek.ui.screens.MusicScreen
import nl.jelle.radiomuziek.ui.screens.NowPlayingScreen
import nl.jelle.radiomuziek.ui.screens.PersonalizationScreen
import nl.jelle.radiomuziek.ui.screens.PlaylistsScreen
import nl.jelle.radiomuziek.podcast.Podcast
import nl.jelle.radiomuziek.ui.screens.PodcastDetailScreen
import nl.jelle.radiomuziek.ui.screens.PodcastsScreen
import nl.jelle.radiomuziek.ui.screens.ProgrammaGidsScreen
import nl.jelle.radiomuziek.ui.screens.RadioScreen
import nl.jelle.radiomuziek.ui.screens.RecordingsScreen
import nl.jelle.radiomuziek.ui.screens.SettingsScreen
import nl.jelle.radiomuziek.ui.theme.RadioMuziekTheme
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel

enum class NavigationItem(
    val labelResId: Int,
    val icon: ImageVector,
    val isPrimaryTab: Boolean = false
) {
    // Vier primaire tabbladen plus "Meer". Zo blijft de navigatiebalk binnen de
    // Material 3-richtlijn (3-5 destinations) en passen de labels zonder
    // afkapping. Gids, Opnames, Nu speelt en Instellingen zitten in de Meer-sheet.
    HOME(R.string.nav_home, Icons.Default.Home, isPrimaryTab = true),
    RADIO(R.string.nav_radio, Icons.Default.Radio, isPrimaryTab = true),
    PODCASTS(R.string.nav_podcasts, Icons.Default.Podcasts, isPrimaryTab = true),
    MUSIC(R.string.nav_music, Icons.Default.LibraryMusic, isPrimaryTab = true),
    GUIDE(R.string.nav_guide, Icons.Default.CalendarViewMonth),
    NOW_PLAYING(R.string.nav_now_playing, Icons.Default.PlayCircle),
    RECORDINGS(R.string.nav_recordings, Icons.Default.FiberManualRecord),
    SETTINGS(R.string.nav_settings, Icons.Default.Settings);

    companion object {
        val primaryTabs: List<NavigationItem> get() = entries.filter { it.isPrimaryTab }
    }
}

/**
 * Hoofdactiviteit die de Material 3 Jetpack Compose UI configureert met
 * vier navigatiebestemmingen en het beheer van runtime-permissies.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(nl.jelle.radiomuziek.i18n.AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Herplan de nieuwe-afleveringen-checker als er opgeslagen podcasts zijn.
        // De checker is idempotent (cancelt eerst het bestaande alarm).
        val prefsRepo = nl.jelle.radiomuziek.data.PreferencesRepository.getInstance(applicationContext)
        lifecycleScope.launch {
            val saved = prefsRepo.savedPodcastsFlow.first()
            if (saved.isNotEmpty()) {
                nl.jelle.radiomuziek.podcast.PodcastNewEpisodeChecker.schedule(applicationContext)
            }
        }

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val customization by viewModel.customization.collectAsState()
            RadioMuziekTheme(themeMode = themeMode, customization = customization) {
                MainApp(viewModel = viewModel)
            }
        }
    }
}

@UnstableApi
@Composable
fun MainApp(viewModel: MainViewModel) {
    var selectedTab by rememberSaveable { mutableStateOf(NavigationItem.HOME) }
    // Schermen buiten de navigatiebalk openen als overlay bovenop de gekozen tab;
    // back sluit dan alleen de overlay en laat de tab staan.
    var overlayScreen by rememberSaveable { mutableStateOf<NavigationItem?>(null) }
    var showMoreSheet by rememberSaveable { mutableStateOf(false) }
    var showPersonalization by rememberSaveable { mutableStateOf(false) }
    var showPlaylists by rememberSaveable { mutableStateOf(false) }
    val currentItem = overlayScreen ?: selectedTab

    // Starttab uit de personalisatie: één keer toepassen zodra de voorkeuren
    // geladen zijn, daarna niet meer (anders kan de gebruiker niet weg navigeren).
    val customization by viewModel.customization.collectAsState()
    var startTabApplied by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(customization.startTab) {
        if (!startTabApplied) {
            selectedTab = NavigationItem.entries.firstOrNull { it.name == customization.startTab }
                ?: NavigationItem.HOME
            startTabApplied = true
        }
    }

    // "Laatste tab onthouden": de actieve tab meteen als starttab opslaan.
    val prefsContext = androidx.compose.ui.platform.LocalContext.current
    val prefsRepo = remember {
        nl.jelle.radiomuziek.data.PreferencesRepository.getInstance(prefsContext)
    }
    LaunchedEffect(selectedTab, customization.rememberLastTab) {
        if (customization.rememberLastTab && startTabApplied) {
            prefsRepo.setStartTab(selectedTab.name)
        }
    }
    // Houdt de saveable staat (scrollpositie, zoektekst, filters, subtab) per
    // tabblad vast. AnimatedContent haalt het oude scherm uit de compositie; zonder
    // deze holder begon elk tabblad na een wissel weer bovenaan en leeg.
    val tabStateHolder = rememberSaveableStateHolder()
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    var selectedPodcast by remember { mutableStateOf<Podcast?>(null) }
    var showEqualizer by rememberSaveable { mutableStateOf(false) }
    var showMediaStreams by rememberSaveable { mutableStateOf(false) }
    var editingTrackId by rememberSaveable { mutableStateOf<Long?>(null) }
    var recordingsInitialTab by rememberSaveable { mutableStateOf(0) }
    var musicInitialTab by rememberSaveable { mutableStateOf(0) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    val newRecordingsCount by viewModel.newRecordingsCount.collectAsState()

    // Bepaal de vereiste runtime-permissies voor het huidige Android-platform
    val permissionsToRequest = remember {
        val list = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.READ_MEDIA_AUDIO)
            list.add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            list.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            list.add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        list
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val audioGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            results[Manifest.permission.READ_MEDIA_AUDIO] == true
        } else {
            results[Manifest.permission.READ_EXTERNAL_STORAGE] == true
        }
        if (audioGranted) {
            viewModel.loadMusic()
        }
    }

    // Controleer of permissies reeds zijn toegekend
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        val missing = permissionsToRequest.any {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing) {
            showPermissionDialog = true
        }
    }

    if (selectedPodcast != null) {
        BackHandler {
            selectedPodcast = null
        }
        PodcastDetailScreen(
            podcast = selectedPodcast!!,
            viewModel = viewModel,
            onBack = { selectedPodcast = null }
        )
    } else if (showEqualizer) {
        BackHandler {
            showEqualizer = false
        }
        EqualizerScreen(
            viewModel = viewModel,
            onBack = { showEqualizer = false }
        )
    } else if (showMediaStreams) {
        BackHandler {
            showMediaStreams = false
        }
        MediaStreamsScreen(
            viewModel = viewModel,
            onBack = { showMediaStreams = false }
        )
    } else if (showPlaylists) {
        BackHandler {
            showPlaylists = false
        }
        PlaylistsScreen(viewModel = viewModel, onBack = { showPlaylists = false })
    } else if (showPersonalization) {
        BackHandler {
            showPersonalization = false
        }
        PersonalizationScreen(onBack = { showPersonalization = false })
    } else if (editingTrackId != null) {
        BackHandler {
            editingTrackId = null
        }
        EditTrackTagsScreen(
            trackId = editingTrackId!!,
            viewModel = viewModel,
            onBack = { editingTrackId = null }
        )
    } else {
        BackHandler(enabled = currentItem != NavigationItem.HOME) {
            if (overlayScreen != null) {
                overlayScreen = null
            } else {
                selectedTab = NavigationItem.HOME
            }
        }

        val configuration = LocalConfiguration.current
        val isWideScreen = configuration.screenWidthDp >= 600

        val miniPlayerTitle by viewModel.currentTitle.collectAsState()
        val miniPlayerSubtitle by viewModel.currentSubtitle.collectAsState()
        val miniPlayerIsPlaying by viewModel.isPlaying.collectAsState()
        val miniPlayerPositionMs by viewModel.currentPositionMs.collectAsState()
        val miniPlayerDurationMs by viewModel.currentDurationMs.collectAsState()
        val miniPlayerArtwork by viewModel.currentArtworkUri.collectAsState()
        val showMiniPlayer = customization.showMiniPlayer &&
            currentItem != NavigationItem.NOW_PLAYING && miniPlayerTitle.isNotBlank()
        val miniPlayerProgress = if (miniPlayerDurationMs > 0) {
            (miniPlayerPositionMs.toFloat() / miniPlayerDurationMs.toFloat())
        } else {
            0f
        }

        @Composable
        fun MiniPlayer() {
            androidx.compose.animation.AnimatedVisibility(
                visible = showMiniPlayer,
                enter = androidx.compose.animation.slideInVertically { it } + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.slideOutVertically { it } + androidx.compose.animation.fadeOut()
            ) {
                MiniPlayerBar(
                    title = miniPlayerTitle,
                    subtitle = miniPlayerSubtitle,
                    isPlaying = miniPlayerIsPlaying,
                    progress = miniPlayerProgress,
                    albumArtUri = miniPlayerArtwork,
                    onTogglePlayPause = { viewModel.togglePlayPause() },
                    onNext = { viewModel.skipToNext() },
                    onClick = { overlayScreen = NavigationItem.NOW_PLAYING }
                )
            }
        }

        @Composable
        fun NavigationIconContent(item: NavigationItem) {
            if (item == NavigationItem.RECORDINGS && newRecordingsCount > 0) {
                BadgedBox(
                    badge = {
                        Badge {
                            Text(text = HomeBadges.formatBadgeCount(newRecordingsCount))
                        }
                    }
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = stringResource(item.labelResId)
                    )
                }
            } else {
                Icon(
                    imageVector = item.icon,
                    contentDescription = stringResource(item.labelResId)
                )
            }
        }

        @Composable
        fun ActiveScreenContent() {
            androidx.compose.animation.AnimatedContent(
                targetState = currentItem,
                transitionSpec = {
                    if (!customization.animations) {
                        androidx.compose.animation.EnterTransition.None togetherWith
                            androidx.compose.animation.ExitTransition.None
                    } else {
                        (androidx.compose.animation.fadeIn(animationSpec = androidx.compose.animation.core.tween(180)) +
                            androidx.compose.animation.slideInVertically(
                                animationSpec = androidx.compose.animation.core.tween(180),
                                initialOffsetY = { it / 20 }
                            )) togetherWith
                            androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(120))
                    }
                },
                label = "activeScreenTransition"
            ) { screen ->
                tabStateHolder.SaveableStateProvider(screen.name) {
                when (screen) {
                NavigationItem.HOME -> HomeScreen(
                    viewModel = viewModel,
                    onNavigateToRadio = { overlayScreen = null; selectedTab = NavigationItem.RADIO },
                    onNavigateToRecordings = {
                        recordingsInitialTab = 3
                        viewModel.markRecordingsSeen()
                        overlayScreen = NavigationItem.RECORDINGS
                    },
                    onNavigateToMusic = {
                        musicInitialTab = 0
                        overlayScreen = null; selectedTab = NavigationItem.MUSIC
                    },
                    onNavigateToYtMusic = {
                        musicInitialTab = 1
                        overlayScreen = null; selectedTab = NavigationItem.MUSIC
                    },
                    onNavigateToGuide = { overlayScreen = NavigationItem.GUIDE },
                    onNavigateToNowPlaying = { overlayScreen = NavigationItem.NOW_PLAYING },
                    onNavigateToSettings = { overlayScreen = NavigationItem.SETTINGS },
                    onNavigateToEqualizer = { showEqualizer = true },
                    onNavigateToPodcasts = { overlayScreen = null; selectedTab = NavigationItem.PODCASTS }
                )
                NavigationItem.RADIO -> RadioScreen(viewModel = viewModel)
                NavigationItem.PODCASTS -> PodcastsScreen(
                    viewModel = viewModel,
                    onOpenPodcast = { selectedPodcast = it }
                )
                NavigationItem.GUIDE -> ProgrammaGidsScreen(viewModel = viewModel)
                NavigationItem.MUSIC -> MusicHubScreen(
                    viewModel = viewModel,
                    onEditTrack = { track -> editingTrackId = track.id },
                    onOpenNowPlaying = { overlayScreen = NavigationItem.NOW_PLAYING },
                    initialTab = musicInitialTab
                )
                NavigationItem.NOW_PLAYING -> NowPlayingScreen(
                    viewModel = viewModel,
                    onNavigateToEqualizer = { showEqualizer = true },
                    onEditTrack = { trackId -> editingTrackId = trackId }
                )
                NavigationItem.RECORDINGS -> {
                    LaunchedEffect(Unit) {
                        viewModel.markRecordingsSeen()
                    }
                    RecordingsScreen(
                        viewModel = viewModel,
                        initialTab = recordingsInitialTab
                    )
                }
                NavigationItem.SETTINGS -> SettingsScreen(
                    viewModel = viewModel,
                    onNavigateToEqualizer = { showEqualizer = true },
                    onNavigateToMediaStreams = { showMediaStreams = true },
                    onNavigateToPersonalization = { showPersonalization = true },
                    onNavigateToRadio = { overlayScreen = null; selectedTab = NavigationItem.RADIO },
                    onNavigateToRecordings = { tab ->
                        recordingsInitialTab = tab
                        viewModel.markRecordingsSeen()
                        overlayScreen = NavigationItem.RECORDINGS
                    },
                    onNavigateToGuide = { overlayScreen = NavigationItem.GUIDE },
                    onNavigateToMusic = {
                        musicInitialTab = 0
                        overlayScreen = null; selectedTab = NavigationItem.MUSIC
                    },
                    onNavigateToNowPlaying = { overlayScreen = NavigationItem.NOW_PLAYING }
                )
                }
                }
            }
        }

        if (isWideScreen) {
            // Adaptive Material 3 Navigation Rail voor tablets en landschapsmodus.
            // safeDrawingPadding: in landschap zit de systeemnavigatiebalk aan de
            // zijkant en de statusbalk bovenaan; zonder deze padding loopt de
            // inhoud daar onderdoor (telefoon in een autohouder).
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {
                NavigationRail(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    NavigationItem.primaryTabs.forEach { item ->
                        NavigationRailItem(
                            selected = currentItem == item,
                            onClick = {
                                if (customization.hapticFeedback) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                overlayScreen = null
                                selectedTab = item
                            },
                            alwaysShowLabel = customization.showNavLabels,
                            icon = { NavigationIconContent(item) },
                            label = {
                                Text(
                                    text = stringResource(item.labelResId),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                    NavigationRailItem(
                        selected = overlayScreen != null,
                        onClick = { showMoreSheet = true },
                        alwaysShowLabel = customization.showNavLabels,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.MoreHoriz,
                                contentDescription = stringResource(R.string.nav_more)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.nav_more),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                            ActiveScreenContent()
                        }
                        MiniPlayer()
                    }
                }
            }
        } else {
            // Standaard Material 3 Navigation Bar onderaan
            Scaffold(
                bottomBar = {
                    Column {
                        MiniPlayer()
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            NavigationItem.primaryTabs.forEach { item ->
                                NavigationBarItem(
                                    selected = currentItem == item,
                                    onClick = {
                                        if (customization.hapticFeedback) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        overlayScreen = null
                                        selectedTab = item
                                    },
                                    alwaysShowLabel = customization.showNavLabels,
                                    icon = { NavigationIconContent(item) },
                                    label = {
                                        Text(
                                            text = stringResource(item.labelResId),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            NavigationBarItem(
                                selected = overlayScreen != null,
                                onClick = { showMoreSheet = true },
                                alwaysShowLabel = customization.showNavLabels,
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.MoreHoriz,
                                        contentDescription = stringResource(R.string.nav_more)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.nav_more),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ActiveScreenContent()
                }
            }
        }
    }

    if (showMoreSheet) {
        MoreSheet(
            newRecordingsCount = newRecordingsCount,
            onOpenPlaylists = {
                showMoreSheet = false
                showPlaylists = true
            },
            onDismiss = { showMoreSheet = false },
            onSelect = { item ->
                showMoreSheet = false
                if (item == NavigationItem.RECORDINGS) {
                    recordingsInitialTab = 0
                    viewModel.markRecordingsSeen()
                }
                overlayScreen = item
            }
        )
    }

    if (showPermissionDialog) {
        PermissionExplanationDialog(
            title = stringResource(R.string.permission_audio_title),
            description = stringResource(R.string.permission_audio_desc),
            onConfirm = {
                showPermissionDialog = false
                permissionLauncher.launch(permissionsToRequest.toTypedArray())
            },
            onDismiss = {
                showPermissionDialog = false
            }
        )
    }
}

/**
 * "Meer"-sheet met de schermen die niet in de navigatiebalk passen. Houdt de
 * balk op vier tabbladen plus Meer, zodat elk label leesbaar blijft.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoreSheet(
    newRecordingsCount: Int,
    onOpenPlaylists: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (NavigationItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Text(
                text = stringResource(R.string.more_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
            )
            ListItem(
                headlineContent = { Text(text = stringResource(R.string.playlists_title)) },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Default.PlaylistPlay,
                        contentDescription = null
                    )
                },
                modifier = Modifier.clickable { onOpenPlaylists() }
            )
            listOf(
                NavigationItem.GUIDE,
                NavigationItem.RECORDINGS,
                NavigationItem.NOW_PLAYING,
                NavigationItem.SETTINGS
            ).forEach { item ->
                ListItem(
                    headlineContent = { Text(text = stringResource(item.labelResId)) },
                    leadingContent = {
                        Icon(imageVector = item.icon, contentDescription = null)
                    },
                    trailingContent = if (item == NavigationItem.RECORDINGS && newRecordingsCount > 0) {
                        { Badge { Text(text = HomeBadges.formatBadgeCount(newRecordingsCount)) } }
                    } else {
                        null
                    },
                    modifier = Modifier.clickable { onSelect(item) }
                )
            }
        }
    }
}
