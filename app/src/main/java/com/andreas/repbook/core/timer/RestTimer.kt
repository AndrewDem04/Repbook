package com.andreas.repbook.core.timer

import com.andreas.repbook.core.data.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.math.ceil

/**
 * The rest timer between sets.
 *
 * It only stores the moment the rest ends (in DataStore), never a ticking counter. The time
 * left is always "end − now", so it stays correct when the app is in the background or killed.
 */
class RestTimer(
    private val settings: SettingsRepository,
    private val alarm: RestAlarm,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** When the rest ends (epoch ms), or null when the timer is not shown. */
    val endsAt: Flow<Long?> = settings.settings.map { it.restTimerEndsAt }

    suspend fun start(seconds: Int) = setEnd(now() + seconds * 1000L)

    /** Adds time. If the rest is already over, counts from now. */
    suspend fun addSeconds(seconds: Int) {
        val current = endsAt.first() ?: return
        setEnd(maxOf(now(), current) + seconds * 1000L)
    }

    /** Skip or close the timer. */
    suspend fun stop() {
        alarm.cancel()
        settings.setRestTimerEndsAt(null)
    }

    private suspend fun setEnd(endsAt: Long) {
        settings.setRestTimerEndsAt(endsAt)
        alarm.schedule(endsAt)
    }

    companion object {
        /** Whole seconds left, rounded up, never below 0. */
        fun secondsLeft(endsAt: Long, now: Long): Int =
            maxOf(0, ceil((endsAt - now) / 1000.0).toInt())
    }
}
