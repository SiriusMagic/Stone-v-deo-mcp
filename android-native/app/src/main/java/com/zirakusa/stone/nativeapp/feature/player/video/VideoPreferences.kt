@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.zirakusa.stone.nativeapp.feature.player.video

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.ui.AspectRatioFrameLayout

/** How the video is fitted inside its available bounds. */
enum class VideoScale(val key: String) {
    /** Resolve to zoom for horizontal sources and fit for vertical sources. */
    AUTO("auto"),
    FIT("fit"),
    ZOOM("zoom"),
    FILL("fill"),
    /** The picture is framed at 16:9 (stretched if needed), centred, with black bars around the frame. */
    RATIO_16_9("16_9"),
    RATIO_4_3("4_3");

    val resizeMode: Int
        get() = when (this) {
            AUTO, FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
            ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            FILL, RATIO_16_9, RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        }

    /** Fixed frame of the forced-ratio modes (width / height); null for the others. */
    val frameRatio: Float?
        get() = when (this) {
            RATIO_16_9 -> 16f / 9f
            RATIO_4_3 -> 4f / 3f
            else -> null
        }

    fun resolve(sourceWidth: Int, sourceHeight: Int, horizontalFallback: Boolean): VideoScale {
        if (this != AUTO) return this
        if (sourceWidth > 0 && sourceHeight > 0) return if (sourceWidth > sourceHeight) ZOOM else FIT
        return if (horizontalFallback) ZOOM else FIT
    }

    fun next(): VideoScale = when (this) {
        AUTO, FIT -> ZOOM
        ZOOM -> FILL
        FILL -> RATIO_16_9
        RATIO_16_9 -> RATIO_4_3
        RATIO_4_3 -> FIT
    }

    companion object {
        val keys: List<String> get() = entries.map { it.key }
        fun fromKey(value: String?): VideoScale = entries.firstOrNull { it.key == value } ?: AUTO
    }
}
/** Updates automatic framing when Media3 reports the actual source dimensions. */
@Composable
internal fun rememberResolvedVideoScale(player: Player?, requested: VideoScale,
    horizontalFallback: Boolean, key: Any?): VideoScale {
    var dimensions by remember(player, key) { mutableStateOf(0 to 0) }
    DisposableEffect(player, key) {
        if (player == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    dimensions = videoSize.width to videoSize.height
                }
            }
            dimensions = player.videoSize.width to player.videoSize.height
            player.addListener(listener)
            onDispose { player.removeListener(listener) }
        }
    }
    return requested.resolve(dimensions.first, dimensions.second, horizontalFallback)
}
