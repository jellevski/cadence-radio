package nl.jelle.radiomuziek.podcast

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.jelle.radiomuziek.R
import nl.jelle.radiomuziek.data.PreferencesRepository

/**
 * Periodieke controle van opgeslagen podcastfeeds.
 *
 * Per ronde, per opgeslagen podcast:
 *  1. feed verversen (forceRefresh, dus geen 10-minuten-cache);
 *  2. alle afleveringen bepalen die nog niet eerder gezien zijn;
 *  3. daarvan de nieuwste N automatisch downloaden als auto-download aanstaat;
 *  4. één melding per podcast plaatsen met het aantal nieuwe afleveringen.
 *
 * De eerder geziene aflevering-ID's worden per podcast bijgehouden in
 * [PreferencesRepository.getSeenEpisodeIds]; alleen afleveringen die daar niet in
 * staan gelden als nieuw. Dat voorkomt herhaalmeldingen na een herstart.
 */
class PodcastNewEpisodeChecker : BroadcastReceiver() {

    companion object {
        private const val TAG = "PodcastEpisodeChecker"
        private const val ACTION = "nl.jelle.radiomuziek.CHECK_NEW_PODCAST_EPISODES"
        private const val CHANNEL_ID = "podcast_new_episodes"
        private const val NOTIF_ID_BASE = 9000

        /** Standaardinterval wanneer de gebruiker niets heeft ingesteld. */
        const val DEFAULT_INTERVAL_HOURS = 6

        /**
         * Plant de periodieke controle. Idempotent: een bestaand alarm wordt eerst
         * geannuleerd. Het interval komt uit de gebruikersinstellingen; 0 uur
         * betekent "alleen handmatig" en dan wordt er geen alarm gepland.
         */
        fun schedule(context: Context) {
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                val prefs = PreferencesRepository.getInstance(appContext)
                val hours = runCatching { prefs.getPodcastCheckIntervalHours() }
                    .getOrDefault(DEFAULT_INTERVAL_HOURS)
                val saved = runCatching { prefs.savedPodcastsFlow.first() }.getOrDefault(emptyList())

                val am = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val pi = buildPendingIntent(appContext)
                am.cancel(pi)

                if (hours <= 0 || saved.isEmpty()) {
                    Log.d(TAG, "Geen periodieke podcastcontrole gepland (interval=$hours, abonnementen=${saved.size})")
                    return@launch
                }

                val intervalMs = hours * 60L * 60L * 1000L
                am.setInexactRepeating(
                    AlarmManager.ELAPSED_REALTIME,
                    SystemClock.elapsedRealtime() + intervalMs,
                    intervalMs,
                    pi
                )
                Log.d(TAG, "Podcastcontrole gepland: elke $hours uur (${saved.size} abonnementen)")
            }
        }

        fun cancel(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(buildPendingIntent(context))
            Log.d(TAG, "Podcast nieuwe-afleveringen-checker geannuleerd")
        }

