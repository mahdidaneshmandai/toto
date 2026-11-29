package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.R
import com.example.data.model.Bird
import com.example.data.model.CareType
import com.example.data.model.VetOrder
import com.example.data.model.WeightEntry
import com.example.domain.service.TodayOccurrence
import com.example.domain.service.WeightService
import com.example.ui.components.*
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.Spacing
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

// برگه پایینی «بیشتر»: ثبت سریع مراقبت و وزن، همراه دامپزشک و میانبرهای ایمنی
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeMoreActionsSheet(
    state: ParrotUiState,
    todayISO: String,
    onDismiss: () -> Unit,
    onOpenQuickWeight: () -> Unit,
    onToggleCare: (String, String, CareType) -> Unit,
    onToggleVetOrder: (VetOrder) -> Unit,
    onNavigateToBirdDetail: (String, Int) -> Unit,
    onNavigateToFoods: () -> Unit,
    onNavigateToFirstAid: () -> Unit,
    onNavigateToIllness: () -> Unit,
    onNavigateToVetVisits: (String) -> Unit,
    onNavigateToVetOrders: (String) -> Unit,
    onNavigateToReports: (String) -> Unit
) {
    val bird = state.selectedBird

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm)
        ) {
            SectionHeader(
                title = if (bird != null) stringResource(R.string.home_more_sheet_title, bird.name)
                else stringResource(R.string.home_more_sheet_title_default),
                actionText = stringResource(R.string.home_close),
                onAction = onDismiss
            )

            if (bird != null) {
                val birdWeights = state.weights.filter { it.birdId == bird.id }
                val weightStats = WeightService.computeStats(birdWeights)
                val todayCareTypes = state.careLogs.filter { it.birdId == bird.id && it.date == todayISO }.map { it.type }.toSet()
                val todayWarningTypes = todayCareTypes.filter { it.isWarning }

                if (weightStats.alert != null || todayWarningTypes.isNotEmpty()) {
                    val alertTitle = when {
                        weightStats.alert != null && todayWarningTypes.isNotEmpty() ->
                            stringResource(R.string.home_vet_alert_both, bird.name)
                        weightStats.alert != null ->
                            stringResource(R.string.home_vet_alert_weight, bird.name, weightStats.alert.messageFa)
                        else -> stringResource(R.string.home_vet_alert_signs, bird.name)
                    }
                    val dropPart = weightStats.alert?.let {
                        stringResource(R.string.home_vet_alert_drop_part, PersianDigits.toFa(it.dropPercent, 1))
                    }.orEmpty()
                    val separator = stringResource(R.string.home_list_separator)
                    val signsPart = if (todayWarningTypes.isNotEmpty()) {
                        stringResource(R.string.home_vet_alert_signs_part, todayWarningTypes.joinToString(separator) { it.labelFa })
                    } else ""
                    VetTriageAlertCard(
                        title = alertTitle,
                        message = dropPart + signsPart + stringResource(R.string.home_vet_alert_footer),
                        onOpenChecklist = { onDismiss(); onNavigateToIllness() },
                        onOpenVetVisits = { onDismiss(); onNavigateToVetVisits(bird.id) },
                        modifier = Modifier.testTag("home_vet_triage_alert")
                    )
                }

                // بخش ثبت سریع تغذیه، وزن و مراقبت‌های روزانه
                val fedDone = CareType.FED in todayCareTypes
                val todayWeight = birdWeights.firstOrNull { it.date == todayISO }
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SectionHeader(
                        title = stringResource(R.string.home_quick_care_title, bird.name),
                        actionText = stringResource(R.string.home_all_items),
                        onAction = { onDismiss(); onNavigateToBirdDetail(bird.id, 2) }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.fillMaxWidth()) {
                        PrimaryButton(
                            text = stringResource(if (fedDone) R.string.home_feed_done else R.string.home_feed_log),
                            icon = if (fedDone) Icons.Default.CheckCircle else Icons.Default.Restaurant,
                            onClick = { onToggleCare(bird.id, todayISO, CareType.FED) },
                            modifier = Modifier.weight(1f).testTag("home_quick_feed_btn")
                        )
                        SecondaryButton(
                            text = todayWeight?.let {
                                stringResource(R.string.home_weight_today, PersianDigits.toFa(it.grams, 0))
                            } ?: stringResource(R.string.home_weight_log),
                            icon = Icons.Default.MonitorWeight,
                            onClick = { onDismiss(); onOpenQuickWeight() },
                            modifier = Modifier.weight(1f).testTag("home_quick_weight_btn")
                        )
                    }
                    listOf(CareType.WATER, CareType.CAGE_CLEANED, CareType.OUT_OF_CAGE, CareType.BATH).forEach { cType ->
                        val active = cType in todayCareTypes
                        ListRow(
                            title = cType.labelFa,
                            leadingIcon = careTypeIcon(cType),
                            iconTint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            trailingText = stringResource(if (active) R.string.home_care_done_label else R.string.home_care_pending_label),
                            onClick = { onToggleCare(bird.id, todayISO, cType) },
                            modifier = Modifier.testTag("home_care_${cType.name}")
                        )
                    }
                }

                // بخش همراه دامپزشک و توصیه‌های پزشک
                val birdVisits = state.vetVisits.filter { it.birdId == bird.id }.sortedByDescending { it.date }
                val latestVisit = birdVisits.firstOrNull()
                val nextVisitDate = birdVisits.mapNotNull { it.nextVisitDate }.filter { it >= todayISO }.minOrNull()
                val pendingOrders = state.vetOrders.filter { it.birdId == bird.id && !it.completed }
                val needsAnnualCheckup = latestVisit == null || latestVisit.date < JalaliUtils.addDaysISO(todayISO, -365)

                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SectionHeader(
                        title = stringResource(R.string.home_vet_section_title),
                        actionText = stringResource(R.string.home_vet_orders_action),
                        onAction = { onDismiss(); onNavigateToVetOrders(bird.id) }
                    )
                    AppCard(modifier = Modifier.testTag("home_vet_companion_card")) {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.LocalHospital, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = if (pendingOrders.isNotEmpty()) {
                                        stringResource(R.string.home_vet_pending_orders, PersianDigits.toFa(pendingOrders.size))
                                    } else {
                                        stringResource(R.string.home_vet_medical_file, bird.name)
                                    },
                                    style = AppTextStyles.heading,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (nextVisitDate != null) {
                                Text(
                                    text = stringResource(R.string.home_vet_next_visit, JalaliUtils.formatJalali(nextVisitDate, "short")),
                                    style = AppTextStyles.caption,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (needsAnnualCheckup) {
                                Text(
                                    text = stringResource(R.string.home_vet_annual_checkup_note),
                                    style = AppTextStyles.caption,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            pendingOrders.take(2).forEach { order ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Checkbox(checked = order.completed, onCheckedChange = { onToggleVetOrder(order) })
                                    Text(text = order.instruction, style = AppTextStyles.body, modifier = Modifier.weight(1f))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.fillMaxWidth()) {
                                SecondaryButton(
                                    text = stringResource(R.string.home_vet_record_visit),
                                    onClick = { onDismiss(); onNavigateToVetVisits(bird.id) },
                                    modifier = Modifier.weight(1f)
                                )
                                SecondaryButton(
                                    text = stringResource(R.string.home_vet_pdf_report),
                                    onClick = { onDismiss(); onNavigateToReports(bird.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // بخش میانبرهای فوری ایمنی و اورژانس
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionHeader(title = stringResource(R.string.home_safety_section_title))
                ListRow(
                    title = stringResource(R.string.home_shortcut_foods_title),
                    subtitle = stringResource(R.string.home_shortcut_foods_subtitle),
                    leadingIcon = Icons.Outlined.RestaurantMenu,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    showChevron = true,
                    onClick = { onDismiss(); onNavigateToFoods() },
                    modifier = Modifier.testTag("home_shortcut_foods")
                )
                ListRow(
                    title = stringResource(R.string.home_shortcut_first_aid_title),
                    subtitle = stringResource(R.string.home_shortcut_first_aid_subtitle),
                    leadingIcon = Icons.Outlined.Emergency,
                    iconTint = MaterialTheme.colorScheme.error,
                    showChevron = true,
                    onClick = { onDismiss(); onNavigateToFirstAid() },
                    modifier = Modifier.testTag("home_shortcut_first_aid")
                )
                ListRow(
                    title = stringResource(R.string.home_shortcut_illness_title),
                    subtitle = stringResource(R.string.home_shortcut_illness_subtitle),
                    leadingIcon = Icons.Outlined.MedicalServices,
                    iconTint = MaterialTheme.colorScheme.primary,
                    showChevron = true,
                    onClick = { onDismiss(); onNavigateToIllness() }
                )
            }

            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

// دیالوگ ثبت سریع وزن از خانه
@Composable
fun HomeQuickWeightDialog(
    bird: Bird,
    onDismiss: () -> Unit,
    onSubmit: (WeightEntry) -> Unit
) {
    var gramsText by remember { mutableStateOf("") }
    var dateISO by remember { mutableStateOf(JalaliUtils.todayISO()) }
    var note by remember { mutableStateOf("") }
    val parsed = PersianDigits.toEn(gramsText).trim().toDoubleOrNull()
    val valid = parsed != null && parsed in 1.0..3000.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_weight_dialog_title, bird.name), style = AppTextStyles.heading) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = { Text(stringResource(R.string.home_weight_grams_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = gramsText.isNotEmpty() && !valid,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("home_weight_grams_input")
                )
                JalaliDateField(
                    label = stringResource(R.string.home_weight_date_label),
                    isoDate = dateISO,
                    onDateSelected = { dateISO = it }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.home_weight_note_label)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            PrimaryButton(
                text = stringResource(R.string.home_weight_save),
                enabled = valid,
                onClick = {
                    if (parsed != null) {
                        onSubmit(WeightEntry("", bird.id, parsed, dateISO, note.trim().ifBlank { null }))
                    }
                },
                modifier = Modifier.testTag("home_weight_submit_btn")
            )
        },
        dismissButton = { AppTextButton(text = stringResource(R.string.home_cancel), onClick = onDismiss) }
    )
}

// دیالوگ تکراری بودن ثبت وزن در یک روز
@Composable
fun HomeDuplicateWeightDialog(
    existingSameDay: WeightEntry,
    newEntry: WeightEntry,
    onReplace: () -> Unit,
    onAddNew: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_weight_duplicate_title), style = AppTextStyles.heading) },
        text = {
            Text(
                text = stringResource(
                    R.string.home_weight_duplicate_message,
                    JalaliUtils.formatJalali(newEntry.date, "long"),
                    PersianDigits.toFa(existingSameDay.grams, 1)
                ),
                style = AppTextStyles.body
            )
        },
        confirmButton = { PrimaryButton(text = stringResource(R.string.home_weight_duplicate_replace), onClick = onReplace) },
        dismissButton = { AppTextButton(text = stringResource(R.string.home_weight_duplicate_add_new), onClick = onAddNew) }
    )
}

// دیالوگ اقدام سریع روی یک یادآور انتخاب‌شده از لیست امروز
@Composable
fun HomeOccurrenceActionDialog(
    occ: TodayOccurrence,
    birdName: String?,
    onDone: () -> Unit,
    onSnooze10: () -> Unit,
    onSnooze60: () -> Unit,
    onDismiss: () -> Unit
) {
    val formattedTime = PersianDigits.toFa(occ.time)
    val meta = if (!birdName.isNullOrBlank()) {
        stringResource(R.string.home_reminder_meta_with_bird, formattedTime, birdName, occ.state.labelFa)
    } else {
        stringResource(R.string.home_reminder_meta_no_bird, formattedTime, occ.state.labelFa)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_occurrence_dialog_title), style = AppTextStyles.heading) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(text = occ.title, style = AppTextStyles.body)
                Text(text = meta, style = AppTextStyles.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(Spacing.xs))
                PrimaryButton(text = stringResource(R.string.home_action_done), onClick = onDone, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.fillMaxWidth()) {
                    SecondaryButton(text = stringResource(R.string.home_action_snooze_10), onClick = onSnooze10, modifier = Modifier.weight(1f))
                    SecondaryButton(text = stringResource(R.string.home_action_snooze_60), onClick = onSnooze60, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {},
        dismissButton = { AppTextButton(text = stringResource(R.string.home_cancel), onClick = onDismiss) }
    )
}
