package com.zirakusa.stone.nativeapp.feature.player.video

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Bloqueo táctil: with the lock on, no tap, swipe, hold or pinch on the picture reaches the player. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VideoTouchLockTest {
    @get:Rule val compose = createComposeRule()

    private val events = mutableListOf<String>()
    private val callbacks = VideoGestureCallbacks(
        onTap = { events += "tap" }, onDoubleTap = { _, _ -> events += "double" }, streakActive = { false },
        onStreakTap = { _, _ -> events += "streak" }, onVertical = { _, _ -> events += "vertical" },
        onHorizontalDrag = { events += "horizontal" }, onHorizontalEnd = { _, _ -> events += "end" },
        onHold = { events += "hold" }, zoomed = { false }, onTransform = { _, _, _ -> events += "zoom" })

    private fun touchEverything() {
        val node = compose.onNodeWithTag("picture")
        node.performTouchInput { swipe(Offset(width * .7f, centerY), Offset(width * .2f, centerY), 300) }
        node.performTouchInput { swipe(Offset(width * .8f, height * .8f), Offset(width * .8f, height * .2f), 300) }
        node.performTouchInput { longClick() }
        node.performTouchInput { pinch(center - Offset(10f, 0f), center - Offset(150f, 0f),
            center + Offset(10f, 0f), center + Offset(150f, 0f)) }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    @Test fun lockedPictureIgnoresEveryGesture() {
        VideoViewState.locked = true
        try {
            compose.setContent {
                Box(Modifier.size(400.dp, 300.dp).testTag("picture").videoGestures(VideoViewState.locked, callbacks))
            }
            touchEverything()
            assertEquals(emptyList<String>(), events)
        } finally { VideoViewState.locked = false }
    }

    @Test fun unlockedPictureStillReactsSoTheTestIsReal() {
        compose.setContent {
            Box(Modifier.size(400.dp, 300.dp).testTag("picture").videoGestures(VideoViewState.locked, callbacks))
        }
        touchEverything()
        assertTrue("got $events", "horizontal" in events && "vertical" in events && "end" in events)
    }
}
