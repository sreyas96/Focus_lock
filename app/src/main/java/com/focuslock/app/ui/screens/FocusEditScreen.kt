package com.focuslock.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.focuslock.app.data.ModeSettings
import com.focuslock.app.data.TimeWindow
import com.focuslock.app.data.rememberInstalledApps
import com.focuslock.app.monitor.ActiveMode
import com.focuslock.app.monitor.ModeController
import com.focuslock.app.monitor.ModeKind
import com.focuslock.app.ui.components.AllowedAppsSection
import com.focuslock.app.ui.components.EditHeader
import com.focuslock.app.ui.components.SaveButton
import com.focuslock.app.ui.components.SectionLabel
import com.focuslock.app.ui.components.TimeBox
import com.focuslock.app.ui.components.TimePickerDialog
import com.focuslock.app.ui.theme.FlBlack
import com.focuslock.app.ui.theme.FlBorder
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlFocus
import com.focuslock.app.ui.theme.FlText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusEditScreen(
    settings: ModeSettings,
    onUpdate: (ModeSettings) -> Unit,
    onBack: () -> Unit
) {
    // picking = which window index + which field ("start"/"end") is being edited
    var pickingIndex by remember { mutableStateOf(-1) }
    var pickingField by remember { mutableStateOf("") }
    var showDuration by remember { mutableStateOf(false) }
    var editingDay by remember { mutableStateOf((java.time.LocalDate.now().dayOfWeek.value - 1).coerceIn(0, 6)) }

    val (appsLoading, installedApps) = rememberInstalledApps()
    val active by ActiveMode.state.collectAsState()
    val context = LocalContext.current

    val same = settings.sameWindowEveryDay
    val restToday = settings.restDays.getOrElse(editingDay) { false }
    val windows: List<TimeWindow> = if (same) settings.sharedWindows
        else settings.windowsByDay.getOrElse(editingDay) { emptyList() }

    val setWindows: (List<TimeWindow>) -> Unit = { list ->
        if (same) {
            onUpdate(settings.copy(sharedWindows = list))
        } else {
            val u = settings.windowsByDay.toMutableList()
            while (u.size < 7) u.add(emptyList())
            u[editingDay] = list
            onUpdate(settings.copy(windowsByDay = u))
        }
    }
    val toggleRestDay: () -> Unit = {
        val r = settings.restDays.toMutableList()
        while (r.size < 7) r.add(false)
        r[editingDay] = !r[editingDay]
        onUpdate(settings.copy(restDays = r))
    }

    val focusActive = active?.kind == ModeKind.FOCUS

    Column(modifier = Modifier.fillMaxSize().background(FlBlack)) {
        EditHeader("FOCUS MODE", FlFocus, onBack)

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column {
                SectionLabel("Time Windows")
                ToggleRow(
                    label = "Same window every day",
                    on = same,
                    accent = FlFocus,
                    onToggle = { onUpdate(settings.copy(sameWindowEveryDay = !same)) }
                )
                if (!same) {
                    Spacer(Modifier.height(12.dp))
                    DaySelector(selected = editingDay, accent = FlFocus, onSelect = { editingDay = it })
                    Spacer(Modifier.height(10.dp))
                    ToggleRow(
                        label = "Rest day (Focus off)",
                        on = restToday,
                        accent = FlFocus,
                        onToggle = { toggleRestDay() }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (restToday) "Focus is OFF on " + focusDayName(editingDay)
                        else "Windows for " + focusDayName(editingDay),
                        color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp
                    )
                }

                if (same || !restToday) {
                    Spacer(Modifier.height(12.dp))
                    windows.forEachIndexed { idx, w ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f).clickable { pickingIndex = idx; pickingField = "start" }) {
                                TimeBox(w.start, FlFocus, Modifier.fillMaxWidth())
                            }
                            Text("  ->  ", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                            Box(modifier = Modifier.weight(1f).clickable { pickingIndex = idx; pickingField = "end" }) {
                                TimeBox(w.end, FlFocus, Modifier.fillMaxWidth())
                            }
                            Box(
                                modifier = Modifier.clickable { setWindows(windows.filterIndexed { i, _ -> i != idx }) }
                                    .padding(start = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("X", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .border(1.dp, FlBorder, RoundedCornerShape(14.dp))
                            .clickable { setWindows(windows + TimeWindow("10:00", "13:00")) }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("+ Add window", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                    if (windows.isEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "No windows — Focus won't auto-start" + (if (!same) " on " + focusDayName(editingDay) else "") + ".",
                            color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp
                        )
                    }
                }
            }

            Column {
                SectionLabel("Allowed Apps (max 10)")
                AllowedAppsSection(
                    apps = installedApps, loading = appsLoading,
                    selected = settings.allowedApps, accent = FlFocus,
                    maxApps = 10,
                    onSelectionChange = { onUpdate(settings.copy(allowedApps = it)) }
                )
            }

            Column {
                SectionLabel("Start Now")
                if (focusActive) {
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .border(1.dp, FlFocus.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .background(FlFocus.copy(alpha = 0.05f)).padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Focus is active. Exit with the X on the lock screen (6 questions).",
                            color = FlFocus, fontFamily = FontFamily.Monospace, fontSize = 11.sp
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(FlFocus.copy(alpha = 0.14f))
                            .border(1.dp, FlFocus, RoundedCornerShape(14.dp))
                            .clickable { showDuration = true }
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "START NOW",
                            color = FlFocus, fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 2.sp
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Runs for a duration you choose, even outside the windows.",
                        color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp
                    )
                }
            }

            SaveButton(onClick = onBack)
            Spacer(Modifier.height(20.dp))
        }
    }

    if (pickingIndex >= 0 && pickingIndex < windows.size) {
        val w = windows[pickingIndex]
        val cur = if (pickingField == "start") w.start else w.end
        val idx = pickingIndex
        val field = pickingField
        TimePickerDialog(
            cur, FlFocus,
            { newVal ->
                val list = windows.toMutableList()
                val cw = list[idx]
                list[idx] = if (field == "start") cw.copy(start = newVal) else cw.copy(end = newVal)
                setWindows(list)
                pickingIndex = -1; pickingField = ""
            },
            { pickingIndex = -1; pickingField = "" }
        )
    }

    if (showDuration) {
        DurationDialog(
            onPick = { mins ->
                showDuration = false
                ModeController.startMode(
                    context = context,
                    kind = ModeKind.FOCUS,
                    allowedApps = settings.allowedApps,
                    endAtMillis = System.currentTimeMillis() + mins * 60_000L,
                    takeOverLauncher = true
                )
                onBack()
            },
            onDismiss = { showDuration = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationDialog(onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val presets = listOf(15, 30, 45, 60, 90, 120)
    var custom by remember { mutableStateOf(false) }
    var customText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 30.dp)
                .clip(RoundedCornerShape(20.dp)).background(Color(0xFF0A0A0A))
                .border(1.dp, FlBorder, RoundedCornerShape(20.dp)).padding(22.dp)
        ) {
            Text("Focus for how long?", color = FlText, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(16.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                presets.forEach { m ->
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(12.dp))
                            .background(FlFocus.copy(alpha = 0.12f))
                            .border(1.dp, FlFocus.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .clickable { onPick(m) }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val label = if (m >= 60 && m % 60 == 0) "${m / 60}h"
                            else if (m > 60) "${m / 60}h ${m % 60}m" else "${m}m"
                        Text(label, color = FlFocus, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                    }
                }
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                        .background(if (custom) FlFocus.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f))
                        .border(1.dp, if (custom) FlFocus else FlBorder, RoundedCornerShape(12.dp))
                        .clickable { custom = !custom }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Custom", color = if (custom) FlFocus else FlDim, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                }
            }

            if (custom) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { customText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Minutes", color = FlDim) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    val mins = customText.toIntOrNull() ?: 0
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(12.dp))
                            .background(if (mins > 0) FlFocus.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f))
                            .border(1.dp, if (mins > 0) FlFocus else FlBorder, RoundedCornerShape(12.dp))
                            .clickable { if (mins > 0) onPick(mins) }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Start", color = if (mins > 0) FlFocus else FlDim, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    .clickable { onDismiss() }.padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Cancel", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
        }
    }
}

private fun focusDayName(i: Int): String =
    listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday").getOrElse(i) { "Day" }
