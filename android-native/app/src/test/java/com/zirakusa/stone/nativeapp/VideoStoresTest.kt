package com.zirakusa.stone.nativeapp

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zirakusa.stone.core.MonotonicClock
import com.zirakusa.stone.core.VideoWatch
import com.zirakusa.stone.nativeapp.data.persistence.StoneDatabase
import com.zirakusa.stone.nativeapp.data.video.SubtitleLink
import com.zirakusa.stone.nativeapp.data.video.VideoMemoryStore
import com.zirakusa.stone.nativeapp.data.video.VideoPrivacyStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Carpeta privada, carpetas visibles, historial y subtítulos guardados: what each store keeps and never keeps. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VideoStoresTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val database get() = StoneDatabase.get(context)

    @Before fun clean() {
        listOf("private.pin", "private.failures", "private.lockUntil", "private.forgotUntil", "private.ids", "library.hiddenFolders", "video.history")
            .forEach(database::remove)
        VideoPrivacyStore.resetForTests(); VideoMemoryStore.resetForTests()
    }

    @Test fun pinIsKeptOnlyAsASaltedHashAndWrongTriesWait() {
        var now = 1_000_000L
        val store = VideoPrivacyStore.forTests(context) { MonotonicClock(3, now) }
        assertFalse(store.setPin("12"))
        assertTrue(store.setPin("4821"))
        val stored = database.getString("private.pin")!!
        assertFalse("the PIN itself is never stored", "4821" in stored)
        assertTrue(stored.startsWith("pbkdf2-sha256$"))
        assertTrue(store.checkPin("4821"))
        repeat(5) { assertFalse(store.checkPin("0000")) }
        assertEquals(30_000L, store.lockRemainingMs())
        assertFalse("even the right PIN waits while locked", store.checkPin("4821"))
        now += 30_001
        assertTrue(store.checkPin("4821"))
        assertEquals(0L, store.lockRemainingMs())
    }

    @Test fun privateVideosAndHiddenFoldersSurviveARestartAndResetDeletesNothing() {
        val store = VideoPrivacyStore.forTests(context) { MonotonicClock(1, 0L) }
        store.setPin("2580")
        store.addPrivate(listOf("local:content://media/1", "local:content://media/2"))
        store.removePrivate(listOf("local:content://media/2"))
        store.setFolderHidden("WhatsApp Video", true)
        VideoPrivacyStore.resetForTests()
        val again = VideoPrivacyStore.forTests(context) { MonotonicClock(1, 0L) }.state.value
        assertEquals(setOf("local:content://media/1"), again.privateIds)
        assertEquals(setOf("WhatsApp Video"), again.hiddenFolders)
        assertTrue(again.hasPin)
        VideoPrivacyStore.get(context).resetPin()
        val reset = VideoPrivacyStore.get(context).state.value
        assertFalse(reset.hasPin)
        assertTrue("the videos go back to the library", reset.privateIds.isEmpty())
        assertEquals("hidden folders are a separate choice", setOf("WhatsApp Video"), reset.hiddenFolders)
    }

    @Test fun aRebootRestartsTheLockoutAndTheForgotWait() {
        var clock = MonotonicClock(boot = 5, elapsedMs = 50_000)
        val store = VideoPrivacyStore.forTests(context) { clock }
        store.setPin("4821")
        repeat(5) { store.checkPin("0000") }
        clock = clock.copy(elapsedMs = 70_000)
        assertEquals(10_000L, store.lockRemainingMs())
        clock = MonotonicClock(boot = 6, elapsedMs = 1_000)
        assertEquals("after a reboot the whole wait starts again", 30_000L, store.lockRemainingMs())
        clock = clock.copy(elapsedMs = 20_000)
        assertEquals(11_000L, store.lockRemainingMs())

        assertEquals(-1L, store.forgotWaitRemainingMs())
        store.startForgotWait()
        assertFalse("no reset before the wait ends", store.finishForgotWait())
        clock = clock.copy(elapsedMs = clock.elapsedMs + VideoPrivacyStore.FORGOT_WAIT_MS - 1)
        assertEquals(1L, store.forgotWaitRemainingMs())
        clock = MonotonicClock(boot = 7, elapsedMs = 10)
        assertEquals(VideoPrivacyStore.FORGOT_WAIT_MS, store.forgotWaitRemainingMs())
        store.cancelForgotWait()
        assertEquals(-1L, store.forgotWaitRemainingMs())
        store.addPrivate(listOf("v"))
        store.startForgotWait()
        clock = clock.copy(elapsedMs = clock.elapsedMs + VideoPrivacyStore.FORGOT_WAIT_MS)
        assertTrue(store.finishForgotWait())
        assertFalse(store.state.value.hasPin)
        assertTrue(store.state.value.privateIds.isEmpty())
    }

    @Test fun historyRemembersWhereEachVideoWasLeftAndItsSubtitle() {
        val store = VideoMemoryStore.get(context)
        store.record(VideoWatch("v1", 200_000, 600_000, 10, finished = false))
        store.record(VideoWatch("v2", 590_000, 600_000, 20, finished = true))
        VideoMemoryStore.resetForTests()
        val reloaded = VideoMemoryStore.get(context)
        assertEquals(listOf("v2", "v1"), reloaded.history.value.map { it.id })
        assertEquals(200_000L, reloaded.entry("v1")!!.resumeAtMs)
        assertEquals(0L, reloaded.entry("v2")!!.resumeAtMs)
        val link = SubtitleLink("content://docs/peli.srt", "peli.srt", "application/x-subrip")
        reloaded.setSubtitle("v1", link)
        assertEquals(link, reloaded.subtitle("v1"))
        reloaded.setSubtitle("v1", null)
        assertNull(reloaded.subtitle("v1"))
        reloaded.clearHistory()
        assertTrue(reloaded.history.value.isEmpty())
    }
}
