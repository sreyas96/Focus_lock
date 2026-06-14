package com.focuslock.app.monitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.focuslock.app.data.FocusLockSettings
import com.focuslock.app.data.SettingsRepository
import com.focuslock.app.gate.MathGateActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// build-marker: latch v3 (force recompile so the Morning latch lands in the APK)
class MonitorService : Service() {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    @Volatile private var latestSettings = FocusLockSettings()
    @Volatile private var launcherPkgs: Set<String> = emptySet()
    @Volatile private var launchablePkgs: Set<String> = emptySet()

    // debounce gate launches so we don't spam the activity
    @Volatile private var lastGatePkg: String? = null
    @Volatile private var lastGateAt: Long = 0L

    private val alwaysAllow = setOf(
        "com.android.systemui",
        "com.google.android.dialer",
        "com.samsung.android.dialer",
        "com.android.phone",
        "com.android.settings",
        "com.samsung.android.incallui",
        "com.android.incallui"
    )

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        launcherPkgs = SystemApps.launcherPackages(this)
        launchablePkgs = SystemApps.launchablePackages(this)
        val repo = SettingsRepository(applicationContext)
        scope.launch { repo.settingsFlow.collect { latestSettings = it } }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        ForegroundAppState.isMonitoring.value = true
        scope.launch {
            while (isActive) {
                tick()
                delay(1000)
            }
        }
        return START_STICKY
    }

    private fun tick() {
        val current = ForegroundDetector.currentForegroundApp(this)
        if (current != null) ForegroundAppState.currentApp.value = current

        val active = ActiveMode.state.value
        manageExitButton(active)

        if (active != null && active.manual) {
            if (System.currentTimeMillis() >= active.endAtMillis) {
                ActiveMode.state.value = null
                FrictionState.clearAll()
                OverlayManager.hide(this)
                return
            }
            enforce(active, current)
            return
        }

        val decision = ScheduleEvaluator.evaluate(latestSettings)
        if (decision.kind != null) {
            if (active == null || active.kind != decision.kind || active.manual) {
                ActiveMode.state.value = ActiveModeState(
                    kind = decision.kind,
                    allowedApps = decision.allowedApps,
                    endAtMillis = Long.MAX_VALUE,
                    takeOverLauncher = decision.takeOverLauncher,
                    // Morning LATCHES (manual=true): it stays active after its
                    // time window ends, until the user closes it with the X.
                    // Night stays schedule-driven (auto-closes at window end).
                    manual = decision.kind == ModeKind.MORNING
                    // scheduled modes have no friction (Editing is manual-only)
                )
            }
            val effective = ActiveMode.state.value
            if (effective != null) enforce(effective, current)
        } else {
            if (active != null && !active.manual) ActiveMode.state.value = null
            val testBlocked = BlockConfig.testBlockedApp.value
            if (ActiveMode.state.value == null && testBlocked != null &&
                current == testBlocked && current != packageName) {
                OverlayManager.show(this, testBlocked)
            } else {
                OverlayManager.hide(this)
            }
        }
    }

    private fun enforce(active: ActiveModeState, current: String?) {
        if (current == null) return

        // Friction apps: if a tagged app is open and not currently granted,
        // launch the math gate (debounced) instead of blocking.
        if (current in active.frictionApps && !FrictionState.isGranted(current)) {
            val now = System.currentTimeMillis()
            val sameRecently = current == lastGatePkg && (now - lastGateAt) < 4000
            if (!sameRecently) {
                lastGatePkg = current
                lastGateAt = now
                OverlayManager.hide(this)
                try {
                    MathGateActivity.unlock(this, active.frictionQuestions, current)
                } catch (e: Exception) { }
            }
            return
        }

        val allowed = current == packageName ||
                current in active.allowedApps ||
                current in alwaysAllow ||
                current in launcherPkgs ||
                FrictionState.isGranted(current) ||
                current !in launchablePkgs
        if (!allowed) OverlayManager.show(this, current) else OverlayManager.hide(this)
    }

    // Show a floating EXIT chip while Editing mode is active.
    private fun manageExitButton(active: ActiveModeState?) {
        if (active != null && active.kind == ModeKind.EDITING) {
            FloatingExit.show(this) {
                MathGateActivity.exit(this, latestSettings.editing.exitQuestions)
            }
        } else {
            FloatingExit.hide(this)
        }
    }

    override fun onDestroy() {
        FloatingExit.hide(this)
        OverlayManager.hide(this)
        scope.cancel()
        ForegroundAppState.isMonitoring.value = false
        super.onDestroy()
    }

    private fun startAsForeground() {
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("FocusLock active")
            .setContentText("Monitoring for focus modes")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun createChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID, "FocusLock Monitoring", NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Keeps FocusLock running to enforce focus modes" }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "focuslock_monitor"
        private const val NOTIF_ID = 1001
        fun start(context: Context) {
            context.startForegroundService(Intent(context, MonitorService::class.java))
        }
        fun stop(context: Context) {
            context.stopService(Intent(context, MonitorService::class.java))
        }
    }
}
