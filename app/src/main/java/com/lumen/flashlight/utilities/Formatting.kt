package com.lumen.flashlight.utilities

import java.util.Locale

fun formatDuration(seconds: Long): String {
    val minutes = seconds.coerceAtLeast(0) / 60
    return when {
        minutes < 60 -> "${minutes}m"
        minutes < 60 * 24 -> "${minutes / 60}h ${minutes % 60}m"
        else -> "${minutes / (60 * 24)}d ${(minutes / 60) % 24}h"
    }
}

fun formatSessionDuration(seconds: Long): String {
    val elapsed = seconds.coerceAtLeast(0)
    val hours = elapsed / 3_600
    val minutes = (elapsed / 60) % 60
    val remainder = elapsed % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, remainder)
    } else {
        String.format(Locale.ROOT, "%02d:%02d", minutes, remainder)
    }
}
