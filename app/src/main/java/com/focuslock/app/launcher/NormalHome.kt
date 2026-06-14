package com.focuslock.app.launcher

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.app.data.InstalledApp
import com.focuslock.app.ui.theme.FlBlack
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlGreenDot
import com.focuslock.app.ui.theme.FlText
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NormalHome(
    apps: List<InstalledApp>,
    loading: Boolean,
    onLaunchApp: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchLauncher: () -> Unit
) {
    var clock by remember { mutableStateOf(currentClock()) }
    LaunchedEffect(Unit) {
        while (true) { clock = currentClock(); delay(1000) }
    }

    var query by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val showOneUi = remember(query) { query.trim().lowercase() in setOf("one ui", "launcher") }

    val filtered = remember(query, apps) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    BackHandler(enabled = searchFocused) {
        query = ""
        focusManager.clearFocus()
    }

    // Box so we can float a gear icon in the bottom-right corner.
    Box(modifier = Modifier.fillMaxSize().background(FlBlack)) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(72.dp))
            Text(
                text = clock,
                color = FlText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 60.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = FlDim)) { append("FOCUSLOCK  //  ") }
                    withStyle(SpanStyle(color = FlGreenDot)) { append("no active mode") }
                },
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search apps", color = FlDim) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { searchFocused = it.isFocused }
            )
            Spacer(Modifier.height(14.dp))

            if (query.isBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Search to open an app",
                    color = FlDim,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            } else {
                if (showOneUi) {
                    OneUiSwitchRow(onClick = onSwitchLauncher)
                    Spacer(Modifier.height(12.dp))
                }
                if (loading) {
                    Text("Loading apps...", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                } else if (filtered.isEmpty() && !showOneUi) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No apps match \"$query\"",
                        color = FlDim,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                } else if (filtered.isNotEmpty()) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered) { app ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { onLaunchApp(app.packageName) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.05f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val icon = app.icon
                                    if (icon != null) {
                                        Image(bitmap = icon, contentDescription = app.label, modifier = Modifier.size(40.dp))
                                    } else {
                                        Text(app.label.firstOrNull()?.toString() ?: "?", color = FlText)
                                    }
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    app.label,
                                    color = FlDim,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Minimal gear in the bottom-right corner -> opens FocusLock settings.
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 22.dp, bottom = 28.dp)
                .size(44.dp)
                .clip(CircleShape)
                .clickable { onOpenSettings() },
            contentAlignment = Alignment.Center
        ) {
            Text("⚙", color = FlDim, fontSize = 24.sp)
        }
    }
}

@Composable
private fun OneUiSwitchRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, FlText.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "⇄  Switch to One UI home",
            color = FlText,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp
        )
    }
}

private fun currentClock(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
