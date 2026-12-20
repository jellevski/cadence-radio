package androidx.core.app
class NotificationCompat {
    class Builder(context: android.content.Context, channel: String) {
        fun setSmallIcon(value: Int) = this
        fun setContentTitle(value: String) = this
        fun setContentText(value: String) = this
        fun setUsesChronometer(value: Boolean) = this
        fun setWhen(value: Long) = this
        fun setOngoing(value: Boolean) = this
        fun setGroup(value: String) = this
        fun setGroupAlertBehavior(value: Int) = this
        fun setContentIntent(value: android.app.PendingIntent) = this
        fun addAction(icon: Int, title: String, intent: android.app.PendingIntent) = this
        fun build() = android.app.Notification()
    }
    companion object { const val GROUP_ALERT_SUMMARY = 1 }
}
