package com.example.library

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object MetadataHelper {

    fun resolutionLabel(width: Int, height: Int): String {
        val shortSide = min(width, height)
        val longSide = max(width, height)
        return when {
            shortSide <= 0 || longSide <= 0 -> ""
            shortSide >= 2160 || longSide >= 3840 -> "4K"
            shortSide >= 1440 || longSide >= 2560 -> "1440p"
            shortSide >= 1080 || longSide >= 1920 -> "1080p"
            shortSide >= 720 || longSide >= 1280 -> "720p"
            shortSide >= 480 || longSide >= 854 -> "480p"
            else -> "${shortSide}p"
        }
    }

    fun fpsLabel(fps: Float): String {
        if (fps <= 30.5f) return ""
        val rounded = fps.roundToInt()
        return "${rounded}fps"
    }

    fun formatDurationClock(durationMs: Long): String {
        if (durationMs <= 0L) return "00:00"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDurationMinutes(durationMs: Long): String {
        if (durationMs <= 0L) return "0min"
        val minutes = ((durationMs + 30_000L) / 60_000L).coerceAtLeast(1L)
        return "${minutes}min"
    }

    fun formatFileSize(bytes: Long, locale: Locale = Locale.getDefault()): String {
        if (bytes <= 0L) return "0 MB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        val nf = NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = if (gb >= 1.0) 1 else 0
        }
        return when {
            gb >= 1.0 -> "${nf.format(gb)} GB"
            mb >= 1.0 -> "${nf.format(mb)} MB"
            else -> "${nf.format(kb.coerceAtLeast(1.0))} KB"
        }
    }

    fun formatBitrate(bps: Long): String {
        if (bps <= 0L) return "—"
        val mbps = bps / 1_000_000.0
        return if (mbps >= 1.0) {
            String.format(Locale.getDefault(), "%.1f Mbps", mbps)
        } else {
            String.format(Locale.getDefault(), "%d kbps", (bps / 1000L).coerceAtLeast(1L))
        }
    }

    fun buildMetadataLine(
        width: Int,
        height: Int,
        fps: Float,
        durationMs: Long,
        sizeBytes: Long?
    ): String {
        val parts = mutableListOf<String>()
        val res = resolutionLabel(width, height)
        if (res.isNotEmpty()) parts.add(res)
        val fpsStr = fpsLabel(fps)
        if (fpsStr.isNotEmpty()) {
            parts.add(fpsStr)
        } else if (durationMs > 0L) {
            parts.add(formatDurationMinutes(durationMs))
        }
        if (sizeBytes != null && sizeBytes > 0L) {
            parts.add(formatFileSize(sizeBytes))
        }
        return parts.joinToString(" • ").ifEmpty { formatDurationClock(durationMs) }
    }
}
