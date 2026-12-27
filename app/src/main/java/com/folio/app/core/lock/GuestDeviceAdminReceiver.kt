/**
 * BroadcastReceiver for Android Device Administration policies.
 * Strictly requests and implements only the force-lock policy without any other privileges.
 */
package com.folio.app.core.lock

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context

class GuestDeviceAdminReceiver : DeviceAdminReceiver() {

    companion object {
        fun getComponentName(context: Context): ComponentName {
            return ComponentName(context, GuestDeviceAdminReceiver::class.java)
        }
    }
}
