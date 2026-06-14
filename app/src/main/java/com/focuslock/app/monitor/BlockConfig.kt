package com.focuslock.app.monitor

import kotlinx.coroutines.flow.MutableStateFlow

// Stage 4a TEST config: a single app package to block, chosen in the
// Detection/Block test screen. Everything else stays usable. Later stages
// replace this with the real per-mode allowed/blocked logic.
object BlockConfig {
    val testBlockedApp = MutableStateFlow<String?>(null)
}
