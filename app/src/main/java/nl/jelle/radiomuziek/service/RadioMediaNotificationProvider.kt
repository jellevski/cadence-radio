package nl.jelle.radiomuziek.service

import android.content.Context
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.model.MediaType

/**
 * Uitgebreide MediaNotificationProvider voor Jetpack Media3 (Fase F11).
 *
 * Biedt:
 * 1. Context-afhankelijke mediaknoppen:
 *    - Voor Live Radio: Vorige zender, Afspelen/Pauzeren, Volgende zender en Stoppen.
 *    - Voor Lokale Muziek & Opnames: 10s terugspoelen, Afspelen/Pauzeren, 30s vooruitspoelen en Stoppen.
 * 2. Gestructureerde notificatiegroepering (grouping):
 *    - Groepeert alle media-afspeelnotificaties onder [NOTIFICATION_GROUP_MEDIA].
 *    - Houdt achtergrondopnames netjes gescheiden onder [NOTIFICATION_GROUP_RECORDINGS].
 * 3. Compacte weergave (setShowActionsInCompactView) met maximaal 3 primaire actieknoppen.
 */
@UnstableApi
class RadioMediaNotificationProvider(
    private val context: Context
) : DefaultMediaNotificationProvider(
    context,
    { DEFAULT_NOTIFICATION_ID },
    PlaybackService.CHANNEL_ID,
    R.string.app_name
) {

    companion object {
        /** Notificatiegroep voor actieve media-weergave (Radio & Muziek). */
        const val NOTIFICATION_GROUP_MEDIA = "nl.jelle.radiomuziek.GROUP_MEDIA"

        /** Notificatiegroep voor achtergrondopnames (Radio-opnames, Massa-opname, Wishlist). */
        const val NOTIFICATION_GROUP_RECORDINGS = "nl.jelle.radiomuziek.GROUP_RECORDINGS"
    }

    override fun getMediaButtons(
        session: MediaSession,
        playerCommands: Player.Commands,
        customLayout: ImmutableList<CommandButton>,
        showPauseButton: Boolean
    ): ImmutableList<CommandButton> {
        val listBuilder = ImmutableList.builder<CommandButton>()
        val isRadio = PlaybackStateManager.currentMediaType.value == MediaType.RADIO

        if (isRadio) {
            // Live Radio acties: Vorige zender, Afspelen/Pauze, Volgende zender, Stop
            val prevExtras = Bundle().apply {
                putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, 0)
            }
            listBuilder.add(
                CommandButton.Builder(CommandButton.ICON_PREVIOUS)
                    .setPlayerCommand(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .setDisplayName(context.getString(R.string.notification_action_prev_station))
                    .setExtras(prevExtras)
                    .build()
            )

            val playPauseExtras = Bundle().apply {
                putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, 1)
            }
            listBuilder.add(
                CommandButton.Builder(if (showPauseButton) CommandButton.ICON_PAUSE else CommandButton.ICON_PLAY)
                    .setPlayerCommand(Player.COMMAND_PLAY_PAUSE)
                    .setDisplayName(context.getString(if (showPauseButton) R.string.action_pause else R.string.action_play))
                    .setExtras(playPauseExtras)
                    .build()
            )

            val nextExtras = Bundle().apply {
                putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, 2)
            }
            listBuilder.add(
                CommandButton.Builder(CommandButton.ICON_NEXT)
                    .setPlayerCommand(Player.COMMAND_SEEK_TO_NEXT)
                    .setDisplayName(context.getString(R.string.notification_action_next_station))
                    .setExtras(nextExtras)
                    .build()
            )

            listBuilder.add(
                CommandButton.Builder(CommandButton.ICON_STOP)
                    .setPlayerCommand(Player.COMMAND_STOP)
                    .setDisplayName(context.getString(R.string.notification_action_stop))
                    .build()
            )
        } else {
            // Track & Opname acties: 10s terugspoelen, Afspelen/Pauze, 30s vooruitspoelen, Stop
            val prevExtras = Bundle().apply {
                putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, 0)
            }
            listBuilder.add(
                CommandButton.Builder(CommandButton.ICON_SKIP_BACK_10)
                    .setPlayerCommand(Player.COMMAND_SEEK_BACK)
                    .setDisplayName(context.getString(R.string.notification_action_rewind))
                    .setExtras(prevExtras)
                    .build()
            )

            val playPauseExtras = Bundle().apply {
                putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, 1)
            }
            listBuilder.add(
                CommandButton.Builder(if (showPauseButton) CommandButton.ICON_PAUSE else CommandButton.ICON_PLAY)
                    .setPlayerCommand(Player.COMMAND_PLAY_PAUSE)
                    .setDisplayName(context.getString(if (showPauseButton) R.string.action_pause else R.string.action_play))
                    .setExtras(playPauseExtras)
                    .build()
            )

            val nextExtras = Bundle().apply {
                putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, 2)
            }
            listBuilder.add(
                CommandButton.Builder(CommandButton.ICON_SKIP_FORWARD_30)
                    .setPlayerCommand(Player.COMMAND_SEEK_FORWARD)
                    .setDisplayName(context.getString(R.string.notification_action_forward))
                    .setExtras(nextExtras)
                    .build()
            )

            listBuilder.add(
                CommandButton.Builder(CommandButton.ICON_STOP)
                    .setPlayerCommand(Player.COMMAND_STOP)
                    .setDisplayName(context.getString(R.string.notification_action_stop))
                    .build()
            )
        }

        return listBuilder.build()
    }

    override fun addNotificationActions(
        mediaSession: MediaSession,
        mediaButtons: ImmutableList<CommandButton>,
        builder: NotificationCompat.Builder,
        actionFactory: MediaNotification.ActionFactory
    ): IntArray {
        val compactIndices = super.addNotificationActions(mediaSession, mediaButtons, builder, actionFactory)
        val isRadio = PlaybackStateManager.currentMediaType.value == MediaType.RADIO

        // Notificatiegroepering en visuele configuratie
        builder.setGroup(NOTIFICATION_GROUP_MEDIA)
        builder.setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
        builder.setSmallIcon(R.drawable.ic_notification)
        builder.setCategory(NotificationCompat.CATEGORY_TRANSPORT)
        builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        builder.setSubText(context.getString(if (isRadio) R.string.notification_subtext_radio else R.string.notification_subtext_recording))

        return compactIndices
    }
}
