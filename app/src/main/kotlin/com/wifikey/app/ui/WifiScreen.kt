@file:OptIn(ExperimentalMaterial3Api::class)

package com.wifikey.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wifikey.app.data.Pkg
import com.wifikey.app.data.WifiPassword
import com.wifikey.app.util.AppDiscovery
import com.wifikey.app.wifi.WifiConnector
import kotlinx.coroutines.delay

@Composable
fun WifiApp(vm: WifiViewModel = viewModel()) {
    WifiKeyTheme {
        val auth by vm.auth.collectAsStateWithLifecycle()
        when (val s = auth.state) {
            AuthState.Loading -> SplashScreen()
            AuthState.Guest -> LoginScreen(vm = vm, auth = auth)
            is AuthState.Authed -> AuthedGate(vm = vm, phone = s.phone)
        }
    }
}

/* ============================== splash ============================== */

@Composable
private fun SplashScreen() {
    val transition = rememberInfiniteTransition(label = "splashGlow")
    val glow by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "splashGlowAlpha",
    )
    WkAmbientBackground {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(WkDimens.RadiusXl))
                    .background(
                        Brush.linearGradient(listOf(WkColors.CyanContainer, WkColors.EmeraldContainer))
                    )
                    .padding(1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(WkDimens.RadiusXl))
                        .background(WkColors.BgDeepNavy),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Wifi,
                        null,
                        tint = WkColors.CyanPrimary.copy(alpha = 0.35f + glow * 0.65f),
                        modifier = Modifier.size(38.dp),
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "WiFi Key",
                style = MaterialTheme.typography.headlineMedium,
                color = WkColors.TextPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Unlock the spectrum",
                style = MaterialTheme.typography.bodyMedium,
                color = WkColors.TextSecondary,
            )
            Spacer(Modifier.height(24.dp))
            CircularProgressIndicator(
                strokeWidth = 2.4.dp,
                color = WkColors.CyanPrimary,
                trackColor = WkColors.BorderSubtle,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/* ============================== auth ============================== */

@Composable
private fun LoginScreen(vm: WifiViewModel, auth: AuthUi) {
    var mode by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    val valid = phone.length == 11 && pass.isNotEmpty()

    WkAmbientBackground {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WkBrandEmblem(size = 72.dp, iconSize = 36.dp)
            Spacer(Modifier.height(18.dp))
            Text("WiFi Key", style = MaterialTheme.typography.headlineLarge, color = WkColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(
                "Find Wi-Fi & unlock saved networks",
                style = MaterialTheme.typography.bodyMedium,
                color = WkColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))

            WkGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
                Text(
                    if (mode) "Create account" else "Welcome back",
                    style = MaterialTheme.typography.titleLarge,
                    color = WkColors.TextPrimary,
                )
                Spacer(Modifier.height(18.dp))
                WkTextField(
                    value = phone,
                    onValueChange = { phone = it.filter(Char::isDigit).take(11) },
                    label = "Phone number",
                    prefixText = "+88 ",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    leadingIcon = {
                        Text("🇧🇩", fontSize = 16.sp)
                    },
                )
                Spacer(Modifier.height(12.dp))
                WkTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = "Password",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = if (showPass) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                    leadingIcon = {
                        Icon(Icons.Filled.Key, null, tint = WkColors.TextMuted, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                if (showPass) "Hide password" else "Show password",
                                tint = WkColors.TextSecondary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    },
                )
                AnimatedVisibility(visible = auth.error != null) {
                    Spacer(Modifier.height(10.dp))
                    WkStatusPill(
                        text = auth.error ?: "",
                        color = WkColors.ErrorCoral,
                        containerColor = WkColors.ErrorContainer,
                    )
                }
                Spacer(Modifier.height(20.dp))
                WkPrimaryButton(
                    text = "Continue",
                    onClick = { if (mode) vm.signup(phone, pass) else vm.login(phone, pass) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = valid && !auth.busy,
                    busy = auth.busy,
                )
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = { mode = !mode; vm.clearAuthError() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (mode) "Already have an account? Sign in" else "New here? Create an account",
                        fontSize = 13.sp,
                        color = WkColors.CyanBright,
                    )
                }
            }
        }
    }
}

/* ============================== authed gate ============================== */

