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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wifikey.app.data.Pkg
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

/* ============================== auth ============================== */

@Composable
private fun SplashScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Wifi, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.height(12.dp))
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun LoginScreen(vm: WifiViewModel, auth: AuthUi) {
    var mode by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    val valid = phone.length == 11 && pass.isNotEmpty()

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceVariant)))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                Modifier.size(76.dp).clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Wifi, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(42.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("WiFi Key", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("Find Wi-Fi & unlock saved networks", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(28.dp))

            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(20.dp)) {
                    Text(if (mode) "Create account" else "Welcome back", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter(Char::isDigit).take(11) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Phone number") },
                        prefix = { Text("+88 ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    if (auth.error != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(auth.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = { if (mode) vm.signup(phone, pass) else vm.login(phone, pass) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = valid && !auth.busy,
                    ) {
                        if (auth.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text("Continue")
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { mode = !mode; vm.clearAuthError() }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (mode) "Already have an account? Sign in" else "New here? Create an account", fontSize = 13.sp)
                    }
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
}

/* ============================== main ============================== */

@Composable
private fun MainScreen(vm: WifiViewModel, state: UiState, phone: String) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val credit by vm.credit.collectAsStateWithLifecycle()
    val filtered = remember(state.networks, query) {
        state.networks.filter { it.ssid.contains(query, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("WiFi Key", fontWeight = FontWeight.Bold)
                        Text(phone, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    IconButton(onClick = { openWhatsApp(context) }) {
                        Text("💬", fontSize = 18.sp)
                    }
                    IconButton(onClick = { vm.openMenu() }) {
                        Icon(Icons.Filled.Menu, "Menu", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        floatingActionButton = {
            Button(onClick = { vm.rescan() }, shape = RoundedCornerShape(50)) {
                if (state.scanning) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(if (state.scanning) "Scanning…" else "Rescan")
            }
        },
    ) { pad ->
        if (state.wifiOff) {
            WifiOffBanner(pad)
        } else {
            PullToRefreshBox(
                isRefreshing = state.scanning,
                onRefresh = { vm.rescan() },
                modifier = Modifier.padding(pad),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item { StatsRow(state, credit.profile?.credits ?: 0) }
                    item {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search networks") },
                            leadingIcon = { Icon(Icons.Filled.Search, null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                    if (filtered.isEmpty() && !state.scanning) {
                        item { EmptyHint() }
                    } else {
                        items(filtered, key = { it.ssid }) { network ->
                            NetworkCard(network = network, onClick = { vm.openNetwork(network) })
                        }
                    }
                }
            }
        }
    }

    if (credit.menuOpen) MenuDialog(vm = vm, credit = credit)
    if (credit.depositOpen) DepositDialog(vm = vm, credit = credit)
    if (credit.pendingOpen) PendingDialog(vm = vm, credit = credit)
    if (credit.reportOpen) ReportDialog(vm = vm, credit = credit)
    state.selected?.let { net ->
        WifiDetailDialog(vm = vm, network = net, unlocked = net.ssid in state.unlocked, credit = credit)
    }
    if (state.noBalance) NoBalanceDialog(onDismiss = { vm.dismissNoBalance() })
}

@Composable
private fun StatsRow(state: UiState, diamonds: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatCard("Networks", "${state.networks.size}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        StatCard("Saved keys", "${state.knownCount}", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
        StatCard("💎 Diamonds", "$diamonds", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp)) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color)
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/* ============================== menu ============================== */

@Composable
private fun MenuDialog(vm: WifiViewModel, credit: CreditUi) {
    val diamonds = credit.profile?.credits ?: 0
    Dialog(onDismissRequest = { vm.closeMenu() }) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Menu", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.logout() }) {
                        Icon(Icons.Filled.Logout, "Log out", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("💎", fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Total diamond", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$diamonds", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🎁", fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Daily task", fontWeight = FontWeight.SemiBold)
                        Text("+1 diamond every day — free", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = { vm.claimDaily() }, enabled = !credit.busy) {
                        Text(if (credit.busy) "…" else "Claim")
                    }
                }
                if (credit.claimMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(credit.claimMsg, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(14.dp))

                MenuRow("🛒", "Buy diamond") { vm.openDeposit() }
                MenuRow("🕒", "Pending requests") { vm.openPending() }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(14.dp))

                Button(onClick = { vm.closeMenu() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Home, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Home")
                }
            }
        }
    }
}

@Composable
private fun MenuRow(emoji: String, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 20.sp)
        Spacer(Modifier.width(10.dp))
        Text(label, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/* ============================== deposit / confirm ============================== */

@Composable
private fun DepositDialog(vm: WifiViewModel, credit: CreditUi) {
    var buying by remember { mutableStateOf<Pkg?>(null) }
    Dialog(onDismissRequest = { vm.closeDeposit() }) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                Text("Buy diamond", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Choose a package, then pay & confirm.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))

                if (credit.packages.isEmpty()) {
                    Text("No packages available yet.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    credit.packages.forEach { pkg ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("💎", fontSize = 20.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${pkg.credits} diamonds", fontWeight = FontWeight.SemiBold)
                                Text(priceLabel(pkg.price), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { buying = pkg }, enabled = !credit.busy) { Text("Buy") }
                        }
                    }
                }
                if (credit.buyMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(credit.buyMsg, fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                }
                Spacer(Modifier.height(14.dp))
                TextButton(onClick = { vm.closeDeposit() }, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }

    buying?.let { p ->
        BuyConfirmDialog(vm = vm, pkg = p, nagad = credit.nagad, onClose = { buying = null })
    }
}

@Composable
private fun BuyConfirmDialog(vm: WifiViewModel, pkg: Pkg, nagad: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var ref by remember { mutableStateOf("") }
    var amount by remember(pkg.id) {
        mutableStateOf(if (pkg.price % 1.0 == 0.0) pkg.price.toInt().toString() else pkg.price.toString())
    }
    val canSubmit = ref.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0

    Dialog(onDismissRequest = onClose) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                Text("Confirm order", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${pkg.credits} diamonds — ${priceLabel(pkg.price)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))

                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NagadLogo()
                    Spacer(Modifier.width(10.dp))
                    Text(
                        nagad.ifBlank { "+8801XXXXXXXXX" },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(nagad))
                        Toast.makeText(context, "Nagad number copied", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Filled.ContentCopy, "Copy", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = ref,
                    onValueChange = { ref = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Sender last digits / TrxID") },
                    singleLine = true,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = amount,
                    onValueChange = { v -> amount = v.filter { it.isDigit() || it == '.' }.take(9) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Amount sent (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        vm.buyPackage(pkg.id, ref.trim(), amount.toDoubleOrNull() ?: 0.0)
                        onClose()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = canSubmit,
                ) { Text("Submit order") }
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
            }
        }
    }
}

@Composable
private fun NagadLogo() {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFFF6921E)).padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text("নগদ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

/* ============================== pending ============================== */

@Composable
private fun PendingDialog(vm: WifiViewModel, credit: CreditUi) {
    Dialog(onDismissRequest = { vm.closePending() }) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pending requests", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.openPending() }) {
                        Icon(Icons.Filled.Refresh, "Refresh", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Deposits", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                if (credit.orders.isEmpty()) {
                    Text("No orders yet.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    credit.orders.forEach { o ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(statusEmoji(o.status), fontSize = 16.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text("💎 ${o.credits} diamonds — ${priceLabel(o.price)}", fontWeight = FontWeight.SemiBold)
                                Text(statusLabel(o.status), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(12.dp))

                Text("WiFi requests", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                if (credit.wifiRequests.isEmpty()) {
                    Text("No WiFi requests yet.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    credit.wifiRequests.forEach { r ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(statusEmoji(r.status), fontSize = 16.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.ssid, fontWeight = FontWeight.SemiBold)
                                Text(statusLabel(r.status) + (if (r.status == "pending") " — +1 💎 on approval" else ""), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                TextButton(onClick = { vm.closePending() }, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
}

/* ============================== wifi detail (wp popup) ============================== */

@Composable
private fun WifiDetailDialog(vm: WifiViewModel, network: NetworkUi, unlocked: Boolean, credit: CreditUi) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val known = network.known
    val sec = shortSecurity(network.capabilities)
    var showAdd by remember { mutableStateOf(false) }
    var addPass by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { vm.closeNetwork() }) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (known != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (known != null) Icons.Filled.LockOpen else Icons.Filled.Wifi,
                            null,
                            tint = if (known != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(network.ssid, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(network.bssid, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Box(Modifier.size(8.dp).clip(CircleShape).background(signalColor(network.level)))
                    Spacer(Modifier.width(4.dp))
                    Text("${network.level} dBm", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AssistChip(onClick = {}, label = { Text(sec, fontSize = 11.sp) })
                    Spacer(Modifier.width(6.dp))
                    Text(bandLabel(network.frequency), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(14.dp))

                if (known != null) {
                    if (!unlocked) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🔒 Password locked", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Button(onClick = { vm.unlock(network.ssid) }, enabled = !credit.busy) {
                                Text("Unlock (1 💎)")
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Key, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp))
                            Text(known.password, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(known.password))
                                    Toast.makeText(context, "Password copied — choose the network and paste", Toast.LENGTH_LONG).show()
                                    WifiConnector.openWifiSettings(context)
                                },
                            ) {
                                Icon(Icons.Filled.Wifi, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Connect", fontSize = 13.sp)
                            }
                            OutlinedButton(onClick = {
                                clipboard.setText(AnnotatedString(known.password))
                                Toast.makeText(context, "Password copied", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy", fontSize = 13.sp)
                            }
                        }
                    }
                } else {
                    Text("No saved password yet — add one below.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(14.dp))

                if (!showAdd) {
                    OutlinedButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("➕ Add WiFi password")
                    }
                } else {
                    Text("Share the correct password for this network (+1 💎 on approval)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = addPass,
                        onValueChange = { addPass = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    if (addPass.isNotEmpty() && addPass.length < 8) {
                        Spacer(Modifier.height(4.dp))
                        Text("Password must be at least 8 characters", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { vm.submitWifi(network.ssid, network.bssid, addPass, shortSecurity(network.capabilities)) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = addPass.length >= 8 && !credit.busy,
                    ) { Text("Submit for approval") }
                }
                if (credit.wifiMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(credit.wifiMsg, fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                }

                Spacer(Modifier.height(10.dp))
                TextButton(onClick = { vm.openReport(network.ssid) }, modifier = Modifier.fillMaxWidth()) {
                    Text("⚠️ Report this network")
                }
                if (credit.reportMsg != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(credit.reportMsg, fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                }

                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { vm.closeNetwork() }, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
}

/* ============================== report ============================== */

@Composable
private fun ReportDialog(vm: WifiViewModel, credit: CreditUi) {
    val reasons = listOf("Password wrong", "Password changed", "Low speed", "No connection", "Other")
    Dialog(onDismissRequest = { vm.closeReport() }) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(20.dp)) {
                Text("Report network", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("What's the problem with this network?", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                reasons.forEach { r ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { vm.submitReport(r) }.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(r, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Text("›", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { vm.closeReport() }, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
            }
        }
    }
}

/* ============================== no balance ============================== */

@Composable
private fun NoBalanceDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Box(Modifier.fillMaxSize().padding(bottom = 70.dp), contentAlignment = Alignment.BottomCenter) {
            Text(
                "ব্যালেন্স নাই",
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            )
        }
    }
    LaunchedEffect(Unit) {
        delay(2000)
        onDismiss()
    }
}

/* ============================== network card ============================== */

@Composable
private fun NetworkCard(network: NetworkUi, onClick: () -> Unit) {
    val known = network.known
    val sec = shortSecurity(network.capabilities)

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (known != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface
        ),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (known != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (known != null) Icons.Filled.LockOpen else Icons.Filled.Wifi,
                    null,
                    tint = if (known != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(network.ssid, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(signalColor(network.level)))
                    Spacer(Modifier.width(4.dp))
                    Text("${network.level} dBm", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(3.dp))
                Text(network.bssid, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AssistChip(onClick = {}, label = { Text(sec, fontSize = 11.sp) })
                    Spacer(Modifier.width(6.dp))
                    Text(bandLabel(network.frequency), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (known != null) {
                        Spacer(Modifier.width(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(3.dp))
                            Text("Saved", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/* ============================== misc screens ============================== */

@Composable
private fun UpdateScreen(vm: WifiViewModel, update: UpdateUi) {
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceVariant)))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text("⬇️", fontSize = 34.sp)
            }
            Spacer(Modifier.height(16.dp))
            Text("Update required", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Version ${update.versionName.ifBlank { "new" }} is available. You must update to continue.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))

            when {
                update.error != null -> {
                    Text(update.error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { vm.downloadUpdate() }, modifier = Modifier.fillMaxWidth()) { Text("Retry") }
                }
                update.progress == null -> {
                    Button(onClick = { vm.downloadUpdate() }, modifier = Modifier.fillMaxWidth()) { Text("Download & Install") }
                }
                update.progress != null && !update.done -> {
                    LinearProgressIndicator(progress = { update.progress ?: 0f }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${((update.progress ?: 0f) * 100).toInt()}% downloaded",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                update.done -> {
                    Text("✅ Download complete", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { vm.installUpdate() }, modifier = Modifier.fillMaxWidth()) { Text("Install") }
                }
            }
        }
    }
}

@Composable
private fun PermissionScreen(onGrant: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Wifi, null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Text("Find Wi-Fi around you", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("WiFi Key needs location access to scan and show nearby network names.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
            Button(onClick = onGrant) {
                Icon(Icons.Filled.LocationOn, null)
                Spacer(Modifier.width(8.dp))
                Text("Allow location & scan")
            }
        }
    }
}

@Composable
private fun LocationOffScreen(onEnable: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.LocationOff, null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(16.dp))
            Text("Location services are off", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Turn on Location to scan Wi-Fi networks near you.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
            Button(onClick = onEnable) { Text("Turn on Location") }
        }
    }
}

@Composable
private fun WifiOffBanner(pad: PaddingValues) {
    Box(Modifier.fillMaxSize().padding(pad).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.WifiOff, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Text("Wi-Fi is off", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Enable Wi-Fi to scan nearby networks.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyHint() {
    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Wifi, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text("Scanning for networks…", style = MaterialTheme.typography.titleMedium)
            Text("Pull down to refresh", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

@Composable
private fun PatchDialog(count: Int, onUpdate: () -> Unit, onLater: () -> Unit) {
    AlertDialog(
        onDismissRequest = onLater,
        icon = { Icon(Icons.Filled.Refresh, null) },
        title = { Text("Patch update found") },
        text = { Text("$count new or updated network${if (count == 1) "" else "s"} available. Update now?") },
        confirmButton = { Button(onClick = onUpdate) { Text("Update") } },
        dismissButton = { TextButton(onClick = onLater) { Text("Later") } },
    )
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
    level >= -60 -> Color(0xFF34D399)
    level >= -75 -> Color(0xFFFBBF24)
    else -> Color(0xFFF87171)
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
