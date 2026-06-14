package com.focuslock.app.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.app.launcher.LauncherActivity
import com.focuslock.app.ui.components.EditHeader
import com.focuslock.app.ui.theme.FlBlack
import com.focuslock.app.ui.theme.FlBorder
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlNight
import com.focuslock.app.ui.theme.FlText

@Composable
fun LauncherTestScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlBlack)
    ) {
        EditHeader("LAUNCHER TEST", FlNight, onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            InfoCard(
                "This shows the lock-home screen (clock + your Morning " +
                "mode allowed apps). 'Preview' is 100% safe — it just " +
                "opens the screen without changing your home button."
            )

            // Safe preview — explicit launch, does NOT change default launcher
            ActionButton("Preview launcher (safe)", accent = FlNight) {
                context.startActivity(Intent(context, LauncherActivity::class.java))
            }

            // Set as default home (real takeover) — opens system Home settings
            ActionButton("Set as home app (real takeover)", accent = FlText) {
                context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            }

            InfoCard(
                "To do the REAL takeover: tap the button above, choose " +
                "FocusLock as the Home app. Your home button will then " +
                "show this lock screen.\n\n" +
                "TO SWITCH BACK: tap 'Home settings' on the lock screen " +
                "(or Settings > Apps > Default apps > Home app) and pick " +
                "'One UI Home' again. You can always switch back."
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun InfoCard(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, FlBorder, RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Text(text, color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
    }
}

@Composable
private fun ActionButton(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.08f))
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = accent, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
    }
}
