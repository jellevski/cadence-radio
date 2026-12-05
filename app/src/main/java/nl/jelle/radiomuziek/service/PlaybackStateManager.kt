package nl.jelle.radiomuziek.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.jelle.radiomuziek.model.MediaType
import nl.jelle.radiomuziek.model.SleepTimerState

/**
 * Centrale statusbeheerder voor niet-standaard Media3 spelerstatussen zoals
 * radio retry-tellers, foutmeldingen en de slaaptimer.
 */
object PlaybackStateManager {

    private val _currentMediaType = MutableStateFlow<MediaType?>(null)
    val currentMediaType: StateFlow<MediaType?> = _currentMediaType.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _radioErrorMessage = MutableStateFlow<String?>(null)
    val radioErrorMessage: StateFlow<String?> = _radioErrorMessage.asStateFlow()

    private val _radioRetryAttempt = MutableStateFlow(0)
    val radioRetryAttempt: StateFlow<Int> = _radioRetryAttempt.asStateFlow()

    private val _sleepTimerState = MutableStateFlow(SleepTimerState())
    val sleepTimerState: StateFlow<SleepTimerState> = _sleepTimerState.asStateFlow()

    private val _castDeviceName = MutableStateFlow<String?>(null)
    val castDeviceName: StateFlow<String?> = _castDeviceName.asStateFlow()

    fun setCurrentMediaType(type: MediaType?) {
        _currentMediaType.value = type
    }

    fun setIsBuffering(buffering: Boolean) {
        _isBuffering.value = buffering
    }

    fun setRadioError(errorMessage: String?, attempt: Int = 0) {
        _radioErrorMessage.value = errorMessage
        _radioRetryAttempt.value = attempt
    }

    fun clearRadioError() {
        _radioErrorMessage.value = null
        _radioRetryAttempt.value = 0
    }

    fun setSleepTimerState(state: SleepTimerState) {
        _sleepTimerState.value = state
    }

    fun setCastDeviceName(name: String?) {
        _castDeviceName.value = name
    }
}
