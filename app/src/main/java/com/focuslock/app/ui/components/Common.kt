package com.focuslock.app.ui.components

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
import com.focuslock.app.ui.theme.FlBorder
import com.focuslock.app.ui.theme.FlDim
import com.focuslock.app.ui.theme.FlText

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = FlDim,
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        letterSpacing = 2.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 10.dp)
    )
}

@Composable
fun TimeBox(value: String, accent: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value,
            color = FlText,
            fontFamily = FontFamily.Monospace,
            fontSize = 22.sp
        )
    }
}

// CONTROLLED: shows the given days, reports a toggle by index.
@Composable
fun DayPills(
    days: List<Boolean>,
    accent: Color,
    onToggle: (Int) -> Unit
) {
    val labels = listOf("M", "T", "W", "T", "F", "S", "S")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEachIndexed { i, label ->
            val on = days.getOrElse(i) { false }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (on) accent.copy(alpha = 0.08f) else Color.Transparent)
                    .border(
                        1.dp,
                        if (on) accent else FlBorder,
                        RoundedCornerShape(9.dp)
                    )
                    .clickable { onToggle(i) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (on) accent else FlDim,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }
        }
    }
}

// CONTROLLED: shows the given value, reports changes.
@Composable
fun AdjusterRow(
    label: String,
    sub: String,
    value: Int,
    onChange: (Int) -> Unit,
    suffix: String = "",
    minValue: Int = 1,
    maxValue: Int = 60
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, FlBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = FlText, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            Spacer(Modifier.height(2.dp))
            Text(sub, color = FlDim, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StepButton("-") { if (value > minValue) onChange(value - 1) }
            Text(
                "$value$suffix",
                color = FlText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            StepButton("+") { if (value < maxValue) onChange(value + 1) }
        }
    }
}

@Composable
private fun StepButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, FlBorder, RoundedCornerShape(8.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = FlText, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
    }
}

@Composable
fun AllowedAppsGrid(filledIcons: List<String>, total: Int = 10) {
    Column {
        val rows = (total + 4) / 5
        var index = 0
        repeat(rows) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(5) {
                    if (index < total) {
                        val icon = filledIcons.getOrNull(index)
                        AppSlot(icon = icon, modifier = Modifier.weight(1f))
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    index++
                }
            }
        }
    }
}

@Composable
private fun AppSlot(icon: String?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .background(if (icon != null) Color.White.copy(alpha = 0.04f) else Color.Transparent)
            .border(
                1.5.dp,
                if (icon != null) Color.White.copy(alpha = 0.18f) else FlBorder,
                RoundedCornerShape(15.dp)
            )
            .height(56.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = icon ?: "+",
            color = if (icon != null) FlText else FlDim,
            fontSize = if (icon != null) 20.sp else 16.sp
        )
    }
}
