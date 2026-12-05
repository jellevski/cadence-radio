package nl.jelle.radiomuziek.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.mediarouter.app.MediaRouteButton
import nl.jelle.radiomuziek.ui.components.QueueBottomSheet
import com.google.android.gms.cast.framework.CastButtonFactory
import kotlinx.coroutines.launch
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.ui.theme.LocalCustomization
import nl.jelle.radiomuziek.cast.CastAvailability
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.model.MediaType
import nl.jelle.radiomuziek.model.RepeatState
import nl.jelle.radiomuziek.model.NowPlayingStyle
import nl.jelle.radiomuziek.ui.components.AlbumArtImage
import nl.jelle.radiomuziek.ui.viewmodel.MainViewModel
import nl.jelle.radiomuziek.util.ShareUtils
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

// ─── Premium Aurora Color Palette ─────────────────────────────────────────────
// Deep night-sky tones with soft cyan/green aurora glow, matching the app theme.
private val AuroraDeepNavy = Color(0xFF07080E)
private val AuroraDarkIndigo = Color(0xFF0D1020)
private val AuroraMidnight = Color(0xFF111428)
private val AuroraGlowCyan = Color(0xFF4CE0B7)      // matches theme primary
private val AuroraGlowTeal = Color(0xFF2BB89A)
private val AuroraGlowBlue = Color(0xFF7DD5E8)       // matches theme tertiary
private val AuroraGlowViolet = Color(0xFF6E5FCC)
private val AuroraSoftWhite = Color(0xFFE8EBF0)
private val AuroraDimText = Color(0xFF8A94A8)
private val AuroraErrorRed = Color(0xFFFF6B6B)
private val AuroraRecordingRed = Color(0xFFFF4C5E)
private val AuroraCardSurface = Color(0xFF151830)

/**
 * Kleuren van het Nu-speelt-scherm per stijl.
 *
 * Aurora heeft een donker navy-doek en gebruikt de vaste lichte Aurora-tinten.
 * Studio en Minimal liggen op het thema-oppervlak (in licht thema bijna wit);
 * de Aurora-tinten halen daar maar 1,1:1 contrast, dus die twee stijlen krijgen
 * de themakleuren. Bewust één object in plaats van vier losse locals: deze
 * composable zit tegen de bytecode-verifier-limiet aan (VerifyError bij te veel
 * registers), dus het aantal locals telt hier.
 */
@Immutable
private data class NowPlayingPalette(
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val cardSurface: Color
)

