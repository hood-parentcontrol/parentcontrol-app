package com.hood.parentcontrol

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Real notification listener for the child device (v1.3).
 * onNotificationPosted captures the real notification — package, title,
 * text and time — maps the package to واتساب / الرسائل / البريد / يوتيوب,
 * saves it locally, and sends it immediately to the sync server as a
 * "notification" event. It runs entirely in the background: it never
 * opens the app and never turns the screen on, so reading stays silent.
 * A notification whose text contains a dangerous keyword from the
 * father's list is also sent as an "alert" event.
 */
class ChildNotificationService : NotificationListenerService() {

    private fun appLabel(pkg: String): String {
        return when (pkg) {
            "com.whatsapp", "com.whatsapp.w4b" -> "واتساب"
            "com.google.android.apps.messaging", "com.samsung.android.messaging",
            "com.android.mms" -> "الرسائل"
            "com.google.android.gm" -> "البريد"
            "com.google.android.youtube" -> "يوتيوب"
            else -> UsageHelper.appLabel(this, pkg)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        try {
            if (sbn == null) return
            // Never capture our own notifications.
            if (sbn.packageName == packageName) return
            val store = Store(this)
            if (store.role != "child") return
            val extras = sbn.notification.extras
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim() ?: ""
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
                ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
                ?: ""
            if (title.isBlank() && text.isBlank()) return
            val app = appLabel(sbn.packageName)
            val time = Sync.fmtTime(sbn.postTime)
            // Save locally on the child phone too.
            store.addRealNotification(NotifItem(0, app, title, text, time, false))
            Thread {
                Sync.sendEvent(store, "notification", app = app, sender = title, text = text)
                for (kw in store.keywords) {
                    if (kw.word.isNotBlank() && (text.contains(kw.word) || title.contains(kw.word))) {
                        Sync.sendEvent(store, "alert", app = app, sender = title,
                            text = "كلمة خطرة «${kw.word}» في رسالة: $text")
                        break
                    }
                }
            }.start()
        } catch (e: Exception) {
            // Silent: capturing a notification must never crash the phone.
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // Nothing to do: read notifications stay in the log.
    }
}
