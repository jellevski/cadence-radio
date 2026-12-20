package nl.jelle.radiomuziek.service

import nl.jelle.radiomuziek.model.BitratePreference
import org.junit.Assert.*
import org.junit.Test

class RadioBitratePreferenceChangeTest {
    private fun change(
        previous: BitratePreference = BitratePreference.HIGH,
        preference: BitratePreference = BitratePreference.LOW,
        currentUrl: String = "high",
        targetUrl: String = "low",
        playWhenReady: Boolean = true,
        stopped: Boolean = false,
        recovering: Boolean = false
    ) = RadioBitratePreferenceChange.plan(
        previous, preference, currentUrl, targetUrl, playWhenReady, stopped, recovering
    )

    @Test fun bufferingReloadPreservesPlayIntent() {
        val plan = change()!!
        assertTrue(plan.reload)
        assertTrue(plan.prepare)
        assertTrue(plan.playWhenReady)
    }

    @Test fun pendingRecoveryIsReplacedEvenWhenPreferredUrlIsAlreadyLoaded() {
        val plan = change(currentUrl = "low", recovering = true)!!
        assertTrue(plan.reload)
        assertTrue(plan.prepare)
        assertTrue(plan.playWhenReady)
    }

    @Test fun pausedPlayerNeverGainsPlayIntent() {
        for (recovering in listOf(false, true)) {
            val plan = change(playWhenReady = false, recovering = recovering)!!
            assertTrue(plan.reload)
            assertFalse(plan.playWhenReady)
        }
    }

    @Test fun cleanStopDoesNotPrepareOrReviveRetainedPlayIntent() {
        val plan = change(stopped = true)!!
        assertTrue(plan.reload)
        assertFalse(plan.prepare)
        assertFalse(plan.playWhenReady)
    }

    @Test fun repeatedPreferenceCannotBounceFallbackOrCancelItsRetry() {
        for (recovering in listOf(false, true)) {
            assertNull(change(preference = BitratePreference.HIGH, recovering = recovering))
        }
    }

    @Test fun initialAutoReplayDoesNotReloadAFallback() {
        assertNull(change(previous = BitratePreference.AUTO, preference = BitratePreference.AUTO))
    }

    @Test fun realChangeToSameHealthyUrlOnlyInvalidatesOldRecovery() {
        val plan = change(currentUrl = "low")!!
        assertFalse(plan.reload)
    }

    @Test fun preferenceReplacementRevokesTicketWithoutRenewingBudget() {
        val recovery = RadioRecoveryPolicy(clockMs = { 0L })
        val owner = Any()
        val before = RadioRecoveryPolicy.Snapshot(owner, Any(), "radio", "high", true, false)
        val retry = recovery.onFailure(before, listOf("high", "medium", "low"))!!
        assertEquals("medium", retry.url)
        assertTrue(change(recovering = recovery.hasPendingRetry)!!.reload)
        recovery.cancelPending()
        val after = before.copy(item = Any(), url = "low")
        assertFalse(recovery.claim(retry, after))
        assertEquals(1, recovery.attempts)
        val next = recovery.onFailure(after, listOf("high", "medium", "low"))!!
        assertEquals(2, next.attempt)
        assertEquals("medium", next.url)
    }
}
