package com.wifikey.app.wifi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive

class WifiScanner(private val context: Context) {

    @Suppress("DEPRECATION")
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    val isWifiEnabled: Boolean
        get() = wifiManager.isWifiEnabled

    /** Request an immediate scan (used by pull-to-refresh). */
    @Suppress("DEPRECATION")
    fun triggerScan() {
        if (wifiManager.isWifiEnabled) wifiManager.startScan()
    }

    /**
     * Emits the clean, deduplicated list whenever a scan completes, plus the
     * cached result immediately. Re-scans every [intervalMs] while collected
     * (auto-refresh) — receiver keeps feeding each completed scan back.
     */
    @Suppress("DEPRECATION")
    fun scanFlow(intervalMs: Long = 10_000L): Flow<List<ScanResult>> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val updated = intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false)
                if (updated || intent.action == WifiManager.SCAN_RESULTS_AVAILABLE_ACTION) {
                    trySend(cleanResults())
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
        }
        context.registerReceiver(receiver, filter)
        trySend(cleanResults())
        wifiManager.startScan()
        while (isActive) {
            delay(intervalMs)
            if (wifiManager.isWifiEnabled) wifiManager.startScan()
        }
        awaitClose { context.unregisterReceiver(receiver) }
    }

    @Suppress("DEPRECATION")
    private fun cleanResults(): List<ScanResult> {
        val all = wifiManager.scanResults ?: return emptyList()
        return all
            .filter { !it.SSID.isNullOrBlank() && it.SSID != "<unknown ssid>" }
            .sortedByDescending { it.level }
            .distinctBy { it.SSID.uppercase() }
    }
}
