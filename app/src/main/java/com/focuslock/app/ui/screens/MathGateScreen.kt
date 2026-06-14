package com.focuslock.app.ui.screens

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslock.app.gate.MathGate
import com.focuslock.app.gate.MathQuestion
import com.focuslock.app.ui.theme.FlBlack
import com.focuslock.app.ui.theme.FlBorder
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlEdit
import com.focuslock.app.ui.theme.FlGreenDot
import com.focuslock.app.ui.theme.FlRed
import com.focuslock.app.ui.theme.FlText

private const val MAX_TRIES_PER_QUESTION = 3  // 1 try + 2 retries

// A full-screen math gate. Answer all [totalQuestions] correctly in a row to
// pass (onPassed). Get one question wrong 3 times -> whole gate restarts with
// a fresh batch. onCancel lets the caller back out (e.g. the mode keeps running).
@Composable
fun MathGateScreen(
    totalQuestions: Int,
    title: String = "EXIT EDITING MODE",
    onPassed: () -> Unit,
    onCancel: () -> Unit
) {
    var batch by remember { mutableStateOf(MathGate.generateBatch(totalQuestions)) }
    var index by remember { mutableStateOf(0) }
    var triesLeft by remember { mutableStateOf(MAX_TRIES_PER_QUESTION) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<Int?>(null) }

    val question: MathQuestion = batch[index]

    fun restartGate() {
        batch = MathGate.generateBatch(totalQuestions)
        index = 0
        triesLeft = MAX_TRIES_PER_QUESTION
        feedback = "Gate reset — starting over with new questions."
        selected = null
    }

    fun answer(option: Int) {
        if (selected != null) return
        selected = option
        if (option == question.correct) {
            // correct -> next question (or pass)
            if (index + 1 >= totalQuestions) {
                onPassed()
            } else {
                index += 1
                triesLeft = MAX_TRIES_PER_QUESTION
                feedback = null
                selected = null
            }
        } else {
            triesLeft -= 1
            if (triesLeft <= 0) {
                restartGate()
            } else {
                feedback = "Wrong. $triesLeft ${if (triesLeft == 1) "try" else "tries"} left on this one."
                selected = null
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlBlack)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(60.dp))
        Text(
            title,
            color = FlEdit,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            letterSpacing = 2.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Question ${index + 1} of $totalQuestions",
            color = FlDim,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(40.dp))
        Text(
            question.prompt,
            color = FlText,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 40.sp
        )
        Spacer(Modifier.height(36.dp))

        question.options.forEach { option ->
            val isWrongPick = selected != null && option == selected && option != question.correct
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        1.5.dp,
                        if (isWrongPick) FlRed else FlBorder,
                        RoundedCornerShape(14.dp)
                    )
                    .background(if (isWrongPick) FlRed.copy(alpha = 0.12f) else Color.Transparent)
                    .clickable { answer(option) }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    option.toString(),
                    color = FlText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 20.sp
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        if (feedback != null) {
            Text(
                feedback!!,
                color = FlRed,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp
            )
        }

        Spacer(Modifier.height(24.dp))
        // Tries indicator
        Text(
            "Tries left on this question: $triesLeft",
            color = FlDim,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )

        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                .clickable { onCancel() }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Cancel — stay in mode",
                color = FlDim,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}
