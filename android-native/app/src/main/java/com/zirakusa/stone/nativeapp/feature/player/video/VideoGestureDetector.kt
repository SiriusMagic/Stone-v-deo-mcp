package com.zirakusa.stone.nativeapp.feature.player.video

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

/** What the picture does with each kind of touch; the overlay decides what each one means. */
internal class VideoGestureCallbacks(
    val onTap: () -> Unit,
    /** Second tap of a double tap, at [x] of [width]. */
    val onDoubleTap: (x: Float, width: Float) -> Unit,
    /** True while a double-tap seek is still accumulating: then a single tap counts at once. */
    val streakActive: () -> Boolean,
    val onStreakTap: (x: Float, width: Float) -> Unit,
    val onVertical: (leftSide: Boolean, delta: Float) -> Unit,
    /** Horizontal drag as a fraction of the width (negative = to the left). */
    val onHorizontalDrag: (fraction: Float) -> Unit,
    val onHorizontalEnd: (fraction: Float, cancelled: Boolean) -> Unit,
    val onHold: (Boolean) -> Unit,
    /** While zoomed in, one finger moves the picture instead of seeking or adjusting. */
    val zoomed: () -> Boolean,
    val onTransform: (zoom: Float, panX: Float, panY: Float) -> Unit,
)

/**
 * The picture's gestures, or none at all while [locked] (Bloqueo táctil): the touch handler is not even attached,
 * so taps, swipes, holds and pinches all fall through to nothing.
 */
internal fun androidx.compose.ui.Modifier.videoGestures(locked: Boolean, callbacks: VideoGestureCallbacks) =
    if (locked) this else this.then(androidx.compose.ui.Modifier.pointerInput(callbacks) { detectVideoGestures(callbacks) })

private enum class DragMode { NONE, VERTICAL, HORIZONTAL, PAN, PINCH }

/**
 * One gesture at a time: the first clear movement fixes what the drag does. Two fingers always zoom.
 * Touches that start on the outermost [EDGE_DP] of each side are left to Android's back gesture.
 */
internal suspend fun PointerInputScope.detectVideoGestures(callbacks: VideoGestureCallbacks) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val edge = EDGE_DP * density
        val onEdge = down.position.x < edge || down.position.x > size.width - edge
        val width = size.width.toFloat().coerceAtLeast(1f)
        var totalX = 0f
        var totalY = 0f
        var mode = DragMode.NONE
        var holding = false
        while (true) {
            // Holding still past the long-press timeout plays faster until the finger lifts.
            val waitMs = viewConfiguration.longPressTimeoutMillis -
                (android.os.SystemClock.uptimeMillis() - down.uptimeMillis)
            val event = if (mode == DragMode.NONE && !holding) withTimeoutOrNull(waitMs.coerceAtLeast(1)) { awaitPointerEvent() }
                else awaitPointerEvent()
            if (event == null) { holding = true; callbacks.onHold(true); continue }
            val pressed = event.changes.filter { it.pressed }
            if (pressed.isEmpty()) break
            if (pressed.size >= 2 && !holding) {
                if (mode == DragMode.HORIZONTAL) callbacks.onHorizontalEnd(totalX / width, true)
                mode = DragMode.PINCH
                val pan = event.calculatePan()
                callbacks.onTransform(event.calculateZoom(), pan.x, pan.y)
                event.changes.forEach { it.consume() }
                continue
            }
            val change = pressed.first()
            val delta = change.positionChange()
            if (mode == DragMode.PINCH) {
                callbacks.onTransform(1f, delta.x, delta.y); change.consume(); continue
            }
            totalX += delta.x
            totalY += delta.y
            if (holding) { change.consume(); continue }
            if (mode == DragMode.NONE && maxOf(abs(totalX), abs(totalY)) > viewConfiguration.touchSlop) {
                mode = when {
                    callbacks.zoomed() -> DragMode.PAN
                    onEdge -> DragMode.NONE
                    abs(totalY) >= abs(totalX) -> DragMode.VERTICAL
                    else -> DragMode.HORIZONTAL
                }
                if (mode == DragMode.NONE) break
            }
            when (mode) {
                DragMode.PAN -> callbacks.onTransform(1f, delta.x, delta.y)
                DragMode.VERTICAL -> callbacks.onVertical(down.position.x < width / 2f,
                    (-delta.y / size.height.toFloat().coerceAtLeast(1f)).coerceIn(-.12f, .12f))
                DragMode.HORIZONTAL -> callbacks.onHorizontalDrag(totalX / width)
                else -> Unit
            }
            if (mode != DragMode.NONE) change.consume()
        }
        if (holding) { callbacks.onHold(false); return@awaitEachGesture }
        if (mode == DragMode.HORIZONTAL) { callbacks.onHorizontalEnd(totalX / width, false); return@awaitEachGesture }
        if (mode != DragMode.NONE || onEdge && maxOf(abs(totalX), abs(totalY)) > viewConfiguration.touchSlop) return@awaitEachGesture
        if (callbacks.streakActive()) { callbacks.onStreakTap(down.position.x, width); return@awaitEachGesture }
        // Waiting briefly for a second pointer-down keeps double tap without making a single tap impossible.
        val secondDown = withTimeoutOrNull(android.view.ViewConfiguration.getDoubleTapTimeout().toLong()) {
            awaitFirstDown(requireUnconsumed = false)
        }
        if (secondDown == null) { callbacks.onTap(); return@awaitEachGesture }
        var secondMoved = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull() ?: break
            if (!change.pressed) break
            if ((change.position - secondDown.position).getDistance() > viewConfiguration.touchSlop) secondMoved = true
            change.consume()
        }
        if (!secondMoved) callbacks.onDoubleTap(secondDown.position.x, width)
    }
}

/** Width of the strip on each side left to Android's back gesture. */
private const val EDGE_DP = 18f
