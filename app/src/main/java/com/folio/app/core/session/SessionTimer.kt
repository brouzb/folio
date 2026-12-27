/**
 * Countdown timer managing guest session duration using monotonic elapsedRealtime.
 * Emits remaining seconds and invokes expiration callback safely on the Main thread.
 */
package com.folio.app.core.session

import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class SessionTimer(private val scope: CoroutineScope) {

    private var timerJob: Job? = null
    private val _remainingSeconds = MutableStateFlow(0L)
    val remainingSeconds: StateFlow<Long> = _remainingSeconds.asStateFlow()

    fun start(
        durationMinutes: Int,
        onTick: (() -> Unit)? = null,
        onExpire: () -> Unit
    ) {
        timerJob?.cancel()
        val clampedMinutes = durationMinutes.coerceIn(1, 100)
        val totalMillis = clampedMinutes * 60_000L
        val endTimeMs = SystemClock.elapsedRealtime() + totalMillis
        _remainingSeconds.value = clampedMinutes * 60L

        timerJob = scope.launch(Dispatchers.Main.immediate) {
            while (isActive) {
                val remainingMs = endTimeMs - SystemClock.elapsedRealtime()
                if (remainingMs <= 0L) {
                    _remainingSeconds.value = 0L
                    onExpire()
                    break
                }
                val secs = (remainingMs + 999L) / 1000L
                _remainingSeconds.value = secs
                onTick?.invoke()
                val nextDelay = ((remainingMs - 1L) % 1000L) + 1L
                delay(nextDelay.coerceIn(100L, 1000L))
            }
        }
    }

    fun stop() {
        timerJob?.cancel()
        timerJob = null
    }

    companion object {
        fun formatRemainingTime(seconds: Long): String {
            val safeSeconds = seconds.coerceAtLeast(0L)
            val mins = safeSeconds / 60
            val secs = safeSeconds % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}