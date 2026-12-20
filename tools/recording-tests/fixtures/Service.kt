package android.app
import android.content.*
import android.os.IBinder
import java.util.concurrent.CopyOnWriteArrayList
open class Service : Context() {
    @Volatile var foreground = false
    val stoppedIds = CopyOnWriteArrayList<Int>()
    val events = CopyOnWriteArrayList<String>()
    open fun onBind(intent: Intent?): IBinder? = null
    open fun onCreate() {}
    open fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY
    open fun onDestroy() {}
    fun startForeground(id: Int, notification: Notification) { foreground = true; events += "foreground" }
    fun stopForeground(flags: Int) { foreground = false; events += "stopForeground" }
    fun stopForeground(remove: Boolean) { foreground = false; events += "stopForeground" }
    fun stopSelf() { stoppedIds += -1; events += "stopSelf" }
    fun stopSelfResult(id: Int): Boolean { stoppedIds += id; events += "stopSelf:$id"; return true }
    companion object { const val START_NOT_STICKY = 2; const val STOP_FOREGROUND_REMOVE = 1 }
}
class Notification
class NotificationChannel(id: String, name: String, importance: Int) {
    var description = ""
    fun setShowBadge(show: Boolean) {}
}
class NotificationManager {
    fun createNotificationChannel(channel: NotificationChannel) {}
    companion object { const val IMPORTANCE_LOW = 2 }
}
class PendingIntent {
    companion object {
        const val FLAG_IMMUTABLE = 1; const val FLAG_UPDATE_CURRENT = 2
        fun getActivity(context: Context, code: Int, intent: Intent, flags: Int) = PendingIntent()
        fun getService(context: Context, code: Int, intent: Intent, flags: Int) = PendingIntent()
    }
}
