package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.example.R
import com.example.data.model.Bird
import com.example.data.model.DarkModePref
import com.example.data.model.Gender
import com.example.data.staticdata.SpeciesData
import com.example.ui.components.AppCard
import com.example.ui.components.AppTextButton
import com.example.ui.components.BirdAvatar
import com.example.ui.components.ErrorState
import com.example.ui.components.JalaliDateField
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ScreenScaffold
import com.example.ui.components.SecondaryButton
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.ParrotYarTheme
import com.example.ui.theme.Spacing
import com.example.util.ImageUtils
import com.example.util.PersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// صفحه ایجاد یا ویرایش پروفایل پرنده با مدیریت بازگشت بدون از دست رفتن داده‌ها
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BirdEditScreen(
    existingBird: Bird?,
    onSave: (Bird) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    isSaving: Boolean = false,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var name by remember(existingBird) { mutableStateOf(existingBird?.name ?: "") }
    var speciesId by remember(existingBird) {
        mutableStateOf(existingBird?.speciesId ?: SpeciesData.all.first().id)
    }
    var gender by remember(existingBird) { mutableStateOf(existingBird?.gender ?: Gender.UNKNOWN) }
    var birthday by remember(existingBird) { mutableStateOf(existingBird?.birthday) }
    var adoptionDate by remember(existingBird) { mutableStateOf(existingBird?.adoptionDate) }
    var photo by remember(existingBird) { mutableStateOf(existingBird?.photo) }
    var cageNote by remember(existingBird) { mutableStateOf(existingBird?.cageNote ?: "") }
    var notes by remember(existingBird) { mutableStateOf(existingBird?.notes ?: "") }
    var speciesMenuOpen by remember { mutableStateOf(false) }
    var isCompressingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val hasUnsavedChanges = remember(
        existingBird, name, speciesId, gender, birthday, adoptionDate, photo, cageNote, notes
    ) {
        val baseName = existingBird?.name ?: ""
        val baseSpecies = existingBird?.speciesId ?: SpeciesData.all.first().id
        val baseGender = existingBird?.gender ?: Gender.UNKNOWN
        val baseBirthday = existingBird?.birthday
        val baseAdoption = existingBird?.adoptionDate
        val basePhoto = existingBird?.photo
        val baseCage = existingBird?.cageNote ?: ""
        val baseNotes = existingBird?.notes ?: ""
        name != baseName || speciesId != baseSpecies || gender != baseGender ||
            birthday != baseBirthday || adoptionDate != baseAdoption || photo != basePhoto ||
            cageNote != baseCage || notes != baseNotes
    }

    BackHandler(enabled = hasUnsavedChanges && !isSaving) {
        showDiscardDialog = true
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isCompressingPhoto = true
            photoError = null
            scope.launch {
                try {
                    val compressed = withContext(Dispatchers.IO) {
                        ImageUtils.compressUriToBase64(context, uri, maxSize = 512, quality = 70)
                    }
                    if (compressed != null) {
                        photo = compressed
                    } else {
                        photoError = context.getString(R.string.birds_edit_photo_error)
                    }
                } finally {
                    isCompressingPhoto = false
                }
            }
        }
    }

    val nameError = when {
        name.trim().isEmpty() -> stringResource(R.string.birds_edit_name_required)
        name.trim().length > 30 -> stringResource(R.string.birds_edit_name_too_long)
        else -> null
    }
    val isValid = nameError == null && speciesId.isNotBlank() && !isSaving && !isCompressingPhoto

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
                        message = errorMessage,
                        onRetry = onRetry
                    )
                }
            }

            else -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(Spacing.lg)
                ) {
                    BirdEditPhotoCard(
                        birdId = existingBird?.id ?: "",
                        name = name,
                        speciesId = speciesId,
                        photo = photo,
                        isCompressingPhoto = isCompressingPhoto,
                        isSaving = isSaving,
                        photoError = photoError,
                        onPickPhoto = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemovePhoto = { photo = null; photoError = null }
                    )

                    AppCard {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { if (it.length <= 32) name = it },
                                label = {
                                    Text(
                                        text = stringResource(R.string.birds_edit_name_label),
                                        style = AppTextStyles.label
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.birds_edit_name_placeholder),
                                        style = AppTextStyles.body
                                    )
                                },
                                textStyle = AppTextStyles.body,
                                isError = name.isNotEmpty() && nameError != null,
                                supportingText = {
                                    val supportText = if (nameError != null && name.isNotEmpty()) {
                                        nameError
                                    } else {
                                        stringResource(
                                            R.string.birds_edit_name_counter,
                                            PersianDigits.toFa(name.trim().length)
                                        )
                                    }
                                    Text(text = supportText, style = AppTextStyles.caption)
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bird_name_input")
                            )

                            BirdEditSpeciesDropdown(
                                speciesId = speciesId,
                                expanded = speciesMenuOpen,
                                onExpandedChange = { speciesMenuOpen = it },
                                onSelectSpecies = { speciesId = it }
                            )

                            Text(
                                text = stringResource(R.string.birds_edit_gender_label),
                                style = AppTextStyles.label,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Gender.entries.forEach { g ->
                                    FilterChip(
                                        selected = gender == g,
                                        onClick = { gender = g },
                                        label = { Text(text = g.labelFa, style = AppTextStyles.label) },
                                        modifier = Modifier.heightIn(min = Spacing.xxl + Spacing.lg)
                                    )
                                }
                            }
                        }
                    }

                    AppCard {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            JalaliDateField(
                                label = stringResource(R.string.birds_edit_birthday_label),
                                isoDate = birthday,
                                onDateSelected = { birthday = it },
                                allowClear = true,
                                onClear = { birthday = null }
                            )

                            JalaliDateField(
                                label = stringResource(R.string.birds_edit_adoption_label),
                                isoDate = adoptionDate,
                                onDateSelected = { adoptionDate = it },
                                allowClear = true,
                                onClear = { adoptionDate = null }
                            )

                            OutlinedTextField(
                                value = cageNote,
                                onValueChange = { cageNote = it },
                                textStyle = AppTextStyles.body,
                                label = {
                                    Text(
                                        text = stringResource(R.string.birds_edit_cage_label),
                                        style = AppTextStyles.label
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                textStyle = AppTextStyles.body,
                                label = {
                                    Text(
                                        text = stringResource(R.string.birds_edit_notes_label),
                                        style = AppTextStyles.label
                                    )
                                },
                                minLines = 3,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = { focusManager.clearFocus() }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SecondaryButton(
                            text = stringResource(R.string.birds_edit_cancel),
                            onClick = {
                                if (hasUnsavedChanges && !isSaving) showDiscardDialog = true
                                else onCancel()
                            },
                            enabled = !isSaving,
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = stringResource(R.string.birds_edit_save),
                            loading = isSaving,
                            enabled = isValid,
                            onClick = {
                                onSave(
                                    Bird(
                                        id = existingBird?.id ?: "",
                                        name = name.trim(),
                                        speciesId = speciesId,
                                        gender = gender,
                                        birthday = birthday,
                                        adoptionDate = adoptionDate,
                                        photo = photo,
                                        cageNote = cageNote.trim().ifBlank { null },
                                        notes = notes.trim().ifBlank { null },
                                        createdAt = existingBird?.createdAt ?: System.currentTimeMillis()
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bird_save_btn")
                        )
                    }
                }
            }
        }
    }

    if (showDiscardDialog) {
        BirdEditDiscardDialog(
            onConfirmDiscard = {
                showDiscardDialog = false
                onCancel()
            },
            onDismiss = { showDiscardDialog = false }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BirdEditScreenLightPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.LIGHT) {
        BirdEditScreen(
            existingBird = Bird("b1", stringResource(R.string.birds_preview_bird_1), "cockatiel", Gender.MALE),
            onSave = {},
            onCancel = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun BirdEditScreenDarkPreview() {
    ParrotYarTheme(darkModePref = DarkModePref.DARK) {
        BirdEditScreen(
            existingBird = Bird("b1", stringResource(R.string.birds_preview_bird_1), "cockatiel", Gender.MALE),
            onSave = {},
            onCancel = {}
        )
    }
}
