package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.model.*
import com.example.data.staticdata.SpeciesData
import com.example.domain.service.WeightAlertLevel
import com.example.domain.service.WeightRange
import com.example.domain.service.WeightService
import com.example.ui.components.*
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

// محتوای تب وزن در صفحه جزئیات پرنده: افزودن سریع، نمودار با بازه سالم، آمار و هشدار افت وزن
@Composable
fun WeightTabContent(
    bird: Bird,
    state: ParrotUiState,
    onSaveWeight: (WeightEntry, String?) -> Unit,
    onDeleteWeight: (String) -> Unit,
    onUpgradeClick: () -> Unit
) {
    val allBirdWeights = remember(state.weights, bird.id) {
        state.weights.filter { it.birdId == bird.id }.sortedByDescending { it.date }
    }
    var selectedRange by remember { mutableStateOf(WeightRange.DAYS_90) }
    val filteredWeights = remember(allBirdWeights, selectedRange, state.settings.isPremium) {
        WeightService.filterEntries(allBirdWeights, selectedRange, state.settings.isPremium)
    }
    val stats = remember(allBirdWeights) { WeightService.computeStats(allBirdWeights) }
    val species = remember(bird.speciesId) { SpeciesData.findById(bird.speciesId) }

    var showAddSheet by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<WeightEntry?>(null) }
    var duplicateCandidate by remember { mutableStateOf<Pair<WeightEntry, WeightEntry>?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { VetDisclaimerBanner() }

        if (stats.alert != null) {
            item {
                val isRed = stats.alert.level == WeightAlertLevel.URGENT_RED
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isRed) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth().testTag("weight_alert_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = "هشدار وزن",
                            tint = if (isRed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stats.alert.messageFa,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isRed) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // دکمه ثبت سریع وزن
        item {
            Button(
                onClick = {
                    editingEntry = null
                    showAddSheet = true
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_weight_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("ثبت وزن جدید (گرم)")
            }
        }

        // چیپ‌های بازه زمانی + نمودار
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WeightRange.entries.forEach { r ->
                            val locked = !state.settings.isPremium && (r == WeightRange.YEAR_1 || r == WeightRange.ALL)
                            FilterChip(
                                selected = selectedRange == r,
                                onClick = {
                                    if (locked) onUpgradeClick() else selectedRange = r
                                },
                                label = {
                                    Text(if (locked) "${r.labelFa} 🔒" else r.labelFa)
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    WeightChart(
                        entries = filteredWeights,
                        healthyRange = species?.weightRange
                    )
                }
            }
        }

        // کارت‌های آمار
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatMiniCard(
                    title = "فعلی",
                    value = stats.latestGrams?.let { "${PersianDigits.toFa(it, 1)} گ" } ?: "—",
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    title = "کمینه / بیشینه",
                    value = if (stats.minGrams != null && stats.maxGrams != null)
                        "${PersianDigits.toFa(stats.minGrams, 0)} - ${PersianDigits.toFa(stats.maxGrams, 0)}" else "—",
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    title = "تغییر ۷ روزه",
                    value = stats.sevenDayChangePercent?.let {
                        val sign = if (it > 0) "+" else ""
                        "$sign${PersianDigits.toFa(it, 1)}٪"
                    } ?: "—",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = "سوابق ثبت‌شده",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(allBirdWeights, key = { it.id }) { entry ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${PersianDigits.toFa(entry.grams, 1)} گرم",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = JalaliUtils.formatJalali(entry.date, "long"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!entry.note.isNullOrBlank()) {
                            Text(
                                text = entry.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = {
                        editingEntry = entry
                        showAddSheet = true
                    }) {
                        Icon(Icons.Default.Edit, contentDescription = "ویرایش وزن")
                    }
                    IconButton(onClick = { onDeleteWeight(entry.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف وزن", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        WeightInputDialog(
            birdId = bird.id,
            existing = editingEntry,
            onDismiss = { showAddSheet = false },
            onSubmit = { candidate ->
                showAddSheet = false
                if (editingEntry == null) {
                    val sameDay = allBirdWeights.firstOrNull { it.date == candidate.date }
                    if (sameDay != null) {
                        duplicateCandidate = sameDay to candidate
                    } else {
                        onSaveWeight(candidate, null)
                    }
                } else {
                    onSaveWeight(candidate, editingEntry?.id)
                }
            }
        )
    }

    duplicateCandidate?.let { (existingSameDay, newOne) ->
        AlertDialog(
            onDismissRequest = { duplicateCandidate = null },
            title = { Text("وزن تکراری برای امروز") },
            text = {
                Text(
                    "برای تاریخ ${JalaliUtils.formatJalali(newOne.date, "long")} قبلاً وزن ${PersianDigits.toFa(existingSameDay.grams, 1)} گرم ثبت شده است. جایگزین شود یا به عنوان رکورد جدید اضافه شود؟"
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveWeight(newOne, existingSameDay.id)
                    duplicateCandidate = null
                }) {
                    Text("جایگزین شود")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onSaveWeight(newOne, null)
                    duplicateCandidate = null
                }) {
                    Text("افزودن جدید")
                }
            }
        )
    }
}

@Composable
private fun StatMiniCard(title: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun WeightInputDialog(
    birdId: String,
    existing: WeightEntry?,
    onDismiss: () -> Unit,
    onSubmit: (WeightEntry) -> Unit
) {
    var gramsText by remember(existing) {
        mutableStateOf(existing?.grams?.let { PersianDigits.toFa(it, 1) } ?: "")
    }
    var dateISO by remember(existing) {
        mutableStateOf(existing?.date ?: JalaliUtils.todayISO())
    }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }

    val parsed = PersianDigits.toEn(gramsText).trim().toDoubleOrNull()
    val valid = parsed != null && parsed >= 1.0 && parsed <= 3000.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "ثبت وزن پرنده" else "ویرایش وزن") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = { Text("وزن (گرم، ۱ تا ۳۰۰۰) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = gramsText.isNotEmpty() && !valid,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("weight_grams_input")
                )
                JalaliDateField(
                    label = "تاریخ وزن‌کشی",
                    isoDate = dateISO,
                    onDateSelected = { dateISO = it }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("یادداشت (اختیاری)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsed != null) {
                        onSubmit(
                            WeightEntry(
                                id = existing?.id ?: "",
                                birdId = birdId,
                                grams = parsed,
                                date = dateISO,
                                note = note.trim().ifBlank { null },
                                createdAt = existing?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                    }
                },
                enabled = valid,
                modifier = Modifier.testTag("weight_save_btn")
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

// محتوای تب ثبت مراقبت روزانه: شبکه ۱۲ دکمه لمسی، ناوبری روز شمسی، تقویم حرارتی و شمارنده استریک
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CareLogTabContent(
    bird: Bird,
    state: ParrotUiState,
    streakDays: Int,
    onToggleCare: (String, String, CareType) -> Unit,
    onSaveDetails: (String, String, CareType, String?, String?) -> Unit,
    onOpenIllness: () -> Unit = {},
    onOpenVetVisits: () -> Unit = {}
) {
    var lastSeenToday by remember { mutableStateOf(JalaliUtils.todayISO()) }
    var selectedDate by remember { mutableStateOf(lastSeenToday) }
    var detailTargetType by remember { mutableStateOf<CareType?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val nowToday = JalaliUtils.todayISO()
        if (nowToday != lastSeenToday) {
            if (selectedDate == lastSeenToday) {
                selectedDate = nowToday
            }
            lastSeenToday = nowToday
        }
    }

    val birdLogs = remember(state.careLogs, bird.id) {
        state.careLogs.filter { it.birdId == bird.id }
    }
    val logsForDay = remember(birdLogs, selectedDate) {
        birdLogs.filter { it.date == selectedDate }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { VetDisclaimerBanner() }

        // ناوبری روز و شمارنده استریک
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                ) {
                    IconButton(onClick = { selectedDate = JalaliUtils.addDaysISO(selectedDate, -1) }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "روز قبل")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = JalaliUtils.formatJalali(selectedDate, "long"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${JalaliUtils.relativeDaysText(selectedDate)} · زنجیره تغذیه: ${PersianDigits.toFa(streakDays)} روز پیاپی",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { selectedDate = JalaliUtils.addDaysISO(selectedDate, 1) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "روز بعد")
                    }
                }
            }
        }

        val warningLogsForDay = logsForDay.filter { it.type.isWarning }
        if (warningLogsForDay.isNotEmpty()) {
            item {
                VetTriageAlertCard(
                    title = "هشدار بالینی برای ${bird.name}",
                    message = "علائم ثبت‌شده: ${warningLogsForDay.joinToString("، ") { it.type.labelFa }}. پرنده‌ها بیماری را پنهان می‌کنند؛ بررسی چک‌لیست علائم و مشورت با دامپزشک متخصص پرندگان را پشت گوش نیندازید.",
                    onOpenChecklist = onOpenIllness,
                    onOpenVetVisits = onOpenVetVisits,
                    modifier = Modifier.testTag("care_vet_triage_alert")
                )
            }
        }

        // راهنمای لمس طولانی
        item {
            Text(
                text = "با یک ضربه ثبت یا حذف کنید؛ با لمس طولانی یادداشت بنویسید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // شبکه ۱۲ نوع مراقبت روزانه
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CareType.entries.chunked(3).forEach { rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowItems.forEach { cType ->
                            val log = logsForDay.firstOrNull { it.type == cType }
                            val active = log != null
                            val bg = when {
                                active && cType.isWarning -> MaterialTheme.colorScheme.errorContainer
                                active -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val fg = when {
                                active && cType.isWarning -> MaterialTheme.colorScheme.onErrorContainer
                                active -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = bg,
                                tonalElevation = if (active) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 76.dp)
                                    .combinedClickable(
                                        onClick = { onToggleCare(bird.id, selectedDate, cType) },
                                        onLongClick = { detailTargetType = cType }
                                    )
                                    .testTag("care_tile_${cType.name}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    Icon(
                                        imageVector = careTypeIcon(cType),
                                        contentDescription = cType.labelFa,
                                        tint = if (active) fg else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = cType.labelFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = fg
                                    )
                                    if (!log?.note.isNullOrBlank()) {
                                        Text(
                                            text = "دارای یادداشت",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // تقویم حرارتی ماهانه
        item {
            CareCalendarView(
                logs = birdLogs,
                selectedDateISO = selectedDate,
                onSelectDate = { selectedDate = it }
            )
        }
    }

    detailTargetType?.let { targetType ->
        val existingLog = logsForDay.firstOrNull { it.type == targetType }
        var noteText by remember(existingLog) { mutableStateOf(existingLog?.note ?: "") }
        AlertDialog(
            onDismissRequest = { detailTargetType = null },
            title = { Text("جزئیات «${targetType.labelFa}»") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("یادداشت برای ${JalaliUtils.formatJalali(selectedDate, "short")}") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveDetails(bird.id, selectedDate, targetType, noteText, existingLog?.photo)
                    detailTargetType = null
                }) {
                    Text("ذخیره")
                }
            },
            dismissButton = {
                TextButton(onClick = { detailTargetType = null }) { Text("بستن") }
            }
        )
    }
}
