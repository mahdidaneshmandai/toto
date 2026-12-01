package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.example.R
import com.example.data.model.Bird
import com.example.data.model.BreedingEvent
import com.example.data.model.CareType
import com.example.data.model.DarkModePref
import com.example.data.model.Gender
import com.example.data.model.TrainingSession
import com.example.data.model.VetVisit
import com.example.data.model.VocabularyItem
import com.example.data.model.WeightEntry
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.ScreenScaffold
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.ParrotYarTheme
import com.example.ui.theme.Spacing
import com.example.ui.viewmodel.ParrotUiState

// صفحه جزئیات پرنده با ۶ تب و پوشش حالت‌های بارگذاری، خطا، خالی و محتوا
@Composable
fun BirdDetailScreen(
    birdId: String,
    initialTab: Int,
    state: ParrotUiState,
    streakDays: Int,
    onDeleteBird: (String) -> Unit,
    onSaveWeight: (WeightEntry, String?) -> Unit,
    onDeleteWeight: (String) -> Unit,
    onToggleCare: (String, String, CareType) -> Unit,
    onSaveCareDetails: (String, String, CareType, String?, String?) -> Unit,
    onSaveSession: (TrainingSession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onSaveVocab: (VocabularyItem) -> Unit,
    onDeleteVocab: (String) -> Unit,
    onSaveBreedingEvent: (BreedingEvent) -> Unit,
    onDeleteBreedingEvent: (String) -> Unit,
    onEditBird: (String) -> Unit,
    onBirdDeleted: () -> Unit,
    onNavigateToVetVisits: (String) -> Unit,
    onNavigateToVetOrders: (String) -> Unit,
    onNavigateToMedications: (String) -> Unit,
    onNavigateToIllness: () -> Unit,
    onNavigateToTraining: (String) -> Unit,
    onNavigateToBreeding: (String) -> Unit,
    onNavigateToReport: (String) -> Unit,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    val bird = state.birds.firstOrNull { it.id == birdId }
    var selectedTab by remember(birdId, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 5)) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ScreenScaffold(modifier = modifier) { innerPadding ->
        when {
            state.isLoading -> {
                LoadingSkeletonList(
                    count = 3,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(Spacing.lg)
                        .testTag("bird_detail_loading_state")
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
                        message = errorMessage.ifBlank { stringResource(R.string.bird_detail_load_error) },
                        onRetry = onRetry,
                        modifier = Modifier.testTag("bird_detail_error_state")
                    )
                }
            }

            bird == null -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(Spacing.lg)
                ) {
                    EmptyState(
                        title = stringResource(R.string.bird_detail_not_found_title),
                        message = stringResource(R.string.bird_detail_not_found_message),
                        icon = Icons.Outlined.Pets,
                        modifier = Modifier.testTag("bird_detail_empty_state")
                    )
                }
            }

            else -> {
                val tabs = listOf(
                    stringResource(R.string.bird_detail_tab_summary),
                    stringResource(R.string.bird_detail_tab_weight),
                    stringResource(R.string.bird_detail_tab_care),
                    stringResource(R.string.bird_detail_tab_health),
                    stringResource(R.string.bird_detail_tab_training),
                    stringResource(R.string.bird_detail_tab_breeding)
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = Spacing.md,
                        containerColor = MaterialTheme.colorScheme.background
                    ) {
                        tabs.forEachIndexed { idx, title ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                modifier = Modifier.heightIn(min = Spacing.xxl + Spacing.lg),
                                text = {
                                    Text(
                                        text = title,
                                        style = AppTextStyles.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }

                    when (selectedTab) {
                        0 -> BirdSummaryTab(
                            bird = bird,
                            state = state,
                            onEdit = { onEditBird(bird.id) },
                            onDelete = { showDeleteConfirm = true },
                            onOpenReport = { onNavigateToReport(bird.id) }
                        )
                        1 -> WeightTabContent(
                            bird = bird,
                            state = state,
                            onSaveWeight = onSaveWeight,
                            onDeleteWeight = onDeleteWeight,
                            onUpgradeClick = onUpgradeClick
                        )
                        2 -> CareLogTabContent(
                            bird = bird,
                            state = state,
                            streakDays = streakDays,
                            onToggleCare = onToggleCare,
                            onSaveDetails = onSaveCareDetails,
                            onOpenIllness = onNavigateToIllness,
                            onOpenVetVisits = { onNavigateToVetVisits(bird.id) }
                        )
                        3 -> BirdHealthTab(
                            bird = bird,
                            state = state,
                            onOpenVetVisits = { onNavigateToVetVisits(bird.id) },
                            onOpenVetOrders = { onNavigateToVetOrders(bird.id) },
                            onOpenMedications = { onNavigateToMedications(bird.id) },
                            onOpenReport = { onNavigateToReport(bird.id) }
                        )
                        4 -> TrainingScreen(
                            bird = bird,
                            state = state,
                            onSaveSession = onSaveSession,
                            onDeleteSession = onDeleteSession,
                            onSaveVocab = onSaveVocab,
                            onDeleteVocab = onDeleteVocab
                        )
                        5 -> BreedingScreen(
                            bird = bird,
                            state = state,
                            onSaveEvent = onSaveBreedingEvent,
                            onDeleteEvent = onDeleteBreedingEvent,
                            onUpgradeClick = onUpgradeClick
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && bird != null) {
        ConfirmActionDialog(
            title = stringResource(R.string.bird_detail_delete_title, bird.name),
            message = stringResource(R.string.bird_detail_delete_message),
            confirmLabel = stringResource(R.string.bird_detail_delete_confirm),
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDeleteBird(bird.id)
                onBirdDeleted()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun BirdDetailPreviewContent() {
    val todayISO = "2026-11-29"
    val bird = Bird("b1", stringResource(R.string.birds_preview_bird_1), "cockatiel", Gender.MALE)
    val state = ParrotUiState(
        isLoading = false,
        birds = listOf(bird),
        selectedBird = bird,
        weights = listOf(WeightEntry("w1", "b1", 92.5, todayISO)),
        vetVisits = listOf(VetVisit("v1", "b1", todayISO, reason = stringResource(R.string.bird_detail_vet_visits_subtitle)))
    )
    BirdDetailScreen(
        birdId = "b1",
        initialTab = 0,
        state = state,
        streakDays = 3,
        onDeleteBird = {},
        onSaveWeight = { _, _ -> },
        onDeleteWeight = {},
        onToggleCare = { _, _, _ -> },
        onSaveCareDetails = { _, _, _, _, _ -> },
        onSaveSession = {},
        onDeleteSession = {},
        onSaveVocab = {},
        onDeleteVocab = {},
        onSaveBreedingEvent = {},
        onDeleteBreedingEvent = {},
        onEditBird = {},
        onBirdDeleted = {},
        onNavigateToVetVisits = {},
        onNavigateToVetOrders = {},
        onNavigateToMedications = {},
        onNavigateToIllness = {},
        onNavigateToTraining = {},
        onNavigateToBreeding = {},
        onNavigateToReport = {},
        onUpgradeClick = {}
    )
}

@Preview(showBackground = true)
@Composable
private fun BirdDetailScreenLightPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.LIGHT) {
        BirdDetailPreviewContent()
    }
}

@Preview(showBackground = true)
@Composable
private fun BirdDetailScreenDarkPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.DARK) {
        BirdDetailPreviewContent()
    }
}
