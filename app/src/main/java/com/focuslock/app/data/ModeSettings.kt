package com.focuslock.app.data

import kotlinx.serialization.Serializable

@Serializable
data class Task(
    val id: Long = 0L,
    val name: String = "",
    val timerMinutes: Int? = null,
    // Which weekdays this task runs (index 0 = Monday ... 6 = Sunday).
    // Used only when Morning's sameTasksEveryDay is false.
    val days: List<Boolean> = listOf(true, true, true, true, true, true, true)
)

@Serializable
data class TimeWindow(
    val start: String = "10:00",
    val end: String = "13:00"
)

@Serializable
data class ModeSettings(
    val startTime: String = "05:00",
    val endTime: String = "11:00",
    val activeDays: List<Boolean> = listOf(true, true, true, true, true, false, false),
    val cooldownMinutes: Int = 5,
    val exitQuestions: Int = 7,
    val noScreensAfter: String = "23:30",
    val tasks: List<Task> = emptyList(),
    val allowedApps: List<String> = emptyList(),
    // Editing mode: apps that require math questions before opening,
    // and how many questions to open them.
    val frictionApps: List<String> = emptyList(),
    val frictionQuestions: Int = 3,
    // Morning per-weekday tasks. When sameTasksEveryDay is true, the single
    // `tasks` list above is used for every day. When false, tasksByDay holds
    // 7 lists (index 0 = Monday ... 6 = Sunday).
    val sameTasksEveryDay: Boolean = true,
    val tasksByDay: List<List<Task>> = listOf(
        emptyList(), emptyList(), emptyList(), emptyList(),
        emptyList(), emptyList(), emptyList()
    ),
    // Morning "Daily Plan": a day marked true here is a REST day (Morning off).
    // A day with no tasks also counts as a rest day automatically.
    val restDays: List<Boolean> = listOf(false, false, false, false, false, false, false),
    // Focus mode "Daily Plan": per-day time window. When sameWindowEveryDay is
    // true, the single startTime/endTime above is used for every day. When
    // false, windowsStart/windowsEnd hold 7 entries (0 = Monday ... 6 = Sunday).
    val sameWindowEveryDay: Boolean = true,
    // Per-day single window for MORNING and NIGHT (used when sameTasksEveryDay
    // is false). Empty = fall back to the shared startTime/endTime for that day.
    val windowsStart: List<String> = emptyList(),
    val windowsEnd: List<String> = emptyList(),
    // Focus mode multiple windows. sharedWindows is used when
    // sameWindowEveryDay is true; otherwise windowsByDay holds 7 lists
    // (0 = Monday ... 6 = Sunday). Focus runs if now is inside ANY window.
    val sharedWindows: List<TimeWindow> = listOf(TimeWindow("10:00", "13:00")),
    val windowsByDay: List<List<TimeWindow>> = listOf(
        listOf(TimeWindow("10:00", "13:00")),
        listOf(TimeWindow("10:00", "13:00")),
        listOf(TimeWindow("10:00", "13:00")),
        listOf(TimeWindow("10:00", "13:00")),
        listOf(TimeWindow("10:00", "13:00")),
        listOf(TimeWindow("10:00", "13:00")),
        listOf(TimeWindow("10:00", "13:00"))
    )
)

@Serializable
data class FocusLockSettings(
    val morning: ModeSettings = ModeSettings(
        startTime = "05:00", endTime = "11:00",
        activeDays = listOf(true, true, true, true, true, false, false),
        cooldownMinutes = 5,
        tasks = listOf(
            Task(id = 1, name = "Brush & hygiene", timerMinutes = null),
            Task(id = 2, name = "Morning walk", timerMinutes = 30),
            Task(id = 3, name = "French - Duolingo", timerMinutes = 20)
        )
    ),
    val night: ModeSettings = ModeSettings(
        startTime = "22:00", endTime = "06:00",
        activeDays = listOf(true, true, true, true, true, true, true),
        noScreensAfter = "23:30"
    ),
    val editing: ModeSettings = ModeSettings(
        startTime = "02:00", endTime = "00:00",
        exitQuestions = 7,
        frictionQuestions = 3
    ),
    val focus: ModeSettings = ModeSettings(
        startTime = "10:00", endTime = "13:00"
    )
)
