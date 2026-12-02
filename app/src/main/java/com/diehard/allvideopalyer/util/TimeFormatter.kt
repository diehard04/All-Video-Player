package com.diehard.allvideopalyer.util

import java.util.Locale

object TimeFormatter {
    fun format(milliseconds: Long): String {
        val seconds = milliseconds.coerceAtLeast(0L) / 1000L
        return String.format(
            Locale.US, "%02d:%02d:%02d",
            seconds / 3600, (seconds % 3600) / 60, seconds % 60
        )
    }

    fun fileSize(bytes: Long): String = when {
        bytes >= 1_000_000_000L -> String.format(Locale.US, "%.1f GB", bytes / 1_000_000_000.0)
        bytes >= 1_000_000L -> String.format(Locale.US, "%.1f MB", bytes / 1_000_000.0)
        bytes >= 1_000L -> String.format(Locale.US, "%.1f KB", bytes / 1_000.0)
        else -> "$bytes B"
    }
}
