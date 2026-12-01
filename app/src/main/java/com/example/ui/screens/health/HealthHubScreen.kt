package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.PictureAsPdf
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import com.example.R
import com.example.data.model.Bird
import com.example.data.model.DarkModePref
import com.example.data.model.Gender
import com.example.data.staticdata.FirstAidData
import com.example.ui.components.AppCard
import com.example.ui.components.ErrorState
import com.example.ui.components.ListRow
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.ScreenScaffold
import com.example.ui.components.SecondaryButton
import com.example.ui.components.VetDisclaimerBanner
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.ParrotYarTheme
import com.example.ui.theme.Spacing
import com.example.util.PersianDigits

// مرکز سلامت: بررسی علائم بیماری، کمک‌های اولیه، ویزیت‌های دامپزشکی، دستورات و داروها
@Composable
fun HealthHubScreen(
    selectedBird: Bird?,
    pendingVetOrdersCount: Int = 0,
    onOpenIllness: () -> Unit,
    onOpenFirstAid: () -> Unit,
    onOpenVetVisits: (String) -> Unit,
    onOpenVetOrders: (String) -> Unit,
    onOpenMeds: (String) -> Unit,
    onOpenReports: (String) -> Unit,
    onOpenScientificSources: () -> Unit = {},
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    var prepExpanded by remember { mutableStateOf(false) }

    ScreenScaffold(modifier = modifier) { innerPadding ->
        when {
            isLoading -> {
                LoadingSkeletonList(
                    count = 4,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(Spacing.lg)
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
                        message = errorMessage.ifBlank { stringResource(R.string.health_load_error) },
                        onRetry = onRetry
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    item(key = "health_hub_vet_disclaimer") { VetDisclaimerBanner() }

                    item(key = "health_hub_illness") {
                        ListRow(
                            title = stringResource(R.string.health_illness_title),
                            subtitle = stringResource(R.string.health_illness_subtitle),
                            leadingIcon = Icons.Outlined.Checklist,
                            iconTint = MaterialTheme.colorScheme.secondary,
                            showChevron = true,
                            onClick = onOpenIllness
                        )
                    }

                    item(key = "health_hub_first_aid") {
                        ListRow(
                            title = stringResource(
                                R.string.health_first_aid_title,
                                PersianDigits.toFa(FirstAidData.cards.size)
                            ),
                            subtitle = stringResource(R.string.health_first_aid_subtitle),
                            leadingIcon = Icons.Outlined.Emergency,
                            iconTint = MaterialTheme.colorScheme.error,
                            showChevron = true,
                            onClick = onOpenFirstAid
                        )
                    }

                    if (selectedBird != null) {
                        item(key = "health_hub_vet_orders") {
                            ListRow(
                                title = stringResource(R.string.health_vet_orders_title, selectedBird.name),
                                subtitle = if (pendingVetOrdersCount > 0) {
                                    stringResource(
                                        R.string.health_vet_orders_subtitle_pending,
                                        PersianDigits.toFa(pendingVetOrdersCount)
                                    )
                                } else {
                                    stringResource(R.string.health_vet_orders_subtitle_empty)
                                },
                                leadingIcon = Icons.Outlined.AssignmentTurnedIn,
                                iconTint = MaterialTheme.colorScheme.primary,
                                showChevron = true,
                                onClick = { onOpenVetOrders(selectedBird.id) }
                            )
                        }

                        item(key = "health_hub_vet_visits") {
                            ListRow(
                                title = stringResource(R.string.health_vet_visits_title, selectedBird.name),
                                subtitle = stringResource(R.string.health_vet_visits_subtitle),
                                leadingIcon = Icons.Outlined.LocalHospital,
                                iconTint = MaterialTheme.colorScheme.primary,
                                showChevron = true,
                                onClick = { onOpenVetVisits(selectedBird.id) }
                            )
                        }

                        item(key = "health_hub_meds") {
                            ListRow(
                                title = stringResource(R.string.health_meds_title, selectedBird.name),
                                subtitle = stringResource(R.string.health_meds_subtitle),
                                leadingIcon = Icons.Outlined.Medication,
                                iconTint = MaterialTheme.colorScheme.tertiary,
                                showChevron = true,
                                onClick = { onOpenMeds(selectedBird.id) }
                            )
                        }
                    }

                    item(key = "health_hub_prep_checklist") {
                        AppCard(
                            onClick = { prepExpanded = !prepExpanded },
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            modifier = Modifier.testTag("vet_prep_checklist_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.FactCheck,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(Spacing.xl)
                                        .clearAndSetSemantics {}
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.health_prep_title),
                                        style = AppTextStyles.heading,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.health_prep_subtitle),
                                        style = AppTextStyles.caption,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (prepExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = stringResource(
                                        if (prepExpanded) R.string.health_prep_collapse_cd else R.string.health_prep_expand_cd
                                    ),
                                    modifier = Modifier.size(Spacing.xl)
                                )
                            }

                            AnimatedVisibility(visible = prepExpanded) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                                    modifier = Modifier.padding(top = Spacing.md)
                                ) {
                                    val prepItems = listOf(
                                        stringResource(R.string.health_prep_step_1),
                                        stringResource(R.string.health_prep_step_2),
                                        stringResource(R.string.health_prep_step_3),
                                        stringResource(R.string.health_prep_step_4),
                                        stringResource(R.string.health_prep_step_5)
                                    )
                                    prepItems.forEach { step ->
                                        Text(
                                            text = step,
                                            style = AppTextStyles.body,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (selectedBird != null) {
                                        Spacer(Modifier.height(Spacing.xs))
                                        SecondaryButton(
                                            text = stringResource(R.string.health_prep_report_btn),
                                            icon = Icons.Outlined.PictureAsPdf,
                                            onClick = { onOpenReports(selectedBird.id) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "health_hub_sources") {
                        ListRow(
                            title = stringResource(R.string.health_sources_title),
                            subtitle = stringResource(R.string.health_sources_subtitle),
                            leadingIcon = Icons.AutoMirrored.Outlined.MenuBook,
                            iconTint = MaterialTheme.colorScheme.primary,
                            showChevron = true,
                            onClick = onOpenScientificSources
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HealthHubScreenLightPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.LIGHT) {
        HealthHubScreen(
            selectedBird = Bird("b1", stringResource(R.string.health_preview_bird_name), "cockatiel", Gender.MALE),
            pendingVetOrdersCount = 2,
            onOpenIllness = {},
            onOpenFirstAid = {},
            onOpenVetVisits = {},
            onOpenVetOrders = {},
            onOpenMeds = {},
            onOpenReports = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HealthHubScreenDarkPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.DARK) {
        HealthHubScreen(
            selectedBird = Bird("b1", stringResource(R.string.health_preview_bird_name), "cockatiel", Gender.MALE),
            pendingVetOrdersCount = 2,
            onOpenIllness = {},
            onOpenFirstAid = {},
            onOpenVetVisits = {},
            onOpenVetOrders = {},
            onOpenMeds = {},
            onOpenReports = {}
        )
    }
}
