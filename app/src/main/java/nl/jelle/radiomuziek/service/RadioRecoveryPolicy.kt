package nl.jelle.radiomuziek.service

/** Pure recovery decisions; the service owns scheduling and Player commands. */
internal class RadioRecoveryPolicy(
    private val clockMs: () -> Long,
    val maxAttempts: Int = 5,
    private val stablePlaybackMs: Long = 30_000L
) {
    data class Snapshot(
        val owner: Any,
        val item: Any?,
        val stationId: String?,
        val url: String,
        val playWhenReady: Boolean,
        val isPlaying: Boolean,
        val stopped: Boolean = false
    )

    class Retry internal constructor(
        val attempt: Int,
        val url: String,
        val delayMs: Long,
        internal val generation: Long
    )

    var attempts: Int = 0
        private set
    val hasPendingRetry: Boolean get() = pending != null
    private val failedUrls = mutableSetOf<String>()
    private var playingSinceMs: Long? = null
    private var observed: Snapshot? = null
    private var generation = 0L
    private var pending: Retry? = null
    private var claimed: Retry? = null

    fun onFailure(snapshot: Snapshot, variants: List<String>): Retry? {
        observe(snapshot)
        if (!eligible(snapshot) || pending != null) return null
        playingSinceMs = null
        failedUrls += snapshot.url
        // Alternatives and reconnecting the last URL spend the SAME finite budget.
        if (attempts >= maxAttempts) return null
        val target = variants.firstOrNull { it !in failedUrls } ?: snapshot.url
        attempts++
        return Retry(attempts, target, 1000L * (1L shl (attempts - 1)), generation)
            .also { pending = it }
    }

    /** A terminal player state during our pending retry is not a user stop. */
    fun shouldNotifyWishlistOnTerminalState(): Boolean = pending == null

    /** A playing radio has recovered for presentation purposes even while the retry budget is retained. */
    fun shouldClearVisibleError(snapshot: Snapshot): Boolean =
        snapshot.item != null && snapshot.stationId != null && snapshot.isPlaying && snapshot.playWhenReady && !snapshot.stopped

    /** Returns true when the service must cancel its scheduled job. */
    fun observe(snapshot: Snapshot): Boolean {
        val previousGeneration = generation
        val previous = observed
        if (previous == null || previous.owner !== snapshot.owner ||
            previous.item !== snapshot.item || previous.stationId != snapshot.stationId
        ) {
            cancelPending()
            if (previous?.stationId != snapshot.stationId) {
                attempts = 0
                failedUrls.clear()
            }
        }
        val now = clockMs()
        playingSinceMs?.let { since ->
            if (now - since >= stablePlaybackMs) {
                attempts = 0
                failedUrls.clear()
            }
        }
        if (!eligible(snapshot) && (pending != null || previous?.playWhenReady == true)) {
            cancelPending()
        }
        // READY, buffering and focus suppression are not evidence of stable playback.
        playingSinceMs = if (eligible(snapshot) && snapshot.isPlaying) playingSinceMs ?: now else null
        observed = snapshot
        return generation != previousGeneration
    }

    /** Invalidate even if a cancelled coroutine has already resumed on the main looper. */
    fun cancelPending() {
        generation++
        pending = null
        claimed = null
        playingSinceMs = null
    }

    fun claim(retry: Retry, snapshot: Snapshot): Boolean {
        observe(snapshot)
        if (pending !== retry || retry.generation != generation || !eligible(snapshot)) return false
        pending = null
        claimed = retry
        return true
    }

    /** Only our own committed fallback may replace an item without ending its recovery context. */
    fun adoptRetryItem(retry: Retry, item: Any): Boolean {
        if (claimed !== retry || retry.generation != generation) return false
        observed = observed?.copy(item = item, url = retry.url, isPlaying = false, stopped = false)
        playingSinceMs = null
        claimed = null
        return true
    }

    private fun eligible(snapshot: Snapshot): Boolean = snapshot.item != null &&
        snapshot.stationId != null && snapshot.url.isNotBlank() && snapshot.playWhenReady && !snapshot.stopped
}