        private fun buildPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, PodcastNewEpisodeChecker::class.java).apply {
                action = ACTION
            }
            return PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun ensureChannel(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.podcast_notif_channel_name),
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = context.getString(R.string.podcast_notif_channel_desc)
                    }
                )
            }
        }

        /** Alleen downloaden als er een bruikbare verbinding is die aan de eis voldoet. */
        fun hasUsableNetwork(context: Context, wifiOnly: Boolean): Boolean {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
            if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) return true
            // Metered verbinding: toegestaan tenzij de gebruiker wifi-only eist.
            return !wifiOnly
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return

        val appContext = context.applicationContext
        val prefsRepo = PreferencesRepository.getInstance(appContext)
        val podcastRepo = PodcastRepository.getInstance(appContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                ensureChannel(appContext)

                val savedPodcasts = prefsRepo.savedPodcastsFlow.first()
                if (savedPodcasts.isEmpty()) return@launch

                val globalAutoDownload = prefsRepo.isPodcastAutoDownloadEnabled()
                val globalCount = prefsRepo.getPodcastAutoDownloadCount()
                val globalWifiOnly = prefsRepo.isPodcastAutoDownloadWifiOnly()
                val globalNotifications = prefsRepo.arePodcastNotificationsEnabled()

                for (podcast in savedPodcasts) {
                    try {
                        // Ruimere marge dan alleen de nieuwste: een podcast kan meerdere
                        // afleveringen in één keer publiceren (seizoensstart, inhaalslag).
                        val episodes = podcastRepo.fetchEpisodes(
                            podcast,
                            forceRefresh = true,
                            maxEpisodes = 30
                        )
                        if (episodes.isEmpty()) continue

                        val seenIds = prefsRepo.getSeenEpisodeIds()[podcast.id]
                            ?.split("|")
                            ?.filter { it.isNotBlank() }
                            ?.toSet()
                            ?: emptySet()

                        val sorted = episodes.sortedByDescending { it.pubDateEpochMs }
                        val newEpisodes = sorted.filter { it.id !in seenIds }

                        // Eerste keer dat deze podcast wordt gecontroleerd: alles als gezien
                        // markeren zonder melding, anders krijg je bij het eerste abonnement
                        // een lawine aan "nieuwe" afleveringen.
                        if (seenIds.isEmpty()) {
                            prefsRepo.markEpisodesSeen(podcast.id, sorted.map { it.id })
                            Log.d(TAG, "Baseline gezet voor ${podcast.title} (${sorted.size} afleveringen)")
                            continue
                        }

                        if (newEpisodes.isEmpty()) continue

                        // Automatisch downloaden. De globale schakelaar geldt voor alle
                        // abonnementen; staat die uit, dan beslist de per-podcast-toggle.
                        val shouldAutoDownload = globalAutoDownload || podcast.autoDownloadEnabled
                        val downloadCount = if (globalAutoDownload) {
                            globalCount
                        } else {
                            podcast.autoDownloadCount
                        }.coerceIn(1, 10)
                        val wifiOnly = globalWifiOnly && podcast.autoDownloadWifiOnly

                        val toDownload = if (shouldAutoDownload) {
                            newEpisodes
                                .filter { it.downloadStatus != PodcastDownloadStatus.DOWNLOADED }
                                .take(downloadCount)
                        } else {
                            emptyList()
                        }

                        var startedDownloads = 0
                        if (toDownload.isNotEmpty() && hasUsableNetwork(appContext, wifiOnly)) {
                            for (episode in toDownload) {
                                PodcastDownloadManager.startDownload(appContext, episode, podcast)
                                startedDownloads++
                            }
                        }

                        val notificationsAllowed = globalNotifications && podcast.notificationsEnabled
                        if (notificationsAllowed) {
                            postNotification(
                                context = appContext,
                                podcast = podcast,
                                newestEpisode = newEpisodes.first(),
                                newCount = newEpisodes.size,
                                startedDownloads = startedDownloads
                            )
                        }

                        prefsRepo.markEpisodesSeen(podcast.id, sorted.map { it.id })
                    } catch (e: Exception) {
                        Log.w(TAG, "Fout bij checken ${podcast.title}: ${e.message}")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Fout bij nieuwe-afleveringen-check", e)
            }
        }
    }

    private suspend fun postNotification(
        context: Context,
        podcast: Podcast,
        newestEpisode: PodcastEpisode,
        newCount: Int,
        startedDownloads: Int
    ) = withContext(Dispatchers.Main) {
        val nm = context.getSystemService(NotificationManager::class.java)

        val tapIntent = Intent(context, nl.jelle.radiomuziek.ui.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_podcast_id", podcast.id)
        }
        val tapPi = PendingIntent.getActivity(
            context, podcast.id.hashCode(), tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (newCount == 1) {
            context.getString(R.string.podcast_notif_new_episode, newestEpisode.title)
        } else {
            context.getString(R.string.podcast_notif_new_episodes, newCount)
        }

        val body = buildString {
            if (newCount == 1) {
                append(newestEpisode.title)
            } else {
                append(podcast.title)
            }
            if (startedDownloads > 0) {
                append(" · ")
                append(context.getString(R.string.podcast_notif_downloads_started, startedDownloads))
            }
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_podcast_notification)
            .setContentTitle(podcast.title)
            .setContentText(title)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(body)
                    .setSummaryText(podcast.author)
            )
            .setContentIntent(tapPi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setOnlyAlertOnce(false)
            .build()

        val notifId = NOTIF_ID_BASE + (podcast.id.hashCode() and 0xFFFF)
        nm.notify(notifId, notif)
        Log.d(TAG, "Notificatie: ${podcast.title}, $newCount nieuw, $startedDownloads downloads")
    }
}
