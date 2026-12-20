package nl.jelle.radiomuziek.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.recording.RecordingReceiver
import nl.jelle.radiomuziek.recording.RecordingScheduler
import nl.jelle.radiomuziek.service.PlaybackService
import nl.jelle.radiomuziek.ui.AlarmRingActivity

/**
 * Coördineert de wekcyclus: toont het volscherm-wekscherm (AlarmRingActivity),
 * stuurt de heads-up notificatie met hoge prioriteit en initieert de radiozender via PlaybackService.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
object AlarmRingHelper {

    private const val TAG = "AlarmRingHelper"
    const val CHANNEL_ID = "radiomuziek_alarm_channel"
    const val NOTIFICATION_ID = 3001

    /**
     * Zorgt ervoor dat het notificatiekanaal voor de wekker bestaat met hoge prioriteit.
     */
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = notificationManager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.alarm_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.alarm_channel_desc)
                    setBypassDnd(true)
                    enableVibration(true)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                    val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    val audioAttributes = AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .build()
                    setSound(alarmSound, audioAttributes)
                }
                notificationManager.createNotificationChannel(channel)
            }
        }
    }

    /**
     * Start de actieve wekker: start de radiozender via PlaybackService,
     * lanceert AlarmRingActivity (ook boven het vergrendelscherm) en toont de heads-up notificatie.
     */
    fun startAlarmRing(
        context: Context,
        ruleId: String,
        stationId: String,
        stationName: String,
        programTitle: String?
    ) {
        Log.i(TAG, "startAlarmRing aangeroepen voor zender $stationName ($stationId)")
        createNotificationChannel(context)

        // 1. Start het afspelen van de radiozender via PlaybackService
        if (stationId.isNotBlank()) {
            val playIntent = Intent(context, PlaybackService::class.java).apply {
                action = PlaybackService.ACTION_PLAY_RADIO
                putExtra(PlaybackService.EXTRA_STATION_ID, stationId)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(playIntent)
                } else {
                    context.startService(playIntent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Kon PlaybackService niet starten voor wekker", e)
            }
        }

        // 2. Bouw het intent naar de wekscherm-activiteit
        val ringActivityIntent = Intent(context, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmRingActivity.EXTRA_RULE_ID, ruleId)
            putExtra(AlarmRingActivity.EXTRA_STATION_ID, stationId)
            putExtra(AlarmRingActivity.EXTRA_STATION_NAME, stationName)
            putExtra(AlarmRingActivity.EXTRA_PROGRAM_TITLE, programTitle)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            ruleId.hashCode() + 10000,
            ringActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 3. Actieknoppen voor in de heads-up notificatie
        val snoozeIntent = Intent(context, RecordingReceiver::class.java).apply {
            action = RecordingScheduler.ACTION_SNOOZE_ALARM
            putExtra(RecordingScheduler.EXTRA_RULE_ID, ruleId)
            putExtra(RecordingScheduler.EXTRA_STATION_ID, stationId)
            putExtra(RecordingScheduler.EXTRA_STATION_NAME, stationName)
            putExtra(RecordingScheduler.EXTRA_PROGRAM_TITLE, programTitle)
            putExtra(RecordingScheduler.EXTRA_SNOOZE_MINUTES, 5)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            ruleId.hashCode() + 20000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, RecordingReceiver::class.java).apply {
            action = RecordingScheduler.ACTION_STOP_ALARM
            putExtra(RecordingScheduler.EXTRA_RULE_ID, ruleId)
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            ruleId.hashCode() + 30000,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val displayName = if (stationName.isNotBlank()) stationName else context.getString(R.string.alarm_ring_title)
        val contentDesc = programTitle ?: context.getString(R.string.alarm_notification_desc)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.alarm_notification_title, displayName))
            .setContentText(contentDesc)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .setAutoCancel(true)
            .setOngoing(true)
            .addAction(
                android.R.drawable.ic_lock_idle_alarm,
                context.getString(R.string.alarm_action_snooze),
                snoozePendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                context.getString(R.string.alarm_action_stop),
                stopPendingIntent
            )
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)

        // 4. Probeer direct het wekscherm te starten
        try {
            context.startActivity(ringActivityIntent)
        } catch (e: Exception) {
            Log.w(TAG, "Direct starten van AlarmRingActivity mislukt; full-screen notificatie vangt dit op", e)
        }
    }

    /**
     * Stopt het alarmgeluid en ruimt de actieve notificatie op.
     */
    fun dismissAlarm(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(NOTIFICATION_ID)

        try {
            PlaybackService.currentInstance?.getActivePlayer()?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Kon activePlayer niet stoppen bij wekker dismiss", e)
        }
    }
}
