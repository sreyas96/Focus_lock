package com.focuslock.app.monitor

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

object OverlayManager {

    private var overlayView: View? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    // Resolve a human-friendly app name from a package; fall back to package.
    private fun labelFor(context: Context, pkg: String): String {
        return try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }
    }

    fun show(context: Context, blockedPackage: String) {
        if (!Settings.canDrawOverlays(context)) return
        mainHandler.post {
            if (overlayView != null) return@post
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val root = buildOverlay(context, blockedPackage)
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.OPAQUE
            )
            try {
                wm.addView(root, params)
                overlayView = root
            } catch (e: Exception) {
                overlayView = null
            }
        }
    }

    fun hide(context: Context) {
        mainHandler.post {
            val v = overlayView ?: return@post
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            try { wm.removeView(v) } catch (e: Exception) { }
            overlayView = null
        }
    }

    private fun buildOverlay(context: Context, blockedPackage: String): View {
        val label = labelFor(context, blockedPackage)

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            setPadding(60, 60, 60, 60)
        }
        val title = TextView(context).apply {
            text = "BLOCKED"
            setTextColor(Color.parseColor("#FF4757"))
            textSize = 34f
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(context).apply {
            text = "$label is blocked by FocusLock"
            setTextColor(Color.parseColor("#FFFFFF"))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 30, 0, 6)
        }
        val pkgLine = TextView(context).apply {
            text = blockedPackage
            setTextColor(Color.parseColor("#6E6E6E"))
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 60)
        }
        val homeButton = Button(context).apply {
            text = "GO HOME"
            setOnClickListener {
                val home = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(home)
                hide(context)
            }
        }
        container.addView(title)
        container.addView(subtitle)
        container.addView(pkgLine)
        container.addView(homeButton)
        return container
    }
}
