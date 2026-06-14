package com.focuslock.app.launcher

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.focuslock.app.MainActivity
import com.focuslock.app.monitor.ModeKind
import com.focuslock.app.ui.theme.FlBorder
import com.focuslock.app.ui.theme.FlCard
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlEdit
import com.focuslock.app.ui.theme.FlFocus
import com.focuslock.app.ui.theme.FlMorning
import com.focuslock.app.ui.theme.FlNight
import com.focuslock.app.ui.theme.FlText

private data class EditTarget(val kind: ModeKind, val label: String, val accent: Color)

private val allTargets = listOf(
    EditTarget(ModeKind.MORNING, "Morning Mode", FlMorning),
    EditTarget(ModeKind.NIGHT, "Night Mode", FlNight),
    EditTarget(ModeKind.EDITING, "Editing Mode", FlEdit),
    EditTarget(ModeKind.FOCUS, "Focus Mode", FlFocus)
)

// A small gear button (place bottom-right via the modifier) that opens a popup
// letting you edit the OTHER modes while the current one stays active. The
// current mode is excluded so you can't change/close it mid-window.
@Composable
fun ModeEditGear(currentKind: ModeKind, accent: Color, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Box(
        modifier = modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(FlCard)
            .border(1.dp, accent.copy(alpha = 0.5f), CircleShape)
            .clickable { open = true },
        contentAlignment = Alignment.Center
    ) {
        Text("\u2699", color = accent, fontFamily = FontFamily.Monospace, fontSize = 20.sp)
    }

    if (open) {
        val targets = allTargets.filter { it.kind != currentKind }
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 30.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0A0A0A))
                    .border(1.dp, FlBorder, RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Text(
                    "EDIT A MODE",
                    color = FlDim,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Your current mode stays active.",
                    color = FlDim,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
                Spacer(Modifier.height(16.dp))
                targets.forEach { t ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(t.accent.copy(alpha = 0.08f))
                            .border(1.dp, t.accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .clickable {
                                open = false
                                context.startActivity(
                                    Intent(context, MainActivity::class.java).apply {
                                        putExtra("open_editor", t.kind.name)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(t.accent))
                        Spacer(Modifier.size(12.dp))
                        Text(
                            t.label,
                            color = FlText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                        .clickable { open = false }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                }
            }
        }
    }
}
