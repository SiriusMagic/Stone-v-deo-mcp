package com.zirakusa.stone.nativeapp.feature.library.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.zirakusa.stone.nativeapp.R
import com.zirakusa.stone.nativeapp.feature.library.LibraryState
import com.zirakusa.stone.nativeapp.ui.components.StoneEmptyState
import com.zirakusa.stone.nativeapp.ui.components.StoneErrorState
import com.zirakusa.stone.nativeapp.ui.components.StoneSkeletonGrid
import com.zirakusa.stone.nativeapp.ui.components.StoneSkeletonList

/**
 * What an empty library tab shows («Estados y errores»):
 *  - the silhouette of the list or grid while the saved index is read or a scan runs;
 *  - nothing matches the search: say so and what to try;
 *  - the scan failed and there is no library yet: what happened, «Reintentar» and add another folder;
 *  - otherwise: what goes here and «Agregar música / videos» ([onAdd], the folder picker), when it applies.
 */
@Composable fun LibraryEmptyState(state: LibraryState, videos: Boolean, searching: Boolean = false,
    onAdd: (() -> Unit)? = null, onRetryScan: () -> Unit = {}) {
    val addLabel = stringResource(if (videos) R.string.empty_add_videos else R.string.empty_add_music)
    when {
        state.loading || state.scanning -> if (videos) StoneSkeletonGrid(columns = 2, rows = 4) else StoneSkeletonList(rows = 8)
        searching -> StoneEmptyState(Icons.Outlined.SearchOff,
            stringResource(if (videos) R.string.no_results_videos else R.string.no_results),
            stringResource(R.string.search_empty_hint))
        state.failed && state.songs.isEmpty() && onAdd != null -> StoneErrorState(onBack = onAdd,
            message = stringResource(R.string.scan_failed), icon = Icons.Outlined.FolderOff,
            onRetry = onRetryScan, backLabel = addLabel)
        else -> StoneEmptyState(if (videos) Icons.Outlined.VideoLibrary else Icons.Outlined.LibraryMusic,
            stringResource(if (videos) R.string.no_videos else R.string.no_songs),
            stringResource(if (videos) R.string.empty_videos_hint else R.string.empty_songs_hint),
            actionLabel = addLabel.takeIf { onAdd != null }, onAction = onAdd)
    }
}
