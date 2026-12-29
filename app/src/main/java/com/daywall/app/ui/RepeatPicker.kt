package com.daywall.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daywall.app.core.EVERY_DAY
import com.daywall.app.core.ONCE
import com.daywall.app.core.dayBit
import java.time.DayOfWeek

/** Saturday first. Short labels so that seven fit across a phone. */
private val week = listOf(
    DayOfWeek.SATURDAY to "سبت",
    DayOfWeek.SUNDAY to "أحد",
    DayOfWeek.MONDAY to "إثن",
    DayOfWeek.TUESDAY to "ثلا",
    DayOfWeek.WEDNESDAY to "أرب",
    DayOfWeek.THURSDAY to "خمي",
    DayOfWeek.FRIDAY to "جمع",
)

fun repeatLabel(days: Int): String = when (days) {
    ONCE -> ""
    EVERY_DAY -> "كل يوم"
    else -> week.filter { days and dayBit(it.first) != 0 }.joinToString("، ") { it.second }
}

/** No day selected means the task happens once. */
@Composable
fun RepeatPicker(days: Int, onChange: (Int) -> Unit) {
    Column {
        Chip("تكرار كل يوم", days == EVERY_DAY, Modifier.padding(vertical = 6.dp)) {
            onChange(if (days == EVERY_DAY) ONCE else EVERY_DAY)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for ((day, label) in week) {
                Chip(label, days and dayBit(day) != 0, Modifier.weight(1f)) { onChange(days xor dayBit(day)) }
            }
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier.height(36.dp).clip(shape)
            .background(if (selected) Color.White else Color.Black)
            .border(1.dp, Color.Gray, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) Color.Black else Color.White,
            fontSize = 11.sp,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}
