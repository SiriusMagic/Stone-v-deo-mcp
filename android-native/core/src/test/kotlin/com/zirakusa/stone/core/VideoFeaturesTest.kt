package com.zirakusa.stone.core

import java.security.SecureRandom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class VideoFeaturesTest {
    @Test fun resumeOnlyForLongVideosAndNotWhenAlmostOver() {
        val tenMin = 600_000L
        assertEquals(0L, VideoResume.startAt(30_000, 45_000))            // short clip
        assertEquals(0L, VideoResume.startAt(5_000, tenMin))             // barely started
        assertEquals(200_000L, VideoResume.startAt(200_000, tenMin))
        assertEquals(0L, VideoResume.startAt(tenMin - 20_000, tenMin))   // last 25 s: start over
        val twoHours = 7_200_000L
        assertEquals(288_000L, VideoResume.finishedTailMs(twoHours))      // 4 % of long films
        assertTrue(VideoResume.isFinished(twoHours - 200_000, twoHours))
        assertEquals(1f, VideoResume.progress(10, 100, finished = true))
        assertEquals(.5f, VideoResume.progress(50, 100, finished = false))
    }

    @Test fun historyKeepsOneEntryPerVideoNewestFirst() {
        val a = VideoWatch("a", 1, 100_000, 10, false)
        val b = VideoWatch("b", 1, 100_000, 20, false)
        val again = VideoWatch("a", 70_000, 100_000, 30, false)
        val list = VideoHistory.record(VideoHistory.record(VideoHistory.record(emptyList(), a), b), again)
        assertEquals(listOf("a", "b"), list.map { it.id })
        assertEquals(70_000L, list.first().resumeAtMs)
        assertEquals(1, VideoHistory.record(list, VideoWatch("c", 0, 0, 40, false), limit = 1).size)
        assertEquals(0L, VideoWatch("x", 70_000, 100_000, 1, finished = true).resumeAtMs)
    }

    @Test fun swipeSeekCoversAFifthOfTheVideoWithLimits() {
        assertEquals(20_000L, SwipeSeek.spanMs(60_000))          // at least 20 s
        assertEquals(10_000L, SwipeSeek.spanMs(10_000))          // never more than the video
        assertEquals(120_000L, SwipeSeek.spanMs(600_000))        // a fifth
        assertEquals(360_000L, SwipeSeek.spanMs(7_200_000))      // at most 6 min
        assertEquals(160_000L, SwipeSeek.target(100_000, .5f, 600_000))
        assertEquals(0L, SwipeSeek.target(10_000, -1f, 600_000))
        assertEquals(599_000L, SwipeSeek.target(590_000, 1f, 600_000)) // stops before the end
    }

    @Test fun doubleTapZonesAndAccumulatingSeek() {
        assertEquals(TapZone.BACK, TapZone.of(30f, 100f))
        assertEquals(TapZone.MIDDLE, TapZone.of(50f, 100f))
        assertEquals(TapZone.FORWARD, TapZone.of(70f, 100f))
        val streak = SeekStreak()
        assertEquals(10_000L, streak.tap(TapZone.FORWARD, 0))
        assertEquals(10_000L, streak.tap(TapZone.FORWARD, 500))
        assertEquals(20_000L, streak.totalMs)
        assertTrue(streak.active(1_000))
        assertFalse(streak.active(2_000))
        assertEquals(-10_000L, streak.tap(TapZone.BACK, 600))   // other side starts over
        assertEquals(10_000L, streak.totalMs)
        assertEquals(0L, streak.tap(TapZone.MIDDLE, 700))
        assertFalse(streak.active(700))
    }

    @Test fun zoomStaysBetweenOneAndFourAndPanStaysInsideThePicture() {
        val zoomed = VideoZoom.NONE.transform(10f, 0f, 0f, 100f, 50f)
        assertEquals(4f, zoomed.scale)
        val panned = zoomed.transform(1f, 1_000f, -1_000f, 100f, 50f)
        assertEquals(150f, panned.offsetX)     // (4 - 1) * 100 / 2
        assertEquals(-75f, panned.offsetY)
        val back = panned.transform(.01f, 0f, 0f, 100f, 50f)
        assertEquals(1f, back.scale)
        assertEquals(0f, back.offsetX)
        assertFalse(back.zoomed)
    }

    @Test fun speedRangeIsHalfToThree() {
        assertEquals(3f, PlaybackSpeed.normalize(9f))
        assertEquals(.5f, PlaybackSpeed.normalize(.1f))
        assertEquals(1.3f, PlaybackSpeed.normalize(1.26f))
        assertTrue(PlaybackSpeed.isValid(2.7)); assertFalse(PlaybackSpeed.isValid(3.2))
    }

    @Test fun subtitlesMatchTheVideoName() {
        val files = listOf("Peli.mp4", "Peli.srt", "Peli.es.vtt", "Peli_eng.ass", "Pelicula.srt", "otra.srt", "Peli.txt")
        assertEquals(listOf("Peli.srt", "Peli.es.vtt", "Peli_eng.ass"), SubtitleFiles.matches("Peli.mp4", files))
        assertEquals("es", SubtitleFiles.languageTag("Peli.mp4", "Peli.es.vtt"))
        assertEquals("application/x-subrip", SubtitleFiles.mimeType("A.SRT"))
        assertEquals("text/x-ssa", SubtitleFiles.mimeType("a.ass"))
        assertEquals(null, SubtitleFiles.mimeType("a.txt"))
    }

    @Test fun pinIsStoredAsASaltedHash() {
        val stored = PinHash.create("2468", SecureRandom(), iterations = 1_000)
        assertFalse("2468" in stored)
        assertTrue(PinHash.verify("2468", stored))
        assertFalse(PinHash.verify("2469", stored))
        assertNotEquals(stored, PinHash.create("2468", SecureRandom(), iterations = 1_000)) // new salt each time
        assertFalse(PinHash.isValidPin("12a4")); assertFalse(PinHash.isValidPin("123"))
        assertFalse(PinHash.verify("2468", "2468"))
        assertEquals(0L, PinAttempts.lockMs(4)); assertEquals(30_000L, PinAttempts.lockMs(5))
        assertEquals(600_000L, PinAttempts.lockMs(40))
    }

    @Test fun privateAndHiddenFoldersLeaveTheLibrary() {
        val songs = listOf(
            Song("content://1", "a", "", "", "Camera", 1, 1, 1, isVideo = true),
            Song("content://2", "b", "", "", "WhatsApp", 1, 1, 1, isVideo = true),
            Song("content://3", "c", "", "", "Camera", 1, 1, 1, isVideo = true))
        val visible = LibraryVisibility.visible(songs, setOf(songs[2].id), setOf("WhatsApp"))
        assertEquals(listOf("a"), visible.map { it.title })
        assertEquals(listOf("Camera" to 2, "WhatsApp" to 1), LibraryVisibility.folders(songs))
    }
}
