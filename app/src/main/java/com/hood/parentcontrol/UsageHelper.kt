package com.hood.parentcontrol

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process

/**
 * Real app-usage tracking for the child device (v1.3).
 * Uses UsageStatsManager over the last 24 hours: total screen time and
 * the top used apps with real minutes. Sends one "usage" event per app
 * to the sync server, throttled to at most once every 30 minutes, and
 * only when usage access was granted. No usage is invented: without
 * the permission, nothing is sent and the father's tracking screen
 * stays empty.
 */
object UsageHelper {
    private const val MIN_INTERVAL_MS = 30 * 60 * 1000L

    fun isUsageAccessGranted(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) ==
                AppOpsManager.MODE_ALLOWED
        } catch (e: Exception) {
            false
        }
    }

    fun appLabel(context: Context, pkg: String): String {
        return try {
            val pm = context.packageManager
            pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString()
        } catch (e: Exception) {
            pkg
        }
    }

    fun sendUsageSummary(context: Context, store: Store) {
        try {
            if (!isUsageAccessGranted(context)) return
            val now = System.currentTimeMillis()
            if (now - store.lastUsageSentAt < MIN_INTERVAL_MS) return
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val end = now
            val start = end - 24 * 60 * 60 * 1000L
            val stats = try {
                usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
            } catch (e: Exception) {
                null
            } ?: return
            var totalMinutes = 0
            val top = stats
                .filter { it.totalTimeInForeground > 0 }
                .sortedByDescending { it.totalTimeInForeground }
                .take(8)
            for (s in top) {
                val mins = (s.totalTimeInForeground / 60000).toInt()
                if (mins <= 0) continue
                totalMinutes += mins
                val label = appLabel(context, s.packageName)
                val time = Sync.fmtTime(now)
                store.addUsage(AppUsageItem(label, s.packageName, mins, time))
                Thread {
                    Sync.sendEvent(store, "usage", app = label, sender = s.packageName, text = mins.toString())
                }.start()
            }
            store.setScreenTimeToday(totalMinutes)
            store.setLastUsageSentAt(now)
        } catch (e: Exception) {
            // Silent: usage tracking must never crash the child phone.
        }
    }
}
