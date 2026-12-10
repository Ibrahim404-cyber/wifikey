package com.wifikey.app.ui

import android.app.Application
import android.net.wifi.ScanResult
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wifikey.app.data.WifiPassword
import com.wifikey.app.data.WifiRepository
import com.wifikey.app.wifi.WifiScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NetworkUi(
    val ssid: String,
    val bssid: String,
    val capabilities: String,
    val level: Int,
    val frequency: Int,
    val known: WifiPassword? = null,
)

data class UiState(
    val networks: List<NetworkUi> = emptyList(),
    val knownCount: Int = 0,
    val scanning: Boolean = false,
    val wifiOff: Boolean = false,
    val showPatchDialog: Boolean = false,
    val patchCount: Int = 0,
    val revealed: Set<String> = emptySet(),
)

class WifiViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = WifiRepository(app)
    private val scanner = WifiScanner(app)
    private val knownFlow = MutableStateFlow<List<WifiPassword>>(emptyList())
    private var pending: List<WifiPassword>? = null

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            knownFlow.value = repo.loadCache()
            _state.update { it.copy(knownCount = knownFlow.value.size) }
        }
    }

    fun startScanning() {
        if (!scanner.isWifiEnabled) {
            _state.update { it.copy(wifiOff = true, scanning = false, networks = emptyList()) }
            return
        }
        _state.update { it.copy(scanning = true, wifiOff = false) }
        viewModelScope.launch {
            scanner.scanFlow().collect { results ->
                _state.update { state ->
                    state.copy(networks = buildNetworks(results, knownFlow.value), scanning = false)
                }
            }
        }
    }

    fun syncData() {
        viewModelScope.launch {
            val c = repo.check()
            if (c.server.isEmpty()) return@launch
            if (c.isPatch) {
                pending = c.server
                _state.update { it.copy(showPatchDialog = true, patchCount = c.newCount) }
            } else {
                repo.commit(c.server)
                knownFlow.value = c.server
                _state.update { it.copy(knownCount = c.server.size) }
                startScanning()
            }
        }
    }

    fun applyPatch() {
        viewModelScope.launch {
            pending?.let {
                repo.commit(it)
                knownFlow.value = it
                _state.update { s -> s.copy(knownCount = it.size) }
            }
            pending = null
            _state.update { it.copy(showPatchDialog = false) }
            startScanning()
        }
    }

    fun dismissPatch() {
        pending = null
        _state.update { it.copy(showPatchDialog = false) }
    }

    fun reveal(ssid: String) {
        _state.update { it.copy(revealed = it.revealed + ssid) }
    }

    private fun buildNetworks(results: List<ScanResult>, known: List<WifiPassword>): List<NetworkUi> {
        val bySsid = known.associateBy { it.ssid.trim().uppercase() }
        val byBssid = known.filter { it.bssid != null }.associateBy { it.bssid!!.uppercase() }
        return results.map { r ->
            val match = bySsid[r.SSID.trim().uppercase()]
                ?: r.BSSID?.let { byBssid[it.uppercase()] }
            NetworkUi(
                ssid = r.SSID,
                bssid = r.BSSID ?: "02:00:00:00:00:00",
                capabilities = r.capabilities,
                level = r.level,
                frequency = r.frequency,
                known = match,
            )
        }
    }
}
