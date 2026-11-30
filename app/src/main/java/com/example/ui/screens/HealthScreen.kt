package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.data.model.*
import com.example.data.staticdata.FirstAidData
import com.example.data.staticdata.IllnessSignsData
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.JalaliDateField
import com.example.ui.components.VetDisclaimerBanner
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

// مرکز سلامت: بررسی علائم بیماری، کمک‌های اولیه، ویزیت‌های دامپزشکی، توصیه‌های پزشک و داروها
@Composable
fun HealthHubScreen(
    selectedBird: Bird?,
    pendingVetOrdersCount: Int = 0,
    onOpenIllness: () -> Unit,
    onOpenFirstAid: () -> Unit,
    onOpenVetVisits: (String) -> Unit,
    onOpenVetOrders: (String) -> Unit,
    onOpenMeds: (String) -> Unit,
    onOpenReports: (String) -> Unit,
    onOpenScientificSources: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var prepExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { VetDisclaimerBanner() }

        item {
            HealthCardItem(
                title = "چک‌لیست علائم بیماری",
                subtitle = "نشانه‌های مشاهده‌شده را تیک بزنید تا سطح فوریت مراجعه به دامپزشک بررسی شود",
                icon = Icons.Default.Checklist,
                tint = MaterialTheme.colorScheme.secondary,
                onClick = onOpenIllness
            )
        }
        item {
            HealthCardItem(
                title = "کمک‌های اولیه اورژانسی (${PersianDigits.toFa(FirstAidData.cards.size)} کارت)",
                subtitle = "خونریزی، گیر کردن تخم، مسمومیت، گرمازدگی، ضربه و بخار تفلون",
                icon = Icons.Default.Emergency,
                tint = MaterialTheme.colorScheme.error,
                onClick = onOpenFirstAid
            )
        }
        if (selectedBird != null) {
            item {
                HealthCardItem(
                    title = "توصیه‌ها و دستورات دامپزشک (${selectedBird.name})",
                    subtitle = if (pendingVetOrdersCount > 0)
                        "${PersianDigits.toFa(pendingVetOrdersCount)} توصیه در انتظار اجرا از آخرین معاینه"
                    else
                        "تمام دستورات تغذیه، آزمایش و مراقبت پزشک در یک چک‌لیست",
                    icon = Icons.Default.AssignmentTurnedIn,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { onOpenVetOrders(selectedBird.id) }
                )
            }
            item {
                HealthCardItem(
                    title = "ویزیت‌های دامپزشک (${selectedBird.name})",
                    subtitle = "ثبت کامل گفته‌های پزشک، آزمایش‌ها، تلفن کلینیک و نوبت بعدی",
                    icon = Icons.Default.LocalHospital,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { onOpenVetVisits(selectedBird.id) }
                )
            }
            item {
                HealthCardItem(
                    title = "داروها و مکمل‌ها (${selectedBird.name})",
                    subtitle = "برنامه نوبت‌های صبح، ظهر و شب با یادآوری در صفحه امروز",
                    icon = Icons.Default.Medication,
                    tint = MaterialTheme.colorScheme.tertiary,
                    onClick = { onOpenMeds(selectedBird.id) }
                )
            }
        }

        // کارت بازشونده چک‌لیست آماده شدن برای مطب دامپزشک متخصص پرندگان
        item {
            Card(
                onClick = { prepExpanded = !prepExpanded },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                ),
                modifier = Modifier.fillMaxWidth().testTag("vet_prep_checklist_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "چک‌لیست آماده شدن برای مطب دامپزشک",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "کارهایی که قبل از رفتن به کلینیک به تشخیص دقیق‌تر کمک می‌کند",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (prepExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (prepExpanded) "بستن" else "باز کردن"
                        )
                    }

                    AnimatedVisibility(visible = prepExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                            val prepItems = listOf(
                                "۱. پرنده را در باکس حمل ایمن بگذارید و روی باکس را با حوله نخی بپوشانید تا استرس مسیر کم شود.",
                                "۲. کف باکس حمل کاغذ مومی یا کاغذ ساده سفید پهن کنید (به جای روزنامه) تا دامپزشک مدفوع تازه صبحگاهی را بررسی کند.",
                                "۳. گزارش نمودار وزن و لیست داروهای فعلی را همراه ببرید تا سابقه بالینی دقیق در دسترس پزشک باشد.",
                                "۴. از بسته‌بندی پلت، مخلوط دانه، مکمل‌ها و فضای قفس عکس واضح بگیرید.",
                                "۵. سوالات و مشاهدات دقیق خود (شروع علائم، تغییر صدا، اشتها یا تنفس) را یادداشت کنید و هر توصیه پزشک را همان لحظه در برنامه ثبت نمایید."
                            )
                            prepItems.forEach { step ->
                                Text(step, style = MaterialTheme.typography.bodySmall)
                            }
                            if (selectedBird != null) {
                                Spacer(Modifier.height(4.dp))
                                OutlinedButton(
                                    onClick = { onOpenReports(selectedBird.id) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("تهیه گزارش A4 برای ارائه به دامپزشک")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            HealthCardItem(
                title = "منابع علمی و مراجع دامپزشکی",
                subtitle = "AAV، LafeberVet، بنیاد جهانی طوطی‌ها، کرنل و راهنمای مرک",
                icon = Icons.AutoMirrored.Filled.MenuBook,
                tint = MaterialTheme.colorScheme.primary,
                onClick = onOpenScientificSources
            )
        }
    }
}

@Composable
private fun HealthCardItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Surface(shape = RoundedCornerShape(14.dp), color = tint.copy(alpha = 0.14f), modifier = Modifier.size(48.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = tint) }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

// چک‌لیست تعاملی علائم بیماری با امتیازدهی قاعده‌مند فوریت
@Composable
fun IllnessChecklistScreen(modifier: Modifier = Modifier) {
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    val urgency = remember(selectedIds) { IllnessSignsData.evaluateUrgency(selectedIds) }

    val (boxBg, boxFg) = when (urgency) {
        IllnessUrgency.URGENT -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        IllnessUrgency.MEDIUM -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        IllnessUrgency.LOW -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        IllnessUrgency.NONE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { VetDisclaimerBanner() }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = boxBg,
                modifier = Modifier.fillMaxWidth().testTag("illness_urgency_banner")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(urgency.labelFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = boxFg)
                    Spacer(Modifier.height(4.dp))
                    Text(urgency.adviceFa, style = MaterialTheme.typography.bodyMedium, color = boxFg)
                }
            }
        }

        items(IllnessSignsData.signs, key = { it.id }) { sign ->
            val checked = sign.id in selectedIds
            Card(
                onClick = {
                    selectedIds = if (checked) selectedIds - sign.id else selectedIds + sign.id
                },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surface
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = {
                            selectedIds = if (checked) selectedIds - sign.id else selectedIds + sign.id
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sign.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(sign.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// کارت‌های گام‌به‌گام کمک‌های اولیه اورژانسی
@Composable
fun FirstAidScreen(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { VetDisclaimerBanner() }

        items(FirstAidData.cards, key = { it.id }) { card ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MedicalServices, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(card.titleFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = card.urgencyNote,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    card.steps.forEachIndexed { idx, step ->
                        Text(
                            text = "${PersianDigits.toFa(idx + 1)}. $step",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = "اقدام ممنوع: ${card.doNotDo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

// مدیریت جامع ویزیت‌های دامپزشکی و ثبت تمام گفته‌های پزشک
@Composable
fun VetVisitsScreen(
    birdId: String,
    state: ParrotUiState,
    onSaveVisit: (VetVisit, Boolean, Boolean) -> Unit,
    onDeleteVisit: (String) -> Unit,
    onOpenVetOrders: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val visits = remember(state.vetVisits, birdId) {
        state.vetVisits.filter { it.birdId == birdId }.sortedByDescending { it.date }
    }
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<VetVisit?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { VetDisclaimerBanner() }

            if (onOpenVetOrders != null) {
                item {
                    val pendingCount = state.vetOrders.count { it.birdId == birdId && !it.completed }
                    OutlinedButton(
                        onClick = onOpenVetOrders,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.AssignmentTurnedIn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (pendingCount > 0)
                                "مشاهده چک‌لیست دستورات دامپزشک (${PersianDigits.toFa(pendingCount)} مورد فعال)"
                            else
                                "چک‌لیست دستورات و توصیه‌های دامپزشک"
                        )
                    }
                }
            }

            if (visits.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "ویزیتی ثبت نشده است",
                        subtitle = "معاینه‌های دوره‌ای، نام دامپزشک، آزمایش‌ها و هر توصیه‌ای که پزشک گفته را اینجا ثبت کنید تا همیشه یادتان بماند.",
                        actionLabel = "ثبت ویزیت جدید",
                        onAction = { editing = null; showDialog = true }
                    )
                }
            } else {
                items(visits, key = { it.id }) { visit ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(visit.reason, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { editing = visit; showDialog = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "ویرایش ویزیت")
                                }
                                IconButton(onClick = { onDeleteVisit(visit.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف ویزیت", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Text("تاریخ مراجعه: ${JalaliUtils.formatJalali(visit.date, "long")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            if (!visit.vetName.isNullOrBlank()) Text("دامپزشک متخصص: ${visit.vetName}", style = MaterialTheme.typography.bodySmall)
                            if (!visit.clinic.isNullOrBlank()) Text("کلینیک: ${visit.clinic}", style = MaterialTheme.typography.bodySmall)
                            if (visit.weightAtVisitGrams != null) {
                                Text("وزن ثبت‌شده در مطب: ${PersianDigits.toFa(visit.weightAtVisitGrams, 1)} گرم", style = MaterialTheme.typography.bodySmall)
                            }
                            if (!visit.testsPerformed.isNullOrBlank()) Text("آزمایش‌های انجام‌شده: ${visit.testsPerformed}", style = MaterialTheme.typography.bodySmall)
                            if (!visit.diagnosis.isNullOrBlank()) Text("تشخیص: ${visit.diagnosis}", style = MaterialTheme.typography.bodySmall)
                            if (!visit.treatment.isNullOrBlank()) Text("درمان و نسخه: ${visit.treatment}", style = MaterialTheme.typography.bodySmall)
                            if (!visit.vetOrders.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                ) {
                                    Text(
                                        text = "توصیه‌ها و دستورات پزشک:\n${visit.vetOrders}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.fillMaxWidth().padding(10.dp)
                                    )
                                }
                            }
                            if (!visit.nextVisitDate.isNullOrBlank()) {
                                Text(
                                    text = "نوبت مراجعه بعدی: ${JalaliUtils.formatJalali(visit.nextVisitDate, "long")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            if (visit.cost != null) {
                                Text("هزینه: ${PersianDigits.formatFaNumber(visit.cost)} تومان", style = MaterialTheme.typography.bodySmall)
                            }
                            if (!visit.clinicPhone.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val cleanPhone = visit.clinicPhone.filter { it.isDigit() || it == '+' }
                                        if (cleanPhone.isNotBlank()) {
                                            runCatching {
                                                val dialIntent = Intent(Intent.ACTION_DIAL, "tel:$cleanPhone".toUri())
                                                context.startActivity(dialIntent)
                                            }
                                        }
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تماس با کلینیک (${PersianDigits.toFa(visit.clinicPhone)})")
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editing = null; showDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("add_vet_visit_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "افزودن ویزیت")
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
private fun VetVisitDialog(
    birdId: String,
    existing: VetVisit?,
    onDismiss: () -> Unit,
    onSave: (VetVisit, Boolean, Boolean) -> Unit
) {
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
        title = { Text(if (existing == null) "ثبت کامل ویزیت دامپزشک" else "ویرایش پرونده ویزیت") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                JalaliDateField(label = "تاریخ ویزیت", isoDate = date, onDateSelected = { date = it })
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("علت مراجعه *") }, singleLine = true)
                OutlinedTextField(value = vetName, onValueChange = { vetName = it }, label = { Text("نام دامپزشک متخصص") }, singleLine = true)
                OutlinedTextField(value = clinic, onValueChange = { clinic = it }, label = { Text("نام کلینیک") }, singleLine = true)
                OutlinedTextField(
                    value = clinicPhone,
                    onValueChange = { clinicPhone = PersianDigits.toEn(it) },
                    label = { Text("تلفن کلینیک") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { raw ->
                        weightText = PersianDigits.toEn(raw).filter { ch -> ch in '0'..'9' || ch == '.' }
                    },
                    label = { Text("وزن در مطب (گرم)") },
                    isError = weightInvalid,
                    supportingText = if (weightInvalid) { { Text("عدد معتبر بین ۱ تا ۳۰۰۰ گرم وارد کنید.") } } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = testsPerformed,
                    onValueChange = { testsPerformed = it },
                    label = { Text("آزمایش‌های انجام‌شده (مثلاً آزمایش مدفوع/خون)") }
                )
                OutlinedTextField(value = diagnosis, onValueChange = { diagnosis = it }, label = { Text("تشخیص پزشک") })
                OutlinedTextField(value = treatment, onValueChange = { treatment = it }, label = { Text("درمان و نسخه") })
                OutlinedTextField(
                    value = vetOrders,
                    onValueChange = { vetOrders = it },
                    label = { Text("توصیه‌ها و دستورات دقیق دامپزشک (هر خط یک دستور)") },
                    minLines = 3
                )
                JalaliDateField(
                    label = "تاریخ مراجعه بعدی (اختیاری)",
                    isoDate = nextVisitDate,
                    onDateSelected = { nextVisitDate = it },
                    allowClear = true,
                    onClear = { nextVisitDate = null }
                )
                if (nextVisitDate != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = autoCreateReminder, onCheckedChange = { autoCreateReminder = it })
                        Text("ساخت خودکار یادآور برای نوبت مراجعه بعدی", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (vetOrders.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = createChecklistLines, onCheckedChange = { createChecklistLines = it })
                        Text("تبدیل خطوط توصیه‌ها به چک‌لیست دستورات", style = MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedTextField(
                    value = costText,
                    onValueChange = { raw ->
                        costText = PersianDigits.toEn(raw).filter { ch -> ch in '0'..'9' }.take(12)
                    },
                    label = { Text("هزینه (تومان)") },
                    isError = costInvalid,
                    supportingText = if (costInvalid) { { Text("مبلغ معتبر وارد کنید.") } } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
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
                enabled = reason.trim().isNotEmpty() && !weightInvalid && !costInvalid,
                modifier = Modifier.testTag("save_vet_visit_btn")
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

// چک‌لیست دستورات و توصیه‌های دامپزشک (تغذیه، آزمایش، قفس و مراقبت پس از ویزیت)
private enum class VetOrderFilter(val labelFa: String) {
    PENDING("در جریان"),
    COMPLETED("انجام‌شده"),
    ALL("همه")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VetOrdersScreen(
    birdId: String,
    state: ParrotUiState,
    onSaveOrder: (VetOrder) -> Unit,
    onToggleCompleted: (VetOrder) -> Unit,
    onDeleteOrder: (String) -> Unit,
    modifier: Modifier = Modifier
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

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { VetDisclaimerBanner() }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VetOrderFilter.entries.forEach { f ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text(f.labelFa) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = if (filter == VetOrderFilter.PENDING) "تمام دستورات انجام شده یا موردی ثبت نشده" else "موردی در این بخش نیست",
                        subtitle = "هر توصیه‌ای که دامپزشک درباره تغییر رژیم غذایی، گرم نگه داشتن قفس یا پیگیری آزمایش می‌دهد اینجا ثبت کنید تا فراموش نشود.",
                        actionLabel = "افزودن توصیه دامپزشک",
                        onAction = { editing = null; showDialog = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { order ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (order.completed) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("vet_order_card_${order.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                        ) {
                            Checkbox(
                                checked = order.completed,
                                onCheckedChange = { onToggleCompleted(order) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = order.instruction,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (order.completed) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = order.category.labelFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (!order.dueDate.isNullOrBlank()) {
                                        Text(
                                            text = "موعد: ${JalaliUtils.formatJalali(order.dueDate, "short")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { editing = order; showDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش توصیه")
                            }
                            IconButton(onClick = { onDeleteOrder(order.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "حذف توصیه", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editing = null; showDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("add_vet_order_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "افزودن توصیه دامپزشک")
        }
    }

    if (showDialog) {
        var instruction by remember(editing) { mutableStateOf(editing?.instruction ?: "") }
        var category by remember(editing) { mutableStateOf(editing?.category ?: VetOrderCategory.GENERAL) }
        var dueDate by remember(editing) { mutableStateOf(editing?.dueDate) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "افزودن توصیه دامپزشک" else "ویرایش توصیه") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = instruction,
                        onValueChange = { instruction = it },
                        label = { Text("متن دستور یا توصیه پزشک *") },
                        minLines = 3
                    )
                    Text("دسته‌بندی", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VetOrderCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.labelFa) }
                            )
                        }
                    }
                    JalaliDateField(
                        label = "تاریخ انجام یا پیگیری (اختیاری)",
                        isoDate = dueDate,
                        onDateSelected = { dueDate = it },
                        allowClear = true,
                        onClear = { dueDate = null }
                    )
                }
            },
            confirmButton = {
                Button(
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
                    enabled = instruction.trim().isNotEmpty(),
                    modifier = Modifier.testTag("save_vet_order_btn")
                ) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("انصراف") } }
        )
    }
}

// مدیریت داروها و مکمل‌های پرنده (نوبت‌های صبح/ظهر/شب در لیست امروز هم نمایش داده می‌شوند)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicationsScreen(
    birdId: String,
    state: ParrotUiState,
    onSaveMed: (Medication) -> Unit,
    onDeleteMed: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val meds = remember(state.medications, birdId) {
        state.medications.filter { it.birdId == birdId }
    }
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Medication?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { VetDisclaimerBanner() }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "دوره درمان و داروی تجویزی دامپزشک را حتی پس از بهبود ظاهر پرنده کامل کنید و دوز را بدون مشورت پزشک تغییر ندهید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            if (meds.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "دارو یا مکملی ثبت نشده است",
                        subtitle = "داروهای تجویز شده را با نوبت صبح، ظهر و شب اضافه کنید تا در لیست امروز ظاهر شوند.",
                        actionLabel = "افزودن دارو",
                        onAction = { editing = null; showDialog = true }
                    )
                }
            } else {
                items(meds, key = { it.id }) { med ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(med.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { editing = med; showDialog = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "ویرایش دارو")
                                }
                                IconButton(onClick = { onDeleteMed(med.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف دارو", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (!med.dose.isNullOrBlank()) Text("مقدار/دوز: ${med.dose}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "نوبت‌ها: ${med.times.joinToString("، ") { it.labelFa }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val endLabel = med.endDate?.let { JalaliUtils.formatJalali(it, "short") } ?: "ادامه‌دار"
                            Text(
                                text = "از ${JalaliUtils.formatJalali(med.startDate, "short")} تا $endLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!med.notes.isNullOrBlank()) {
                                Text(
                                    text = "توضیح پزشک: ${med.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editing = null; showDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "افزودن دارو")
        }
    }

    if (showDialog) {
        var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
        var dose by remember(editing) { mutableStateOf(editing?.dose ?: "") }
        var notes by remember(editing) { mutableStateOf(editing?.notes ?: "") }
        var slots by remember(editing) { mutableStateOf(editing?.times?.toSet() ?: setOf(MedTimeSlot.MORNING)) }
        var startDate by remember(editing) { mutableStateOf(editing?.startDate ?: JalaliUtils.todayISO()) }
        var endDate by remember(editing) { mutableStateOf(editing?.endDate) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "افزودن دارو / مکمل" else "ویرایش دارو") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام دارو *") }, singleLine = true)
                    OutlinedTextField(value = dose, onValueChange = { dose = it }, label = { Text("دوز مصرفی") }, singleLine = true)
                    Text("نوبت‌های مصرف", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MedTimeSlot.entries.forEach { slot ->
                            FilterChip(
                                selected = slot in slots,
                                onClick = {
                                    slots = if (slot in slots && slots.size > 1) slots - slot else slots + slot
                                },
                                label = { Text(slot.labelFa) }
                            )
                        }
                    }
                    JalaliDateField(label = "تاریخ شروع", isoDate = startDate, onDateSelected = { startDate = it })
                    JalaliDateField(
                        label = "تاریخ پایان (اختیاری)",
                        isoDate = endDate,
                        onDateSelected = { endDate = it },
                        allowClear = true,
                        onClear = { endDate = null }
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("توضیح و دستور دقیق پزشک") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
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
                    },
                    enabled = name.trim().isNotEmpty()
                ) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("انصراف") } }
        )
    }
}
