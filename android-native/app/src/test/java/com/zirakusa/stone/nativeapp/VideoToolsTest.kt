package com.zirakusa.stone.nativeapp

import android.os.Looper
import com.zirakusa.stone.core.Song
import com.zirakusa.stone.core.VideoWatch
import com.zirakusa.stone.nativeapp.automation.actions.AutomationHost
import com.zirakusa.stone.nativeapp.automation.actions.StoneAutomation
import com.zirakusa.stone.nativeapp.automation.ipc.StoneMcp
import com.zirakusa.stone.nativeapp.data.library.user.StonePlaylist
import com.zirakusa.stone.nativeapp.playback.control.AudioMode
import com.zirakusa.stone.nativeapp.playback.control.PlaybackState
import com.zirakusa.stone.nativeapp.playback.control.QueueEntry
import com.zirakusa.stone.nativeapp.playback.control.SubtitleChoice
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.CompletableFuture

/** Stone Video 1.0.0 tools through Arka's channel, and the private folder staying out of every answer. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VideoToolsTest {
    private val film = Song("content://media/1", "Película", "", "", "Movies", 600_000, 1, 1, isVideo = true)
    private val clip = Song("content://media/2", "Clip", "", "", "WhatsApp Video", 90_000, 1, 1, isVideo = true)
    private val secret = Song("content://media/9", "Secreto", "", "", "Movies", 300_000, 1, 1, isVideo = true)
    private var playing = secret.id
    private var position = 50_000L
    private var speed = 1f
    private var pauseAfter = false
    private var zoom = 1f
    private var scale = "auto"
    private var swipe = "seek"
    private var subtitle = "off"
    private var hidden = setOf<String>()
    private var audio = "track:1"
    private var sort = "title" to false

    @Before fun start() {
        StoneAutomation.host = object : AutomationHost {
            override val playback get() = PlaybackState(ready = true, title = if (playing == secret.id) secret.title else film.title,
                currentId = playing, playing = true, pauseAfterCurrent = pauseAfter,
                queue = listOf(QueueEntry(film.id, film.title, ""), QueueEntry(secret.id, secret.title, "")), index = 1)
            // What the app gives agents: the library without private videos (StoneApp filters it).
            override val songs get() = listOf(film, clip).filter { it.folder !in hidden }
            override val playlists = emptyList<StonePlaylist>()
            override val theme = "dark"; override val language = "es"
            override fun progress() = position to 600_000L
            override fun toggle() = Unit; override fun next() = Unit; override fun previous() = Unit
            override fun seek(positionMs: Long) { position = positionMs }
            override fun setSpeed(speed: Float) { this@VideoToolsTest.speed = speed }
            override fun setVolume(percent: Int) = Unit; override fun play(song: Song, queue: List<Song>) = Unit
            override fun playNext(songs: List<Song>) = Unit; override fun setAudioMode(mode: AudioMode) = Unit
            override fun createPlaylist(name: String) = Unit; override fun addToPlaylist(playlistId: String, song: Song) = Unit
            override fun setTheme(key: String) = Unit; override fun setLanguage(code: String) = Unit
            override fun refreshLibrary() = Unit
            override fun setSleepTimer(minutes: Int, finishTrack: Boolean, fadeOut: Boolean) = Unit
            override fun extendSleepTimer(minutes: Int) = Unit; override fun setLauncherIcon(key: String) = Unit
            override val videoScale get() = scale
            override fun setVideoScale(key: String) { scale = key }
            override fun isPrivate(id: String) = id == secret.id
            override val videoHistory get() = listOf(
                VideoWatch(secret.id, 100_000, 300_000, 30, false),
                VideoWatch(film.id, 200_000, 600_000, 20, false),
                VideoWatch(clip.id, 89_000, 90_000, 10, true))
            override val videoFolders get() = listOf("Movies" to 1, "WhatsApp Video" to 1)
            override val hiddenFolders get() = hidden
            override fun setFolderHidden(folder: String, hidden: Boolean) {
                this@VideoToolsTest.hidden = if (hidden) this@VideoToolsTest.hidden + folder else this@VideoToolsTest.hidden - folder
            }
            override fun setPauseAfterCurrent(enabled: Boolean) { pauseAfter = enabled }
            override val videoZoom get() = zoom
            override fun setVideoZoom(scale: Float): Boolean { zoom = scale; return true }
            override val swipeMode get() = swipe
            override fun setSwipeMode(key: String) { swipe = key }
            override fun subtitleChoices() = listOf(SubtitleChoice("off", "off", "off", subtitle == "off"),
                SubtitleChoice("track:1", "Español", "track", subtitle == "track:1"),
                SubtitleChoice("file:1", "Película.srt", "file", subtitle == "file:1"))
            override fun audioTrackChoices() = listOf(SubtitleChoice("track:1", "Español", "track", audio == "track:1"),
                SubtitleChoice("track:2", "English", "track", audio == "track:2"))
            override fun selectAudioTrack(key: String): Boolean {
                if (audioTrackChoices().none { it.key == key }) return false
                audio = key; return true
            }
            override val librarySort get() = sort
            override fun sortLibrary(key: String, descending: Boolean) { sort = key to descending }
            override fun selectSubtitle(key: String): Boolean {
                if (subtitleChoices().none { it.key == key }) return false
                subtitle = key; return true
            }
        }
    }

    @After fun stop() { StoneAutomation.host = null }

    private fun <T> pumped(block: () -> T): T {
        val call = CompletableFuture.supplyAsync(block)
        while (!call.isDone) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(2) }
        return call.get()
    }

    private fun rpc(method: String, params: JSONObject = JSONObject()) = pumped {
        JSONObject(StoneMcp.answer(JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", method)
            .put("params", params).toString(), StoneMcp.ARKA)!!)
    }

    private fun call(name: String, args: JSONObject = JSONObject()) =
        rpc("tools/call", JSONObject().put("name", name).put("arguments", args)).getJSONObject("result")

    private fun data(name: String, args: JSONObject = JSONObject()) = call(name, args).also {
        assertFalse("$name failed: $it", it.getBoolean("isError")) }.getJSONObject("structuredContent")

    @Test fun newToolsAreListedAndNoneOpensThePrivateFolder() {
        val tools = rpc("tools/list").getJSONObject("result").getJSONArray("tools")
        val names = (0 until tools.length()).map { tools.getJSONObject(it).getString("name") }
        assertTrue(names.containsAll(listOf("video_history", "video_resume_position", "player_seek_by",
            "player_pause_after_current", "video_set_zoom", "video_subtitles", "video_set_subtitle",
            "library_hidden_folders", "library_hide_folder", "video_set_swipe_mode", "video_audio_tracks",
            "video_set_audio_track")))
        assertTrue("no tool for the private folder or its PIN", names.none { "private" in it || "pin" in it.split('_') })
    }

    @Test fun aPrivateVideoIsNeverNamed() {
        val state = data("player_state")
        assertTrue(state.getBoolean("private"))
        assertEquals("", state.getString("title")); assertEquals("", state.getString("songId"))
        val queue = data("player_queue").getJSONArray("queue")
        assertEquals("Película", queue.getJSONObject(0).getString("title"))
        assertEquals("", queue.getJSONObject(1).getString("title"))
        assertTrue(queue.getJSONObject(1).getBoolean("private"))
        val history = data("video_history").getJSONArray("videos")
        assertEquals(listOf(film.id, clip.id), (0 until history.length()).map { history.getJSONObject(it).getString("songId") })
        assertEquals("NOT_FOUND", call("video_resume_position", JSONObject().put("songId", secret.id))
            .getJSONObject("structuredContent").getJSONObject("error").getString("code"))
        assertTrue("its subtitles are not listed either", call("video_subtitles").getBoolean("isError"))
        assertFalse(data("library_search", JSONObject().put("query", "Secreto")).getInt("total") > 0)
    }

    @Test fun resumeSeekSpeedAndPauseAfterCurrent() {
        assertEquals(200_000L, data("video_resume_position", JSONObject().put("songId", film.id)).getLong("resumeAtMs"))
        data("player_seek_by", JSONObject().put("seconds", -20)); assertEquals(30_000L, position)
        data("player_seek_by", JSONObject().put("seconds", 3600)); assertEquals(600_000L, position)
        data("player_set_speed", JSONObject().put("speed", 2.74)); assertEquals(2.7f, speed)
        assertTrue(call("player_set_speed", JSONObject().put("speed", 3.5)).getBoolean("isError"))
        data("player_pause_after_current", JSONObject().put("enabled", true)); assertTrue(pauseAfter)
        assertTrue(data("player_state").getBoolean("pauseAfterCurrent"))
    }

    @Test fun pictureZoomScaleAndSwipe() {
        data("video_set_zoom", JSONObject().put("zoom", 2.5)); assertEquals(2.5f, zoom)
        assertTrue(call("video_set_zoom", JSONObject().put("zoom", 5)).getBoolean("isError"))
        data("video_set_scale", JSONObject().put("scale", "16_9")); assertEquals("16_9", scale)
        data("video_set_scale", JSONObject().put("scale", "4_3")); assertEquals("4_3", scale)
        data("video_set_swipe_mode", JSONObject().put("mode", "track")); assertEquals("track", swipe)
        val video = data("video_get")
        assertEquals("track", video.getString("swipeMode"))
        assertEquals(2.5, video.getDouble("zoom"), 0.001)
    }

    @Test fun subtitlesAndHiddenFolders() {
        playing = film.id
        val subtitles = data("video_subtitles").getJSONArray("subtitles")
        assertEquals(3, subtitles.length())
        data("video_set_subtitle", JSONObject().put("key", "file:1")); assertEquals("file:1", subtitle)
        assertTrue(call("video_set_subtitle", JSONObject().put("key", "file:7")).getBoolean("isError"))
        data("library_hide_folder", JSONObject().put("folder", "WhatsApp Video").put("hidden", true))
        assertEquals(setOf("WhatsApp Video"), hidden)
        assertEquals(0, data("library_search", JSONObject().put("query", "Clip")).getInt("total"))
        val folders = data("library_hidden_folders").getJSONArray("folders")
        assertTrue(folders.getJSONObject(1).getBoolean("hidden"))
        assertTrue(call("library_hide_folder", JSONObject().put("folder", "Nope").put("hidden", true)).getBoolean("isError"))
    }

    @Test fun audioTrackAndSortByDateAdded() {
        assertTrue("a private video's tracks are not listed", call("video_audio_tracks").getBoolean("isError"))
        playing = film.id
        val tracks = data("video_audio_tracks").getJSONArray("tracks")
        assertEquals("English", tracks.getJSONObject(1).getString("label"))
        data("video_set_audio_track", JSONObject().put("key", "track:2")); assertEquals("track:2", audio)
        assertTrue(call("video_set_audio_track", JSONObject().put("key", "track:9")).getBoolean("isError"))
        data("library_sort", JSONObject().put("by", "date_added")); assertEquals("date_added" to false, sort)
        assertTrue(call("library_sort", JSONObject().put("by", "nope")).getBoolean("isError"))
    }
}
