package com.focuslock.app.monitor

import kotlinx.coroutines.flow.MutableStateFlow

enum class ModeKind { MORNING, NIGHT, EDITING, FOCUS }

data class ActiveModeState(
    val kind: ModeKind,
    val allowedApps: List<String>,
    val endAtMillis: Long,
    val takeOverLauncher: Boolean,
    val manual: Boolean,
    val frictionApps: List<String> = emptyList(),
    val frictionQuestions: Int = 3
)

object ActiveMode {
    val state = MutableStateFlow<ActiveModeState?>(null)
}
