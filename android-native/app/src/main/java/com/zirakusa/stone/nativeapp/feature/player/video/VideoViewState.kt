package com.zirakusa.stone.nativeapp.feature.player.video

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zirakusa.stone.core.VideoZoom

/** What a horizontal swipe on the picture does. */
enum class SwipeMode(val key: String) {
    /** Buscar: drag to move through the video (by default since 1.0.0). */
    SEEK("seek"),
    /** Cambiar de video: the behaviour before 1.0.0. */
    TRACK("track");

    companion object {
        fun fromKey(value: String?) = entries.firstOrNull { it.key == value } ?: SEEK
    }
}

/** Live state of the picture shared by the players, the settings and Arka (video_set_zoom). */
object VideoViewState {
    /** Pinch zoom and pan; back to 1× on every new video. */
    var zoom by mutableStateOf(VideoZoom.NONE)
    var swipeMode by mutableStateOf(SwipeMode.SEEK)
    /** Bloqueo táctil of the chrome: while on, no gesture on the picture does anything (only the padlock works). */
    var locked by mutableStateOf(false)
}
