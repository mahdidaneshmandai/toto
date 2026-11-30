package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.R
import com.example.ai.MagazineArticle
import com.example.ai.MagazineUiState
import com.example.data.model.*
import com.example.domain.service.OccurrenceState
import com.example.domain.service.ReminderService
import com.example.domain.service.TodayOccurrence
import com.example.ui.components.AppCard
import com.example.ui.components.AppTextButton
import com.example.ui.components.ScreenScaffold
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.ParrotYarTheme
import com.example.ui.theme.Spacing
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils
import com.example.util.PersianDigits
import java.util.Calendar

// صفحه داشبورد خانه: خوش‌آمدگویی، یادآورهای امروز، خلاصه وضعیت، مجله روزانه و برگه امکانات بیشتر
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
    var todayISO by remember { mutableStateOf(JalaliUtils.todayISO()) }
    var currentHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        todayISO = JalaliUtils.todayISO()
        currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    }
    val greeting = persianGreetingForHour(currentHour)
    val bird = state.selectedBird

    val todayOccurrences = remember(state.reminders, state.completions, state.medications, todayISO) {
        ReminderService.getOccurrencesForDate(todayISO, state.reminders, state.completions, state.medications)
    }

    var showMoreSheet by remember { mutableStateOf(false) }
    var showQuickWeightDialog by remember { mutableStateOf(false) }
    var duplicateWeightPrompt by remember { mutableStateOf<Pair<WeightEntry, WeightEntry>?>(null) }
    var selectedOccurrence by remember { mutableStateOf<TodayOccurrence?>(null) }

    ScreenScaffold(modifier = modifier) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            item {
                HomeGreetingSection(
                    greeting = greeting,
                    bird = bird,
                    todayISO = todayISO,
                    streakDays = streakDays,
                    onOpenBirdDetail = { id -> onNavigateToBirdDetail(id, 0) },
                    onAddBird = onNavigateToAddBird,
                    onLoadDemoData = onLoadDemoData
                )
            }

            item {
                HomeTodayRemindersSection(
                    occurrences = todayOccurrences,
                    birds = state.birds,
                    onSeeAll = onNavigateToReminders,
                    onSelectOccurrence = { occ -> selectedOccurrence = occ }
                )
            }

            if (bird != null) {
                item {
                    HomeSummaryTilesSection(
                        bird = bird,
                        weights = state.weights,
                        careLogs = state.careLogs,
                        trainingSessions = state.trainingSessions,
                        todayISO = todayISO,
                        onOpenWeight = { onNavigateToBirdDetail(bird.id, 1) },
                        onOpenHealth = { hasAlert ->
                            if (hasAlert) onNavigateToIllness() else onNavigateToBirdDetail(bird.id, 3)
                        },
                        onOpenTraining = { onNavigateToBirdDetail(bird.id, 4) }
                    )
                }
            }

            item {
                HomeMagazineTeaserSection(
                    magazineState = magazineState,
                    onOpenMagazine = onNavigateToMagazine
                )
            }

            item {
                SecondaryButton(
                    text = stringResource(R.string.home_more_button),
                    icon = Icons.Outlined.Tune,
                    onClick = { showMoreSheet = true },
                    modifier = Modifier.fillMaxWidth().testTag("home_more_actions_btn")
                )
            }
        }
    }

    if (showMoreSheet) {
        HomeMoreActionsSheet(
            state = state,
            todayISO = todayISO,
            onDismiss = { showMoreSheet = false },
            onOpenQuickWeight = { showQuickWeightDialog = true },
            onToggleCare = onToggleCare,
            onToggleVetOrder = onToggleVetOrder,
            onNavigateToBirdDetail = onNavigateToBirdDetail,
            onNavigateToFoods = onNavigateToFoods,
            onNavigateToFirstAid = onNavigateToFirstAid,
            onNavigateToIllness = onNavigateToIllness,
            onNavigateToVetVisits = onNavigateToVetVisits,
            onNavigateToVetOrders = onNavigateToVetOrders,
            onNavigateToReports = onNavigateToReports
        )
    }

    if (showQuickWeightDialog && bird != null) {
        HomeQuickWeightDialog(
            bird = bird,
            onDismiss = { showQuickWeightDialog = false },
            onSubmit = { candidate ->
                showQuickWeightDialog = false
                val sameDay = state.weights.firstOrNull { it.birdId == bird.id && it.date == candidate.date }
                if (sameDay != null) duplicateWeightPrompt = sameDay to candidate
                else onQuickSaveWeight(candidate, null)
            }
        )
    }

    duplicateWeightPrompt?.let { (existingSameDay, newOne) ->
        HomeDuplicateWeightDialog(
            existingSameDay = existingSameDay,
            newEntry = newOne,
            onReplace = { onQuickSaveWeight(newOne, existingSameDay.id); duplicateWeightPrompt = null },
            onAddNew = { onQuickSaveWeight(newOne, null); duplicateWeightPrompt = null },
            onDismiss = { duplicateWeightPrompt = null }
        )
    }

    selectedOccurrence?.let { occ ->
        HomeOccurrenceActionDialog(
            occ = occ,
            birdName = state.birds.firstOrNull { it.id == occ.birdId }?.name,
            onDone = { onDoneOccurrence(occ); selectedOccurrence = null },
            onSnooze10 = { onSnoozeOccurrence(occ, 10); selectedOccurrence = null },
            onSnooze60 = { onSnoozeOccurrence(occ, 60); selectedOccurrence = null },
            onDismiss = { selectedOccurrence = null }
        )
    }
}

