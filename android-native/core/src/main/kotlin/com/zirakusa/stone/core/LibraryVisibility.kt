package com.zirakusa.stone.core

/**
 * What the library (and therefore Arka) may see: everything except the private folder's videos and the
 * files of folders the user hid. Hiding never touches the files.
 */
object LibraryVisibility {
    fun visible(songs: List<Song>, privateIds: Set<String>, hiddenFolders: Set<String>): List<Song> =
        if (privateIds.isEmpty() && hiddenFolders.isEmpty()) songs
        else songs.filter { it.id !in privateIds && it.folder !in hiddenFolders }

    /** Folders of [songs] with their file counts, by name, including hidden ones. */
    fun folders(songs: List<Song>): List<Pair<String, Int>> = songs.filter { it.folder.isNotBlank() && it.isVideo }
        .groupingBy { it.folder }.eachCount().toList().sortedBy { it.first.lowercase() }
}