@Composable
private fun AuthedGate(vm: WifiViewModel, phone: String) {
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    val update by vm.update.collectAsStateWithLifecycle()

    var granted by remember { mutableStateOf(hasLocationPermission(context)) }
    var locationOn by remember { mutableStateOf(isLocationEnabled(context)) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasLocationPermission(context)
        if (granted) {
            locationOn = isLocationEnabled(context)
            vm.syncData()
            vm.startScanning()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.checkUpdate()
                vm.flushOffline()
                val g = hasLocationPermission(context)
                val l = isLocationEnabled(context)
                val newlyReady = (g && l) && !(granted && locationOn)
                granted = g
                locationOn = l
                if (g && l) {
                    vm.syncData()
                    if (newlyReady) vm.startScanning()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(Unit) {
        vm.checkUpdate()
        if (hasLocationPermission(context) && isLocationEnabled(context)) {
            vm.syncData()
            vm.startScanning()
        }
    }

    if (update.required) {
        UpdateScreen(vm = vm, update = update)
        return
    }

    when {
        !granted -> PermissionScreen(onGrant = {
            permLauncher.launch(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                } else {
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                }
            )
        })
        !locationOn -> LocationOffScreen(onEnable = {
            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        })
        else -> MainScreen(vm = vm, state = state, phone = phone)
    }

    if (state.showPatchDialog) {
        PatchDialog(count = state.patchCount, onUpdate = { vm.applyPatch() }, onLater = { vm.dismissPatch() })
    }
    if (state.hideAppOpen) {
        HideAppsDialog(vm = vm, onClose = { vm.closeHideApps() })
    }
}

/* ============================== permissions ============================== */

@Composable
private fun PermissionScreen(onGrant: () -> Unit) {
    WkAmbientBackground {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WkBrandEmblem(size = 72.dp, iconSize = 36.dp)
            Spacer(Modifier.height(20.dp))
            Text("Find Wi-Fi around you", style = MaterialTheme.typography.headlineSmall, color = WkColors.TextPrimary)
            Spacer(Modifier.height(8.dp))
            Text(
                "WiFi Key needs location access to scan and show nearby network names.",
                style = MaterialTheme.typography.bodyMedium,
                color = WkColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            WkPrimaryButton(
                text = "Allow location & scan",
                onClick = onGrant,
                icon = Icons.Filled.LocationOn,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LocationOffScreen(onEnable: () -> Unit) {
    WkAmbientBackground {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Filled.LocationOff, null, modifier = Modifier.size(72.dp), tint = WkColors.ErrorCoral)
            Spacer(Modifier.height(20.dp))
            Text("Location services are off", style = MaterialTheme.typography.headlineSmall, color = WkColors.TextPrimary)
            Spacer(Modifier.height(8.dp))
            Text(
                "Turn on Location to scan Wi-Fi networks near you.",
                style = MaterialTheme.typography.bodyMedium,
                color = WkColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            WkPrimaryButton(
                text = "Turn on Location",
                onClick = onEnable,
                icon = Icons.Filled.LocationOn,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun WifiOffScreen(onRescan: () -> Unit) {
    WkAmbientBackground {
        Column(
            modifier = Modifier.align(Alignment.Center).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Filled.WifiOff, null, modifier = Modifier.size(72.dp), tint = WkColors.TextMuted)
            Spacer(Modifier.height(20.dp))
            Text("Wi-Fi is off", style = MaterialTheme.typography.titleLarge, color = WkColors.TextPrimary)
            Spacer(Modifier.height(8.dp))
            Text(
                "Enable Wi-Fi to scan nearby networks.",
                style = MaterialTheme.typography.bodyMedium,
                color = WkColors.TextSecondary,
            )
            Spacer(Modifier.height(20.dp))
            WkSecondaryButton(text = "Try again", onClick = onRescan, icon = Icons.Filled.Refresh)
        }
    }
}

/* ============================== main scaffold ============================== */

@Composable
private fun MainScreen(vm: WifiViewModel, state: UiState, phone: String) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val credit by vm.credit.collectAsStateWithLifecycle()

    val visibleNetworks = remember(state.networks, state.filter, state.hiddenSsids, query) {
        state.networks
            .filter { it.ssid !in state.hiddenSsids }
            .filter { net ->
                when (state.filter) {
                    NetworkFilter.ALL -> true
                    NetworkFilter.SAVED -> net.known != null
                    NetworkFilter.UNLOCKED -> net.ssid in state.unlocked
                    NetworkFilter.BAND_5G -> net.frequency >= 5000
                    NetworkFilter.OPEN -> shortSecurity(net.capabilities) == "OPEN"
                }
            }
            .filter { it.ssid.contains(query, ignoreCase = true) }
    }

    WkAmbientBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WkBrandEmblem(size = 38.dp, iconSize = 20.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("WiFi Key", style = MaterialTheme.typography.titleLarge, color = WkColors.TextPrimary)
                    Text(
                        phone,
                        style = MaterialTheme.typography.labelSmall,
                        color = WkColors.CyanBright,
                    )
                }
                // Diamond balance chip
                Column(
                    modifier = Modifier
                        .bounceClick(onClick = { vm.selectTab(MainTab.STORE) })
                        .clip(RoundedCornerShape(999.dp))
                        .background(WkColors.AmberContainer)
                        .border(1.dp, WkColors.AmberDiamond.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "💎 ${credit.profile?.credits ?: 0}",
                        color = WkColors.AmberDiamond,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = { openWhatsApp(context) }) {
                    Text("💬", fontSize = 17.sp)
                }
            }

            // Content
            AnimatedContent(
                targetState = state.activeTab,
                transitionSpec = {
                    (slideInVertically { h -> h / 4 } + fadeIn(tween(220))).togetherWith(
                        slideOutVertically { h -> -h / 4 } + fadeOut(tween(160))
                    ).using(SizeTransform(clip = false))
                },
                label = "tabContent",
                modifier = Modifier.weight(1f),
            ) { tab ->
                when (tab) {
                    MainTab.SCANNER -> ScannerTab(
                        vm = vm,
                        state = state,
                        query = query,
                        onQueryChange = { query = it },
                        networks = visibleNetworks,
                    )
                    MainTab.VAULT -> VaultTab(vm = vm, state = state)
                    MainTab.SHARED -> SharedTab(vm = vm, credit = credit)
                    MainTab.STORE -> StoreTab(vm = vm, credit = credit)
                    MainTab.SETTINGS -> SettingsTab(vm = vm, state = state, phone = phone)
                }
            }

            // Bottom navigation
            WkBottomNav(current = state.activeTab, onSelect = { vm.selectTab(it) })
        }
    }

    state.selected?.let { net ->
        WifiDetailDialog(vm = vm, network = net, unlocked = net.ssid in state.unlocked, credit = credit)
    }
    if (credit.menuOpen) MenuDialog(vm = vm, credit = credit)
    if (credit.depositOpen) DepositDialog(vm = vm, credit = credit)
    if (credit.pendingOpen) PendingDialog(vm = vm, credit = credit)
    if (credit.reportOpen) ReportDialog(vm = vm, credit = credit)
    if (state.noBalance) NoBalanceToast(onDismiss = { vm.dismissNoBalance() })
}

/* ============================== bottom navigation ============================== */

@Composable
private fun WkBottomNav(current: MainTab, onSelect: (MainTab) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .background(WkColors.SurfaceObsidian.copy(alpha = 0.97f))
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavItem(Icons.Filled.Wifi, "Scanner", current == MainTab.SCANNER) { onSelect(MainTab.SCANNER) }
            NavItem(Icons.Filled.VpnKey, "Vault", current == MainTab.VAULT) { onSelect(MainTab.VAULT) }
            NavItem(Icons.Filled.Share, "Shared", current == MainTab.SHARED) { onSelect(MainTab.SHARED) }
            NavItem(Icons.Filled.Store, "Store", current == MainTab.STORE) { onSelect(MainTab.STORE) }
            NavItem(Icons.Filled.Settings, "Settings", current == MainTab.SETTINGS) { onSelect(MainTab.SETTINGS) }
        }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .bounceClick(onClick = onClick)
            .clip(RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) WkColors.CyanContainer else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) WkColors.CyanPrimary else WkColors.TextMuted,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            color = if (selected) WkColors.TextPrimary else WkColors.TextMuted,
            fontSize = 9.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/* ============================== Scanner tab ============================== */

@Composable
private fun ScannerTab(
    vm: WifiViewModel,
    state: UiState,
    query: String,
    onQueryChange: (String) -> Unit,
    networks: List<NetworkUi>,
) {
    val credit by vm.credit.collectAsStateWithLifecycle()
    if (state.wifiOff) {
        WifiOffScreen(onRescan = { vm.rescan() })
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            RadarScannerHero(
                scanning = state.scanning,
                nearbyCount = state.networks.size,
                knownCount = state.knownCount,
                diamonds = credit.profile?.credits ?: 0,
                onRescan = { vm.rescan() },
                onDiamondsClick = { vm.selectTab(MainTab.STORE) },
                onVaultClick = { vm.selectTab(MainTab.VAULT) },
            )
        }

        item {
            WkTextField(
                value = query,
                onValueChange = onQueryChange,
                label = "Search networks",
                placeholder = "SSID or BSSID…",
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = WkColors.TextMuted, modifier = Modifier.size(19.dp)) },
                singleLine = true,
            )
        }

        item {
            // Row 1 of a horizontally arranged filter set
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(NetworkFilter.ALL, "All", state.filter) { vm.selectFilter(NetworkFilter.ALL) }
                    FilterChip(NetworkFilter.SAVED, "Saved Vault", state.filter) { vm.selectFilter(NetworkFilter.SAVED) }
                    FilterChip(NetworkFilter.UNLOCKED, "Unlocked", state.filter) { vm.selectFilter(NetworkFilter.UNLOCKED) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(NetworkFilter.BAND_5G, "5 GHz", state.filter) { vm.selectFilter(NetworkFilter.BAND_5G) }
                    FilterChip(NetworkFilter.OPEN, "Open", state.filter) { vm.selectFilter(NetworkFilter.OPEN) }
                }
            }
        }

        item {
            // Section header with count
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Nearby networks",
                    style = MaterialTheme.typography.titleMedium,
                    color = WkColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${networks.size} found",
                    color = WkColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                )
            }
        }

        if (state.scanning && networks.isEmpty()) {
            items(3) { ShimmerNetworkCard() }
        } else if (networks.isEmpty()) {
            item { EmptyHint(query.isNotEmpty()) }
        } else {
            items(networks, key = { it.ssid + it.bssid }) { network ->
                NetworkCard(network = network, onClick = { vm.openNetwork(network) })
            }
        }
    }
}

