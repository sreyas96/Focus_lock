package com.focuslock.app.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.app.data.InstalledApp
import com.focuslock.app.ui.theme.FlBlack
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlFocus
import com.focuslock.app.ui.theme.FlText
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FocusLockHome(
    apps: List<InstalledApp>,
    allowedPackages: List<String>,
    onLaunchApp: (String) -> Unit,
    onOpenHomeSettings: () -> Unit,
    onExit: () -> Unit
) {
    // Can't back out of an active Focus mode (back would pop the launcher
    // and reveal recents). Consume it.
    BackHandler(enabled = true) { /* do nothing */ }

    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); delay(1000) }
    }
    val clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now))

    Box(modifier = Modifier.fillMaxSize().background(FlBlack)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = clock,
                color = FlText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 64.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "FOCUS MODE",
                color = FlFocus,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                letterSpacing = 4.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "// stay off the scroll",
                color = FlDim,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )

            Spacer(Modifier.height(44.dp))

            AllowedAppsButton(
                apps = apps,
                allowedPackages = allowedPackages,
                accent = FlFocus,
                onLaunchApp = onLaunchApp
            )

            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .clickable { onOpenHomeSettings() }
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Home settings", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
        }

        // Close X (top-right) -> 6-question math gate to exit.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 46.dp, end = 18.dp)
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, FlFocus.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .clickable { onExit() },
            contentAlignment = Alignment.Center
        ) {
            Text("\u2715", color = FlFocus, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
        }
    }
}
