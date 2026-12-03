package com.hood.parentcontrol

data class BlockedApp(val name: String, val pkg: String, val blocked: Boolean, val dailyMinutes: Int)
data class BlockedSite(val url: String, val blocked: Boolean)
data class NotifItem(val id: Int, val app: String, val sender: String, val text: String, val time: String, val read: Boolean)
data class BrowseItem(val site: String, val url: String, val time: String, val duration: String, val category: String)
data class SearchItem(val query: String, val engine: String, val time: String, val flagged: Boolean)
data class YoutubeItem(val title: String, val channel: String, val duration: String, val time: String)
data class SafeZone(val name: String, val address: String, val radius: String, val inside: Boolean)
data class AlertItem(val title: String, val detail: String, val time: String, val type: String, val read: Boolean)
data class KeywordItem(val word: String)
/** Real app-usage record from UsageStatsManager (v1.3): no demo data. */
data class AppUsageItem(val app: String, val pkg: String, val minutes: Int, val time: String)