@Composable
private fun FilterChip(filter: NetworkFilter, label: String, current: NetworkFilter, onClick: () -> Unit) {
    WkFilterChip(label = label, selected = current == filter, onClick = onClick)
}

@Composable
private fun EmptyHint(filtering: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Filled.Wifi, null, modifier = Modifier.size(44.dp), tint = WkColors.CyanPrimary)
        Spacer(Modifier.height(10.dp))
        Text(
            if (filtering) "No networks match" else "Nothing nearby yet",
            style = MaterialTheme.typography.titleMedium,
            color = WkColors.TextPrimary,
        )
        Text(
            if (filtering) "Try a different filter or search" else "Pull to scan again",
            color = WkColors.TextSecondary,
            fontSize = 12.sp,
        )
    }
}

/* ============================== Vault tab (Saved Networks) ============================== */

@Composable
private fun VaultTab(vm: WifiViewModel, state: UiState) {
    val hidden = state.hiddenSsids
    val visible = state.knownList.filter { it.ssid !in hidden }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            WkGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderBrush = WkColors.VaultCardBorderBrush,
                contentPadding = PaddingValues(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(WkColors.EmeraldContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.VpnKey, null, tint = WkColors.EmeraldBright, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Password Vault", style = MaterialTheme.typography.titleMedium, color = WkColors.TextPrimary)
                        Text(
                            "Synced & locally cached",
                            style = MaterialTheme.typography.bodySmall,
                            color = WkColors.TextSecondary,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${visible.size}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = WkColors.EmeraldBright,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Saved networks",
                    style = MaterialTheme.typography.titleMedium,
                    color = WkColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { vm.syncData() }) {
                    Icon(Icons.Filled.Refresh, "Sync", tint = WkColors.CyanPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }

        if (visible.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Filled.VpnKey, null, modifier = Modifier.size(44.dp), tint = WkColors.TextMuted)
                    Spacer(Modifier.height(10.dp))
                    Text("Vault is empty", style = MaterialTheme.typography.titleMedium, color = WkColors.TextPrimary)
                    Text(
                        "Saved networks will appear here",
                        color = WkColors.TextSecondary,
                        fontSize = 12.sp,
                    )
                }
            }
        } else {
            items(visible, key = { it.id.ifBlank { it.ssid + it.bssid } }) { wp ->
                SavedNetworkCard(
                    wp = wp,
                    hidden = false,
                    onOpen = { vm.openSavedPassword(wp) },
                )
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                "Hidden networks (private)",
                style = MaterialTheme.typography.titleMedium,
                color = WkColors.TextSecondary,
            )
        }
        if (hidden.isEmpty()) {
            item {
                Text(
                    "No hidden networks. Long-press any saved network to hide it.",
                    color = WkColors.TextMuted,
                    fontSize = 12.sp,
                )
            }
        } else {
            items(state.knownList.filter { it.ssid in hidden }, key = { it.id.ifBlank { it.ssid + it.bssid } }) { wp ->
                SavedNetworkCard(
                    wp = wp,
                    hidden = true,
                    onOpen = { vm.toggleHiddenSsid(wp.ssid) },
                )
            }
        }
    }
}

@Composable
private fun SavedNetworkCard(wp: WifiPassword, hidden: Boolean, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(WkDimens.RadiusLg)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onOpen)
            .clip(shape)
            .background(WkColors.SurfaceObsidian.copy(alpha = 0.9f))
            .border(1.dp, WkColors.BorderSubtle, shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(WkColors.SurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (hidden) Icons.Filled.VisibilityOff else Icons.Filled.VpnKey,
                    null,
                    tint = if (hidden) WkColors.TextMuted else WkColors.EmeraldBright,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    wp.ssid,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (hidden) WkColors.TextMuted else WkColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    wp.bssid ?: "—",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    color = WkColors.TextMuted,
                    maxLines = 1,
                )
            }
            if (hidden) {
                WkStatusPill(
                    text = "HIDDEN",
                    color = WkColors.TextMuted,
                    containerColor = WkColors.SurfaceElevated,
                )
            } else {
                WkStatusPill(
                    text = wp.security.ifBlank { "WPA2" },
                    color = WkColors.CyanBright,
                    containerColor = WkColors.CyanContainer,
                )
            }
        }
    }
}

/* ============================== Shared tab ============================== */

