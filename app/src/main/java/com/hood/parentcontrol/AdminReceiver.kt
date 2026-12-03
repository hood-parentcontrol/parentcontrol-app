package com.hood.parentcontrol

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

/**
 * Device admin receiver for the child device (v1.2).
 * Required for the "مسؤول الجهاز" step of the permission wizard: without a
 * declared receiver, Android has nothing to activate and uninstall
 * protection cannot be granted.
 */
class AdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
    }
}
