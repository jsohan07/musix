package com.musix.app.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SleepTimerState(
    val isActive: Boolean = false,
    val remainingSeconds: Long = 0L,
    val isEndOfTrack: Boolean = false
)

class SleepTimerManager(
    private val coroutineScope: CoroutineScope,
    private val onTimerExpired: () -> Unit
) {
    private val _timerState = MutableStateFlow(SleepTimerState())
    val timerState: StateFlow<SleepTimerState> = _timerState.asStateFlow()

    private var countdownJob: Job? = null

    fun startTimer(minutes: Int) {
        stopTimer()
        val totalSeconds = minutes * 60L
        _timerState.value = SleepTimerState(
            isActive = true,
            remainingSeconds = totalSeconds,
            isEndOfTrack = false
        )

        countdownJob = coroutineScope.launch(Dispatchers.Main) {
            var remaining = totalSeconds
            while (isActive && remaining > 0) {
                delay(1000L)
                remaining--
                _timerState.value = _timerState.value.copy(remainingSeconds = remaining)
            }
            if (isActive && remaining <= 0) {
                _timerState.value = SleepTimerState()
                onTimerExpired()
            }
        }
    }

    fun startEndOfTrackTimer() {
        stopTimer()
        _timerState.value = SleepTimerState(
            isActive = true,
            remainingSeconds = 0L,
            isEndOfTrack = true
        )
    }

    fun onTrackEnded() {
        if (_timerState.value.isActive && _timerState.value.isEndOfTrack) {
            stopTimer()
            onTimerExpired()
        }
    }

    fun addMinutes(minutes: Int) {
        val current = _timerState.value.remainingSeconds
        val updated = current + minutes * 60L
        _timerState.value = _timerState.value.copy(remainingSeconds = updated)
    }

    fun stopTimer() {
        countdownJob?.cancel()
        countdownJob = null
        _timerState.value = SleepTimerState()
    }
}
