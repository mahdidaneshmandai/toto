package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.example.R
import com.example.ai.MagazineArticle
import com.example.ai.MagazineUiState
import com.example.data.model.*
import com.example.data.staticdata.SpeciesData
import com.example.domain.service.OccurrenceState
import com.example.domain.service.TodayOccurrence
import com.example.domain.service.WeightService
import com.example.ui.components.*
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.ParrotYarTheme
import com.example.ui.theme.Spacing
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

// محاسبه پیام خوش‌آمدگویی متناسب با ساعت روز
@Composable
fun persianGreetingForHour(hour: Int): String = when (hour) {
    in 5..11 -> stringResource(R.string.home_greeting_morning)
    in 12..15 -> stringResource(R.string.home_greeting_noon)
    in 16..19 -> stringResource(R.string.home_greeting_evening)
    else -> stringResource(R.string.home_greeting_night)
}

// بخش ۱: خوش‌آمدگویی زمان‌محور به همراه نام و تصویر پرنده فعال
@Composable
fun HomeGreetingSection(
    greeting: String,
    bird: Bird?,
    todayISO: String,
    streakDays: Int,
    onOpenBirdDetail: (String) -> Unit,
    onAddBird: () -> Unit,
    onLoadDemoData: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        modifier = modifier.fillMaxWidth()
    ) {
        AppCard(
            onClick = bird?.let { b -> { onOpenBirdDetail(b.id) } },
            modifier = Modifier.testTag("home_greeting_card")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = greeting,
                        style = AppTextStyles.title,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (bird != null) {
                            stringResource(R.string.home_greeting_subtitle_bird, bird.name)
                        } else {
                            stringResource(R.string.home_greeting_subtitle_default)
                        },
                        style = AppTextStyles.body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Text(
                            text = stringResource(R.string.home_today_date, JalaliUtils.formatJalali(todayISO, "long")),
                            style = AppTextStyles.caption,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (bird != null && streakDays > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(Spacing.lg)
                                )
                                Text(
                                    text = stringResource(R.string.home_streak_days, PersianDigits.toFa(streakDays)),
                                    style = AppTextStyles.caption,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                    if (bird != null) {
                        val speciesName = SpeciesData.findById(bird.speciesId)?.nameFa
                            ?: stringResource(R.string.home_species_unknown)
                        Text(
                            text = stringResource(
                                R.string.home_bird_species_age,
                                speciesName,
                                JalaliUtils.ageText(bird.birthday)
                            ),
                            style = AppTextStyles.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (bird != null) {
                    BirdAvatar(bird = bird, size = Spacing.xxl + Spacing.lg)
                }
            }
        }

        if (bird == null) {
            EmptyState(
                title = stringResource(R.string.home_no_bird_title),
                message = stringResource(R.string.home_no_bird_message),
                actionLabel = stringResource(R.string.home_no_bird_action),
                onAction = onAddBird
            )
            SecondaryButton(
                text = stringResource(R.string.home_load_demo_data),
                onClick = onLoadDemoData,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// بخش ۲: حداکثر ۳ یادآور امروز با دکمه مشاهده همه
@Composable
fun HomeTodayRemindersSection(
    occurrences: List<TodayOccurrence>,
    birds: List<Bird>,
    onSeeAll: () -> Unit,
    onSelectOccurrence: (TodayOccurrence) -> Unit,
    modifier: Modifier = Modifier
) {
    val doneCount = occurrences.count { it.state == OccurrenceState.DONE }
    val subtitle = if (occurrences.isNotEmpty()) {
        stringResource(
            R.string.home_today_reminders_progress,
            PersianDigits.toFa(doneCount),
            PersianDigits.toFa(occurrences.size)
        )
    } else null

    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        modifier = modifier.fillMaxWidth().testTag("home_reminders_summary_card")
    ) {
        SectionHeader(
            title = stringResource(R.string.home_today_reminders_title),
            subtitle = subtitle,
            actionText = stringResource(R.string.home_see_all),
            onAction = onSeeAll
        )

        if (occurrences.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.home_reminders_empty_title),
                message = stringResource(R.string.home_reminders_empty_message),
                icon = Icons.Outlined.NotificationsNone,
                actionLabel = stringResource(R.string.home_reminders_empty_action),
                onAction = onSeeAll
            )
        } else {
            occurrences.take(3).forEach { occ ->
                val isDone = occ.state == OccurrenceState.DONE
                val isOverdue = occ.state == OccurrenceState.OVERDUE
                val birdName = birds.firstOrNull { it.id == occ.birdId }?.name
                val formattedTime = PersianDigits.toFa(occ.time)
                val meta = if (!birdName.isNullOrBlank()) {
                    stringResource(R.string.home_reminder_meta_with_bird, formattedTime, birdName, occ.state.labelFa)
                } else {
                    stringResource(R.string.home_reminder_meta_no_bird, formattedTime, occ.state.labelFa)
                }

                ListRow(
                    title = occ.title,
                    subtitle = meta,
                    leadingIcon = if (isDone) Icons.Default.CheckCircle else reminderKindIcon(occ.kind),
                    iconTint = when {
                        isDone -> MaterialTheme.colorScheme.tertiary
                        isOverdue -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.primary
                    },
                    trailingText = occ.state.labelFa,
                    showChevron = !isDone,
                    onClick = { onSelectOccurrence(occ) }
                )
            }
        }
    }
}

// بخش ۳: ردیف کاشی‌های خلاصه وضعیت (وزن، سلامت، آموزش)
@Composable
fun HomeSummaryTilesSection(
    bird: Bird,
    weights: List<WeightEntry>,
    careLogs: List<CareLog>,
    trainingSessions: List<TrainingSession>,
    todayISO: String,
    onOpenWeight: () -> Unit,
    onOpenHealth: (hasAlert: Boolean) -> Unit,
    onOpenTraining: () -> Unit,
    modifier: Modifier = Modifier
) {
    val birdWeights = weights.filter { it.birdId == bird.id }
    val weightStats = WeightService.computeStats(birdWeights)
    val todayCareTypes = careLogs.filter { it.birdId == bird.id && it.date == todayISO }.map { it.type }.toSet()
    val warningCount = todayCareTypes.count { it.isWarning } + if (weightStats.alert != null) 1 else 0
    val hasAlert = warningCount > 0
    val trainingCount = trainingSessions.count { it.birdId == bird.id }

    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        modifier = modifier.fillMaxWidth().testTag("home_bird_summary_card")
    ) {
        SectionHeader(title = stringResource(R.string.home_summary_section_title, bird.name))
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            modifier = Modifier.fillMaxWidth()
        ) {
            StatTile(
                label = stringResource(R.string.home_stat_weight_label),
                value = weightStats.latestGrams?.let { PersianDigits.toFa(it, 1) }
                    ?: stringResource(R.string.home_stat_empty_value),
                unit = if (weightStats.latestGrams != null) stringResource(R.string.home_stat_weight_unit) else null,
                icon = Icons.Outlined.MonitorWeight,
                accentColor = if (weightStats.alert != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                onClick = onOpenWeight,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = stringResource(R.string.home_stat_health_label),
                value = PersianDigits.toFa(if (hasAlert) warningCount else todayCareTypes.size),
                unit = stringResource(if (hasAlert) R.string.home_stat_health_warning_unit else R.string.home_stat_health_care_unit),
                icon = Icons.Outlined.HealthAndSafety,
                accentColor = if (hasAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                onClick = { onOpenHealth(hasAlert) },
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = stringResource(R.string.home_stat_training_label),
                value = PersianDigits.toFa(trainingCount),
                unit = stringResource(R.string.home_stat_training_unit),
                icon = Icons.Outlined.School,
                accentColor = MaterialTheme.colorScheme.secondary,
                onClick = onOpenTraining,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// بخش ۴: یک کارت برای تازه‌ترین مقاله مجله روزانه
@Composable
fun HomeMagazineTeaserSection(
    magazineState: MagazineUiState,
    onOpenMagazine: () -> Unit,
    modifier: Modifier = Modifier
) {
    val featuredArticle: MagazineArticle? = when (magazineState) {
        is MagazineUiState.Success -> magazineState.articles.firstOrNull()
        is MagazineUiState.Error -> magazineState.cachedArticles.firstOrNull()
        else -> null
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        modifier = modifier.fillMaxWidth()
    ) {
        SectionHeader(
            title = stringResource(R.string.home_magazine_section_title),
            actionText = stringResource(R.string.home_magazine_open),
            onAction = onOpenMagazine
        )

        AppCard(onClick = onOpenMagazine, modifier = Modifier.testTag("home_magazine_card")) {
            if (magazineState is MagazineUiState.Loading) {
                Text(
                    text = stringResource(R.string.home_magazine_loading_title),
                    style = AppTextStyles.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(Spacing.sm))
                LoadingSkeletonBox(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(Spacing.xs))
                LoadingSkeletonBox(modifier = Modifier.fillMaxWidth(0.65f))
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoStories,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = featuredArticle?.titleFa ?: stringResource(R.string.home_magazine_default_title),
                            style = AppTextStyles.heading,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = when {
                            featuredArticle != null -> stringResource(
                                R.string.home_magazine_article_meta,
                                featuredArticle.categoryFa,
                                featuredArticle.sourceName,
                                PersianDigits.toFa(featuredArticle.readMinutes)
                            )
                            magazineState is MagazineUiState.Success -> stringResource(R.string.home_magazine_ready_title)
                            magazineState is MagazineUiState.Empty -> magazineState.message
                            magazineState is MagazineUiState.Error -> magazineState.message
                            else -> stringResource(R.string.home_magazine_default_subtitle)
                        }
                        Text(
                            text = subtitle,
                            style = AppTextStyles.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.home_magazine_open),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeGreetingSectionPreview() {
    ParrotYarTheme {
        val sampleBird = Bird("p1", stringResource(R.string.home_preview_bird_name), "cockatiel", Gender.MALE)
        HomeGreetingSection(
            greeting = stringResource(R.string.home_greeting_morning),
            bird = sampleBird,
            todayISO = "2026-11-29",
            streakDays = 5,
            onOpenBirdDetail = {},
            onAddBird = {},
            onLoadDemoData = {},
            modifier = Modifier.padding(Spacing.lg)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeTodayRemindersSectionPreview() {
    ParrotYarTheme {
        val sampleBird = Bird("p1", stringResource(R.string.home_preview_bird_name), "cockatiel")
        val occurrences = listOf(
            TodayOccurrence("o1", "r1", "p1", ReminderKind.FEED, stringResource(R.string.home_preview_reminder_1), null, "08:30", "2026-11-29", OccurrenceState.DUE),
            TodayOccurrence("o2", "r2", "p1", ReminderKind.CAGE, stringResource(R.string.home_preview_reminder_2), null, "18:00", "2026-11-29", OccurrenceState.DONE)
        )
        HomeTodayRemindersSection(occurrences, listOf(sampleBird), {}, {}, Modifier.padding(Spacing.lg))
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeSummaryTilesSectionPreview() {
    ParrotYarTheme {
        val sampleBird = Bird("p1", stringResource(R.string.home_preview_bird_name), "cockatiel")
        HomeSummaryTilesSection(
            bird = sampleBird,
            weights = listOf(WeightEntry("w1", "p1", 92.5, "2026-11-29")),
            careLogs = emptyList(),
            trainingSessions = listOf(TrainingSession("t1", "p1", "2026-11-29", 10, "step_up", 5)),
            todayISO = "2026-11-29",
            onOpenWeight = {},
            onOpenHealth = {},
            onOpenTraining = {},
            modifier = Modifier.padding(Spacing.lg)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeMagazineTeaserSectionPreview() {
    ParrotYarTheme {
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
            publishedDateISO = "2026-11-29"
        )
        HomeMagazineTeaserSection(
            magazineState = MagazineUiState.Success(listOf(article), "2026-11-29", fromCache = false),
            onOpenMagazine = {},
            modifier = Modifier.padding(Spacing.lg)
        )
    }
}
