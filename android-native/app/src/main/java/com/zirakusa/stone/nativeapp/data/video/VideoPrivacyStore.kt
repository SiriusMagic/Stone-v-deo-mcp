package com.zirakusa.stone.nativeapp.data.video

import android.content.Context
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
 */
class VideoPrivacyStore private constructor(private val database: StoneDatabase, private val clock: () -> Long) {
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
    fun lockRemainingMs(): Long = ((database.getString(LOCK_KEY)?.toLongOrNull() ?: 0L) - clock()).coerceAtLeast(0L)

    fun checkPin(pin: String): Boolean {
        if (lockRemainingMs() > 0) return false
        val stored = database.getString(PIN_KEY) ?: return false
        if (PinHash.verify(pin, stored)) { database.remove(FAILURES_KEY); database.remove(LOCK_KEY); return true }
        val failures = (database.getString(FAILURES_KEY)?.toIntOrNull() ?: 0) + 1
        database.putString(FAILURES_KEY, failures.toString())
        val lock = PinAttempts.lockMs(failures)
        if (lock > 0) database.putString(LOCK_KEY, (clock() + lock).toString())
        return false
    }

    fun addPrivate(ids: Collection<String>) = savePrivate(mutable.value.privateIds + ids)
    fun removePrivate(ids: Collection<String>) = savePrivate(mutable.value.privateIds - ids.toSet())

    /**
     * «Olvidé el PIN»: forgets the PIN and gives every private video back to the library.
     * The files were never moved, so nothing is lost.
     */
    fun resetPin() {
        database.remove(PIN_KEY); database.remove(FAILURES_KEY); database.remove(LOCK_KEY)
        database.remove(PRIVATE_KEY)
        mutable.value = mutable.value.copy(privateIds = emptySet(), hasPin = false)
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
        @Volatile private var instance: VideoPrivacyStore? = null
        fun get(context: Context): VideoPrivacyStore = instance ?: synchronized(this) {
            instance ?: VideoPrivacyStore(StoneDatabase.get(context), System::currentTimeMillis).also { instance = it }
        }
        internal fun forTests(context: Context, clock: () -> Long): VideoPrivacyStore =
            VideoPrivacyStore(StoneDatabase.get(context), clock).also { instance = it }
        internal fun resetForTests() { instance = null }
    }
}
