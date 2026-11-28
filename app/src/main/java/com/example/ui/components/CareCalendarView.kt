package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.CareLog
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

// نمای تقویم حرارتی ماهانه شمسی با نقطه‌های رنگی روی روزهای دارای ثبت مراقبت
@Composable
fun CareCalendarView(
    logs: List<CareLog>,
    selectedDateISO: String,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedJ = remember(selectedDateISO) { JalaliUtils.toJalali(selectedDateISO) }
    var viewYear by remember(selectedJ.year) { mutableIntStateOf(selectedJ.year) }
    var viewMonth by remember(selectedJ.month) { mutableIntStateOf(selectedJ.month) }

    val countsByDate = remember(logs) {
        logs.groupingBy { it.date }.eachCount()
    }
    val daysInMonth = remember(viewYear, viewMonth) {
        JalaliUtils.jalaliMonthLength(viewYear, viewMonth)
    }
    val startWeekday = remember(viewYear, viewMonth) {
        JalaliUtils.weekdayOfJalali(viewYear, viewMonth, 1)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = {
                    if (viewMonth == 1) {
                        viewMonth = 12; viewYear -= 1
                    } else viewMonth -= 1
                }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "ماه قبل")
                }
                Text(
                    text = "${JalaliUtils.JALALI_MONTHS[viewMonth - 1]} ${PersianDigits.toFa(viewYear)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = {
                    if (viewMonth == 12) {
                        viewMonth = 1; viewYear += 1
                    } else viewMonth += 1
                }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "ماه بعد")
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                JalaliUtils.WEEKDAYS_SHORT_FA.forEach { w ->
                    Text(
                        text = w,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            val totalCells = startWeekday + daysInMonth
            val rows = (totalCells + 6) / 7
            for (row in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val idx = row * 7 + col
                        val dayNum = idx - startWeekday + 1
                        if (dayNum in 1..daysInMonth) {
                            val cellISO = JalaliUtils.jalaliToISO(viewYear, viewMonth, dayNum)
                            val count = countsByDate[cellISO] ?: 0
                            val isSelected = cellISO == selectedDateISO
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            count >= 3 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                            count > 0 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                            else -> MaterialTheme.colorScheme.surface
                                        }
                                    )
                                    .clickable { onSelectDate(cellISO) }
                            ) {
                                Text(
                                    text = PersianDigits.toFa(dayNum),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                if (count > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.primary
                                            )
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).height(40.dp))
                        }
                    }
                }
            }
        }
    }
}
