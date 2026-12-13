package com.example.kodakremote.ui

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
import com.example.kodakremote.ui.components.*
import com.example.kodakremote.ui.theme.*
import com.example.kodakremote.viewmodel.RemoteViewModel
import kotlinx.coroutines.Job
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
    val state by viewModel.connectionState.collectAsState()
    val pairedDevices by viewModel.pairedDevices.collectAsState()
    var showKeyboard by remember { mutableStateOf(false) }
    var showDisconnectDialog by remember { mutableStateOf(false) }
    var showDevicePicker by remember { mutableStateOf(false) }

    val isConnected = state is HidConnectionState.Connected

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
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(state)
                    IconButton(onClick = {
                        when {
                            state is HidConnectionState.Connected -> showDisconnectDialog = true
                            else -> { viewModel.refreshPairedDevices(); showDevicePicker = true }
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Bluetooth,
                            contentDescription = "Bluetooth connection",
                            tint = if (state is HidConnectionState.Connected) Accent else OnSurface
                        )
                    }
                }

                if (state is HidConnectionState.MissingPermissions) {
                    Surface(
                        color = Danger.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    ) {
                        Row(Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, null, tint = Danger)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Bluetooth permission required. Grant it in Settings → Apps → Kodak Remote → Permissions.",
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
                    onDismissRequest = { showDevicePicker = false },
                    containerColor = Surface
                ) {
                    Column(Modifier.padding(24.dp)) {
                        Text("Connect to TV", style = MaterialTheme.typography.titleLarge, color = OnSurface)
                        Spacer(Modifier.height(16.dp))
                        if (pairedDevices.isEmpty()) {
                            Text("No paired devices.\nPair your phone to the Kodak TV first:\nTV Settings → Remotes & Accessories → Add accessory",
                                color = OnSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
                        } else {
                            pairedDevices.forEach { device ->
                                Surface(
                                    color = SurfaceHigh,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                        .clickable {
                                            viewModel.connect(device)
                                            showDevicePicker = false
                                        }
                                ) {
                                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Bluetooth, null, tint = OnSurface)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(device.name ?: "Unknown device", color = OnSurface, style = MaterialTheme.typography.titleMedium)
                                            Text(device.address, color = OnSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Text("Connect", color = Accent, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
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

@Composable
fun StatusPill(state: HidConnectionState) {
    val bgColor = if (state is HidConnectionState.Connected) AccentMuted else Surface
    val textColor = if (state is HidConnectionState.Connected) Accent else OnSurfaceMuted
    val text = when (state) {
        is HidConnectionState.Connected -> "Connected"
        is HidConnectionState.Connecting -> "Connecting…"
        is HidConnectionState.MissingPermissions -> "Permissions needed"
        else -> "Disconnected"
    }

    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(bgColor)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (state is HidConnectionState.Connecting) {
            val infiniteTransition = rememberInfiniteTransition(label = "pulse")
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.4f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                label = "alpha"
            )
            Box(Modifier.size(8.dp).clip(CircleShape).background(Accent.copy(alpha = alpha)))
            Spacer(Modifier.width(8.dp))
        } else if (state is HidConnectionState.Connected) {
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
