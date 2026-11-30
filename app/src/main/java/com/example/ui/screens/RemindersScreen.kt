package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.model.*
import com.example.domain.service.ReminderService
import com.example.domain.service.TodayOccurrence
import com.example.notifications.NotificationService
import com.example.notifications.ReminderSystemStatus
import com.example.ui.components.*
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

// صفحه یادآورها: بخش «امروز» در بالا + وضعیت مجوزهای سیستم + لیست تمام یادآورهای فعال/غیرفعال
@Composable
fun RemindersScreen(
    state: ParrotUiState,
    onDoneOccurrence: (TodayOccurrence) -> Unit,
    onSnoozeOccurrence: (TodayOccurrence, Int) -> Unit,
    onAddReminder: () -> Unit,
    onEditReminder: (String) -> Unit,
    onToggleActive: (Reminder) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onUpgradeClick: () -> Unit,
    onEnableNotifications: () -> Unit = {},
    onOpenBatteryGuide: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var systemStatus by remember(context, state.settings.notificationsEnabled) {
        mutableStateOf(NotificationService.inspectSystemStatus(context, state.settings.notificationsEnabled))
    }
    var todayISO by remember { mutableStateOf(JalaliUtils.todayISO()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        systemStatus = NotificationService.inspectSystemStatus(context, state.settings.notificationsEnabled)
        todayISO = JalaliUtils.todayISO()
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        systemStatus = NotificationService.inspectSystemStatus(context, state.settings.notificationsEnabled || granted)
        if (granted) onEnableNotifications()
    }
    val todayOccurrences = remember(state.reminders, state.completions, state.medications, todayISO) {
        ReminderService.getOccurrencesForDate(
            targetISO = todayISO,
            reminders = state.reminders,
            completions = state.completions,
            medications = state.medications
        )
    }

    val banners = remember(systemStatus) {
        NotificationService.evaluateReminderBanners(systemStatus)
    }
    var showLimitDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (banners.showNotificationPermissionBanner) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("notif_permission_warning_card")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "اجازه ارسال اعلان غیرفعال است",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "برای دریافت هشدار غذای پرنده و دارو در ساعت مقرر، دسترسی اعلان اندروید را فعال کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    modifier = Modifier.testTag("grant_notif_perm_btn")
                                ) {
                                    Text("فعال‌سازی دسترسی اعلان")
                                }
                                OutlinedButton(
                                    onClick = {
                                        NotificationService.openSettingsSafely(
                                            context,
                                            NotificationService.createNotificationSettingsIntent(context)
                                        )
                                    },
                                    modifier = Modifier.testTag("open_notif_system_settings_btn")
                                ) {
                                    Text("تنظیمات اعلان سیستم")
                                }
                            }
                        }
                    }
                }
            } else if (banners.showInAppNotificationsDisabledBanner) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "اعلان یادآورها در تنظیمات برنامه خاموش است",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "برای به صدا درآمدن زنگ یادآورها، اعلان‌های برنامه را دوباره روشن کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Button(
                                onClick = onEnableNotifications,
                                modifier = Modifier.testTag("reenable_app_notif_btn")
                            ) {
                                Text("روشن کردن اعلان‌ها")
                            }
                        }
                    }
                }
            }

            if (banners.showExactAlarmBanner) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f)),
                        modifier = Modifier.testTag("exact_alarm_warning_card")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "مجوز آلارم دقیق خاموش است (احتمال تاخیر یادآور)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "در اندروید ۱۲ به بالا بدون مجوز آلارم دقیق، یادآور دارو و تغذیه ممکن است با چند دقیقه تاخیر نمایش داده شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            OutlinedButton(
                                onClick = {
                                    NotificationService.openSettingsSafely(
                                        context,
                                        NotificationService.createExactAlarmSettingsIntent(context)
                                    )
                                },
                                modifier = Modifier.testTag("grant_exact_alarm_btn")
                            ) {
                                Text("فعال‌سازی زمان‌بندی دقیق")
                            }
                        }
                    }
                }
            }

            if (banners.showBatteryOptimizationBanner) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.testTag("doze_warning_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BatteryAlert,
                                contentDescription = "هشدار بهینه‌سازی باتری",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "بهینه‌سازی باتری (Doze) فعال است",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "برای جلوگیری از تاخیر اعلان در حالت خواب گوشی، استثنای باتری را تنظیم کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = onOpenBatteryGuide,
                                modifier = Modifier.testTag("open_doze_guide_btn")
                            ) {
                                Text("راهنما")
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "امروز (${JalaliUtils.formatJalali(todayISO, "long")})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = onOpenBatteryGuide,
                        modifier = Modifier.testTag("reminders_battery_guide_btn")
                    ) {
                        Icon(Icons.Default.BatteryAlert, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("رفع تاخیر اعلان")
                    }
                }
            }

            if (todayOccurrences.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "امروز موردی در صف نیست.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(todayOccurrences, key = { it.id }) { occ ->
                    TodayOccurrenceRow(
                        occ = occ,
                        birdName = state.birds.firstOrNull { it.id == occ.birdId }?.name,
                        onDone = { onDoneOccurrence(occ) },
                        onSnooze10 = { onSnoozeOccurrence(occ, 10) },
                        onSnooze60 = { onSnoozeOccurrence(occ, 60) }
                    )
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "همه یادآورها (${PersianDigits.toFa(state.reminders.size)})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (state.reminders.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "یادآوری ثبت نشده است",
                        subtitle = "برای تغذیه، تعویض آب و نظافت قفس یادآور بسازید.",
                        actionLabel = "ساخت یادآور جدید",
                        onAction = onAddReminder
                    )
                }
            } else {
                items(state.reminders, key = { it.id }) { rem ->
                    val birdName = rem.birdId?.let { id -> state.birds.firstOrNull { it.id == id }?.name } ?: "همه پرنده‌ها"
                    Card(
                        onClick = { onEditReminder(rem.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(14.dp)
                        ) {
                            Icon(
                                imageVector = reminderKindIcon(rem.kind),
                                contentDescription = rem.kind.labelFa,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "ساعت ${PersianDigits.toFa(rem.time)} · ${rem.repeat.labelFa} · $birdName",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = rem.active,
                                onCheckedChange = { onToggleActive(rem) }
                            )
                            IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "حذف یادآور", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                val activeCount = state.reminders.count { it.active }
                if (activeCount >= state.limits.maxActiveReminders) {
                    showLimitDialog = true
                } else {
                    onAddReminder()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_reminder_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "افزودن یادآور")
        }
    }

    if (showLimitDialog) {
        AlertDialog(
            onDismissRequest = { showLimitDialog = false },
            title = { Text("محدودیت نسخه رایگان") },
            text = { Text("در نسخه رایگان حداکثر ۳ یادآور فعال مجاز است. برای یادآورهای نامحدود نسخه ویژه را تهیه کنید.") },
            confirmButton = {
                Button(onClick = {
                    showLimitDialog = false
                    onUpgradeClick()
                }) { Text("ارتقا به ویژه") }
            },
            dismissButton = {
                TextButton(onClick = { showLimitDialog = false }) { Text("بستن") }
            }
        )
    }
}

// صفحه افزودن یا ویرایش یادآور با تکرار روزانه/هفتگی (از شنبه) / ماهانه
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderEditScreen(
    existing: Reminder?,
    birds: List<Bird>,
    defaultBirdId: String?,
    onSave: (Reminder) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    isSaving: Boolean = false
) {
    var kind by remember(existing) { mutableStateOf(existing?.kind ?: ReminderKind.FEED) }
    var title by remember(existing) { mutableStateOf(existing?.title ?: ReminderKind.FEED.defaultTitle) }
    var selectedBirdId by remember(existing) { mutableStateOf(existing?.birdId ?: defaultBirdId) }
    var hourText by remember(existing) {
        mutableStateOf(existing?.time?.split(":")?.getOrNull(0) ?: "09")
    }
    var minText by remember(existing) {
        mutableStateOf(existing?.time?.split(":")?.getOrNull(1) ?: "00")
    }
    var startDate by remember(existing) { mutableStateOf(existing?.startDate ?: JalaliUtils.todayISO()) }
    var repeat by remember(existing) { mutableStateOf(existing?.repeat ?: RepeatType.DAILY) }
    var weekdays by remember(existing) { mutableStateOf(existing?.weekdays?.toSet() ?: setOf(0)) }

    val h = PersianDigits.toEn(hourText).toIntOrNull()
    val m = PersianDigits.toEn(minText).toIntOrNull()
    val hourInvalid = hourText.isNotEmpty() && (h == null || h !in 0..23)
    val minInvalid = minText.isNotEmpty() && (m == null || m !in 0..59)
    val timeValid = h != null && h in 0..23 && m != null && m in 0..59
    val isValid = title.trim().isNotEmpty() && timeValid && !isSaving

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("نوع یادآور", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ReminderKind.entries.forEach { k ->
                FilterChip(
                    selected = kind == k,
                    onClick = {
                        val prevDefault = kind.defaultTitle
                        kind = k
                        if (title.isBlank() || title == prevDefault) {
                            title = k.defaultTitle
                        }
                    },
                    label = { Text(k.labelFa) }
                )
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("عنوان یادآور *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("reminder_title_input")
        )

        Text("برای کدام پرنده؟", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = selectedBirdId == null,
                onClick = { selectedBirdId = null },
                label = { Text("همه پرنده‌ها") }
            )
            birds.forEach { b ->
                FilterChip(
                    selected = selectedBirdId == b.id,
                    onClick = { selectedBirdId = b.id },
                    label = { Text(b.name) }
                )
            }
        }

        Text("ساعت یادآوری (۲۴ ساعته)", style = MaterialTheme.typography.labelLarge)
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = minuteOrHourDisplay(minText),
                onValueChange = {
                    val filtered = PersianDigits.toEn(it).filter { ch -> ch in '0'..'9' }.take(2)
                    minText = filtered
                },
                label = { Text("دقیقه") },
                isError = minInvalid,
                supportingText = if (minInvalid) { { Text("۰ تا ۵۹") } } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Text(":", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 14.dp))
            OutlinedTextField(
                value = minuteOrHourDisplay(hourText),
                onValueChange = {
                    val filtered = PersianDigits.toEn(it).filter { ch -> ch in '0'..'9' }.take(2)
                    hourText = filtered
                },
                label = { Text("ساعت") },
                isError = hourInvalid,
                supportingText = if (hourInvalid) { { Text("۰ تا ۲۳") } } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        JalaliDateField(
            label = "تاریخ شروع (شمسی)",
            isoDate = startDate,
            onDateSelected = { startDate = it }
        )

        Text("الگوی تکرار", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RepeatType.entries.forEach { r ->
                FilterChip(
                    selected = repeat == r,
                    onClick = { repeat = r },
                    label = { Text(r.labelFa) }
                )
            }
        }

        if (repeat == RepeatType.WEEKLY) {
            Text("روزهای هفته (شروع از شنبه)", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JalaliUtils.WEEKDAYS_FA.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = idx in weekdays,
                        onClick = {
                            weekdays = if (idx in weekdays && weekdays.size > 1) weekdays - idx
                            else weekdays + idx
                        },
                        label = { Text(label) }
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onCancel,
                enabled = !isSaving,
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Text("انصراف")
            }
            Button(
                onClick = {
                    val formattedTime = String.format(java.util.Locale.US, "%02d:%02d", h ?: 9, m ?: 0)
                    onSave(
                        Reminder(
                            id = existing?.id ?: "",
                            birdId = selectedBirdId,
                            kind = kind,
                            title = title.trim(),
                            time = formattedTime,
                            startDate = startDate,
                            repeat = repeat,
                            weekdays = if (repeat == RepeatType.WEEKLY) weekdays.sorted() else emptyList(),
                            active = existing?.active ?: true,
                            createdAt = existing?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                },
                enabled = isValid,
                modifier = Modifier.weight(1f).height(50.dp).testTag("reminder_save_btn")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("ذخیره یادآور")
                }
            }
        }
    }
}

private fun minuteOrHourDisplay(raw: String): String = raw
