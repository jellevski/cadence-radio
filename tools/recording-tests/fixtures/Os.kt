package android.os
interface IBinder
object Build {
    object VERSION { const val SDK_INT = 35 }
    object VERSION_CODES { const val N = 24; const val O = 26; const val Q = 29 }
}
class PowerManager {
    val locks = java.util.concurrent.CopyOnWriteArrayList<WakeLock>()
    fun newWakeLock(level: Int, tag: String) = WakeLock().also { locks += it }
    class WakeLock {
        @Volatile var isHeld = false
        fun acquire(timeout: Long) { isHeld = true }
        fun release() { check(isHeld); isHeld = false }
    }
    companion object { const val PARTIAL_WAKE_LOCK = 1 }
}
