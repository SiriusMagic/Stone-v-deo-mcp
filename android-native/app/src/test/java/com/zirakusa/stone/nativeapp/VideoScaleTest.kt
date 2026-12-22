package com.zirakusa.stone.nativeapp

import androidx.media3.ui.AspectRatioFrameLayout
import com.zirakusa.stone.nativeapp.feature.player.video.VideoScale
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoScaleTest {
    @Test fun automaticScaleFillsHorizontalSourcesAndFitsVerticalSources() {
        assertEquals(VideoScale.ZOOM, VideoScale.AUTO.resolve(1920, 1080, false))
        assertEquals(VideoScale.FIT, VideoScale.AUTO.resolve(1080, 1920, true))
        assertEquals(VideoScale.ZOOM, VideoScale.AUTO.resolve(0, 0, true))
        assertEquals(VideoScale.FIT, VideoScale.AUTO.resolve(0, 0, false))
    }

    @Test fun scaleButtonCyclesThroughZoomFillTheFixedFramesAndFit() {
        assertEquals(VideoScale.ZOOM, VideoScale.AUTO.next())
        assertEquals(VideoScale.FILL, VideoScale.ZOOM.next())
        assertEquals(VideoScale.RATIO_16_9, VideoScale.FILL.next())
        assertEquals(VideoScale.RATIO_4_3, VideoScale.RATIO_16_9.next())
        assertEquals(VideoScale.FIT, VideoScale.RATIO_4_3.next())
        assertEquals(VideoScale.ZOOM, VideoScale.FIT.next())
    }

    @Test fun fixedFramesStretchInsideTheirOwnRatio() {
        assertEquals(16f / 9f, VideoScale.RATIO_16_9.frameRatio!!, 0.0001f)
        assertEquals(4f / 3f, VideoScale.RATIO_4_3.frameRatio!!, 0.0001f)
        assertEquals(null, VideoScale.ZOOM.frameRatio)
        assertEquals(AspectRatioFrameLayout.RESIZE_MODE_FILL, VideoScale.RATIO_4_3.resizeMode)
        assertEquals(VideoScale.RATIO_16_9, VideoScale.fromKey("16_9"))
    }

    @Test fun fillUsesMedia3StretchModeAndZoomPreservesAspectRatio() {
        assertEquals(AspectRatioFrameLayout.RESIZE_MODE_FILL, VideoScale.FILL.resizeMode)
        assertEquals(AspectRatioFrameLayout.RESIZE_MODE_ZOOM, VideoScale.ZOOM.resizeMode)
    }
}
