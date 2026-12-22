package com.zirakusa.stone.nativeapp.playback.control

import android.app.Application
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.zirakusa.stone.core.Song
import com.zirakusa.stone.core.VideoResume
import com.zirakusa.stone.core.VideoWatch
import com.zirakusa.stone.nativeapp.data.video.SubtitleFinder
import com.zirakusa.stone.nativeapp.data.video.SubtitleLink
import com.zirakusa.stone.nativeapp.data.video.SubtitleImport
import com.zirakusa.stone.nativeapp.data.video.VideoMemoryStore
import com.zirakusa.stone.nativeapp.playback.StonePlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Stone Video's per-video layer on the shared player: «seguir donde lo dejaste» and the history, subtitle files
 * and «Pausar al terminar este». It only reads positions and never touches the files.
 */
internal class VideoSession(private val app: Application, private val scope: CoroutineScope,
    private val player: () -> Player?, private val changed: () -> Unit) {
    private val memory = VideoMemoryStore.get(app)
    private val videoIds = mutableSetOf<String>()
    private var sample: VideoWatch? = null
    private var bannerJob: Job? = null
    private var findJob: Job? = null
    private val mutableFiles = MutableStateFlow<List<SubtitleLink>>(emptyList())
    /** Subtitle files found next to the video that is playing. */
    val subtitleFiles: StateFlow<List<SubtitleLink>> = mutableFiles.asStateFlow()

    var pauseAfterCurrent = false; private set
    /** Position the current video was resumed at (0 when it started from the beginning). */
    var resumedAtMs = 0L; private set

    init {
        scope.launch { while (isActive) { delay(SAMPLE_MS); sample() } }
    }

    fun remember(songs: List<Song>) { songs.filter { it.isVideo }.mapTo(videoIds) { it.id } }

    private fun isVideo(item: MediaItem?) = item != null &&
        (item.mediaId in videoIds || item.mediaMetadata.mediaType == MediaMetadata.MEDIA_TYPE_VIDEO)

    /** Where [song] starts when it is tapped; also shows «Seguías en…». */
    fun startPosition(song: Song): Long {
        if (!song.isVideo) return 0L
        val start = memory.entry(song.id)?.resumeAtMs ?: 0L
        showBanner(start)
        return start
    }

    fun onTransition(item: MediaItem?, reason: Int) {
        sample?.let { previous ->
            if (previous.id != item?.mediaId) {
                val ended = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
                memory.record(previous.copy(finished = previous.finished || ended, watchedAtMs = System.currentTimeMillis()))
                sample = null
            }
        }
        if (!isVideo(item)) { mutableFiles.value = emptyList(); return }
        findSubtitles(item!!)
        // A new list starts where play() asked; next/previous and the end of a video resume here.
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) {
            val start = memory.entry(item.mediaId)?.resumeAtMs ?: 0L
            if (start > 0) player()?.seekTo(start)
            showBanner(start)
        }
    }

    fun onPlayingChanged() { sample(); sample?.let(memory::record) }

    fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (!playWhenReady && pauseAfterCurrent && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM)
            setPauseAfterCurrent(false)
    }

    fun flush() { sample(); sample?.let(memory::record) }

    private fun sample() {
        val p = player() ?: return
        val item = p.currentMediaItem
        if (!isVideo(item)) return
        val duration = p.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: return
        val position = p.currentPosition.coerceAtLeast(0)
        sample = VideoWatch(item!!.mediaId, position, duration, System.currentTimeMillis(),
            VideoResume.isFinished(position, duration))
    }

    private fun showBanner(atMs: Long) {
        bannerJob?.cancel()
        resumedAtMs = atMs
        changed()
        if (atMs > 0) bannerJob = scope.launch { delay(BANNER_MS); resumedAtMs = 0L; changed() }
    }

    /** «Empezar desde el principio» on the resume banner. */
    fun startOver() { player()?.seekTo(0); showBanner(0L) }

    fun setPauseAfterCurrent(enabled: Boolean) {
        pauseAfterCurrent = enabled
        StonePlaybackService.setPauseAtEndOfItems(enabled)
        changed()
    }

    // ---- subtitles ----
    private fun findSubtitles(item: MediaItem) {
        findJob?.cancel()
        mutableFiles.value = emptyList()
        val uri = item.localConfiguration?.uri ?: return
        findJob = scope.launch {
            mutableFiles.value = withContext(Dispatchers.IO) { SubtitleFinder.find(app, uri) }
            changed()
        }
    }

    fun linkedSubtitle(id: String): SubtitleLink? = memory.subtitle(id)

    /** Adds the linked subtitle (if any) to a new media item. */
    fun attach(builder: MediaItem.Builder, song: Song): MediaItem.Builder {
        if (song.isVideo) builder.setSubtitleConfigurations(listOfNotNull(memory.subtitle(song.id)?.let(::configuration)))
        return builder
    }

    /**
     * Links [link] to the video [id] (null unlinks it) and shows it at once if that video is playing. The file is first
     * checked and copied as UTF-8 ([SubtitleImport]); [done] gets null, or the message to show when it failed.
     */
    fun linkSubtitle(id: String, link: SubtitleLink?, done: (Int?) -> Unit = {}) {
        if (link == null) { apply(id, null); done(null); return }
        scope.launch {
            when (val result = withContext(Dispatchers.IO) { SubtitleImport.prepare(app, link) }) {
                is SubtitleImport.Result.Ready -> { apply(id, result.link); done(null) }
                is SubtitleImport.Result.Failed -> done(result.message)
            }
        }
    }

    private fun apply(id: String, link: SubtitleLink?) {
        val previous = memory.subtitle(id)
        memory.setSubtitle(id, link)
        if (previous != null && previous.uri != link?.uri) SubtitleImport.discard(app, previous)
        val p = player() ?: return
        val index = (0 until p.mediaItemCount).firstOrNull { p.getMediaItemAt(it).mediaId == id } ?: return
        val current = index == p.currentMediaItemIndex
        val position = p.currentPosition
        val playing = p.playWhenReady
        p.replaceMediaItem(index, p.getMediaItemAt(index).buildUpon()
            .setSubtitleConfigurations(listOfNotNull(link?.let(::configuration))).build())
        if (current) {
            p.seekTo(index, position)
            p.playWhenReady = playing
            if (link != null) p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).clearOverridesOfType(C.TRACK_TYPE_TEXT).build()
        }
        changed()
    }

    private fun configuration(link: SubtitleLink) = MediaItem.SubtitleConfiguration.Builder(link.uri.toUri())
        .setMimeType(link.mimeType).setLabel(link.name).setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build()

    private companion object {
        const val SAMPLE_MS = 4_000L
        const val BANNER_MS = 6_000L
    }
}
