/**
 * Core security watchdog enforcing immediate device lockdown on guest exit attempts.
 * Monitors lifecycle stops, screen-off broadcasts, unpinning, DND shield, and grace periods safely.
 */
package com.folio.app.core.session

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.folio.app.core.lock.DndController
import com.folio.app.core.lock.PinningController
import com.folio.app.core.lock.ScreenLocker
import java.util.concurrent.atomic.AtomicBoolean

class SessionGuard(
    private val activity: Activity,
    private val screenLocker: ScreenLocker = ScreenLocker(activity),
    private val pinningController: PinningController = PinningController(),
    private val dndController: DndController = DndController(activity)
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionTerminated = AtomicBoolean(false)

    @Volatile var isSessionActive: Boolean = false
        private set

    @Volatile var isOwnerAuthenticated: Boolean = false
        private set

    @Volatile var isGracePeriodActive: Boolean = false
        private set

    @Volatile private var isActivityStarted: Boolean = false
    @Volatile private var pinningRequested: Boolean = false
    @Volatile private var wasPinnedObserved: Boolean = false
    private var receiverRegistered: Boolean = false

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                handleScreenOff()
            }
        }
    }

    fun startSession() {
        sessionTerminated.set(false)
        isSessionActive = true
        isOwnerAuthenticated = false
        isGracePeriodActive = false
        pinningRequested = false
        wasPinnedObserved = false
        registerScreenOffReceiver()
    }

    fun applyNotificationShield(enabled: Boolean) {
        if (enabled && isSessionActive && !isOwnerAuthenticated) {
            dndController.enableGuestDnd()
        } else {
            dndController.restoreIfApplied()
        }
    }

    fun handleActivityStart() {
        isActivityStarted = true
    }

    fun handleActivityResume() {
        isActivityStarted = true
        if (!isSessionActive || isOwnerAuthenticated) return

        if (!pinningRequested) {
            pinningRequested = true
            pinningController.startPinning(activity)
        }
        checkPinningIntegrity()
    }

    fun handleWindowFocusChanged(hasFocus: Boolean) {
        if (!isSessionActive || isOwnerAuthenticated) return
        if (hasFocus) {
            checkPinningIntegrity()
        }
    }

    fun checkPinningIntegrity() {
        if (!isSessionActive || isOwnerAuthenticated || isGracePeriodActive) return

        val currentlyPinned = pinningController.isPinned(activity)
        if (currentlyPinned) {
            wasPinnedObserved = true
        } else if (wasPinnedObserved) {
            // Guest unpinned the screen while session was active
            triggerLockdown()
        }
    }

    fun setGracePeriod(active: Boolean) {
        isGracePeriodActive = active
        if (!active && isSessionActive && !isOwnerAuthenticated && !isActivityStarted) {
            // Activity moved to background during grace period and auth was cancelled/failed
            triggerLockdown()
        }
    }

    fun handleUserLeaveHint() {
        if (isSessionActive && !isOwnerAuthenticated && !isGracePeriodActive) {
            triggerLockdown()
        }
    }

    fun handleActivityStop() {
        isActivityStarted = false
        if (activity.isChangingConfigurations) return
        if (isSessionActive && !isOwnerAuthenticated && !isGracePeriodActive) {
            triggerLockdown()
        }
    }

    fun handleScreenOff() {
        if (isSessionActive && !isOwnerAuthenticated) {
            triggerLockdown()
        }
    }

    fun handleTimerExpired() {
        if (isSessionActive && !isOwnerAuthenticated) {
            triggerLockdown()
        }
    }

    fun performSafeOwnerExit() {
        if (!sessionTerminated.compareAndSet(false, true)) return
        isOwnerAuthenticated = true
        isSessionActive = false
        isGracePeriodActive = false

        runOnMain {
            unregisterScreenOffReceiver()
            dndController.restoreIfApplied()
            pinningController.stopPinning(activity)
            SessionManager.clearSession(activity)
            activity.finishAndRemoveTask()
        }
    }

    fun triggerLockdown() {
        if (!sessionTerminated.compareAndSet(false, true)) return
        isSessionActive = false
        isGracePeriodActive = false

        runOnMain {
            screenLocker.lockNow()
            unregisterScreenOffReceiver()
            dndController.restoreIfApplied()
            pinningController.stopPinning(activity)
            SessionManager.clearSession(activity)
            activity.finishAndRemoveTask()
        }
    }

    fun cleanupOnDestroy() {
        unregisterScreenOffReceiver()
        if (!activity.isChangingConfigurations) {
            dndController.restoreIfApplied()
            if (!isOwnerAuthenticated && isSessionActive) {
                SessionManager.clearSession(activity)
            }
        }
    }

    private fun registerScreenOffReceiver() {
        if (receiverRegistered) return
        try {
            val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
            ContextCompat.registerReceiver(
                activity,
                screenOffReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistered = true
        } catch (_: Exception) {
            receiverRegistered = false
        }
    }

    private fun unregisterScreenOffReceiver() {
        if (!receiverRegistered) return
        try {
            activity.unregisterReceiver(screenOffReceiver)
        } catch (_: Exception) {
            // Already unregistered
        } finally {
            receiverRegistered = false
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }
}