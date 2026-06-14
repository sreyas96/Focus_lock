package com.focuslock.app.monitor

import android.content.Context
import java.util.Calendar

object ModeController {

    fun parseMinutes(hhmm: String): Int {
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    fun endAtFromClock(endHHMM: String): Long {
        val end = parseMinutes(endHHMM)
        val c = Calendar.getInstance()
        val nowMin = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        c.set(Calendar.HOUR_OF_DAY, end / 60)
        c.set(Calendar.MINUTE, end % 60)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        if (end <= nowMin) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    fun endAtFromDuration(durationHHMM: String): Long {
        val mins = parseMinutes(durationHHMM)
        return System.currentTimeMillis() + mins * 60_000L
    }

    fun startMode(
        context: Context,
        kind: ModeKind,
        allowedApps: List<String>,
        endAtMillis: Long,
        takeOverLauncher: Boolean,
        frictionApps: List<String> = emptyList(),
        frictionQuestions: Int = 3
    ) {
        ActiveMode.state.value = ActiveModeState(
            kind = kind,
            allowedApps = allowedApps,
            endAtMillis = endAtMillis,
            takeOverLauncher = takeOverLauncher,
            manual = true,
            frictionApps = frictionApps,
            frictionQuestions = frictionQuestions
        )
        MonitorService.start(context)
    }

    fun stopMode(context: Context) {
        ActiveMode.state.value = null
        FrictionState.clearAll()
        OverlayManager.hide(context)
    }
}
