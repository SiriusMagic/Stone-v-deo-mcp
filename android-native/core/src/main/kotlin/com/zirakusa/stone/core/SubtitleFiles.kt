package com.zirakusa.stone.core

/** External subtitle files next to a video: which names belong to it and which format each one is. */
object SubtitleFiles {
    /** Extension → MIME type understood by the player. */
    val mimeTypes = linkedMapOf(
        "srt" to "application/x-subrip",
        "vtt" to "text/vtt",
        "ass" to "text/x-ssa",
        "ssa" to "text/x-ssa",
    )

    fun extension(name: String): String = name.substringAfterLast('.', "").lowercase()

    fun isSubtitle(name: String): Boolean = extension(name) in mimeTypes

    fun mimeType(name: String): String? = mimeTypes[extension(name)]

    private fun base(name: String): String = name.substringBeforeLast('.', name).trim().lowercase()

    /**
     * Subtitle files that belong to [videoName], best first: same name («Peli.srt»), then the same name with a
     * language tag («Peli.es.srt», «Peli_eng.vtt»). Other files in the folder are ignored.
     */
    fun matches(videoName: String, candidates: List<String>): List<String> {
        val video = base(videoName)
        if (video.isEmpty()) return emptyList()
        return candidates.filter(::isSubtitle).mapNotNull { name ->
            val sub = base(name)
            val rank = when {
                sub == video -> 0
                sub.startsWith(video) && sub.length - video.length in 2..9 &&
                    sub[video.length] in LANGUAGE_SEPARATORS -> 1
                else -> return@mapNotNull null
            }
            rank to name
        }.sortedWith(compareBy({ it.first }, { it.second.lowercase() })).map { it.second }
    }

    /** Language tag of a matched file («es» in «Peli.es.srt»), or empty. */
    fun languageTag(videoName: String, subtitleName: String): String {
        val video = base(videoName); val sub = base(subtitleName)
        return if (sub.length > video.length + 1 && sub.startsWith(video)) sub.substring(video.length + 1) else ""
    }

    private val LANGUAGE_SEPARATORS = setOf('.', '_', '-', ' ')
}
