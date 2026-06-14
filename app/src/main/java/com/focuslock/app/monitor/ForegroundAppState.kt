package com.focuslock.app.monitor

import kotlinx.coroutines.flow.MutableStateFlow

// Shared, in-memory state: the package name of the app currently in the
// foreground, as detected by MonitorService. The UI observes this live.
object ForegroundAppState {
    val currentApp = MutableStateFlow<String?>(null)
    val isMonitoring = MutableStateFlow(false)
}
