@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.zirakusa.stone.nativeapp.feature.player.video

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import com.zirakusa.stone.core.SeekStreak
import com.zirakusa.stone.core.SwipeSeek
import com.zirakusa.stone.core.TapZone
import com.zirakusa.stone.nativeapp.playback.StonePlaybackService
import com.zirakusa.stone.nativeapp.playback.control.PlaybackState
import com.zirakusa.stone.nativeapp.playback.control.PlaybackViewModel
import com.zirakusa.stone.nativeapp.feature.player.findActivity
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class VideoAdjustmentSide { Brightness, Volume }

internal data class VideoAdjustment(val side: VideoAdjustmentSide, val value: Float, val maxPercent: Int)

/** Live horizontal seek: where the drag started and where it would land. */
internal data class SeekPreview(val startMs: Long, val targetMs: Long, val durationMs: Long)

/** Accumulated double-tap jump shown on its side («+30 s»). */
internal data class StreakBadge(val zone: TapZone, val totalMs: Long, val serial: Int)

/**
 * Every touch on the picture: tap shows/hides the controls; double tap on the sides jumps (and keeps adding while
 * you tap), in the middle plays/pauses; vertical drags change brightness (left) and volume (right); horizontal
 * drags seek (or change video, per Ajustes › Vídeo); hold plays at 2×; two fingers zoom 1–4× and move the picture.
 */
