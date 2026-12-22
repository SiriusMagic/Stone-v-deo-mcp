@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.zirakusa.stone.nativeapp.feature.player.video

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import com.zirakusa.stone.core.Song
import com.zirakusa.stone.nativeapp.R
import com.zirakusa.stone.nativeapp.feature.library.video.formatVideoDuration
import com.zirakusa.stone.nativeapp.playback.control.PlaybackState
import com.zirakusa.stone.nativeapp.playback.control.PlaybackViewModel
import com.zirakusa.stone.nativeapp.ui.system.ImmersiveWindowEffect
import com.zirakusa.stone.nativeapp.ui.theme.StonePalette
import com.zirakusa.stone.nativeapp.feature.player.sheets.PlayerTool
import com.zirakusa.stone.nativeapp.feature.privatefolder.MoveToPrivateDialog

private val PanelColor = Color(0xFF0E0D12)

/**
 * Video ⋮ menu. Portrait: bottom sheet. Landscape: right side panel so the video stays visible on the left.
 * Stone Video's own grouping: picture and sound first (subtitles, audio, framing, speed), then playback
 * (repeat, «Pausar al terminar este», floating window), then the file (information, private folder, delete).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun VideoOptionsSheet(state: PlaybackState, song: Song, playback: PlaybackViewModel,
    landscape: Boolean, videoScale: VideoScale?, onVideoScaleChange: (VideoScale) -> Unit,
    onSelect: (PlayerTool) -> Unit, onClose: () -> Unit) {
    val player = playback.player()
    var audioPicker by remember { mutableStateOf(false) }
    var subtitlePicker by remember { mutableStateOf(false) }
    var privateFolder by remember { mutableStateOf(false) }
    val content: @Composable () -> Unit = {
        VideoOptionsContent(state, song, player, videoScale, onVideoScaleChange, onSelect,
            onAudio = { audioPicker = true }, onSubtitles = { subtitlePicker = true },
            onPauseAfter = playback::setPauseAfterCurrent, onPrivate = { privateFolder = true })
    }
    if (landscape) {
        Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false)) {
            ImmersiveWindowEffect()
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxHeight().clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
                    contentAlignment = Alignment.CenterEnd) {
                    Icon(Icons.Default.ChevronRight, null, tint = Color(0x99FFFFFF), modifier = Modifier.size(40.dp))
                }
                Box(Modifier.fillMaxHeight().widthIn(min = 300.dp, max = 400.dp).fillMaxWidth(.40f).background(PanelColor)
                    .windowInsetsPadding(WindowInsets.displayCutout)) { content() }
            }
        }
    } else {
        ModalBottomSheet(onDismissRequest = onClose, containerColor = PanelColor) {
            ImmersiveWindowEffect()
            content()
        }
    }
    if (audioPicker) TrackPickerDialog(player, C.TRACK_TYPE_AUDIO) { audioPicker = false }
    if (subtitlePicker) VideoSubtitlePicker(song, playback) { subtitlePicker = false }
    if (privateFolder) MoveToPrivateDialog(song, onDone = { moved -> privateFolder = false; if (moved) onClose() })
}

@Composable private fun VideoOptionsContent(state: PlaybackState, song: Song, player: Player?,
    videoScale: VideoScale?, onVideoScaleChange: (VideoScale) -> Unit, onSelect: (PlayerTool) -> Unit,
    onAudio: () -> Unit, onSubtitles: () -> Unit, onPauseAfter: (Boolean) -> Unit, onPrivate: () -> Unit) {
    val playing = song.id == state.currentId
    val width = player?.videoSize?.width?.takeIf { playing && it > 0 } ?: song.width
    val height = player?.videoSize?.height?.takeIf { playing && it > 0 } ?: song.height
    val tracks = if (playing) player?.currentTracks ?: Tracks.EMPTY else Tracks.EMPTY
    LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 20.dp, end = 12.dp, bottom = 28.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(song.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2,
                        overflow = TextOverflow.Ellipsis, color = Color.White)
                    // Own format: duration first, then the full picture size.
                    Text(listOfNotNull(formatVideoDuration(song.durationMs),
                        if (width > 0 && height > 0) "$width × $height" else null).joinToString("  ·  "),
                        color = StonePalette.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
                }
                IconButton(onClick = { onSelect(PlayerTool.Share) }) {
                    Icon(Icons.Default.Share, stringResource(R.string.share), tint = Color.White)
                }
            }
        }
        item { GroupTitle(R.string.video_menu_picture_sound) }
        if (playing) item {
            OptionRow(Icons.Default.Subtitles, stringResource(R.string.subtitles),
                selectedTrackLabel(tracks, C.TRACK_TYPE_TEXT) ?: stringResource(R.string.track_off), onSubtitles)
        }
        if (playing) item {
            OptionRow(Icons.Default.Audiotrack, stringResource(R.string.audio_track),
                selectedTrackLabel(tracks, C.TRACK_TYPE_AUDIO) ?: "—", onAudio)
        }
        if (videoScale != null) item {
            OptionRow(Icons.Default.Crop, stringResource(R.string.video_scale_toggle), scaleLabel(videoScale)) {
                onVideoScaleChange(videoScale.next())
            }
        }
        if (playing) item {
            OptionRow(Icons.Default.Speed, stringResource(R.string.speed), "${"%.1f".format(java.util.Locale.ROOT, state.speed)}×") {
                onSelect(PlayerTool.Speed)
            }
        }
        item { GroupTitle(R.string.video_menu_playback) }
        item {
            OptionRow(Icons.Default.Loop, stringResource(R.string.play_mode), stringResource(when (state.repeat) {
                Player.REPEAT_MODE_ONE -> R.string.repeat_one
                Player.REPEAT_MODE_ALL -> R.string.repeat_all
                else -> R.string.repeat_off
            })) { player?.let { it.repeatMode = (it.repeatMode + 1) % 3 } }
        }
        if (playing) item {
            Row(Modifier.fillMaxWidth().clickable { onPauseAfter(!state.pauseAfterCurrent) }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PauseCircleOutline, null, tint = Color(0xFFCFCBD6), modifier = Modifier.size(22.dp))
                Text(stringResource(R.string.video_pause_after_current), Modifier.weight(1f).padding(horizontal = 16.dp),
                    color = Color.White, fontSize = 15.sp)
                Switch(state.pauseAfterCurrent, onCheckedChange = onPauseAfter)
            }
        }
        item { OptionRow(Icons.Default.PictureInPicture, stringResource(R.string.floating_window)) { onSelect(PlayerTool.FloatingWindow) } }
        item { GroupTitle(R.string.video_menu_file) }
        item { OptionRow(Icons.Default.Info, stringResource(R.string.information)) { onSelect(PlayerTool.Tags) } }
        item { OptionRow(Icons.Default.Lock, stringResource(R.string.private_move)) { onPrivate() } }
        item { OptionRow(Icons.Default.DeleteOutline, stringResource(R.string.delete)) { onSelect(PlayerTool.Delete) } }
    }
}

@Composable private fun GroupTitle(label: Int) {
    Text(stringResource(label).uppercase(), color = StonePalette.Yellow, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp))
}

@Composable private fun OptionRow(icon: ImageVector, label: String, value: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Color(0xFFCFCBD6), modifier = Modifier.size(22.dp))
        Text(label, Modifier.weight(1f).padding(horizontal = 16.dp), color = Color.White, fontSize = 15.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        value?.let { Text(it, color = StonePalette.Muted, fontSize = 13.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 150.dp)) }
    }
}

@Composable internal fun scaleLabel(scale: VideoScale) = when (scale) {
    VideoScale.AUTO -> stringResource(R.string.video_scale_short_auto)
    VideoScale.FIT -> stringResource(R.string.video_scale_short_fit)
    VideoScale.ZOOM -> stringResource(R.string.video_scale_short_zoom)
    VideoScale.FILL -> stringResource(R.string.video_scale_short_fill)
    VideoScale.RATIO_16_9 -> "16:9"
    VideoScale.RATIO_4_3 -> "4:3"
}

private fun trackLabel(group: Tracks.Group, index: Int, position: Int): String {
    val format = group.getTrackFormat(index)
    val language = format.language?.takeIf { it.isNotBlank() && it != "und" }
    return format.label ?: language?.let { java.util.Locale.forLanguageTag(it).displayLanguage.ifBlank { it } }
        ?: "Pista $position"
}

private fun selectedTrackLabel(tracks: Tracks, type: Int): String? {
    var position = 0
    tracks.groups.filter { it.type == type }.forEach { group ->
        for (index in 0 until group.length) {
            position++
            if (group.isTrackSelected(index)) return trackLabel(group, index, position)
        }
    }
    return null
}

/** Lists the tracks of [type] (audio; subtitles use VideoSubtitlePicker). */
@Composable private fun TrackPickerDialog(player: Player?, type: Int, close: () -> Unit) {
    val groups = player?.currentTracks?.groups?.filter { it.type == type }.orEmpty()
    AlertDialog(onDismissRequest = close, containerColor = PanelColor,
        title = { ImmersiveWindowEffect(); Text(stringResource(R.string.audio_track)) },
        text = {
            Column {
                if (groups.isEmpty()) Text(stringResource(R.string.track_none), color = StonePalette.Muted)
                var position = 0
                groups.forEach { group ->
                    for (index in 0 until group.length) {
                        position++
                        if (!group.isTrackSupported(index)) continue
                        val label = trackLabel(group, index, position)
                        TextButton(onClick = {
                            player?.let { it.trackSelectionParameters = it.trackSelectionParameters.buildUpon()
                                .setTrackTypeDisabled(type, false)
                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index)).build() }
                            close()
                        }) {
                            Text((if (group.isTrackSelected(index)) "✓ " else "") + label,
                                color = if (group.isTrackSelected(index)) StonePalette.Yellow else Color.White)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text(stringResource(R.string.cancel)) } })
}
