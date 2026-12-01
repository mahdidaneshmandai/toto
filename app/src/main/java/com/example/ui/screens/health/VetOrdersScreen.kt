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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import com.example.R
import com.example.data.model.DarkModePref
import com.example.data.model.VetOrder
import com.example.data.model.VetOrderCategory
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

private enum class VetOrderFilter(val labelResId: Int) {
    PENDING(R.string.health_orders_filter_pending),
    COMPLETED(R.string.health_orders_filter_completed),
    ALL(R.string.health_orders_filter_all)
}

// چک‌لیست دستورات و توصیه‌های دامپزشک با بنر هشدار دامپزشکی در بالا
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VetOrdersScreen(
    birdId: String,
    state: ParrotUiState,
    onSaveOrder: (VetOrder) -> Unit,
    onToggleCompleted: (VetOrder) -> Unit,
    onDeleteOrder: (String) -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    var filter by remember { mutableStateOf(VetOrderFilter.PENDING) }
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<VetOrder?>(null) }

    val birdOrders = remember(state.vetOrders, birdId) {
        state.vetOrders.filter { it.birdId == birdId }
    }
    val filtered = remember(birdOrders, filter) {
        when (filter) {
            VetOrderFilter.PENDING -> birdOrders.filter { !it.completed }
            VetOrderFilter.COMPLETED -> birdOrders.filter { it.completed }
            VetOrderFilter.ALL -> birdOrders
        }
    }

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
                    modifier = Modifier.testTag("add_vet_order_fab")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.health_orders_add_fab_cd),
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
                    item(key = "vet_orders_disclaimer") { VetDisclaimerBanner() }

                    item(key = "vet_orders_filters") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            VetOrderFilter.entries.forEach { f ->
                                FilterChip(
                                    selected = filter == f,
                                    onClick = { filter = f },
                                    label = { Text(stringResource(f.labelResId), style = AppTextStyles.label) },
                                    modifier = Modifier.heightIn(min = Spacing.xxl + Spacing.lg)
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item(key = "vet_orders_empty") {
                            EmptyState(
                                title = stringResource(
                                    if (filter == VetOrderFilter.PENDING) R.string.health_orders_empty_pending_title
                                    else R.string.health_orders_empty_other_title
                                ),
                                message = stringResource(R.string.health_orders_empty_message),
                                icon = Icons.Outlined.AssignmentTurnedIn,
                                actionLabel = stringResource(R.string.health_orders_add_action),
                                onAction = { editing = null; showDialog = true }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { order ->
                            AppCard(
                                containerColor = if (order.completed) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                contentPadding = PaddingValues(Spacing.md),
                                modifier = Modifier.testTag("vet_order_card_${order.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Checkbox(
                                        checked = order.completed,
                                        onCheckedChange = { onToggleCompleted(order) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = order.instruction,
                                            style = AppTextStyles.body,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textDecoration = if (order.completed) TextDecoration.LineThrough
                                            else TextDecoration.None
                                        )
                                        val duePart = order.dueDate?.takeIf { it.isNotBlank() }?.let {
                                            " · " + stringResource(
                                                R.string.health_orders_due,
                                                JalaliUtils.formatJalali(it, "short")
                                            )
                                        } ?: ""
                                        Text(
                                            text = order.category.labelFa + duePart,
                                            style = AppTextStyles.caption,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { editing = order; showDialog = true }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = stringResource(R.string.health_orders_edit_cd),
                                            modifier = Modifier.size(Spacing.xl)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteOrder(order.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = stringResource(R.string.health_orders_delete_cd),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(Spacing.xl)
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
        var instruction by remember(editing) { mutableStateOf(editing?.instruction ?: "") }
        var category by remember(editing) { mutableStateOf(editing?.category ?: VetOrderCategory.GENERAL) }
        var dueDate by remember(editing) { mutableStateOf(editing?.dueDate) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Text(
                    text = stringResource(
                        if (editing == null) R.string.health_orders_add_action
                        else R.string.health_orders_dialog_edit_title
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
                        value = instruction,
                        onValueChange = { instruction = it },
                        label = {
                            Text(
                                text = stringResource(R.string.health_orders_field_instruction),
                                style = AppTextStyles.label
                            )
                        },
                        minLines = 3
                    )
                    Text(
                        text = stringResource(R.string.health_orders_field_category),
                        style = AppTextStyles.label
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        VetOrderCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.labelFa, style = AppTextStyles.label) },
                                modifier = Modifier.heightIn(min = Spacing.xxl + Spacing.lg)
                            )
                        }
                    }
                    JalaliDateField(
                        label = stringResource(R.string.health_orders_field_due_date),
                        isoDate = dueDate,
                        onDateSelected = { dueDate = it },
                        allowClear = true,
                        onClear = { dueDate = null }
                    )
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = stringResource(R.string.health_save),
                    enabled = instruction.trim().isNotEmpty(),
                    onClick = {
                        onSaveOrder(
                            VetOrder(
                                id = editing?.id ?: "",
                                birdId = birdId,
                                visitId = editing?.visitId,
                                instruction = instruction.trim(),
                                category = category,
                                dueDate = dueDate,
                                completed = editing?.completed ?: false,
                                createdAt = editing?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                        showDialog = false
                    },
                    modifier = Modifier.testTag("save_vet_order_btn")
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
private fun VetOrdersLightPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.LIGHT) {
        VetOrdersScreen(
            birdId = "b1",
            state = ParrotUiState(
                vetOrders = listOf(
                    VetOrder(
                        id = "vo1",
                        birdId = "b1",
                        instruction = stringResource(R.string.health_preview_order_text),
                        category = VetOrderCategory.DIET
                    )
                )
            ),
            onSaveOrder = {},
            onToggleCompleted = {},
            onDeleteOrder = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun VetOrdersDarkPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.DARK) {
        VetOrdersScreen(
            birdId = "b1",
            state = ParrotUiState(),
            onSaveOrder = {},
            onToggleCompleted = {},
            onDeleteOrder = {}
        )
    }
}
