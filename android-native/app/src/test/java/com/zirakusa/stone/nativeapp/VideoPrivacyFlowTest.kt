package com.zirakusa.stone.nativeapp

import com.zirakusa.stone.core.Song
import com.zirakusa.stone.nativeapp.automation.activity.ActivityLog
import com.zirakusa.stone.nativeapp.automation.actions.ActionRecord
import com.zirakusa.stone.nativeapp.feature.library.components.LibrarySort
import com.zirakusa.stone.nativeapp.feature.library.orderLibrarySongs
import com.zirakusa.stone.nativeapp.feature.privatefolder.formatWait
import com.zirakusa.stone.nativeapp.playback.control.PrivatePlayback
import androidx.media3.common.MediaItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What a private video leaves behind (system controls, activity log) and the «Fecha de añadido» order. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VideoPrivacyFlowTest {
    private val secret = "local:content://media/external/video/media/9"

    @Test fun systemControlsOnlySeeANeutralTitle() {
        val metadata = PrivatePlayback.metadata("Video privado")
        assertEquals("Video privado", metadata.title.toString())
        assertNull(metadata.artist); assertNull(metadata.artworkUri); assertNull(metadata.artworkData)
        val item = MediaItem.Builder().setMediaId(secret).setUri("content://x").setMediaMetadata(metadata).build()
        assertTrue(PrivatePlayback.isPrivate(item))
        assertFalse(PrivatePlayback.isPrivate(MediaItem.Builder().setMediaId("a").build()))
        // Leaving private playback: private items go, last first, except the one still playing.
        assertEquals(listOf(3, 1), PrivatePlayback.indicesToDrop(listOf("a", secret, "b", secret), setOf(secret), keep = -1))
        assertEquals(listOf(1), PrivatePlayback.indicesToDrop(listOf("a", secret, "b", secret), setOf(secret), keep = 3))
    }

    @Test fun activityLogForgetsPrivateVideosAndNeverWritesThem() {
        val ids = setOf(secret)
        assertEquals(ActivityLog.PRIVATE_DETAIL, ActivityLog.redact("{\"songId\":\"$secret\"}", ids))
        assertEquals(ActivityLog.PRIVATE_DETAIL, ActivityLog.redact("uri=content://media/external/video/media/9", ids))
        assertEquals("{\"query\":\"gatos\"}", ActivityLog.redact("{\"query\":\"gatos\"}", ids))
        val saved = ActivityLog.serialize(listOf(ActionRecord(1, "player.play", true, ActivityLog.redact(secret, ids))))
        assertFalse(secret in saved)
    }

    @Test fun dateAddedPutsTheNewestFirst() {
        fun song(id: Int, added: Long, modified: Long) = Song("content://media/$id", "V$id", "", "", "F", 1, 1, modified,
            isVideo = true, addedMs = added)
        val old = song(1, added = 1_000, modified = 9_000)
        val new = song(2, added = 5_000, modified = 2_000)
        val folderOnly = song(3, added = 0, modified = 3_000)
        assertEquals(listOf(new, folderOnly, old), orderLibrarySongs(listOf(old, new, folderOnly), emptyMap(), "",
            LibrarySort.DateAdded, descending = false))
        assertEquals(listOf(old, folderOnly, new), orderLibrarySongs(listOf(old, new, folderOnly), emptyMap(), "",
            LibrarySort.DateAdded, descending = true))
        assertEquals("23 h 59 min", formatWait(24 * 3_600_000L - 60_001))
    }
}
