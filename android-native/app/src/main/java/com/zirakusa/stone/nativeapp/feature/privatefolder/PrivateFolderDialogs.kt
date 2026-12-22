package com.zirakusa.stone.nativeapp.feature.privatefolder

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zirakusa.stone.core.PinHash
import com.zirakusa.stone.core.Song
import com.zirakusa.stone.nativeapp.R
import com.zirakusa.stone.nativeapp.data.video.VideoPrivacyStore
import com.zirakusa.stone.nativeapp.ui.system.ImmersiveWindowEffect
import com.zirakusa.stone.nativeapp.ui.theme.StonePalette

/** Create a PIN (typed twice) or unlock with it. [done] gets true when the PIN was created or accepted. */
@Composable internal fun PinDialog(create: Boolean, onForgot: (() -> Unit)? = null, done: (Boolean) -> Unit) {
    val store = VideoPrivacyStore.get(LocalContext.current)
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    var waitSeconds by remember { mutableLongStateOf(store.lockRemainingMs() / 1000) }
    PrivateScreen.Mark()
    AlertDialog(onDismissRequest = { done(false) }, containerColor = StonePalette.Surface, properties = SecureDialog,
        title = { ImmersiveWindowEffect(); Text(stringResource(if (create) R.string.private_create_pin else R.string.private_enter_pin)) },
        text = {
            Column {
                if (create) Text(stringResource(R.string.private_pin_hint), color = StonePalette.Muted,
                    modifier = Modifier.padding(bottom = 8.dp))
                if (create) Text(stringResource(R.string.private_pin_warning), color = StonePalette.Yellow,
                    modifier = Modifier.padding(bottom = 8.dp))
                PinField(pin, R.string.private_pin) { pin = it; error = null }
                if (create) PinField(confirm, R.string.private_pin_again) { confirm = it; error = null }
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 6.dp)) }
                if (waitSeconds > 0) Text(stringResource(R.string.private_wait, waitSeconds), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when {
                    !PinHash.isValidPin(pin) -> error = R.string.private_pin_invalid
                    create && pin != confirm -> error = R.string.private_pin_mismatch
                    create -> done(store.setPin(pin))
                    store.checkPin(pin) -> done(true)
                    else -> { error = R.string.private_pin_wrong; pin = ""; waitSeconds = store.lockRemainingMs() / 1000 }
                }
            }) { Text(stringResource(android.R.string.ok)) }
        },
        dismissButton = {
            Row {
                if (!create && onForgot != null) TextButton(onClick = onForgot) { Text(stringResource(R.string.private_forgot_pin)) }
                TextButton(onClick = { done(false) }) { Text(stringResource(R.string.cancel)) }
            }
        })
}

@Composable private fun PinField(value: String, label: Int, onChange: (String) -> Unit) {
    OutlinedTextField(value, { text -> onChange(text.filter(Char::isDigit).take(PinHash.MAX_LENGTH)) },
        label = { Text(stringResource(label)) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
}

/**
 * ⋮ › «Mover a carpeta privada»: asks for a PIN the first time, then confirms. The file stays where it is; the
 * video only leaves the library (and what Arka can read) until it is taken out again.
 */
@Composable internal fun MoveToPrivateDialog(song: Song, onDone: (moved: Boolean) -> Unit) {
    val store = VideoPrivacyStore.get(LocalContext.current)
    val privacy by store.state.collectAsStateWithLifecycle()
    if (!privacy.hasPin) { PinDialog(create = true) { created -> if (!created) onDone(false) }; return }
    AlertDialog(onDismissRequest = { onDone(false) }, containerColor = StonePalette.Surface,
        title = { ImmersiveWindowEffect(); Text(stringResource(R.string.private_move)) },
        text = { Text(stringResource(R.string.private_move_confirm, song.title)) },
        confirmButton = { TextButton(onClick = { store.addPrivate(listOf(song.id)); onDone(true) }) {
            Text(stringResource(R.string.private_move_action)) } },
        dismissButton = { TextButton(onClick = { onDone(false) }) { Text(stringResource(R.string.cancel)) } })
}
