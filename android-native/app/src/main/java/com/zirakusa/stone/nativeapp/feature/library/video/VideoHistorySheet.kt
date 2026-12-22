package com.zirakusa.stone.nativeapp.feature.library.video

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.zirakusa.stone.core.VideoResume
import com.zirakusa.stone.nativeapp.R
import com.zirakusa.stone.nativeapp.data.video.VideoMemoryStore
import com.zirakusa.stone.nativeapp.ui.system.ImmersiveWindowEffect
import com.zirakusa.stone.nativeapp.ui.theme.StonePalette
import java.text.DateFormat
import java.util.Date

/**
 * Ajustes › Historial de videos: what was watched, newest first, with how far it got and when. Tapping one plays it
 * from where it was left. Only videos still in the library are shown (never private ones).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun VideoHistorySheet(songs: List<Song>, onPlay: (Song) -> Unit, dismiss: () -> Unit) {
    val store = VideoMemoryStore.get(LocalContext.current)
    val history by store.history.collectAsStateWithLifecycle()
    val byId = remember(songs) { songs.filter { it.isVideo }.associateBy { it.id } }
    val rows = remember(history, byId) { history.mapNotNull { watch -> byId[watch.id]?.let { it to watch } } }
    var confirmClear by remember { mutableStateOf(false) }
    val format = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = StonePalette.Chip,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        ImmersiveWindowEffect()
        Column(Modifier.fillMaxHeight(.85f).padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.video_history), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                if (rows.isNotEmpty()) TextButton(onClick = { confirmClear = true }) { Text(stringResource(R.string.video_history_clear)) }
            }
            if (rows.isEmpty()) Text(stringResource(R.string.video_history_empty), color = StonePalette.Muted,
                modifier = Modifier.padding(vertical = 24.dp))
            LazyColumn(Modifier.weight(1f)) {
                items(rows, key = { it.first.id }) { (song, watch) ->
                    Column(Modifier.fillMaxWidth().clickable { onPlay(song) }.padding(vertical = 10.dp)) {
                        Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOf(format.format(Date(watch.watchedAtMs)),
                            if (watch.finished) stringResource(R.string.video_history_finished)
                            else "${formatVideoDuration(watch.positionMs)} / ${formatVideoDuration(watch.durationMs)}")
                            .joinToString(" · "), color = StonePalette.Muted, style = MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(progress = { VideoResume.progress(watch.positionMs, watch.durationMs, watch.finished) },
                            Modifier.fillMaxWidth().padding(top = 6.dp).height(3.dp), color = StonePalette.Yellow,
                            trackColor = StonePalette.Border, drawStopIndicator = {})
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, containerColor = StonePalette.Surface,
        title = { ImmersiveWindowEffect(); Text(stringResource(R.string.video_history_clear)) },
        text = { Text(stringResource(R.string.video_history_clear_confirm)) },
        confirmButton = { TextButton(onClick = { store.clearHistory(); confirmClear = false }) {
            Text(stringResource(R.string.video_history_clear)) } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } })
}
