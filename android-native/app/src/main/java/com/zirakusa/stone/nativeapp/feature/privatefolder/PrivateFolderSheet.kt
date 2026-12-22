package com.zirakusa.stone.nativeapp.feature.privatefolder

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zirakusa.stone.core.Song
import com.zirakusa.stone.nativeapp.R
import com.zirakusa.stone.nativeapp.data.video.VideoPrivacyStore
import com.zirakusa.stone.nativeapp.feature.library.video.formatVideoDuration
import com.zirakusa.stone.nativeapp.ui.system.ImmersiveWindowEffect
import com.zirakusa.stone.nativeapp.ui.theme.StonePalette

/** While the private folder (or its PIN) is on screen, the error report takes no screenshot. */
object PrivateScreen {
    @Volatile var open: Int = 0
        private set
    @Composable fun Mark() {
        DisposableEffect(Unit) { synchronized(this@PrivateScreen) { open++ }
            onDispose { synchronized(this@PrivateScreen) { open-- } } }
    }
}

/** Dialogs of the private folder: Android blanks them in screenshots, recordings and recent apps. */
internal val SecureDialog = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn)

/**
 * Ajustes › Carpeta privada. Locked behind the PIN each time it opens; lists the private videos with «Ver» and
 * «Sacar». «Olvidé el PIN» first asks for the phone's own screen lock (Android's confirm-credential screen); on a
 * phone without a screen lock it starts a 24 h wait instead, visible and cancellable. Nothing is deleted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun PrivateFolderSheet(allSongs: List<Song>, onPlay: (Song) -> Unit, dismiss: () -> Unit) {
    val context = LocalContext.current
    val store = VideoPrivacyStore.get(context)
    val privacy by store.state.collectAsStateWithLifecycle()
    var unlocked by remember { mutableStateOf(false) }
    var forgot by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    PrivateScreen.Mark()
    val lockFailed = stringResource(R.string.private_forgot_lock_failed)
    val credential = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        forgot = false
        if (result.resultCode == Activity.RESULT_OK) confirmReset = true
        else Toast.makeText(context, lockFailed, Toast.LENGTH_LONG).show()
    }
    if (confirmReset) {
        AlertDialog(onDismissRequest = { confirmReset = false }, containerColor = StonePalette.Surface, properties = SecureDialog,
            title = { ImmersiveWindowEffect(); Text(stringResource(R.string.private_forgot_pin)) },
            text = { Text(stringResource(R.string.private_reset_confirm)) },
            confirmButton = { TextButton(onClick = { store.resetPin(); confirmReset = false; dismiss() }) {
                Text(stringResource(R.string.private_reset_action)) } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) } })
        return
    }
    if (forgot) {
        val title = stringResource(R.string.private_forgot_lock_title)
        val description = stringResource(R.string.private_forgot_lock_desc)
        val intent = remember { confirmCredentialIntent(context, title, description) }
        if (intent != null) {
            LaunchedEffect(intent) { credential.launch(intent) }
            return
        }
        ForgotWaitDialog(store, onReset = { forgot = false; dismiss() }, onClose = { forgot = false })
        return
    }
    val videos = remember(allSongs, privacy.privateIds) { allSongs.filter { it.id in privacy.privateIds } }
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = StonePalette.Chip,
        properties = ModalBottomSheetProperties(securePolicy = SecureFlagPolicy.SecureOn),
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

/** Android's own «confirm your screen lock» screen, or null when the phone has no screen lock. */
@Suppress("DEPRECATION") // The framework intent still works on every version; BiometricPrompt would need API 30 here.
private fun confirmCredentialIntent(context: Context, title: String, description: String) =
    context.getSystemService(KeyguardManager::class.java)?.takeIf { it.isDeviceSecure }
        ?.createConfirmDeviceCredentialIntent(title, description)

/** «Olvidé el PIN» without a screen lock: start, follow or cancel the 24 h wait; reset only when it is over. */
@Composable private fun ForgotWaitDialog(store: VideoPrivacyStore, onReset: () -> Unit, onClose: () -> Unit) {
    var remaining by remember { mutableLongStateOf(store.forgotWaitRemainingMs()) }
    LaunchedEffect(Unit) { while (true) { delay(1_000); remaining = store.forgotWaitRemainingMs() } }
    AlertDialog(onDismissRequest = onClose, containerColor = StonePalette.Surface, properties = SecureDialog,
        title = { ImmersiveWindowEffect(); Text(stringResource(R.string.private_forgot_pin)) },
        text = {
            Column {
                Text(stringResource(R.string.private_forgot_wait_explain))
                if (remaining > 0) Text(stringResource(R.string.private_forgot_wait_running, formatWait(remaining)),
                    color = StonePalette.Yellow, modifier = Modifier.padding(top = 8.dp))
                if (remaining == 0L) Text(stringResource(R.string.private_reset_confirm), modifier = Modifier.padding(top = 8.dp))
            }
        },
        confirmButton = {
            when {
                remaining < 0 -> TextButton(onClick = { store.startForgotWait(); remaining = store.forgotWaitRemainingMs() }) {
                    Text(stringResource(R.string.private_forgot_wait_start)) }
                remaining == 0L -> TextButton(onClick = { if (store.finishForgotWait()) onReset() }) {
                    Text(stringResource(R.string.private_reset_action)) }
                else -> TextButton(onClick = { store.cancelForgotWait(); remaining = -1 }) {
                    Text(stringResource(R.string.private_forgot_wait_cancel)) }
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } })
}

internal fun formatWait(ms: Long): String {
    val minutes = (ms + 59_999) / 60_000
    return "%d h %02d min".format(java.util.Locale.ROOT, minutes / 60, minutes % 60)
}
