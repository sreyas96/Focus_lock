package com.focuslock.app.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// A tiny helper that gives Composables access to settings + a way to save.
// Uses Compose state so the UI updates automatically when settings change.
class SettingsHolder(
    private val repository: SettingsRepository,
    private val scope: CoroutineScope
) {
    val settings: State<FocusLockSettings>
        @Composable get() = repository.settingsFlow.collectAsState(initial = FocusLockSettings())

    fun update(transform: (FocusLockSettings) -> FocusLockSettings, current: FocusLockSettings) {
        scope.launch {
            repository.save(transform(current))
        }
    }
}

@Composable
fun rememberSettingsRepository(): SettingsRepository {
    val context = LocalContext.current.applicationContext
    return remember { SettingsRepository(context) }
}
