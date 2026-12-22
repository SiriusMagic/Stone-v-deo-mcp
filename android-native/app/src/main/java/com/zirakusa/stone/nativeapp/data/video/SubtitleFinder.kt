package com.zirakusa.stone.nativeapp.data.video

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.zirakusa.stone.core.SubtitleFiles
import java.io.File

/**
 * Finds subtitle files next to a video by name («Peli.mp4» → «Peli.srt», «Peli.es.vtt»), without new permissions:
 * the folder the user chose (SAF), what MediaStore lists in the same folder, or the folder itself when Android lets
 * the app read it. On Android 13+ MediaStore often hides non-media files; «Importar» (system picker) always works.
 */
object SubtitleFinder {
    fun find(context: Context, video: Uri): List<SubtitleLink> = runCatching {
        when {
            video.scheme == "file" -> fromFolder(File(video.path ?: return emptyList()))
            DocumentsContract.isDocumentUri(context, video) && isTree(video) -> fromTree(context, video)
            video.authority == MediaStore.AUTHORITY -> fromMediaStore(context, video)
            else -> emptyList()
        }
    }.getOrDefault(emptyList())

    /** Display name of a picked file, for the label and the MIME type. */
    fun displayName(context: Context, uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/').orEmpty()

    private fun isTree(uri: Uri) = runCatching { DocumentsContract.getTreeDocumentId(uri); true }.getOrDefault(false)

    private fun links(videoName: String, files: Map<String, String>): List<SubtitleLink> =
        SubtitleFiles.matches(videoName, files.keys.toList()).mapNotNull { name ->
            val mime = SubtitleFiles.mimeType(name) ?: return@mapNotNull null
            SubtitleLink(files.getValue(name), name, mime)
        }

    private fun fromFolder(video: File): List<SubtitleLink> {
        val siblings = video.parentFile?.listFiles()?.filter { it.isFile } ?: return emptyList()
        return links(video.name, siblings.associate { it.name to Uri.fromFile(it).toString() })
    }

    private fun fromTree(context: Context, video: Uri): List<SubtitleLink> {
        val documentId = DocumentsContract.getDocumentId(video)
        val parentId = documentId.substringBeforeLast('/', "").ifEmpty { return emptyList() }
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(video, parentId)
        val files = mutableMapOf<String, String>()
        var videoName = documentId.substringAfterLast('/')
        context.contentResolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0); val name = cursor.getString(1) ?: continue
                if (id == documentId) videoName = name
                files[name] = DocumentsContract.buildDocumentUriUsingTree(video, id).toString()
            }
        }
        return links(videoName, files)
    }

    private fun fromMediaStore(context: Context, video: Uri): List<SubtitleLink> {
        val resolver = context.contentResolver
        var name = ""; var path = ""; var relative = ""
        val columns = buildList {
            add(MediaStore.MediaColumns.DISPLAY_NAME); add(MediaStore.MediaColumns.DATA)
            if (Build.VERSION.SDK_INT >= 29) add(MediaStore.MediaColumns.RELATIVE_PATH)
        }.toTypedArray()
        resolver.query(video, columns, null, null, null)?.use {
            if (it.moveToFirst()) {
                name = it.getString(0).orEmpty(); path = it.getString(1).orEmpty()
                if (columns.size > 2) relative = it.getString(2).orEmpty()
            }
        }
        if (name.isEmpty()) return emptyList()
        val found = mutableMapOf<String, String>()
        if (relative.isNotEmpty()) {
            val files = MediaStore.Files.getContentUri("external")
            resolver.query(files, arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME),
                "${MediaStore.MediaColumns.RELATIVE_PATH}=?", arrayOf(relative), null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val file = cursor.getString(1) ?: continue
                    if (SubtitleFiles.isSubtitle(file))
                        found[file] = MediaStore.Files.getContentUri("external", cursor.getLong(0)).toString()
                }
            }
        }
        if (path.isNotEmpty()) File(path).parentFile?.listFiles()?.forEach { file ->
            if (file.isFile && file.canRead() && SubtitleFiles.isSubtitle(file.name))
                found.putIfAbsent(file.name, Uri.fromFile(file).toString())
        }
        return links(name, found)
    }
}
