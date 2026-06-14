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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.app.data.ModeSettings
import com.focuslock.app.data.Task
import com.focuslock.app.data.rememberInstalledApps
import com.focuslock.app.monitor.ModeController
import com.focuslock.app.monitor.ModeKind
import com.focuslock.app.launcher.LauncherHome
import com.focuslock.app.launcher.NightChecklist
import com.focuslock.app.ui.components.AllowedAppsSection
import com.focuslock.app.ui.components.EditHeader
import com.focuslock.app.ui.components.ModePreviewOverlay
import com.focuslock.app.ui.components.SaveButton
import com.focuslock.app.ui.components.SectionLabel
import com.focuslock.app.ui.components.TaskDialog
import com.focuslock.app.ui.components.TimeBox
import com.focuslock.app.ui.components.TimePickerDialog
import com.focuslock.app.ui.theme.FlBlack
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlNight
import com.focuslock.app.ui.theme.FlText

@Composable
fun NightEditScreen(
    settings: ModeSettings,
    onUpdate: (ModeSettings) -> Unit,
    onBack: () -> Unit
) {
    var editingStart by remember { mutableStateOf(false) }
    var editingEnd by remember { mutableStateOf(false) }
    var editingCutoff by remember { mutableStateOf(false) }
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
        EditHeader("NIGHT MODE", FlNight, onBack)

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (same) {
                Column {
                    SectionLabel("Time Window")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f).clickable { editingStart = true }) {
                            TimeBox(settings.startTime, FlNight, Modifier.fillMaxWidth())
                        }
                        Text("  ->  ", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
                        Box(modifier = Modifier.weight(1f).clickable { editingEnd = true }) {
                            TimeBox(settings.endTime, FlNight, Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            Column {
                SectionLabel("No Screens After")
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .border(1.dp, FlNight.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        .background(FlNight.copy(alpha = 0.03f)).clickable { editingCutoff = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Hard cutoff time", color = FlText, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                        Spacer(Modifier.height(2.dp))
                        Text("All apps blocked after this", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    }
                    Text(settings.noScreensAfter, color = FlNight, fontFamily = FontFamily.Monospace, fontSize = 18.sp)
                }
            }

            Column {
                SectionLabel("Tasks (checklist)")
                ToggleRow(
                    label = "Same tasks every day",
                    on = same,
                    accent = FlNight,
                    onToggle = { onUpdate(settings.copy(sameTasksEveryDay = !same)) }
                )
                if (!same) {
                    Spacer(Modifier.height(12.dp))
                    DaySelector(selected = editingDay, accent = FlNight, onSelect = { editingDay = it })
                    Spacer(Modifier.height(10.dp))
                    if (!restToday) {
                        Text(
                            nightDayName(editingDay) + " window",
                            color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.weight(1f).clickable { pickingDayField = "start" }) {
                                TimeBox(dayStart, FlNight, Modifier.fillMaxWidth())
                            }
                            Text("  ->  ", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
                            Box(modifier = Modifier.weight(1f).clickable { pickingDayField = "end" }) {
                                TimeBox(dayEnd, FlNight, Modifier.fillMaxWidth())
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    ToggleRow(
                        label = "Rest day (Night off)",
                        on = restToday,
                        accent = FlNight,
                        onToggle = { toggleRestDay() }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (restToday) "Night is OFF on " + nightDayName(editingDay)
                        else "Editing " + nightDayName(editingDay) + "'s checklist",
                        color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                currentTasks.forEachIndexed { index, task ->
                    TaskRow(
                        num = (index + 1).toString().padStart(2, '0'),
                        name = task.name,
                        timer = "Checklist item",
                        onClick = { taskBeingEdited = task; taskDialogOpen = true },
                        onDelete = { setCurrentTasks(currentTasks.filter { it.id != task.id }) }
                    )
                }
                AddRow("+ Add task") { taskBeingEdited = null; taskDialogOpen = true }
            }

            Column {
                SectionLabel("Allowed Apps (max 20)")
                AllowedAppsSection(
                    apps = installedApps, loading = appsLoading,
                    selected = settings.allowedApps, accent = FlNight,
                    maxApps = 20,
                    onSelectionChange = { onUpdate(settings.copy(allowedApps = it)) }
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(FlNight.copy(alpha = 0.14f))
                    .border(1.dp, FlNight, RoundedCornerShape(14.dp))
                    .clickable {
                        NightChecklist.clear()
                        previewing = true
                    }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "PREVIEW",
                    color = FlNight, fontFamily = FontFamily.Monospace,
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
        val previewTasks = if (same) settings.tasks
            else settings.tasksByDay.getOrElse(editingDay) { emptyList() }
        ModePreviewOverlay(
            accent = FlNight,
            onExit = { previewing = false; NightChecklist.clear() }
        ) {
            LauncherHome(
                allowedPackages = settings.allowedApps,
                apps = installedApps,
                loading = appsLoading,
                onLaunchApp = { /* preview: don't launch apps */ },
                onOpenHomeSettings = { /* preview: no-op */ },
                tasks = previewTasks,
                modeLabel = "NIGHT MODE",
                subtitle = "// wind down",
                accent = FlNight
            )
        }
    }
    }

    if (editingStart) TimePickerDialog(settings.startTime, FlNight, { editingStart = false; onUpdate(settings.copy(startTime = it)) }, { editingStart = false })
    if (editingEnd) TimePickerDialog(settings.endTime, FlNight, { editingEnd = false; onUpdate(settings.copy(endTime = it)) }, { editingEnd = false })
    if (editingCutoff) TimePickerDialog(settings.noScreensAfter, FlNight, { editingCutoff = false; onUpdate(settings.copy(noScreensAfter = it)) }, { editingCutoff = false })
    if (pickingDayField.isNotEmpty()) {
        val cur = if (pickingDayField == "start") dayStart else dayEnd
        val which = pickingDayField
        TimePickerDialog(cur, FlNight, { newVal -> setDayWindow(which, newVal); pickingDayField = "" }, { pickingDayField = "" })
    }

    if (taskDialogOpen) {
        TaskDialog(
            existing = taskBeingEdited, accent = FlNight,
            showTimer = false,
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

private fun nightDayName(i: Int): String =
    listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday").getOrElse(i) { "Day" }
