package com.focuslock.app.morning

import com.focuslock.app.data.Task
import kotlinx.coroutines.flow.MutableStateFlow

// Per-task runtime status during an active Morning session.
enum class TaskStatus { LOCKED, READY, RUNNING, DONE }

data class TaskRun(
    val task: Task,
    val status: TaskStatus,
    val timerEndsAt: Long? = null   // absolute time the task timer finishes (if running)
)

// The whole Morning task session. Survives navigation because timers are
// tracked as absolute timestamps, not paused counters.
data class MorningSession(
    val runs: List<TaskRun>,
    val cooldownMinutes: Int,
    val cooldownEndsAt: Long? = null,  // if non-null, we're in a cooldown until then
    val allDone: Boolean = false
)

object MorningTasks {
    val session = MutableStateFlow<MorningSession?>(null)
    // Audio gate: false until the user passes the wake-up gate this morning.
    val gatePassed = MutableStateFlow(false)
    // Which calendar day the current session belongs to (epoch day).
    private var sessionEpochDay = -1L

    // Build a fresh session from the morning task list. First task READY,
    // rest LOCKED. No-timer tasks become READY (DONE enabled immediately).
    fun begin(tasks: List<Task>, cooldownMinutes: Int) {
        gatePassed.value = false
        if (tasks.isEmpty()) {
            session.value = MorningSession(runs = emptyList(), cooldownMinutes = cooldownMinutes, allDone = true)
            return
        }
        val runs = tasks.mapIndexed { i, t ->
            TaskRun(task = t, status = if (i == 0) TaskStatus.READY else TaskStatus.LOCKED)
        }
        session.value = MorningSession(runs = runs, cooldownMinutes = cooldownMinutes)
    }

    // Idempotent: builds a fresh session only on a NEW day. If a session
    // already exists for today, it is kept untouched (so recreating the
    // activity / pressing back never resets progress or replays the gate).
    fun ensure(tasks: List<Task>, cooldownMinutes: Int) {
        val today = java.time.LocalDate.now().toEpochDay()
        if (session.value != null && sessionEpochDay == today) return
        sessionEpochDay = today
        begin(tasks, cooldownMinutes)
    }

    fun clear() { session.value = null; gatePassed.value = false; sessionEpochDay = -1L }

    fun passGate() { gatePassed.value = true }

    // Start the timer on the task at [index] (only if READY).
    fun startTask(index: Int) {
        val s = session.value ?: return
        val run = s.runs.getOrNull(index) ?: return
        if (run.status != TaskStatus.READY) return
        val mins = run.task.timerMinutes
        val newRun = if (mins == null) {
            // no timer -> can be marked done immediately; treat as RUNNING with no end
            run.copy(status = TaskStatus.RUNNING, timerEndsAt = null)
        } else {
            run.copy(status = TaskStatus.RUNNING, timerEndsAt = System.currentTimeMillis() + mins * 60_000L)
        }
        session.value = s.copy(runs = s.runs.toMutableList().also { it[index] = newRun })
    }

    // Can the DONE button be tapped for the task at [index] right now?
    fun canComplete(index: Int): Boolean {
        val s = session.value ?: return false
        val run = s.runs.getOrNull(index) ?: return false
        if (run.status != TaskStatus.RUNNING) return false
        val end = run.timerEndsAt ?: return true            // no-timer task
        return System.currentTimeMillis() >= end            // timer finished
    }

    // Mark task done, start cooldown before the next task unlocks.
    fun completeTask(index: Int) {
        val s = session.value ?: return
        if (!canComplete(index)) return
        val runs = s.runs.toMutableList()
        runs[index] = runs[index].copy(status = TaskStatus.DONE, timerEndsAt = null)

        val isLast = index == runs.size - 1
        if (isLast) {
            session.value = s.copy(runs = runs, allDone = true, cooldownEndsAt = null)
        } else {
            // start cooldown; next task unlocks when it ends
            val cooldownEnd = System.currentTimeMillis() + s.cooldownMinutes * 60_000L
            session.value = s.copy(runs = runs, cooldownEndsAt = cooldownEnd)
        }
    }

    // Called periodically: when cooldown ends, unlock the next READY task.
    fun tickUnlock() {
        val s = session.value ?: return
        val cd = s.cooldownEndsAt ?: return
        if (System.currentTimeMillis() < cd) return
        // cooldown finished -> set the first LOCKED task to READY
        val runs = s.runs.toMutableList()
        val nextLocked = runs.indexOfFirst { it.status == TaskStatus.LOCKED }
        if (nextLocked >= 0) {
            runs[nextLocked] = runs[nextLocked].copy(status = TaskStatus.READY)
        }
        session.value = s.copy(runs = runs, cooldownEndsAt = null)
    }
}
