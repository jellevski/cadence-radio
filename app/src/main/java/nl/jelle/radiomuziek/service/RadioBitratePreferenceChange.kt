package nl.jelle.radiomuziek.service

import nl.jelle.radiomuziek.model.BitratePreference

/** A preference edit is not a play command. The service owns Player/retry effects. */
internal object RadioBitratePreferenceChange {
    data class Plan(val reload: Boolean, val prepare: Boolean, val playWhenReady: Boolean)

    fun plan(
        previous: BitratePreference,
        preference: BitratePreference,
        currentUrl: String?,
        targetUrl: String,
        playWhenReady: Boolean,
        stopped: Boolean,
        recovering: Boolean
    ): Plan? {
        // Replayed preferences must not bounce a working (or retrying) fallback.
        if (previous == preference) return null
        return Plan(
            reload = currentUrl != targetUrl || recovering,
            prepare = !stopped,
            playWhenReady = playWhenReady && !stopped
        )
    }
}
