package com.zirakusa.stone.nativeapp.data.video

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import com.zirakusa.stone.core.SubtitleText
import com.zirakusa.stone.nativeapp.R
import java.io.File
import java.security.MessageDigest

/**
 * A chosen subtitle file is read once (at most [SubtitleText.MAX_BYTES]), turned into UTF-8 (UTF-16 with BOM and
 * Latin-1 are understood) and kept as a small copy in Stone Video's own storage. The player reads only the copy,
 * so Stone keeps no lasting permission on the original: any it held for it is released.
 */
object SubtitleImport {
    sealed interface Result {
        data class Ready(val link: SubtitleLink) : Result
        /** A string resource that says why it failed. */
        data class Failed(val message: Int) : Result
    }

    private fun folder(context: Context) = File(context.applicationContext.filesDir, "subtitles").apply { mkdirs() }

    /** True when [uri] is already one of Stone's copies. */
    fun isCopy(context: Context, uri: String): Boolean =
        uri.startsWith("file:") && uri.toUri().path?.startsWith(folder(context).path + File.separator) == true

    fun prepare(context: Context, link: SubtitleLink): Result {
        if (isCopy(context, link.uri)) return Result.Ready(link)
        val source = link.uri.toUri()
        val bytes = runCatching { read(context, source) }.getOrNull() ?: return Result.Failed(R.string.subtitle_read_failed)
        val text = when (val decoded = SubtitleText.decode(bytes)) {
            SubtitleText.Result.TooBig -> return Result.Failed(R.string.subtitle_too_big)
            SubtitleText.Result.NotText -> return Result.Failed(R.string.subtitle_not_text)
            is SubtitleText.Result.Text -> decoded.value
        }
        val extension = link.name.substringAfterLast('.', "srt").lowercase().take(4)
        val name = MessageDigest.getInstance("SHA-256").digest(link.uri.toByteArray()).take(10)
            .joinToString("") { "%02x".format(it) }
        val copy = File(folder(context), "$name.$extension")
        runCatching { copy.writeText(text, Charsets.UTF_8) }.onFailure { return Result.Failed(R.string.subtitle_read_failed) }
        release(context, source)
        return Result.Ready(link.copy(uri = Uri.fromFile(copy).toString()))
    }

    /** Deletes Stone's copy behind [link] (only files in its own subtitles folder). */
    fun discard(context: Context, link: SubtitleLink?) {
        if (link == null || !isCopy(context, link.uri)) return
        link.uri.toUri().path?.let { File(it).delete() }
    }

    private fun read(context: Context, uri: Uri): ByteArray? =
        context.contentResolver.openInputStream(uri)?.use { input ->
            val limit = SubtitleText.MAX_BYTES + 1
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(64 * 1024)
            while (buffer.size() < limit) {
                val count = input.read(chunk, 0, minOf(chunk.size, limit - buffer.size()))
                if (count < 0) break
                buffer.write(chunk, 0, count)
            }
            buffer.toByteArray()
        }

    /** Gives back a lasting read permission Stone held on [uri], if any; it is no longer needed. */
    private fun release(context: Context, uri: Uri) {
        if (uri.scheme != "content") return
        val resolver = context.contentResolver
        if (resolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission })
            runCatching { resolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }
}
