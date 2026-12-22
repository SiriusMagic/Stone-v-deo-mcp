package com.zirakusa.stone.core

import kotlin.math.abs

/**
 * Pure maths of Stone Video's gestures on the picture (no Compose), with tests.
 * Every threshold here is Stone Video's own choice.
 */
object SwipeSeek {
    /** A full screen width covers a fifth of the video, at least 20 s and at most 6 min. */
    const val MIN_SPAN_MS = 20_000L
    const val MAX_SPAN_MS = 6 * 60_000L

    fun spanMs(durationMs: Long): Long =
        (durationMs / 5).coerceIn(MIN_SPAN_MS, MAX_SPAN_MS).coerceAtMost(durationMs.coerceAtLeast(0))

    /** Target of a drag of [dragFraction] of the width (negative = back), kept inside the video. */
    fun target(startMs: Long, dragFraction: Float, durationMs: Long): Long {
        if (durationMs <= 0) return startMs.coerceAtLeast(0)
        val moved = (spanMs(durationMs) * dragFraction.coerceIn(-1f, 1f)).toLong()
        return (startMs + moved).coerceIn(0L, (durationMs - 1_000L).coerceAtLeast(0L))
    }
}

/** Where a double tap landed: the outer thirds-and-a-bit seek, the middle plays or pauses. */
enum class TapZone {
    BACK, MIDDLE, FORWARD;

    companion object {
        const val SIDE_FRACTION = 0.36f

        fun of(x: Float, width: Float): TapZone {
            if (width <= 0f) return MIDDLE
            val fraction = x / width
            return when {
                fraction < SIDE_FRACTION -> BACK
                fraction > 1f - SIDE_FRACTION -> FORWARD
                else -> MIDDLE
            }
        }
    }
}

/**
 * Accumulating double tap: the first double tap on a side jumps [STEP_MS]; every further tap on the same
 * side within [WINDOW_MS] adds another step. The total is what the screen shows («+30 s»).
 */
class SeekStreak(private val stepMs: Long = STEP_MS, private val windowMs: Long = WINDOW_MS) {
    var zone: TapZone? = null; private set
    var totalMs: Long = 0L; private set
    private var lastTapMs = Long.MIN_VALUE

    fun active(nowMs: Long): Boolean = zone != null && nowMs - lastTapMs <= windowMs

    /** Registers a tap on [tapZone]; returns the signed jump for this tap (0 for the middle). */
    fun tap(tapZone: TapZone, nowMs: Long): Long {
        if (tapZone == TapZone.MIDDLE) { reset(); return 0L }
        if (!active(nowMs) || tapZone != zone) { zone = tapZone; totalMs = 0L }
        lastTapMs = nowMs
        val jump = if (tapZone == TapZone.BACK) -stepMs else stepMs
        totalMs += abs(jump)
        return jump
    }

    fun reset() { zone = null; totalMs = 0L; lastTapMs = Long.MIN_VALUE }

    companion object {
        const val STEP_MS = 10_000L
        const val WINDOW_MS = 750L
    }
}

/** Pinch zoom and pan of the picture: 1× to 4×, never showing past the picture's edges. */
data class VideoZoom(val scale: Float = 1f, val offsetX: Float = 0f, val offsetY: Float = 0f) {
    val zoomed: Boolean get() = scale > 1.01f

    /** Applies a pinch factor and a pan, then keeps the picture covering the frame of [width]×[height]. */
    fun transform(zoomFactor: Float, panX: Float, panY: Float, width: Float, height: Float): VideoZoom {
        val nextScale = (scale * zoomFactor).coerceIn(MIN, MAX)
        return VideoZoom(nextScale, offsetX + panX, offsetY + panY).clamped(width, height)
    }

    fun clamped(width: Float, height: Float): VideoZoom {
        val s = scale.coerceIn(MIN, MAX)
        val maxX = (s - 1f) * width / 2f
        val maxY = (s - 1f) * height / 2f
        return VideoZoom(s, offsetX.coerceIn(-maxX, maxX), offsetY.coerceIn(-maxY, maxY))
    }

    companion object {
        const val MIN = 1f
        const val MAX = 4f
        val NONE = VideoZoom()
    }
}

/** Playback speed range of Stone Video: 0.5× to 3.0× in steps of 0.1. */
object PlaybackSpeed {
    const val MIN = 0.5f
    const val MAX = 3.0f
    const val DEFAULT = 1f
    val presets = listOf(0.5f, 0.8f, 1f, 1.2f, 1.5f, 2f, 2.5f, 3f)

    /** Rounds to one decimal and keeps it inside the range. */
    fun normalize(value: Float): Float = (Math.round(value.coerceIn(MIN, MAX) * 10f) / 10f)

    fun isValid(value: Double): Boolean = value >= MIN - 1e-6 && value <= MAX + 1e-6
}
