package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.model.TrainingSession
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

// نمودار میله‌ای دقایق تمرین هفتگی طوطی در ۷ روز اخیر (با تاریخ شمسی)
@Composable
fun TrainingWeeklyBarChart(
    sessions: List<TrainingSession>,
    modifier: Modifier = Modifier
) {
    var today by remember { mutableStateOf(JalaliUtils.todayISO()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        today = JalaliUtils.todayISO()
    }
    val days = remember(sessions, today) {
        (6 downTo 0).map { offset ->
            val d = JalaliUtils.addDaysISO(today, -offset)
            val mins = sessions.filter { it.date == d }.sumOf { it.minutes }
            val wIdx = JalaliUtils.persianWeekdayIndex(d)
            JalaliUtils.WEEKDAYS_SHORT_FA[wIdx] to mins
        }
    }
    val maxMins = remember(days) { (days.maxOfOrNull { it.second } ?: 10).coerceAtLeast(10) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .padding(horizontal = 8.dp)
        ) {
            days.forEach { (label, mins) ->
                val ratio = (mins.toFloat() / maxMins.toFloat()).coerceIn(0f, 1f)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    if (mins > 0) {
                        Text(
                            text = PersianDigits.toFa(mins),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .fillMaxHeight(0.75f * ratio.coerceAtLeast(0.06f))
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(
                                if (mins > 0) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
