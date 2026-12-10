package com.wifikey.app.wifi

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.widget.Toast
import androidx.core.content.ContextCompat

object WifiConnector {

    /**
     * Suggests the network to the OS (Android 10+, WifiNetworkSuggestion).
     * The system may auto-join without the user ever seeing a password.
     * On Android 9- we can only offer copy (no programmatic WPA connect).
     */
    @Suppress("DEPRECATION")
    fun connect(context: Context, ssid: String, password: String, security: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            Toast.makeText(context, "Auto-connect needs Android 10+. Copy the password instead.", Toast.LENGTH_LONG).show()
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(context, "Location permission is needed to suggest this network.", Toast.LENGTH_LONG).show()
            return
        }

        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val builder = WifiNetworkSuggestion.Builder().setSsid(ssid)
        // WifiNetworkSuggestion supports Open / WPA2 / WPA3 only (no WEP setter).
        // WEP (and anything else) falls back to WPA2; truly-open networks take the
        // no-passphrase path in the caller when security == "OPEN".
        val caps = security.uppercase()
        when {
            caps.contains("OPEN") -> { /* open network — no passphrase */ }
            caps.contains("WPA3") || caps.contains("SAE") -> builder.setWpa3Passphrase(password)
            else -> builder.setWpa2Passphrase(password)
        }
        val status = wm.addNetworkSuggestions(listOf(builder.build()))
        val msg = when (status) {
            WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS ->
                "Connect request sent — check your WiFi. If asked, approve the network."
            WifiManager.STATUS_NETWORK_SUGGESTIONS_ERROR_ADD_DUPLICATE ->
                "Already suggested. Check your saved networks."
            else -> "Could not request connection."
        }
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
    }
}
