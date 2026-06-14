package com.focuslock.app.launcher

import kotlinx.coroutines.flow.MutableStateFlow

// Tracks which Night checklist items are marked done. Resets each new day.
object NightChecklist {
    val doneIds = MutableStateFlow<Set<Long>>(emptySet())
    private var sessionEpochDay = -1L

    fun ensure(epochDay: Long) {
        if (sessionEpochDay != epochDay) {
            sessionEpochDay = epochDay
            doneIds.value = emptySet()
        }
    }

    fun toggle(id: Long) {
        val s = doneIds.value.toMutableSet()
        if (!s.add(id)) s.remove(id)
        doneIds.value = s
    }

    fun clear() {
        doneIds.value = emptySet()
        sessionEpochDay = -1L
    }
}
