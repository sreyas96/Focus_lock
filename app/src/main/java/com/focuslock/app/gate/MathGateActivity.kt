package com.focuslock.app.gate

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.focuslock.app.monitor.FocusState
import com.focuslock.app.monitor.FrictionState
import com.focuslock.app.monitor.ModeController
import com.focuslock.app.ui.screens.MathGateScreen
import com.focuslock.app.ui.theme.FocusLockTheme

// Full-screen activity hosting the math gate. Two modes:
//  - "exit"   : passing stops the active mode.
//  - "unlock" : passing grants a friction app a grace window, then opens it.
class MathGateActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_EXIT
        val questions = intent.getIntExtra(EXTRA_QUESTIONS, 3).coerceAtLeast(1)
        val pkg = intent.getStringExtra(EXTRA_PACKAGE)
        val suppressUntil = intent.getLongExtra(EXTRA_SUPPRESS_UNTIL, 0L)
        val isExit = mode == MODE_EXIT || mode == MODE_EXIT_FOCUS

        setContent {
            FocusLockTheme {
                MathGateScreen(
                    totalQuestions = questions,
                    title = when (mode) {
                        MODE_EXIT_FOCUS -> "EXIT FOCUS MODE"
                        MODE_EXIT -> "EXIT EDITING MODE"
                        else -> "UNLOCK APP"
                    },
                    onPassed = {
                        if (isExit) {
                            if (mode == MODE_EXIT_FOCUS) {
                                FocusState.suppressUntilMillis = suppressUntil
                            }
                            ModeController.stopMode(this)
                            finish()
                        } else if (pkg != null) {
                            // grant a 3-minute grace, then open the app
                            FrictionState.grant(pkg, System.currentTimeMillis() + 3 * 60_000L)
                            finish()
                            val launch = packageManager.getLaunchIntentForPackage(pkg)
                            if (launch != null) startActivity(launch)
                        } else {
                            finish()
                        }
                    },
                    onCancel = {
                        finish()
                        if (!isExit) goHome()
                    }
                )
            }
        }
    }

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    companion object {
        const val EXTRA_MODE = "mode"
        const val EXTRA_QUESTIONS = "questions"
        const val EXTRA_PACKAGE = "package"
        const val MODE_EXIT = "exit"
        const val MODE_EXIT_FOCUS = "exit_focus"
        const val MODE_UNLOCK = "unlock"
        const val EXTRA_SUPPRESS_UNTIL = "suppress_until"

        fun exit(context: Context, questions: Int) {
            context.startActivity(
                Intent(context, MathGateActivity::class.java).apply {
                    putExtra(EXTRA_MODE, MODE_EXIT)
                    putExtra(EXTRA_QUESTIONS, questions)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }

        fun exitFocus(context: Context, questions: Int, suppressUntilMillis: Long) {
            context.startActivity(
                Intent(context, MathGateActivity::class.java).apply {
                    putExtra(EXTRA_MODE, MODE_EXIT_FOCUS)
                    putExtra(EXTRA_QUESTIONS, questions)
                    putExtra(EXTRA_SUPPRESS_UNTIL, suppressUntilMillis)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }

        fun unlock(context: Context, questions: Int, pkg: String) {
            context.startActivity(
                Intent(context, MathGateActivity::class.java).apply {
                    putExtra(EXTRA_MODE, MODE_UNLOCK)
                    putExtra(EXTRA_QUESTIONS, questions)
                    putExtra(EXTRA_PACKAGE, pkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}
