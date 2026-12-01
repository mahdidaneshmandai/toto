package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import com.example.R
import com.example.data.model.DarkModePref
import com.example.data.model.VetVisit
import com.example.ui.components.AppCard
import com.example.ui.components.AppTextButton
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.JalaliDateField
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ScreenScaffold
import com.example.ui.components.SecondaryButton
import com.example.ui.components.VetDisclaimerBanner
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.ParrotYarTheme
import com.example.ui.theme.Spacing
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

// مدیریت جامع ویزیت‌های دامپزشکی و ثبت تمام گفته‌های پزشک
@Composable
fun VetVisitsScreen(
    birdId: String,
    state: ParrotUiState,
    onSaveVisit: (VetVisit, Boolean, Boolean) -> Unit,
    onDeleteVisit: (String) -> Unit,
    onOpenVetOrders: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    val context = LocalContext.current
    val visits = remember(state.vetVisits, birdId) {
        state.vetVisits.filter { it.birdId == birdId }.sortedByDescending { it.date }
    }
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<VetVisit?>(null) }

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
                    ),
                    modifier = Modifier.testTag("add_vet_visit_fab")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.health_visits_add_fab_cd),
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
                    item(key = "vet_visits_disclaimer") { VetDisclaimerBanner() }

                    if (onOpenVetOrders != null) {
                        item(key = "vet_visits_orders_btn") {
                            val pendingCount = state.vetOrders.count { it.birdId == birdId && !it.completed }
                            SecondaryButton(
                                text = if (pendingCount > 0) {
                                    stringResource(
                                        R.string.health_visits_orders_btn_pending,
                                        PersianDigits.toFa(pendingCount)
                                    )
                                } else {
                                    stringResource(R.string.health_visits_orders_btn_default)
                                },
                                icon = Icons.Outlined.AssignmentTurnedIn,
                                onClick = onOpenVetOrders,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (visits.isEmpty()) {
                        item(key = "vet_visits_empty") {
                            EmptyState(
                                title = stringResource(R.string.health_visits_empty_title),
                                message = stringResource(R.string.health_visits_empty_message),
                                icon = Icons.Outlined.LocalHospital,
                                actionLabel = stringResource(R.string.health_visits_add_action),
                                onAction = { editing = null; showDialog = true }
                            )
                        }
                    } else {
                        items(visits, key = { it.id }) { visit ->
                            VetVisitCard(
                                visit = visit,
                                onEdit = { editing = visit; showDialog = true },
                                onDelete = { onDeleteVisit(visit.id) },
                                onCallClinic = { rawPhone ->
                                    val cleanPhone = rawPhone.filter { it.isDigit() || it == '+' }
                                    if (cleanPhone.isNotBlank()) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$cleanPhone".toUri()))
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        VetVisitDialog(
            birdId = birdId,
            existing = editing,
            onDismiss = { showDialog = false },
            onSave = { visit, autoFollowUp, createOrderLines ->
                onSaveVisit(visit, autoFollowUp, createOrderLines)
                showDialog = false
            }
        )
    }
}

@Composable
private fun VetVisitCard(
    visit: VetVisit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCallClinic: (String) -> Unit
) {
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
                    text = visit.reason,
                    style = AppTextStyles.heading,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.health_visits_edit_cd),
                        modifier = Modifier.size(Spacing.xl)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.health_visits_delete_cd),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(Spacing.xl)
                    )
                }
            }

            Text(
                text = stringResource(R.string.health_visits_date, JalaliUtils.formatJalali(visit.date, "long")),
                style = AppTextStyles.label,
                color = MaterialTheme.colorScheme.primary
            )
            if (!visit.vetName.isNullOrBlank()) {
                Text(stringResource(R.string.health_visits_vet_name, visit.vetName), style = AppTextStyles.body)
            }
            if (!visit.clinic.isNullOrBlank()) {
                Text(stringResource(R.string.health_visits_clinic, visit.clinic), style = AppTextStyles.body)
            }
            if (visit.weightAtVisitGrams != null) {
                Text(
                    text = stringResource(R.string.health_visits_weight, PersianDigits.toFa(visit.weightAtVisitGrams, 1)),
                    style = AppTextStyles.body
                )
            }
            if (!visit.testsPerformed.isNullOrBlank()) {
                Text(stringResource(R.string.health_visits_tests, visit.testsPerformed), style = AppTextStyles.body)
            }
            if (!visit.diagnosis.isNullOrBlank()) {
                Text(stringResource(R.string.health_visits_diagnosis, visit.diagnosis), style = AppTextStyles.body)
            }
            if (!visit.treatment.isNullOrBlank()) {
                Text(stringResource(R.string.health_visits_treatment, visit.treatment), style = AppTextStyles.body)
            }
            if (!visit.vetOrders.isNullOrBlank()) {
                AppCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(Spacing.md),
                    modifier = Modifier.padding(top = Spacing.xs)
                ) {
                    Text(
                        text = stringResource(R.string.health_visits_orders_box, visit.vetOrders),
                        style = AppTextStyles.body,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            if (!visit.nextVisitDate.isNullOrBlank()) {
                Text(
                    text = stringResource(
                        R.string.health_visits_next_date,
                        JalaliUtils.formatJalali(visit.nextVisitDate, "long")
                    ),
                    style = AppTextStyles.label,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            if (visit.cost != null) {
                Text(
                    text = stringResource(R.string.health_visits_cost, PersianDigits.formatFaNumber(visit.cost)),
                    style = AppTextStyles.body
                )
            }
            if (!visit.clinicPhone.isNullOrBlank()) {
                SecondaryButton(
                    text = stringResource(R.string.health_visits_call_clinic, PersianDigits.toFa(visit.clinicPhone)),
                    icon = Icons.Outlined.Call,
                    onClick = { onCallClinic(visit.clinicPhone) },
                    modifier = Modifier.padding(top = Spacing.xs)
                )
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
private fun VetVisitsLightPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.LIGHT) {
        VetVisitsScreen(
            birdId = "b1",
            state = ParrotUiState(
                vetVisits = listOf(
                    VetVisit(
                        id = "v1",
                        birdId = "b1",
                        date = "2026-11-29",
                        reason = stringResource(R.string.health_preview_visit_reason)
                    )
                )
            ),
            onSaveVisit = { _, _, _ -> },
            onDeleteVisit = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun VetVisitsDarkPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.DARK) {
        VetVisitsScreen(
            birdId = "b1",
            state = ParrotUiState(),
            onSaveVisit = { _, _, _ -> },
            onDeleteVisit = {}
        )
    }
}
