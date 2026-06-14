package com.focuslock.app.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.app.data.ModeSettings
import com.focuslock.app.data.rememberInstalledApps
import com.focuslock.app.monitor.ModeController
import com.focuslock.app.monitor.ModeKind
import com.focuslock.app.ui.components.AdjusterRow
import com.focuslock.app.ui.components.AllowedAppsSection
import com.focuslock.app.ui.components.EditHeader
import com.focuslock.app.ui.components.SaveButton
import com.focuslock.app.ui.components.SectionLabel
import com.focuslock.app.ui.components.TimeBox
import com.focuslock.app.ui.components.TimePickerDialog
import com.focuslock.app.ui.theme.FlBlack
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlEdit
import com.focuslock.app.ui.theme.FlRed

@Composable
fun EditingEditScreen(
    settings: ModeSettings,
    onUpdate: (ModeSettings) -> Unit,
    onBack: () -> Unit
) {
    val (appsLoading, installedApps) = rememberInstalledApps()
    var editingDuration by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(FlBlack)) {
        EditHeader("EDITING MODE", FlEdit, onBack)

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column {
                SectionLabel("Session Duration")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f).clickable { editingDuration = true }) {
                        TimeBox(settings.startTime, FlEdit, Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.width(10.dp))
                    Text("hrs:min", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, FlEdit.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .background(FlEdit.copy(alpha = 0.04f)).padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Manual start", color = FlEdit, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                }
            }

            Column {
                SectionLabel("Allowed Apps (max 10)")
                AllowedAppsSection(
                    apps = installedApps, loading = appsLoading,
                    selected = settings.allowedApps, accent = FlEdit,
                    onSelectionChange = { onUpdate(settings.copy(allowedApps = it)) }
                )
            }

            Column {
                SectionLabel("Friction Apps - ask questions before opening")
                AllowedAppsSection(
                    apps = installedApps, loading = appsLoading,
                    selected = settings.frictionApps, accent = FlRed,
                    onSelectionChange = { onUpdate(settings.copy(frictionApps = it)) }
                )
            }

            Column {
                SectionLabel("Questions To Open A Friction App")
                AdjusterRow(
                    label = "Questions before opening", sub = "e.g. before TikTok / YouTube",
                    value = settings.frictionQuestions,
                    onChange = { onUpdate(settings.copy(frictionQuestions = it)) },
                    suffix = "", minValue = 1, maxValue = 10
                )
            }

            Column {
                SectionLabel("Exit Math Gate")
                AdjusterRow(
                    label = "Questions to exit mode", sub = "Intermediate - 4 options",
                    value = settings.exitQuestions,
                    onChange = { onUpdate(settings.copy(exitQuestions = it)) },
                    suffix = "", minValue = 3, maxValue = 15
                )
            }

            ModeControlBar(
                kind = ModeKind.EDITING,
                accent = FlEdit,
                allowedApps = settings.allowedApps,
                endAtMillis = { ModeController.endAtFromDuration(settings.startTime) },
                takeOverLauncher = false,
                requireMathGateToStop = true,
                exitQuestions = settings.exitQuestions,
                frictionApps = settings.frictionApps,
                frictionQuestions = settings.frictionQuestions
            )

            SaveButton(onClick = onBack)
            Spacer(Modifier.height(20.dp))
        }
    }

    if (editingDuration) {
        TimePickerDialog(
            initial = settings.startTime,
            accent = FlEdit,
            onConfirm = { editingDuration = false; onUpdate(settings.copy(startTime = it)) },
            onDismiss = { editingDuration = false }
        )
    }
}
