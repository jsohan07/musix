package com.musix.app.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

data class SleepTimerState(
    val isActive: Boolean = false,
    val remainingSeconds: Long = 0L,
    val isEndOfTrack: Boolean = false
)

/**
 * Coordinates sleep timer countdowns and end-of-track auto-pause triggers
 * independently of playback speed changes.
 */
class SleepTimerManager(
    private val coroutineScope: CoroutineScope,
    private val onTimerExpired: () -> Unit
) {
    private val _timerState = MutableStateFlow(SleepTimerState())
    val timerState: StateFlow<SleepTimerState> = _timerState.asStateFlow()

    private val remainingSecondsAtomic = AtomicLong(0L)
    private var countdownJob: Job? = null

    fun startTimer(minutes: Int) {
        if (minutes <= 0) {
            stopTimer()
            return
        }
        stopTimer()
        val totalSeconds = minutes * 60L
        remainingSecondsAtomic.set(totalSeconds)
        _timerState.value = SleepTimerState(
            isActive = true,
            remainingSeconds = totalSeconds,
            isEndOfTrack = false
        )

        countdownJob = coroutineScope.launch(Dispatchers.Main) {
            while (isActive) {
                val current = remainingSecondsAtomic.get()
                if (current <= 0L) break
                delay(1000L)
                if (!isActive) break
                val next = remainingSecondsAtomic.decrementAndGet().coerceAtLeast(0L)
                _timerState.update { state ->
                    if (state.isActive && !state.isEndOfTrack) {
                        state.copy(remainingSeconds = next)
                    } else {
                        state
                    }
                }
                if (next <= 0L) {
                    _timerState.value = SleepTimerState()
                    onTimerExpired()
                    break
                }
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
        if (minutes <= 0) return
        val currentState = _timerState.value
        if (!currentState.isActive || currentState.isEndOfTrack) return
        val updated = remainingSecondsAtomic.addAndGet(minutes * 60L)
        _timerState.update { it.copy(remainingSeconds = updated) }
    }

    fun stopTimer() {
        countdownJob?.cancel()
        countdownJob = null
        remainingSecondsAtomic.set(0L)
        _timerState.value = SleepTimerState()
    }
}
