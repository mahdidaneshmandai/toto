package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.model.Bird
import com.example.data.model.Gender
import com.example.data.staticdata.SpeciesData
import com.example.domain.service.ReminderService
import com.example.domain.service.WeightService
import com.example.ui.components.*
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.ImageUtils
import com.example.util.JalaliUtils
import com.example.util.PersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// صفحه لیست پرنده‌ها همراه با محدودیت نسخه رایگان (حداکثر ۱ پرنده)
@Composable
fun BirdsListScreen(
    state: ParrotUiState,
    onBirdClick: (String) -> Unit,
    onAddBirdClick: () -> Unit,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPremiumDialog by remember { mutableStateOf(false) }
    var todayISO by remember { mutableStateOf(JalaliUtils.todayISO()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        todayISO = JalaliUtils.todayISO()
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (state.birds.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    title = "فهرست پرنده‌ها خالی است",
                    subtitle = "پروفایل طوطی خود را بسازید تا وزن، تغذیه و یادآورها را ثبت کنید.",
                    actionLabel = "افزودن پرنده",
                    onAction = onAddBirdClick
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.birds, key = { it.id }) { bird ->
                    val species = SpeciesData.findById(bird.speciesId)
                    val birdWeights = remember(state.weights, bird.id) { state.weights.filter { it.birdId == bird.id } }
                    val stats = remember(birdWeights) { WeightService.computeStats(birdWeights) }
                    val nextRem = remember(todayISO, state.reminders, state.completions, state.medications, bird.id) {
                        ReminderService.getOccurrencesForDate(
                            todayISO,
                            state.reminders.filter { it.birdId == null || it.birdId == bird.id },
                            state.completions,
                            state.medications.filter { it.birdId == bird.id }
                        ).firstOrNull { it.state != com.example.domain.service.OccurrenceState.DONE }
                    }

                    Card(
                        onClick = { onBirdClick(bird.id) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth().testTag("bird_card_${bird.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            BirdAvatar(bird = bird, size = 60.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bird.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${species?.nameFa ?: "نامشخص"} · ${bird.gender.labelFa}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "سن: ${JalaliUtils.ageText(bird.birthday)}  |  آخرین وزن: " +
                                        (stats.latestGrams?.let { "${PersianDigits.toFa(it, 1)} گرم" } ?: "—"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (nextRem != null) {
                                    Text(
                                        text = "یادآور بعدی: ${nextRem.title} (${PersianDigits.toFa(nextRem.time)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "مشاهده جزئیات",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (state.birds.size >= state.limits.maxBirds) {
                    showPremiumDialog = true
                } else {
                    onAddBirdClick()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_bird_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "افزودن پرنده جدید")
        }
    }

    if (showPremiumDialog) {
        AlertDialog(
            onDismissRequest = { showPremiumDialog = false },
            title = { Text("محدودیت نسخه رایگان") },
            text = {
                Text("در نسخه رایگان امکان ثبت حداکثر ۱ پرنده وجود دارد. با ارتقا به نسخه ویژه می‌توانید نامحدود پرنده اضافه کنید.")
            },
            confirmButton = {
                Button(onClick = {
                    showPremiumDialog = false
                    onUpgradeClick()
                }) {
                    Text("مشاهده نسخه ویژه")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPremiumDialog = false }) {
                    Text("بستن")
                }
            }
        )
    }
}

// صفحه ایجاد یا ویرایش پروفایل پرنده با انتخابگر عکس بدون مجوز (Photo Picker) و تاریخ شمسی
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirdEditScreen(
    existingBird: Bird?,
    onSave: (Bird) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    isSaving: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(existingBird) { mutableStateOf(existingBird?.name ?: "") }
    var speciesId by remember(existingBird) { mutableStateOf(existingBird?.speciesId ?: SpeciesData.all.first().id) }
    var gender by remember(existingBird) { mutableStateOf(existingBird?.gender ?: Gender.UNKNOWN) }
    var birthday by remember(existingBird) { mutableStateOf(existingBird?.birthday) }
    var adoptionDate by remember(existingBird) { mutableStateOf(existingBird?.adoptionDate) }
    var photo by remember(existingBird) { mutableStateOf(existingBird?.photo) }
    var cageNote by remember(existingBird) { mutableStateOf(existingBird?.cageNote ?: "") }
    var notes by remember(existingBird) { mutableStateOf(existingBird?.notes ?: "") }
    var speciesMenuOpen by remember { mutableStateOf(false) }
    var isCompressingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }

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
                        photoError = "امکان پردازش تصویر انتخاب‌شده وجود ندارد."
                    }
                } finally {
                    isCompressingPhoto = false
                }
            }
        }
    }

    val nameError = when {
        name.trim().isEmpty() -> "نام پرنده الزامی است."
        name.trim().length > 30 -> "نام نباید بیشتر از ۳۰ کاراکتر باشد."
        else -> null
    }
    val isValid = nameError == null && speciesId.isNotBlank() && !isSaving && !isCompressingPhoto

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // انتخاب تصویر پروفایل
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BirdAvatar(
                bird = Bird(
                    id = existingBird?.id ?: "",
                    name = name.ifBlank { "ط" },
                    speciesId = speciesId,
                    photo = photo
                ),
                size = 76.dp
            )
            Column {
                OutlinedButton(
                    enabled = !isCompressingPhoto && !isSaving,
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    if (isCompressingPhoto) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("در حال آماده‌سازی...")
                    } else {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("انتخاب عکس از گالری")
                    }
                }
                if (photo != null && !isCompressingPhoto) {
                    TextButton(
                        enabled = !isSaving,
                        onClick = { photo = null; photoError = null }
                    ) {
                        Text("حذف عکس", color = MaterialTheme.colorScheme.error)
                    }
                }
                if (photoError != null) {
                    Text(
                        text = photoError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 32) name = it },
            label = { Text("نام طوطی *") },
            placeholder = { Text("مثلاً کیوی یا فندق") },
            isError = name.isNotEmpty() && nameError != null,
            supportingText = {
                if (nameError != null && name.isNotEmpty()) Text(nameError)
                else Text("${PersianDigits.toFa(name.trim().length)} / ۳۰ کاراکتر")
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("bird_name_input")
        )

        // انتخاب گونه
        ExposedDropdownMenuBox(
            expanded = speciesMenuOpen,
            onExpandedChange = { speciesMenuOpen = !speciesMenuOpen }
        ) {
            val selectedSpecies = SpeciesData.findById(speciesId)
            OutlinedTextField(
                value = selectedSpecies?.nameFa ?: "انتخاب گونه",
                onValueChange = {},
                readOnly = true,
                label = { Text("گونه طوطی *") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = speciesMenuOpen) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = speciesMenuOpen,
                onDismissRequest = { speciesMenuOpen = false }
            ) {
                SpeciesData.all.forEach { sp ->
                    DropdownMenuItem(
                        text = { Text("${sp.nameFa} (${sp.nameEn})") },
                        onClick = {
                            speciesId = sp.id
                            speciesMenuOpen = false
                        }
                    )
                }
            }
        }

        // انتخاب جنسیت
        Text("جنسیت", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Gender.entries.forEach { g ->
                FilterChip(
                    selected = gender == g,
                    onClick = { gender = g },
                    label = { Text(g.labelFa) }
                )
            }
        }

        JalaliDateField(
            label = "تاریخ تولد (شمسی)",
            isoDate = birthday,
            onDateSelected = { birthday = it },
            allowClear = true,
            onClear = { birthday = null }
        )

        JalaliDateField(
            label = "تاریخ ورود به خانه (شمسی)",
            isoDate = adoptionDate,
            onDateSelected = { adoptionDate = it },
            allowClear = true,
            onClear = { adoptionDate = null }
        )

        OutlinedTextField(
            value = cageNote,
            onValueChange = { cageNote = it },
            label = { Text("موقعیت و مشخصات قفس") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("یادداشت‌های تکمیلی") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                enabled = !isSaving,
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Text("انصراف")
            }
            Button(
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
                enabled = isValid,
                modifier = Modifier.weight(1f).height(50.dp).testTag("bird_save_btn")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("ذخیره پروفایل")
                }
            }
        }
    }
}
