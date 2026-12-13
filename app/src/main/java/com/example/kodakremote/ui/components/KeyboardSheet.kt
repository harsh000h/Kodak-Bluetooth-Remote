package com.example.kodakremote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.kodakremote.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyboardSheet(
    onDismiss: () -> Unit,
    onChar: (Char) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onBack: () -> Unit
) {
    var text by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Surface) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("Type on TV", style = MaterialTheme.typography.titleLarge, color = OnSurface)
            Spacer(modifier = Modifier.height(16.dp))

            BasicTextField(
                value = text,
                onValueChange = { newText ->
                    if (newText.length < text.length) {
                        onBackspace()
                    } else if (newText.isNotEmpty()) {
                        onChar(newText.last())
                    }
                    text = newText
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(SurfaceHigh, MaterialTheme.shapes.medium)
                    .padding(16.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = OnSurface),
                cursorBrush = SolidColor(Accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onEnter(); text = "" }),
                decorationBox = { innerTextField ->
                    if (text.isEmpty()) Text("Type to send to TV…", color = OnSurfaceMuted)
                    innerTextField()
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { onEnter(); text = "" }) { Text("Enter") }
                Button(onClick = { onBack() }) { Text("Back") }
                Button(onClick = { text = "" }) { Text("Clear") }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
