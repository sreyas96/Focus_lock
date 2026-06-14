package com.focuslock.app.morning

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import com.focuslock.app.ui.theme.FlBlack
import com.focuslock.app.ui.theme.FlBorder
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlGreenDot
import com.focuslock.app.ui.theme.FlMorning
import com.focuslock.app.ui.theme.FlText
import kotlinx.coroutines.delay

private enum class GatePhase { IDLE, PLAYING, FINISHED }

// First-unlock-of-the-morning gate: requires headphones, then plays your
// wake-up audio. After it finishes -> Replay / Exit. Exit -> onExit().
@Composable
fun MorningAudioGate(onExit: () -> Unit) {
    val context = LocalContext.current
    var connected by remember { mutableStateOf(HeadphoneDetector.isConnected(context)) }
    var phase by remember { mutableStateOf(GatePhase.IDLE) }
    val player = remember { MediaPlayer() }

    // Block back while gated.
    BackHandler(enabled = true) { /* consume */ }

    // Poll headphone state. If unplugged, stop audio and reset to "connect".
    LaunchedEffect(Unit) {
        while (true) {
            val now = HeadphoneDetector.isConnected(context)
            if (!now && connected) {
                try { if (player.isPlaying) player.stop() } catch (e: Exception) {}
                try { player.reset() } catch (e: Exception) {}
                phase = GatePhase.IDLE
            }
            connected = now
            delay(1000)
        }
    }

    DisposableEffect(Unit) {
        onDispose { try { player.release() } catch (e: Exception) {} }
    }

    fun play() {
        // Load audio by name so the app builds even before you add the file.
        val resId = context.resources.getIdentifier("wake", "raw", context.packageName)
        if (resId == 0) {
            // No audio file present yet -> let the user pass the gate anyway.
            phase = GatePhase.FINISHED
            return
        }
        try {
            player.reset()
            val afd = context.resources.openRawResourceFd(resId)
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            player.setOnCompletionListener { phase = GatePhase.FINISHED }
            player.prepare()
            player.start()
            phase = GatePhase.PLAYING
        } catch (e: Exception) {
            phase = GatePhase.FINISHED
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(FlBlack).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("MORNING", color = FlMorning, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 30.sp, letterSpacing = 4.sp)
        Spacer(Modifier.height(16.dp))

        if (!connected) {
            Text("🎧", fontSize = 44.sp)
            Spacer(Modifier.height(16.dp))
            Text(
                "Connect headphones to begin",
                color = FlText,
                fontFamily = FontFamily.Monospace,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Wired or Bluetooth",
                color = FlDim,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        } else {
            when (phase) {
                GatePhase.IDLE -> {
                    Text("Headphones connected", color = FlGreenDot, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    Spacer(Modifier.height(24.dp))
                    GateButton("▶  PLAY WAKE-UP", FlMorning) { play() }
                }
                GatePhase.PLAYING -> {
                    Text("Playing…", color = FlMorning, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("Keep your headphones on", color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
                GatePhase.FINISHED -> {
                    Text("Done", color = FlGreenDot, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(24.dp))
                    GateButton("↻  REPLAY", FlDim) { play() }
                    Spacer(Modifier.height(12.dp))
                    GateButton("EXIT  →", FlGreenDot) {
                        try { if (player.isPlaying) player.stop() } catch (e: Exception) {}
                        onExit()
                    }
                }
            }
        }
    }
}

@Composable
private fun GateButton(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.5.dp, accent, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = accent, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 1.sp)
    }
}
