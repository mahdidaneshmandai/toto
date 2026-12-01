package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.R
import com.example.data.model.Bird
import com.example.data.staticdata.SpeciesData
import com.example.domain.service.WeightService
import com.example.ui.components.AppCard
import com.example.ui.components.AppTextButton
import com.example.ui.components.BirdAvatar
import com.example.ui.components.ListRow
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.StatTile
import com.example.ui.components.VetDisclaimerBanner
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.Spacing
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

// تب خلاصه پروفایل پرنده با چیدمان مسطح، کاشی‌های آمار و دکمه‌های استاندارد
@Composable
fun BirdSummaryTab(
    bird: Bird,
    state: ParrotUiState,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val species = remember(bird.speciesId) { SpeciesData.findById(bird.speciesId) }
    val weights = remember(state.weights, bird.id) { state.weights.filter { it.birdId == bird.id } }
    val stats = remember(weights) { WeightService.computeStats(weights) }
    val logsCount = remember(state.careLogs, bird.id) { state.careLogs.count { it.birdId == bird.id } }
    val vocabCount = remember(state.vocabulary, bird.id) { state.vocabulary.count { it.birdId == bird.id } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        item(key = "bird_summary_card") {
            AppCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BirdAvatar(bird = bird, size = Spacing.xxl + Spacing.xxl + Spacing.sm)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = bird.name,
                            style = AppTextStyles.title,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = species?.nameFa ?: stringResource(R.string.bird_detail_species_unknown),
                            style = AppTextStyles.body,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.bird_detail_gender_age,
                                bird.gender.labelFa,
                                JalaliUtils.ageText(bird.birthday)
                            ),
                            style = AppTextStyles.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(Spacing.md))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(Spacing.sm))

                BirdInfoLine(
                    label = stringResource(R.string.bird_detail_info_birthday),
                    value = bird.birthday?.let { JalaliUtils.formatJalali(it, "long") }
                        ?: stringResource(R.string.bird_detail_unregistered)
                )
                BirdInfoLine(
                    label = stringResource(R.string.bird_detail_info_adoption),
                    value = bird.adoptionDate?.let { JalaliUtils.formatJalali(it, "long") }
                        ?: stringResource(R.string.bird_detail_unregistered)
                )
                BirdInfoLine(
                    label = stringResource(R.string.bird_detail_info_weight_range),
                    value = species?.weightRange?.let {
                        stringResource(
                            R.string.bird_detail_weight_range_value,
                            PersianDigits.toFa(it.first),
                            PersianDigits.toFa(it.second)
                        )
                    } ?: stringResource(R.string.bird_detail_empty_dash)
                )
                BirdInfoLine(
                    label = stringResource(R.string.bird_detail_info_latest_weight),
                    value = stats.latestGrams?.let {
                        stringResource(R.string.bird_detail_weight_grams_value, PersianDigits.toFa(it, 1))
                    } ?: stringResource(R.string.bird_detail_unregistered)
                )
                if (!bird.cageNote.isNullOrBlank()) {
                    BirdInfoLine(
                        label = stringResource(R.string.bird_detail_info_cage),
                        value = bird.cageNote
                    )
                }
                if (!bird.notes.isNullOrBlank()) {
                    BirdInfoLine(
                        label = stringResource(R.string.bird_detail_info_notes),
                        value = bird.notes
                    )
                }
            }
        }

        item(key = "bird_summary_stats") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatTile(
                    label = stringResource(R.string.bird_detail_stat_care),
                    value = PersianDigits.toFa(logsCount),
                    icon = Icons.Outlined.Pets,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.bird_detail_stat_weights),
                    value = PersianDigits.toFa(weights.size),
                    icon = Icons.Outlined.MonitorWeight,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.bird_detail_stat_vocab),
                    value = PersianDigits.toFa(vocabCount),
                    icon = Icons.Outlined.RecordVoiceOver,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "bird_summary_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SecondaryButton(
                        text = stringResource(R.string.bird_detail_edit_btn),
                        icon = Icons.Outlined.Edit,
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_bird_btn")
                    )
                    PrimaryButton(
                        text = stringResource(R.string.bird_detail_vet_report_btn),
                        icon = Icons.Outlined.PictureAsPdf,
                        onClick = onOpenReport,
                        modifier = Modifier.weight(1f)
                    )
                }
                AppTextButton(
                    text = stringResource(R.string.bird_detail_delete_btn),
                    icon = Icons.Outlined.DeleteForever,
                    color = MaterialTheme.colorScheme.error,
                    onClick = onDelete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Spacing.xxl + Spacing.lg)
                        .testTag("delete_bird_btn")
                )
            }
        }
    }
}

