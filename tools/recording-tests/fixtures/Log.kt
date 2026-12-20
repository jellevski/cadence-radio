package android.util
object Log {
    fun e(tag: String, message: String, error: Throwable? = null): Int { System.err.println("$tag: $message ${error ?: ""}"); return 0 }
    fun w(tag: String, message: String, error: Throwable? = null): Int { System.err.println("$tag: $message ${error ?: ""}"); return 0 }
}
