package com.zirakusa.stone.nativeapp.data.video

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.zirakusa.stone.core.MonotonicClock
import com.zirakusa.stone.core.MonotonicDeadline
import com.zirakusa.stone.core.PinAttempts
import com.zirakusa.stone.core.PinHash
import com.zirakusa.stone.nativeapp.data.persistence.StoneDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

/** Which videos are in the private folder and which folders the user hid. */
data class VideoPrivacyState(val privateIds: Set<String> = emptySet(), val hiddenFolders: Set<String> = emptySet(),
    val hasPin: Boolean = false)

/**
 * Carpeta privada and Carpetas ocultas. The files stay where they are: a private video only leaves Stone Video's
 * library (and everything Arka can read) until it is taken out again. Nothing is moved, renamed or deleted, and it
 * is not encryption: a file manager still shows the file. The PIN is kept only as a salted hash ([PinHash]).
 * Waits (after wrong PINs, and «Olvidé el PIN» on a phone without a screen lock) are measured on the time since boot
 * ([MonotonicDeadline]), so moving the phone's clock does not shorten them; after a reboot they start again.
 */
class VideoPrivacyStore private constructor(private val database: StoneDatabase, private val clock: () -> MonotonicClock) {
    private val mutable = MutableStateFlow(read())
    val state: StateFlow<VideoPrivacyState> = mutable.asStateFlow()

    // ---- Carpeta privada ----
    fun setPin(pin: String): Boolean {
        if (!PinHash.isValidPin(pin)) return false
        database.putString(PIN_KEY, PinHash.create(pin))
        database.remove(FAILURES_KEY); database.remove(LOCK_KEY)
        mutable.value = mutable.value.copy(hasPin = true)
        return true
    }

    /** Milliseconds to wait before another try (0 = may try now). */
    fun lockRemainingMs(): Long = remaining(LOCK_KEY)

    /** The rest of [key]'s wait; a reboot restarts it (and saves it from now). */
    private fun remaining(key: String): Long {
        val saved = MonotonicDeadline.decode(database.getString(key)) ?: return 0L
        val now = clock()
        val current = saved.reanchored(now)
        if (current != saved) database.putString(key, current.encode())
        return current.remainingMs(now)
    }

    fun checkPin(pin: String): Boolean {
        if (lockRemainingMs() > 0) return false
        val stored = database.getString(PIN_KEY) ?: return false
        if (PinHash.verify(pin, stored)) { database.remove(FAILURES_KEY); database.remove(LOCK_KEY); return true }
        val failures = (database.getString(FAILURES_KEY)?.toIntOrNull() ?: 0) + 1
        database.putString(FAILURES_KEY, failures.toString())
        val lock = PinAttempts.lockMs(failures)
        if (lock > 0) database.putString(LOCK_KEY, MonotonicDeadline.start(clock(), lock).encode())
        return false
    }

    fun addPrivate(ids: Collection<String>) = savePrivate(mutable.value.privateIds + ids)
    fun removePrivate(ids: Collection<String>) = savePrivate(mutable.value.privateIds - ids.toSet())

    /**
     * «Olvidé el PIN»: forgets the PIN and gives every private video back to the library.
     * The files were never moved, so nothing is lost.
     */
    fun resetPin() {
        database.remove(PIN_KEY); database.remove(FAILURES_KEY); database.remove(LOCK_KEY); database.remove(FORGOT_KEY)
        database.remove(PRIVATE_KEY)
        mutable.value = mutable.value.copy(privateIds = emptySet(), hasPin = false)
    }

    /**
     * «Olvidé el PIN» on a phone with no screen lock: the reset waits [FORGOT_WAIT_MS] (visible and cancellable).
     * Returns the milliseconds left; 0 when a started wait is over. -1 when none is running.
     */
    fun forgotWaitRemainingMs(): Long = if (database.getString(FORGOT_KEY) == null) -1L else remaining(FORGOT_KEY)

    fun startForgotWait() {
        if (database.getString(FORGOT_KEY) == null)
            database.putString(FORGOT_KEY, MonotonicDeadline.start(clock(), FORGOT_WAIT_MS).encode())
    }

    fun cancelForgotWait() = database.remove(FORGOT_KEY)

    /** Resets only when the started wait is over. */
    fun finishForgotWait(): Boolean {
        if (forgotWaitRemainingMs() != 0L) return false
        resetPin(); return true
    }

    // ---- Carpetas ocultas ----
    fun setFolderHidden(folder: String, hidden: Boolean) {
        if (folder.isBlank()) return
        val next = if (hidden) mutable.value.hiddenFolders + folder else mutable.value.hiddenFolders - folder
        database.putString(HIDDEN_KEY, JSONArray(next.sorted()).toString())
        mutable.value = mutable.value.copy(hiddenFolders = next)
    }

    private fun savePrivate(ids: Set<String>) {
        database.putString(PRIVATE_KEY, JSONArray(ids.sorted()).toString())
        mutable.value = mutable.value.copy(privateIds = ids)
    }

    private fun read() = VideoPrivacyState(strings(PRIVATE_KEY), strings(HIDDEN_KEY), database.getString(PIN_KEY) != null)

    private fun strings(key: String): Set<String> = runCatching {
        JSONArray(database.getString(key) ?: "[]").let { array -> (0 until array.length()).map(array::getString).toSet() }
    }.getOrDefault(emptySet())

    companion object {
        private const val PIN_KEY = "private.pin"
        private const val FAILURES_KEY = "private.failures"
        private const val LOCK_KEY = "private.lockUntil"
        private const val PRIVATE_KEY = "private.ids"
        private const val HIDDEN_KEY = "library.hiddenFolders"
        private const val FORGOT_KEY = "private.forgotUntil"
        const val FORGOT_WAIT_MS = 24 * 60 * 60 * 1000L

        /** Settings.Global.BOOT_COUNT (Android 7+) and the time since boot, which the clock setting cannot move. */
        fun systemClock(context: Context): () -> MonotonicClock {
            val resolver = context.applicationContext.contentResolver
            return { MonotonicClock(runCatching { Settings.Global.getInt(resolver, Settings.Global.BOOT_COUNT) }
                .getOrDefault(-1), SystemClock.elapsedRealtime()) }
        }
        @Volatile private var instance: VideoPrivacyStore? = null
        fun get(context: Context): VideoPrivacyStore = instance ?: synchronized(this) {
            instance ?: VideoPrivacyStore(StoneDatabase.get(context), systemClock(context)).also { instance = it }
        }
        internal fun forTests(context: Context, clock: () -> MonotonicClock): VideoPrivacyStore =
            VideoPrivacyStore(StoneDatabase.get(context), clock).also { instance = it }
        internal fun resetForTests() { instance = null }
    }
}
