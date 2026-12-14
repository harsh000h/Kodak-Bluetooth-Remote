package com.example.kodakremote.ui

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kodakremote.bluetooth.*
import com.example.kodakremote.network.DiscoveredTv
import com.example.kodakremote.network.NetworkConnectionState
import com.example.kodakremote.network.TransportMode
import com.example.kodakremote.ui.components.*
import com.example.kodakremote.ui.theme.*
import com.example.kodakremote.viewmodel.RemoteViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteScreen(viewModel: RemoteViewModel = viewModel()) {
    val transportMode by viewModel.transportMode.collectAsState()
    val btState by viewModel.connectionState.collectAsState()
    val pairedDevices by viewModel.pairedDevices.collectAsState()
    val discoveredBtDevices by viewModel.discoveredBluetoothDevices.collectAsState()
    val networkState by viewModel.networkState.collectAsState()

    var showKeyboard by remember { mutableStateOf(false) }
    var showDisconnectDialog by remember { mutableStateOf(false) }
    var showDevicePicker by remember { mutableStateOf(false) }
    var manualIp by remember { mutableStateOf("") }
    var showPinDialog by remember { mutableStateOf(false) }
    var pairingIp by remember { mutableStateOf("") }
    var pairingPin by remember { mutableStateOf("") }

    val isConnected = when (transportMode) {
        TransportMode.BLUETOOTH -> btState is HidConnectionState.Connected
        TransportMode.WIFI_HOTSPOT -> networkState is NetworkConnectionState.Connected
    }

    KodakRemoteTheme {
        Scaffold(
            containerColor = Background,
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top section: Status Pill & Mode Toggle
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(transportMode, btState, networkState)
                        IconButton(onClick = {
                            when {
                                isConnected -> showDisconnectDialog = true
                                else -> {
                                    if (transportMode == TransportMode.BLUETOOTH) {
                                        viewModel.refreshPairedDevices()
                                    }
                                    showDevicePicker = true
                                }
                            }
                        }) {
                            Icon(
                                imageVector = if (transportMode == TransportMode.BLUETOOTH) Icons.Filled.Bluetooth else Icons.Filled.Wifi,
                                contentDescription = "Connection options",
                                tint = if (isConnected) Accent else OnSurface
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Segmented Mode Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Surface),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (transportMode == TransportMode.BLUETOOTH) SurfaceHigh else Surface)
                                .clickable { viewModel.setTransportMode(TransportMode.BLUETOOTH) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Bluetooth",
                                color = if (transportMode == TransportMode.BLUETOOTH) Accent else OnSurfaceMuted,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (transportMode == TransportMode.WIFI_HOTSPOT) SurfaceHigh else Surface)
                                .clickable { viewModel.setTransportMode(TransportMode.WIFI_HOTSPOT) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Wi-Fi / Hotspot",
                                color = if (transportMode == TransportMode.WIFI_HOTSPOT) Accent else OnSurfaceMuted,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    if (transportMode == TransportMode.WIFI_HOTSPOT) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Turn on Hotspot → connect TV to phone Hotspot → Scan",
                            color = OnSurfaceMuted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }

                if (btState is HidConnectionState.MissingPermissions && transportMode == TransportMode.BLUETOOTH) {
                    Surface(
                        color = Danger.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, null, tint = Danger)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Bluetooth permission required. Grant in Settings.",
                                color = Danger,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                // Quick Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    RemoteIconButton(icon = Icons.Filled.PowerSettingsNew, contentDescription = "Power", enabled = isConnected) { viewModel.sendKey(HidKey.POWER) }
                    @Suppress("DEPRECATION")
                    RemoteIconButton(icon = Icons.Filled.VolumeOff, contentDescription = "Mute", enabled = isConnected) { viewModel.sendKey(HidKey.MUTE) }
                }

                // D-Pad
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    DPad(enabled = isConnected, onDirection = { viewModel.sendKey(it) })
                }

                // Nav Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    NavButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", enabled = isConnected) { viewModel.sendBack() }
                    Spacer(modifier = Modifier.width(32.dp))
                    NavButton(Icons.Filled.Home, "Home", enabled = isConnected) { viewModel.sendKey(HidKey.HOME) }
                    Spacer(modifier = Modifier.width(32.dp))
                    NavButton(Icons.Filled.MoreVert, "Menu", enabled = isConnected) { viewModel.sendKey(HidKey.MENU) }
                }

                // Bottom Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VolumeRocker(
                        enabled = isConnected,
                        onVolumeUp = { viewModel.sendKey(HidKey.VOLUME_UP) },
                        onVolumeDown = { viewModel.sendKey(HidKey.VOLUME_DOWN) },
                        onVolumeUpRelease = { viewModel.sendConsumerKeyUp() },
                        onVolumeDownRelease = { viewModel.sendConsumerKeyUp() }
                    )
                    PlayPauseButton(enabled = isConnected) { viewModel.sendKey(HidKey.PLAY_PAUSE) }
                    RemoteIconButton(icon = Icons.Filled.Keyboard, contentDescription = "Open keyboard", enabled = isConnected) { showKeyboard = true }
                }
            }

            if (showDevicePicker) {
                ModalBottomSheet(
                    onDismissRequest = {
                        if (transportMode == TransportMode.BLUETOOTH) viewModel.stopBluetoothDiscovery()
                        showDevicePicker = false
                    },
                    containerColor = Surface
                ) {
                    Column(Modifier.padding(24.dp).fillMaxWidth()) {
                        Text(
                            if (transportMode == TransportMode.BLUETOOTH) "Connect Bluetooth TV" else "Connect Wi-Fi / Hotspot TV",
                            style = MaterialTheme.typography.titleLarge,
                            color = OnSurface
                        )
                        Spacer(Modifier.height(16.dp))

                        if (transportMode == TransportMode.BLUETOOTH) {
                            Text("Paired Devices", style = MaterialTheme.typography.titleMedium, color = Accent)
                            Spacer(Modifier.height(8.dp))
                            if (pairedDevices.isEmpty()) {
                                Text("No paired devices found.", color = OnSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
                            } else {
                                pairedDevices.forEach { device ->
                                    BluetoothDeviceRow(device, "Connect") {
                                        viewModel.connect(device)
                                        showDevicePicker = false
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Nearby Devices", style = MaterialTheme.typography.titleMedium, color = Accent)
                                TextButton(onClick = { viewModel.startBluetoothDiscovery() }) {
                                    Text("Scan", color = Accent)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (discoveredBtDevices.isEmpty()) {
                                Text("Tap Scan to find nearby unpaired TVs.", color = OnSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
                            } else {
                                discoveredBtDevices.forEach { device ->
                                    BluetoothDeviceRow(device, "Pair & Connect") {
                                        viewModel.connect(device)
                                        showDevicePicker = false
                                    }
                                }
                            }
                        } else {
                            // Wi-Fi / Hotspot connection UI
                            Button(
                                onClick = { viewModel.scanWifiTvs() },
                                colors = ButtonDefaults.buttonColors(containerColor = AccentMuted),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Scan Wi-Fi / Hotspot Network", color = Accent)
                            }

                            Spacer(Modifier.height(16.dp))

                            when (networkState) {
                                is NetworkConnectionState.Scanning -> {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Accent)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Scanning subnet for Android TV / ADB...", color = OnSurfaceMuted)
                                }
                                is NetworkConnectionState.TvFound -> {
                                    val list = (networkState as NetworkConnectionState.TvFound).list
                                    Text("Discovered TVs:", color = OnSurface, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(8.dp))
                                    list.forEach { tv ->
                                        Surface(
                                            color = SurfaceHigh,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                                .clickable {
                                                    if (tv.protocol == "AndroidTVRemote") {
                                                        pairingIp = tv.ip
                                                        viewModel.pairWifiTv(tv.ip) { msg ->
                                                            showPinDialog = true
                                                        }
                                                    } else {
                                                        viewModel.connectWifiTv(tv.ip, tv.protocol)
                                                    }
                                                    showDevicePicker = false
                                                }
                                        ) {
                                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Filled.Tv, null, tint = Accent)
                                                Spacer(Modifier.width(12.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(tv.name, color = OnSurface, style = MaterialTheme.typography.titleMedium)
                                                    Text("${tv.ip}:${tv.port} (${tv.protocol})", color = OnSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
                                                }
                                                Text("Connect", color = Accent)
                                            }
                                        }
                                    }
                                }
                                is NetworkConnectionState.Error -> {
                                    Text("Error: ${(networkState as NetworkConnectionState.Error).msg}", color = Danger)
                                }
                                else -> {}
                            }

                            Spacer(Modifier.height(24.dp))
                            Text("Manual TV IP Address", color = OnSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = manualIp,
                                onValueChange = { manualIp = it },
                                label = { Text("TV IP (e.g. 192.168.43.10)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Accent,
                                    unfocusedBorderColor = Outline,
                                    focusedLabelColor = Accent,
                                    cursorColor = Accent
                                )
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    if (manualIp.isNotBlank()) {
                                        pairingIp = manualIp.trim()
                                        viewModel.pairWifiTv(pairingIp) {
                                            showPinDialog = true
                                        }
                                        showDevicePicker = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Accent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Pair & Connect via Wi-Fi", color = Background)
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }

            if (showPinDialog) {
                AlertDialog(
                    onDismissRequest = { showPinDialog = false },
                    title = { Text("Enter TV Pairing PIN", color = OnSurface) },
                    text = {
                        Column {
                            Text("Check your TV screen for the 6-digit pairing code.", color = OnSurfaceMuted)
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = pairingPin,
                                onValueChange = { pairingPin = it },
                                label = { Text("6-digit PIN") },
                                singleLine = true
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.submitWifiPairingPin(pairingIp, pairingPin)
                            showPinDialog = false
                        }) {
                            Text("Pair", color = Accent)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showPinDialog = false }) {
                            Text("Cancel", color = OnSurfaceMuted)
                        }
                    },
                    containerColor = Surface
                )
            }

            if (showKeyboard) {
                KeyboardSheet(
                    onDismiss = { showKeyboard = false },
                    onChar = { viewModel.sendTextChar(it) },
                    onBackspace = { viewModel.sendBackspace() },
                    onEnter = { viewModel.sendEnter() },
                    onBack = { viewModel.sendBack() }
                )
            }

            if (showDisconnectDialog) {
                AlertDialog(
                    onDismissRequest = { showDisconnectDialog = false },
                    title = { Text("Disconnect from TV?", color = OnSurface) },
                    text = { Text("The remote will stop working until you reconnect.", color = OnSurfaceMuted) },
                    confirmButton = {
                        TextButton(onClick = { viewModel.disconnect(); showDisconnectDialog = false }) { Text("Disconnect", color = Danger) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDisconnectDialog = false }) { Text("Cancel", color = OnSurface) }
                    },
                    containerColor = Surface
                )
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun BluetoothDeviceRow(device: BluetoothDevice, actionLabel: String, onClick: () -> Unit) {
    Surface(
        color = SurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Bluetooth, null, tint = OnSurface)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(device.name ?: "Unknown Device", color = OnSurface, style = MaterialTheme.typography.titleMedium)
                Text(device.address, color = OnSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
            }
            Text(actionLabel, color = Accent, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun StatusPill(mode: TransportMode, btState: HidConnectionState, netState: NetworkConnectionState) {
    val isConnected = when (mode) {
        TransportMode.BLUETOOTH -> btState is HidConnectionState.Connected
        TransportMode.WIFI_HOTSPOT -> netState is NetworkConnectionState.Connected
    }
    val isConnecting = when (mode) {
        TransportMode.BLUETOOTH -> btState is HidConnectionState.Connecting
        TransportMode.WIFI_HOTSPOT -> netState is NetworkConnectionState.Scanning || netState is NetworkConnectionState.Pairing
    }

    val bgColor = if (isConnected) AccentMuted else Surface
    val textColor = if (isConnected) Accent else OnSurfaceMuted
    val text = when (mode) {
        TransportMode.BLUETOOTH -> when (btState) {
            is HidConnectionState.Connected -> "BT Connected"
            is HidConnectionState.Connecting -> "Connecting…"
            is HidConnectionState.MissingPermissions -> "No BT Permission"
            else -> "BT Disconnected"
        }
        TransportMode.WIFI_HOTSPOT -> when (netState) {
            is NetworkConnectionState.Connected -> "Wi-Fi Connected (${netState.host})"
            is NetworkConnectionState.Scanning -> "Scanning Wi-Fi…"
            is NetworkConnectionState.Pairing -> "Pairing PIN required"
            is NetworkConnectionState.TvFound -> "TV Found"
            is NetworkConnectionState.Error -> "Wi-Fi Error"
            else -> "Wi-Fi Disconnected"
        }
    }

    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(bgColor)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isConnecting) {
            val infiniteTransition = rememberInfiniteTransition(label = "pulse")
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.4f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                label = "alpha"
            )
            Box(Modifier.size(8.dp).clip(CircleShape).background(Accent.copy(alpha = alpha)))
            Spacer(Modifier.width(8.dp))
        } else if (isConnected) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Accent))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelSmall, color = textColor)
    }
}

@Composable
fun RemoteIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String, enabled: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.95f else 1f, tween(70), label = "scale")

    Box(
        modifier = Modifier
            .size(56.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .scale(scale)
            .clip(CircleShape)
            .background(if (isPressed && enabled) SurfaceHigh else Surface)
            .then(
                if (enabled) Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    }
                ) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = OnSurface)
    }
}

@Composable
fun NavButton(icon: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String, enabled: Boolean, onClick: () -> Unit) {
    RemoteIconButton(icon, contentDescription, enabled, onClick)
}

@Composable
fun PlayPauseButton(enabled: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.95f else 1f, tween(70), label = "scale")

    Box(
        modifier = Modifier
            .size(64.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .scale(scale)
            .clip(CircleShape)
            .background(SurfaceHigh)
            .then(
                if (enabled) Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    }
                ) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.PlayArrow, "Play or pause", tint = Accent, modifier = Modifier.size(32.dp))
    }
}

