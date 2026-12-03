package com.hood.parentcontrol

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Sync with the free ParentControl sync server (Python stdlib, SQLite).
 * HTTP polling every 30 seconds, no external libraries.
 * Default URL is the Android emulator host for a local server:
 *   http://10.0.2.2:8000  (means 127.0.0.1:8000 on the host machine)
 * Change it in Settings to your Render URL or your PC's LAN IP.
 * All network calls run on a background thread; failures are silent
 * and only update the sync status text — they never crash the app.
 *
 * v1.3 — REAL DATA ONLY. The father fetches the real event list
 * (GET /api/events) and displays ONLY events that arrived from the
 * linked child's phone. If no event ever arrived, every screen shows
 * "no data yet" — no demo numbers, no demo messages. The child sends
 * real notification / location / usage / alert events and applies real
 * block commands from the father.
 */
object Sync {
    fun fmtTime(millis: Long): String {
        return try {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(millis))
        } catch (e: Exception) {
            ""
        }
    }

    private fun request(store: Store, method: String, path: String, body: JSONObject? = null): JSONObject? {
        return try {
            val base = store.serverUrl.trimEnd('/')
            val url = URL(base + path)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                if (body != null) {
                    doOutput = true
                    OutputStreamWriter(outputStream, "UTF-8").use { it.write(body.toString()) }
                }
            }
            val code = conn.responseCode
            if (code !in 200..299) return null
            val text = BufferedReader(InputStreamReader(conn.inputStream, "UTF-8")).use { it.readText() }
            JSONObject(text)
        } catch (e: Exception) {
            null
        }
    }

    fun testConnection(store: Store): Boolean {
        return request(store, "GET", "/health")?.optBoolean("ok", false) == true
    }

    fun sendCommand(store: Store, action: String, target: String, kind: String): Boolean {
        val body = JSONObject().put("link_code", store.linkCode)
            .put("action", action).put("target", target).put("kind", kind)
        return request(store, "POST", "/api/commands", body) != null
    }

    fun sendEvent(store: Store, type: String, app: String = "", sender: String = "", text: String = "",
                  lat: Double? = null, lng: Double? = null): Boolean {
        val body = JSONObject().put("link_code", store.linkCode)
            .put("type", type).put("app", app).put("sender", sender).put("text", text)
        if (lat != null) body.put("lat", lat)
        if (lng != null) body.put("lng", lng)
        return request(store, "POST", "/api/events", body) != null
    }

    /**
     * Father only: fetch real events that arrived from the child's phone
     * since the last fetch, and add them to the store. Returns the number
     * of new events, or -1 when the server could not be reached.
     * Nothing is invented here: an empty server means empty screens.
     */
    fun fetchEvents(store: Store): Int {
        val res = request(store, "GET", "/api/events?link_code=${store.linkCode}&since_id=${store.lastEventId}")
            ?: return -1
        val arr: JSONArray = res.optJSONArray("events") ?: return 0
        var maxId = store.lastEventId
        var count = 0
        for (i in 0 until arr.length()) {
            val e = arr.getJSONObject(i)
            val id = e.optInt("id", 0)
            if (id <= store.lastEventId) continue
            if (id > maxId) maxId = id
            count++
            val type = e.optString("type")
            val app = e.optString("app")
            val sender = e.optString("sender")
            val text = e.optString("text")
            val time = fmtTime(e.optLong("created_at", 0) * 1000)
            when (type) {
                "notification" -> {
                    store.addRealNotification(NotifItem(id, app, sender, text, time, false))
                    // Dangerous-keyword alert, checked against the father's list.
                    for (kw in store.keywords) {
                        if (kw.word.isNotBlank() && (text.contains(kw.word) || sender.contains(kw.word))) {
                            store.addLocalAlert(AlertItem("كلمة خطرة",
                                "ظهرت الكلمة «${kw.word}» في رسالة من $sender ($app): $text",
                                time, "ذكي", false))
                            break
                        }
                    }
                }
                "location" -> {
                    if (!e.isNull("lat") && !e.isNull("lng")) {
                        store.setLastLocation(e.optDouble("lat"), e.optDouble("lng"), time)
                    }
                }
                "usage" -> {
                    val mins = text.toIntOrNull() ?: 0
                    if (mins > 0) store.addUsage(AppUsageItem(app, sender, mins, time))
                }
                "alert" -> {
                    store.addLocalAlert(AlertItem(
                        if (app.isNotBlank()) app else "تنبيه", text, time, "تنبيه", false))
                }
                // heartbeat and unknown types: counted, not displayed.
            }
        }
        if (maxId > store.lastEventId) store.setLastEventId(maxId)
        store.saveRealData()
        return count
    }

    /**
     * One poll cycle, called from a background thread every 30s.
     * Returns the number of new real events fetched (father), 0 otherwise.
     */
    fun pollOnce(store: Store, context: Context?): Int {
        try {
            val reg = JSONObject().put("role", store.role ?: "father")
                .put("link_code", store.linkCode).put("device_name", store.role ?: "")
            request(store, "POST", "/api/register", reg)
            if (store.role == "child") {
                // Child: fetch pending commands from father and apply them
                // locally only (no re-send), then acknowledge each one.
                val res = request(store, "GET", "/api/commands?link_code=${store.linkCode}")
                val arr: JSONArray = res?.optJSONArray("commands") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val cmd = arr.getJSONObject(i)
                    applyCommand(store, cmd.optString("action"), cmd.optString("target"), cmd.optString("kind"))
                    request(store, "POST", "/api/commands/${cmd.optInt("id")}/ack", JSONObject())
                }
                // Real location + real app-usage, throttled inside the helpers.
                if (context != null) {
                    LocationHelper.sendCurrentLocation(context, store)
                    UsageHelper.sendUsageSummary(context, store)
                }
                sendEvent(store, "heartbeat", text = "الجهاز متصل")
                store.setLastSync("آخر مزامنة ناجحة")
                return 0
            } else if (store.role == "father") {
                val n = fetchEvents(store)
                if (n < 0) {
                    store.setLastSync("تعذر الاتصال بالخادم — تحقق من العنوان")
                    return 0
                }
                store.setLastSync(
                    if (store.notifications.isEmpty() && store.usageLog.isEmpty() && store.alerts.isEmpty())
                        "متصل — لا توجد بيانات بعد من هاتف الطفل"
                    else
                        "متصل — وصلت $n أحداث جديدة • ${store.notifications.size} رسالة حقيقية"
                )
                return n
            }
            store.setLastSync("آخر مزامنة ناجحة")
            return 0
        } catch (e: Exception) {
            store.setLastSync("تعذر الاتصال بالخادم")
            return 0
        }
    }

    private fun applyCommand(store: Store, action: String, target: String, kind: String) {
        val block = action == "block"
        if (kind == "app") {
            store.applyBlockApp(target, block)
        } else if (kind == "site") {
            store.applyBlockSite(target, block)
        }
    }
}
