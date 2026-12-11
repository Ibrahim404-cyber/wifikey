package com.wifikey.app.ui

import android.app.Application
import android.net.wifi.ScanResult
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wifikey.app.BuildConfig
import com.wifikey.app.data.AuthRepository
import com.wifikey.app.data.AuthResult
import com.wifikey.app.data.CreditRepository
import com.wifikey.app.data.Order
import com.wifikey.app.data.Pkg
import com.wifikey.app.data.Profile
import com.wifikey.app.data.UpdateRepository
import com.wifikey.app.data.WifiPassword
import com.wifikey.app.data.WifiRepository
import com.wifikey.app.data.WifiRequest
import com.wifikey.app.update.UpdateManager
import com.wifikey.app.wifi.WifiScanner
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab {
    SCANNER,
    VAULT,
    SHARED,
    STORE,
    SETTINGS,
}

enum class NetworkFilter {
    ALL,
    SAVED,
    UNLOCKED,
    BAND_5G,
    OPEN,
}

data class ParsedWifiCredential(
    val ssid: String,
    val bssid: String = "",
    val password: String,
    val security: String = "WPA2",
)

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
    val knownList: List<WifiPassword> = emptyList(),
    val knownCount: Int = 0,
    val scanning: Boolean = false,
    val wifiOff: Boolean = false,
    val showPatchDialog: Boolean = false,
    val patchCount: Int = 0,
    val selected: NetworkUi? = null,
    val unlocked: Set<String> = emptySet(),
    val noBalance: Boolean = false,
    val activeTab: MainTab = MainTab.SCANNER,
    val filter: NetworkFilter = NetworkFilter.ALL,
    val ocrOpen: Boolean = false,
    val hideAppOpen: Boolean = false,
    val hiddenSsids: Set<String> = emptySet(),
    val hiddenApps: Set<String> = emptySet(),
    val stealthMode: Boolean = false,
)

sealed interface AuthState {
    data object Loading : AuthState
    data object Guest : AuthState
    data class Authed(val phone: String) : AuthState
}

data class AuthUi(
    val state: AuthState = AuthState.Loading,
    val busy: Boolean = false,
    val error: String? = null,
)

data class CreditUi(
    val profile: Profile? = null,
    val packages: List<Pkg> = emptyList(),
    val nagad: String = "",
    val menuOpen: Boolean = false,
    val depositOpen: Boolean = false,
    val busy: Boolean = false,
    val claimMsg: String? = null,
    val buyMsg: String? = null,
    val pendingOpen: Boolean = false,
    val orders: List<Order> = emptyList(),
    val wifiRequests: List<WifiRequest> = emptyList(),
    val wifiMsg: String? = null,
    val reportOpen: Boolean = false,
    val reportSsid: String = "",
    val reportMsg: String? = null,
)

data class UpdateUi(
    val required: Boolean = false,
    val versionName: String = "",
    val progress: Float? = null,
    val done: Boolean = false,
    val error: String? = null,
)

class WifiViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = WifiRepository(app)
    private val authRepo = AuthRepository(app)
    private val creditRepo = CreditRepository(app, authRepo)
    private val scanner = WifiScanner(app)
    private val knownFlow = MutableStateFlow<List<WifiPassword>>(emptyList())
    private var pending: List<WifiPassword>? = null
    private var lastScanResults: List<ScanResult> = emptyList()

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _auth = MutableStateFlow(AuthUi())
    val auth: StateFlow<AuthUi> = _auth.asStateFlow()

    private val _credit = MutableStateFlow(CreditUi())
    val credit: StateFlow<CreditUi> = _credit.asStateFlow()

    private val updateRepo = UpdateRepository()
    private val _update = MutableStateFlow(UpdateUi())
    val update: StateFlow<UpdateUi> = _update.asStateFlow()
    private var pendingApkUrl: String = ""
    private var pendingFile: File? = null

    init {
        viewModelScope.launch {
            val cachedKnown = repo.loadCache()
            knownFlow.value = cachedKnown
            val unlocked = creditRepo.unlockedSsids()
            val hiddenSsids = creditRepo.hiddenSsids()
            val hiddenApps = creditRepo.hiddenApps()
            val stealth = creditRepo.stealthMode()
            _state.update {
                it.copy(
                    knownList = cachedKnown,
                    knownCount = cachedKnown.size,
                    unlocked = unlocked,
                    hiddenSsids = hiddenSsids,
                    hiddenApps = hiddenApps,
                    stealthMode = stealth,
                )
            }
            val s = authRepo.currentSession()
            _auth.value = _auth.value.copy(
                state = if (s != null) AuthState.Authed(s.phone) else AuthState.Guest
            )
            if (s != null) setupAfterAuth(s.phone)
        }
    }

    /* ------------------------------ navigation & filters ------------------------------ */

    fun selectTab(tab: MainTab) {
        _state.update { it.copy(activeTab = tab) }
        when (tab) {
            MainTab.STORE -> loadStoreData()
            MainTab.SHARED -> loadRequestsAndOrders()
            else -> {}
        }
    }

    fun selectFilter(filter: NetworkFilter) {
        _state.update { it.copy(filter = filter) }
    }

    fun openOcr() = _state.update { it.copy(ocrOpen = true) }
    fun closeOcr() = _state.update { it.copy(ocrOpen = false) }

    fun openHideApps() = _state.update { it.copy(hideAppOpen = true) }
    fun closeHideApps() = _state.update { it.copy(hideAppOpen = false) }

    fun toggleHiddenSsid(ssid: String) {
        viewModelScope.launch {
            val updated = creditRepo.toggleHiddenSsid(ssid)
            _state.update { it.copy(hiddenSsids = updated) }
        }
    }

    fun clearHiddenSsids() {
        viewModelScope.launch {
            val updated = creditRepo.clearHiddenSsids()
            _state.update { it.copy(hiddenSsids = updated) }
        }
    }

    fun toggleHiddenApp(pkgName: String) {
        viewModelScope.launch {
            val updated = creditRepo.toggleHiddenApp(pkgName)
            _state.update { it.copy(hiddenApps = updated) }
        }
    }

    fun setStealthMode(enabled: Boolean) {
        viewModelScope.launch {
            creditRepo.setStealthMode(enabled)
            _state.update { it.copy(stealthMode = enabled) }
        }
    }

    /* ------------------------------ auth ------------------------------ */

    fun login(digits: String, password: String) = authAction { authRepo.signIn(digits, password) }
    fun signup(digits: String, password: String) = authAction { authRepo.signUp(digits, password) }

    private fun authAction(block: suspend () -> AuthResult) {
        viewModelScope.launch {
            _auth.update { it.copy(busy = true, error = null) }
            val r = block()
            if (r.success) {
                _auth.value = AuthUi(AuthState.Authed(r.phone))
                setupAfterAuth(r.phone)
            } else {
                _auth.update { it.copy(busy = false, error = r.message) }
            }
        }
    }

    private fun setupAfterAuth(phone: String) {
        viewModelScope.launch {
            val cached = creditRepo.cachedProfile()
            _credit.update { it.copy(profile = cached) }
            creditRepo.setPhone(phone)
            val fresh = creditRepo.refreshProfile()
            _credit.update { it.copy(profile = fresh ?: cached) }
            loadStoreData()
            loadRequestsAndOrders()
        }
    }

    private fun loadStoreData() {
        viewModelScope.launch {
            val pkgs = creditRepo.packages()
            val nagad = creditRepo.nagadNumber()
            val ords = creditRepo.orders()
            _credit.update { it.copy(packages = pkgs, nagad = nagad, orders = ords) }
        }
    }

    fun loadRequestsAndOrders() {
        viewModelScope.launch {
            val ords = creditRepo.orders()
            val reqs = creditRepo.wifiRequests()
            val fresh = creditRepo.refreshProfile()
            _credit.update {
                it.copy(
                    orders = ords,
                    wifiRequests = reqs,
                    profile = fresh ?: it.profile,
                )
            }
        }
    }

    fun clearAuthError() = _auth.update { it.copy(error = null) }

    fun logout() {
        viewModelScope.launch {
            authRepo.signOut()
            _auth.value = AuthUi(AuthState.Guest)
            _state.value = UiState()
            _credit.value = CreditUi()
        }
    }

    /* ------------------------------ app update (forced) ------------------------------ */

    fun checkUpdate() {
        viewModelScope.launch {
            val u = updateRepo.check()
            if (u != null && u.versionCode > BuildConfig.VERSION_CODE) {
                pendingApkUrl = u.apkUrl
                _update.value = UpdateUi(required = true, versionName = u.versionName)
            }
        }
    }

    fun downloadUpdate() {
        viewModelScope.launch {
            if (pendingApkUrl.isBlank()) {
                _update.update { it.copy(error = "No download link") }
                return@launch
            }
            _update.update { it.copy(progress = 0f, error = null, done = false) }
            try {
                val f = UpdateManager.download(getApplication(), pendingApkUrl) { p ->
                    _update.update { it.copy(progress = p) }
                }
                pendingFile = f
                _update.update { it.copy(progress = 1f, done = true) }
            } catch (e: Exception) {
                _update.update { it.copy(progress = null, error = e.message ?: "Download failed") }
            }
        }
    }

    fun installUpdate() {
        val f = pendingFile ?: return
        UpdateManager.install(getApplication(), f)
    }

    /* ------------------------------ scanning ------------------------------ */

    fun startScanning() {
        if (!scanner.isWifiEnabled) {
            _state.update { it.copy(wifiOff = true, scanning = false, networks = emptyList()) }
            return
        }
        _state.update { it.copy(scanning = true, wifiOff = false) }
        viewModelScope.launch {
            scanner.scanFlow().collect { results ->
                lastScanResults = results
                _state.update { st ->
                    st.copy(networks = buildNetworks(results, knownFlow.value), scanning = false)
                }
            }
        }
    }

    fun rescan() {
        if (!scanner.isWifiEnabled) {
            _state.update { it.copy(wifiOff = true) }
            return
        }
        _state.update { it.copy(scanning = true, wifiOff = false) }
        scanner.triggerScan()
    }

    /* ------------------------------ sync / patch ------------------------------ */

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
                _state.update {
                    it.copy(
                        knownList = c.server,
                        knownCount = c.server.size,
                        networks = buildNetworks(lastScanResults, c.server),
                    )
                }
            }
        }
    }

    fun applyPatch() {
        viewModelScope.launch {
            pending?.let {
                repo.commit(it)
                knownFlow.value = it
                _state.update { s ->
                    s.copy(
                        knownList = it,
                        knownCount = it.size,
                        networks = buildNetworks(lastScanResults, it),
                    )
                }
            }
            pending = null
            _state.update { it.copy(showPatchDialog = false) }
            rescan()
        }
    }

    fun dismissPatch() {
        pending = null
        _state.update { it.copy(showPatchDialog = false) }
    }

    /* ------------------------------ menu / credits ------------------------------ */

    fun openMenu() = _credit.update { it.copy(menuOpen = true, claimMsg = null) }
    fun closeMenu() = _credit.update { it.copy(menuOpen = false) }

    fun openDeposit() {
        viewModelScope.launch {
            _credit.update { it.copy(menuOpen = false, depositOpen = true, buyMsg = null) }
            val pkgs = creditRepo.packages()
            val nagad = creditRepo.nagadNumber()
            _credit.update { it.copy(packages = pkgs, nagad = nagad) }
        }
    }

    fun closeDeposit() = _credit.update { it.copy(depositOpen = false) }

    fun claimDaily() {
        viewModelScope.launch {
            _credit.update { it.copy(busy = true, claimMsg = null) }
            val r = creditRepo.claimDaily()
            val fresh = creditRepo.refreshProfile()
            _credit.update { it.copy(busy = false, claimMsg = r.message, profile = fresh ?: it.profile) }
        }
    }

    fun buyPackage(id: String, reference: String, amount: Double) {
        viewModelScope.launch {
            _credit.update { it.copy(busy = true, buyMsg = null) }
            val r = creditRepo.buy(id, reference, amount)
            if (r.success) {
                val ords = creditRepo.orders()
                _credit.update {
                    it.copy(busy = false, buyMsg = r.message, depositOpen = false, pendingOpen = true, orders = ords)
                }
            } else {
                _credit.update { it.copy(busy = false, buyMsg = r.message) }
            }
        }
    }

    fun openPending() {
        viewModelScope.launch {
            _credit.update { it.copy(menuOpen = false, pendingOpen = true) }
            val ords = creditRepo.orders()
            val reqs = creditRepo.wifiRequests()
            _credit.update { it.copy(orders = ords, wifiRequests = reqs) }
        }
    }

    fun closePending() = _credit.update { it.copy(pendingOpen = false) }

    /* ------------------------------ wifi detail / unlock / report ------------------------------ */

    fun openNetwork(network: NetworkUi) = _state.update { it.copy(selected = network) }

    fun openSavedPassword(wp: WifiPassword) {
        val liveMatch = _state.value.networks.firstOrNull {
            it.ssid.equals(wp.ssid, ignoreCase = true) ||
                (!wp.bssid.isNullOrBlank() && it.bssid.equals(wp.bssid, ignoreCase = true))
        }
        val net = liveMatch ?: NetworkUi(
            ssid = wp.ssid,
            bssid = wp.bssid ?: "Vault Cloud Entry",
            capabilities = wp.security,
            level = -52,
            frequency = 5180,
            known = wp,
        )
        _state.update { it.copy(selected = net) }
    }

    fun closeNetwork() = _state.update { it.copy(selected = null) }

    fun unlock(ssid: String) {
        if (ssid in _state.value.unlocked) return
        viewModelScope.launch {
            val r = creditRepo.spendUnlock()
            if (r.success) {
                creditRepo.markUnlocked(ssid)
                _state.update { it.copy(unlocked = it.unlocked + ssid) }
                val fresh = creditRepo.refreshProfile()
                _credit.update { it.copy(profile = fresh ?: it.profile) }
            } else {
                _state.update { it.copy(noBalance = true) }
                _credit.update { it.copy(menuOpen = true) }
            }
        }
    }

    fun dismissNoBalance() = _state.update { it.copy(noBalance = false) }

    fun submitWifi(ssid: String, bssid: String, password: String, security: String) {
        viewModelScope.launch {
            _credit.update { it.copy(busy = true, wifiMsg = null) }
            val r = creditRepo.submitWifi(ssid, bssid, password, security)
            if (r.success) {
                val reqs = creditRepo.wifiRequests()
                _credit.update {
                    it.copy(busy = false, wifiMsg = r.message, wifiRequests = reqs, pendingOpen = true)
                }
                _state.update { it.copy(selected = null, ocrOpen = false) }
            } else {
                _credit.update { it.copy(busy = false, wifiMsg = r.message) }
            }
        }
    }

    fun clearWifiMsg() = _credit.update { it.copy(wifiMsg = null) }

    fun openReport(ssid: String) = _credit.update { it.copy(reportOpen = true, reportSsid = ssid, reportMsg = null) }
    fun closeReport() = _credit.update { it.copy(reportOpen = false) }

    fun submitReport(reason: String) {
        viewModelScope.launch {
            _credit.update { it.copy(busy = true) }
            val r = creditRepo.submitReport(_credit.value.reportSsid, reason)
            _credit.update { it.copy(busy = false, reportMsg = r.message, reportOpen = false) }
        }
    }

    /**
     * Parses OCR router sticker text, WIFI:S:...;T:WPA;P:...;; QR strings, or CSV/colon lines.
     */
    fun parseOcrCredentials(rawText: String): List<ParsedWifiCredential> {
        val text = rawText.trim()
        if (text.isEmpty()) return emptyList()
        val results = mutableListOf<ParsedWifiCredential>()

        // 1) Standard ZXing WIFI:S:MySSID;T:WPA;P:MyPass;B:AA:BB...;;
        val qrRegex = Regex("""WIFI:(?:[^;]*;)*?S:([^;]+);(?:[^;]*;)*?P:([^;]*);""", RegexOption.IGNORE_CASE)
        qrRegex.findAll(text).forEach { m ->
            val ssid = m.groupValues[1].trim()
            val pass = m.groupValues[2].trim()
            val secMatch = Regex("""T:([^;]+);""", RegexOption.IGNORE_CASE).find(m.value)
            val bssidMatch = Regex("""B:([0-9A-Fa-f:]{17});""").find(m.value)
            if (ssid.isNotEmpty() && pass.isNotEmpty()) {
                results.add(
                    ParsedWifiCredential(
                        ssid = ssid,
                        bssid = bssidMatch?.groupValues?.get(1).orEmpty(),
                        password = pass,
                        security = secMatch?.groupValues?.get(1)?.uppercase() ?: "WPA2",
                    )
                )
            }
        }
        if (results.isNotEmpty()) return results

        // 2) Router label key-value lines (SSID / Network Name + Password / Key / WPA Key)
        val ssidLabel = Regex("""(?:SSID|Network\s*Name|Wi-?Fi\s*Name)\s*[:=-]\s*([^\r\n]+)""", RegexOption.IGNORE_CASE).find(text)
        val passLabel = Regex("""(?:Password|Passphrase|WPA2?\s*Key|Wireless\s*Key|Security\s*Key|Key)\s*[:=-]\s*([^\r\n]+)""", RegexOption.IGNORE_CASE).find(text)
        val macLabel = Regex("""([0-9A-Fa-f]{2}(?::[0-9A-Fa-f]{2}){5})""").find(text)
        if (ssidLabel != null && passLabel != null) {
            results.add(
                ParsedWifiCredential(
                    ssid = ssidLabel.groupValues[1].trim(),
                    bssid = macLabel?.groupValues?.get(1).orEmpty(),
                    password = passLabel.groupValues[1].trim(),
                    security = "WPA2",
                )
            )
            return results
        }

        // 3) Line-by-line CSV or SSID:Password format
        text.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
            val parts = if (',' in line) line.split(',').map { it.trim() }
            else if ('|' in line) line.split('|').map { it.trim() }
            else if (':' in line && !line.matches(Regex(""".*[0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){5}.*"""))) {
                line.split(':', limit = 2).map { it.trim() }
            } else emptyList()

            when {
                parts.size >= 3 && parts[1].matches(Regex("""[0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){5}""")) -> {
                    results.add(
                        ParsedWifiCredential(
                            ssid = parts[0],
                            bssid = parts[1],
                            password = parts[2],
                            security = parts.getOrNull(3)?.ifBlank { "WPA2" } ?: "WPA2",
                        )
                    )
                }
                parts.size >= 2 && parts[0].isNotBlank() && parts[1].isNotBlank() -> {
                    results.add(
                        ParsedWifiCredential(
                            ssid = parts[0],
                            password = parts[1],
                            security = parts.getOrNull(2)?.ifBlank { "WPA2" } ?: "WPA2",
                        )
                    )
                }
            }
        }
        return results
    }

    private fun buildNetworks(results: List<ScanResult>, known: List<WifiPassword>): List<NetworkUi> {
        val bySsid = known.associateBy { it.ssid.trim().uppercase() }
        val byBssid = known.filter { !it.bssid.isNullOrBlank() }.associateBy { it.bssid!!.uppercase() }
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
