package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.R
import com.example.data.model.Bird
import com.example.data.model.DarkModePref
import com.example.data.model.Gender
import com.example.data.model.Reminder
import com.example.data.model.ReminderKind
import com.example.data.model.WeightEntry
import com.example.data.staticdata.SpeciesData
import com.example.domain.service.OccurrenceState
import com.example.domain.service.ReminderService
import com.example.domain.service.WeightService
import com.example.ui.components.AppCard
import com.example.ui.components.AppTextButton
import com.example.ui.components.BirdAvatar
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ScreenScaffold
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.ParrotYarTheme
import com.example.ui.theme.Spacing
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

// صفحه فهرست پرنده‌ها با پشتیبانی از حالت‌های بارگذاری، خطا، خالی و محتوا
@Composable
fun BirdsListScreen(
    state: ParrotUiState,
    onBirdClick: (String) -> Unit,
    onAddBirdClick: () -> Unit,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    var showPremiumDialog by remember { mutableStateOf(false) }
    var todayISO by remember { mutableStateOf(JalaliUtils.todayISO()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        todayISO = JalaliUtils.todayISO()
    }

    val handleAddClick = {
        if (state.birds.size >= state.limits.maxBirds) {
            showPremiumDialog = true
        } else {
            onAddBirdClick()
        }
    }

    ScreenScaffold(
        modifier = modifier,
        floatingActionButton = {
            if (!state.isLoading && errorMessage == null && state.birds.isNotEmpty()) {
                FloatingActionButton(
                    onClick = handleAddClick,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = Spacing.xs / 4,
                        pressedElevation = Spacing.xs / 4,
                        focusedElevation = Spacing.xs / 4,
                        hoveredElevation = Spacing.xs / 4
                    ),
                    modifier = Modifier.testTag("add_bird_fab")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.birds_add_fab_cd),
                        modifier = Modifier.size(Spacing.xl)
                    )
                }
            }
        }
    ) { innerPadding ->
        when {
            state.isLoading -> {
                LoadingSkeletonList(
                    count = 3,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(Spacing.lg)
                        .testTag("birds_loading_state")
                )
            }

            errorMessage != null -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(Spacing.lg)
                ) {
                    ErrorState(
                        message = errorMessage.ifBlank { stringResource(R.string.birds_load_error_default) },
                        onRetry = onRetry,
                        modifier = Modifier.testTag("birds_error_state")
                    )
                }
            }

            state.birds.isEmpty() -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(Spacing.lg)
                ) {
                    EmptyState(
                        title = stringResource(R.string.birds_empty_title),
                        message = stringResource(R.string.birds_empty_message),
                        icon = Icons.Outlined.Pets,
                        actionLabel = stringResource(R.string.birds_add_action),
                        onAction = handleAddClick,
                        modifier = Modifier.testTag("birds_empty_state")
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(
                        start = Spacing.lg,
                        end = Spacing.lg,
                        top = Spacing.lg,
                        bottom = Spacing.xxl * 3
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    item(key = "birds_header") {
                        SectionHeader(
                            title = stringResource(
                                R.string.birds_section_title,
                                PersianDigits.toFa(state.birds.size)
                            )
                        )
                    }

                    items(state.birds, key = { it.id }) { bird ->
                        BirdListRowCard(
                            bird = bird,
                            state = state,
                            todayISO = todayISO,
                            onClick = { onBirdClick(bird.id) }
                        )
                    }
                }
            }
        }
    }

    if (showPremiumDialog) {
        AlertDialog(
            onDismissRequest = { showPremiumDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.birds_premium_dialog_title),
                    style = AppTextStyles.heading
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.birds_premium_dialog_message),
                    style = AppTextStyles.body
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = stringResource(R.string.birds_premium_dialog_upgrade),
                    onClick = {
                        showPremiumDialog = false
                        onUpgradeClick()
                    }
                )
            },
            dismissButton = {
                AppTextButton(
                    text = stringResource(R.string.birds_close),
                    onClick = { showPremiumDialog = false }
                )
            }
        )
    }
}

@Composable
private fun BirdListRowCard(
    bird: Bird,
    state: ParrotUiState,
    todayISO: String,
    onClick: () -> Unit
) {
    val species = remember(bird.speciesId) { SpeciesData.findById(bird.speciesId) }
    val birdWeights = remember(state.weights, bird.id) { state.weights.filter { it.birdId == bird.id } }
    val stats = remember(birdWeights) { WeightService.computeStats(birdWeights) }
    val nextRem = remember(todayISO, state.reminders, state.completions, state.medications, bird.id) {
        ReminderService.getOccurrencesForDate(
            todayISO,
            state.reminders.filter { it.birdId == null || it.birdId == bird.id },
            state.completions,
            state.medications.filter { it.birdId == bird.id }
        ).firstOrNull { it.state != OccurrenceState.DONE }
    }

    val speciesText = stringResource(
        R.string.birds_species_gender,
        species?.nameFa ?: stringResource(R.string.birds_species_unknown),
        bird.gender.labelFa
    )
    val latestWeightText = stats.latestGrams?.let {
        stringResource(R.string.birds_weight_grams, PersianDigits.toFa(it, 1))
    } ?: stringResource(R.string.birds_weight_none)

    AppCard(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = Spacing.xxl + Spacing.lg)
            .testTag("bird_card_${bird.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            modifier = Modifier.fillMaxWidth()
        ) {
            BirdAvatar(bird = bird, size = Spacing.xxl + Spacing.xl)
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = bird.name,
                    style = AppTextStyles.heading,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = speciesText,
                    style = AppTextStyles.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.birds_age_weight,
                        JalaliUtils.ageText(bird.birthday),
                        latestWeightText
                    ),
                    style = AppTextStyles.label,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (nextRem != null) {
                    Text(
                        text = stringResource(
                            R.string.birds_next_reminder,
                            nextRem.title,
                            PersianDigits.toFa(nextRem.time)
                        ),
                        style = AppTextStyles.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = stringResource(R.string.birds_view_details_cd, bird.name),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Spacing.xl)
            )
        }
    }
}

@Composable
private fun BirdsListPreviewContent() {
    val todayISO = "2026-11-29"
    val bird1 = Bird("b1", stringResource(R.string.birds_preview_bird_1), "cockatiel", Gender.MALE)
    val bird2 = Bird("b2", stringResource(R.string.birds_preview_bird_2), "budgie", Gender.FEMALE)
    val previewState = ParrotUiState(
        isLoading = false,
        birds = listOf(bird1, bird2),
        selectedBird = bird1,
        weights = listOf(WeightEntry("w1", "b1", 92.5, todayISO)),
        reminders = listOf(
            Reminder(
                id = "r1",
                birdId = "b1",
                kind = ReminderKind.FEED,
                title = stringResource(R.string.birds_preview_reminder),
                time = "08:30",
                startDate = todayISO
            )
        )
    )
    BirdsListScreen(
        state = previewState,
        onBirdClick = {},
        onAddBirdClick = {},
        onUpgradeClick = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun BirdsListScreenLightPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.LIGHT) {
        BirdsListPreviewContent()
    }
}

@Preview(showBackground = true)
@Composable
private fun BirdsListScreenDarkPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.DARK) {
        BirdsListPreviewContent()
    }
}
