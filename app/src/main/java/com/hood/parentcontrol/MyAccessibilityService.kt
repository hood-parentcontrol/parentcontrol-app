package com.hood.parentcontrol

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Real accessibility service for the child device (v1.3).
 * On WINDOW_STATE_CHANGED it detects the real foreground app, compares
 * it with the blocked list that arrived from the father through the
 * sync server, and when the app is blocked it immediately returns to
 * the home screen, logs the attempt locally, and sends it to the
 * server as an "alert" event. Real usage time is recorded separately
 * by UsageHelper from UsageStatsManager.
 *
 * Honest limit: the block closes the app to the home screen. There is
 * no overlay "blocked" screen, because that needs the
 * SYSTEM_ALERT_WINDOW permission, which this version does not request.
 */
class MyAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        try {
            if (event == null) return
            if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
            val pkg = event.packageName?.toString() ?: return
            if (pkg == packageName) return
            val store = Store(this)
            if (store.role != "child") return
            // Real location, throttled inside the helper (max once / 10 min).
            LocationHelper.sendCurrentLocation(this, store)
            val label = UsageHelper.appLabel(this, pkg)
            val blocked = store.blockedApps.any { a ->
                a.blocked && (a.pkg == pkg || a.name == label || a.name == pkg)
            }
            if (blocked) {
                performGlobalAction(GLOBAL_ACTION_HOME)
                val text = "تم منع فتح التطبيق المحظور: $label"
                store.addLocalAlert(AlertItem("محاولة فتح تطبيق محظور", text,
                    Sync.fmtTime(System.currentTimeMillis()), "حظر", false))
                Thread {
                    Sync.sendEvent(store, "alert", app = label, sender = "", text = text)
                }.start()
            }
        } catch (e: Exception) {
            // Silent: blocking must never crash the child phone.
        }
    }

    override fun onInterrupt() {
        // Nothing to clean up.
    }
}
