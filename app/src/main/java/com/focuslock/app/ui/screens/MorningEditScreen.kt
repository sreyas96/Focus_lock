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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.app.data.ModeSettings
import com.focuslock.app.data.Task
import com.focuslock.app.data.rememberInstalledApps
import com.focuslock.app.monitor.ModeController
import com.focuslock.app.monitor.ModeKind
import com.focuslock.app.morning.MorningLockHome
import com.focuslock.app.morning.MorningTasks
import com.focuslock.app.ui.components.AdjusterRow
import com.focuslock.app.ui.components.AllowedAppsSection
import com.focuslock.app.ui.components.EditHeader
import com.focuslock.app.ui.components.ModePreviewOverlay
import com.focuslock.app.ui.components.SaveButton
import com.focuslock.app.ui.components.SectionLabel
import com.focuslock.app.ui.components.TaskDialog
import com.focuslock.app.ui.components.TimeBox
import com.focuslock.app.ui.components.TimePickerDialog
import com.focuslock.app.ui.theme.FlBlack
import com.focuslock.app.ui.theme.FlBorder
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlMorning
import com.focuslock.app.ui.theme.FlText

@Composable
fun MorningEditScreen(
    settings: ModeSettings,
    onUpdate: (ModeSettings) -> Unit,
    onBack: () -> Unit
) {
    var editingStart by remember { mutableStateOf(false) }
    var editingEnd by remember { mutableStateOf(false) }
    var taskDialogOpen by remember { mutableStateOf(false) }
    var taskBeingEdited by remember { mutableStateOf<Task?>(null) }
    var editingDay by remember { mutableStateOf((java.time.LocalDate.now().dayOfWeek.value - 1).coerceIn(0, 6)) }
    var pickingDayField by remember { mutableStateOf("") } // "start" | "end" | ""
    var previewing by remember { mutableStateOf(false) }

    val (appsLoading, installedApps) = rememberInstalledApps()

    val same = settings.sameTasksEveryDay
    val restToday = settings.restDays.getOrElse(editingDay) { false }
    val currentTasks = if (same) settings.tasks
        else settings.tasksByDay.getOrElse(editingDay) { emptyList() }

    val setCurrentTasks: (List<Task>) -> Unit = { newList ->
        if (same) {
            onUpdate(settings.copy(tasks = newList))
        } else {
            val updated = settings.tasksByDay.toMutableList()
            while (updated.size < 7) updated.add(emptyList())
            updated[editingDay] = newList
            onUpdate(settings.copy(tasksByDay = updated))
        }
    }
    val toggleRestDay: () -> Unit = {
        val r = settings.restDays.toMutableList()
        while (r.size < 7) r.add(false)
        r[editingDay] = !r[editingDay]
        onUpdate(settings.copy(restDays = r))
    }
    // Per-day window (used when Same-every-day is off). Falls back to the
    // shared start/end for days the user hasn't customised.
    val dayStart = settings.windowsStart.getOrElse(editingDay) { settings.startTime }
    val dayEnd = settings.windowsEnd.getOrElse(editingDay) { settings.endTime }
    val setDayWindow: (String, String) -> Unit = { which, value ->
        if (which == "start") {
            val l = MutableList(7) { i -> settings.windowsStart.getOrElse(i) { settings.startTime } }
            l[editingDay] = value
            onUpdate(settings.copy(windowsStart = l))
        } else {
            val l = MutableList(7) { i -> settings.windowsEnd.getOrElse(i) { settings.endTime } }
            l[editingDay] = value
            onUpdate(settings.copy(windowsEnd = l))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize().background(FlBlack)) {
        EditHeader("MORNING MODE", FlMorning, onBack)

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (same) {
                Column {
                    SectionLabel("Time Window")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f).clickable { editingStart = true }) {
                            TimeBox(settings.startTime, FlMorning, Modifier.fillMaxWidth())
                        }
                        Text("  ->  ", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
                        Box(modifier = Modifier.weight(1f).clickable { editingEnd = true }) {
                            TimeBox(settings.endTime, FlMorning, Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            Column {
                SectionLabel("Daily Plan")
                ToggleRow(
                    label = "Same tasks every day",
                    on = same,
                    accent = FlMorning,
                    onToggle = { onUpdate(settings.copy(sameTasksEveryDay = !same)) }
                )
                if (!same) {
                    Spacer(Modifier.height(12.dp))
                    DaySelector(selected = editingDay, accent = FlMorning, onSelect = { editingDay = it })
                    Spacer(Modifier.height(10.dp))
                    if (!restToday) {
                        Text(
                            focusDayNameM(editingDay) + " window",
                            color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.weight(1f).clickable { pickingDayField = "start" }) {
                                TimeBox(dayStart, FlMorning, Modifier.fillMaxWidth())
                            }
                            Text("  ->  ", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
                            Box(modifier = Modifier.weight(1f).clickable { pickingDayField = "end" }) {
                                TimeBox(dayEnd, FlMorning, Modifier.fillMaxWidth())
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    ToggleRow(
                        label = "Rest day (Morning off)",
                        on = restToday,
                        accent = FlMorning,
                        onToggle = { toggleRestDay() }
                    )
                }
            }

            Column {
                SectionLabel("Tasks")
                if (!same && restToday) {
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .border(1.dp, FlBorder, RoundedCornerShape(14.dp)).padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Rest day — no activities.\nMorning stays off on " + dayName(editingDay) + ".",
                            color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp
                        )
                    }
                } else {
                    if (!same) {
                        Text(
                            "Editing " + dayName(editingDay) + "'s tasks",
                            color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    currentTasks.forEachIndexed { index, task ->
                        TaskRow(
                            num = (index + 1).toString().padStart(2, '0'),
                            name = task.name,
                            timer = task.timerMinutes?.let { "$it min timer" } ?: "No timer",
                            onClick = { taskBeingEdited = task; taskDialogOpen = true },
                            onDelete = { setCurrentTasks(currentTasks.filter { it.id != task.id }) }
                        )
                    }
                    AddRow("+ Add task") { taskBeingEdited = null; taskDialogOpen = true }
                }
            }

            Column {
                SectionLabel("Between-Task Cooldown")
                AdjusterRow(
                    label = "Cooldown duration", sub = "Break between each task",
                    value = settings.cooldownMinutes,
                    onChange = { onUpdate(settings.copy(cooldownMinutes = it)) },
                    suffix = "m", minValue = 1, maxValue = 30
                )
            }

            Column {
                SectionLabel("Allowed Apps (max 20)")
                AllowedAppsSection(
                    apps = installedApps, loading = appsLoading,
                    selected = settings.allowedApps, accent = FlMorning,
                    maxApps = 20,
                    onSelectionChange = { onUpdate(settings.copy(allowedApps = it)) }
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(FlMorning.copy(alpha = 0.14f))
                    .border(1.dp, FlMorning, RoundedCornerShape(14.dp))
                    .clickable {
                        val todaysTasks = if (same) settings.tasks
                            else settings.tasksByDay.getOrElse(editingDay) { emptyList() }
                        MorningTasks.begin(todaysTasks, settings.cooldownMinutes)
                        MorningTasks.passGate()
                        previewing = true
                    }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "PREVIEW",
                    color = FlMorning, fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 2.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "See this mode's screen without arming it. Nothing gets blocked.",
                color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp
            )

            SaveButton(onClick = onBack)
            Spacer(Modifier.height(20.dp))
        }
    }
    if (previewing) {
        ModePreviewOverlay(
            accent = FlMorning,
            onExit = { previewing = false; MorningTasks.clear() }
        ) {
            MorningLockHome(
                apps = installedApps,
                allowedPackages = settings.allowedApps,
                onLaunchApp = { /* preview: don't launch apps */ },
                onOpenHomeSettings = { /* preview: no-op */ },
                showClose = false,
                onClose = { },
                showEditGear = false
            )
        }
    }
    }

    if (editingStart) TimePickerDialog(settings.startTime, FlMorning, { editingStart = false; onUpdate(settings.copy(startTime = it)) }, { editingStart = false })
    if (editingEnd) TimePickerDialog(settings.endTime, FlMorning, { editingEnd = false; onUpdate(settings.copy(endTime = it)) }, { editingEnd = false })
    if (pickingDayField.isNotEmpty()) {
        val cur = if (pickingDayField == "start") dayStart else dayEnd
        val which = pickingDayField
        TimePickerDialog(cur, FlMorning, { newVal -> setDayWindow(which, newVal); pickingDayField = "" }, { pickingDayField = "" })
    }

    if (taskDialogOpen) {
        TaskDialog(
            existing = taskBeingEdited, accent = FlMorning,
            onConfirm = { task ->
                taskDialogOpen = false
                val exists = currentTasks.any { it.id == task.id }
                val newTasks = if (exists) currentTasks.map { if (it.id == task.id) task else it } else currentTasks + task
                setCurrentTasks(newTasks)
            },
            onDismiss = { taskDialogOpen = false }
        )
    }
}

@Composable
fun TaskRow(num: String, name: String, timer: String, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp))
            .border(1.dp, FlBorder, RoundedCornerShape(14.dp)).clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(num, color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, color = FlText, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.height(3.dp))
            Text(timer, color = FlMorning, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
        }
        Box(modifier = Modifier.clickable { onDelete() }.padding(start = 8.dp)) {
            Text("X", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        }
    }
}

@Composable
fun AddRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .border(1.dp, FlBorder, RoundedCornerShape(14.dp)).clickable { onClick() }.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Text(label, color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
    }
}

@Composable
fun ToggleRow(label: String, on: Boolean, accent: Color, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .border(1.dp, FlBorder, RoundedCornerShape(14.dp))
            .clickable { onToggle() }.padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = FlText, fontFamily = FontFamily.Monospace, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier.clip(RoundedCornerShape(20.dp))
                .background(if (on) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                .border(1.dp, if (on) accent else FlBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(if (on) "ON" else "OFF", color = if (on) accent else FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
        }
    }
}

@Composable
fun DaySelector(selected: Int, accent: Color, onSelect: (Int) -> Unit) {
    val labels = listOf("M", "T", "W", "T", "F", "S", "S")
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        labels.forEachIndexed { i, lab ->
            Box(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                    .background(if (i == selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f))
                    .border(1.dp, if (i == selected) accent else FlBorder, RoundedCornerShape(10.dp))
                    .clickable { onSelect(i) }.padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(lab, color = if (i == selected) accent else FlDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
        }
    }
}

private fun dayName(i: Int): String =
    listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday").getOrElse(i) { "Day" }

private fun focusDayNameM(i: Int): String =
    listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday").getOrElse(i) { "Day" }
