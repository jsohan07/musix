package com.musix.app

import com.google.common.truth.Truth.assertThat
import com.musix.app.util.TimeUtils
import org.junit.Test

class TimeUtilsTest {

    @Test
    fun formatDuration_zeroOrNegative_returnsZeroTime() {
        assertThat(TimeUtils.formatDuration(0L)).isEqualTo("00:00")
        assertThat(TimeUtils.formatDuration(-500L)).isEqualTo("00:00")
    }

    @Test
    fun formatDuration_secondsOnly_formatsCorrectly() {
        assertThat(TimeUtils.formatDuration(45_000L)).isEqualTo("00:45")
        assertThat(TimeUtils.formatDuration(9_000L)).isEqualTo("00:09")
    }

    @Test
    fun formatDuration_minutesAndSeconds_formatsCorrectly() {
        // 3 minutes, 35 seconds = 215_000 ms
        assertThat(TimeUtils.formatDuration(215_000L)).isEqualTo("03:35")
        // 12 minutes, 8 seconds = 728_000 ms
        assertThat(TimeUtils.formatDuration(728_000L)).isEqualTo("12:08")
    }

    @Test
    fun formatDuration_hoursMinutesSeconds_formatsCorrectly() {
        // 1 hour, 1 minute, 5 seconds = 3_665_000 ms
        assertThat(TimeUtils.formatDuration(3_665_000L)).isEqualTo("01:01:05")
        // 2 hours, 15 minutes, 0 seconds = 8_100_000 ms
        assertThat(TimeUtils.formatDuration(8_100_000L)).isEqualTo("02:15:00")
    }
}
