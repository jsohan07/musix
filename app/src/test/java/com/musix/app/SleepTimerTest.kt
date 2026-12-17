package com.musix.app

import com.google.common.truth.Truth.assertThat
import com.musix.app.playback.SleepTimerManager
import com.musix.app.ui.dashboard.formatTimerDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SleepTimerTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun formatTimerDuration_formatsSecondsCorrectly() {
        assertThat(formatTimerDuration(45L)).isEqualTo("00:45")
        assertThat(formatTimerDuration(150L)).isEqualTo("02:30")
        assertThat(formatTimerDuration(3600L)).isEqualTo("1:00:00")
        assertThat(formatTimerDuration(3665L)).isEqualTo("1:01:05")
    }

    @Test
    fun sleepTimer_startTimer_setsInitialStateAndPreservesAddMinutesAcrossTicks() = runTest(testDispatcher) {
        val testScope = TestScope(testDispatcher)
        val manager = SleepTimerManager(testScope) { }

        manager.startTimer(15) // 15 mins = 900 seconds
        assertThat(manager.timerState.value.isActive).isTrue()
        assertThat(manager.timerState.value.remainingSeconds).isEqualTo(900L)
        assertThat(manager.timerState.value.isEndOfTrack).isFalse()

        testScope.runCurrent()
        testScope.advanceTimeBy(1000L)
        testScope.runCurrent()
        assertThat(manager.timerState.value.remainingSeconds).isEqualTo(899L)

        // Adding 5 minutes must persist across subsequent countdown ticks
        manager.addMinutes(5)
        assertThat(manager.timerState.value.remainingSeconds).isEqualTo(1199L)

        testScope.advanceTimeBy(1000L)
        testScope.runCurrent()
        assertThat(manager.timerState.value.remainingSeconds).isEqualTo(1198L)

        manager.stopTimer()
        assertThat(manager.timerState.value.isActive).isFalse()
    }

    @Test
    fun sleepTimer_endOfTrack_triggersOnTrackEnded() {
        val testScope = TestScope(testDispatcher)
        var expired = false

        val manager = SleepTimerManager(testScope) {
            expired = true
        }

        manager.startEndOfTrackTimer()
        assertThat(manager.timerState.value.isActive).isTrue()
        assertThat(manager.timerState.value.isEndOfTrack).isTrue()

        manager.onTrackEnded()
        assertThat(expired).isTrue()
        assertThat(manager.timerState.value.isActive).isFalse()
    }
}
