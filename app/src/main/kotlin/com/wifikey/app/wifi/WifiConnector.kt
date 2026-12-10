package com.wifikey.app.wifi

import android.content.Context
import android.content.Intent
import android.provider.Settings

object WifiConnector {

    /**
     * New connect flow: the password is copied to the clipboard (done in the UI)
     * and this just opens the system Wi-Fi settings, where the user selects the
     * network and pastes the password themselves.
     */
    fun openWifiSettings(context: Context) {
        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
    }
}