// تب پرونده سلامت پرنده همراه با بنر هشدار دامپزشکی در بالاترین بخش
@Composable
fun BirdHealthTab(
    bird: Bird,
    state: ParrotUiState,
    onOpenVetVisits: () -> Unit,
    onOpenVetOrders: () -> Unit,
    onOpenMedications: () -> Unit,
    onOpenReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visits = remember(state.vetVisits, bird.id) {
        state.vetVisits.filter { it.birdId == bird.id }.sortedByDescending { it.date }
    }
    val pendingOrdersCount = remember(state.vetOrders, bird.id) {
        state.vetOrders.count { it.birdId == bird.id && !it.completed }
    }
    val totalOrdersCount = remember(state.vetOrders, bird.id) {
        state.vetOrders.count { it.birdId == bird.id }
    }
    val medsCount = remember(state.medications, bird.id) {
        state.medications.count { it.birdId == bird.id }
    }

    var todayISO by remember { mutableStateOf(JalaliUtils.todayISO()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        todayISO = JalaliUtils.todayISO()
    }
    val oneYearAgoISO = remember(todayISO) { JalaliUtils.addDaysISO(todayISO, -365) }
    val latestVisit = visits.firstOrNull()
    val checkupDue = latestVisit == null || latestVisit.date < oneYearAgoISO

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        item(key = "bird_health_vet_disclaimer") { VetDisclaimerBanner() }

        item(key = "bird_health_checkup_status") {
            AppCard(
                containerColor = if (checkupDue) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                borderColor = if (checkupDue) MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (checkupDue) Icons.Outlined.EventAvailable else Icons.Outlined.Verified,
                        contentDescription = null,
                        tint = if (checkupDue) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .size(Spacing.xl)
                            .clearAndSetSemantics {}
                    )
                    Text(
                        text = when {
                            latestVisit == null -> stringResource(R.string.bird_detail_checkup_none)
                            checkupDue -> stringResource(
                                R.string.bird_detail_checkup_overdue,
                                JalaliUtils.formatJalali(latestVisit.date, "short")
                            )
                            else -> stringResource(
                                R.string.bird_detail_checkup_recent,
                                JalaliUtils.formatJalali(latestVisit.date, "long")
                            )
                        },
                        style = AppTextStyles.body,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item(key = "bird_health_vet_orders") {
            ListRow(
                title = stringResource(
                    R.string.bird_detail_vet_orders_title,
                    PersianDigits.toFa(pendingOrdersCount),
                    PersianDigits.toFa(totalOrdersCount)
                ),
                subtitle = stringResource(R.string.bird_detail_vet_orders_subtitle),
                leadingIcon = Icons.Outlined.AssignmentTurnedIn,
                showChevron = true,
                onClick = onOpenVetOrders
            )
        }

        item(key = "bird_health_vet_visits") {
            ListRow(
                title = stringResource(
                    R.string.bird_detail_vet_visits_title,
                    PersianDigits.toFa(visits.size)
                ),
                subtitle = stringResource(R.string.bird_detail_vet_visits_subtitle),
                leadingIcon = Icons.Outlined.LocalHospital,
                showChevron = true,
                onClick = onOpenVetVisits
            )
        }

        item(key = "bird_health_medications") {
            ListRow(
                title = stringResource(
                    R.string.bird_detail_meds_title,
                    PersianDigits.toFa(medsCount)
                ),
                subtitle = stringResource(R.string.bird_detail_meds_subtitle),
                leadingIcon = Icons.Outlined.Medication,
                iconTint = MaterialTheme.colorScheme.secondary,
                showChevron = true,
                onClick = onOpenMedications
            )
        }

        item(key = "bird_health_report_btn") {
            PrimaryButton(
                text = stringResource(R.string.bird_detail_export_a4_btn),
                icon = Icons.Outlined.PictureAsPdf,
                onClick = onOpenReport,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun BirdInfoLine(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xs)
    ) {
        Text(
            text = label,
            style = AppTextStyles.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(Spacing.md))
        Text(
            text = value,
            style = AppTextStyles.body,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
