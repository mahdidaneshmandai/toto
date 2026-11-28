package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ai.MagazineUiState
import com.example.data.model.*
import com.example.data.staticdata.SpeciesData
import com.example.domain.service.*
import com.example.ui.components.*
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils
import com.example.util.PersianDigits
import java.util.Calendar

// محاسبه پیام خوش‌آمدگویی متناسب با ساعت روز به فارسی
private fun persianGreetingForHour(hour: Int): String = when (hour) {
    in 5..11 -> "صبح بخیر!"
    in 12..15 -> "ظهر بخیر!"
    in 16..19 -> "عصر بخیر!"
    else -> "شب بخیر!"
}

// صفحه داشبورد خانه: خوش‌آمدگویی، خلاصه یادآورهای روزانه، ثبت سریع تغذیه و وزن، و مجله روزانه طوطی‌سانان
@Composable
fun HomeScreen(
    state: ParrotUiState,
    streakDays: Int,
    magazineState: MagazineUiState,
    onToggleCare: (String, String, CareType) -> Unit,
    onQuickSaveWeight: (WeightEntry, String?) -> Unit,
    onToggleVetOrder: (VetOrder) -> Unit,
    onDoneOccurrence: (TodayOccurrence) -> Unit,
    onSnoozeOccurrence: (TodayOccurrence, Int) -> Unit,
    onNavigateToBirdDetail: (String, Int) -> Unit,
    onNavigateToAddBird: () -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToFoods: () -> Unit,
    onNavigateToFirstAid: () -> Unit,
    onNavigateToIllness: () -> Unit,
    onNavigateToVetVisits: (String) -> Unit,
    onNavigateToVetOrders: (String) -> Unit,
    onNavigateToReports: (String) -> Unit,
    onNavigateToMagazine: () -> Unit,
    onLoadDemoData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayISO = remember { JalaliUtils.todayISO() }
    val greeting = remember { persianGreetingForHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    val bird = state.selectedBird

    val todayOccurrences = remember(state.reminders, state.completions, state.medications, todayISO) {
        ReminderService.getOccurrencesForDate(
            targetISO = todayISO,
            reminders = state.reminders,
            completions = state.completions,
            medications = state.medications
        )
    }

    val doneCount = remember(todayOccurrences) { todayOccurrences.count { it.state == OccurrenceState.DONE } }
    val overdueCount = remember(todayOccurrences) { todayOccurrences.count { it.state == OccurrenceState.OVERDUE } }
    val pendingCount = remember(todayOccurrences) {
        todayOccurrences.count { it.state == OccurrenceState.DUE || it.state == OccurrenceState.SNOOZED }
    }

    var showQuickWeightDialog by remember { mutableStateOf(false) }
    var duplicateWeightPrompt by remember { mutableStateOf<Pair<WeightEntry, WeightEntry>?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // بخش ۱: کارت خوش‌آمدگویی زمان‌محور به همراه تاریخ شمسی و زنجیره مراقبت
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth().testTag("home_greeting_card")
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(18.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (bird != null) {
                                "بیایید امروز هوای «${bird.name}» را داشته باشیم"
                            } else {
                                "دستیار روزانه مراقبت و سلامت طوطی‌سانان"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "امروز ${JalaliUtils.formatJalali(todayISO, "long")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (bird != null && streakDays > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${PersianDigits.toFa(streakDays)} روز پیاپی",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        if (bird == null) {
            item {
                EmptyStateCard(
                    title = "هنوز پرنده‌ای ثبت نکرده‌اید",
                    subtitle = "اولین طوطی خود را اضافه کنید یا با داده‌های نمونه برنامه را امتحان کنید.",
                    actionLabel = "افزودن اولین پرنده",
                    onAction = onNavigateToAddBird
                )
            }
            item {
                OutlinedButton(
                    onClick = onLoadDemoData,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("بارگذاری داده‌ی نمونه (کیوی و سبزی)")
                }
            }
        } else {
            val birdWeights = state.weights.filter { it.birdId == bird.id }
            val weightStats = WeightService.computeStats(birdWeights)
            val species = SpeciesData.findById(bird.speciesId)
            val todayCareTypes = state.careLogs
                .filter { it.birdId == bird.id && it.date == todayISO }
                .map { it.type }
                .toSet()
            val todayWarningTypes = todayCareTypes.filter { it.isWarning }

            // کارت هشدار بالینی دامپزشک هنگام افت وزن یا ثبت علائم هشدار امروز
            if (weightStats.alert != null || todayWarningTypes.isNotEmpty()) {
                item {
                    val alertTitle = when {
                        weightStats.alert != null && todayWarningTypes.isNotEmpty() ->
                            "توجه فوری دامپزشکی برای ${bird.name}"
                        weightStats.alert != null ->
                            "${bird.name}: ${weightStats.alert.messageFa}"
                        else ->
                            "نشانه هشدار امروز در ${bird.name}"
                    }
                    val alertMsg = buildString {
                        if (weightStats.alert != null) {
                            append("کاهش ${PersianDigits.toFa(weightStats.alert.dropPercent, 1)}٪ نسبت به میانگین ۷ روز گذشته ثبت شده است. ")
                        }
                        if (todayWarningTypes.isNotEmpty()) {
                            append("علامت مشاهده‌شده: ${todayWarningTypes.joinToString("، ") { it.labelFa }}. ")
                        }
                        append("طوطی‌سانان ذاتاً علائم بیماری را پنهان می‌کنند؛ در صورت ادامه این نشانه‌ها، مراجعه زودهنگام به دامپزشک متخصص پرندگان حیاتی است.")
                    }
                    VetTriageAlertCard(
                        title = alertTitle,
                        message = alertMsg,
                        onOpenChecklist = onNavigateToIllness,
                        onOpenVetVisits = { onNavigateToVetVisits(bird.id) },
                        modifier = Modifier.testTag("home_vet_triage_alert")
                    )
                }
            }

            // بخش ۲: کارت خلاصه پرنده فعال
            item {
                Card(
                    onClick = { onNavigateToBirdDetail(bird.id, 0) },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().testTag("home_bird_summary_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        BirdAvatar(bird = bird, size = 62.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bird.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${species?.nameFa ?: "نامشخص"} · سن: ${JalaliUtils.ageText(bird.birthday)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            AssistChip(
                                onClick = { onNavigateToBirdDetail(bird.id, 1) },
                                label = {
                                    Text(
                                        weightStats.latestGrams?.let { "آخرین وزن: ${PersianDigits.toFa(it, 1)} گرم" }
                                            ?: "مشاهده نمودار وزن"
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.MonitorWeight, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "مشاهده پروفایل",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // بخش ۳: دکمه‌های دسترسی سریع (تغذیه + وزن‌کشی + مراقبت‌های روزانه)
            item {
                SectionHeader(
                    title = "ثبت سریع مراقبت (${bird.name})",
                    actionText = "همه موارد",
                    onAction = { onNavigateToBirdDetail(bird.id, 2) }
                )
                Spacer(Modifier.height(8.dp))

                val fedDone = CareType.FED in todayCareTypes
                val todayWeight = birdWeights.firstOrNull { it.date == todayISO }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // دکمه ثبت سریع تغذیه
                    Button(
                        onClick = { onToggleCare(bird.id, todayISO, CareType.FED) },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (fedDone) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .testTag("home_quick_feed_btn")
                    ) {
                        Icon(
                            imageVector = if (fedDone) Icons.Default.CheckCircle else Icons.Default.Restaurant,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (fedDone) "تغذیه ثبت شد" else "ثبت تغذیه",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // دکمه ثبت سریع وزن
                    FilledTonalButton(
                        onClick = { showQuickWeightDialog = true },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .testTag("home_quick_weight_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MonitorWeight,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = todayWeight?.let { "وزن امروز: ${PersianDigits.toFa(it.grams, 0)} گ" } ?: "ثبت وزن",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // اقدامات تک‌ضربه‌ای تکمیلی مراقبت روزانه
                val secondaryCareTypes = listOf(
                    CareType.WATER,
                    CareType.CAGE_CLEANED,
                    CareType.OUT_OF_CAGE,
                    CareType.BATH
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    secondaryCareTypes.forEach { cType ->
                        val active = cType in todayCareTypes
                        Surface(
                            onClick = { onToggleCare(bird.id, todayISO, cType) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface,
                            tonalElevation = if (active) 2.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 64.dp)
                                .testTag("home_care_${cType.name}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(6.dp)
                            ) {
                                Icon(
                                    imageVector = careTypeIcon(cType),
                                    contentDescription = cType.labelFa,
                                    tint = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = cType.labelFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // بخش ۳.۵: همراه دامپزشک و توصیه‌های پزشک
            item {
                val birdVisits = state.vetVisits.filter { it.birdId == bird.id }.sortedByDescending { it.date }
                val latestVisit = birdVisits.firstOrNull()
                val nextVisitDate = birdVisits.mapNotNull { it.nextVisitDate }.filter { it >= todayISO }.minOrNull()
                val pendingOrders = state.vetOrders.filter { it.birdId == bird.id && !it.completed }
                val oneYearAgoISO = JalaliUtils.addDaysISO(todayISO, -365)
                val needsAnnualCheckup = latestVisit == null || latestVisit.date < oneYearAgoISO

                SectionHeader(
                    title = "همراه دامپزشک و توصیه‌های پزشک",
                    actionText = "چک‌لیست دستورات",
                    onAction = { onNavigateToVetOrders(bird.id) }
                )
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().testTag("home_vet_companion_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.LocalHospital, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (pendingOrders.isNotEmpty())
                                        "${PersianDigits.toFa(pendingOrders.size)} توصیه پزشک در انتظار انجام"
                                    else
                                        "پرونده پزشکی ${bird.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (nextVisitDate != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = "ویزیت بعدی: ${JalaliUtils.formatJalali(nextVisitDate, "short")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (needsAnnualCheckup) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = "چکاپ سالانه دامپزشک متخصص پرندگان حتی برای طوطی‌های ظاهراً سالم، بهترین راه پیشگیری از بیماری‌های پنهان است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                                )
                            }
                        }

                        if (pendingOrders.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                pendingOrders.take(2).forEach { order ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Checkbox(
                                            checked = order.completed,
                                            onCheckedChange = { onToggleVetOrder(order) }
                                        )
                                        Text(
                                            text = order.instruction,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilledTonalButton(
                                onClick = { onNavigateToVetVisits(bird.id) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("ثبت ویزیت")
                            }
                            OutlinedButton(
                                onClick = { onNavigateToReports(bird.id) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("گزارش PDF")
                            }
                        }
                    }
                }
            }
        }

        // بخش ۴: خلاصه یادآورهای روزانه و برنامه امروز
        item {
            SectionHeader(
                title = "خلاصه یادآورهای امروز",
                actionText = "مدیریت یادآورها",
                onAction = onNavigateToReminders
            )
            Spacer(Modifier.height(8.dp))

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().testTag("home_reminders_summary_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (todayOccurrences.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.NotificationsNone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "برای امروز یادآوری تنظیم نشده است. می‌توانید زمان تغذیه، نظافت یا دارو را برنامه‌ریزی کنید.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        val total = todayOccurrences.size
                        val progress = (doneCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${PersianDigits.toFa(doneCount)} از ${PersianDigits.toFa(total)} یادآور انجام شده",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${PersianDigits.toFa((progress * 100).toInt())}٪",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SummaryPill(
                                label = "انجام‌شده: ${PersianDigits.toFa(doneCount)}",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            SummaryPill(
                                label = "در انتظار: ${PersianDigits.toFa(pendingCount)}",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (overdueCount > 0) {
                                SummaryPill(
                                    label = "گذشته: ${PersianDigits.toFa(overdueCount)}",
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            if (todayOccurrences.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    todayOccurrences.take(5).forEach { occ ->
                        TodayOccurrenceRow(
                            occ = occ,
                            birdName = state.birds.firstOrNull { it.id == occ.birdId }?.name,
                            onDone = { onDoneOccurrence(occ) },
                            onSnooze10 = { onSnoozeOccurrence(occ, 10) },
                            onSnooze60 = { onSnoozeOccurrence(occ, 60) }
                        )
                    }
                }
            }
        }

        // بخش ۵: کارت مجله روزانه طوطی‌سانان (ترجمه مقالات منابع معتبر جهانی)
        item {
            SectionHeader(
                title = "مجله روزانه طوطی‌سانان",
                actionText = "ورود به مجله",
                onAction = onNavigateToMagazine
            )
            Spacer(Modifier.height(8.dp))
            Card(
                onClick = onNavigateToMagazine,
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth().testTag("home_magazine_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f),
                        modifier = Modifier.size(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        when (magazineState) {
                            is MagazineUiState.Success -> {
                                val topArticle = magazineState.articles.firstOrNull()
                                Text(
                                    text = topArticle?.titleFa ?: "شماره امروز آماده مطالعه است",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "ترجمه‌شده از ${topArticle?.sourceName ?: "منابع جهانی"} · ${PersianDigits.toFa(magazineState.articles.size)} مقاله امروز",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            else -> {
                                Text(
                                    text = "مطالب علمی روز از سایت‌های معتبر جهانی",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "ترجمه خودکار مقالات World Parrot Trust، LafeberVet و AAV به فارسی",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    Icon(Icons.Default.ChevronLeft, contentDescription = "مطالعه مجله")
                }
            }
        }

        // بخش ۶: میانبرهای فوری ایمنی و اورژانس
        item {
            SectionHeader(title = "دسترسی سریع ایمنی")
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Card(
                    onClick = onNavigateToFoods,
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.weight(1f).testTag("home_shortcut_foods")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(
                            Icons.Default.RestaurantMenu,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("این غذا مجاز است؟", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "جست‌وجوی ۸۵+ خوراکی سمی و مجاز",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Card(
                    onClick = onNavigateToFirstAid,
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.weight(1f).testTag("home_shortcut_first_aid")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(
                            Icons.Default.Emergency,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("اورژانس و کمک اولیه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "اقدامات فوری و بررسی علائم بیماری",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // دیالوگ ثبت سریع وزن مستقیماً از داشبورد خانه
    if (showQuickWeightDialog && bird != null) {
        HomeQuickWeightDialog(
            bird = bird,
            onDismiss = { showQuickWeightDialog = false },
            onSubmit = { candidate ->
                showQuickWeightDialog = false
                val sameDay = state.weights.firstOrNull { it.birdId == bird.id && it.date == candidate.date }
                if (sameDay != null) {
                    duplicateWeightPrompt = sameDay to candidate
                } else {
                    onQuickSaveWeight(candidate, null)
                }
            }
        )
    }

    duplicateWeightPrompt?.let { (existingSameDay, newOne) ->
        AlertDialog(
            onDismissRequest = { duplicateWeightPrompt = null },
            title = { Text("وزن تکراری برای امروز") },
            text = {
                Text(
                    "برای تاریخ ${JalaliUtils.formatJalali(newOne.date, "long")} قبلاً وزن ${PersianDigits.toFa(existingSameDay.grams, 1)} گرم ثبت شده است. جایگزین شود یا به عنوان رکورد جدید اضافه شود؟"
                )
            },
            confirmButton = {
                Button(onClick = {
                    onQuickSaveWeight(newOne, existingSameDay.id)
                    duplicateWeightPrompt = null
                }) {
                    Text("جایگزین شود")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onQuickSaveWeight(newOne, null)
                    duplicateWeightPrompt = null
                }) {
                    Text("افزودن جدید")
                }
            }
        )
    }
}

@Composable
private fun SummaryPill(
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun HomeQuickWeightDialog(
    bird: Bird,
    onDismiss: () -> Unit,
    onSubmit: (WeightEntry) -> Unit
) {
    var gramsText by remember { mutableStateOf("") }
    var dateISO by remember { mutableStateOf(JalaliUtils.todayISO()) }
    var note by remember { mutableStateOf("") }

    val parsed = PersianDigits.toEn(gramsText).trim().toDoubleOrNull()
    val valid = parsed != null && parsed >= 1.0 && parsed <= 3000.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت سریع وزن (${bird.name})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = { Text("وزن (گرم، ۱ تا ۳۰۰۰) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = gramsText.isNotEmpty() && !valid,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("home_weight_grams_input")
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
                                id = "",
                                birdId = bird.id,
                                date = dateISO,
                                grams = parsed,
                                note = note.trim().ifBlank { null }
                            )
                        )
                    }
                },
                enabled = valid,
                modifier = Modifier.testTag("home_weight_submit_btn")
            ) {
                Text("ذخیره وزن")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
fun TodayOccurrenceRow(
    occ: TodayOccurrence,
    birdName: String?,
    onDone: () -> Unit,
    onSnooze10: () -> Unit,
    onSnooze60: () -> Unit
) {
    val isDone = occ.state == OccurrenceState.DONE
    val isOverdue = occ.state == OccurrenceState.OVERDUE
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDone,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = if (isDone) "انجام شده" else "علامت زدن انجام شد",
                        tint = if (isDone) MaterialTheme.colorScheme.tertiary
                        else if (isOverdue) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = occ.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface
                    )
                    val meta = buildString {
                        append("ساعت ")
                        append(PersianDigits.toFa(occ.time))
                        if (!birdName.isNullOrBlank()) {
                            append(" · ")
                            append(birdName)
                        }
                        append(" · ")
                        append(occ.state.labelFa)
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOverdue) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!isDone) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(start = 48.dp, top = 4.dp)
                ) {
                    AssistChip(
                        onClick = onDone,
                        label = { Text("انجام شد") }
                    )
                    AssistChip(
                        onClick = onSnooze10,
                        label = { Text("۱۰ دقیقه بعد") }
                    )
                    AssistChip(
                        onClick = onSnooze60,
                        label = { Text("۱ ساعت بعد") }
                    )
                }
            }
        }
    }
}
