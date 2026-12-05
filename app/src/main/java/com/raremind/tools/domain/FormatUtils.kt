package com.raremind.tools.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object FormatUtils {
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = bytes / 1024.0
        if (kb < 1.0) return "$bytes B"
        val mb = kb / 1024.0
        if (mb < 1.0) return String.format(Locale.US, "%.1f KB", kb)
        val gb = mb / 1024.0
        if (gb < 1.0) return String.format(Locale.US, "%.2f MB", mb)
        return String.format(Locale.US, "%.2f GB", gb)
    }

    fun savingsPercent(originalBytes: Long, compressedBytes: Long): Int {
        if (originalBytes <= 0L) return 0
        val ratio = (originalBytes - compressedBytes).toDouble() / originalBytes.toDouble()
        return (ratio * 100.0).roundToInt()
    }

    fun formatTimestamp(millis: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - millis
        return when {
            diff < 60_000L -> "Just now"
            diff < 3_600_000L -> "${diff / 60_000L}m ago"
            diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
            else -> SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(millis))
        }
    }
}
