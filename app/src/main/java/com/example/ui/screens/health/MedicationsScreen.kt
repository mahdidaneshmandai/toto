package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.example.R
import com.example.data.model.DarkModePref
import com.example.data.model.MedTimeSlot
import com.example.data.model.Medication
import com.example.ui.components.AppCard
import com.example.ui.components.AppTextButton
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.JalaliDateField
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ScreenScaffold
import com.example.ui.components.VetDisclaimerBanner
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.ParrotYarTheme
import com.example.ui.theme.Spacing
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils

// مدیریت داروها و مکمل‌های پرنده بدون نمایش یا تجویز دوز عددی پیش‌فرض
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicationsScreen(
    birdId: String,
    state: ParrotUiState,
    onSaveMed: (Medication) -> Unit,
    onDeleteMed: (String) -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    val meds = remember(state.medications, birdId) {
        state.medications.filter { it.birdId == birdId }
    }
    val separator = stringResource(R.string.health_list_separator)
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Medication?>(null) }

    ScreenScaffold(
        modifier = modifier,
        floatingActionButton = {
            if (!state.isLoading && errorMessage == null) {
                FloatingActionButton(
                    onClick = { editing = null; showDialog = true },
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = Spacing.xs / 4,
                        pressedElevation = Spacing.xs / 4,
                        focusedElevation = Spacing.xs / 4,
                        hoveredElevation = Spacing.xs / 4
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.health_meds_add_fab_cd),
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
                    contentPadding = PaddingValues(
                        start = Spacing.lg,
                        end = Spacing.lg,
                        top = Spacing.lg,
                        bottom = Spacing.xxl * 3
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    item(key = "medications_disclaimer") { VetDisclaimerBanner() }

                    item(key = "medications_doctor_warning") {
                        AppCard(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                            contentPadding = PaddingValues(Spacing.md)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .size(Spacing.xl)
                                        .clearAndSetSemantics {}
                                )
                                Text(
                                    text = stringResource(R.string.health_meds_warning_text),
                                    style = AppTextStyles.body,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (meds.isEmpty()) {
                        item(key = "medications_empty") {
                            EmptyState(
                                title = stringResource(R.string.health_meds_empty_title),
                                message = stringResource(R.string.health_meds_empty_message),
                                icon = Icons.Outlined.Medication,
                                actionLabel = stringResource(R.string.health_meds_add_action),
                                onAction = { editing = null; showDialog = true }
                            )
                        }
                    } else {
                        items(meds, key = { it.id }) { med ->
                            AppCard {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = med.name,
                                            style = AppTextStyles.heading,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { editing = med; showDialog = true }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = stringResource(R.string.health_meds_edit_cd),
                                                modifier = Modifier.size(Spacing.xl)
                                            )
                                        }
                                        IconButton(onClick = { onDeleteMed(med.id) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = stringResource(R.string.health_meds_delete_cd),
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(Spacing.xl)
                                            )
                                        }
                                    }
                                    if (!med.dose.isNullOrBlank()) {
                                        Text(
                                            text = stringResource(R.string.health_meds_dose_display, med.dose),
                                            style = AppTextStyles.body
                                        )
                                    }
                                    Text(
                                        text = stringResource(
                                            R.string.health_meds_times_display,
                                            med.times.joinToString(separator) { it.labelFa }
                                        ),
                                        style = AppTextStyles.label,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val endLabel = med.endDate?.let { JalaliUtils.formatJalali(it, "short") }
                                        ?: stringResource(R.string.health_meds_ongoing)
                                    Text(
                                        text = stringResource(
                                            R.string.health_meds_date_range,
                                            JalaliUtils.formatJalali(med.startDate, "short"),
                                            endLabel
                                        ),
                                        style = AppTextStyles.caption,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!med.notes.isNullOrBlank()) {
                                        Text(
                                            text = stringResource(R.string.health_meds_doctor_note, med.notes),
                                            style = AppTextStyles.body,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        val focusManager = LocalFocusManager.current
        var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
        var dose by remember(editing) { mutableStateOf(editing?.dose ?: "") }
        var notes by remember(editing) { mutableStateOf(editing?.notes ?: "") }
        var slots by remember(editing) { mutableStateOf(editing?.times?.toSet() ?: setOf(MedTimeSlot.MORNING)) }
        var startDate by remember(editing) { mutableStateOf(editing?.startDate ?: JalaliUtils.todayISO()) }
        var endDate by remember(editing) { mutableStateOf(editing?.endDate) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Text(
                    text = stringResource(
                        if (editing == null) R.string.health_meds_dialog_add_title
                        else R.string.health_meds_dialog_edit_title
                    ),
                    style = AppTextStyles.heading
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.health_meds_field_name), style = AppTextStyles.label) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )
                    OutlinedTextField(
                        value = dose,
                        onValueChange = { dose = it },
                        label = { Text(stringResource(R.string.medication_dose_label), style = AppTextStyles.label) },
                        placeholder = { Text(stringResource(R.string.medication_dose_vet_only), style = AppTextStyles.body) },
                        supportingText = { Text(stringResource(R.string.medication_dose_vet_only), style = AppTextStyles.caption) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                    )
                    Text(stringResource(R.string.health_meds_field_slots), style = AppTextStyles.label)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        MedTimeSlot.entries.forEach { slot ->
                            FilterChip(
                                selected = slot in slots,
                                onClick = {
                                    slots = if (slot in slots && slots.size > 1) slots - slot else slots + slot
                                },
                                label = { Text(slot.labelFa, style = AppTextStyles.label) },
                                modifier = Modifier.heightIn(min = Spacing.xxl + Spacing.lg)
                            )
                        }
                    }
                    JalaliDateField(
                        label = stringResource(R.string.health_meds_field_start),
                        isoDate = startDate,
                        onDateSelected = { startDate = it }
                    )
                    JalaliDateField(
                        label = stringResource(R.string.health_meds_field_end),
                        isoDate = endDate,
                        onDateSelected = { endDate = it },
                        allowClear = true,
                        onClear = { endDate = null }
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(stringResource(R.string.health_meds_field_notes), style = AppTextStyles.label) },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = stringResource(R.string.health_save),
                    enabled = name.trim().isNotEmpty(),
                    onClick = {
                        onSaveMed(
                            Medication(
                                id = editing?.id ?: "",
                                birdId = birdId,
                                name = name.trim(),
                                dose = dose.trim().ifBlank { null },
                                times = slots.toList(),
                                startDate = startDate,
                                endDate = endDate,
                                notes = notes.trim().ifBlank { null },
                                createdAt = editing?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                        showDialog = false
                    }
                )
            },
            dismissButton = {
                AppTextButton(
                    text = stringResource(R.string.health_cancel),
                    onClick = { showDialog = false }
                )
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MedicationsLightPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.LIGHT) {
        MedicationsScreen(
            birdId = "b1",
            state = ParrotUiState(
                medications = listOf(
                    Medication(
                        id = "m1",
                        birdId = "b1",
                        name = stringResource(R.string.health_preview_med_name),
                        dose = stringResource(R.string.medication_dose_vet_only),
                        times = listOf(MedTimeSlot.MORNING),
                        startDate = "2026-11-29"
                    )
                )
            ),
            onSaveMed = {},
            onDeleteMed = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MedicationsDarkPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.DARK) {
        MedicationsScreen(
            birdId = "b1",
            state = ParrotUiState(),
            onSaveMed = {},
            onDeleteMed = {}
        )
    }
}
