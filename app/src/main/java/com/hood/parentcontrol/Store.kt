package com.hood.parentcontrol

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local store: SharedPreferences + org.json.
 * v1.3 — REAL DATA ONLY. There is no seeded demo data anywhere in this
 * file: notifications, browse/search/YouTube logs, alerts, safe zones and
 * app-usage lists all start empty and are filled only by real events
 * arriving from the linked child's phone through the sync server
 * (Sync.fetchEvents), or by real events captured on the child itself.
 * The blocked-apps/sites/keywords lists also start empty; the father
 * adds what he wants to block. On first v1.3 launch any lists saved by
 * v1.2 (which shipped with demo apps/sites/keywords) are cleared once.
 */
class Store(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("parent_control", Context.MODE_PRIVATE)

    var role: String? = prefs.getString("role", null)
        private set
    var linkCode: String = prefs.getString("link_code", "483921") ?: "483921"
        private set
    var stealthMode: Boolean = prefs.getBoolean("stealth", true)
        private set
    var uninstallProtection: Boolean = prefs.getBoolean("uninstall_protection", true)
        private set
    var screenLimitHours: Int = prefs.getInt("screen_limit", 3)
        private set
    var serverUrl: String = prefs.getString("server_url", "http://10.0.2.2:8000") ?: "http://10.0.2.2:8000"
        private set
    var lastSync: String = prefs.getString("last_sync", "لم تتم المزامنة بعد") ?: "لم تتم المزامنة بعد"
        private set
    // v1.3: step-by-step permission wizard shown once after child linking.
    var permissionsDone: Boolean = prefs.getBoolean("permissions_done", false)
        private set

    // Real data received from the server (father) or captured on device (child).
    var lastEventId: Int = prefs.getInt("last_event_id", 0)
        private set
    var lastLocationText: String = prefs.getString("last_location_text", "لا يوجد موقع بعد") ?: "لا يوجد موقع بعد"
        private set
    var lastLocationLat: Double = prefs.getFloat("last_lat", 0f).toDouble()
        private set
    var lastLocationLng: Double = prefs.getFloat("last_lng", 0f).toDouble()
        private set
    var screenTimeTodayMinutes: Int = prefs.getInt("screen_time_today", 0)
        private set
    var lastUsageSentAt: Long = prefs.getLong("last_usage_sent_at", 0)
        private set
    var lastLocationSentAt: Long = prefs.getLong("last_location_sent_at", 0)
        private set

    val blockedApps = mutableListOf<BlockedApp>()
    val blockedSites = mutableListOf<BlockedSite>()
    val notifications = mutableListOf<NotifItem>()
    val browseLog = mutableListOf<BrowseItem>()
    val searchLog = mutableListOf<SearchItem>()
    val youtubeLog = mutableListOf<YoutubeItem>()
    val safeZones = mutableListOf<SafeZone>()
    val alerts = mutableListOf<AlertItem>()
    val keywords = mutableListOf<KeywordItem>()
    val usageLog = mutableListOf<AppUsageItem>()

    init {
        loadLists()
        loadRealData()
    }

    private fun loadLists() {
        // v1.3 one-time cleanup: v1.2 saved demo apps/sites/keywords.
        // Clear them once so no demo data survives an upgrade; the father
        // re-adds what he really wants to block.
        if (!prefs.getBoolean("demo_cleared_v13", false)) {
            prefs.edit()
                .remove("apps").remove("sites").remove("keywords")
                .putBoolean("demo_cleared_v13", true)
                .apply()
        }
        val appsJson = prefs.getString("apps", null)
        if (!appsJson.isNullOrEmpty()) {
            val arr = JSONArray(appsJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                blockedApps.add(BlockedApp(o.getString("name"), o.optString("pkg", ""), o.getBoolean("blocked"), 0))
            }
        }
        val sitesJson = prefs.getString("sites", null)
        if (!sitesJson.isNullOrEmpty()) {
            val arr = JSONArray(sitesJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                blockedSites.add(BlockedSite(o.getString("url"), o.getBoolean("blocked")))
            }
        }
        val kwJson = prefs.getString("keywords", null)
        if (!kwJson.isNullOrEmpty()) {
            val arr = JSONArray(kwJson)
            for (i in 0 until arr.length()) keywords.add(KeywordItem(arr.getString(i)))
        }
        // No default apps, sites or keywords: empty until the father adds them.
    }

    private fun loadRealData() {
        val readNotif = prefs.getStringSet("read_notif", emptySet()) ?: emptySet()
        val notifJson = prefs.getString("real_notif", null)
        if (!notifJson.isNullOrEmpty()) {
            val arr = JSONArray(notifJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optInt("id", 0)
                notifications.add(
                    NotifItem(id, o.optString("app"), o.optString("sender"), o.optString("text"),
                        o.optString("time"), readNotif.contains(id.toString()))
                )
            }
        }
        val usageJson = prefs.getString("real_usage", null)
        if (!usageJson.isNullOrEmpty()) {
            val arr = JSONArray(usageJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                usageLog.add(AppUsageItem(o.optString("app"), o.optString("pkg"), o.optInt("minutes"), o.optString("time")))
            }
        }
        val alertsJson = prefs.getString("real_alerts", null)
        if (!alertsJson.isNullOrEmpty()) {
            val arr = JSONArray(alertsJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                alerts.add(AlertItem(o.optString("title"), o.optString("detail"), o.optString("time"),
                    o.optString("type"), o.optBoolean("read", false)))
            }
        }
        // browseLog / searchLog / youtubeLog / safeZones stay empty: they are
        // filled only by real events, and no real source for them exists yet.
    }

    /** Persist real event data so the father's history survives restarts. */
    fun saveRealData() {
        val notifArr = JSONArray()
        for (n in notifications.takeLast(200)) {
            notifArr.put(JSONObject().put("id", n.id).put("app", n.app).put("sender", n.sender)
                .put("text", n.text).put("time", n.time))
        }
        val usageArr = JSONArray()
        for (u in usageLog.takeLast(100)) {
            usageArr.put(JSONObject().put("app", u.app).put("pkg", u.pkg)
                .put("minutes", u.minutes).put("time", u.time))
        }
        val alertsArr = JSONArray()
        for (a in alerts.takeLast(100)) {
            alertsArr.put(JSONObject().put("title", a.title).put("detail", a.detail)
                .put("time", a.time).put("type", a.type).put("read", a.read))
        }
        prefs.edit()
            .putString("real_notif", notifArr.toString())
            .putString("real_usage", usageArr.toString())
            .putString("real_alerts", alertsArr.toString())
            .putInt("last_event_id", lastEventId)
            .putString("last_location_text", lastLocationText)
            .putFloat("last_lat", lastLocationLat.toFloat())
            .putFloat("last_lng", lastLocationLng.toFloat())
            .putInt("screen_time_today", screenTimeTodayMinutes)
            .putLong("last_usage_sent_at", lastUsageSentAt)
            .putLong("last_location_sent_at", lastLocationSentAt)
            .apply()
    }

    fun addRealNotification(item: NotifItem) {
        if (notifications.any { it.id == item.id && item.id != 0 }) return
        notifications.add(item)
        if (notifications.size > 200) notifications.removeAt(0)
        saveRealData()
    }

    fun addLocalAlert(item: AlertItem) {
        if (alerts.any { it.title == item.title && it.detail == item.detail && it.time == item.time }) return
        alerts.add(item)
        if (alerts.size > 100) alerts.removeAt(0)
        saveRealData()
    }

    fun addUsage(item: AppUsageItem) {
        // Same app reported again later replaces the older row.
        usageLog.removeAll { it.pkg == item.pkg && it.time == item.time }
        usageLog.add(item)
        if (usageLog.size > 100) usageLog.removeAt(0)
        saveRealData()
    }

    fun setLastLocation(lat: Double, lng: Double, time: String) {
        lastLocationLat = lat
        lastLocationLng = lng
        lastLocationText = "خط العرض $lat، خط الطول $lng • $time"
        saveRealData()
    }

    fun setLastEventId(id: Int) { lastEventId = id; saveRealData() }
    fun setLastUsageSentAt(t: Long) { lastUsageSentAt = t; saveRealData() }
    fun setLastLocationSentAt(t: Long) { lastLocationSentAt = t; saveRealData() }
    fun setScreenTimeToday(minutes: Int) { screenTimeTodayMinutes = minutes; saveRealData() }

    private fun saveLists() {
        val appsArr = JSONArray()
        blockedApps.forEach { a ->
            appsArr.put(JSONObject().put("name", a.name).put("pkg", a.pkg).put("blocked", a.blocked).put("daily", 0))
        }
        val sitesArr = JSONArray()
        blockedSites.forEach { s -> sitesArr.put(JSONObject().put("url", s.url).put("blocked", s.blocked)) }
        val kwArr = JSONArray()
        keywords.forEach { k -> kwArr.put(k.word) }
        prefs.edit()
            .putString("apps", appsArr.toString())
            .putString("sites", sitesArr.toString())
            .putString("keywords", kwArr.toString())
            .apply()
    }

    private fun saveSettings() {
        prefs.edit()
            .putString("role", role)
            .putString("link_code", linkCode)
            .putBoolean("stealth", stealthMode)
            .putBoolean("uninstall_protection", uninstallProtection)
            .putInt("screen_limit", screenLimitHours)
            .putString("server_url", serverUrl)
            .putString("last_sync", lastSync)
            .putBoolean("permissions_done", permissionsDone)
            .apply()
    }

    fun setPermissionsDone() { permissionsDone = true; saveSettings() }
    fun setServerUrl(url: String) {
        if (url.isBlank()) return
        serverUrl = url.trim().trimEnd('/')
        saveSettings()
    }
    fun setLastSync(text: String) { lastSync = text; saveSettings() }

    fun setRoleFather() { role = "father"; saveSettings() }
    fun setRoleChild(code: String) { role = "child"; linkCode = code; permissionsDone = false; saveSettings() }
    fun clearRole() { role = null; saveSettings() }
    fun regenerateCode() {
        linkCode = (100000..999999).random().toString()
        saveSettings()
    }
    fun setStealth(v: Boolean) { stealthMode = v; saveSettings() }
    fun setUninstallProtection(v: Boolean) { uninstallProtection = v; saveSettings() }
    fun setScreenLimit(h: Int) { screenLimitHours = h; saveSettings() }

    /** Father toggles a block: update locally AND send a real command. */
    fun toggleApp(i: Int) {
        val a = blockedApps[i]; blockedApps[i] = a.copy(blocked = !a.blocked); saveLists()
        val action = if (blockedApps[i].blocked) "block" else "unblock"
        val target = if (a.pkg.isNotBlank()) a.pkg else a.name
        Thread { Sync.sendCommand(this, action, target, "app") }.start()
    }

    /** Child applies a command from the server: local only, NEVER re-sends
     *  a command (v1.2 called toggleApp here, which re-sent it: a loop). */
    fun applyBlockApp(target: String, block: Boolean) {
        val idx = blockedApps.indexOfFirst { it.name == target || it.pkg == target }
        if (idx >= 0) {
            val a = blockedApps[idx]
            if (a.blocked != block) { blockedApps[idx] = a.copy(blocked = block); saveLists() }
        } else {
            val looksLikePkg = target.contains(".")
            blockedApps.add(BlockedApp(if (looksLikePkg) target else target, if (looksLikePkg) target else "", block, 0))
            saveLists()
        }
    }

    fun applyBlockSite(url: String, block: Boolean) {
        val idx = blockedSites.indexOfFirst { it.url == url }
        if (idx >= 0) {
            val s = blockedSites[idx]
            if (s.blocked != block) { blockedSites[idx] = s.copy(blocked = block); saveLists() }
        } else {
            blockedSites.add(BlockedSite(url, block))
            saveLists()
        }
    }

    fun addApp(name: String) {
        if (name.isBlank()) return
        val n = name.trim()
        blockedApps.add(BlockedApp(n, "", true, 0)); saveLists()
        Thread { Sync.sendCommand(this, "block", n, "app") }.start()
    }
    fun removeApp(i: Int) {
        val a = blockedApps[i]
        val target = if (a.pkg.isNotBlank()) a.pkg else a.name
        Thread { Sync.sendCommand(this, "unblock", target, "app") }.start()
        blockedApps.removeAt(i); saveLists()
    }

    fun toggleSite(i: Int) {
        val s = blockedSites[i]; blockedSites[i] = s.copy(blocked = !s.blocked); saveLists()
        val action = if (blockedSites[i].blocked) "block" else "unblock"
        Thread { Sync.sendCommand(this, action, s.url, "site") }.start()
    }
    fun addSite(url: String) {
        if (url.isBlank()) return
        val u = url.trim()
        blockedSites.add(BlockedSite(u, true)); saveLists()
        Thread { Sync.sendCommand(this, "block", u, "site") }.start()
    }
    fun removeSite(i: Int) {
        val s = blockedSites[i]
        Thread { Sync.sendCommand(this, "unblock", s.url, "site") }.start()
        blockedSites.removeAt(i); saveLists()
    }

    fun markAllNotificationsRead() {
        for (i in notifications.indices) notifications[i] = notifications[i].copy(read = true)
        prefs.edit().putStringSet("read_notif", notifications.map { it.id.toString() }.toSet()).apply()
        saveRealData()
    }
    fun markAllAlertsRead() {
        for (i in alerts.indices) alerts[i] = alerts[i].copy(read = true)
        saveRealData()
    }
    fun addKeyword(w: String) {
        if (w.isBlank()) return
        keywords.add(KeywordItem(w.trim())); saveLists()
    }
    fun removeKeyword(i: Int) { keywords.removeAt(i); saveLists() }
}
