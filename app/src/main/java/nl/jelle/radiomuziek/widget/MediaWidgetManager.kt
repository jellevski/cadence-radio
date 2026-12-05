package nl.jelle.radiomuziek.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.widget.RemoteViews
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.data.PreferencesRepository
import nl.jelle.radiomuziek.data.RadioCatalog
import nl.jelle.radiomuziek.model.MediaType
import nl.jelle.radiomuziek.service.PlaybackService
import nl.jelle.radiomuziek.service.PlaybackStateManager
import nl.jelle.radiomuziek.ui.MainActivity

/**
 * Centrale beheerder voor alle home-screen widgets van Radio en Muziek.
 * Verzorgt het opbouwen van RemoteViews, bijwerken van statussen en afhandelen
 * van knopacties naar de PlaybackService.
 */
@UnstableApi
object MediaWidgetManager {

    const val ACTION_UPDATE_WIDGETS = "nl.jelle.radiomuziek.widget.ACTION_UPDATE_WIDGETS"

    private const val REQ_BASE_LAUNCH = 100
    private const val REQ_BASE_PLAY_PAUSE = 200
    private const val REQ_BASE_PREVIOUS = 300
    private const val REQ_BASE_NEXT = 400

    private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    data class WidgetStateInfo(
        val title: String,
        val subtitle: String,
        val isPlaying: Boolean,
        val isRadio: Boolean,
        val artworkBitmap: Bitmap? = null
    )

    private fun getRequestCode(base: Int, variant: WidgetVariant): Int {
        return base + variant.ordinal
    }

    /**
     * Werkt alle geregistreerde widgets van alle varianten bij.
     */
    fun updateAllWidgets(context: Context, forcedIsPlaying: Boolean? = null) {
        val appContext = context.applicationContext
        widgetScope.launch {
            val state = resolveWidgetState(appContext, forcedIsPlaying)
            val appWidgetManager = AppWidgetManager.getInstance(appContext)
            withContext(Dispatchers.Main) {
                for (variant in WidgetVariant.entries) {
                    val ids = appWidgetManager.getAppWidgetIds(ComponentName(appContext, variant.providerClass))
                    if (ids.isNotEmpty()) {
                        val views = buildRemoteViews(appContext, variant, state)
                        for (id in ids) {
                            appWidgetManager.updateAppWidget(id, views)
                        }
                    }
                }
            }
        }
    }

