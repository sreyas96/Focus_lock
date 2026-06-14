package com.focuslock.app.monitor

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView

// A small always-on-top "EXIT" chip in the top-right, shown while Editing
// mode is active. Tapping it runs onTap (which opens the exit math gate).
object FloatingExit {

    private var view: View? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun show(context: Context, onTap: () -> Unit) {
        if (!Settings.canDrawOverlays(context)) return
        mainHandler.post {
            if (view != null) return@post
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

            val chip = TextView(context).apply {
                text = "  EXIT  "
                setTextColor(Color.WHITE)
                textSize = 13f
                setBackgroundColor(Color.parseColor("#CC00C896"))
                setPadding(24, 14, 24, 14)
                setOnClickListener { onTap() }
            }

            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                x = 24
                y = 120
            }

            try {
                wm.addView(chip, params)
                view = chip
            } catch (e: Exception) {
                view = null
            }
        }
    }

    fun hide(context: Context) {
        mainHandler.post {
            val v = view ?: return@post
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            try { wm.removeView(v) } catch (e: Exception) { }
            view = null
        }
    }
}
