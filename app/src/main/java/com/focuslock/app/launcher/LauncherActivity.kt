package com.focuslock.app.launcher

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.focuslock.app.MainActivity
import com.focuslock.app.data.FocusLockSettings
import com.focuslock.app.data.rememberInstalledApps
import com.focuslock.app.data.rememberSettingsRepository
import com.focuslock.app.monitor.ActiveMode
import com.focuslock.app.monitor.ModeController
import com.focuslock.app.monitor.ModeKind
import com.focuslock.app.monitor.ScheduleEvaluator
import com.focuslock.app.morning.MorningAudioGate
import com.focuslock.app.morning.MorningLatch
import com.focuslock.app.morning.MorningLockHome
import com.focuslock.app.morning.MorningTasks
import com.focuslock.app.ui.theme.FlEdit
import com.focuslock.app.ui.theme.FlNight
import com.focuslock.app.ui.theme.FlText
import com.focuslock.app.ui.theme.FocusLockTheme
import kotlinx.coroutines.delay

class LauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FocusLockTheme {
                val repo = rememberSettingsRepository()
                val settings by repo.settingsFlow.collectAsState(initial = FocusLockSettings())
                val active by ActiveMode.state.collectAsState()
                val gatePassed by com.focuslock.app.morning.MorningTasks.gatePassed.collectAsState()
                val (loading, apps) = rememberInstalledApps()

                var tick by remember { mutableStateOf(System.currentTimeMillis()) }
                LaunchedEffect(Unit) {
                    while (true) {
                        tick = System.currentTimeMillis()
                        MorningTasks.tickUnlock()
                        delay(1000)
                    }
                }
                val scheduleDecision = remember(settings, tick) {
                    ScheduleEvaluator.evaluate(settings)
                }

                val baseKind: ModeKind? = active?.kind ?: scheduleDecision.kind

                // MORNING LATCH (display-level, independent of the monitor service).
                // Once Morning's window has started today, latch it; keep showing
                // Morning until the user taps X (handled in onClose) or the day ends.
                // If another mode takes over (Night/Focus/Editing), drop the latch.
                LaunchedEffect(baseKind) {
                    when (baseKind) {
                        ModeKind.MORNING -> MorningLatch.latch(this@LauncherActivity)
                        ModeKind.NIGHT, ModeKind.FOCUS, ModeKind.EDITING ->
                            MorningLatch.clear(this@LauncherActivity)
                        else -> { /* no scheduled/active mode: leave latch as-is */ }
                    }
                }
                val morningLatched = remember(tick) {
                    MorningLatch.isLatchedToday(this@LauncherActivity)
                }

                val effectiveKind: ModeKind? = when {
                    baseKind != null -> baseKind
                    morningLatched -> ModeKind.MORNING
                    else -> null
                }
                val showLock = effectiveKind != null
                val lockAllowed = active?.allowedApps ?: when {
                    scheduleDecision.kind != null -> scheduleDecision.allowedApps
                    effectiveKind == ModeKind.MORNING -> settings.morning.allowedApps // latched
                    else -> emptyList()
                }

                // Ensure the Morning session exists while Morning is active.
                // ensure() is idempotent per-day, so a recreate/back never resets
                // progress or replays the gate. We intentionally do NOT clear on a
                // transient non-Morning flicker (e.g. settings still loading).
                val morningActive = effectiveKind == ModeKind.MORNING
                LaunchedEffect(morningActive, settings.morning) {
                    if (morningActive) {
                        val m = settings.morning
                        val dayIdx = (java.time.LocalDate.now().dayOfWeek.value - 1).coerceIn(0, 6)
                        val todaysTasks = if (m.sameTasksEveryDay) m.tasks
                            else m.tasksByDay.getOrElse(dayIdx) { emptyList() }
                        MorningTasks.ensure(todaysTasks, m.cooldownMinutes)
                    }
                }

                // Night checklist: reset the "done" marks each new day.
                val nightActive = effectiveKind == ModeKind.NIGHT
                LaunchedEffect(nightActive) {
                    if (nightActive) {
                        NightChecklist.ensure(java.time.LocalDate.now().toEpochDay())
                    }
                }
                // Morning close button shows only when the current time is OUTSIDE
                // the Morning window (i.e. a manual off-schedule run).
                val morningOutsideWindow = run {
                    val m = settings.morning
                    val cal = java.util.Calendar.getInstance()
                    val d = (java.time.LocalDate.now().dayOfWeek.value - 1).coerceIn(0, 6)
                    // Resolve TODAY'S window the SAME way ScheduleEvaluator does:
                    // per-day windows when "same every day" is off, else the shared window.
                    // (Previously this only checked the shared start/end, so a per-day
                    // window made the X appear even while inside the real window.)
                    val startStr = if (m.sameTasksEveryDay) m.startTime else m.windowsStart.getOrElse(d) { m.startTime }
                    val endStr = if (m.sameTasksEveryDay) m.endTime else m.windowsEnd.getOrElse(d) { m.endTime }
                    val nowMin = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
                    val start = ModeController.parseMinutes(startStr)
                    val end = ModeController.parseMinutes(endStr)
                    val inWindow = if (start == end) false
                        else if (end > start) nowMin in start until end
                        else (nowMin >= start || nowMin < end)
                    !inWindow
                }
                val showMorningClose = (effectiveKind == ModeKind.MORNING) && morningOutsideWindow

