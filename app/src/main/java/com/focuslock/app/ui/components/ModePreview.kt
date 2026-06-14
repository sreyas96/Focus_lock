package com.focuslock.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.app.ui.theme.FlBlack

// Wraps a mode's real lock screen for a harmless preview: it renders the
// actual lock home (tasks/checklist tappable) but nothing blocks apps, and a
// "PREVIEW" pill (or back) exits at any time.
@Composable
fun ModePreviewOverlay(
    accent: Color,
    onExit: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(FlBlack)) {
        content()

        BackHandler(enabled = true) { onExit() }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 44.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(accent)
                .clickable { onExit() }
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "PREVIEW",
                color = FlBlack,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.width(10.dp))
            Text("\u2715 exit", color = FlBlack, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }
    }
}
