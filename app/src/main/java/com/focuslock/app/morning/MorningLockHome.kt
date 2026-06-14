package com.focuslock.app.morning

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import com.focuslock.app.launcher.AllowedAppsButton
import com.focuslock.app.launcher.ModeEditGear
import com.focuslock.app.monitor.ModeKind
import com.focuslock.app.ui.theme.FlBlack
import com.focuslock.app.ui.theme.FlBorder
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlGreenDot
import com.focuslock.app.ui.theme.FlMorning
import com.focuslock.app.ui.theme.FlText
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MorningLockHome(
    apps: List<InstalledApp>,
    allowedPackages: List<String>,
    onLaunchApp: (String) -> Unit,
    onOpenHomeSettings: () -> Unit,
    showClose: Boolean = false,
    onClose: () -> Unit = {},
    showEditGear: Boolean = true
) {
    // 1-second ticking state to refresh countdowns.
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); delay(1000) }
    }

    var openTaskIndex by remember { mutableStateOf<Int?>(null) }

    // Lock-screen back behavior: on a task page, go back to the list;
    // on the list, do nothing (don't let back recreate the activity).
    BackHandler(enabled = true) {
        if (openTaskIndex != null) openTaskIndex = null
    }

    AnimatedContent(
        targetState = openTaskIndex,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally { it } togetherWith slideOutHorizontally { -it / 3 })
            } else {
                (slideInHorizontally { -it / 3 } togetherWith slideOutHorizontally { it })
            }
        },
        label = "taskPage"
    ) { idx ->
        if (idx == null) {
            TaskListHome(
                apps = apps,
                allowedPackages = allowedPackages,
                now = now,
                onOpenTask = { openTaskIndex = it },
                onLaunchApp = onLaunchApp,
                onOpenHomeSettings = onOpenHomeSettings,
                showClose = showClose,
                onClose = onClose,
                showEditGear = showEditGear
            )
        } else {
            TaskPage(
                index = idx,
                now = now,
                onBack = { openTaskIndex = null },
                onCompleted = { openTaskIndex = null }
            )
        }
    }
}

