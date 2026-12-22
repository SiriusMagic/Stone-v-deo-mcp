package com.zirakusa.stone.nativeapp.data.video

import android.content.Context
import com.zirakusa.stone.core.VideoHistory
import com.zirakusa.stone.core.VideoWatch
import com.zirakusa.stone.nativeapp.data.persistence.StoneDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** A subtitle file the user linked to a video (picked with the system picker or found next to it). */
data class SubtitleLink(val uri: String, val name: String, val mimeType: String)

/**
 * Per-video memory: where each video was left (history and «seguir donde lo dejaste») and its linked
 * subtitle file. Only library ids are kept; nothing here touches the files.
 */
class VideoMemoryStore private constructor(private val database: StoneDatabase) {
    private val mutableHistory = MutableStateFlow(readHistory())
    val history: StateFlow<List<VideoWatch>> = mutableHistory.asStateFlow()

    fun entry(id: String): VideoWatch? = mutableHistory.value.firstOrNull { it.id == id }

    fun record(watch: VideoWatch) {
        val next = VideoHistory.record(mutableHistory.value, watch)
        mutableHistory.value = next
        database.putString(HISTORY_KEY, JSONArray(next.map { it.json() }).toString())
    }

    /** Empties the history and every saved position (the videos themselves are not touched). */
    fun clearHistory() {
        mutableHistory.value = emptyList()
        database.remove(HISTORY_KEY)
    }

    fun forget(ids: Set<String>) {
        if (ids.isEmpty()) return
        val next = mutableHistory.value.filterNot { it.id in ids }
        mutableHistory.value = next
        database.putString(HISTORY_KEY, JSONArray(next.map { it.json() }).toString())
    }

    /** Guía de gestos: shown once, over the first video. */
    fun guideSeen(): Boolean = database.getString(GUIDE_KEY) != null
    fun markGuideSeen() = database.putString(GUIDE_KEY, "1")

    fun subtitle(id: String): SubtitleLink? = runCatching {
        val json = JSONObject(database.getString(SUBTITLE_PREFIX + id) ?: return null)
        SubtitleLink(json.getString("uri"), json.optString("name"), json.getString("mime"))
    }.getOrNull()

    fun setSubtitle(id: String, link: SubtitleLink?) {
        if (link == null) database.remove(SUBTITLE_PREFIX + id)
        else database.putString(SUBTITLE_PREFIX + id, JSONObject().put("uri", link.uri).put("name", link.name)
            .put("mime", link.mimeType).toString())
    }

    private fun readHistory(): List<VideoWatch> = runCatching {
        val array = JSONArray(database.getString(HISTORY_KEY) ?: "[]")
        List(array.length()) { index -> array.getJSONObject(index).let { item ->
            VideoWatch(item.getString("id"), item.optLong("position"), item.optLong("duration"),
                item.optLong("at"), item.optBoolean("finished")) } }
    }.getOrDefault(emptyList())

    private fun VideoWatch.json() = JSONObject().put("id", id).put("position", positionMs).put("duration", durationMs)
        .put("at", watchedAtMs).put("finished", finished)

    companion object {
        private const val HISTORY_KEY = "video.history"
        private const val GUIDE_KEY = "video.gestureGuide"
        private const val SUBTITLE_PREFIX = "video.subtitle."
        @Volatile private var instance: VideoMemoryStore? = null
        fun get(context: Context): VideoMemoryStore = instance ?: synchronized(this) {
            instance ?: VideoMemoryStore(StoneDatabase.get(context)).also { instance = it }
        }
        /** Tests start each case from an empty database. */
        internal fun resetForTests() { instance = null }
    }
}
