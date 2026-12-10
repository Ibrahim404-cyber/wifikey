package com.wifikey.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WifiPassword(
    val id: String = "",
    val ssid: String = "",
    val bssid: String? = null,
    val password: String = "",
    val security: String = "WPA2",
    val note: String? = null,
    val active: Boolean = true,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
)
