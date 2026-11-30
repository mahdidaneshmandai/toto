package com.example.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.*
import com.example.data.staticdata.TrainingTipsData
import com.example.ui.components.*
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

// صفحه آموزش و سخن‌گویی: نمودار تمرین هفتگی، جلسات تمرین، دایره لغات و ۱۲ مقاله آموزشی
@Composable
fun TrainingScreen(
    bird: Bird,
    state: ParrotUiState,
    onSaveSession: (TrainingSession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onSaveVocab: (VocabularyItem) -> Unit,
    onDeleteVocab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sessions = remember(state.trainingSessions, bird.id) {
        state.trainingSessions.filter { it.birdId == bird.id }.sortedByDescending { it.date }
    }
    val vocab = remember(state.vocabulary, bird.id) {
        state.vocabulary.filter { it.birdId == bird.id }.sortedByDescending { it.learnedDate }
    }

    var showSessionDialog by remember { mutableStateOf(false) }
    var showVocabDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // نمودار تمرین هفتگی
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("دقایق تمرین ۷ روز اخیر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FilledTonalButton(onClick = { showSessionDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ثبت تمرین")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    TrainingWeeklyBarChart(sessions = sessions)
                }
            }
        }

        // دایره لغات پرنده
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text("دایره لغات و صداها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "تعداد کلمات: ${PersianDigits.toFa(vocab.size)} مورد",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        FilledTonalButton(onClick = { showVocabDialog = true }) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("کلمه جدید")
                        }
                    }

                    if (vocab.isEmpty()) {
                        Text("هنوز کلمه‌ای ثبت نشده است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        vocab.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.word, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "یادگیری: ${JalaliUtils.formatJalali(item.learnedDate, "short")}" +
                                            (item.note?.let { " · $it" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteVocab(item.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف کلمه", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        // جلسات ثبت‌شده
        if (sessions.isNotEmpty()) {
            item {
                Text("جلسات تمرین اخیر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(sessions, key = { it.id }) { s ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.skill, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${JalaliUtils.formatJalali(s.date, "short")} · ${PersianDigits.toFa(s.minutes)} دقیقه · امتیاز ${PersianDigits.toFa(s.rating)}/۵",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteSession(s.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف جلسه", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // مقالات کوتاه آموزشی
        item {
            Text("اصول و نکات آموزش (${PersianDigits.toFa(TrainingTipsData.all.size)} مقاله)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(TrainingTipsData.all, key = { it.id }) { tip ->
            var expanded by remember { mutableStateOf(false) }
            Card(
                onClick = { expanded = !expanded },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tip.categoryFa, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(tip.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                    }
                    Text(tip.summaryFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (expanded) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        tip.points.forEach { p ->
                            Text("• $p", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showSessionDialog) {
        var skill by remember { mutableStateOf("") }
        var minsText by remember { mutableStateOf("10") }
        var date by remember { mutableStateOf(JalaliUtils.todayISO()) }
        var rating by remember { mutableIntStateOf(4) }
        val mins = PersianDigits.toEn(minsText).toIntOrNull()
        val minsInvalid = minsText.isNotBlank() && (mins == null || mins !in 1..600)

        AlertDialog(
            onDismissRequest = { showSessionDialog = false },
            title = { Text("ثبت جلسه تمرین") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = skill, onValueChange = { skill = it }, label = { Text("مهارت یا کلمه تمرینی *") }, singleLine = true)
                    OutlinedTextField(
                        value = minsText,
                        onValueChange = { raw ->
                            minsText = PersianDigits.toEn(raw).filter { ch -> ch in '0'..'9' }.take(3)
                        },
                        label = { Text("مدت (دقیقه) *") },
                        isError = minsInvalid,
                        supportingText = if (minsInvalid) { { Text("عدد معتبر بین ۱ تا ۶۰۰ دقیقه وارد کنید.") } } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    JalaliDateField(label = "تاریخ", isoDate = date, onDateSelected = { date = it })
                    Text("امتیاز همکاری: ${PersianDigits.toFa(rating)} از ۵", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { r ->
                            FilterChip(selected = rating == r, onClick = { rating = r }, label = { Text(PersianDigits.toFa(r)) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (mins != null && mins in 1..600) {
                            onSaveSession(
                                TrainingSession("", bird.id, date, mins, skill.trim(), rating)
                            )
                            showSessionDialog = false
                        }
                    },
                    enabled = skill.trim().isNotEmpty() && mins != null && mins in 1..600
                ) { Text("ثبت") }
            },
            dismissButton = { TextButton(onClick = { showSessionDialog = false }) { Text("انصراف") } }
        )
    }

    if (showVocabDialog) {
        var word by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(JalaliUtils.todayISO()) }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showVocabDialog = false },
            title = { Text("افزودن کلمه جدید") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = word, onValueChange = { word = it }, label = { Text("کلمه یا عبارت *") }, singleLine = true)
                    JalaliDateField(label = "تاریخ یادگیری", isoDate = date, onDateSelected = { date = it })
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("توضیح (اختیاری)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveVocab(VocabularyItem("", bird.id, word.trim(), date, note.trim().ifBlank { null }))
                        showVocabDialog = false
                    },
                    enabled = word.trim().isNotEmpty()
                ) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showVocabDialog = false }) { Text("انصراف") } }
        )
    }
}

// صفحه ثبت رویدادهای تولیدمثل (مخصوص نسخه ویژه)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BreedingScreen(
    bird: Bird,
    state: ParrotUiState,
    onSaveEvent: (BreedingEvent) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val events = remember(state.breedingEvents, bird.id) {
        state.breedingEvents.filter { it.birdId == bird.id }.sortedByDescending { it.date }
    }
    var showDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize().padding(16.dp)) {
        PremiumGate(
            isPremium = state.limits.canBreeding,
            featureTitle = "ثبت سوابق تولیدمثل و تخم‌گذاری",
            description = "پیگیری دقیق تاریخ تخم‌گذاری، خروج جوجه و تخم‌های بدون نطفه در نسخه ویژه فعال است.",
            onUpgradeClick = onUpgradeClick
        ) {
            val totalEggs = events.filter { it.type == BreedingEventType.EGG_LAID }.sumOf { it.count ?: 1 }
            val hatched = events.filter { it.type == BreedingEventType.HATCHED }.sumOf { it.count ?: 1 }
            val infertile = events.filter { it.type == BreedingEventType.INFERTILE }.sumOf { it.count ?: 1 }

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            BreedingStat("کل تخم‌ها", totalEggs, Modifier.weight(1f))
                            BreedingStat("جوجه شده", hatched, Modifier.weight(1f))
                            BreedingStat("بدون نطفه", infertile, Modifier.weight(1f))
                        }
                    }

                    if (events.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "رویدادی ثبت نشده است",
                                subtitle = "تاریخ تخم‌گذاری یا هچ جوجه‌ها را برای پیگیری دقیق ثبت کنید.",
                                actionLabel = "ثبت رویداد",
                                onAction = { showDialog = true }
                            )
                        }
                    } else {
                        items(events, key = { it.id }) { ev ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ev.type.labelFa + (ev.count?.let { " (${PersianDigits.toFa(it)} عدد)" } ?: ""),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(JalaliUtils.formatJalali(ev.date, "long"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        if (!ev.note.isNullOrBlank()) Text(ev.note, style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { onDeleteEvent(ev.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف رویداد", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                FloatingActionButton(
                    onClick = { showDialog = true },
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "افزودن رویداد تولیدمثل")
                }
            }
        }
    }

    if (showDialog) {
        var type by remember { mutableStateOf(BreedingEventType.EGG_LAID) }
        var date by remember { mutableStateOf(JalaliUtils.todayISO()) }
        var countText by remember { mutableStateOf("1") }
        var note by remember { mutableStateOf("") }
        val parsedCount = countText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        val countInvalid = countText.isNotBlank() && (parsedCount == null || parsedCount !in 1..50)

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("ثبت رویداد تولیدمثل") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BreedingEventType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.labelFa) })
                        }
                    }
                    JalaliDateField(label = "تاریخ", isoDate = date, onDateSelected = { date = it })
                    OutlinedTextField(
                        value = countText,
                        onValueChange = { raw ->
                            countText = PersianDigits.toEn(raw).filter { ch -> ch in '0'..'9' }.take(2)
                        },
                        label = { Text("تعداد") },
                        isError = countInvalid,
                        supportingText = if (countInvalid) { { Text("تعداد باید بین ۱ تا ۵۰ باشد.") } } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("یادداشت") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveEvent(
                            BreedingEvent(
                                id = "",
                                birdId = bird.id,
                                date = date,
                                type = type,
                                count = parsedCount,
                                note = note.trim().ifBlank { null }
                            )
                        )
                        showDialog = false
                    },
                    enabled = !countInvalid
                ) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun BreedingStat(title: String, count: Int, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
            Text(PersianDigits.toFa(count), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