@Composable
private fun SharedTab(vm: WifiViewModel, credit: CreditUi) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Shared & Requests", style = MaterialTheme.typography.headlineSmall, color = WkColors.TextPrimary)
                    Text("Your contributions and their status", style = MaterialTheme.typography.bodySmall, color = WkColors.TextSecondary)
                }
                IconButton(onClick = { vm.loadRequestsAndOrders() }) {
                    Icon(Icons.Filled.Refresh, "Refresh", tint = WkColors.CyanPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }

        item { SectionTitle("WiFi requests — you shared") }
        if (credit.wifiRequests.isEmpty()) {
            item { EmptyInline("No WiFi requests yet. Use the scanner → add password to contribute +1 💎 on approval.") }
        } else {
            items(credit.wifiRequests, key = { it.id }) { r ->
                WkGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.ssid, fontWeight = FontWeight.Bold, color = WkColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    r.security,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.5.sp,
                                    color = WkColors.TextMuted,
                                )
                                if (r.bssid != null) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        r.bssid,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.5.sp,
                                        color = WkColors.TextMuted,
                                    )
                                }
                            }
                        }
                        RequestStatusPill(r.status)
                    }
                }
            }
        }

        item { SectionTitle("Deposit orders") }
        if (credit.orders.isEmpty()) {
            item { EmptyInline("No orders yet.") }
        } else {
            items(credit.orders, key = { it.id }) { o ->
                WkGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("💎 ${o.credits} diamonds — ${priceLabel(o.price)}", fontWeight = FontWeight.Bold, color = WkColors.TextPrimary)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "${if (o.method.isBlank()) "Nagad" else o.method} · Ref: ${if (o.reference.isBlank()) "—" else o.reference} · ৳${o.amountSent ?: "—"}",
                                fontSize = 11.sp,
                                color = WkColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                        RequestStatusPill(o.status)
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestStatusPill(status: String) {
    when (status.lowercase()) {
        "paid", "approved" -> WkStatusPill(
            text = statusLabel(status),
            color = WkColors.EmeraldBright,
            containerColor = WkColors.EmeraldContainer,
        )
        "rejected" -> WkStatusPill(
            text = statusLabel(status),
            color = WkColors.ErrorCoral,
            containerColor = WkColors.ErrorContainer,
        )
        else -> WkStatusPill(
            text = statusLabel(status),
            color = WkColors.AmberDiamond,
            containerColor = WkColors.AmberContainer,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = WkColors.TextPrimary,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun EmptyInline(msg: String) {
    WkGlassCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = WkColors.SurfaceObsidian.copy(alpha = 0.6f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Text(msg, color = WkColors.TextSecondary, fontSize = 12.5.sp, lineHeight = 18.sp)
    }
}

/* ============================== Store tab ============================== */

@Composable
private fun StoreTab(vm: WifiViewModel, credit: CreditUi) {
    var buying by remember { mutableStateOf<Pkg?>(null) }
    val diamonds = credit.profile?.credits ?: 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Balance hero
        item {
            WkGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderBrush = WkColors.AmberGradientBorderBrush,
                contentPadding = PaddingValues(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Diamond balance", style = MaterialTheme.typography.bodyMedium, color = WkColors.TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "💎 $diamonds",
                            style = MaterialTheme.typography.headlineLarge,
                            color = WkColors.AmberDiamond,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(WkColors.AmberContainer)
                            .border(1.5.dp, WkColors.AmberDiamond.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("💎", fontSize = 20.sp)
                    }
                }
            }
        }

        // Daily claim
        item {
            WkGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(WkColors.CyanContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("🎁", fontSize = 20.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Daily task", fontWeight = FontWeight.Bold, color = WkColors.TextPrimary)
                        Text("+1 diamond every day — free", fontSize = 12.sp, color = WkColors.TextSecondary)
                    }
                    WkPrimaryButton(
                        text = if (credit.busy) "…" else "Claim",
                        onClick = { vm.claimDaily() },
                        enabled = !credit.busy,
                        busy = credit.busy,
                        height = 40.dp,
                    )
                }
                AnimatedVisibility(visible = credit.claimMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(credit.claimMsg ?: "", fontSize = 12.sp, color = WkColors.EmeraldBright)
                }
            }
        }

        item {
            SectionTitle("Diamond packages")
        }

        if (credit.packages.isEmpty()) {
            item { EmptyInline("No packages available yet — check back soon.") }
        } else {
            items(credit.packages, key = { it.id }) { pkg ->
                WkGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(WkColors.AmberContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("💎", fontSize = 18.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${pkg.credits} diamonds", fontWeight = FontWeight.Bold, color = WkColors.TextPrimary)
                            Text(priceLabel(pkg.price), fontSize = 12.sp, color = WkColors.TextSecondary)
                        }
                        WkPrimaryButton(
                            text = "Buy",
                            onClick = { buying = pkg },
                            height = 38.dp,
                        )
                    }
                }
            }
        }

        item {
            WkGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NagadBrandBadge()
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (credit.nagad.isBlank()) "+8801XXXXXXXXX" else credit.nagad,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = WkColors.NagadOrange,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Pay the exact package amount to this Nagad number, then submit your TrxID below. Admin will verify and credit your diamonds.",
                    fontSize = 12.sp,
                    color = WkColors.TextSecondary,
                    lineHeight = 17.sp,
                )
            }
        }
    }

    buying?.let { p ->
        ManualDepositDialog(vm = vm, pkg = p, credit = credit, onClose = { buying = null })
    }
}

/* ============================== Settings tab ============================== */

@Composable
private fun SettingsTab(vm: WifiViewModel, state: UiState, phone: String) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall, color = WkColors.TextPrimary)

        // Account
        WkGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(WkColors.CyanContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(phone.takeLast(2).ifBlank { "PH" }, color = WkColors.CyanBright, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Signed in as", style = MaterialTheme.typography.bodySmall, color = WkColors.TextSecondary)
                    Text(phone, fontFamily = FontFamily.Monospace, color = WkColors.TextPrimary)
                }
                WkSecondaryButton(
                    text = "Log out",
                    onClick = { vm.logout() },
                    icon = Icons.Filled.Logout,
                    accentColor = WkColors.ErrorCoral,
                    borderColor = WkColors.ErrorCoral.copy(alpha = 0.4f),
                    height = 38.dp,
                )
            }
        }

        // Privacy & stealth
        WkGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Text("Privacy & security", style = MaterialTheme.typography.titleMedium, color = WkColors.TextPrimary)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Stealth mode", fontWeight = FontWeight.Bold, color = WkColors.TextPrimary)
                    Text(
                        "Keep hidden networks out of the scan list",
                        fontSize = 11.5.sp,
                        color = WkColors.TextSecondary,
                    )
                }
                Switch(
                    checked = state.stealthMode,
                    onCheckedChange = { vm.setStealthMode(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = WkColors.BgAbyss,
                        checkedTrackColor = WkColors.EmeraldPrimary,
                        uncheckedThumbColor = WkColors.TextSecondary,
                        uncheckedTrackColor = WkColors.BorderSubtle,
                        uncheckedBorderColor = WkColors.BorderHighlight,
                    ),
                )
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = WkColors.BorderSubtle)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Hidden networks", fontWeight = FontWeight.Bold, color = WkColors.TextPrimary)
                    Text("${state.hiddenSsids.size} hidden in Vault", fontSize = 11.5.sp, color = WkColors.TextSecondary)
                }
                WkSecondaryButton(
                    text = "Show",
                    onClick = { vm.selectTab(MainTab.VAULT) },
                    height = 36.dp,
                )
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = WkColors.BorderSubtle)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Hide app list", fontWeight = FontWeight.Bold, color = WkColors.TextPrimary)
                    Text("Track apps you prefer to keep private", fontSize = 11.5.sp, color = WkColors.TextSecondary)
                }
                WkSecondaryButton(
                    text = "Open",
                    onClick = { vm.openHideApps() },
                    height = 36.dp,
                )
            }
        }

        // Tools & help
        WkGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Text("Tools & help", style = MaterialTheme.typography.titleMedium, color = WkColors.TextPrimary)
            Spacer(Modifier.height(12.dp))
            SettingRow("💬", "WhatsApp support", "Talk to the maker") { openWhatsApp(context) }
            HorizontalDivider(color = WkColors.BorderSubtle, modifier = Modifier.padding(vertical = 10.dp))
            SettingRow("🛒", "Diamond store", "Buy & claim diamonds") { vm.selectTab(MainTab.STORE) }
        }

        Text(
            "WiFi Key v2.3.0 · Obsidian Precision UI",
            color = WkColors.TextMuted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
    }
}

