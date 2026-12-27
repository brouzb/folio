/**
 * Interacts with DevicePolicyManager to enforce immediate device screen locking.
 * Verifies Device Admin status, builds activation intents, and supports one-tap deactivation.
 */
package com.folio.app.core.lock

import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.folio.app.R

class ScreenLocker(context: Context) {

    private val appContext = context.applicationContext

    private val dpm: DevicePolicyManager? =
        appContext.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager

    private val keyguardManager: KeyguardManager? =
        appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager

    val adminComponent: ComponentName = GuestDeviceAdminReceiver.getComponentName(appContext)

    fun isDeviceAdminActive(): Boolean {
        return dpm?.isAdminActive(adminComponent) == true
    }

    fun isDeviceSecure(): Boolean {
        return keyguardManager?.isDeviceSecure == true
    }

    fun createAddDeviceAdminIntent(fromActivity: Boolean = true): Intent {
        val explanation = appContext.getString(R.string.device_admin_desc)
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, explanation)
            if (!fromActivity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun deactivateDeviceAdmin(): Boolean {
        return try {
            if (isDeviceAdminActive()) {
                dpm?.removeActiveAdmin(adminComponent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun lockNow(): Boolean {
        return try {
            if (isDeviceAdminActive()) {
                dpm?.lockNow()
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }
}