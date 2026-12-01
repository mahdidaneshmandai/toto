package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.R
import com.example.data.model.VetVisit
import com.example.ui.components.AppTextButton
import com.example.ui.components.JalaliDateField
import com.example.ui.components.PrimaryButton
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.Spacing
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

@Composable
internal fun VetVisitDialog(
    birdId: String,
    existing: VetVisit?,
    onDismiss: () -> Unit,
    onSave: (VetVisit, Boolean, Boolean) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var date by remember(existing) { mutableStateOf(existing?.date ?: JalaliUtils.todayISO()) }
    var reason by remember(existing) { mutableStateOf(existing?.reason ?: "") }
    var vetName by remember(existing) { mutableStateOf(existing?.vetName ?: "") }
    var clinic by remember(existing) { mutableStateOf(existing?.clinic ?: "") }
    var clinicPhone by remember(existing) { mutableStateOf(existing?.clinicPhone ?: "") }
    var weightText by remember(existing) { mutableStateOf(existing?.weightAtVisitGrams?.toString() ?: "") }
    var testsPerformed by remember(existing) { mutableStateOf(existing?.testsPerformed ?: "") }
    var diagnosis by remember(existing) { mutableStateOf(existing?.diagnosis ?: "") }
    var treatment by remember(existing) { mutableStateOf(existing?.treatment ?: "") }
    var vetOrders by remember(existing) { mutableStateOf(existing?.vetOrders ?: "") }
    var nextVisitDate by remember(existing) { mutableStateOf(existing?.nextVisitDate) }
    var costText by remember(existing) { mutableStateOf(existing?.cost?.toString() ?: "") }
    var autoCreateReminder by remember(existing) { mutableStateOf(true) }
    var createChecklistLines by remember(existing) { mutableStateOf(true) }

    val parsedWeight = weightText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
    val weightInvalid = weightText.isNotBlank() && (parsedWeight == null || parsedWeight !in 1.0..3000.0)
    val parsedCost = costText.trim().takeIf { it.isNotEmpty() }?.toLongOrNull()
    val costInvalid = costText.isNotBlank() && (parsedCost == null || parsedCost < 0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (existing == null) R.string.health_visit_dialog_add_title
                    else R.string.health_visit_dialog_edit_title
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
                JalaliDateField(
                    label = stringResource(R.string.health_visit_field_date),
                    isoDate = date,
                    onDateSelected = { date = it }
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(stringResource(R.string.health_visit_field_reason), style = AppTextStyles.label) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                OutlinedTextField(
                    value = vetName,
                    onValueChange = { vetName = it },
                    label = { Text(stringResource(R.string.health_visit_field_vet_name), style = AppTextStyles.label) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                OutlinedTextField(
                    value = clinic,
                    onValueChange = { clinic = it },
                    label = { Text(stringResource(R.string.health_visit_field_clinic), style = AppTextStyles.label) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                OutlinedTextField(
                    value = clinicPhone,
                    onValueChange = { clinicPhone = PersianDigits.toEn(it) },
                    label = { Text(stringResource(R.string.health_visit_field_phone), style = AppTextStyles.label) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    singleLine = true
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { raw ->
                        weightText = PersianDigits.toEn(raw).filter { ch -> ch in '0'..'9' || ch == '.' }
                    },
                    label = { Text(stringResource(R.string.health_visit_field_weight), style = AppTextStyles.label) },
                    isError = weightInvalid,
                    supportingText = if (weightInvalid) {
                        { Text(stringResource(R.string.health_visit_weight_error), style = AppTextStyles.caption) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    singleLine = true
                )
                OutlinedTextField(
                    value = testsPerformed,
                    onValueChange = { testsPerformed = it },
                    label = { Text(stringResource(R.string.health_visit_field_tests), style = AppTextStyles.label) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                OutlinedTextField(
                    value = diagnosis,
                    onValueChange = { diagnosis = it },
                    label = { Text(stringResource(R.string.health_visit_field_diagnosis), style = AppTextStyles.label) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                OutlinedTextField(
                    value = treatment,
                    onValueChange = { treatment = it },
                    label = { Text(stringResource(R.string.health_visit_field_treatment), style = AppTextStyles.label) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                OutlinedTextField(
                    value = vetOrders,
                    onValueChange = { vetOrders = it },
                    label = { Text(stringResource(R.string.health_visit_field_orders), style = AppTextStyles.label) },
                    minLines = 3
                )
                JalaliDateField(
                    label = stringResource(R.string.health_visit_field_next_date),
                    isoDate = nextVisitDate,
                    onDateSelected = { nextVisitDate = it },
                    allowClear = true,
                    onClear = { nextVisitDate = null }
                )
                if (nextVisitDate != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.heightIn(min = Spacing.xxl + Spacing.lg)
                    ) {
                        Checkbox(
                            checked = autoCreateReminder,
                            onCheckedChange = { autoCreateReminder = it },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                        Text(
                            text = stringResource(R.string.health_visit_auto_reminder),
                            style = AppTextStyles.caption,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (vetOrders.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.heightIn(min = Spacing.xxl + Spacing.lg)
                    ) {
                        Checkbox(
                            checked = createChecklistLines,
                            onCheckedChange = { createChecklistLines = it },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                        Text(
                            text = stringResource(R.string.health_visit_create_orders),
                            style = AppTextStyles.caption,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = costText,
                    onValueChange = { raw ->
                        costText = PersianDigits.toEn(raw).filter { ch -> ch in '0'..'9' }.take(12)
                    },
                    label = { Text(stringResource(R.string.health_visit_field_cost), style = AppTextStyles.label) },
                    isError = costInvalid,
                    supportingText = if (costInvalid) {
                        { Text(stringResource(R.string.health_visit_cost_error), style = AppTextStyles.caption) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            PrimaryButton(
                text = stringResource(R.string.health_save),
                enabled = reason.trim().isNotEmpty() && !weightInvalid && !costInvalid,
                onClick = {
                    onSave(
                        VetVisit(
                            id = existing?.id ?: "",
                            birdId = birdId,
                            date = date,
                            clinic = clinic.trim().ifBlank { null },
                            vetName = vetName.trim().ifBlank { null },
                            clinicPhone = clinicPhone.trim().ifBlank { null },
                            weightAtVisitGrams = parsedWeight,
                            reason = reason.trim(),
                            testsPerformed = testsPerformed.trim().ifBlank { null },
                            diagnosis = diagnosis.trim().ifBlank { null },
                            treatment = treatment.trim().ifBlank { null },
                            vetOrders = vetOrders.trim().ifBlank { null },
                            nextVisitDate = nextVisitDate,
                            cost = parsedCost,
                            createdAt = existing?.createdAt ?: System.currentTimeMillis()
                        ),
                        autoCreateReminder && nextVisitDate != null,
                        createChecklistLines && vetOrders.isNotBlank()
                    )
                },
                modifier = Modifier.testTag("save_vet_visit_btn")
            )
        },
        dismissButton = {
            AppTextButton(
                text = stringResource(R.string.health_cancel),
                onClick = onDismiss
            )
        }
    )
}
