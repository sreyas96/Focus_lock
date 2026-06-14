package com.focuslock.app.monitor

import com.focuslock.app.data.FocusLockSettings
import com.focuslock.app.data.ModeSettings
import com.focuslock.app.data.TimeWindow
import java.util.Calendar

// Pure logic: given the current time + settings, decide which scheduled mode
// (if any) should be active right now. Morning and Night are scheduled;
// Editing is manual-only so it's never auto-activated here.
object ScheduleEvaluator {

    data class Decision(
        val kind: ModeKind?,        // null = no scheduled mode active now
        val allowedApps: List<String>,
        val takeOverLauncher: Boolean
    )

    private fun parseMinutes(hhmm: String): Int {
        val p = hhmm.split(":")
        val h = p.getOrNull(0)?.toIntOrNull() ?: 0
        val m = p.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    // activeDays is Mon..Sun (index 0 = Monday). Convert Calendar day to that.
    private fun todayIndexMonFirst(cal: Calendar): Int {
        // Calendar.SUNDAY=1 ... SATURDAY=7. We want Mon=0..Sun=6.
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    // Is a given window active right now, accounting for active days and
    // windows that cross midnight?
    private fun isWindowActive(mode: ModeSettings, cal: Calendar): Boolean {
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val start = parseMinutes(mode.startTime)
        val end = parseMinutes(mode.endTime)
        val todayIdx = todayIndexMonFirst(cal)

        if (start == end) return false // zero-length window

        return if (end > start) {
            // same-day window, e.g. 05:00 -> 11:00
            val dayOn = mode.activeDays.getOrElse(todayIdx) { false }
            dayOn && nowMin >= start && nowMin < end
        } else {
            // crosses midnight, e.g. 22:00 -> 06:00.
            // Evening part (start..24:00) belongs to today's day toggle.
            // Morning part (00:00..end) belongs to the PREVIOUS day's toggle.
            if (nowMin >= start) {
                val dayOn = mode.activeDays.getOrElse(todayIdx) { false }
                dayOn
            } else if (nowMin < end) {
                val prevIdx = (todayIdx + 6) % 7
                val dayOn = mode.activeDays.getOrElse(prevIdx) { false }
                dayOn
            } else {
                false
            }
        }
    }

    // Morning "Daily Plan": runs today if the time window is now AND this day
    // is not a rest day and has at least one task.
    private fun morningRunsOnDay(m: ModeSettings, d: Int): Boolean {
        return if (m.sameTasksEveryDay) {
            m.tasks.isNotEmpty()
        } else {
            val rest = m.restDays.getOrElse(d) { false }
            val hasTasks = m.tasksByDay.getOrElse(d) { emptyList() }.isNotEmpty()
            !rest && hasTasks
        }
    }

    // Night runs every night within its window, EXCEPT days marked as rest.
    // (Per-day rest only applies when sameTasksEveryDay is off.)
    private fun nightRunsOnDay(n: ModeSettings, d: Int): Boolean {
        return if (n.sameTasksEveryDay) true
        else !n.restDays.getOrElse(d) { false }
    }

    private fun nightActiveNow(n: ModeSettings, cal: Calendar): Boolean {
        val d = todayIndexMonFirst(cal)
        if (!nightRunsOnDay(n, d)) return false
        val startStr = if (n.sameTasksEveryDay) n.startTime else n.windowsStart.getOrElse(d) { n.startTime }
        val endStr = if (n.sameTasksEveryDay) n.endTime else n.windowsEnd.getOrElse(d) { n.endTime }
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val start = parseMinutes(startStr)
        val end = parseMinutes(endStr)
        if (start == end) return false
        return if (end > start) {
            nowMin >= start && nowMin < end
        } else {
            nowMin >= start || nowMin < end
        }
    }

    private fun morningActiveNow(m: ModeSettings, cal: Calendar): Boolean {
        val d = todayIndexMonFirst(cal)
        if (!morningRunsOnDay(m, d)) return false
        val startStr = if (m.sameTasksEveryDay) m.startTime else m.windowsStart.getOrElse(d) { m.startTime }
        val endStr = if (m.sameTasksEveryDay) m.endTime else m.windowsEnd.getOrElse(d) { m.endTime }
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val start = parseMinutes(startStr)
        val end = parseMinutes(endStr)
        if (start == end) return false
        return if (end > start) {
            nowMin >= start && nowMin < end
        } else {
            nowMin >= start || nowMin < end
        }
    }

    // Focus mode: midday anti-scroll. Single window per day (step 1).
    // When sameWindowEveryDay is true, uses startTime/endTime for every day;
    // otherwise uses the per-day windowsStart/windowsEnd. A rest day = off.
    // The Focus windows that apply today.
    fun focusWindowsForDay(f: ModeSettings, d: Int): List<TimeWindow> {
        return if (f.sameWindowEveryDay) f.sharedWindows
        else f.windowsByDay.getOrElse(d) { emptyList() }
    }

    private fun nowInWindow(w: TimeWindow, nowMin: Int): Boolean {
        val start = parseMinutes(w.start)
        val end = parseMinutes(w.end)
        if (start == end) return false
        return if (end > start) {
            nowMin >= start && nowMin < end
        } else {
            // window crossing midnight (unusual for a midday mode, but supported)
            nowMin >= start || nowMin < end
        }
    }

    private fun focusActiveNow(f: ModeSettings, cal: Calendar): Boolean {
        // Suppressed right after a gate-exit so it doesn't instantly re-lock.
        if (System.currentTimeMillis() < FocusState.suppressUntilMillis) return false

        val d = todayIndexMonFirst(cal)
        if (!f.sameWindowEveryDay && f.restDays.getOrElse(d) { false }) return false

        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return focusWindowsForDay(f, d).any { nowInWindow(it, nowMin) }
    }

    fun evaluate(settings: FocusLockSettings, cal: Calendar = Calendar.getInstance()): Decision {
        // Night takes priority if both somehow overlap (night is the stricter
        // wind-down); otherwise morning.
        if (nightActiveNow(settings.night, cal)) {
            return Decision(ModeKind.NIGHT, settings.night.allowedApps, takeOverLauncher = true)
        }
        if (morningActiveNow(settings.morning, cal)) {
            return Decision(ModeKind.MORNING, settings.morning.allowedApps, takeOverLauncher = true)
        }
        if (focusActiveNow(settings.focus, cal)) {
            return Decision(ModeKind.FOCUS, settings.focus.allowedApps, takeOverLauncher = true)
        }
        return Decision(null, emptyList(), takeOverLauncher = false)
    }
}