@Composable internal fun VideoGestureOverlay(state: PlaybackState, playback: PlaybackViewModel,
    progress: Pair<Long, Long>, modifier: Modifier, onTap: () -> Unit) {
    val context = LocalContext.current
    var brightness by remember { mutableFloatStateOf(currentWindowBrightness(context)) }
    val maxVolumePercent = state.audioMode.maxVolumePercent
    var volume by remember { mutableFloatStateOf(state.volumePercent.toFloat().coerceIn(0f, maxVolumePercent.toFloat())) }
    var adjustment by remember { mutableStateOf<VideoAdjustment?>(null) }
    var seekPreview by remember { mutableStateOf<SeekPreview?>(null) }
    var badge by remember { mutableStateOf<StreakBadge?>(null) }
    var fastHold by remember { mutableStateOf(false) }
    var speedBeforeHold by remember { mutableFloatStateOf(1f) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val streak = remember { SeekStreak() }
    val currentProgress by rememberUpdatedState(progress)
    val currentState by rememberUpdatedState(state)
    val currentOnTap by rememberUpdatedState(onTap)
    // While a swipe is active the gesture owns its fractional value (STREAM_MUSIC has ~15 steps).
    LaunchedEffect(state.volumePercent, maxVolumePercent, adjustment == null) {
        if (adjustment == null) volume = state.volumePercent.toFloat().coerceIn(0f, maxVolumePercent.toFloat())
    }
    LaunchedEffect(adjustment) { if (adjustment != null) { delay(900); adjustment = null } }
    LaunchedEffect(badge) { if (badge != null) { delay(SeekStreak.WINDOW_MS + 150); badge = null } }
    LaunchedEffect(state.currentId) { VideoViewState.zoom = com.zirakusa.stone.core.VideoZoom.NONE }

    fun jump(zone: TapZone) {
        val now = android.os.SystemClock.uptimeMillis()
        val delta = streak.tap(zone, now)
        if (zone == TapZone.MIDDLE) { playback.toggle(); badge = null; return }
        seekVideoBy(playback, playback.progress(), delta)
        badge = StreakBadge(zone, streak.totalMs, (badge?.serial ?: 0) + 1)
    }
    val callbacks = remember(playback) {
        VideoGestureCallbacks(
            onTap = { currentOnTap() },
            onDoubleTap = { x, width -> jump(TapZone.of(x, width)) },
            streakActive = { streak.active(android.os.SystemClock.uptimeMillis()) },
            onStreakTap = { x, width ->
                val zone = TapZone.of(x, width)
                if (zone == streak.zone) jump(zone) else { streak.reset(); currentOnTap() }
            },
            onVertical = { leftSide, delta ->
                if (leftSide) {
                    brightness = (brightness + delta).coerceIn(.02f, 1f)
                    setWindowBrightness(context, brightness)
                    adjustment = VideoAdjustment(VideoAdjustmentSide.Brightness, brightness, 100)
                } else {
                    val max = currentState.audioMode.maxVolumePercent
                    volume = (volume + delta * max).coerceIn(0f, max.toFloat())
                    StonePlaybackService.setVolumePercent(volume.roundToInt(), showOverlay = false)
                    adjustment = VideoAdjustment(VideoAdjustmentSide.Volume, volume / max.toFloat(), max)
                }
            },
            onHorizontalDrag = { fraction ->
                if (VideoViewState.swipeMode == SwipeMode.SEEK) {
                    val (position, duration) = currentProgress
                    val start = seekPreview?.startMs ?: position
                    seekPreview = SeekPreview(start, SwipeSeek.target(start, fraction, duration), duration)
                }
            },
            onHorizontalEnd = { fraction, cancelled ->
                val preview = seekPreview
                seekPreview = null
                if (!cancelled) when (VideoViewState.swipeMode) {
                    SwipeMode.SEEK -> preview?.let { playback.seek(it.targetMs) }
                    SwipeMode.TRACK -> if (abs(fraction) >= TRACK_SWIPE_FRACTION) {
                        if (fraction < 0f) playback.next() else playback.previous()
                    }
                }
            },
            onHold = { start ->
                if (start) { speedBeforeHold = currentState.speed; playback.setSpeed(2f) } else playback.setSpeed(speedBeforeHold)
                fastHold = start
            },
            zoomed = { VideoViewState.zoom.zoomed },
            onTransform = { zoom, panX, panY ->
                VideoViewState.zoom = VideoViewState.zoom.transform(zoom, panX, panY,
                    size.width.toFloat(), size.height.toFloat())
            },
        )
    }
    val locked = VideoViewState.locked
    // First video ever: a card with the gestures, once.
    var guide by remember { mutableStateOf(!com.zirakusa.stone.nativeapp.data.video.VideoMemoryStore.get(context).guideSeen()) }
    DisposableEffect(Unit) { onDispose { VideoViewState.locked = false } }
    LaunchedEffect(locked) { if (locked && fastHold) { playback.setSpeed(speedBeforeHold); fastHold = false } }
    Box(modifier.onSizeChanged { size = it }.videoGestures(locked, callbacks)) {
        adjustment?.let { VideoAdjustmentIndicator(it, Modifier.align(Alignment.TopCenter)) }
        seekPreview?.let { SeekPreviewLabel(it, Modifier.align(Alignment.Center)) }
        badge?.let { StreakBadgeLabel(it, Modifier.align(if (it.zone == TapZone.BACK) Alignment.CenterStart else Alignment.CenterEnd)) }
        if (fastHold) FastHoldBanner(Modifier.align(Alignment.TopCenter))
        if (VideoViewState.zoom.zoomed) ZoomChip(VideoViewState.zoom.scale, Modifier.align(Alignment.TopEnd)) {
            VideoViewState.zoom = com.zirakusa.stone.core.VideoZoom.NONE
        }
        if (state.resumedAtMs > 0) ResumeBanner(state.resumedAtMs, Modifier.align(Alignment.BottomCenter), playback::startOver)
        if (guide && !locked) GestureGuideCard(Modifier.align(Alignment.Center)) {
            com.zirakusa.stone.nativeapp.data.video.VideoMemoryStore.get(context).markGuideSeen(); guide = false
        }
    }
}

/** In «Cambiar de video» mode, a swipe over a quarter of the width changes video. */
private const val TRACK_SWIPE_FRACTION = .25f

internal fun currentWindowBrightness(context: Context): Float {
    val value = context.findActivity()?.window?.attributes?.screenBrightness ?: -1f
    return if (value in .02f..1f) value else .5f
}

internal fun setWindowBrightness(context: Context, value: Float) {
    context.findActivity()?.let { activity ->
        val attributes = activity.window.attributes
        attributes.screenBrightness = value.coerceIn(.02f, 1f)
        activity.window.attributes = attributes
    }
}
