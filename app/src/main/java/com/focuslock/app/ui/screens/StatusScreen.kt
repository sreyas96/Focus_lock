package com.focuslock.app.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.app.data.rememberInstalledApps
import com.focuslock.app.monitor.BlockConfig
import com.focuslock.app.monitor.ForegroundAppState
import com.focuslock.app.monitor.MonitorService
import com.focuslock.app.monitor.Permissions
import com.focuslock.app.ui.components.AppPickerOverlay
import com.focuslock.app.ui.components.EditHeader
import com.focuslock.app.ui.theme.FlBorder
import com.focuslock.app.ui.theme.FlBlack
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlEdit
import com.focuslock.app.ui.theme.FlGreenDot
import com.focuslock.app.ui.theme.FlRed
import com.focuslock.app.ui.theme.FlText

@Composable
fun StatusScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    var usageGranted by remember { mutableStateOf(Permissions.hasUsageAccess(context)) }
    var overlayGranted by remember { mutableStateOf(Permissions.hasOverlayPermission(context)) }
    var batteryOk by remember { mutableStateOf(Permissions.isBatteryUnrestricted(context)) }

    val currentApp by ForegroundAppState.currentApp.collectAsState()
    val monitoring by ForegroundAppState.isMonitoring.collectAsState()
    val testBlocked by BlockConfig.testBlockedApp.collectAsState()

    val (appsLoading, installedApps) = rememberInstalledApps()
    var pickerOpen by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val testBlockedLabel = installedApps.find { it.packageName == testBlocked }?.label
        ?: testBlocked ?: "(none chosen)"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlBlack)
    ) {
        EditHeader("BLOCK TEST", FlRed, onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // Permissions
            StatusRow("Usage Access", usageGranted, if (usageGranted) "Granted" else "Grant") {
                Permissions.openUsageAccessSettings(context)
            }
            StatusRow("Display Over Apps", overlayGranted, if (overlayGranted) "Granted" else "Grant") {
                Permissions.openOverlaySettings(context)
            }
            StatusRow("Battery unrestricted", batteryOk, if (batteryOk) "Granted" else "Allow") {
                Permissions.requestIgnoreBatteryOptimizations(context)
            }
            ActionButton("Re-check permissions") {
                usageGranted = Permissions.hasUsageAccess(context)
                overlayGranted = Permissions.hasOverlayPermission(context)
                batteryOk = Permissions.isBatteryUnrestricted(context)
            }

            Spacer(Modifier.height(6.dp))

            // Test app to block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, FlRed.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .background(FlRed.copy(alpha = 0.04f))
                    .padding(16.dp)
            ) {
                Text("TEST APP TO BLOCK", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(8.dp))
                Text(testBlockedLabel, color = FlText, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(10.dp))
                ActionButton("Choose app to block", accent = FlRed) { pickerOpen = true }
            }

            Spacer(Modifier.height(6.dp))

            // Start / stop
            if (!monitoring) {
                ActionButton("Start monitoring", enabled = usageGranted, accent = FlGreenDot) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                    MonitorService.start(context)
                }
            } else {
                ActionButton("Stop monitoring", accent = FlRed) {
                    MonitorService.stop(context)
                }
            }

            // Live display
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, FlEdit.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .background(FlEdit.copy(alpha = 0.04f))
                    .padding(18.dp)
            ) {
                Text("CURRENTLY DETECTED APP", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(8.dp))
                Text(currentApp ?: "(none yet)", color = FlText, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Text(if (monitoring) "Monitoring is ON" else "Monitoring is OFF", color = if (monitoring) FlGreenDot else FlDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }

            Spacer(Modifier.height(6.dp))
            Text(
                "Test: grant both permissions, choose an app to block\n" +
                "(e.g. Chrome), start monitoring, then open that app.\n" +
                "A black BLOCKED screen should cover it. Tap GO HOME\n" +
                "to escape. Other apps stay usable.",
                color = FlDim,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(20.dp))
        }
    }

    if (pickerOpen) {
        AppPickerOverlay(
            apps = installedApps,
            loading = appsLoading,
            initiallySelected = listOfNotNull(testBlocked),
            accent = FlRed,
            maxApps = 1,
            onDone = { list ->
                pickerOpen = false
                BlockConfig.testBlockedApp.value = list.firstOrNull()
            },
            onDismiss = { pickerOpen = false }
        )
    }
}

@Composable
private fun StatusRow(label: String, granted: Boolean, actionLabel: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, FlBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = FlText, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(if (granted) FlGreenDot.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.08f))
                .clickable(enabled = !granted) { onAction() }
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(actionLabel, color = if (granted) FlGreenDot else FlText, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ActionButton(label: String, enabled: Boolean = true, accent: Color = FlText, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, if (enabled) accent.copy(alpha = 0.5f) else FlBorder, RoundedCornerShape(14.dp))
            .background(if (enabled) accent.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (enabled) accent else FlDim, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
    }
}
