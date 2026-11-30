package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.model.*
import com.example.data.staticdata.SpeciesData
import com.example.domain.service.WeightService
import com.example.ui.components.*
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

// صفحه جزئیات پرنده با ۶ تب: خلاصه | وزن | ثبت روزانه | سلامت | آموزش | تولیدمثل
@Composable
fun BirdDetailScreen(
    birdId: String,
    initialTab: Int,
    state: ParrotUiState,
    streakDays: Int,
    onDeleteBird: (String) -> Unit,
    onSaveWeight: (WeightEntry, String?) -> Unit,
    onDeleteWeight: (String) -> Unit,
    onToggleCare: (String, String, CareType) -> Unit,
    onSaveCareDetails: (String, String, CareType, String?, String?) -> Unit,
    onSaveSession: (TrainingSession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onSaveVocab: (VocabularyItem) -> Unit,
    onDeleteVocab: (String) -> Unit,
    onSaveBreedingEvent: (BreedingEvent) -> Unit,
    onDeleteBreedingEvent: (String) -> Unit,
    onEditBird: (String) -> Unit,
    onBirdDeleted: () -> Unit,
    onNavigateToVetVisits: (String) -> Unit,
    onNavigateToVetOrders: (String) -> Unit,
    onNavigateToMedications: (String) -> Unit,
    onNavigateToIllness: () -> Unit,
    onNavigateToTraining: (String) -> Unit,
    onNavigateToBreeding: (String) -> Unit,
    onNavigateToReport: (String) -> Unit,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bird = state.birds.firstOrNull { it.id == birdId }
    var selectedTab by remember(birdId, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 5)) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (bird == null) {
        Box(modifier = modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                title = "پرنده یافت نشد",
                subtitle = "ممکن است این پروفایل حذف شده باشد."
            )
        }
        return
    }

    val tabs = listOf("خلاصه", "وزن", "ثبت روزانه", "سلامت", "آموزش", "تولیدمثل")

    Column(modifier = modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTab) {
            0 -> BirdSummaryTab(
                bird = bird,
                state = state,
                onEdit = { onEditBird(bird.id) },
                onDelete = { showDeleteConfirm = true },
                onOpenReport = { onNavigateToReport(bird.id) }
            )
            1 -> WeightTabContent(
                bird = bird,
                state = state,
                onSaveWeight = onSaveWeight,
                onDeleteWeight = onDeleteWeight,
                onUpgradeClick = onUpgradeClick
            )
            2 -> CareLogTabContent(
                bird = bird,
                state = state,
                streakDays = streakDays,
                onToggleCare = onToggleCare,
                onSaveDetails = onSaveCareDetails,
                onOpenIllness = onNavigateToIllness,
                onOpenVetVisits = { onNavigateToVetVisits(bird.id) }
            )
            3 -> BirdHealthTab(
                bird = bird,
                state = state,
                onOpenVetVisits = { onNavigateToVetVisits(bird.id) },
                onOpenVetOrders = { onNavigateToVetOrders(bird.id) },
                onOpenMedications = { onNavigateToMedications(bird.id) },
                onOpenReport = { onNavigateToReport(bird.id) }
            )
            4 -> TrainingScreen(
                bird = bird,
                state = state,
                onSaveSession = onSaveSession,
                onDeleteSession = onDeleteSession,
                onSaveVocab = onSaveVocab,
                onDeleteVocab = onDeleteVocab
            )
            5 -> BreedingScreen(
                bird = bird,
                state = state,
                onSaveEvent = onSaveBreedingEvent,
                onDeleteEvent = onDeleteBreedingEvent,
                onUpgradeClick = onUpgradeClick
            )
        }
    }

    if (showDeleteConfirm) {
        ConfirmActionDialog(
            title = "حذف کامل پروفایل ${bird.name}",
            message = "با حذف این پرنده، تمام وزن‌ها، ثبت‌های روزانه، یادآورها، داروها، ویزیت‌ها و سوابق آموزشی او برای همیشه حذف می‌شوند. آیا مطمئن هستید؟",
            confirmLabel = "حذف کامل",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDeleteBird(bird.id)
                onBirdDeleted()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun BirdSummaryTab(
    bird: Bird,
    state: ParrotUiState,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenReport: () -> Unit
) {
    val species = SpeciesData.findById(bird.speciesId)
    val weights = state.weights.filter { it.birdId == bird.id }
    val stats = WeightService.computeStats(weights)
    val logsCount = state.careLogs.count { it.birdId == bird.id }
    val vocabCount = state.vocabulary.count { it.birdId == bird.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BirdAvatar(bird = bird, size = 72.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bird.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = species?.nameFa ?: "گونه نامشخص",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "جنسیت: ${bird.gender.labelFa} · سن: ${JalaliUtils.ageText(bird.birthday)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(10.dp))

                    InfoLine("تاریخ تولد", bird.birthday?.let { JalaliUtils.formatJalali(it, "long") } ?: "ثبت نشده")
                    InfoLine("تاریخ ورود به خانه", bird.adoptionDate?.let { JalaliUtils.formatJalali(it, "long") } ?: "ثبت نشده")
                    InfoLine("بازه وزن سالم گونه", species?.weightRange?.let { "${PersianDigits.toFa(it.first)} تا ${PersianDigits.toFa(it.second)} گرم" } ?: "—")
                    InfoLine("آخرین وزن", stats.latestGrams?.let { "${PersianDigits.toFa(it, 1)} گرم" } ?: "ثبت نشده")
                    if (!bird.cageNote.isNullOrBlank()) InfoLine("قفس و جایگاه", bird.cageNote)
                    if (!bird.notes.isNullOrBlank()) InfoLine("یادداشت", bird.notes)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatBox("ثبت مراقبت", PersianDigits.toFa(logsCount), Modifier.weight(1f))
                StatBox("وزن‌های ثبتی", PersianDigits.toFa(weights.size), Modifier.weight(1f))
                StatBox("کلمات", PersianDigits.toFa(vocabCount), Modifier.weight(1f))
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("edit_bird_btn")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ویرایش")
                }
                Button(
                    onClick = onOpenReport,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("گزارش دامپزشک")
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onDelete,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_bird_btn")
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("حذف پروفایل پرنده")
            }
        }
    }
}

@Composable
private fun BirdHealthTab(
    bird: Bird,
    state: ParrotUiState,
    onOpenVetVisits: () -> Unit,
    onOpenVetOrders: () -> Unit,
    onOpenMedications: () -> Unit,
    onOpenReport: () -> Unit
) {
    val visits = state.vetVisits.filter { it.birdId == bird.id }.sortedByDescending { it.date }
    val pendingOrdersCount = state.vetOrders.count { it.birdId == bird.id && !it.completed }
    val totalOrdersCount = state.vetOrders.count { it.birdId == bird.id }
    val meds = state.medications.filter { it.birdId == bird.id }
    var todayISO by remember { mutableStateOf(JalaliUtils.todayISO()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        todayISO = JalaliUtils.todayISO()
    }
    val oneYearAgoISO = remember(todayISO) { JalaliUtils.addDaysISO(todayISO, -365) }
    val latestVisit = visits.firstOrNull()
    val checkupDue = latestVisit == null || latestVisit.date < oneYearAgoISO

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { VetDisclaimerBanner() }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (checkupDue) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(
                        imageVector = if (checkupDue) Icons.Default.EventAvailable else Icons.Default.Verified,
                        contentDescription = null,
                        tint = if (checkupDue) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (latestVisit == null) {
                            "وضعیت چکاپ سالانه: هنوز معاینه‌ای ثبت نشده است. ویزیت دوره‌ای دامپزشک پرندگان کمک می‌کند مشکلات پنهان زود تشخیص داده شوند."
                        } else if (checkupDue) {
                            "بیش از یک سال از آخرین معاینه (${JalaliUtils.formatJalali(latestVisit.date, "short")}) گذشته است؛ زمان چکاپ سالانه فرا رسیده است."
                        } else {
                            "آخرین ویزیت دامپزشک: ${JalaliUtils.formatJalali(latestVisit.date, "long")}"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Card(
                onClick = onOpenVetOrders,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Icon(Icons.Default.AssignmentTurnedIn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "توصیه‌ها و دستورات دامپزشک (${PersianDigits.toFa(pendingOrdersCount)} فعال از ${PersianDigits.toFa(totalOrdersCount)})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text("پیگیری دقیق گفته‌ها، تغذیه درمانی و آزمایش‌های تجویزی پزشک", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        item {
            Card(
                onClick = onOpenVetVisits,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Icon(Icons.Default.LocalHospital, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ویزیت‌های دامپزشکی (${PersianDigits.toFa(visits.size)})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("ثبت و پیگیری مراجعات، نام پزشک، آزمایش‌ها، تلفن و هزینه‌ها", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        item {
            Card(
                onClick = onOpenMedications,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Icon(Icons.Default.Medication, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("داروها و مکمل‌ها (${PersianDigits.toFa(meds.size)})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("نوبت‌های صبح، ظهر و شب با نمایش در لیست امروز", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        item {
            Button(
                onClick = onOpenReport,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("خروجی گزارش A4 برای دامپزشک")
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StatBox(title: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
