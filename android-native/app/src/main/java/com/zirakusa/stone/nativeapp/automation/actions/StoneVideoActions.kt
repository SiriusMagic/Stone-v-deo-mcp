package com.zirakusa.stone.nativeapp.automation.actions

import com.zirakusa.stone.core.VideoZoom
import org.json.JSONArray
import org.json.JSONObject

/**
 * Stone Video 1.0.0 tools: per-video resume and history, relative seek (swipe and double tap), zoom, «Pausar al
 * terminar este», subtitles, hidden folders and the swipe setting.
 *
 * Carpeta privada has no tool on purpose: an agent never lists, opens, unlocks or names private videos, and never
 * sees the PIN. Every list here skips them and the player tools hide their title while one plays.
 */
internal object StoneVideoActions {
    private fun host() = StoneAutomation.requireHost()
    private fun ok(message: String) = JSONObject().put("ok", true).put("message", message)

    private fun watchJson(limit: Int): JSONObject {
        val byId = host().songs.filter { it.isVideo }.associateBy { it.id }
        val visible = host().videoHistory.filter { !host().isPrivate(it.id) && it.id in byId }
        return JSONObject().put("total", visible.size).put("videos", JSONArray(visible.take(limit).map { watch ->
            JSONObject().put("songId", watch.id).put("title", byId.getValue(watch.id).title)
                .put("positionMs", watch.positionMs).put("durationMs", watch.durationMs)
                .put("resumeAtMs", watch.resumeAtMs).put("finished", watch.finished).put("watchedAtMs", watch.watchedAtMs)
        }))
    }