// ردیف یادآور امروز با حفظ امضای عمومی برای صفحه یادآورها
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
    val formattedTime = PersianDigits.toFa(occ.time)
    val meta = if (!birdName.isNullOrBlank()) {
        stringResource(R.string.home_reminder_meta_with_bird, formattedTime, birdName, occ.state.labelFa)
    } else {
        stringResource(R.string.home_reminder_meta_no_bird, formattedTime, occ.state.labelFa)
    }

    AppCard(
        containerColor = if (isDone) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surface
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onDone) {
                Icon(
                    imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = stringResource(
                        if (isDone) R.string.home_reminder_done_cd else R.string.home_reminder_mark_done_cd
                    ),
                    tint = when {
                        isDone -> MaterialTheme.colorScheme.tertiary
                        isOverdue -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = occ.title,
                    style = AppTextStyles.body,
                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = meta,
                    style = AppTextStyles.caption,
                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!isDone) {
            Spacer(Modifier.height(Spacing.xs))
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                modifier = Modifier.padding(start = Spacing.xxl)
            ) {
                AppTextButton(text = stringResource(R.string.home_action_done), onClick = onDone)
                AppTextButton(text = stringResource(R.string.home_action_snooze_10), onClick = onSnooze10)
                AppTextButton(text = stringResource(R.string.home_action_snooze_60), onClick = onSnooze60)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    ParrotYarTheme {
        val todayISO = JalaliUtils.todayISO()
        val bird = Bird("p1", stringResource(R.string.home_preview_bird_name), "cockatiel", Gender.MALE)
        val previewState = ParrotUiState(
            isLoading = false,
            birds = listOf(bird),
            selectedBird = bird,
            weights = listOf(WeightEntry("w1", "p1", 92.5, todayISO)),
            reminders = listOf(Reminder("r1", "p1", ReminderKind.FEED, stringResource(R.string.home_preview_reminder_1), "08:30", todayISO)),
            trainingSessions = listOf(TrainingSession("t1", "p1", todayISO, 10, "step_up", 5))
        )
        val article = MagazineArticle(
            id = "m1",
            titleFa = stringResource(R.string.home_preview_article_title),
            categoryFa = stringResource(R.string.home_preview_article_category),
            sourceName = stringResource(R.string.home_preview_article_source),
            sourceDomain = "lafeber.com",
            readMinutes = 4,
            summaryFa = "",
            bodyParagraphs = emptyList(),
            keyTakeawayFa = "",
            publishedDateISO = todayISO
        )
        HomeScreen(
            state = previewState,
            streakDays = 4,
            magazineState = MagazineUiState.Success(listOf(article), todayISO, fromCache = false),
            onToggleCare = { _, _, _ -> },
            onQuickSaveWeight = { _, _ -> },
            onToggleVetOrder = {},
            onDoneOccurrence = {},
            onSnoozeOccurrence = { _, _ -> },
            onNavigateToBirdDetail = { _, _ -> },
            onNavigateToAddBird = {},
            onNavigateToReminders = {},
            onNavigateToFoods = {},
            onNavigateToFirstAid = {},
            onNavigateToIllness = {},
            onNavigateToVetVisits = {},
            onNavigateToVetOrders = {},
            onNavigateToReports = {},
            onNavigateToMagazine = {},
            onLoadDemoData = {}
        )
    }
}