    /**
     * Werkt specifieke widget-instanties van een bepaalde variant bij.
     */
    fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        variant: WidgetVariant,
        forcedIsPlaying: Boolean? = null
    ) {
        if (appWidgetIds.isEmpty()) return
        val appContext = context.applicationContext
        widgetScope.launch {
            val state = resolveWidgetState(appContext, forcedIsPlaying)
            val views = buildRemoteViews(appContext, variant, state)
            withContext(Dispatchers.Main) {
                for (id in appWidgetIds) {
                    appWidgetManager.updateAppWidget(id, views)
                }
            }
        }
    }

    /**
     * Bepaalt de huidige afspeelstatus en metadata voor de widgets.
     */
    suspend fun resolveWidgetState(
        context: Context,
        forcedIsPlaying: Boolean? = null
    ): WidgetStateInfo {
        val preferencesRepository = PreferencesRepository.getInstance(context)
        val showArtwork = preferencesRepository.isShowMetadataArtwork()
        val service = PlaybackService.currentInstance
        if (service != null) {
            // ExoPlayer mag UITSLUITEND op de main-thread benaderd worden; deze
            // functie draait in een IO-coroutine (widgetScope), dus wikkel de
            // player-toegang expliciet in Dispatchers.Main.
            val (isPlaying, mediaItem) = withContext(Dispatchers.Main) {
                val player = service.getActivePlayer()
                Pair(forcedIsPlaying ?: player.isPlaying, player.currentMediaItem)
            }
            val currentType = PlaybackStateManager.currentMediaType.value

            val isRadio = currentType == MediaType.RADIO ||
                    (mediaItem?.mediaId?.let { RadioCatalog.findById(it) != null } == true)

            val title = mediaItem?.mediaMetadata?.title?.toString()
                ?.takeIf { it.isNotBlank() }
                ?: if (isRadio) context.getString(R.string.radio_title) else context.getString(R.string.app_name)

            val subtitle = mediaItem?.mediaMetadata?.artist?.toString()
                ?.takeIf { it.isNotBlank() }
                ?: if (isRadio) context.getString(R.string.radio_live_indicator) else context.getString(R.string.now_playing_empty)

            val artworkBitmap = if (!isRadio && showArtwork) {
                val artBytes = mediaItem?.mediaMetadata?.artworkData
                val artUri = mediaItem?.mediaMetadata?.artworkUri?.toString()
                if (artBytes != null && artBytes.isNotEmpty()) {
                    loadSafeArtworkFromBytes(artBytes)
                } else if (!artUri.isNullOrEmpty()) {
                    loadSafeArtwork(context, artUri)
                } else {
                    null
                }
            } else {
                null
            }

            return WidgetStateInfo(
                title = title,
                subtitle = subtitle,
                isPlaying = isPlaying,
                isRadio = isRadio,
                artworkBitmap = artworkBitmap
            )
        } else {
            // Service draait momenteel niet: toon laatst opgeslagen item uit preferences
            val lastItem = preferencesRepository.getLastPlayedItem()

            if (lastItem != null) {
                val isRadio = lastItem.mediaType == MediaType.RADIO
                val artworkBitmap = if (!isRadio && showArtwork) {
                    loadSafeArtwork(context, lastItem.uri)
                } else {
                    null
                }

                return WidgetStateInfo(
                    title = lastItem.title.ifBlank { context.getString(R.string.app_name) },
                    subtitle = lastItem.subtitle.ifBlank { context.getString(R.string.now_playing_empty) },
                    isPlaying = false,
                    isRadio = isRadio,
                    artworkBitmap = artworkBitmap
                )
            } else {
                return WidgetStateInfo(
                    title = context.getString(R.string.app_name),
                    subtitle = context.getString(R.string.now_playing_empty),
                    isPlaying = false,
                    isRadio = true,
                    artworkBitmap = null
                )
            }
        }
    }

    /**
     * Construeert de RemoteViews voor een gegeven widgetvariant en afspeelstatus.
     */
    fun buildRemoteViews(
        context: Context,
        variant: WidgetVariant,
        state: WidgetStateInfo
    ): RemoteViews {
        val views = RemoteViews(context.packageName, variant.layoutResId)

        // Titel en artiest instellen
        views.setTextViewText(R.id.widget_title, state.title)
        views.setTextViewText(R.id.widget_artist, state.subtitle)

        // Play/Pause knopicoon en toegankelijkheidslabel
        val playPauseRes = if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
        val playPauseDesc = if (state.isPlaying) {
            context.getString(R.string.action_pause)
        } else {
            context.getString(R.string.action_play)
        }
        views.setImageViewResource(R.id.widget_btn_play_pause, playPauseRes)
        views.setContentDescription(R.id.widget_btn_play_pause, playPauseDesc)

        // Play/Pause PendingIntent via WidgetActionReceiver
        val playPauseIntent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = WidgetActionReceiver.ACTION_PLAY_PAUSE
        }
        val playPausePendingIntent = PendingIntent.getBroadcast(
            context,
            getRequestCode(REQ_BASE_PLAY_PAUSE, variant),
            playPauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_play_pause, playPausePendingIntent)

        // Vorige en volgende knoppen (indien de variant deze ondersteunt)
        if (variant.hasSkipButtons) {
            val prevIntent = Intent(context, WidgetActionReceiver::class.java).apply {
                action = WidgetActionReceiver.ACTION_PREVIOUS
            }
            val prevPendingIntent = PendingIntent.getBroadcast(
                context,
                getRequestCode(REQ_BASE_PREVIOUS, variant),
                prevIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_previous, prevPendingIntent)
            views.setContentDescription(R.id.widget_btn_previous, context.getString(R.string.action_previous))

            val nextIntent = Intent(context, WidgetActionReceiver::class.java).apply {
                action = WidgetActionReceiver.ACTION_NEXT
            }
            val nextPendingIntent = PendingIntent.getBroadcast(
                context,
                getRequestCode(REQ_BASE_NEXT, variant),
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_next, nextPendingIntent)
            views.setContentDescription(R.id.widget_btn_next, context.getString(R.string.action_next))
        }

        // Albumhoes of zenderindicator
        if (state.artworkBitmap != null) {
            views.setImageViewBitmap(R.id.widget_artwork, state.artworkBitmap)
        } else {
            val placeholderRes = if (state.isRadio) R.drawable.ic_widget_radio else R.drawable.ic_widget_music_note
            views.setImageViewResource(R.id.widget_artwork, placeholderRes)
        }

        // Tikken op de widget opent de MainActivity
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val launchPendingIntent = PendingIntent.getActivity(
            context,
            getRequestCode(REQ_BASE_LAUNCH, variant),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, launchPendingIntent)
        views.setOnClickPendingIntent(R.id.widget_artwork, launchPendingIntent)
        views.setOnClickPendingIntent(R.id.widget_title, launchPendingIntent)
        views.setOnClickPendingIntent(R.id.widget_artist, launchPendingIntent)

        return views
    }

    /**
     * Schakelt tussen afspelen en pauzeren of start de service met hervatten.
     */
    fun handlePlayPause(context: Context) {
        val service = PlaybackService.currentInstance
        if (service != null) {
            service.togglePlayPause()
        } else {
            PlaybackService.startResume(context)
        }
    }

    /**
     * Springt naar het volgende item (of volgende radiozender).
     */
    fun handleNext(context: Context) {
        val service = PlaybackService.currentInstance
        if (service != null) {
            service.skipToNext()
        } else {
            PlaybackService.startResume(context)
        }
    }

    /**
     * Springt naar het vorige item (of vorige radiozender).
     */
    fun handlePrevious(context: Context) {
        val service = PlaybackService.currentInstance
        if (service != null) {
            service.skipToPrevious()
        } else {
            PlaybackService.startResume(context)
        }
    }

    /**
     * Laadt een bitmap veilig in, geschaald naar max targetSize om Binder TransactionTooLargeException te voorkomen.
     */
    fun loadSafeArtwork(context: Context, uriString: String?, targetSize: Int = 180): Bitmap? {
        if (uriString.isNullOrEmpty()) return null
        return try {
            val uri = Uri.parse(uriString)
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null

            val scaled = scaleBitmapDown(bitmap, targetSize)
            getRoundedCornerBitmap(scaled, 16f)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Laadt een bitmap vanuit byte-array geschaald naar max targetSize.
     */
    fun loadSafeArtworkFromBytes(bytes: ByteArray?, targetSize: Int = 180): Bitmap? {
        if (bytes == null || bytes.isEmpty()) return null
        return try {
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val scaled = scaleBitmapDown(bitmap, targetSize)
            getRoundedCornerBitmap(scaled, 16f)
        } catch (_: Throwable) {
            null
        }
    }

    private fun scaleBitmapDown(bitmap: Bitmap, targetSize: Int): Bitmap {
        return if (bitmap.width > targetSize || bitmap.height > targetSize) {
            val aspect = bitmap.width.toFloat() / bitmap.height.toFloat()
            val (w, h) = if (aspect >= 1f) {
                targetSize to (targetSize / aspect).toInt().coerceAtLeast(1)
            } else {
                (targetSize * aspect).toInt().coerceAtLeast(1) to targetSize
            }
            Bitmap.createScaledBitmap(bitmap, w, h, true)
        } else {
            bitmap
        }
    }

    /**
     * Maakt de hoeken van een bitmap afgerond met behulp van PorterDuff SRC_IN.
     */
    fun getRoundedCornerBitmap(bitmap: Bitmap, cornerRadiusPx: Float): Bitmap {
        val output = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = Rect(0, 0, bitmap.width, bitmap.height)
        val rectF = RectF(rect)
        canvas.drawRoundRect(rectF, cornerRadiusPx, cornerRadiusPx, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(bitmap, rect, rect, paint)
        return output
    }
}
