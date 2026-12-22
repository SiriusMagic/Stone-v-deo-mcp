package com.zirakusa.stone.nativeapp.playback.control

import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import com.zirakusa.stone.nativeapp.data.video.SubtitleLink

/** One entry of the subtitle list: «off», a track inside the video («track:N») or a file next to it («file:N»). */
data class SubtitleChoice(val key: String, val label: String, val kind: String, val selected: Boolean)

/** The same subtitle list and choice for the ⋮ menu and for Arka (video_subtitles / video_set_subtitle). */
object SubtitleControl {
    fun choices(player: Player?, files: List<SubtitleLink>, linked: SubtitleLink?): List<SubtitleChoice> {
        val tracks = player?.currentTracks ?: Tracks.EMPTY
        val disabled = player?.trackSelectionParameters?.disabledTrackTypes?.contains(C.TRACK_TYPE_TEXT) == true
        val embedded = mutableListOf<SubtitleChoice>()
        var position = 0
        tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }.forEach { group ->
            for (index in 0 until group.length) {
                position++
                if (!group.isTrackSupported(index)) continue
                val format = group.getTrackFormat(index)
                val language = format.language?.takeIf { it.isNotBlank() && it != "und" }
                val label = format.label ?: language?.let { java.util.Locale.forLanguageTag(it).displayLanguage.ifBlank { it } }
                    ?: "Pista $position"
                embedded += SubtitleChoice("track:$position", label, "track", !disabled && group.isTrackSelected(index))
            }
        }
        val found = files.mapIndexed { index, link -> SubtitleChoice("file:${index + 1}", link.name, "file", linked?.name == link.name) }
        val off = SubtitleChoice("off", "off", "off", embedded.none { it.selected })
        return listOf(off) + embedded + found
    }

    /** Applies [key]; files are linked through [link]. False when the key is not in the list. */
    fun select(player: Player?, key: String, files: List<SubtitleLink>, link: (SubtitleLink?) -> Unit): Boolean {
        val p = player ?: return false
        when {
            key == "off" -> p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
            key.startsWith("file:") -> {
                val file = files.getOrNull((key.removePrefix("file:").toIntOrNull() ?: return false) - 1) ?: return false
                link(file)
            }
            key.startsWith("track:") -> {
                val wanted = key.removePrefix("track:").toIntOrNull() ?: return false
                var position = 0
                p.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }.forEach { group ->
                    for (index in 0 until group.length) {
                        position++
                        if (position == wanted && group.isTrackSupported(index)) {
                            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index)).build()
                            return true
                        }
                    }
                }
                return false
            }
            else -> return false
        }
        return true
    }
}

/** Audio tracks of the video that is playing («track:N»), for the ⋮ menu's list and Arka (video_audio_tracks). */
object AudioTrackControl {
    fun choices(player: Player?): List<SubtitleChoice> {
        val result = mutableListOf<SubtitleChoice>()
        var position = 0
        player?.currentTracks?.groups?.filter { it.type == C.TRACK_TYPE_AUDIO }?.forEach { group ->
            for (index in 0 until group.length) {
                position++
                if (!group.isTrackSupported(index)) continue
                val format = group.getTrackFormat(index)
                val language = format.language?.takeIf { it.isNotBlank() && it != "und" }
                val label = format.label ?: language?.let { java.util.Locale.forLanguageTag(it).displayLanguage.ifBlank { it } }
                    ?: "Pista $position"
                result += SubtitleChoice("track:$position", label, "track", group.isTrackSelected(index))
            }
        }
        return result
    }

    fun select(player: Player?, key: String): Boolean {
        val p = player ?: return false
        val wanted = key.removePrefix("track:").toIntOrNull() ?: return false
        var position = 0
        p.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }.forEach { group ->
            for (index in 0 until group.length) {
                position++
                if (position == wanted && group.isTrackSupported(index)) {
                    p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index)).build()
                    return true
                }
            }
        }
        return false
    }
}
