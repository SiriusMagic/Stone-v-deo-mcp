package com.zirakusa.stone.core

/**
 * A subtitle file read as text before the player gets it: at most [MAX_BYTES]; UTF-8 (with or without BOM) and UTF-16
 * with BOM are understood, and anything that is not valid UTF-8 is read as Latin-1, as old .srt files often are.
 * Same decoding rules as Stone's LyricsFile (the owner's code), with a size cap for subtitles.
 */
object SubtitleText {
    const val MAX_BYTES = 5 * 1024 * 1024

    sealed interface Result {
        data class Text(val value: String) : Result
        data object TooBig : Result
        data object NotText : Result
    }

    fun decode(bytes: ByteArray): Result {
        if (bytes.size > MAX_BYTES) return Result.TooBig
        if (bytes.isEmpty()) return Result.NotText
        val text = when {
            bytes.startsWith(0xEF, 0xBB, 0xBF) -> String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
            bytes.startsWith(0xFF, 0xFE) -> String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            bytes.startsWith(0xFE, 0xFF) -> String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            else -> utf8(bytes) ?: String(bytes, Charsets.ISO_8859_1)
        }
        if (text.any { it == '\u0000' || (it < ' ' && it != '\n' && it != '\r' && it != '\t' && it != '\u000C') })
            return Result.NotText
        val clean = text.replace("\r\n", "\n").replace('\r', '\n').trim()
        return if (clean.isEmpty()) Result.NotText else Result.Text(clean + "\n")
    }

    private fun ByteArray.startsWith(vararg prefix: Int) =
        size >= prefix.size && prefix.indices.all { this[it] == prefix[it].toByte() }

    private fun utf8(bytes: ByteArray): String? = runCatching {
        Charsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString()
    }.getOrNull()
}
