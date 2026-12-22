package com.zirakusa.stone.nativeapp.feature.player.video

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.stone.core.TapZone
import com.zirakusa.stone.nativeapp.R
import com.zirakusa.stone.nativeapp.feature.library.video.formatVideoDuration
import com.zirakusa.stone.nativeapp.ui.theme.StonePalette
import kotlin.math.roundToInt

private val Glass = Color(0xD9141218)

/** Brightness/volume: a short horizontal capsule at the top (icon, bar, percentage), not a tall side column. */
@Composable internal fun VideoAdjustmentIndicator(adjustment: VideoAdjustment, modifier: Modifier) {
    val brightness = adjustment.side == VideoAdjustmentSide.Brightness
    Row(modifier.padding(top = 28.dp).width(212.dp).height(38.dp).background(Glass, CircleShape)
        .padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (brightness) Icons.Default.LightMode else Icons.Default.GraphicEq,
            stringResource(if (brightness) R.string.video_brightness else R.string.video_volume),
            tint = StonePalette.Yellow, modifier = Modifier.size(18.dp))
        Box(Modifier.weight(1f).padding(horizontal = 10.dp).height(5.dp).clip(CircleShape).background(Color(0x55FFFFFF))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(adjustment.value.coerceIn(0f, 1f)).background(StonePalette.Yellow))
        }
        Text("${(adjustment.value * adjustment.maxPercent).roundToInt()}", color = Color.White, fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.widthIn(min = 30.dp))
    }
}

/** Horizontal seek: the jump and the time it lands on. */
@Composable internal fun SeekPreviewLabel(preview: SeekPreview, modifier: Modifier) {
    val delta = (preview.targetMs - preview.startMs) / 1000
    Column(modifier.background(Glass, RoundedCornerShape(14.dp)).padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text((if (delta >= 0) "+" else "−") + formatVideoDuration(abs(delta) * 1000), color = StonePalette.Yellow,
            fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("${formatVideoDuration(preview.targetMs)} / ${formatVideoDuration(preview.durationMs)}", color = Color.White,
            fontSize = 13.sp)
    }
}

private fun abs(value: Long) = if (value < 0) -value else value

/** Accumulated double tap on its side. */
@Composable internal fun StreakBadgeLabel(badge: StreakBadge, modifier: Modifier) {
    val back = badge.zone == TapZone.BACK
    Row(modifier.padding(horizontal = 40.dp).background(Glass, CircleShape).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (back) Icon(Icons.Default.FastRewind, null, tint = Color.White, modifier = Modifier.size(20.dp))
        Text((if (back) " −" else "+") + "${badge.totalMs / 1000} s ", color = Color.White, fontWeight = FontWeight.Bold)
        if (!back) Icon(Icons.Default.FastForward, null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

/** Holding the picture: plays at 2× until the finger lifts. */
@Composable internal fun FastHoldBanner(modifier: Modifier) {
    Row(modifier.padding(top = 84.dp).background(Glass, CircleShape).padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Speed, null, tint = StonePalette.Yellow, modifier = Modifier.size(18.dp))
        Text(" 2× ", color = Color.White, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.hold_speed_banner), color = Color(0xCCFFFFFF), fontSize = 13.sp)
    }
}

/** Zoom level; a tap goes back to 1×. */
@Composable internal fun ZoomChip(scale: Float, modifier: Modifier, reset: () -> Unit) {
    Row(modifier.padding(top = 76.dp, end = 16.dp).clip(CircleShape).background(Glass).clickable(onClick = reset)
        .padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.ZoomOutMap, null, tint = Color.White, modifier = Modifier.size(16.dp))
        Text(" ${"%.1f".format(java.util.Locale.ROOT, scale)}× · ${stringResource(R.string.video_zoom_reset)}",
            color = Color.White, fontSize = 12.sp)
    }
}

/** «Seguías en 12:34» with «Desde el inicio». */
@Composable internal fun ResumeBanner(atMs: Long, modifier: Modifier, startOver: () -> Unit) {
    Row(modifier.padding(bottom = 150.dp).background(Glass, CircleShape).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.History, null, tint = StonePalette.Yellow, modifier = Modifier.size(18.dp))
        Text(" " + stringResource(R.string.video_resumed_at, formatVideoDuration(atMs)), color = Color.White, fontSize = 13.sp)
        TextButton(onClick = startOver) { Text(stringResource(R.string.video_start_over), color = StonePalette.Yellow) }
    }
}

/** Guía de gestos: shown over the first video ever played, until «Entendido». */
@Composable internal fun GestureGuideCard(modifier: Modifier, onDone: () -> Unit) {
    Column(modifier.padding(24.dp).widthIn(max = 360.dp).clip(RoundedCornerShape(18.dp))
        .background(Color(0xE6101010)).clickable(onClick = {}).padding(18.dp)) {
        Text(stringResource(R.string.video_guide_title), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(stringResource(R.string.video_guide_body), color = Color.White.copy(alpha = .85f), fontSize = 14.sp,
            modifier = Modifier.padding(top = 8.dp))
        TextButton(onClick = onDone, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.video_guide_ok), color = StonePalette.Yellow)
        }
    }
}