@Composable
private fun SettingRow(emoji: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 20.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, color = WkColors.TextPrimary)
            Text(subtitle, fontSize = 11.5.sp, color = WkColors.TextSecondary)
        }
        Text("›", fontSize = 20.sp, color = WkColors.TextMuted)
    }
}

/* ============================== network card ============================== */

@Composable
private fun NetworkCard(network: NetworkUi, onClick: () -> Unit) {
    val known = network.known
    val sec = shortSecurity(network.capabilities)
    val vaultReady = known != null
    val shape = RoundedCornerShape(WkDimens.RadiusLg)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onClick)
            .clip(shape)
            .background(
                brush = if (vaultReady) {
                    Brush.horizontalGradient(listOf(WkColors.EmeraldContainer.copy(alpha = 0.55f), WkColors.SurfaceObsidian))
                } else {
                    Brush.linearGradient(listOf(WkColors.SurfaceObsidian, WkColors.SurfaceObsidian))
                }
            )
            .border(
                width = 1.dp,
                color = if (vaultReady) WkColors.EmeraldPrimary.copy(alpha = 0.35f) else WkColors.BorderSubtle,
                shape = shape,
            )
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(WkColors.SurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (vaultReady) Icons.Filled.VpnKey else Icons.Filled.Wifi,
                    null,
                    tint = if (vaultReady) WkColors.EmeraldBright else WkColors.CyanPrimary.copy(alpha = 0.75f),
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    network.ssid,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = WkColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    network.bssid,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = WkColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WkStatusPill(
                        text = sec,
                        color = WkColors.CyanBright,
                        containerColor = WkColors.CyanContainer,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        bandLabel(network.frequency),
                        fontSize = 11.sp,
                        color = WkColors.TextSecondary,
                    )
                    if (vaultReady) {
                        Spacer(Modifier.width(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(13.dp), tint = WkColors.EmeraldBright)
                            Spacer(Modifier.width(3.dp))
                            Text("Saved", fontSize = 11.sp, color = WkColors.EmeraldBright, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            SignalMeterBars(levelDbm = network.level)
        }
    }
}

/* ============================== wifi detail (vault popup) ============================== */

@Composable
private fun WifiDetailDialog(vm: WifiViewModel, network: NetworkUi, unlocked: Boolean, credit: CreditUi) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val known = network.known
    val sec = shortSecurity(network.capabilities)
    var showAdd by remember { mutableStateOf(false) }
    var addPass by remember { mutableStateOf("") }
    var reveal by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { vm.closeNetwork() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            WkGlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = WkColors.SurfaceObsidian.copy(alpha = 0.98f),
                contentPadding = PaddingValues(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                if (known != null) WkColors.EmeraldContainer else WkColors.SurfaceElevated
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (known != null) Icons.Filled.VpnKey else Icons.Filled.Wifi,
                            null,
                            tint = if (known != null) WkColors.EmeraldBright else WkColors.TextMuted,
                            modifier = Modifier.size(23.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            network.ssid,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = WkColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            network.bssid,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = WkColors.TextSecondary,
                        )
                    }
                    SignalMeterBars(levelDbm = network.level)
                }
                Spacer(Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    WkStatusPill(sec, WkColors.CyanBright, WkColors.CyanContainer)
                    Spacer(Modifier.width(6.dp))
                    Text(bandLabel(network.frequency), fontSize = 11.sp, color = WkColors.TextSecondary)
                    if (known != null && known.password.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        WkStatusPill("VAULT", WkColors.EmeraldBright, WkColors.EmeraldContainer)
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = WkColors.BorderSubtle)
                Spacer(Modifier.height(14.dp))

                if (known != null) {
                    if (!unlocked) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Password locked", fontWeight = FontWeight.Bold, color = WkColors.TextPrimary)
                                Text("Spend 1 💎 to reveal", fontSize = 11.5.sp, color = WkColors.TextSecondary)
                            }
                            WkPrimaryButton(
                                text = "Unlock (1 💎)",
                                onClick = { vm.unlock(network.ssid) },
                                enabled = !credit.busy,
                                busy = credit.busy,
                                height = 42.dp,
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Password", fontSize = 11.5.sp, color = WkColors.TextSecondary)
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    if (reveal) known.password else "••••••••••••",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = WkColors.EmeraldBright,
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { reveal = !reveal }) {
                                Icon(
                                    if (reveal) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    if (reveal) "Hide" else "Reveal",
                                    tint = WkColors.CyanPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WkPrimaryButton(
                                text = "Connect",
                                onClick = {
                                    clipboard.setText(AnnotatedString(known.password))
                                    Toast.makeText(context, "Password copied — choose the network and paste", Toast.LENGTH_LONG).show()
                                    WifiConnector.openWifiSettings(context)
                                },
                                icon = Icons.Filled.Wifi,
                                modifier = Modifier.weight(1f),
                            )
                            WkSecondaryButton(
                                text = "Copy",
                                onClick = {
                                    clipboard.setText(AnnotatedString(known.password))
                                    Toast.makeText(context, "Password copied", Toast.LENGTH_SHORT).show()
                                },
                                icon = Icons.Filled.ContentCopy,
                                modifier = Modifier.weight(1f),
                                accentColor = WkColors.CyanBright,
                            )
                        }
                    }
                } else {
                    // No saved password → request it, or contribute one yourself.
                    WkPrimaryButton(
                        text = "🔑 Request password",
                        onClick = { vm.requestPassword(network.ssid, network.bssid) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !credit.busy,
                        busy = credit.busy,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Admin adds the password — it will appear here once approved.",
                        fontSize = 11.5.sp,
                        color = WkColors.TextSecondary,
                    )
                    AnimatedVisibility(visible = credit.wifiMsg != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(credit.wifiMsg ?: "", fontSize = 13.sp, color = WkColors.EmeraldBright)
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = WkColors.BorderSubtle)
                    Spacer(Modifier.height(14.dp))

                    AnimatedVisibility(
                        visible = !showAdd,
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        WkSecondaryButton(
                            text = "➕ Share WiFi password (+1 💎)",
                            onClick = { showAdd = true },
                            modifier = Modifier.fillMaxWidth(),
                            accentColor = WkColors.EmeraldBright,
                            borderColor = WkColors.EmeraldPrimary.copy(alpha = 0.4f),
                        )
                    }
                    AnimatedVisibility(
                        visible = showAdd,
                        enter = fadeIn() + expandVertically(),
                    ) {
                        Column {
                            Text(
                                "Share the correct password for this network (+1 💎 on approval)",
                                fontSize = 12.sp,
                                color = WkColors.TextSecondary,
                            )
                            Spacer(Modifier.height(10.dp))
                            WkTextField(
                                value = addPass,
                                onValueChange = { addPass = it },
                                label = "Password",
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            )
                            AnimatedVisibility(visible = addPass.isNotEmpty() && addPass.length < 8) {
                                Spacer(Modifier.height(6.dp))
                                Text("Password must be at least 8 characters", fontSize = 11.sp, color = WkColors.ErrorCoral)
                            }
                            Spacer(Modifier.height(12.dp))
                            WkPrimaryButton(
                                text = "Submit for approval",
                                onClick = { vm.submitWifi(network.ssid, network.bssid, addPass, sec) },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = addPass.length >= 8 && !credit.busy,
                                busy = credit.busy,
                            )
                        }
                    }
                }

                // Report only for networks that already have a saved password
                if (known != null) {
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = { vm.openReport(network.ssid) }, modifier = Modifier.fillMaxWidth()) {
                        Text("⚠️ Report this network", color = WkColors.ErrorCoral, fontWeight = FontWeight.SemiBold)
                    }
                    AnimatedVisibility(visible = credit.reportMsg != null) {
                        Text(credit.reportMsg ?: "", fontSize = 13.sp, color = WkColors.EmeraldBright)
                    }
                }

                Spacer(Modifier.height(4.dp))
                WkSecondaryButton(
                    text = "Close",
                    onClick = { vm.closeNetwork() },
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp,
                )
            }
        }
    }
}

