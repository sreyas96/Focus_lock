package com.focuslock.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.focuslock.app.monitor.ActiveMode
import com.focuslock.app.monitor.ModeController
import com.focuslock.app.monitor.ModeKind

@Composable
fun ModeControlBar(
    kind: ModeKind,
    accent: Color,
    allowedApps: List<String>,
    endAtMillis: () -> Long,
    takeOverLauncher: Boolean,
    requireMathGateToStop: Boolean = false,
    exitQuestions: Int = 0,
    frictionApps: List<String> = emptyList(),
    frictionQuestions: Int = 3
) {
    val context = LocalContext.current
    val active by ActiveMode.state.collectAsState()
    val isThisActive = active?.kind == kind

    var gateOpen by remember { mutableStateOf(false) }

    Column {
        if (!isThisActive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.12f))
                    .border(1.dp, accent, RoundedCornerShape(16.dp))
                    .clickable {
                        ModeController.startMode(
                            context = context,
                            kind = kind,
                            allowedApps = allowedApps,
                            endAtMillis = endAtMillis(),
                            takeOverLauncher = takeOverLauncher,
                            frictionApps = frictionApps,
                            frictionQuestions = frictionQuestions
                        )
                    }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "START THIS MODE NOW",
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.5.sp
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent, RoundedCornerShape(16.dp))
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "● MODE ACTIVE — enforcing now",
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(8.dp))

            if (requireMathGateToStop) {
                // Real exit: must pass the math gate.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .clickable { gateOpen = true }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "EXIT MODE — answer $exitQuestions questions",
                        color = accent,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                }
            } else {
                // Testing-only force stop (Morning/Night for now).
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                        .clickable { ModeController.stopMode(context) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Force stop (testing only)",
                        color = Color(0x88FFFFFF),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }

    if (gateOpen) {
        Dialog(
            onDismissRequest = { gateOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            MathGateScreen(
                totalQuestions = exitQuestions.coerceAtLeast(1),
                title = "EXIT EDITING MODE",
                onPassed = {
                    gateOpen = false
                    ModeController.stopMode(context)
                },
                onCancel = { gateOpen = false }
            )
        }
    }
}