                // Tonight's checklist for the Night lock home.
                // Today's Focus window END time in millis (used to suppress
                // re-activation after the user passes the exit gate).
                val focusWindowEndMillis = run {
                    val f = settings.focus
                    val cal = java.util.Calendar.getInstance()
                    val dayIdx = (java.time.LocalDate.now().dayOfWeek.value - 1).coerceIn(0, 6)
                    val nowMin = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
                    fun pm(s: String): Int {
                        val p = s.split(":")
                        return (p.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (p.getOrNull(1)?.toIntOrNull() ?: 0)
                    }
                    // Find the window that currently contains "now"; suppress until its end.
                    val windows = ScheduleEvaluator.focusWindowsForDay(f, dayIdx)
                    val current = windows.firstOrNull { w ->
                        val st = pm(w.start); val en = pm(w.end)
                        if (st == en) false
                        else if (en > st) nowMin >= st && nowMin < en
                        else nowMin >= st || nowMin < en
                    }
                    if (current == null) {
                        System.currentTimeMillis() // not in a scheduled window (manual run): no suppression
                    } else {
                        val ep = current.end.split(":")
                        val h = ep.getOrNull(0)?.toIntOrNull() ?: 0
                        val m = ep.getOrNull(1)?.toIntOrNull() ?: 0
                        val end = cal.clone() as java.util.Calendar
                        end.set(java.util.Calendar.HOUR_OF_DAY, h)
                        end.set(java.util.Calendar.MINUTE, m)
                        end.set(java.util.Calendar.SECOND, 0)
                        if (end.timeInMillis <= System.currentTimeMillis()) {
                            end.add(java.util.Calendar.DAY_OF_YEAR, 1)
                        }
                        end.timeInMillis
                    }
                }

                val nightTasks = run {
                    val n = settings.night
                    val dayIdx = (java.time.LocalDate.now().dayOfWeek.value - 1).coerceIn(0, 6)
                    if (n.sameTasksEveryDay) n.tasks
                    else n.tasksByDay.getOrElse(dayIdx) { emptyList() }
                }

                BackHandler(enabled = !showLock) { /* normal home: do nothing */ }

                val launch: (String) -> Unit = { pkg ->
                    val intent = packageManager.getLaunchIntentForPackage(pkg)
                    if (intent != null) startActivity(intent)
                    else Toast.makeText(this, "Can't open this app", Toast.LENGTH_SHORT).show()
                }
                val openHomeSettings = { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }

                when {
                    effectiveKind == ModeKind.MORNING && !gatePassed -> {
                        MorningAudioGate(
                            onExit = { com.focuslock.app.morning.MorningTasks.passGate() }
                        )
                    }
                    effectiveKind == ModeKind.MORNING -> {
                        MorningLockHome(
                            apps = apps,
                            allowedPackages = lockAllowed,
                            onLaunchApp = launch,
                            onOpenHomeSettings = openHomeSettings,
                            showClose = showMorningClose,
                            onClose = {
                                MorningLatch.clear(this@LauncherActivity)
                                com.focuslock.app.monitor.ModeController.stopMode(this@LauncherActivity)
                                com.focuslock.app.morning.MorningTasks.clear()
                            }
                        )
                    }
                    effectiveKind == ModeKind.FOCUS -> {
                        FocusLockHome(
                            apps = apps,
                            allowedPackages = lockAllowed,
                            onLaunchApp = launch,
                            onOpenHomeSettings = openHomeSettings,
                            onExit = {
                                com.focuslock.app.gate.MathGateActivity.exitFocus(
                                    this@LauncherActivity, 6, focusWindowEndMillis
                                )
                            }
                        )
                    }
                    showLock -> {
                        val mLabel: String
                        val mSub: String?
                        val mAccent = when (effectiveKind) {
                            ModeKind.NIGHT -> { mLabel = "NIGHT MODE"; mSub = "// wind down"; FlNight }
                            ModeKind.EDITING -> { mLabel = "EDITING MODE"; mSub = null; FlEdit }
                            else -> { mLabel = "FOCUSLOCK"; mSub = null; FlText }
                        }
                        LauncherHome(
                            allowedPackages = lockAllowed,
                            apps = apps,
                            loading = loading,
                            onLaunchApp = launch,
                            onOpenHomeSettings = openHomeSettings,
                            tasks = nightTasks,
                            modeLabel = mLabel,
                            subtitle = mSub,
                            accent = mAccent,
                            editGearKind = if (effectiveKind == ModeKind.NIGHT) ModeKind.NIGHT else null
                        )
                    }
                    else -> {
                        NormalHome(
                            apps = apps,
                            loading = loading,
                            onLaunchApp = launch,
                            onOpenSettings = { startActivity(Intent(this, MainActivity::class.java)) },
                            onSwitchLauncher = openHomeSettings
                        )
                    }
                }
            }
        }
    }
}
