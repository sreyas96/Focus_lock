package com.focuslock.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.focuslock.app.data.InstalledApp
import com.focuslock.app.ui.theme.FlBlack
import com.focuslock.app.ui.theme.FlBorder
import com.focuslock.app.ui.theme.FlCard
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlText

// Section shown in an edit screen: grid of chosen apps; tapping opens the picker.
@Composable
fun AllowedAppsSection(
    apps: List<InstalledApp>,
    loading: Boolean,
    selected: List<String>,
    accent: Color,
    maxApps: Int = 10,
    onSelectionChange: (List<String>) -> Unit
) {
    var pickerOpen by remember { mutableStateOf(false) }

    // Render a row of selected app icons (or a hint if none yet)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .border(1.5.dp, FlBorder, RoundedCornerShape(15.dp))
            .clickable { pickerOpen = true }
            .padding(14.dp)
    ) {
        if (loading) {
            Text("Loading apps...", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        } else if (selected.isEmpty()) {
            Text(
                "Tap to choose apps (max $maxApps)",
                color = FlDim,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                selected.take(maxApps).forEach { pkg ->
                    val app = apps.find { it.packageName == pkg }
                    AppIcon(app, size = 40)
                }
            }
        }
    }

    if (pickerOpen) {
        AppPickerOverlay(
            apps = apps,
            loading = loading,
            initiallySelected = selected,
            accent = accent,
            maxApps = maxApps,
            onDone = { newSelection ->
                pickerOpen = false
                onSelectionChange(newSelection)
            },
            onDismiss = { pickerOpen = false }
        )
    }
}

@Composable
private fun AppIcon(app: InstalledApp?, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size / 4).dp))
            .background(Color.White.copy(alpha = 0.05f)),
        contentAlignment = Alignment.Center
    ) {
        val icon = app?.icon
        if (icon != null) {
            Image(bitmap = icon, contentDescription = app.label, modifier = Modifier.size((size - 8).dp))
        } else {
            Text(
                (app?.label?.firstOrNull() ?: '?').toString(),
                color = FlText,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

// Full-screen picker: search + checklist, enforces max selection.
@Composable
fun AppPickerOverlay(
    apps: List<InstalledApp>,
    loading: Boolean,
    initiallySelected: List<String>,
    accent: Color,
    maxApps: Int,
    onDone: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateOf(initiallySelected.toSet()) }

    val filtered = remember(query, apps) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FlBlack)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(20.dp))
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "CHOOSE APPS",
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = 2.sp
                )
                Text(
                    "${selected.value.size}/$maxApps",
                    color = FlDim,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search apps", color = FlDim) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            if (loading) {
                Text("Loading installed apps...", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(filtered) { app ->
                    val isSelected = selected.value.contains(app.packageName)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) accent.copy(alpha = 0.08f) else FlCard)
                            .border(
                                1.dp,
                                if (isSelected) accent else FlBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                val current = selected.value
                                selected.value = if (isSelected) {
                                    current - app.packageName
                                } else {
                                    if (current.size >= maxApps) current
                                    else current + app.packageName
                                }
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIcon(app, size = 40)
                        Spacer(Modifier.size(12.dp))
                        Text(
                            app.label,
                            color = FlText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (isSelected) "[x]" else "[ ]",
                            color = if (isSelected) accent else FlDim,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // Done / Cancel
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, FlBorder, RoundedCornerShape(14.dp))
                        .clickable { onDismiss() }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .clickable { onDone(selected.value.toList()) }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Done", color = Color.Black, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
    }
}
