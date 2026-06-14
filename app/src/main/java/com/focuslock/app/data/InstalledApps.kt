package com.focuslock.app.data

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// A launchable app on the device. icon is runtime-only (not saved).
data class InstalledApp(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?
)

// Query only apps that have a launcher icon — this naturally excludes
// background/system components like "Android System" or "AI Core".
fun loadLaunchableApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val resolveInfos = pm.queryIntentActivities(intent, 0)
    return resolveInfos.mapNotNull { ri ->
        val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
        if (pkg == context.packageName) return@mapNotNull null // hide FocusLock itself
        val label = ri.loadLabel(pm).toString()
        val icon = try {
            ri.loadIcon(pm).toBitmap(width = 108, height = 108).asImageBitmap()
        } catch (e: Exception) {
            null
        }
        InstalledApp(pkg, label, icon)
    }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

// Loads the app list once, off the main thread, with a loading flag.
@Composable
fun rememberInstalledApps(): Pair<Boolean, List<InstalledApp>> {
    val context = LocalContext.current
    var loading by remember { mutableStateOf(true) }
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { loadLaunchableApps(context) }
        apps = loaded
        loading = false
    }
    return loading to apps
}