    fun all(): List<StoneAction> = listOf(
        StoneAction("video.history", "Videos watched lately, newest first, with where each one was left (resumeAtMs: where it " +
            "will start next time, 0 = from the beginning) and whether it was finished.", ActionRisk.READ,
            listOf(ActionParam("limit", "integer", "Maximum entries (default 30, max 300)."))) { args ->
            watchJson(args.optInt("limit", 30).coerceIn(1, 300))
        },
        StoneAction("video.resume_position", "Where a video will start when it is played again («seguir donde lo dejaste»). " +
            "Videos under 1 min, barely started or almost finished start from the beginning.", ActionRisk.READ,
            listOf(ActionParam("songId", "string", "Video id from library_search; omit for the one playing."))) { args ->
            val id = args.optString("songId").ifBlank { host().playback.currentId }
            if (id.isBlank() || host().isPrivate(id) || host().songs.none { it.id == id && it.isVideo })
                throw ActionException("No video with that id. Use library_search with kind=video.", "NOT_FOUND")
            val watch = host().videoHistory.firstOrNull { it.id == id }
            JSONObject().put("songId", id).put("resumeAtMs", watch?.resumeAtMs ?: 0L)
                .put("positionMs", watch?.positionMs ?: 0L).put("finished", watch?.finished ?: false)
        },
        StoneAction("player.seek_by", "Jump forward or back from the current position (the same as a double tap or a " +
            "horizontal swipe on the video).", ActionRisk.REVERSIBLE,
            listOf(ActionParam("seconds", "number", "Seconds to move; negative goes back (-3600 to 3600).", true))) { args ->
            val seconds = args.getDouble("seconds")
            if (seconds !in -3600.0..3600.0) throw ActionException("seconds must be between -3600 and 3600", "INVALID_PARAM")
            val (position, duration) = host().progress()
            if (duration <= 0) throw ActionException("Nothing is playing.")
            val target = (position + (seconds * 1000).toLong()).coerceIn(0L, duration)
            host().seek(target); ok("Moved to ${target / 1000} s")
        },
        StoneAction("player.pause_after_current", "«Pausar al terminar este»: pause once when the video (or song) that is " +
            "playing ends, instead of going on to the next.", ActionRisk.REVERSIBLE,
            listOf(ActionParam("enabled", "boolean", "true turns it on, false cancels it.", true))) { args ->
            val enabled = args.getBoolean("enabled")
            host().setPauseAfterCurrent(enabled); ok(if (enabled) "Will pause when this one ends" else "Pause after current off")
        },
        StoneAction("video.set_zoom", "Zoom into the video picture, centred (the same as pinching). 1 shows the whole picture.",
            ActionRisk.REVERSIBLE, listOf(ActionParam("zoom", "number", "Zoom from 1.0 to 4.0.", true))) { args ->
            val zoom = args.getDouble("zoom")
            if (zoom < VideoZoom.MIN || zoom > VideoZoom.MAX) throw ActionException("zoom must be between 1.0 and 4.0", "INVALID_PARAM")
            if (!host().setVideoZoom(zoom.toFloat())) throw ActionException("No video is on screen; open it in Stone Video.")
            ok("Zoom ${"%.1f".format(java.util.Locale.ROOT, zoom)}x")
        },
        StoneAction("video.subtitles", "Subtitles of the video that is playing: 'off', tracks inside the file (track:N) and " +
            "subtitle files with the same name next to it (file:N). Pass a key to video_set_subtitle.", ActionRisk.READ) {
            if (host().isPrivate(host().playback.currentId) || host().playback.currentId.isBlank())
                throw ActionException("No video is playing.")
            JSONObject().put("subtitles", JSONArray(host().subtitleChoices().map {
                JSONObject().put("key", it.key).put("label", it.label).put("kind", it.kind).put("selected", it.selected) }))
        },
        StoneAction("video.set_subtitle", "Choose the subtitles of the video that is playing. A file is remembered for that " +
            "video. Files elsewhere can only be imported by the user (⋮ › Subtítulos › Importar).", ActionRisk.REVERSIBLE,
            listOf(ActionParam("key", "string", "'off', 'track:N' or 'file:N' from video_subtitles.", true))) { args ->
            if (host().isPrivate(host().playback.currentId) || host().playback.currentId.isBlank())
                throw ActionException("No video is playing.")
            if (!host().selectSubtitle(args.getString("key")))
                throw ActionException("No subtitle '${args.getString("key")}'. Use video_subtitles.", "NOT_FOUND")
            ok("Subtitles ${args.getString("key")}")
        },
        StoneAction("video.audio_tracks", "Audio tracks of the video that is playing (languages, commentary…): key " +
            "track:N, label and which one is selected.", ActionRisk.READ) {
            if (host().isPrivate(host().playback.currentId) || host().playback.currentId.isBlank())
                throw ActionException("No video is playing.")
            JSONObject().put("tracks", JSONArray(host().audioTrackChoices().map {
                JSONObject().put("key", it.key).put("label", it.label).put("selected", it.selected) }))
        },
        StoneAction("video.set_audio_track", "Choose the audio track of the video that is playing.", ActionRisk.REVERSIBLE,
            listOf(ActionParam("key", "string", "'track:N' from video_audio_tracks.", true))) { args ->
            if (host().isPrivate(host().playback.currentId) || host().playback.currentId.isBlank())
                throw ActionException("No video is playing.")
            if (!host().selectAudioTrack(args.getString("key")))
                throw ActionException("No audio track '${args.getString("key")}'. Use video_audio_tracks.", "NOT_FOUND")
            ok("Audio ${args.getString("key")}")
        },
        StoneAction("library.hidden_folders", "Video folders and whether each one is hidden from the library (hidden folders " +
            "are skipped by every other tool; the files stay on the phone).", ActionRisk.READ) {
            val hidden = host().hiddenFolders
            JSONObject().put("folders", JSONArray(host().videoFolders.map { (name, count) ->
                JSONObject().put("name", name).put("videos", count).put("hidden", name in hidden) }))
        },
        StoneAction("library.hide_folder", "Hide a folder from the library, or show it again. Nothing is moved or deleted.",
            ActionRisk.REVERSIBLE, listOf(
                ActionParam("folder", "string", "Folder name from library_hidden_folders.", true),
                ActionParam("hidden", "boolean", "true hides it, false shows it again.", true))) { args ->
            val folder = args.getString("folder")
            if (host().videoFolders.none { it.first == folder })
                throw ActionException("No folder '$folder'. Use library_hidden_folders.", "NOT_FOUND")
            host().setFolderHidden(folder, args.getBoolean("hidden"))
            ok(if (args.getBoolean("hidden")) "Folder hidden" else "Folder shown")
        },
        StoneAction("video.set_swipe_mode", "What a horizontal swipe on the video does: seek (move through the video, the " +
            "default) or track (change to the previous/next video).", ActionRisk.REVERSIBLE,
            listOf(ActionParam("mode", "string", "Swipe mode.", true, listOf("seek", "track")))) { args ->
            host().setSwipeMode(args.getString("mode")); ok("Swipe ${args.getString("mode")}")
        },
    )
}
