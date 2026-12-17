package com.musix.app.ui.dashboard

import java.util.Locale

fun formatSpeedLabel(speed: Float): String {
    val hundredths = Math.round(speed * 100f)
    return when {
        hundredths % 100 == 0 -> "${hundredths / 100}x"
        hundredths % 10 == 0 -> String.format(Locale.US, "%.1fx", hundredths / 100.0)
        else -> String.format(Locale.US, "%.2fx", hundredths / 100.0)
    }
}

fun formatTimerDuration(totalSeconds: Long): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0L)
    val mins = safeSeconds / 60
    val secs = safeSeconds % 60
    return if (mins >= 60) {
        val hrs = mins / 60
        val remainingMins = mins % 60
        String.format(Locale.US, "%d:%02d:%02d", hrs, remainingMins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
