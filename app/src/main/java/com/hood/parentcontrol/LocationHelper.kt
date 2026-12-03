package com.hood.parentcontrol

import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager

/**
 * Real location for the child device (v1.3).
 * Uses LocationManager GPS first, then Network, last-known location only
 * (no continuous tracking service). Sends the real coordinates to the
 * sync server as a "location" event, throttled to at most once every
 * 10 minutes, and only when the location permission was granted.
 * If there is no permission or no known location, nothing is sent and
 * nothing is invented — the father's screen keeps showing "no location yet".
 */
object LocationHelper {
    private const val MIN_INTERVAL_MS = 10 * 60 * 1000L

    fun sendCurrentLocation(context: Context, store: Store) {
        try {
            if (context.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                context.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return
            }
            val now = System.currentTimeMillis()
            if (now - store.lastLocationSentAt < MIN_INTERVAL_MS) return
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val loc = try {
                lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            } catch (e: SecurityException) {
                null
            } ?: return
            store.setLastLocationSentAt(now)
            store.setLastLocation(loc.latitude, loc.longitude, Sync.fmtTime(now))
            Thread {
                Sync.sendEvent(store, "location", app = "الموقع", text = "",
                    lat = loc.latitude, lng = loc.longitude)
            }.start()
        } catch (e: Exception) {
            // Silent: a missing location must never crash the child phone.
        }
    }
}
