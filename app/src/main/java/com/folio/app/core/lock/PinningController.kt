/**
 * Controls Android Screen Pinning (lock task mode) lifecycle.
 * Encapsulates safe pinning initiation, unpinning, and lock state verification.
 */
package com.folio.app.core.lock

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

class PinningController {

    fun startPinning(activity: Activity): Boolean {
        return try {
            activity.startLockTask()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun stopPinning(activity: Activity): Boolean {
        return try {
            activity.stopLockTask()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun isPinned(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return false
        return am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
    }

    fun createSecuritySettingsIntent(): Intent {
        return Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
