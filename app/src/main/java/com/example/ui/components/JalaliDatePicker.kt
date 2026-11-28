package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

// فیلد انتخاب تاریخ شمسی که با لمس آن برگه پایین تقویم جلالی باز می‌شود
@Composable
fun JalaliDateField(
    label: String,
    isoDate: String?,
    onDateSelected: (String) -> Unit,
    allowClear: Boolean = false,
    onClear: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    val displayText = if (isoDate.isNullOrBlank()) {
        "انتخاب تاریخ شمسی"
    } else {
        JalaliUtils.formatJalali(isoDate, "long")
    }

    OutlinedCard(
        onClick = { showPicker = true },
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isoDate.isNullOrBlank()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (allowClear && !isoDate.isNullOrBlank() && onClear != null) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Default.Close, contentDescription = "پاک کردن تاریخ")
                }
            }
        }
    }

    if (showPicker) {
        JalaliDatePickerSheet(
            initialISO = isoDate ?: JalaliUtils.todayISO(),
            onSelect = {
                onDateSelected(it)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

// تقویم تمام‌شمسی درون ModalBottomSheet با ارقام فارسی و شروع هفته از شنبه
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JalaliDatePickerSheet(
    initialISO: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val todayJ = remember { JalaliUtils.toJalali(JalaliUtils.todayISO()) }
    val initJ = remember(initialISO) { JalaliUtils.toJalali(initialISO) }

    var viewYear by remember { mutableIntStateOf(initJ.year) }
    var viewMonth by remember { mutableIntStateOf(initJ.month) }

    val daysInMonth = remember(viewYear, viewMonth) {
        JalaliUtils.jalaliMonthLength(viewYear, viewMonth)
    }
    val startWeekday = remember(viewYear, viewMonth) {
        JalaliUtils.weekdayOfJalali(viewYear, viewMonth, 1)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "انتخاب تاریخ (شمسی)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = {
                    viewYear = todayJ.year
                    viewMonth = todayJ.month
                    onSelect(JalaliUtils.todayISO())
                }) {
                    Text("برو به امروز")
                }
            }

            Spacer(Modifier.height(8.dp))

            // ناوبری ماه و سال
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                IconButton(onClick = {
                    if (viewMonth == 1) {
                        viewMonth = 12
                        viewYear -= 1
                    } else viewMonth -= 1
                }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "ماه قبل")
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { viewYear -= 1 }) {
                        Text(PersianDigits.toFa(viewYear - 1), style = MaterialTheme.typography.labelMedium)
                    }
                    Text(
                        text = "${JalaliUtils.JALALI_MONTHS[viewMonth - 1]} ${PersianDigits.toFa(viewYear)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { viewYear += 1 }) {
                        Text(PersianDigits.toFa(viewYear + 1), style = MaterialTheme.typography.labelMedium)
                    }
                }

                IconButton(onClick = {
                    if (viewMonth == 12) {
                        viewMonth = 1
                        viewYear += 1
                    } else viewMonth += 1
                }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "ماه بعد")
                }
            }

            Spacer(Modifier.height(12.dp))

            // ردیف نام روزهای هفته از شنبه تا جمعه
            Row(modifier = Modifier.fillMaxWidth()) {
                JalaliUtils.WEEKDAYS_SHORT_FA.forEach { w ->
                    Text(
                        text = w,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // شبکه روزهای ماه شمسی
            val totalCells = startWeekday + daysInMonth
            val rows = (totalCells + 6) / 7

            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNum = cellIndex - startWeekday + 1
                        if (dayNum in 1..daysInMonth) {
                            val isSelected = viewYear == initJ.year && viewMonth == initJ.month && dayNum == initJ.day
                            val isToday = viewYear == todayJ.year && viewMonth == todayJ.month && dayNum == todayJ.day
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.surface
                                        }
                                    )
                                    .clickable {
                                        onSelect(JalaliUtils.jalaliToISO(viewYear, viewMonth, dayNum))
                                    }
                            ) {
                                Text(
                                    text = PersianDigits.toFa(dayNum),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
        }
    }
}
