package com.example.kodakremote.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RemoteButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isHoldable: Boolean = false
) {
    if (isHoldable) {
        val scope = rememberCoroutineScope()
        var job: Job? = null
        Button(
            onClick = { },
            modifier = modifier.pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    job = scope.launch {
                        onClick()
                        while (true) {
                            delay(120)
                            onClick()
                        }
                    }
                    waitForUpOrCancellation()
                    job?.cancel()
                    job = null
                }
            }
        ) {
            Text(text)
        }
    } else {
        Button(onClick = onClick, modifier = modifier) {
            Text(text)
        }
    }
}
