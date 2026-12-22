package com.zirakusa.stone.nativeapp.feature.privatefolder

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zirakusa.stone.core.Song
import com.zirakusa.stone.nativeapp.R
import com.zirakusa.stone.nativeapp.data.video.VideoPrivacyStore
import com.zirakusa.stone.nativeapp.feature.library.video.formatVideoDuration
import com.zirakusa.stone.nativeapp.ui.system.ImmersiveWindowEffect
import com.zirakusa.stone.nativeapp.ui.theme.StonePalette

/**
 * Ajustes › Carpeta privada. Locked behind the PIN each time it opens; lists the private videos with «Ver» and
 * «Sacar». «Olvidé el PIN» forgets the PIN and gives the videos back to the library (nothing is deleted).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun PrivateFolderSheet(allSongs: List<Song>, onPlay: (Song) -> Unit, dismiss: () -> Unit) {
    val store = VideoPrivacyStore.get(LocalContext.current)
    val privacy by store.state.collectAsStateWithLifecycle()
    var unlocked by remember { mutableStateOf(false) }
    var forgot by remember { mutableStateOf(false) }
    if (forgot) {
        AlertDialog(onDismissRequest = { forgot = false }, containerColor = StonePalette.Surface,
            title = { ImmersiveWindowEffect(); Text(stringResource(R.string.private_forgot_pin)) },
            text = { Text(stringResource(R.string.private_reset_confirm)) },
            confirmButton = { TextButton(onClick = { store.resetPin(); forgot = false; dismiss() }) {
                Text(stringResource(R.string.private_reset_action)) } },
            dismissButton = { TextButton(onClick = { forgot = false }) { Text(stringResource(R.string.cancel)) } })
        return
    }
    if (!unlocked) {
        PinDialog(create = !privacy.hasPin, onForgot = { forgot = true }) { ok -> if (ok) unlocked = true else dismiss() }
        return
    }
    val videos = remember(allSongs, privacy.privateIds) { allSongs.filter { it.id in privacy.privateIds } }
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = StonePalette.Chip,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        ImmersiveWindowEffect()
        Column(Modifier.fillMaxHeight(.8f).padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.private_folder), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.private_folder_hint), color = StonePalette.Muted,
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 10.dp))
            if (videos.isEmpty()) Text(stringResource(R.string.private_empty), color = StonePalette.Muted,
                modifier = Modifier.padding(vertical = 24.dp))
            LazyColumn(Modifier.weight(1f)) {
                items(videos, key = { it.id }) { video ->
                    Row(Modifier.fillMaxWidth().clickable { onPlay(video) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PlayArrow, null, tint = StonePalette.Yellow)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(video.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatVideoDuration(video.durationMs), color = StonePalette.Muted,
                                style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { store.removePrivate(listOf(video.id)) }) {
                            Icon(Icons.Default.LockOpen, stringResource(R.string.private_take_out))
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
