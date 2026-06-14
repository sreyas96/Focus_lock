package com.focuslock.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.focuslock.app.data.FocusLockSettings
import com.focuslock.app.data.rememberSettingsRepository
import com.focuslock.app.ui.HomeScreen
import com.focuslock.app.ui.Screen
import com.focuslock.app.ui.screens.EditingEditScreen
import com.focuslock.app.ui.screens.FocusEditScreen
import com.focuslock.app.ui.screens.LauncherTestScreen
import com.focuslock.app.ui.screens.MorningEditScreen
import com.focuslock.app.ui.screens.NightEditScreen
import com.focuslock.app.ui.screens.StatusScreen
import com.focuslock.app.ui.theme.FocusLockTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openEditor = intent.getStringExtra("open_editor")
        setContent {
            FocusLockTheme {
                FocusLockApp(initialEditor = openEditor, onFinish = { finish() })
            }
        }
    }
}

@Composable
fun FocusLockApp(initialEditor: String? = null, onFinish: () -> Unit = {}) {
    val startScreen = when (initialEditor) {
        "MORNING" -> Screen.EDIT_MORNING
        "NIGHT" -> Screen.EDIT_NIGHT
        "EDITING" -> Screen.EDIT_EDITING
        "FOCUS" -> Screen.EDIT_FOCUS
        else -> Screen.HOME
    }
    val directLaunch = initialEditor != null
    var currentScreen by remember { mutableStateOf(startScreen) }

    val repository = rememberSettingsRepository()
    val scope = rememberCoroutineScope()
    val settings by repository.settingsFlow.collectAsState(initial = FocusLockSettings())

    fun save(newSettings: FocusLockSettings) {
        scope.launch { repository.save(newSettings) }
    }

    BackHandler(enabled = directLaunch || currentScreen != Screen.HOME) {
        if (directLaunch) onFinish() else currentScreen = Screen.HOME
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { _ ->
        val goHome = { if (directLaunch) onFinish() else { currentScreen = Screen.HOME } }
        when (currentScreen) {
            Screen.HOME -> HomeScreen(onNavigate = { currentScreen = it })
            Screen.EDIT_MORNING -> MorningEditScreen(
                settings = settings.morning,
                onUpdate = { save(settings.copy(morning = it)) },
                onBack = goHome
            )
            Screen.EDIT_NIGHT -> NightEditScreen(
                settings = settings.night,
                onUpdate = { save(settings.copy(night = it)) },
                onBack = goHome
            )
            Screen.EDIT_EDITING -> EditingEditScreen(
                settings = settings.editing,
                onUpdate = { save(settings.copy(editing = it)) },
                onBack = goHome
            )
            Screen.EDIT_FOCUS -> FocusEditScreen(
                settings = settings.focus,
                onUpdate = { save(settings.copy(focus = it)) },
                onBack = goHome
            )
            Screen.STATUS -> StatusScreen(onBack = goHome)
            Screen.LAUNCHER_TEST -> LauncherTestScreen(onBack = goHome)
        }
    }
}
