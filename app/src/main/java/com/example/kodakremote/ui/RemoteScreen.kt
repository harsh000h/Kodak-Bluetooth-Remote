package com.example.kodakremote.ui

import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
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
import com.example.kodakremote.network.TransportMode
import com.example.kodakremote.ir.IrBrand
import com.example.kodakremote.ir.TvCommand
import com.example.kodakremote.ui.components.*
import com.example.kodakremote.ui.theme.*
import com.example.kodakremote.viewmodel.RemoteViewModel
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteScreen(viewModel: RemoteViewModel = viewModel()) {
    val transportMode by viewModel.transportMode.collectAsState()
    val btState by viewModel.connectionState.collectAsState()
    val pairedDevices by viewModel.pairedDevices.collectAsState()
    val discoveredBtDevices by viewModel.discoveredBluetoothDevices.collectAsState()
    val irAvailable by viewModel.irAvailable.collectAsState()
    val selectedIrBrand by viewModel.selectedIrBrand.collectAsState()

    var showKeyboard by remember { mutableStateOf(false) }
    var showDisconnectDialog by remember { mutableStateOf(false) }
    var showDevicePicker by remember { mutableStateOf(false) }
    var showIrBrandPicker by remember { mutableStateOf(false) }
    var showWizardDialog by remember { mutableStateOf(false) }
    var isTrackpadMode by remember { mutableStateOf(false) }

    LaunchedEffect(btState) {
        if (btState is HidConnectionState.Error) {
            showWizardDialog = true
        }
    }

    val isConnected = when (transportMode) {
        TransportMode.BLUETOOTH -> btState is HidConnectionState.Connected
        TransportMode.IR_BLASTER -> irAvailable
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
                    .safeDrawingPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top section: Status Pill & Mode Toggle
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.example.kodakremote.R.drawable.ic_remote_logo),
                                contentDescription = "App logo",
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Box(modifier = Modifier.clickable { showWizardDialog = true }) {
                                StatusPill(transportMode, btState, irAvailable, selectedIrBrand)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { showWizardDialog = true }) {
                                Icon(Icons.AutoMirrored.Filled.Help, contentDescription = "Setup Wizard", tint = OnSurfaceMuted)
                            }
                            IconButton(onClick = {
                                when (transportMode) {
                                    TransportMode.IR_BLASTER -> showIrBrandPicker = true
                                    TransportMode.BLUETOOTH -> {
                                        if (isConnected) showDisconnectDialog = true
                                        else {
                                            viewModel.refreshPairedDevices()
                                            showDevicePicker = true
                                        }
                                    }
                                }
                            }) {
                                Icon(
                                    imageVector = when (transportMode) {
                                        TransportMode.IR_BLASTER -> Icons.Filled.SettingsRemote
                                        TransportMode.BLUETOOTH -> Icons.Filled.Bluetooth
                                    },
                                    contentDescription = "Connection options",
                                    tint = if (isConnected || transportMode == TransportMode.IR_BLASTER) Accent else OnSurface
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Segmented Mode Toggle (2-tab pill)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Surface),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (transportMode == TransportMode.BLUETOOTH) AccentMuted else Surface)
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
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (transportMode == TransportMode.IR_BLASTER) AccentMuted else Surface)
                                .clickable { viewModel.setTransportMode(TransportMode.IR_BLASTER) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "IR Blaster",
                                color = if (transportMode == TransportMode.IR_BLASTER) Accent else OnSurfaceMuted,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    if (transportMode == TransportMode.IR_BLASTER) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (irAvailable) "Point phone IR blaster at TV. Tap brand icon above to change brand." else "No hardware IR emitter found on this device.",
                            color = if (irAvailable) OnSurfaceMuted else Danger,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }

                // Error Banner if in error state
                val errorMsg = when {
                    transportMode == TransportMode.BLUETOOTH && btState is HidConnectionState.Error -> (btState as HidConnectionState.Error).msg
                    else -> null
                }
                var showErrorDialog by remember { mutableStateOf(false) }
                if (errorMsg != null) {
                    Surface(
                        color = Danger.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Warning, null, tint = Danger, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = errorMsg.take(50) + if (errorMsg.length > 50) "…" else "",
                                color = Danger,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(4.dp))
                            TextButton(onClick = { showErrorDialog = true }) {
                                Text("Details", color = Accent, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    if (showErrorDialog) {
                        AlertDialog(
                            onDismissRequest = { showErrorDialog = false },
                            title = { Text("Connection Error Details", color = OnSurface) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(errorMsg, color = OnSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Tip: Bluetooth mode is fully functional with paired TVs.", color = Accent, style = MaterialTheme.typography.bodySmall)
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = { showErrorDialog = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = Accent)
                                ) {
                                    Text("Close", color = Background)
                                }
                            },
                            containerColor = Surface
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

                // App Shortcuts Row
                AppShortcutsRow(enabled = isConnected) { appName ->
                    viewModel.sendKey(HidKey.HOME)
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

                // Center D-Pad / Trackpad Toggle & Overlay
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Surface),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (!isTrackpadMode) AccentMuted else Surface)
                                .clickable { isTrackpadMode = false }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("D-Pad", color = if (!isTrackpadMode) Accent else OnSurfaceMuted, style = MaterialTheme.typography.labelSmall)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isTrackpadMode) AccentMuted else Surface)
                                .clickable { isTrackpadMode = true }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Trackpad", color = if (isTrackpadMode) Accent else OnSurfaceMuted, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isTrackpadMode) {
                            TrackpadOverlay(
                                enabled = isConnected,
                                onDirection = { viewModel.sendKey(it) },
                                onOk = { viewModel.sendKey(HidKey.ENTER) },
                                onBack = { viewModel.sendBack() },
                                onHome = { viewModel.sendKey(HidKey.HOME) }
                            )
                        } else {
                            TactileDPad(enabled = isConnected, onDirection = { viewModel.sendKey(it) }, onOk = { viewModel.sendKey(HidKey.ENTER) })
                        }
                    }
                }

                // Nav Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    NavButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", enabled = isConnected) { viewModel.sendBack() }
                    Spacer(modifier = Modifier.width(24.dp))
                    NavButton(Icons.Filled.Home, "Home", enabled = isConnected) { viewModel.sendKey(HidKey.HOME) }
                    Spacer(modifier = Modifier.width(24.dp))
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
                        viewModel.stopBluetoothDiscovery()
                        showDevicePicker = false
                    },
                    containerColor = Surface,
                    shape = RoundedCornerStorageHelper.topRoundedCornerShape(28.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                            .navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Connect Bluetooth TV", style = MaterialTheme.typography.titleLarge, color = OnSurface)
                            IconButton(onClick = { showDevicePicker = false }) {
                                Icon(Icons.Filled.Close, "Close", tint = OnSurfaceMuted)
                            }
                        }
                        Spacer(Modifier.height(16.dp))

                        LaunchedEffect(Unit) {
                            viewModel.startBluetoothDiscovery()
                        }
                        var showAudioDevices by remember { mutableStateOf(false) }

                        // 1. Nearby Discovered Devices / Scan (TOP)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Nearby Discovered Devices", style = MaterialTheme.typography.titleMedium, color = Accent)
                            Button(
                                onClick = { viewModel.startBluetoothDiscovery() },
                                colors = ButtonDefaults.buttonColors(containerColor = AccentMuted),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Search, null, tint = Accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan for TVs", color = Accent)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Put your Android/Google TV in Bluetooth pairing mode: TV Settings → Remotes & Accessories → Add accessory, then tap Scan.", color = OnSurfaceMuted, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        if (discoveredBtDevices.isEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = Accent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Text("Scanning for nearby devices (9s timeout)...", color = OnSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
                            }
                        } else {
                            discoveredBtDevices.forEach { device ->
                                BluetoothDeviceRow(device, "Pair & Connect") {
                                    viewModel.connect(device)
                                    showDevicePicker = false
                                }
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        // 2. Paired Devices (with Audio Filter/Collapse)
                        Text("Paired Devices", style = MaterialTheme.typography.titleMedium, color = OnSurface)
                        Spacer(Modifier.height(8.dp))
                        val nonAudioPaired = pairedDevices.filter { it.bluetoothClass?.majorDeviceClass != BluetoothClass.Device.Major.AUDIO_VIDEO }
                        val audioPaired = pairedDevices.filter { it.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO }

                        if (nonAudioPaired.isEmpty() && audioPaired.isEmpty()) {
                            Text("No paired devices found.", color = OnSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
                        } else {
                            nonAudioPaired.forEach { device ->
                                BluetoothDeviceRow(device, "Connect") {
                                    viewModel.connect(device)
                                    showDevicePicker = false
                                }
                            }
                            if (audioPaired.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    color = SurfaceHigh,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().clickable { showAudioDevices = !showAudioDevices }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Audio devices (${audioPaired.size}) — cannot be used as TV remote", color = OnSurfaceMuted, style = MaterialTheme.typography.bodySmall)
                                        Icon(if (showAudioDevices) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = OnSurfaceMuted)
                                    }
                                }
                                if (showAudioDevices) {
                                    Spacer(Modifier.height(4.dp))
                                    audioPaired.forEach { device ->
                                        BluetoothDeviceRow(device, "Audio") {
                                            viewModel.connect(device)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showIrBrandPicker) {
                ModalBottomSheet(
                    onDismissRequest = { showIrBrandPicker = false },
                    containerColor = Surface,
                    shape = RoundedCornerStorageHelper.topRoundedCornerShape(28.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                            .navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Select IR TV Brand", style = MaterialTheme.typography.titleLarge, color = OnSurface)
                            IconButton(onClick = { showIrBrandPicker = false }) {
                                Icon(Icons.Filled.Close, "Close", tint = OnSurfaceMuted)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(IrBrand.values()) { brand ->
                                Surface(
                                    color = if (selectedIrBrand == brand) AccentMuted else SurfaceHigh,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        viewModel.setIrBrand(brand)
                                        showIrBrandPicker = false
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(brand.displayName, color = if (selectedIrBrand == brand) Accent else OnSurface, style = MaterialTheme.typography.titleMedium)
                                        if (selectedIrBrand == brand) {
                                            Icon(Icons.Filled.Check, null, tint = Accent)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }

            if (showWizardDialog) {
                SetupWizardSheet(initialMode = transportMode, onDismiss = { showWizardDialog = false })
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
                        Button(
                            onClick = { viewModel.disconnect(); showDisconnectDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = Danger)
                        ) {
                            Text("Disconnect", color = OnSurface)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDisconnectDialog = false }) {
                            Text("Cancel", color = OnSurface)
                        }
                    },
                    containerColor = Surface
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupWizardSheet(initialMode: TransportMode, onDismiss: () -> Unit) {
    var selectedTab by remember { mutableStateOf(initialMode) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        shape = RoundedCornerStorageHelper.topRoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Setup & Troubleshooting Wizard", style = MaterialTheme.typography.titleLarge, color = OnSurface)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, "Close", tint = OnSurfaceMuted)
                }
            }
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(SurfaceHigh),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selectedTab == TransportMode.BLUETOOTH) AccentMuted else SurfaceHigh)
                        .clickable { selectedTab = TransportMode.BLUETOOTH },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Bluetooth", color = if (selectedTab == TransportMode.BLUETOOTH) Accent else OnSurfaceMuted, style = MaterialTheme.typography.labelSmall)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selectedTab == TransportMode.IR_BLASTER) AccentMuted else SurfaceHigh)
                        .clickable { selectedTab = TransportMode.IR_BLASTER },
                    contentAlignment = Alignment.Center
                ) {
                    Text("IR Blaster", color = if (selectedTab == TransportMode.IR_BLASTER) Accent else OnSurfaceMuted, style = MaterialTheme.typography.labelSmall)
                }
            }

            Spacer(Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.heightIn(max = 350.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    TransportMode.BLUETOOTH -> {
                        item { WizardStep(1, "TV Pairing Mode", "Put your TV in Bluetooth pairing mode via TV Settings → Remotes & Accessories → Add accessory.") }
                        item { WizardStep(2, "Audio Devices Warning", "TWS earbuds, Airdopes, and Bluetooth speakers are audio devices, not TVs, and cannot accept HID keyboard commands. Use IR mode for them.") }
                        item { WizardStep(3, "Connection Timeout", "If pairing hangs on 'Connecting...', ensure the TV is already paired in system Bluetooth settings before tapping Connect.") }
                    }
                    TransportMode.IR_BLASTER -> {
                        item { WizardStep(1, "Hardware IR Emitter", "Your phone must have a built-in infrared (IR) blaster on the top edge. Phones without an IR emitter cannot use IR mode.") }
                        item { WizardStep(2, "Select Brand", "Tap the settings icon next to the brand name to choose your TV brand (Generic, Samsung, LG, Sony, etc.).") }
                        item { WizardStep(3, "Test Power", "Point the top edge of your phone directly at the TV IR receiver and test Power or channel buttons.") }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun WizardStep(number: Int, title: String, desc: String) {
    Surface(
        color = SurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Surface(
                color = AccentMuted,
                shape = CircleShape,
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("$number", color = Accent, style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = OnSurface, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(desc, color = OnSurfaceMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun TactileDPad(enabled: Boolean, onDirection: (HidKey) -> Unit, onOk: () -> Unit) {
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .size(220.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(CircleShape)
            .background(Surface),
        contentAlignment = Alignment.Center
    ) {
        // Up
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            PressableZone(enabled = enabled, onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onDirection(HidKey.UP) }) {
                Icon(Icons.Filled.KeyboardArrowUp, "Up", tint = OnSurface, modifier = Modifier.size(36.dp))
            }
        }
        // Down
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            PressableZone(enabled = enabled, onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onDirection(HidKey.DOWN) }) {
                Icon(Icons.Filled.KeyboardArrowDown, "Down", tint = OnSurface, modifier = Modifier.size(36.dp))
            }
        }
        // Left
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            PressableZone(enabled = enabled, onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onDirection(HidKey.LEFT) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Left", tint = OnSurface, modifier = Modifier.size(36.dp))
            }
        }
        // Right
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            PressableZone(enabled = enabled, onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onDirection(HidKey.RIGHT) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Right", tint = OnSurface, modifier = Modifier.size(36.dp))
            }
        }

        // Center OK
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(if (isPressed) 0.94f else 1f, tween(70), label = "scale")

        Box(
            modifier = Modifier
                .size(76.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(AccentMuted)
                .then(
                    if (enabled) Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOk()
                        }
                    ) else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Text("OK", color = Accent, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun PressableZone(enabled: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.94f else 1f, tween(70), label = "scale")

    Box(
        modifier = Modifier
            .size(52.dp)
            .scale(scale)
            .clip(CircleShape)
            .then(
                if (enabled) Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@SuppressLint("MissingPermission")
@Composable
fun BluetoothDeviceRow(device: BluetoothDevice, actionLabel: String, onClick: () -> Unit) {
    val isAudio = device.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO
    Surface(
        color = if (isAudio) SurfaceHigh.copy(alpha = 0.5f) else SurfaceHigh,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isAudio) Icons.Filled.Headphones else Icons.Filled.Bluetooth,
                null,
                tint = if (isAudio) OnSurfaceMuted else OnSurface
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(device.name ?: "Unknown Device", color = if (isAudio) OnSurfaceMuted else OnSurface, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (isAudio) "Audio device (cannot connect HID)" else device.address,
                    color = if (isAudio) Danger else OnSurfaceMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Text(if (isAudio) "Audio" else actionLabel, color = if (isAudio) Danger else Accent, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun StatusPill(mode: TransportMode, btState: HidConnectionState, irAvailable: Boolean, irBrand: IrBrand) {
    val isConnected = when (mode) {
        TransportMode.BLUETOOTH -> btState is HidConnectionState.Connected
        TransportMode.IR_BLASTER -> irAvailable
    }
    val isConnecting = when (mode) {
        TransportMode.BLUETOOTH -> btState is HidConnectionState.Connecting
        TransportMode.IR_BLASTER -> false
    }

    val bgColor = if (isConnected) AccentMuted else Surface
    val textColor = if (isConnected) Accent else OnSurfaceMuted
    val text = when (mode) {
        TransportMode.BLUETOOTH -> when (btState) {
            is HidConnectionState.Connected -> "BT Connected"
            is HidConnectionState.Connecting -> "Connecting…"
            is HidConnectionState.MissingPermissions -> "No BT Permission"
            is HidConnectionState.Error -> "BT Error: ${(btState as HidConnectionState.Error).msg.take(24)}…"
            else -> "BT Disconnected"
        }
        TransportMode.IR_BLASTER -> if (irAvailable) "IR Ready • ${irBrand.displayName}" else "No IR Emitter"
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
    val scale by animateFloatAsState(if (isPressed) 0.94f else 1f, tween(70), label = "scale")

    Box(
        modifier = Modifier
            .size(52.dp)
            .alpha(if (enabled) 1f else 0.35f)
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
    val scale by animateFloatAsState(if (isPressed) 0.94f else 1f, tween(70), label = "scale")

    Box(
        modifier = Modifier
            .size(60.dp)
            .alpha(if (enabled) 1f else 0.35f)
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
        Icon(Icons.Filled.PlayArrow, "Play or pause", tint = Accent, modifier = Modifier.size(28.dp))
    }
}

@Composable
fun VolumeRocker(enabled: Boolean, onVolumeUp: () -> Unit, onVolumeDown: () -> Unit, onVolumeUpRelease: () -> Unit, onVolumeDownRelease: () -> Unit) {
    Column(
        modifier = Modifier
            .width(52.dp)
            .height(88.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(RoundedCornerShape(24.dp))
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

@Composable
fun TrackpadOverlay(enabled: Boolean, onDirection: (HidKey) -> Unit, onOk: () -> Unit, onBack: () -> Unit, onHome: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(220.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(RoundedCornerShape(32.dp))
            .background(Surface)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOk()
                    },
                    onDoubleTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onHome()
                    },
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onBack()
                    }
                )
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                var accumulatedX = 0f
                var accumulatedY = 0f
                val threshold = 50f
                awaitEachGesture {
                    val down = awaitFirstDown()
                    accumulatedX = 0f
                    accumulatedY = 0f
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        val delta = change.position - change.previousPosition
                        accumulatedX += delta.x
                        accumulatedY += delta.y
                        if (kotlin.math.abs(accumulatedX) > threshold) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (accumulatedX > 0) onDirection(HidKey.RIGHT) else onDirection(HidKey.LEFT)
                            accumulatedX = 0f
                            change.consume()
                        } else if (kotlin.math.abs(accumulatedY) > threshold) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (accumulatedY > 0) onDirection(HidKey.DOWN) else onDirection(HidKey.UP)
                            accumulatedY = 0f
                            change.consume()
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.TouchApp, "Trackpad", tint = Accent, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(8.dp))
            Text("Swipe: D-Pad\nTap: OK • 2x Tap: Home\nLong Press: Back", color = OnSurfaceMuted, style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
fun AppShortcutsRow(enabled: Boolean, onAppShortcut: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppShortcutButton("YouTube", enabled) { onAppShortcut("YouTube") }
        AppShortcutButton("Netflix", enabled) { onAppShortcut("Netflix") }
        AppShortcutButton("Prime Video", enabled) { onAppShortcut("Prime Video") }
        AppShortcutButton("Play Store", enabled) { onAppShortcut("Play Store") }
        AppShortcutButton("Settings", enabled) { onAppShortcut("Settings") }
    }
}

@Composable
fun AppShortcutButton(name: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        color = SurfaceHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.alpha(if (enabled) 1f else 0.35f).clickable(enabled = enabled, onClick = onClick)
    ) {
        Text(name, color = Accent, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}