@Composable
fun VolumeRocker(enabled: Boolean, onVolumeUp: () -> Unit, onVolumeDown: () -> Unit, onVolumeUpRelease: () -> Unit, onVolumeDownRelease: () -> Unit) {
    Column(
        modifier = Modifier
            .width(56.dp)
            .height(96.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(50))
            .background(Surface)
    ) {
        HoldableVolumeButton(Modifier.weight(1f).fillMaxWidth(), "Volume up", enabled, onVolumeUp, onVolumeUpRelease)
        HorizontalDivider(color = Outline)
        HoldableVolumeButton(Modifier.weight(1f).fillMaxWidth(), "Volume down", enabled, onVolumeDown, onVolumeDownRelease)
    }
}

@Composable
fun HoldableVolumeButton(modifier: Modifier, desc: String, enabled: Boolean, onDown: () -> Unit, onUp: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .background(if (isPressed && enabled) SurfaceHigh else androidx.compose.ui.graphics.Color.Transparent)
            .then(
                if (enabled) Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val job = scope.launch {
                            onDown()
                            while (true) {
                                delay(120)
                                onDown()
                            }
                        }
                        waitForUpOrCancellation()
                        job.cancel()
                        onUp()
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (desc == "Volume up") {
            Icon(Icons.Filled.Add, desc, tint = OnSurface)
        } else {
            Text("−", color = OnSurface, style = MaterialTheme.typography.titleLarge,
                 modifier = Modifier.semantics { contentDescription = "Volume down" })
        }
    }
}
