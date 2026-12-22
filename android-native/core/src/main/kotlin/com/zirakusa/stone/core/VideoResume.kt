package com.zirakusa.stone.core

/**
 * Stone Video's own rule for «seguir donde lo dejaste», per video.
 *
 * - Only videos of at least [MIN_DURATION_MS] are remembered (short clips always start over).
 * - A position under [MIN_WATCHED_MS] is not worth remembering.
 * - A video is «visto» when less than [finishedTailMs] is left: then it starts from the beginning.
 */
object VideoResume {
    const val MIN_DURATION_MS = 60_000L
    const val MIN_WATCHED_MS = 8_000L

    /** What counts as the end: the last 25 s, or 4 % of very long videos (whichever is longer). */
    fun finishedTailMs(durationMs: Long): Long = maxOf(25_000L, durationMs / 25)

    fun worthRemembering(durationMs: Long): Boolean = durationMs >= MIN_DURATION_MS

    fun isFinished(positionMs: Long, durationMs: Long): Boolean =
        durationMs > 0 && durationMs - positionMs <= finishedTailMs(durationMs)

    /** Where to start a video saved at [savedMs]; 0 means from the beginning. */
    fun startAt(savedMs: Long, durationMs: Long): Long = when {
        !worthRemembering(durationMs) -> 0L
        savedMs < MIN_WATCHED_MS -> 0L
        isFinished(savedMs, durationMs) -> 0L
        else -> savedMs
    }

    /** Fraction watched for the history bar (finished videos show full). */
    fun progress(positionMs: Long, durationMs: Long, finished: Boolean): Float = when {
        finished -> 1f
        durationMs <= 0 -> 0f
        else -> (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    }
}

/** One watched video, as kept by the history (no file name or path, only the library id). */
data class VideoWatch(val id: String, val positionMs: Long, val durationMs: Long, val watchedAtMs: Long,
    val finished: Boolean) {
    val resumeAtMs: Long get() = if (finished) 0L else VideoResume.startAt(positionMs, durationMs)
}

/** The history list: newest first, one entry per video, capped at [limit]. */
object VideoHistory {
    const val LIMIT = 300

    fun record(entries: List<VideoWatch>, watch: VideoWatch, limit: Int = LIMIT): List<VideoWatch> =
        (listOf(watch) + entries.filterNot { it.id == watch.id }).sortedByDescending { it.watchedAtMs }.take(limit)
}
