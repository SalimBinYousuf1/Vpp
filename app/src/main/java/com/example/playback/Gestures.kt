package com.example.playback

import com.example.library.AspectRatioMode
import kotlin.math.roundToLong

object GestureMath {
    const val FULL_WIDTH_SEEK_MS = 120_000L

    /**
     * Full screen width equals 120 seconds, capped by video duration.
     */
    fun calculateSeekDeltaMs(
        dragDeltaPx: Float,
        containerWidthPx: Float,
        durationMs: Long
    ): Long {
        if (containerWidthPx <= 0f || durationMs <= 0L) return 0L
        val maxSpan = minOf(FULL_WIDTH_SEEK_MS, durationMs)
        val fraction = dragDeltaPx / containerWidthPx
        return (fraction * maxSpan).roundToLong()
    }

    fun clampTargetPositionMs(
        startPositionMs: Long,
        deltaMs: Long,
        durationMs: Long
    ): Long {
        if (durationMs <= 0L) return 0L
        return (startPositionMs + deltaMs).coerceIn(0L, durationMs)
    }

    /**
     * Dragging UP (negative dy) increases value; dragging DOWN (positive dy) decreases value.
     * Full gesture span (65% of height) covers 0f..1f.
     */
    fun calculateVerticalAdjustment(
        currentNormalized: Float,
        dragDeltaY: Float,
        containerHeightPx: Float
    ): Float {
        if (containerHeightPx <= 0f) return currentNormalized.coerceIn(0f, 1f)
        val sensitivitySpan = containerHeightPx * 0.65f
        val delta = -dragDeltaY / sensitivitySpan
        return (currentNormalized + delta).coerceIn(0f, 1f)
    }

    fun nextAspectModeOnPinch(current: AspectRatioMode, scaleFactor: Float): AspectRatioMode {
        return if (scaleFactor > 1.06f) {
            when (current) {
                AspectRatioMode.FIT, AspectRatioMode.RATIO_16_9, AspectRatioMode.RATIO_4_3 -> AspectRatioMode.FILL
                AspectRatioMode.FILL -> AspectRatioMode.CROP_2X
                AspectRatioMode.CROP_2X -> AspectRatioMode.CROP_2X
            }
        } else if (scaleFactor < 0.94f) {
            when (current) {
                AspectRatioMode.CROP_2X -> AspectRatioMode.FILL
                else -> AspectRatioMode.FIT
            }
        } else {
            current
        }
    }
}
