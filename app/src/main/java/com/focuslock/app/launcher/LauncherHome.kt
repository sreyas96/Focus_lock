package com.focuslock.app.launcher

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.app.data.InstalledApp
import com.focuslock.app.data.Task
import com.focuslock.app.monitor.ModeKind
import com.focuslock.app.ui.theme.FlBlack
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlText
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LauncherHome(
    allowedPackages: List<String>,
    apps: List<InstalledApp>,
    loading: Boolean,
    onLaunchApp: (String) -> Unit,
    onOpenHomeSettings: () -> Unit,
    tasks: List<Task> = emptyList(),
    modeLabel: String = "FOCUSLOCK",
    subtitle: String? = null,
    accent: Color = FlText,
    editGearKind: ModeKind? = null
) {
    val doneIds by NightChecklist.doneIds.collectAsState()
    // live clock
    var clock by remember { mutableStateOf(currentTime()) }
    LaunchedEffect(Unit) {
        while (true) {
            clock = currentTime()
            delay(1000)
        }
    }

    val allowedApps = apps.filter { it.packageName in allowedPackages }

    Box(modifier = Modifier.fillMaxSize().background(FlBlack)) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(140.dp))

        // Clock
        Text(
            text = clock,
            color = FlText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 60.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Text(
            text = modeLabel,
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            letterSpacing = 4.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = FlDim,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        Spacer(Modifier.height(28.dp))

        if (tasks.isNotEmpty()) {
            Text(
                "TONIGHT",
                color = FlDim,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(12.dp))
            tasks.forEach { task ->
                val done = task.id in doneIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, if (done) FlText.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .clickable { NightChecklist.toggle(task.id) }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (done) "[x]" else "[ ]",
                        color = if (done) FlText else FlDim,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(0.dp))
                    Text(
                        "  " + task.name,
                        color = if (done) FlDim else FlText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        AllowedAppsButton(
            apps = apps,
            allowedPackages = allowedPackages,
            accent = accent,
            onLaunchApp = onLaunchApp
        )

        Spacer(Modifier.weight(1f))

    }

        if (editGearKind != null) {
            ModeEditGear(
                currentKind = editGearKind,
                accent = accent,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 44.dp)
            )
        }
    }
}

private fun currentTime(): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}
