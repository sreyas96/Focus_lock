package com.focuslock.app.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// Restarts the monitor service when the phone finishes booting, so the
// schedule keeps enforcing after a restart without the user opening the app.
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "android.intent.action.LOCKED_BOOT_COMPLETED"
        ) {
            try {
                MonitorService.start(context.applicationContext)
            } catch (e: Exception) {
                // ignore; user can start it manually if the OS blocked it
            }
        }
    }
}
