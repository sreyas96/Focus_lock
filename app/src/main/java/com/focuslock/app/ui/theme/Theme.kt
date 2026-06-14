package com.focuslock.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val FocusLockColorScheme = darkColorScheme(
    primary = FlMorning,
    background = FlBlack,
    surface = FlCard,
    onPrimary = FlBlack,
    onBackground = FlText,
    onSurface = FlText,
)

@Composable
fun FocusLockTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        val window = (view.context as Activity).window
        window.statusBarColor = FlBlack.toArgb()
        window.navigationBarColor = FlBlack.toArgb()
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
    }

    MaterialTheme(
        colorScheme = FocusLockColorScheme,
        typography = FocusLockTypography,
        content = content
    )
}
