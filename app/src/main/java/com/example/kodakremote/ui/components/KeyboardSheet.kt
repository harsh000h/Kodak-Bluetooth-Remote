package com.example.kodakremote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
                    .background(SurfaceHigh, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = OnSurface),
                cursorBrush = SolidColor(Accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onEnter(); text = "" }),
                decorationBox = { innerTextField ->
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                        if (text.isEmpty()) {
                            Text("Type to send to TV…", color = OnSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                        innerTextField()
                    }
                }
            )

            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { onEnter(); text = "" },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentMuted),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Enter", color = Accent)
                }
                Button(
                    onClick = { onBack() },
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceHigh),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Back", color = OnSurface)
                }
                Button(
                    onClick = { text = "" },
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceHigh),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear", color = OnSurface)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

object RoundedCornerStorageHelper {
    fun topRoundedCornerShape(radius: androidx.compose.ui.unit.Dp) =
        RoundedCornerShape(topStart = radius, topEnd = radius)
}
