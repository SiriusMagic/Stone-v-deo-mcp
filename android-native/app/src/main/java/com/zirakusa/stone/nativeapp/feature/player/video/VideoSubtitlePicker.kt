package com.zirakusa.stone.nativeapp.feature.player.video

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zirakusa.stone.core.Song
import com.zirakusa.stone.core.SubtitleFiles
import com.zirakusa.stone.nativeapp.R
import com.zirakusa.stone.nativeapp.data.video.SubtitleFinder
import com.zirakusa.stone.nativeapp.data.video.SubtitleLink
import com.zirakusa.stone.nativeapp.playback.control.PlaybackViewModel
import com.zirakusa.stone.nativeapp.playback.control.SubtitleControl
import com.zirakusa.stone.nativeapp.ui.system.ImmersiveWindowEffect
import com.zirakusa.stone.nativeapp.ui.theme.StonePalette

/**
 * Subtitles of the video that is playing: off, the tracks inside the file, files with the same name next to it
 * and «Importar archivo…» (.srt, .vtt, .ass, .ssa through Android's picker). The chosen file is remembered per video.
 */
@Composable internal fun VideoSubtitlePicker(song: Song, playback: PlaybackViewModel, close: () -> Unit) {
    val context = LocalContext.current
    val files by playback.video.subtitleFiles.collectAsStateWithLifecycle()
    val linked = remember(song.id) { mutableStateOf(playback.video.linkedSubtitle(song.id)) }
    val choices = SubtitleControl.choices(playback.player(), files, linked.value)
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = SubtitleFinder.displayName(context, uri)
        val mime = SubtitleFiles.mimeType(name)
        if (mime == null) {
            Toast.makeText(context, R.string.subtitle_not_supported, Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        // Read once and copied as UTF-8 into Stone's storage: no lasting permission on the original is kept.
        playback.video.linkSubtitle(song.id, SubtitleLink(uri.toString(), name, mime)) { error ->
            if (error != null) Toast.makeText(context, error, Toast.LENGTH_LONG).show()
            else linked.value = playback.video.linkedSubtitle(song.id)
        }
        close()
    }
    AlertDialog(onDismissRequest = close, containerColor = StonePalette.Surface,
        title = { ImmersiveWindowEffect(); Text(stringResource(R.string.subtitles)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                choices.forEach { choice ->
                    val label = when (choice.kind) {
                        "off" -> stringResource(R.string.track_off)
                        "file" -> stringResource(R.string.subtitle_file_label, choice.label)
                        else -> choice.label
                    }
                    TextButton(onClick = {
                        if (choice.key == "off" && linked.value != null) {
                            playback.video.linkSubtitle(song.id, null); linked.value = null
                        }
                        SubtitleControl.select(playback.player(), choice.key, files) { link ->
                            playback.video.linkSubtitle(song.id, link) { error ->
                                if (error != null) Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                                else linked.value = playback.video.linkedSubtitle(song.id)
                            }
                        }
                        close()
                    }) {
                        Text((if (choice.selected) "✓ " else "") + label,
                            color = if (choice.selected) StonePalette.Yellow else androidx.compose.ui.graphics.Color.White)
                    }
                }
                if (files.isEmpty()) Text(stringResource(R.string.subtitle_none_found), color = StonePalette.Muted,
                    modifier = Modifier.padding(vertical = 6.dp))
                OutlinedButton(onClick = { import.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Icon(Icons.Default.FileOpen, null)
                    Text(stringResource(R.string.subtitle_import), Modifier.padding(start = 8.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text(stringResource(R.string.cancel)) } })
}