/* ============================== menu ============================== */

@Composable
private fun MenuDialog(vm: WifiViewModel, credit: CreditUi) {
    val diamonds = credit.profile?.credits ?: 0
    Dialog(onDismissRequest = { vm.closeMenu() }) {
        WkGlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = WkColors.SurfaceObsidian.copy(alpha = 0.98f),
            contentPadding = PaddingValues(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Wallet", style = MaterialTheme.typography.titleLarge, color = WkColors.TextPrimary, modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.logout() }) {
                    Icon(Icons.Filled.Logout, "Log out", tint = WkColors.TextSecondary, modifier = Modifier.size(19.dp))
                }
            }
            Spacer(Modifier.height(12.dp))

            WkGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderBrush = WkColors.AmberGradientBorderBrush,
                containerColor = WkColors.AmberContainer.copy(alpha = 0.35f),
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("💎", fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Total diamond", fontSize = 12.sp, color = WkColors.TextSecondary)
                        Text("$diamonds", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = WkColors.AmberDiamond)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = WkColors.BorderSubtle)
            Spacer(Modifier.height(8.dp))

            MenuRow("🎁", "Daily task (+1 💎 free)", showAction = true) { vm.claimDaily() }
            if (credit.claimMsg != null) {
                Text(credit.claimMsg, fontSize = 12.sp, color = WkColors.EmeraldBright, modifier = Modifier.padding(vertical = 4.dp))
            }
            MenuRow("🛒", "Buy diamond") { vm.openDeposit() }
            MenuRow("🕒", "Pending requests") { vm.openPending() }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = WkColors.BorderSubtle)
            Spacer(Modifier.height(12.dp))

            WkPrimaryButton(
                text = "Close",
                onClick = { vm.closeMenu() },
                modifier = Modifier.fillMaxWidth(),
                height = 46.dp,
            )
        }
    }
}

@Composable
private fun MenuRow(emoji: String, label: String, showAction: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 20.sp)
        Spacer(Modifier.width(10.dp))
        Text(label, fontWeight = FontWeight.SemiBold, color = WkColors.TextPrimary, modifier = Modifier.weight(1f))
        if (showAction) {
            WkStatusPill("CLAIM", WkColors.AmberDiamond, WkColors.AmberContainer)
        } else {
            Text("›", fontSize = 20.sp, color = WkColors.TextMuted)
        }
    }
}

/* ============================== deposit / confirm ============================== */

@Composable
private fun DepositDialog(vm: WifiViewModel, credit: CreditUi) {
    var buying by remember { mutableStateOf<Pkg?>(null) }
    Dialog(onDismissRequest = { vm.closeDeposit() }) {
        WkGlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = WkColors.SurfaceObsidian.copy(alpha = 0.98f),
            contentPadding = PaddingValues(20.dp),
        ) {
            Text("Buy diamond", style = MaterialTheme.typography.titleLarge, color = WkColors.TextPrimary)
            Text(
                "Choose a package, then pay & confirm.",
                fontSize = 12.sp,
                color = WkColors.TextSecondary,
            )
            Spacer(Modifier.height(14.dp))

            if (credit.packages.isEmpty()) {
                Text("No packages available yet.", fontSize = 13.sp, color = WkColors.TextSecondary)
            } else {
                credit.packages.forEach { pkg ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("💎", fontSize = 18.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${pkg.credits} diamonds", fontWeight = FontWeight.SemiBold, color = WkColors.TextPrimary)
                            Text(priceLabel(pkg.price), fontSize = 12.sp, color = WkColors.TextSecondary)
                        }
                        WkPrimaryButton(text = "Buy", onClick = { buying = pkg }, height = 38.dp)
                    }
                }
            }
            if (credit.buyMsg != null) {
                Spacer(Modifier.height(8.dp))
                Text(credit.buyMsg, fontSize = 13.sp, color = WkColors.EmeraldBright)
            }
            Spacer(Modifier.height(14.dp))
            WkSecondaryButton(text = "Close", onClick = { vm.closeDeposit() }, modifier = Modifier.fillMaxWidth())
        }
    }

    buying?.let { p ->
        ManualDepositDialog(vm = vm, pkg = p, credit = credit, onClose = { buying = null })
    }
}

