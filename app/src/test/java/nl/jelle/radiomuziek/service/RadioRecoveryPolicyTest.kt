package nl.jelle.radiomuziek.service

import org.junit.Assert.*
import org.junit.Test

class RadioRecoveryPolicyTest {
    private var now = 0L
    private val policy = RadioRecoveryPolicy(clockMs = { now })
    private val owner = Any()
    private var item = Any()
    private fun snapshot(
        url: String = "A",
        playing: Boolean = false,
        playWhenReady: Boolean = true
    ) = RadioRecoveryPolicy.Snapshot(owner, item, "radio", url, playWhenReady, playing)

    @Test
    fun pendingRadioRetryCannotStartPodcastB() {
        val retry = policy.onFailure(snapshot(), listOf("A"))!!
        val podcast = snapshot().copy(item = Any(), stationId = null, url = "podcast-B", playWhenReady = false)
        policy.observe(podcast)
        now = 60_000L
        assertFalse(policy.claim(retry, podcast))
    }

    @Test
    fun pauseRevokesRetryEvenAfterResumeOfTheSameItem() {
        val retry = policy.onFailure(snapshot(), listOf("A"))!!
        policy.observe(snapshot().copy(playWhenReady = false))
        policy.observe(snapshot())
        assertFalse(policy.claim(retry, snapshot()))
        assertEquals("Pause does not renew the failure budget", 1, policy.attempts)
    }

    @Test
    fun stopRevokesRetryEvenWhenPlayerRetainsPlayWhenReady() {
        val retry = policy.onFailure(snapshot(), listOf("A"))!!
        policy.observe(snapshot().copy(stopped = true))
        assertFalse(policy.claim(retry, snapshot()))
    }

    @Test
    fun playerTransferRevokesRetryEvenAfterReturningToTheOldPlayer() {
        val retry = policy.onFailure(snapshot(), listOf("A"))!!
        policy.observe(snapshot().copy(owner = Any()))
        policy.observe(snapshot())
        assertFalse(policy.claim(retry, snapshot()))
    }

    @Test
    fun externalReplacementOfTheSameStationRevokesRetry() {
        val retry = policy.onFailure(snapshot(), listOf("A"))!!
        item = Any()
        assertFalse(policy.claim(retry, snapshot()))
        assertEquals(1, policy.attempts)
    }

    @Test
    fun stationChangeRevokesRetryAndStartsANewBudget() {
        val retry = policy.onFailure(snapshot(), listOf("A"))!!
        val stationB = snapshot().copy(item = Any(), stationId = "radio-B", url = "B")
        assertFalse(policy.claim(retry, stationB))
        assertEquals(1, policy.onFailure(stationB, listOf("B"))!!.attempt)
    }

    @Test
    fun duplicateErrorOrEofKeepsOnePendingRetry() {
        val retry = policy.onFailure(snapshot(), listOf("A"))!!
        assertNull(policy.onFailure(snapshot(), listOf("A")))
        assertEquals(1, policy.attempts)
        assertTrue(policy.claim(retry, snapshot()))
        assertFalse("A retry ticket is single use", policy.claim(retry, snapshot()))
    }

    @Test
    fun nonRadioAndPausedEofNeverRetry() {
        assertNull(policy.onFailure(snapshot().copy(stationId = null), listOf("A")))
        assertNull(policy.onFailure(snapshot().copy(playWhenReady = false), listOf("A")))
        assertEquals(0, policy.attempts)
    }

    @Test
    fun bufferingAndSuppressionAreNotUserPause() {
        val retry = policy.onFailure(snapshot(), listOf("A"))!!
        now = 90_000L
        policy.observe(snapshot(playing = false))
        assertEquals("Not playing is not stable playback", 1, policy.attempts)
        assertTrue(policy.claim(retry, snapshot(playing = false)))
    }

    @Test
    fun shortPlaybackRetainsFailedUrlsAndBudget() {
        val retry = policy.onFailure(snapshot(), listOf("A", "B", "C"))!!
        assertEquals("B", retry.url)
        assertTrue(policy.claim(retry, snapshot()))
        policy.observe(snapshot("B", playing = true))
        now = 100L
        val next = policy.onFailure(snapshot("B"), listOf("A", "B", "C"))!!
        assertEquals("C", next.url)
        assertEquals(2, next.attempt)
        assertEquals(2000L, next.delayMs)
    }

    @Test
    fun ownFallbackItemKeepsBudgetAndFailedUrls() {
        val retry = policy.onFailure(snapshot(), listOf("A", "B", "C"))!!
        assertTrue(policy.claim(retry, snapshot()))
        val replacement = Any()
        assertTrue(policy.adoptRetryItem(retry, replacement))
        item = replacement
        assertFalse("Own replacement must not invalidate its recovery generation", policy.observe(snapshot("B", playing = true)))
        now = 100L
        val next = policy.onFailure(snapshot("B"), listOf("A", "B", "C"))!!
        assertEquals(2, next.attempt)
        assertEquals("C", next.url)
    }

    @Test
    fun pendingRadioRetryDoesNotLookLikeAUserStopToWishlistRecording() {
        assertTrue(policy.shouldNotifyWishlistOnTerminalState())
        policy.onFailure(snapshot(), listOf("A", "B"))
        assertFalse(policy.shouldNotifyWishlistOnTerminalState())
        policy.cancelPending()
        assertTrue(policy.shouldNotifyWishlistOnTerminalState())
    }

    @Test
    fun visibleErrorClearsAsSoonAsRecoveryIsPlayingWithoutResettingBudget() {
        val state = snapshot(playing = true)
        policy.onFailure(state.copy(isPlaying = false), listOf("A", "B"))
        assertTrue(policy.shouldClearVisibleError(state))
        assertEquals("Presentation recovery must not reset retry budget", 1, policy.attempts)
    }

    @Test
    fun visibleErrorStaysForBufferingOrPausedRadio() {
        assertFalse(policy.shouldClearVisibleError(snapshot(playing = false)))
        assertFalse(policy.shouldClearVisibleError(snapshot(playing = true, playWhenReady = false)))
    }

    @Test
    fun budgetResetsOnlyAfterThirtySecondsOfActualPlayback() {
        val state = snapshot()
        assertTrue(policy.claim(policy.onFailure(state, listOf("A", "B"))!!, state))
        policy.observe(snapshot(playing = true))
        now = 29_999L
        policy.observe(snapshot(playing = true))
        assertEquals("Short READY/playback must retain the budget", 1, policy.attempts)
        now = 30_000L
        policy.observe(snapshot(playing = true))
        assertEquals("A stable playing interval renews the budget", 0, policy.attempts)
        assertEquals("Failed URLs are also renewed after stability", "B", policy.onFailure(snapshot(), listOf("A", "B"))!!.url)
    }

    @Test
    fun allAlternativesShareTheFiveAttemptBudget() {
        val urls = ('A'..'J').map { it.toString() }
        var current = "A"
        repeat(5) { index ->
            val state = snapshot(current)
            val retry = policy.onFailure(state, urls)!!
            assertEquals(index + 1, retry.attempt)
            assertTrue(policy.claim(retry, state))
            current = retry.url
        }
        assertNull("Even an unused alternative must not bypass the budget", policy.onFailure(snapshot(current), urls))
        assertEquals(5, policy.attempts)
    }
}
