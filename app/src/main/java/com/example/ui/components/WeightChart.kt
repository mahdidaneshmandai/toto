package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.WeightEntry
import com.example.util.JalaliUtils
import com.example.util.PersianDigits
import kotlin.math.abs

// نمودار خطی وزن طوطی با جهت راست‌به‌چپ (زمان از راست به چپ)، نوار سبز محدوده سالم گونه و تولتیپ لمسی
@Composable
fun WeightChart(
    entries: List<WeightEntry>,
    healthyRange: Pair<Int, Int>?,
    modifier: Modifier = Modifier
) {
    val sorted = remember(entries) {
        entries.sortedWith(compareBy<WeightEntry> { it.date }.thenBy { it.createdAt })
    }
    var selectedIndex by remember(sorted) { mutableStateOf<Int?>(sorted.lastIndex.takeIf { it >= 0 }) }

    val lineColor = MaterialTheme.colorScheme.primary
    val bandColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
    val bandBorderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val pointSurface = MaterialTheme.colorScheme.surface

    if (sorted.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxWidth()
                .height(190.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
        ) {
            Text(
                text = "هنوز وزنی برای رسم نمودار ثبت نشده است.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val minVal = remember(sorted, healthyRange) {
        val dataMin = sorted.minOf { it.grams }.toFloat()
        val spMin = healthyRange?.first?.toFloat()
        val raw = if (spMin != null) minOf(dataMin, spMin) else dataMin
        (raw - 5f).coerceAtLeast(0f)
    }
    val maxVal = remember(sorted, healthyRange) {
        val dataMax = sorted.maxOf { it.grams }.toFloat()
        val spMax = healthyRange?.second?.toFloat()
        val raw = if (spMax != null) maxOf(dataMax, spMax) else dataMax
        (raw + 5f).coerceAtLeast(minVal + 10f)
    }

    var pointPositions by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Column(modifier = modifier.fillMaxWidth()) {
        // نمایش جزئیات نقطه انتخاب‌شده با لمس
        val selectedEntry = selectedIndex?.let { sorted.getOrNull(it) }
        if (selectedEntry != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = JalaliUtils.formatJalali(selectedEntry.date, "long"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${PersianDigits.toFa(selectedEntry.grams, 1)} گرم",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
        ) {
            // برچسب‌های محور عمودی (گرم)
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
                    .width(42.dp)
            ) {
                Text(
                    text = "${PersianDigits.toFa(maxVal.toInt())} گ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${PersianDigits.toFa(((minVal + maxVal) / 2f).toInt())} گ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${PersianDigits.toFa(minVal.toInt())} گ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(sorted) {
                        detectTapGestures { offset ->
                            if (pointPositions.isNotEmpty()) {
                                val nearestIdx = pointPositions.indices.minByOrNull { idx ->
                                    abs(pointPositions[idx].x - offset.x)
                                }
                                selectedIndex = nearestIdx
                            }
                        }
                    }
            ) {
                val pad = 14.dp.toPx()
                val plotW = (size.width - pad * 2).coerceAtLeast(10f)
                val plotH = (size.height - pad * 2).coerceAtLeast(10f)

                fun yFor(grams: Float): Float {
                    val ratio = (grams - minVal) / (maxVal - minVal)
                    return pad + plotH - (ratio * plotH)
                }

                // خطوط راهنمای افقی
                for (i in 0..2) {
                    val y = pad + (plotH / 2f) * i
                    drawLine(
                        color = gridColor,
                        start = Offset(pad, y),
                        end = Offset(pad + plotW, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // نوار سبز بازه وزن سالم گونه
                if (healthyRange != null) {
                    val yTop = yFor(healthyRange.second.toFloat()).coerceIn(pad, pad + plotH)
                    val yBot = yFor(healthyRange.first.toFloat()).coerceIn(pad, pad + plotH)
                    val bandH = (yBot - yTop).coerceAtLeast(2f)
                    drawRect(
                        color = bandColor,
                        topLeft = Offset(pad, yTop),
                        size = Size(plotW, bandH)
                    )
                    drawLine(
                        color = bandBorderColor,
                        start = Offset(pad, yTop),
                        end = Offset(pad + plotW, yTop),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = bandBorderColor,
                        start = Offset(pad, yBot),
                        end = Offset(pad + plotW, yBot),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // محاسبه مختصات راست‌به‌چپ: قدیمی‌ترین در راست، جدیدترین در چپ
                val count = sorted.size
                val coords = sorted.mapIndexed { idx, item ->
                    val x = if (count == 1) {
                        pad + plotW / 2f
                    } else {
                        pad + plotW - (idx.toFloat() / (count - 1).toFloat()) * plotW
                    }
                    val y = yFor(item.grams.toFloat())
                    Offset(x, y)
                }
                pointPositions = coords

                if (coords.size >= 2) {
                    val path = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            lineTo(coords[i].x, coords[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                coords.forEachIndexed { idx, pt ->
                    val isSel = idx == selectedIndex
                    drawCircle(
                        color = if (isSel) lineColor else pointSurface,
                        radius = if (isSel) 6.dp.toPx() else 4.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = lineColor,
                        radius = if (isSel) 6.dp.toPx() else 4.dp.toPx(),
                        center = pt,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        // محور زمان افقی راست‌به‌چپ (قدیمی‌ترین در سمت راست، جدیدترین در سمت چپ)
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp, top = 4.dp)
        ) {
            Text(
                text = JalaliUtils.formatJalali(sorted.first().date, "short"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (sorted.size >= 3) {
                Text(
                    text = JalaliUtils.formatJalali(sorted[sorted.size / 2].date, "short"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = JalaliUtils.formatJalali(sorted.last().date, "short"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (healthyRange != null) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f), RoundedCornerShape(3.dp))
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "بازه وزن سالم گونه: ${PersianDigits.toFa(healthyRange.first)} تا ${PersianDigits.toFa(healthyRange.second)} گرم",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