@Composable
private fun ManualDepositDialog(vm: WifiViewModel, pkg: Pkg, credit: CreditUi, onClose: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var method by remember { mutableStateOf("Nagad") }
    var sender by remember { mutableStateOf("") }
    var trxId by remember { mutableStateOf("") }
    var amount by remember(pkg.id) {
        mutableStateOf(if (pkg.price % 1.0 == 0.0) pkg.price.toInt().toString() else pkg.price.toString())
    }

    val selected = when (method) {
        "bKash" -> Triple(method, credit.bkash, WkColors.BkashPink)
        "Rocket" -> Triple(method, credit.rocket, WkColors.RocketPurple)
        else -> Triple("Nagad", credit.nagad, WkColors.NagadOrange)
    }
    val receiver = selected.second

    val digits = sender.filter(Char::isDigit)
    val senderValid = digits.length == 11 && digits.startsWith("01")
    val trxValid = trxId.trim().matches(Regex("[A-Za-z0-9]{6,24}"))
    val canSubmit = senderValid && trxValid && (amount.toDoubleOrNull() ?: 0.0) > 0.0

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        WkGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            containerColor = WkColors.SurfaceObsidian.copy(alpha = 0.98f),
            contentPadding = PaddingValues(20.dp),
        ) {
            Text("Manual deposit", style = MaterialTheme.typography.titleLarge, color = WkColors.TextPrimary)
            Text(
                "${pkg.credits} diamonds — ${priceLabel(pkg.price)} · pay & confirm below.",
                fontSize = 12.5.sp,
                color = WkColors.TextSecondary,
            )
            Spacer(Modifier.height(14.dp))

            // Gateway picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GatewayPickButton("bKash", WkColors.BkashPink, WkColors.BkashContainer, method == "bKash", { method = "bKash" }, Modifier.weight(1f))
                GatewayPickButton("Nagad", WkColors.NagadOrange, WkColors.NagadContainer, method == "Nagad", { method = "Nagad" }, Modifier.weight(1f))
                GatewayPickButton("Rocket", WkColors.RocketPurple, WkColors.RocketContainer, method == "Rocket", { method = "Rocket" }, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))

            // Receiver number card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(WkDimens.RadiusMd))
                    .background(WkColors.SurfaceElevated.copy(alpha = 0.6f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "$method receiver",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = selected.third,
                    )
                    Text(
                        receiver.ifBlank { "+8801XXXXXXXXX" },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = WkColors.TextPrimary,
                    )
                }
                WkSecondaryButton(
                    text = "Copy",
                    onClick = {
                        clipboard.setText(AnnotatedString(receiver))
                        Toast.makeText(context, "$method number copied", Toast.LENGTH_SHORT).show()
                    },
                    height = 34.dp,
                )
            }
            Spacer(Modifier.height(12.dp))

            // Paste payment SMS auto-fill
            WkSecondaryButton(
                text = "📋 Paste payment SMS (auto-fill)",
                onClick = {
                    val text = clipboard.getText()?.text.orEmpty()
                    if (text.isNotBlank()) {
                        Regex("(?:Trx\\s*ID|Txn\\s*ID|TrxID|TxnID|Transaction\\s*ID|Ref\\s*No|Reference|RRN)\\s*[:\\-#]?\\s*([A-Z0-9]{6,24})", RegexOption.IGNORE_CASE)
                            .find(text)?.let { trxId = it.groupValues[1].uppercase() }
                        Regex("(?:Amount\\s*[:\\-]?\\s*(?:Tk|BDT|TK)?|Tk\\.?|BDT)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE)
                            .find(text)?.let { amount = it.groupValues[1].replace(",", "") }
                        Regex("(?:\\+?88)?(01[3-9]\\d{8})").find(text)?.let { sender = it.groupValues[1] }
                        if (sender.isNotBlank() && !sender.startsWith("01")) sender = ""
                        Toast.makeText(context, "Auto-filled — verify & submit", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                height = 40.dp,
            )
            Spacer(Modifier.height(12.dp))

            WkTextField(
                value = amount,
                onValueChange = { v -> amount = v.filter { it.isDigit() || it == '.' }.take(9) },
                label = "Amount sent (৳)",
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Spacer(Modifier.height(12.dp))
            WkTextField(
                value = sender,
                onValueChange = { v -> sender = v.filter(Char::isDigit).take(11) },
                label = "Your sender number",
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            )
            Spacer(Modifier.height(12.dp))
            WkTextField(
                value = trxId,
                onValueChange = { trxId = it.uppercase() },
                label = "Transaction ID (TrxID)",
                singleLine = true,
                monospace = true,
            )
            Spacer(Modifier.height(18.dp))
            WkPrimaryButton(
                text = "Submit payment request",
                onClick = {
                    vm.buyPackage(pkg.id, trxId.trim(), amount.toDoubleOrNull() ?: 0.0, method)
                    onClose()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = canSubmit && !credit.busy,
                busy = credit.busy,
            )
            Spacer(Modifier.height(6.dp))
            WkSecondaryButton(text = "Cancel", onClick = onClose, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun GatewayPickButton(
    label: String,
    accent: Color,
    container: Color,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(WkDimens.RadiusMd)
    Column(
        modifier = modifier
            .bounceClick(onClick = onClick)
            .clip(shape)
            .background(if (active) container else WkColors.SurfaceElevated.copy(alpha = 0.5f))
            .border(
                1.5.dp,
                if (active) accent.copy(alpha = 0.7f) else WkColors.BorderSubtle,
                shape,
            )
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            label,
            color = if (active) accent else WkColors.TextSecondary,
            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontSize = 12.5.sp,
        )
    }
}

/* ============================== pending ============================== */

@Composable
private fun PendingDialog(vm: WifiViewModel, credit: CreditUi) {
    Dialog(onDismissRequest = { vm.closePending() }) {
        WkGlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = WkColors.SurfaceObsidian.copy(alpha = 0.98f),
            contentPadding = PaddingValues(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pending requests", style = MaterialTheme.typography.titleLarge, color = WkColors.TextPrimary, modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.openPending() }) {
                    Icon(Icons.Filled.Refresh, "Refresh", tint = WkColors.CyanPrimary)
                }
            }

            Text("Deposits", style = MaterialTheme.typography.titleMedium, color = WkColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            if (credit.orders.isEmpty()) {
                Text("No orders yet.", fontSize = 13.sp, color = WkColors.TextSecondary)
            } else {
                credit.orders.forEach { o ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(statusEmoji(o.status), fontSize = 16.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("💎 ${o.credits} diamonds — ${priceLabel(o.price)}", fontWeight = FontWeight.SemiBold, color = WkColors.TextPrimary)
                            Text("${if (o.method.isBlank()) "Nagad" else o.method} · ${statusLabel(o.status)}", fontSize = 11.sp, color = WkColors.TextSecondary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = WkColors.BorderSubtle)
            Spacer(Modifier.height(12.dp))

            Text("WiFi requests", style = MaterialTheme.typography.titleMedium, color = WkColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            if (credit.wifiRequests.isEmpty()) {
                Text("No WiFi requests yet.", fontSize = 13.sp, color = WkColors.TextSecondary)
            } else {
                credit.wifiRequests.forEach { r ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(statusEmoji(r.status), fontSize = 16.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.ssid, fontWeight = FontWeight.SemiBold, color = WkColors.TextPrimary)
                            Text(statusLabel(r.status) + (if (r.status == "pending") " — +1 💎 on approval" else ""), fontSize = 11.sp, color = WkColors.TextSecondary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            WkSecondaryButton(text = "Close", onClick = { vm.closePending() }, modifier = Modifier.fillMaxWidth())
        }
    }
}

/* ============================== report ============================== */

@Composable
private fun ReportDialog(vm: WifiViewModel, credit: CreditUi) {
    val reasons = listOf("Password wrong", "Password changed", "Low speed", "No connection", "Other")
    Dialog(onDismissRequest = { vm.closeReport() }) {
        WkGlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = WkColors.SurfaceObsidian.copy(alpha = 0.98f),
            contentPadding = PaddingValues(20.dp),
        ) {
            Text("Report network", style = MaterialTheme.typography.titleLarge, color = WkColors.TextPrimary)
            Text(
                "What's the problem with this network?",
                fontSize = 12.sp,
                color = WkColors.TextSecondary,
            )
            Spacer(Modifier.height(12.dp))
            reasons.forEach { r ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick(onClick = { vm.submitReport(r) })
                        .clip(RoundedCornerShape(WkDimens.RadiusSm))
                        .padding(horizontal = 12.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(r, fontWeight = FontWeight.Medium, color = WkColors.TextPrimary, modifier = Modifier.weight(1f))
                    Text("›", fontSize = 18.sp, color = WkColors.TextMuted)
                }
            }
            Spacer(Modifier.height(8.dp))
            WkSecondaryButton(text = "Cancel", onClick = { vm.closeReport() }, modifier = Modifier.fillMaxWidth())
        }
    }
}

/* ============================== no balance ============================== */

@Composable
private fun NoBalanceToast(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Box(Modifier.fillMaxSize().padding(bottom = 70.dp), contentAlignment = Alignment.BottomCenter) {
            Text(
                "ব্যালেন্স নাই",
                fontWeight = FontWeight.Bold,
                color = WkColors.AmberDiamond,
                modifier = Modifier
                    .clip(RoundedCornerShape(WkDimens.RadiusMd))
                    .background(WkColors.AmberContainer)
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            )
        }
    }
    LaunchedEffect(Unit) {
        delay(2000)
        onDismiss()
    }
}

/* ============================== update ============================== */

@Composable
private fun UpdateScreen(vm: WifiViewModel, update: UpdateUi) {
    WkAmbientBackground {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(WkDimens.RadiusXl))
                    .background(WkColors.CyanContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text("⬇️", fontSize = 34.sp)
            }
            Spacer(Modifier.height(16.dp))
            Text("Update required", style = MaterialTheme.typography.headlineSmall, color = WkColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(
                "Version ${update.versionName.ifBlank { "new" }} is available. You must update to continue.",
                style = MaterialTheme.typography.bodyMedium,
                color = WkColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))

            when {
                update.error != null -> {
                    Text(update.error, color = WkColors.ErrorCoral, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    WkPrimaryButton(text = "Retry", onClick = { vm.downloadUpdate() }, modifier = Modifier.fillMaxWidth())
                }
                update.progress == null -> {
                    WkPrimaryButton(text = "Download & Install", onClick = { vm.downloadUpdate() }, modifier = Modifier.fillMaxWidth())
                }
                update.progress != null && !update.done -> {
                    LinearProgressIndicator(
                        progress = { update.progress ?: 0f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = WkColors.CyanPrimary,
                        trackColor = WkColors.BorderSubtle,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${((update.progress ?: 0f) * 100).toInt()}% downloaded",
                        fontSize = 13.sp,
                        color = WkColors.TextSecondary,
                    )
                }
                update.done -> {
                    Text("✅ Download complete", color = WkColors.EmeraldBright, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    WkPrimaryButton(text = "Install", onClick = { vm.installUpdate() }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

/* ============================== patch ============================== */

@Composable
private fun PatchDialog(count: Int, onUpdate: () -> Unit, onLater: () -> Unit) {
    Dialog(onDismissRequest = onLater) {
        WkGlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = WkColors.SurfaceObsidian.copy(alpha = 0.98f),
            contentPadding = PaddingValues(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(WkColors.CyanContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Refresh, null, tint = WkColors.CyanPrimary)
                }
                Spacer(Modifier.width(12.dp))
                Text("Patch update found", style = MaterialTheme.typography.titleLarge, color = WkColors.TextPrimary)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "$count new or updated network${if (count == 1) "" else "s"} available. Update now?",
                color = WkColors.TextSecondary,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WkSecondaryButton(text = "Later", onClick = onLater, modifier = Modifier.weight(1f))
                WkPrimaryButton(text = "Update", onClick = onUpdate, modifier = Modifier.weight(1f))
            }
        }
    }
}

/* ============================== hide apps ============================== */

@Composable
private fun HideAppsDialog(vm: WifiViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val apps = remember { AppDiscovery.launchableApps(context) }
    val state by vm.state.collectAsStateWithLifecycle()
    val hidden = state.hiddenApps

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        WkGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            containerColor = WkColors.SurfaceObsidian.copy(alpha = 0.98f),
            contentPadding = PaddingValues(20.dp),
        ) {
            Text("Hide app list", style = MaterialTheme.typography.titleLarge, color = WkColors.TextPrimary)
            Text(
                "Mark apps to keep in your private local list. Tapping toggles visibility here only.",
                fontSize = 12.sp,
                color = WkColors.TextSecondary,
            )
            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(apps, key = { it.packageName }) { app ->
                    val isHidden = app.packageName in hidden
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClick(onClick = { vm.toggleHiddenApp(app.packageName) })
                            .clip(RoundedCornerShape(WkDimens.RadiusMd))
                            .background(if (isHidden) WkColors.ErrorContainer.copy(alpha = 0.4f) else WkColors.SurfaceElevated.copy(alpha = 0.5f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                app.label,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isHidden) WkColors.ErrorCoral else WkColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                app.packageName,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                color = WkColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        WkStatusPill(
                            text = if (isHidden) "HIDDEN" else "VISIBLE",
                            color = if (isHidden) WkColors.ErrorCoral else WkColors.EmeraldBright,
                            containerColor = if (isHidden) WkColors.ErrorContainer else WkColors.EmeraldContainer,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            WkSecondaryButton(text = "Close", onClick = onClose, modifier = Modifier.fillMaxWidth())
        }
    }
}

/* ============================== helpers ============================== */

private fun shortSecurity(caps: String): String = when {
    caps.contains("WPA3", ignoreCase = true) || caps.contains("SAE", ignoreCase = true) -> "WPA3"
    caps.contains("WPA2", ignoreCase = true) -> "WPA2"
    caps.contains("WPA", ignoreCase = true) -> "WPA"
    caps.contains("WEP", ignoreCase = true) -> "WEP"
    else -> "OPEN"
}

private fun bandLabel(freq: Int): String = if (freq >= 5000) "5 GHz" else "2.4 GHz"

private fun signalColor(level: Int): Color = when {
    level >= -60 -> WkColors.EmeraldBright
    level >= -75 -> WkColors.AmberDiamond
    else -> WkColors.ErrorCoral
}

private fun priceLabel(p: Double): String = if (p % 1.0 == 0.0) "৳${p.toInt()}" else "৳$p"

private fun statusEmoji(status: String): String = when (status) {
    "paid", "approved" -> "✅"
    "rejected" -> "❌"
    else -> "⏳"
}

private fun statusLabel(status: String): String = when (status) {
    "paid" -> "Success"
    "approved" -> "Approved"
    "rejected" -> "Rejected"
    else -> "Pending"
}

private fun openWhatsApp(context: Context) {
    try {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/8801838852477?text=" + Uri.encode("Hi, I need help with WiFi Key")))
        context.startActivity(i)
    } catch (e: Exception) {
        Toast.makeText(context, "WhatsApp is not installed", Toast.LENGTH_SHORT).show()
    }
}

private fun hasLocationPermission(ctx: Context): Boolean =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun isLocationEnabled(ctx: Context): Boolean {
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
}
