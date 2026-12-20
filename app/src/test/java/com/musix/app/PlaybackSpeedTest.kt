package com.musix.app

import com.google.common.truth.Truth.assertThat
import com.musix.app.playback.PlaybackUiState
import com.musix.app.ui.dashboard.formatSpeedLabel
import org.junit.Test

class PlaybackSpeedTest {

    @Test
    fun playbackUiState_defaultSpeed_isOne() {
        val state = PlaybackUiState()
        assertThat(state.playbackSpeed).isEqualTo(1.0f)
    }

    @Test
    fun playbackUiState_customSpeed_isPreserved() {
        val state = PlaybackUiState(playbackSpeed = 1.25f)
        assertThat(state.playbackSpeed).isEqualTo(1.25f)

        val updatedState = state.copy(playbackSpeed = 1.75f)
        assertThat(updatedState.playbackSpeed).isEqualTo(1.75f)
    }

    @Test
    fun formatSpeedLabel_formatsCorrectlyWithoutFloatJitter() {
        assertThat(formatSpeedLabel(1.0f)).isEqualTo("1x")
        assertThat(formatSpeedLabel(2.0f)).isEqualTo("2x")
        assertThat(formatSpeedLabel(1.25f)).isEqualTo("1.25x")
        assertThat(formatSpeedLabel(0.75f)).isEqualTo("0.75x")
        assertThat(formatSpeedLabel(1.5f)).isEqualTo("1.5x")
        assertThat(formatSpeedLabel(0.5f)).isEqualTo("0.5x")
        assertThat(formatSpeedLabel(0.25f)).isEqualTo("0.25x")
        assertThat(formatSpeedLabel(2.5f)).isEqualTo("2.5x")
        assertThat(formatSpeedLabel(3.0f)).isEqualTo("3x")
        assertThat(formatSpeedLabel(1.1500001f)).isEqualTo("1.15x")
    }

    @Test
    fun speedAdaptedDuration_calculatesCorrectly() {
        val totalDurationMs = 600_000L // 10 minutes
        val currentPositionMs = 120_000L // 2 minutes in

        // At 1.0x
        val speed1x = 1.0f
        val remaining1x = ((totalDurationMs - currentPositionMs) / speed1x).toLong()
        val adaptedTotal1x = (totalDurationMs / speed1x).toLong()
        assertThat(remaining1x).isEqualTo(480_000L) // 8 minutes
        assertThat(adaptedTotal1x).isEqualTo(600_000L) // 10 minutes

        // At 2.0x
        val speed2x = 2.0f
        val remaining2x = ((totalDurationMs - currentPositionMs) / speed2x).toLong()
        val adaptedTotal2x = (totalDurationMs / speed2x).toLong()
        assertThat(remaining2x).isEqualTo(240_000L) // 4 minutes
        assertThat(adaptedTotal2x).isEqualTo(300_000L) // 5 minutes

        // At 0.5x
        val speedHalf = 0.5f
        val remainingHalf = ((totalDurationMs - currentPositionMs) / speedHalf).toLong()
        val adaptedTotalHalf = (totalDurationMs / speedHalf).toLong()
        assertThat(remainingHalf).isEqualTo(960_000L) // 16 minutes
        assertThat(adaptedTotalHalf).isEqualTo(1_200_000L) // 20 minutes
    }
}
