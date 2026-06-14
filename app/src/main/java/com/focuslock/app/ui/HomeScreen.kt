package com.focuslock.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.focuslock.app.ui.theme.FlBorder
import com.focuslock.app.ui.theme.FlCard
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlEdit
import com.focuslock.app.ui.theme.FlFocus
import com.focuslock.app.ui.theme.FlGreenDot
import com.focuslock.app.ui.theme.FlMorning
import com.focuslock.app.ui.theme.FlNight
import com.focuslock.app.ui.theme.FlText

private data class ModeInfo(
    val name: String,
    val meta: String,
    val icon: String,
    val accent: Color,
    val target: Screen
)

private val modes = listOf(
    ModeInfo("Morning Mode", "05:00 - 11:00  -  Mon-Fri", "\uD83C\uDF05", FlMorning, Screen.EDIT_MORNING),
    ModeInfo("Night Mode", "22:00 - 06:00  -  Auto-closes", "\uD83C\uDF19", FlNight, Screen.EDIT_NIGHT),
    ModeInfo("Focus Mode", "Midday  -  Anti-scroll", "\uD83C\uDFAF", FlFocus, Screen.EDIT_FOCUS),
    ModeInfo("Editing Mode", "Manual  -  On demand", "\u270F\uFE0F", FlEdit, Screen.EDIT_EDITING),
)

@Composable
fun HomeScreen(onNavigate: (Screen) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        Spacer(Modifier.height(28.dp))

        Text(
            text = "FOCUSLOCK",
            color = FlText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 28.sp,
            letterSpacing = 3.sp
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "// select a mode to begin",
            color = FlDim,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )

        Spacer(Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(FlCard)
                .padding(horizontal = 13.dp, vertical = 6.dp)
        ) {
            Spacer(Modifier.size(6.dp).clip(CircleShape).background(FlGreenDot))
            Spacer(Modifier.size(7.dp))
            Text("No active mode", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }

        Spacer(Modifier.height(24.dp))

        modes.forEach { mode ->
            ModeCard(mode) { onNavigate(mode.target) }
            Spacer(Modifier.height(11.dp))
        }

        TestRow("\uD83D\uDD0D  Block test (Stage 4a)") { onNavigate(Screen.STATUS) }
        Spacer(Modifier.height(8.dp))
        TestRow("\uD83C\uDFE0  Launcher test (Stage 4b)") { onNavigate(Screen.LAUNCHER_TEST) }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun TestRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, FlBorder, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
    }
}

@Composable
private fun ModeCard(mode: ModeInfo, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FlCard),
        border = BorderStroke(1.5.dp, mode.accent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(mode.name, color = FlText, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(5.dp))
                Text(mode.meta, color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
            Text(text = mode.icon, fontSize = 30.sp)
        }
    }
}
