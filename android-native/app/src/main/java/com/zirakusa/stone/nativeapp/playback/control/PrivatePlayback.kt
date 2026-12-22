package com.zirakusa.stone.nativeapp.playback.control

import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

/** What Android's media controls get for a video in the private folder: a neutral title and nothing else. */
object PrivatePlayback {
    private const val EXTRA = "stone.private"

    fun metadata(title: String): MediaMetadata = MediaMetadata.Builder().setTitle(title)
        .setMediaType(MediaMetadata.MEDIA_TYPE_VIDEO).setExtras(Bundle().apply { putBoolean(EXTRA, true) }).build()

    fun isPrivate(item: MediaItem?): Boolean = item?.mediaMetadata?.extras?.getBoolean(EXTRA) == true

    /** Queue positions to remove, last first, so earlier positions stay valid; [keep] stays (-1 = none). */
    fun indicesToDrop(queue: List<String>, privateIds: Set<String>, keep: Int): List<Int> =
        queue.indices.filter { it != keep && queue[it] in privateIds }.sortedDescending()
}
