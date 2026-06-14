package com.focuslock.app.monitor

import android.content.Context
import android.content.Intent

// Identifies which packages are launchers (home apps) and which are real
// launchable apps. Used so we ONLY block apps the user can actually open,
// and never block the home screen / system services.
object SystemApps {

    // All apps that can act as the home screen (any installed launcher).
    fun launcherPackages(context: Context): Set<String> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        return pm.queryIntentActivities(intent, 0)
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()
    }

    // All apps with a launcher icon (the ones a user can open from the drawer).
    fun launchablePackages(context: Context): Set<String> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return pm.queryIntentActivities(intent, 0)
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()
    }
}
