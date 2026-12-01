package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import com.example.R
import com.example.data.model.DarkModePref
import com.example.data.model.IllnessUrgency
import com.example.data.staticdata.FirstAidData
import com.example.data.staticdata.IllnessSignsData
import com.example.ui.components.AppCard
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorState
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.ScreenScaffold
import com.example.ui.components.VetDisclaimerBanner
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.ParrotYarTheme
import com.example.ui.theme.Spacing
import com.example.util.PersianDigits

// چک‌لیست تعاملی علائم بیماری با امتیازدهی قاعده‌مند فوریت و بنر هشدار دامپزشکی
@Composable
fun IllnessChecklistScreen(
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    val urgency = remember(selectedIds) { IllnessSignsData.evaluateUrgency(selectedIds) }

    val (boxBg, boxBorder, boxFg) = when (urgency) {
        IllnessUrgency.URGENT -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error,
            MaterialTheme.colorScheme.onErrorContainer
        )
        IllnessUrgency.MEDIUM -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        IllnessUrgency.LOW -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        IllnessUrgency.NONE -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.outline,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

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

            IllnessSignsData.signs.isEmpty() -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(Spacing.lg)
                ) {
                    EmptyState(
                        title = stringResource(R.string.health_illness_empty_title),
                        message = stringResource(R.string.health_illness_empty_message),
                        icon = Icons.Outlined.Checklist
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    item(key = "illness_vet_disclaimer") { VetDisclaimerBanner() }

                    item(key = "illness_urgency_banner") {
                        AppCard(
                            containerColor = boxBg,
                            borderColor = boxBorder.copy(alpha = 0.45f),
                            modifier = Modifier.testTag("illness_urgency_banner")
                        ) {
                            Text(
                                text = urgency.labelFa,
                                style = AppTextStyles.heading,
                                color = boxFg
                            )
                            Text(
                                text = urgency.adviceFa,
                                style = AppTextStyles.body,
                                color = boxFg,
                                modifier = Modifier.padding(top = Spacing.xs)
                            )
                        }
                    }

                    items(IllnessSignsData.signs, key = { it.id }) { sign ->
                        val checked = sign.id in selectedIds
                        AppCard(
                            onClick = {
                                selectedIds = if (checked) selectedIds - sign.id else selectedIds + sign.id
                            },
                            containerColor = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surface,
                            borderColor = if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outline,
                            contentPadding = PaddingValues(Spacing.md)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedIds = if (checked) selectedIds - sign.id else selectedIds + sign.id
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sign.titleFa,
                                        style = AppTextStyles.heading,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = sign.description,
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

// کارت‌های گام‌به‌گام کمک‌های اولیه اورژانسی با بنر قرمز اورژانسی در بالاترین بخش
@Composable
fun FirstAidScreen(
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    ScreenScaffold(modifier = modifier) { innerPadding ->
        when {
            isLoading -> {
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

            FirstAidData.cards.isEmpty() -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(Spacing.lg)
                ) {
                    EmptyState(
                        title = stringResource(R.string.health_first_aid_empty_title),
                        message = stringResource(R.string.health_first_aid_empty_message),
                        icon = Icons.Outlined.MedicalServices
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
                    item(key = "first_aid_emergency_banner") {
                        VetDisclaimerBanner(isEmergency = true)
                    }

                    items(FirstAidData.cards, key = { it.id }) { card ->
                        AppCard {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MedicalServices,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier
                                            .size(Spacing.xl)
                                            .clearAndSetSemantics {}
                                    )
                                    Text(
                                        text = card.titleFa,
                                        style = AppTextStyles.heading,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                AppCard(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                                    contentPadding = PaddingValues(Spacing.md)
                                ) {
                                    Text(
                                        text = card.urgencyNote,
                                        style = AppTextStyles.label,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }

                                card.steps.forEachIndexed { idx, step ->
                                    Text(
                                        text = stringResource(
                                            R.string.health_first_aid_step_item,
                                            PersianDigits.toFa(idx + 1),
                                            step
                                        ),
                                        style = AppTextStyles.body,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                AppCard(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                                    contentPadding = PaddingValues(Spacing.md)
                                ) {
                                    Text(
                                        text = stringResource(R.string.health_first_aid_forbidden, card.doNotDo),
                                        style = AppTextStyles.label,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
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

@Preview(showBackground = true)
@Composable
private fun HealthGuidesLightPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.LIGHT) {
        FirstAidScreen()
    }
}

@Preview(showBackground = true)
@Composable
private fun HealthGuidesDarkPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.DARK) {
        IllnessChecklistScreen()
    }
}
