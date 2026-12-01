package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.example.R
import com.example.data.model.Bird
import com.example.ui.components.AppCard
import com.example.ui.components.AppTextButton
import com.example.ui.components.BirdAvatar
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.Spacing

@Composable
internal fun BirdEditPhotoCard(
    birdId: String,
    name: String,
    speciesId: String,
    photo: String?,
    isCompressingPhoto: Boolean,
    isSaving: Boolean,
    photoError: String?,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    AppCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            modifier = Modifier.fillMaxWidth()
        ) {
            BirdAvatar(
                bird = Bird(
                    id = birdId,
                    name = name.ifBlank { stringResource(R.string.birds_edit_default_initial) },
                    speciesId = speciesId,
                    photo = photo
                ),
                size = Spacing.xxl + Spacing.xxl + Spacing.sm
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                modifier = Modifier.weight(1f)
            ) {
                SecondaryButton(
                    text = stringResource(
                        if (isCompressingPhoto) R.string.birds_edit_preparing_photo
                        else R.string.birds_edit_pick_photo
                    ),
                    enabled = !isCompressingPhoto && !isSaving,
                    onClick = onPickPhoto,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isCompressingPhoto) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(Spacing.lg),
                            strokeWidth = Spacing.xs / 2
                        )
                        Text(
                            text = stringResource(R.string.birds_edit_preparing_photo),
                            style = AppTextStyles.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(Spacing.xl)
                                .clearAndSetSemantics {}
                        )
                        if (photo != null) {
                            Spacer(Modifier.width(Spacing.sm))
                            AppTextButton(
                                text = stringResource(R.string.birds_edit_remove_photo),
                                enabled = !isSaving,
                                color = MaterialTheme.colorScheme.error,
                                onClick = onRemovePhoto
                            )
                        }
                    }
                }
                if (photoError != null) {
                    Text(
                        text = photoError,
                        style = AppTextStyles.caption,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
internal fun BirdEditDiscardDialog(
    onConfirmDiscard: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.birds_edit_discard_title),
                style = AppTextStyles.heading
            )
        },
        text = {
            Text(
                text = stringResource(R.string.birds_edit_discard_message),
                style = AppTextStyles.body
            )
        },
        confirmButton = {
            PrimaryButton(
                text = stringResource(R.string.birds_edit_discard_confirm),
                onClick = onConfirmDiscard
            )
        },
        dismissButton = {
            AppTextButton(
                text = stringResource(R.string.birds_edit_discard_stay),
                onClick = onDismiss
            )
        }
    )
}

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
internal fun BirdEditSpeciesDropdown(
    speciesId: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectSpecies: (String) -> Unit
) {
    androidx.compose.material3.ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange
    ) {
        val selectedSpecies = com.example.data.staticdata.SpeciesData.findById(speciesId)
        androidx.compose.material3.OutlinedTextField(
            value = selectedSpecies?.nameFa
                ?: stringResource(R.string.birds_edit_species_select),
            onValueChange = {},
            readOnly = true,
            textStyle = AppTextStyles.body,
            label = {
                Text(
                    text = stringResource(R.string.birds_edit_species_label),
                    style = AppTextStyles.label
                )
            },
            trailingIcon = {
                androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            modifier = Modifier
                .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            com.example.data.staticdata.SpeciesData.all.forEach { sp ->
                androidx.compose.material3.DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(
                                R.string.birds_edit_species_option,
                                sp.nameFa,
                                sp.nameEn
                            ),
                            style = AppTextStyles.body
                        )
                    },
                    onClick = {
                        onSelectSpecies(sp.id)
                        onExpandedChange(false)
                    }
                )
            }
        }
    }
}

