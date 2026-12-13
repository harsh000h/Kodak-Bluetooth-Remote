package com.example.kodakremote.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.kodakremote.bluetooth.HidKey
import com.example.kodakremote.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DPad(enabled: Boolean, onDirection: (HidKey) -> Unit) {
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .size(200.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(Surface)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        // Up
        DPadDirectionButton(
            text = "↑",
            modifier = Modifier.align(Alignment.TopCenter),
            enabled = enabled,
            onClick = { onDirection(HidKey.UP) }
        )

        // Left
        DPadDirectionButton(
            text = "←",
            modifier = Modifier.align(Alignment.CenterStart),
            enabled = enabled,
            onClick = { onDirection(HidKey.LEFT) }
        )

        // Center OK
        val okInteraction = remember { MutableInteractionSource() }
        val okPressed by okInteraction.collectIsPressedAsState()
        val okScale by animateFloatAsState(if (okPressed) 0.95f else 1f, tween(70), label = "okScale")
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(64.dp)
                .scale(okScale)
                .clip(CircleShape)
                .background(if (enabled) Accent else AccentMuted)
                .then(
                    if (enabled) Modifier.clickable(
                        interactionSource = okInteraction,
                        indication = null,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDirection(HidKey.ENTER)
                        }
                    ) else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Text("OK", color = if (enabled) Background else OnSurfaceMuted, style = MaterialTheme.typography.titleMedium)
        }

        // Right
        DPadDirectionButton(
            text = "→",
            modifier = Modifier.align(Alignment.CenterEnd),
            enabled = enabled,
            onClick = { onDirection(HidKey.RIGHT) }
        )

        // Down
        DPadDirectionButton(
            text = "↓",
            modifier = Modifier.align(Alignment.BottomCenter),
            enabled = enabled,
            onClick = { onDirection(HidKey.DOWN) }
        )
    }
}

@Composable
fun DPadDirectionButton(text: String, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.95f else 1f, tween(70), label = "dirScale")

    Box(
        modifier = modifier
            .size(52.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(if (isPressed && enabled) SurfaceHigh else androidx.compose.ui.graphics.Color.Transparent)
            .then(
                if (enabled) Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val job = scope.launch {
                            onClick()
                            while (true) {
                                delay(120)
                                onClick()
                            }
                        }
                        waitForUpOrCancellation()
                        job.cancel()
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (enabled) OnSurface else OnSurfaceMuted, style = MaterialTheme.typography.titleLarge)
    }
}
