package com.zirakusa.stone.core

/** Time since the phone started ([elapsedMs]) and which start it is ([boot]; -1 when Android does not say). */
data class MonotonicClock(val boot: Int, val elapsedMs: Long)

/**
 * A wait that changing the phone's clock cannot shorten: it is measured on the time since boot. After a reboot
 * (another [boot] number, or the time since boot going backwards) the whole wait starts again.
 */
data class MonotonicDeadline(val boot: Int, val untilElapsedMs: Long, val durationMs: Long) {
    fun rebooted(now: MonotonicClock): Boolean = now.boot != boot || now.elapsedMs < untilElapsedMs - durationMs

    fun remainingMs(now: MonotonicClock): Long =
        if (rebooted(now)) durationMs else (untilElapsedMs - now.elapsedMs).coerceIn(0L, durationMs)

    /** The same wait counted again from [now] after a reboot; unchanged otherwise. */
    fun reanchored(now: MonotonicClock): MonotonicDeadline =
        if (rebooted(now)) start(now, durationMs) else this

    fun encode(): String = "$boot:$untilElapsedMs:$durationMs"

    companion object {
        fun start(now: MonotonicClock, durationMs: Long) = MonotonicDeadline(now.boot, now.elapsedMs + durationMs, durationMs)

        fun decode(value: String?): MonotonicDeadline? {
            val parts = value?.split(':') ?: return null
            if (parts.size != 3) return null
            val boot = parts[0].toIntOrNull() ?: return null
            val until = parts[1].toLongOrNull() ?: return null
            val duration = parts[2].toLongOrNull()?.takeIf { it >= 0 } ?: return null
            return MonotonicDeadline(boot, until, duration)
        }
    }
}
