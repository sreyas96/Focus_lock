package com.focuslock.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.focuslock.app.data.Task
import com.focuslock.app.ui.theme.FlBorder
import com.focuslock.app.ui.theme.FlCard
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlMorning
import com.focuslock.app.ui.theme.FlText

// Dialog to add or edit a task. existing == null means "add new".
@Composable
fun TaskDialog(
    existing: Task?,
    accent: Color,
    onConfirm: (Task) -> Unit,
    onDismiss: () -> Unit,
    showTimer: Boolean = true
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var hasTimer by remember { mutableStateOf(existing?.timerMinutes != null) }
    var minutesText by remember { mutableStateOf(existing?.timerMinutes?.toString() ?: "30") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, color = FlCard) {
            Column(modifier = Modifier.padding(20.dp).fillMaxWidth()) {
                Text(
                    if (existing == null) "Add task" else "Edit task",
                    color = FlText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Task name", color = FlDim) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (showTimer) {
                    Spacer(Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TogglePill("No timer", !hasTimer, accent) { hasTimer = false }
                        TogglePill("Timer", hasTimer, accent) { hasTimer = true }
                    }

                    if (hasTimer) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = minutesText,
                            onValueChange = { new -> minutesText = new.filter { it.isDigit() }.take(3) },
                            label = { Text("Minutes", color = FlDim) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = FlText, fontFamily = FontFamily.Monospace)
                    }
                    TextButton(
                        onClick = {
                            if (name.isNotBlank()) {
                                val mins = if (showTimer && hasTimer) minutesText.toIntOrNull()?.takeIf { it > 0 } else null
                                onConfirm(
                                    Task(
                                        id = existing?.id ?: System.currentTimeMillis(),
                                        name = name.trim(),
                                        timerMinutes = mins
                                    )
                                )
                            }
                        }
                    ) {
                        Text("Save", color = accent, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
private fun TogglePill(label: String, on: Boolean, accent: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (on) accent.copy(alpha = 0.12f) else Color.Transparent)
            .border(1.dp, if (on) accent else FlBorder, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = if (on) accent else FlDim,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp
        )
    }
}
