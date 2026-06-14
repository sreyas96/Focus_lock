package com.focuslock.app.morning

import android.content.Context

// Persisted "Morning is latched" flag, owned by the LAUNCHER (not the monitor
// service). Once Morning's scheduled window has started on a given day, Morning
// stays shown until the user taps the X (or the day rolls over) - regardless of
// whether the monitor service's in-memory ActiveMode is visible here. This is
// what makes Morning "auto-start but never auto-close".
object MorningLatch {
    private const val PREFS = "focuslock_morning_latch"
    private const val KEY_DAY = "latched_day" // epochDay it was latched for; -1 = none

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun today(): Long = java.time.LocalDate.now().toEpochDay()

    fun latch(context: Context) {
        prefs(context).edit().putLong(KEY_DAY, today()).apply()
    }

    fun clear(context: Context) {
        prefs(context).edit().putLong(KEY_DAY, -1L).apply()
    }

    fun isLatchedToday(context: Context): Boolean =
        prefs(context).getLong(KEY_DAY, -1L) == today()
}