@Composable
private fun nowPlayingPalette(style: NowPlayingStyle): NowPlayingPalette {
    return if (style == NowPlayingStyle.AURORA) {
        NowPlayingPalette(
            textPrimary = AuroraSoftWhite,
            textSecondary = AuroraDimText,
            accent = AuroraGlowCyan,
            cardSurface = AuroraCardSurface.copy(alpha = 0.92f)
        )
    } else {
        NowPlayingPalette(
            textPrimary = MaterialTheme.colorScheme.onBackground,
            textSecondary = MaterialTheme.colorScheme.onSurfaceVariant,
            accent = MaterialTheme.colorScheme.primary,
            cardSurface = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }
}

/**
 * Nu-speelt scherm met grote albumhoes, titel/artiest, voortgangsbalk, seek (alleen bij muziek),
 * shuffle/repeat knoppen en slaaptimer (15/30/60 min).
 * Premium audio-ervaring met donkere aurora-uitstraling, zachte gloed en subtiele animaties.
 * Voldoet aan functionele eis 7.
 */
@UnstableApi
@Composable
fun NowPlayingScreen(
    viewModel: MainViewModel,
    onNavigateToEqualizer: () -> Unit = {},
    onEditTrack: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentTitle by viewModel.currentTitle.collectAsState()
    val currentSubtitle by viewModel.currentSubtitle.collectAsState()
    val currentMediaId by viewModel.currentMediaId.collectAsState()
    val currentArtworkUri by viewModel.currentArtworkUri.collectAsState()
    val showMetadataArtwork by viewModel.showMetadataArtwork.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isBuffering by viewModel.isBuffering.collectAsState()
    val currentPositionMs by viewModel.currentPositionMs.collectAsState()
    val currentDurationMs by viewModel.currentDurationMs.collectAsState()
    val currentMediaType by viewModel.currentMediaType.collectAsState()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsState()
    val repeatState by viewModel.repeatState.collectAsState()
    val sleepTimerState by viewModel.sleepTimerState.collectAsState()
    val castDeviceName by viewModel.castDeviceName.collectAsState()
    val isFavorite by viewModel.isCurrentMediaFavorite.collectAsState()
    val recordedFiles by viewModel.recordedFiles.collectAsState()
    val isCastAvailable = viewModel.isCastAvailable
    val radioErrorMessage by viewModel.radioErrorMessage.collectAsState()
    val activeRecordingState by viewModel.activeRecordingState.collectAsState()
    val nowPlayingStyle by viewModel.nowPlayingStyle.collectAsState()
    val nowPlayingAnimation by viewModel.nowPlayingAnimation.collectAsState()

    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var playerPanel by rememberSaveable { mutableStateOf(0) }
    var userDraggingSlider by remember { mutableStateOf(false) }
    var draggedPositionMs by remember { mutableFloatStateOf(0f) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val hasActiveMedia = currentTitle.isNotEmpty()
    val isRadio = currentMediaType == MediaType.RADIO

    // Minimal heeft geen tab-laag om playerPanel=1 te bereiken, maar een eerder
    // bewaarde staat (rememberSaveable) kan nog op 1 staan bij het wisselen van
    // stijl — reset expliciet zodat de AnimatedContent nooit een paneel toont
    // zonder bijbehorende tab.
    LaunchedEffect(nowPlayingStyle) {
        if (nowPlayingStyle == NowPlayingStyle.MINIMAL) {
            playerPanel = 0
        }
    }

    // ─── Slow aurora background animation ─────────────────────────────────────
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")
    val auroraPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auroraPhase"
    )

    // Gentle breathing scale for the glow orbs (very subtle: 0.92..1.08)
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathScale"
    )

    val playerBackground = when (nowPlayingStyle) {
        NowPlayingStyle.AURORA -> AuroraDeepNavy
        NowPlayingStyle.STUDIO -> MaterialTheme.colorScheme.surface
        NowPlayingStyle.MINIMAL -> MaterialTheme.colorScheme.background
    }
    val palette = nowPlayingPalette(nowPlayingStyle)
    val playerAccent = palette.accent

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(playerBackground)
    ) {
        // ── Animated aurora glow backdrop ──────────────────────────────────────
        // Two large, softly blurred gradient circles that drift slowly, creating
        // the illusion of a living northern-lights sky. Using drawBehind keeps
        // this off the main composition tree and avoids extra recompositions.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    if (nowPlayingStyle != NowPlayingStyle.AURORA) return@drawBehind
                    val angle = (if (nowPlayingAnimation) auroraPhase else 0f) * 2f * Math.PI.toFloat()

                    // Primary cyan/teal orb — drifts in upper-left quadrant
                    val orbX1 = w * (0.25f + 0.12f * cos(angle))
                    val orbY1 = h * (0.18f + 0.06f * sin(angle * 0.7f))
                    val radius1 = w * 0.55f * if (nowPlayingAnimation) breathScale else 1f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AuroraGlowCyan.copy(alpha = 0.10f),
                                AuroraGlowTeal.copy(alpha = 0.04f),
                                Color.Transparent
                            ),
                            center = Offset(orbX1, orbY1),
                            radius = radius1
                        ),
                        radius = radius1,
                        center = Offset(orbX1, orbY1)
                    )

                    // Secondary blue/violet orb — drifts in lower-right quadrant
                    val orbX2 = w * (0.78f + 0.10f * sin(angle * 1.3f))
                    val orbY2 = h * (0.72f + 0.08f * cos(angle * 0.9f))
                    val radius2 = w * 0.50f * if (nowPlayingAnimation) (2f - breathScale) else 1f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AuroraGlowBlue.copy(alpha = 0.07f),
                                AuroraGlowViolet.copy(alpha = 0.03f),
                                Color.Transparent
                            ),
                            center = Offset(orbX2, orbY2),
                            radius = radius2
                        ),
                        radius = radius2,
                        center = Offset(orbX2, orbY2)
                    )
                }
        )

        // ── Scrollable content ────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {

            // ══════════════════════════════════════════════════════════════════
            //  TOP SECTION: Status indicators + quick-action icons
            // ══════════════════════════════════════════════════════════════════
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // ── Live / Podcast / Music type badge ──────────────────────
                    if (hasActiveMedia) {
                        AuroraTypeBadge(
                            mediaType = currentMediaType ?: MediaType.RADIO,
                            isPlaying = isPlaying,
                            isBuffering = isBuffering,
                            isAurora = nowPlayingStyle == NowPlayingStyle.AURORA
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    // ── Quick-action row ──────────────────────────────────────
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Equalizer
                        IconButton(onClick = onNavigateToEqualizer) {
                            Icon(
                                imageVector = Icons.Default.Equalizer,
                                contentDescription = stringResource(R.string.equalizer_title),
                                tint = palette.textSecondary
                            )
                        }

                        // Favoriet
                        if (hasActiveMedia) {
                            IconButton(onClick = { viewModel.toggleCurrentMediaFavorite() }) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = stringResource(
                                        if (isFavorite) R.string.favorite_remove else R.string.favorite_add
                                    ),
                                    tint = if (isFavorite) playerAccent else palette.textSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        // Delen
                        if (hasActiveMedia) {
                            IconButton(onClick = {
                                if (isRadio) {
                                    val station = currentMediaId?.let { RadioCatalog.findById(it) }
                                        ?: RadioCatalog.findByName(currentTitle)
                                    if (station != null) {
                                        val track = if (currentTitle != station.name && currentTitle.isNotBlank()) {
                                            currentTitle
                                        } else if (currentSubtitle.isNotBlank() && currentSubtitle != station.description) {
                                            currentSubtitle
                                        } else null
                                        ShareUtils.shareRadioStation(context, station, track)
                                    } else {
                                        ShareUtils.shareStationText(
                                            context = context,
                                            stationName = currentTitle,
                                            description = currentSubtitle.takeIf { it.isNotBlank() }
                                        )
                                    }
                                } else {
                                    val rec = recordedFiles.find { it.id == currentMediaId || it.uriString == currentMediaId }
                                    if (rec != null) {
                                        ShareUtils.shareRecordedFile(context, rec)
                                    } else {
                                        ShareUtils.shareTrack(
                                            context = context,
                                            trackTitle = currentTitle,
                                            trackArtist = currentSubtitle,
                                            uriString = currentMediaId
                                        )
                                    }
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = stringResource(R.string.share_action),
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        // Metadata bewerken (lokaal nummer)
                        if (hasActiveMedia && !isRadio) {
                            val trackId = currentMediaId?.toLongOrNull()
                            if (trackId != null) {
                                IconButton(onClick = { onEditTrack(trackId) }) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.edit_tags_menu_action),
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        // Cast
                        if (isCastAvailable) {
                            val ctx = LocalContext.current
                            var showCastDialog by remember { mutableStateOf(false) }
                            var routes by remember { mutableStateOf(CastAvailability.availableRoutes(ctx)) }

                            IconButton(onClick = {
                                routes = CastAvailability.availableRoutes(ctx)
                                showCastDialog = true
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Cast,
                                    contentDescription = stringResource(R.string.cast_action),
                                    tint = if (castDeviceName != null) playerAccent else palette.textSecondary
                                )
                            }

                            if (showCastDialog) {
                                AlertDialog(
                                    onDismissRequest = { showCastDialog = false },
                                    title = { Text(stringResource(R.string.cast_dialog_title)) },
                                    text = {
                                        Column {
                                            Text(
                                                text = stringResource(R.string.cast_dialog_hint),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            if (routes.isEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.cast_no_devices),
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            } else {
                                                routes.forEach { route ->
                                                    TextButton(onClick = {
                                                        CastAvailability.selectRoute(ctx, route)
                                                        showCastDialog = false
                                                    }) {
                                                        Text(route.name?.toString() ?: stringResource(R.string.cast_unknown_device))
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(onClick = { showCastDialog = false }) {
                                            Text(stringResource(R.string.cast_close))
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // ── Cast connected banner ─────────────────────────────────────
                if (castDeviceName != null) {
                    Text(
                        text = stringResource(R.string.cast_connected_to, castDeviceName ?: ""),
                        style = MaterialTheme.typography.labelMedium,
                        color = playerAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                // ── Recording active indicator ────────────────────────────────
                if (activeRecordingState.isRecording) {
                    AuroraRecordingBadge(stationName = activeRecordingState.stationName, isAurora = nowPlayingStyle == NowPlayingStyle.AURORA)
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // ── Error message display ─────────────────────────────────────
                if (radioErrorMessage != null && isRadio) {
                    AuroraErrorBanner(message = radioErrorMessage ?: "", isAurora = nowPlayingStyle == NowPlayingStyle.AURORA)
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Spacer(modifier = Modifier.height(8.dp))

                // ══════════════════════════════════════════════════════════════
                //  ALBUM ART / STATION ZONE  — dominant visual element
                // ══════════════════════════════════════════════════════════════
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (nowPlayingStyle == NowPlayingStyle.MINIMAL) 0.55f else 0.88f)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    // Soft glow shadow behind the card — alleen Aurora: Studio en Minimal
                    // laten dit decoratieve element expliciet weg (structureel verschil,
                    // niet alleen kleur) zodat de drie stijlen ook in een uiautomator-dump
                    // zonder kleurinfo van elkaar te onderscheiden zijn.
                    if (nowPlayingStyle == NowPlayingStyle.AURORA) {
                        val glowColor by animateColorAsState(
                            targetValue = if (isPlaying)                                playerAccent.copy(alpha = 0.18f)
                            else AuroraGlowBlue.copy(alpha = 0.08f),
                            animationSpec = tween(800),
                            label = "cardGlow"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { scaleX = 1.06f; scaleY = 1.06f }
                                .blur(32.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(glowColor)
                        )
                    }

                    // The actual art card — per stijl een andere vorm/elevatie:
                    // Aurora = sterk afgeronde vlakke kaart met gloed; Studio = rechte
                    // hoeken met een zichtbare harde schaduw (rustig/contrastrijk);
                    // Minimal = subtiel afgerond, geen elevatie, geen decoratie.
                    val artShape = when (nowPlayingStyle) {
                        NowPlayingStyle.AURORA -> RoundedCornerShape(24.dp)
                        NowPlayingStyle.STUDIO -> RoundedCornerShape(2.dp)
                        NowPlayingStyle.MINIMAL -> RoundedCornerShape(12.dp)
                    }
                    val artElevation = when (nowPlayingStyle) {
                        NowPlayingStyle.AURORA -> 0.dp
                        NowPlayingStyle.STUDIO -> 10.dp
                        NowPlayingStyle.MINIMAL -> 0.dp
                    }
                    val artSurfaceColor = when (nowPlayingStyle) {
                        NowPlayingStyle.AURORA -> AuroraCardSurface
                        NowPlayingStyle.STUDIO -> MaterialTheme.colorScheme.surfaceVariant
                        NowPlayingStyle.MINIMAL -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    Card(
                        modifier = Modifier.fillMaxSize(),
                        shape = artShape,
                        elevation = CardDefaults.cardElevation(defaultElevation = artElevation),
                        colors = CardDefaults.cardColors(containerColor = artSurfaceColor)
                    ) {
                        if (isRadio) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                AuroraMidnight,
                                                AuroraDarkIndigo
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                // Subtle pulsing radio icon when playing
                                val iconAlpha by infiniteTransition.animateFloat(
                                    initialValue = 0.5f,
                                    targetValue = if (isPlaying) 0.85f else 0.5f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(2000, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "radioIconPulse"
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Radio,
                                        contentDescription = null,
                                        tint = playerAccent.copy(alpha = iconAlpha),
                                        modifier = Modifier.size(82.dp)
                                    )
                                    Spacer(modifier = Modifier.height(18.dp))
                                    LiveWaveform(
                                        isPlaying = isPlaying,
                                        accent = playerAccent,
                                        modifier = Modifier.fillMaxWidth(0.72f)
                                    )
                                }
                            }
                        } else {
                            AlbumArtImage(
                                albumArtUri = if (showMetadataArtwork) currentArtworkUri else null,
                                modifier = Modifier.fillMaxSize(),
                                placeholderIcon = {
                                    Icon(
                                        imageVector = if (currentMediaType == MediaType.PODCAST) Icons.Default.Podcasts else Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(96.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Metrolist-geïnspireerde contextlaag: de gebruiker wisselt tussen
            // de speler en context zonder de afspeelstatus te verliezen.
            // Minimal laat deze laag expliciet weg ("alleen de essentiële
            // bedieningselementen zichtbaar") — dat is het structurele verschil
            // t.o.v. Aurora/Studio, niet alleen een kleurkeuze.
            if (nowPlayingStyle != NowPlayingStyle.MINIMAL) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(if (nowPlayingStyle == NowPlayingStyle.STUDIO) 4.dp else 18.dp))
                    .background(
                        if (nowPlayingStyle == NowPlayingStyle.STUDIO) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            AuroraMidnight.copy(alpha = 0.72f)
                        }
                    )
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(stringResource(R.string.nowplaying_tab_player), if (isRadio) stringResource(R.string.nowplaying_tab_station) else stringResource(R.string.nowplaying_tab_details)).forEachIndexed { index, label ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { playerPanel = index },
                        color = if (playerPanel == index) playerAccent.copy(alpha = 0.22f) else Color.Transparent,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = label,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (playerPanel == index) palette.textPrimary else palette.textSecondary,
                            fontWeight = if (playerPanel == index) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
            }
            }

            AnimatedContent(
                targetState = playerPanel,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label = "playerPanel"
            ) { panel ->
                if (panel == 1 && hasActiveMedia) {
                    val station = currentMediaId?.let { RadioCatalog.findById(it) }
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.cardSurface)
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isRadio) stringResource(R.string.nowplaying_tab_station) else stringResource(R.string.nowplaying_tab_details),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (isRadio) station?.description ?: currentSubtitle else currentSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isRadio && station != null) {
                                Text(
                                    text = station.tags.joinToString("  •  ").ifBlank { "Live radio" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = playerAccent
                                )
                            }
                        }
                    }
                }
            }

            // ══════════════════════════════════════════════════════════════════
            //  METADATA: Title, Subtitle, Buffering, Wishlist
            // ══════════════════════════════════════════════════════════════════
            val displayTitle = if (hasActiveMedia) {
                if (!showMetadataArtwork && isRadio) {
                    RadioCatalog.findById(currentMediaId ?: "")?.name ?: currentTitle
                } else {
                    currentTitle
                }
            } else {
                stringResource(R.string.now_playing_empty)
            }

            val displaySubtitle = if (hasActiveMedia) {
                if (!showMetadataArtwork && isRadio) {
                    ""
                } else {
                    currentSubtitle
                }
            } else {
                stringResource(R.string.now_playing_select_prompt)
            }

            NowPlayingMetadata(
                displayTitle = displayTitle,
                displaySubtitle = displaySubtitle,
                isBuffering = isBuffering,
                showWishlistChip = isRadio && hasActiveMedia && isPlaying,
                isAurora = nowPlayingStyle == NowPlayingStyle.AURORA,
                palette = palette,
                accent = playerAccent,
                onAddToWishlist = {
                    val added = viewModel.addCurrentPlayingToWishlist()
                    if (added != null) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.wishlist_added_from_now_playing, added)
                            )
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ══════════════════════════════════════════════════════════════════
            //  PROGRESS BAR / SEEK
            // ══════════════════════════════════════════════════════════════════
            NowPlayingProgress(
                isRadio = isRadio,
                positionMs = currentPositionMs,
                durationMs = currentDurationMs,
                isDragging = userDraggingSlider,
                dragPositionMs = draggedPositionMs,
                seekEnabled = hasActiveMedia && currentDurationMs > 0,
                accent = playerAccent,
                palette = palette,
                onDrag = {
                    userDraggingSlider = true
                    draggedPositionMs = it
                },
                onDragFinished = { pos ->
                    viewModel.seekTo(pos.toLong())
                    userDraggingSlider = false
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // ══════════════════════════════════════════════════════════════════
            //  PRIMARY CONTROLS: Previous, Play/Pause, Next
            // ══════════════════════════════════════════════════════════════════
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.skipToPrevious() },
                    enabled = hasActiveMedia && !isRadio,
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = stringResource(R.string.action_previous),
                        modifier = Modifier.size(36.dp),
                        tint = if (hasActiveMedia && !isRadio) palette.textPrimary
                        else palette.textSecondary.copy(alpha = 0.35f)
                    )
                }

                // ── Dominant play/pause button with aurora glow ───────────────
                Box(contentAlignment = Alignment.Center) {
                    // Soft glow ring behind the button
                    val playGlowAlpha by infiniteTransition.animateFloat(
                        initialValue = 0.12f,
                        targetValue = if (isPlaying) 0.28f else 0.12f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2500, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "playGlow"
                    )
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .blur(16.dp)
                            .clip(CircleShape)
                            .background(AuroraGlowCyan.copy(alpha = playGlowAlpha))
                    )

                    FilledIconButton(
                        onClick = { viewModel.togglePlayPause() },
                        enabled = hasActiveMedia,
                        modifier = Modifier.size(76.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = AuroraGlowCyan,
                            contentColor = AuroraDeepNavy,
                            disabledContainerColor = AuroraMidnight,
                            disabledContentColor = AuroraDimText.copy(alpha = 0.4f)
                        )
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_play),
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }

                IconButton(
                    onClick = { viewModel.skipToNext() },
                    enabled = hasActiveMedia && !isRadio,
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = stringResource(R.string.action_next),
                        modifier = Modifier.size(36.dp),
                        tint = if (hasActiveMedia && !isRadio) palette.textPrimary
                        else palette.textSecondary.copy(alpha = 0.35f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ══════════════════════════════════════════════════════════════════
            //  SECONDARY CONTROLS: Shuffle, Repeat, Sleep Timer
            // ══════════════════════════════════════════════════════════════════
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shuffle (alleen bij muziek)
                IconButton(
                    onClick = { viewModel.toggleShuffle() },
                    enabled = hasActiveMedia && !isRadio
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = stringResource(R.string.action_shuffle),
                        tint = if (isShuffleEnabled) playerAccent else palette.textSecondary
                    )
                }

                // Repeat (alleen bij muziek)
                IconButton(
                    onClick = { viewModel.toggleRepeat() },
                    enabled = hasActiveMedia && !isRadio
                ) {
                    val icon = if (repeatState == RepeatState.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat
                    val tint = if (repeatState != RepeatState.OFF) playerAccent else palette.textSecondary
                    Icon(
                        imageVector = icon,
                        contentDescription = stringResource(R.string.action_repeat),
                        tint = tint
                    )
                }

                // Wachtrij (Fase C1)
                if (hasActiveMedia && !isRadio) {
                    var showQueueSheet by remember { mutableStateOf(false) }
                    IconButton(onClick = { showQueueSheet = true }) {
                        Icon(
                            imageVector = Icons.Default.QueueMusic,
                            contentDescription = stringResource(R.string.queue_open),
                            tint = palette.textSecondary
                        )
                    }
                    if (showQueueSheet) {
                        val queue by viewModel.currentQueue.collectAsState()
                        QueueBottomSheet(
                            queue = queue,
                            onDismiss = { showQueueSheet = false },
                            onMove = { from, to -> viewModel.moveQueueItem(from, to) },
                            onRemove = { index -> viewModel.removeQueueItem(index) },
                            onPlayNow = { index -> viewModel.playQueueItem(index) }
                        )
                    }
                }

                // Slaaptimer
                IconButton(
                    onClick = { showSleepTimerDialog = true }
                ) {
                    Icon(
                        imageVector = if (sleepTimerState.isActive) Icons.Default.Timer else Icons.Default.Bedtime,
                        contentDescription = stringResource(R.string.sleep_timer),
                        tint = if (sleepTimerState.isActive) playerAccent else palette.textSecondary
                    )
                }
            }

            // Sleep timer remaining label
            if (sleepTimerState.isActive) {
                Text(
                    text = stringResource(R.string.sleep_timer_active, sleepTimerState.remainingMinutes),
                    style = MaterialTheme.typography.labelMedium,
                    color = playerAccent,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Bottom spacer for scroll room
            Spacer(modifier = Modifier.height(16.dp))
        }

        // ── Snackbar ──────────────────────────────────────────────────────────
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }

    // ── Sleep Timer Dialog ─────────────────────────────────────────────────────
    if (showSleepTimerDialog) {
        SleepTimerDialog(
            isActive = sleepTimerState.isActive,
            defaultMinutes = LocalCustomization.current.sleepTimerDefaultMinutes,
            onSelectMinutes = { minutes ->
                viewModel.setSleepTimer(minutes)
                showSleepTimerDialog = false
            },
            onCancelTimer = {
                viewModel.cancelSleepTimer()
                showSleepTimerDialog = false
            },
            onDismiss = { showSleepTimerDialog = false }
        )
    }
}


// ═══════════════════════════════════════════════════════════════════════════════
//  PRIVATE COMPOSABLE HELPERS — Aurora-styled sub-components
// ═══════════════════════════════════════════════════════════════════════════════

/** Duidelijk zichtbare live-visualizer voor radio. */
@Composable
private fun LiveWaveform(
    isPlaying: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "liveWaveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = Math.PI.toFloat() * 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "liveWaveformPhase"
    )
    Box(
        modifier = modifier
            .height(64.dp)
            .drawBehind {
                val barCount = 18
                val gap = size.width / (barCount * 3f)
                val barWidth = gap * 2f
                repeat(barCount) { index ->
                    val wave = if (isPlaying) {
                        (sin(phase * 1.7f + index * 0.72f) + 1f) / 2f
                    } else 0.12f
                    val barHeight = size.height * (0.18f + wave * 0.82f)
                    val x = index * (barWidth + gap)
                    drawRoundRect(
                        color = accent.copy(alpha = 0.35f + wave * 0.65f),
                        topLeft = Offset(x, (size.height - barHeight) / 2f),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }
    )
}

/**
 * Animated type badge with pulsing live dot for radio.
 */
@Composable
private fun AuroraTypeBadge(
    mediaType: MediaType,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isAurora: Boolean = true
) {
    val chipSurface = if (isAurora) AuroraMidnight.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceContainerHigh
    val chipAccent = if (isAurora) AuroraGlowCyan else MaterialTheme.colorScheme.primary
    val chipText = if (isAurora) AuroraSoftWhite else MaterialTheme.colorScheme.onSurface

    val label = when (mediaType) {
        MediaType.RADIO -> stringResource(R.string.radio_live_indicator)
        MediaType.PODCAST -> stringResource(R.string.podcast_indicator)
        else -> stringResource(R.string.music_title)
    }
    val icon = when (mediaType) {
        MediaType.RADIO -> Icons.Default.Radio
        MediaType.PODCAST -> Icons.Default.Podcasts
        else -> Icons.Default.MusicNote
    }

    // Pulsing alpha for the live dot
    val infiniteTransition = rememberInfiniteTransition(label = "livePulse")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liveDotAlpha"
    )

    val badgeDescription = when (mediaType) {
        MediaType.RADIO -> if (isPlaying) "$label — live" else label
        else -> label
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(chipSurface)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics { contentDescription = badgeDescription },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Pulsing live dot for radio
        if (mediaType == MediaType.RADIO && isPlaying && !isBuffering) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .graphicsLayer { alpha = dotAlpha }
                    .clip(CircleShape)
                    .background(chipAccent)
            )
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = chipAccent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = chipText,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Pulsing buffering indicator with text.
 */
@Composable
private fun AuroraBufferingIndicator(isAurora: Boolean = true) {
    val chipSurface = if (isAurora) AuroraMidnight.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceContainerHigh
    val chipAccent = if (isAurora) AuroraGlowBlue else MaterialTheme.colorScheme.primary
    val infiniteTransition = rememberInfiniteTransition(label = "buffering")
    val bufferAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bufferAlpha"
    )

    val bufferingLabel = stringResource(R.string.radio_buffering)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(chipSurface)
            .padding(horizontal = 14.dp, vertical = 5.dp)
            .semantics { contentDescription = bufferingLabel },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Three small dots that pulse
        repeat(3) { i ->
            val delay = i * 200
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, delayMillis = delay, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bufferDot$i"
            )
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .graphicsLayer { this.alpha = alpha }
                    .clip(CircleShape)
                    .background(chipAccent)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.radio_buffering),
            style = MaterialTheme.typography.labelSmall,
            color = chipAccent.copy(alpha = bufferAlpha),
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Recording active badge with pulsing red dot.
 */
@Composable
private fun AuroraRecordingBadge(stationName: String, isAurora: Boolean = true) {
    val infiniteTransition = rememberInfiniteTransition(label = "recPulse")
    val recDotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "recDotAlpha"
    )

    val recColor = if (isAurora) AuroraRecordingRed else MaterialTheme.colorScheme.error
    val description = stringResource(R.string.recordings_active_badge_desc, stationName)

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(recColor.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.FiberManualRecord,
            contentDescription = null,
            tint = recColor.copy(alpha = recDotAlpha),
            modifier = Modifier.size(10.dp)
        )
        Text(
            text = if (stationName.isNotBlank()) {
                stringResource(R.string.recordings_notification_title, stationName)
            } else {
                stringResource(R.string.recordings_active_badge)
            },
            style = MaterialTheme.typography.labelSmall,
            color = recColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Error banner for radio stream failures.
 */
@Composable
private fun AuroraErrorBanner(message: String, isAurora: Boolean = true) {
    val errColor = if (isAurora) AuroraErrorRed else MaterialTheme.colorScheme.error
    val description = stringResource(R.string.nowplaying_error_desc, message)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(errColor.copy(alpha = 0.10f))
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(errColor)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.labelSmall,
            color = errColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}


// ═══════════════════════════════════════════════════════════════════════════════
//  SLEEP TIMER DIALOG (functionally identical, aurora-tinted)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun SleepTimerDialog(
    isActive: Boolean,
    defaultMinutes: Int = 30,
    onSelectMinutes: (Int) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(R.string.sleep_timer_dialog_title))
        },
        text = {
            Column {
                TextButton(
                    onClick = { onSelectMinutes(defaultMinutes) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.sleep_timer_default_option, defaultMinutes),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TextButton(
                    onClick = { onSelectMinutes(30) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.sleep_timer_30),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TextButton(
                    onClick = { onSelectMinutes(60) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.sleep_timer_60),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (isActive) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onCancelTimer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.sleep_timer_dialog_cancel),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.fillMaxWidth()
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

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

/**
 * Titel, ondertitel, bufferindicator en de wishlist-chip. Uitgesplitst uit
 * NowPlayingScreen omdat die composable tegen de bytecode-verifier-limiet zat
 * (250 registers bij een maximum van 255).
 */
@Composable
private fun NowPlayingMetadata(
    displayTitle: String,
    displaySubtitle: String,
    isBuffering: Boolean,
    showWishlistChip: Boolean,
    isAurora: Boolean,
    palette: NowPlayingPalette,
    accent: Color,
    onAddToWishlist: () -> Unit
) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        shadow = Shadow(
                            color = AuroraGlowCyan.copy(alpha = 0.15f),
                            offset = Offset(0f, 2f),
                            blurRadius = 8f
                        )
                    ),
                    textAlign = TextAlign.Center,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = displaySubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Buffering status
                if (isBuffering) {
                    Spacer(modifier = Modifier.height(8.dp))
                    AuroraBufferingIndicator(isAurora = isAurora)
                }

                // Wishlist add chip (radio playing)
                if (showWishlistChip) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SuggestionChip(
                        onClick = onAddToWishlist,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = accent
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.wishlist_now_playing_add),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }
}

/**
 * Voortgangsbalk of seekbar. Uitgesplitst uit NowPlayingScreen (zie boven).
 */
@Composable
private fun NowPlayingProgress(
    isRadio: Boolean,
    positionMs: Long,
    durationMs: Long,
    isDragging: Boolean,
    dragPositionMs: Float,
    seekEnabled: Boolean,
    accent: Color,
    palette: NowPlayingPalette,
    onDrag: (Float) -> Unit,
    onDragFinished: (Float) -> Unit
) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isRadio) {
                    // Radio live stream — indeterminate progress
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(1.5.dp)),
                        color = accent,
                        trackColor = AuroraMidnight
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.radio_live_indicator),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = "--:--",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                } else {
                    // Lokale muziek: interactieve seekbar
                    val sliderPos = if (isDragging) dragPositionMs else positionMs.toFloat()
                    val maxRange = durationMs.coerceAtLeast(1L).toFloat()

                    Slider(
                        value = sliderPos.coerceIn(0f, maxRange),
                        onValueChange = { onDrag(it) },
                        onValueChangeFinished = { onDragFinished(dragPositionMs) },
                        valueRange = 0f..maxRange,
                        enabled = seekEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = AuroraMidnight
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDuration(if (isDragging) dragPositionMs.toLong() else positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = formatDuration(durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
}