@Composable
private fun TaskListHome(
    apps: List<InstalledApp>,
    allowedPackages: List<String>,
    now: Long,
    onOpenTask: (Int) -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenHomeSettings: () -> Unit,
    showClose: Boolean = false,
    onClose: () -> Unit = {},
    showEditGear: Boolean = true
) {
    val session by MorningTasks.session.collectAsState()
    val clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now))
    var confirmClose by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(FlBlack)) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        Spacer(Modifier.height(140.dp))
        Text(
            clock, color = FlText, fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black, fontSize = 60.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Text(
            "MORNING MODE", color = FlMorning, fontFamily = FontFamily.Monospace,
            fontSize = 12.sp, letterSpacing = 3.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "// wake up right", color = FlDim, fontFamily = FontFamily.Monospace,
            fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Spacer(Modifier.height(28.dp))

        val s = session
        if (s == null) {
            Text("Loading tasks...", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        } else if (s.allDone) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(FlGreenDot.copy(alpha = 0.1f))
                    .border(1.dp, FlGreenDot, RoundedCornerShape(16.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("✓ All tasks done — nice work", color = FlGreenDot, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
            }
        } else {
            Text("TASKS", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(10.dp))

            val cooling = s.cooldownEndsAt != null && now < s.cooldownEndsAt
            s.runs.forEachIndexed { i, run ->
                TaskRowItem(
                    number = (i + 1),
                    run = run,
                    cooling = cooling,
                    cooldownRemaining = if (cooling) (s.cooldownEndsAt!! - now) else 0L,
                    onClick = {
                        if (run.status == TaskStatus.READY || run.status == TaskStatus.RUNNING) {
                            onOpenTask(i)
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(22.dp))
        AllowedAppsButton(
            apps = apps,
            allowedPackages = allowedPackages,
            accent = FlMorning,
            onLaunchApp = onLaunchApp
        )

        Spacer(Modifier.height(40.dp))
    }

        // Close button (manual run, outside the scheduled window). Home only.
        if (showClose) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 46.dp, end = 18.dp)
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, FlMorning.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .clickable { confirmClose = true },
                contentAlignment = Alignment.Center
            ) {
                Text("\u2715", color = FlMorning, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
            }
        }

        if (showEditGear) {
            ModeEditGear(
                currentKind = ModeKind.MORNING,
                accent = FlMorning,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 44.dp)
            )
        }
    }

    if (confirmClose) {
        Dialog(
            onDismissRequest = { confirmClose = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 30.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0A0A0A))
                    .border(1.dp, FlBorder, RoundedCornerShape(20.dp))
                    .padding(22.dp)
            ) {
                Text(
                    "Exit Morning mode?",
                    color = FlText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "You started this off-schedule. Closing will end Morning mode now.",
                    color = FlDim,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                            .clickable { confirmClose = false }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Cancel", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }
                    Spacer(Modifier.size(12.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(FlMorning.copy(alpha = 0.14f))
                            .border(1.dp, FlMorning, RoundedCornerShape(12.dp))
                            .clickable {
                                confirmClose = false
                                onClose()
                            }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Exit", color = FlMorning, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskRowItem(number: Int, run: TaskRun, cooling: Boolean, cooldownRemaining: Long, onClick: () -> Unit) {
    val locked = run.status == TaskStatus.LOCKED
    val done = run.status == TaskStatus.DONE
    val statusText = when (run.status) {
        TaskStatus.DONE -> "✓ done"
        TaskStatus.RUNNING -> "running — tap to open"
        TaskStatus.READY -> if (cooling) "cooldown ${fmt(cooldownRemaining)}" else "tap to start"
        TaskStatus.LOCKED -> if (cooling && isNextLocked(run)) "cooldown ${fmt(cooldownRemaining)}" else "locked"
    }
    val accent = when {
        done -> FlGreenDot
        locked -> FlDim
        else -> FlMorning
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, if (locked) FlBorder else accent.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .clickable(enabled = !locked && !done) { onClick() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(number.toString().padStart(2, '0'), color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        Spacer(Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(run.task.name, color = if (locked) FlDim else FlText, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.height(3.dp))
            Text(
                run.task.timerMinutes?.let { "$it min" } ?: "no timer",
                color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp
            )
        }
        Text(statusText, color = accent, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
    }
}

private fun isNextLocked(run: TaskRun): Boolean = run.status == TaskStatus.LOCKED

@Composable
private fun TaskPage(index: Int, now: Long, onBack: () -> Unit, onCompleted: () -> Unit) {
    val session by MorningTasks.session.collectAsState()
    val s = session
    val run = s?.runs?.getOrNull(index)

    Column(
        modifier = Modifier.fillMaxSize().background(FlBlack).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        Box(
            modifier = Modifier.fillMaxWidth().clickable { onBack() },
        ) {
            Text("‹ back", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        }

        Spacer(Modifier.height(60.dp))

        if (run == null) {
            Text("Task unavailable", color = FlDim, fontFamily = FontFamily.Monospace)
            return@Column
        }

        Text(run.task.name, color = FlText, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 26.sp)
        Spacer(Modifier.height(40.dp))

        val hasTimer = run.task.timerMinutes != null
        val canDone = MorningTasks.canComplete(index)

        when (run.status) {
            TaskStatus.READY -> {
                BigButton(if (hasTimer) "START TIMER" else "START", FlMorning) {
                    MorningTasks.startTask(index)
                }
            }
            TaskStatus.RUNNING -> {
                if (hasTimer) {
                    val remaining = (run.timerEndsAt ?: now) - now
                    if (remaining > 0) {
                        Text(fmt(remaining), color = FlMorning, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 56.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("DONE unlocks when the timer ends", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        Spacer(Modifier.height(30.dp))
                        BigButtonDisabled("DONE")
                    } else {
                        Text("00:00", color = FlGreenDot, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 56.sp)
                        Spacer(Modifier.height(30.dp))
                        BigButton("DONE", FlGreenDot) {
                            MorningTasks.completeTask(index)
                            onCompleted()
                        }
                    }
                } else {
                    BigButton("DONE", FlGreenDot) {
                        MorningTasks.completeTask(index)
                        onCompleted()
                    }
                }
            }
            else -> {
                Text("This task is ${run.status.name.lowercase()}.", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun BigButton(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.5.dp, accent, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = accent, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 1.5.sp)
    }
}

@Composable
private fun BigButtonDisabled(label: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, FlBorder, RoundedCornerShape(16.dp))
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = FlDim, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 1.5.sp)
    }
}

private fun fmt(millis: Long): String {
    val totalSec = (millis / 1000).coerceAtLeast(0)
    val m = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(m, sec)
}
