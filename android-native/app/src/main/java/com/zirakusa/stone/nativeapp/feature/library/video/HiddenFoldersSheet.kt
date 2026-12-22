package com.zirakusa.stone.nativeapp.feature.library.video

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zirakusa.stone.core.LibraryVisibility
import com.zirakusa.stone.core.Song
import com.zirakusa.stone.nativeapp.R
import com.zirakusa.stone.nativeapp.data.video.VideoPrivacyStore
import com.zirakusa.stone.nativeapp.ui.system.ImmersiveWindowEffect
import com.zirakusa.stone.nativeapp.ui.theme.StonePalette

/** Ajustes › Carpetas visibles: switch a folder off and its videos leave the library (the files stay). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun HiddenFoldersSheet(allSongs: List<Song>, dismiss: () -> Unit) {
    val store = VideoPrivacyStore.get(LocalContext.current)
    val privacy by store.state.collectAsStateWithLifecycle()
    val folders = remember(allSongs, privacy.privateIds) {
        LibraryVisibility.folders(allSongs.filterNot { it.id in privacy.privateIds })
    }
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = StonePalette.Chip,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        ImmersiveWindowEffect()
        Column(Modifier.fillMaxHeight(.8f).padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.hidden_folders), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.hidden_folders_hint), color = StonePalette.Muted,
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 10.dp))
            LazyColumn(Modifier.weight(1f)) {
                items(folders, key = { it.first }) { (folder, count) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(folder, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(pluralStringResource(R.plurals.hidden_folders_count, count, count), color = StonePalette.Muted,
                                style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(folder !in privacy.hiddenFolders, { visible -> store.setFolderHidden(folder, !visible) })
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
