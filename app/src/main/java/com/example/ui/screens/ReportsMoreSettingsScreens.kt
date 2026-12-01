package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.BuildConfig
import com.example.R
import com.example.billing.BillingUiState
import com.example.data.model.Bird
import com.example.data.model.DarkModePref
import com.example.data.staticdata.SpeciesData
import com.example.domain.service.BackupService
import com.example.domain.service.PremiumService
import com.example.domain.service.WeightService
import com.example.notifications.NotificationService
import com.example.security.IntegrityReport
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PremiumGate
import com.example.ui.components.VetDisclaimerBanner
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils
import com.example.util.PersianDigits
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// صفحه گزارش دامپزشکی A4 (چاپ PDF) و پشتیبان‌گیری/بازیابی JSON (ویژه)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    state: ParrotUiState,
    initialBirdId: String?,
    onPrintBirdReport: (Context, Bird) -> Unit,
    onBuildBackupZipBytes: suspend () -> ByteArray,
    onRestoreBackupBytes: (ByteArray) -> Unit,
    onShowMessage: (String) -> Unit,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var chosenBirdId by remember(initialBirdId, state.selectedBird) {
        mutableStateOf(initialBirdId ?: state.selectedBird?.id ?: state.birds.firstOrNull()?.id)
    }
    val bird = state.birds.firstOrNull { it.id == chosenBirdId } ?: state.birds.firstOrNull()

    var pendingRestoreBytes by remember { mutableStateOf<ByteArray?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val zipBytes = withContext(Dispatchers.IO) {
                        onBuildBackupZipBytes().also { bytes ->
                            val out = context.contentResolver.openOutputStream(uri)
                                ?: throw IllegalStateException("Cannot open output stream")
                            out.use {
                                it.write(bytes)
                                it.flush()
                            }
                        }
                    }
                    if (zipBytes.isNotEmpty()) {
                        onShowMessage("فایل پشتیبان ZIP با موفقیت ذخیره شد.")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("ReportsScreen", "Failed exporting backup ZIP", e)
                    onShowMessage("خطا در ذخیره فایل پشتیبان.")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use {
                            BackupService.readBoundedStream(it)
                        }
                    }
                    if (bytes != null && bytes.isNotEmpty()) {
                        pendingRestoreBytes = bytes
                    } else {
                        onShowMessage("فایل انتخاب‌شده خالی است.")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("ReportsScreen", "Failed reading backup file", e)
                    onShowMessage("خطا در خواندن فایل انتخاب‌شده.")
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("گزارش دامپزشکی و پشتیبان‌گیری", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        PremiumGate(
            isPremium = state.limits.canExportPdf && state.limits.canBackup,
            featureTitle = "گزارش PDF دامپزشکی و پشتیبان‌گیری JSON",
            description = "خروجی حرفه‌ای A4 با نمودار وزن، دارو و ویزیت‌ها و همچنین پشتیبان‌گیری کامل اطلاعات در نسخه ویژه فعال است.",
            onUpgradeClick = onUpgradeClick
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (state.birds.isEmpty() || bird == null) {
                    EmptyStateCard(
                        title = "پرنده‌ای برای گزارش وجود ندارد",
                        subtitle = "ابتدا یک پرنده اضافه کنید یا از بخش تنظیمات داده‌ی نمونه را بارگذاری کنید."
                    )
                } else {
                    Text("انتخاب پرنده برای گزارش A4", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.birds.forEach { b ->
                            FilterChip(
                                selected = b.id == bird.id,
                                onClick = { chosenBirdId = b.id },
                                label = { Text(b.name) }
                            )
                        }
                    }

                    val birdWeights = state.weights.filter { it.birdId == bird.id }
                    val stats = WeightService.computeStats(birdWeights)
                    val sp = SpeciesData.findById(bird.speciesId)

                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("پیش‌نمایش گزارش ${bird.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("گونه: ${sp?.nameFa ?: "نامشخص"} · سن: ${JalaliUtils.ageText(bird.birthday)}", style = MaterialTheme.typography.bodySmall)
                            Text("تاریخ صدور: ${JalaliUtils.formatJalali(JalaliUtils.todayISO(), "long")}", style = MaterialTheme.typography.bodySmall)
                            Text("تعداد رکوردهای وزن: ${PersianDigits.toFa(birdWeights.size)} · آخرین وزن: ${stats.latestGrams?.let { "${PersianDigits.toFa(it, 1)} گرم" } ?: "—"}", style = MaterialTheme.typography.bodySmall)
                            val activeOrdersCount = state.vetOrders.count { it.birdId == bird.id && !it.completed }
                            Text("ویزیت‌ها: ${PersianDigits.toFa(state.vetVisits.count { it.birdId == bird.id })} · داروها: ${PersianDigits.toFa(state.medications.count { it.birdId == bird.id })} · دستورات فعال پزشک: ${PersianDigits.toFa(activeOrdersCount)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Button(
                        onClick = { onPrintBirdReport(context, bird) },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("print_pdf_report_btn")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("ساخت گزارش A4 / ذخیره PDF")
                    }
                }

                HorizontalDivider()

                Text("پشتیبان‌گیری آفلاین (ZIP / JSON)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "تمامی پروفایل‌ها، عکس‌ها، وزن‌ها، یادآورها و سوابق پزشکی به‌صورت بسته فشرده ZIP دارای تایید سلامت فایل ذخیره و بازیابی می‌شوند (فایل‌های JSON قدیمی هم پشتیبانی می‌شوند).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val dateStamp = JalaliUtils.todayISO().replace("-", "")
                            exportLauncher.launch("parrotyar-backup-$dateStamp.zip")
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("export_backup_btn")
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("خروجی پشتیبان")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/zip", "application/json", "*/*")) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("import_backup_btn")
                    ) {
                        Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("بازیابی فایل")
                    }
                }
            }
        }

        VetDisclaimerBanner()
    }

    pendingRestoreBytes?.let { bytes ->
        ConfirmActionDialog(
            title = "جایگزینی کل داده‌ها",
            message = "با بازیابی این فایل، تمام اطلاعات فعلی جایگزین کل داده‌های فایل پشتیبان می‌شود. ادامه می‌دهید؟",
            confirmLabel = "بله، بازیابی شود",
            isDestructive = true,
            onConfirm = {
                onRestoreBackupBytes(bytes)
                pendingRestoreBytes = null
            },
            onDismiss = { pendingRestoreBytes = null }
        )
    }
}

// صفحه «بیشتر»: دسترسی به آموزش، تولیدمثل، گزارش‌ها، نسخه ویژه و تنظیمات
@Composable
fun MoreScreen(
    selectedBirdId: String?,
    isPremium: Boolean,
    onOpenTraining: (String) -> Unit,
    onOpenBreeding: (String) -> Unit,
    onOpenReports: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                onClick = onOpenPremium,
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isPremium) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(34.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPremium) "نسخه ویژه فعال است" else "ارتقا به طوطی‌یار ویژه",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isPremium) "تمام امکانات نامحدود باز هستند" else "پرداخت یک‌باره · بدون اشتراک ماهانه",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        if (selectedBirdId != null) {
            item {
                MoreRowItem("آموزش و دایره لغات", "ثبت تمرین، کلمات و ۱۲ مقاله آموزشی", Icons.Default.School) {
                    onOpenTraining(selectedBirdId)
                }
            }
            item {
                MoreRowItem("ثبت رویدادهای تولیدمثل", "تخم‌گذاری، جوجه و آمار دوره", Icons.Default.Egg) {
                    onOpenBreeding(selectedBirdId)
                }
            }
        }

        item {
            MoreRowItem("گزارش دامپزشک (PDF) و پشتیبان", "چاپ A4 فارسی و خروجی JSON", Icons.Default.PictureAsPdf, onClick = onOpenReports)
        }
        item {
            MoreRowItem("تنظیمات و حریم خصوصی", "تم تاریک، اعلان‌ها، داده‌های نمونه و نسخه برنامه", Icons.Default.Settings, onClick = onOpenSettings)
        }
    }
}

@Composable
private fun MoreRowItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

// صفحه ارتقا به نسخه ویژه (پرداخت یک‌باره کافه‌بازار با Poolakey و بازیابی خرید)
@Composable
fun PremiumScreen(
    isPremium: Boolean,
    billingState: BillingUiState,
    onAppear: () -> Unit,
    onPurchaseClick: (ActivityResultRegistry?) -> Unit,
    onRestoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activityRegistry = remember(context) { context.findComponentActivity()?.activityResultRegistry }
    val priceText = billingState.dynamicPriceText ?: PremiumService.PREMIUM_PRICE_TEXT

    LaunchedEffect(Unit) {
        onAppear()
    }

    val benefits = listOf(
        "ثبت نامحدود پروفایل طوطی‌ها",
        "یادآورهای نامحدود و نوبت‌دهی هوشمند",
        "دسترسی کامل به تمامی ۱۲ راهنمای جامع گونه‌ها",
        "باز شدن کامل فهرست ۸۵+ خوراکی مجاز و سمی",
        "نمودار وزن نامحدود (۱ سال و تمام تاریخچه)",
        "تولید گزارش PDF آماده چاپ A4 برای دامپزشک",
        "خروجی و بازیابی کامل فایل پشتیبان",
        "مدیریت سوابق تولیدمثل و تخم‌گذاری"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(22.dp)
            ) {
                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(8.dp))
                Text("طوطی‌یار ویژه", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("یک‌بار پرداخت همیشگی از طریق کافه‌بازار، بدون تمدید ماهانه", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = priceText,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                benefits.forEach { b ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(b, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (!billingState.statusMessageFa.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = billingState.statusMessageFa,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (isPremium) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "نسخه ویژه روی این دستگاه فعال است.",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Button(
                onClick = { onPurchaseClick(activityRegistry) },
                enabled = !billingState.isBusy,
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("purchase_premium_btn")
            ) {
                if (billingState.isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("در حال اتصال به کافه‌بازار...")
                } else {
                    Text("خرید نسخه ویژه ($priceText)")
                }
            }
            OutlinedButton(
                onClick = onRestoreClick,
                enabled = !billingState.isBusy,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restore_purchase_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("بازیابی خرید قبلی از کافه‌بازار")
            }
        }
    }
}

// صفحه تنظیمات: حالت تاریک، اعلان‌ها، داده نمونه، حریم خصوصی و قفل‌گشای مخفی ۷ ضربه روی نسخه
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: ParrotUiState,
    integrity: IntegrityReport,
    onSetDarkMode: (DarkModePref) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    onLoadDemoData: () -> Unit,
    onClearDemoData: () -> Unit,
    onToggleDevPremium: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenBatteryGuide: () -> Unit = {},
    onOpenMedicalSources: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var versionTaps by remember { mutableIntStateOf(0) }
    var hasNotifPerm by remember {
        mutableStateOf(NotificationService.hasNotificationPermission(context))
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasNotifPerm = NotificationService.hasNotificationPermission(context)
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted || NotificationService.hasNotificationPermission(context)
        onSetNotificationsEnabled(granted)
        if (!granted) {
            onShowMessage("دسترسی اعلان توسط سیستم رد شد.")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ظاهر برنامه
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ظاهر و حالت تاریک", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DarkModePref.entries.forEach { mode ->
                        FilterChip(
                            selected = state.settings.darkMode == mode,
                            onClick = { onSetDarkMode(mode) },
                            label = { Text(mode.labelFa) }
                        )
                    }
                }
            }
        }

        // اعلان‌ها
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("اعلان یادآورها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Switch(
                        checked = state.settings.notificationsEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationService.hasNotificationPermission(context)
                            ) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSetNotificationsEnabled(enable)
                            }
                        }
                    )
                }
                Text(
                    text = "برای دریافت منظم اعلان‌ها، بهینه‌سازی باتری گوشی را برای طوطی‌یار غیرفعال بگذارید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                    OutlinedButton(
                        onClick = {
                            NotificationService.openSettingsSafely(
                                context,
                                NotificationService.createNotificationSettingsIntent(context)
                            )
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("settings_open_notif_settings_btn")
                    ) {
                        Icon(Icons.Default.NotificationsOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("باز کردن تنظیمات اعلان سیستم")
                    }
                }
                OutlinedButton(
                    onClick = onOpenBatteryGuide,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("settings_battery_guide_btn")
                ) {
                    Icon(Icons.Default.BatteryAlert, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("راهنمای تنظیمات باتری (شیائومی، سامسونگ، هواوی...)")
                }
            }
        }

        // داده‌های نمونه و پشتیبان
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("مدیریت داده‌ها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onLoadDemoData,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("بارگذاری نمونه")
                    }
                    OutlinedButton(
                        onClick = onClearDemoData,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("حذف داده نمونه")
                    }
                }
                Button(onClick = onOpenReports, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("پشتیبان‌گیری و گزارش PDF")
                }
            }
        }

        // حریم خصوصی، امنیت و درباره برنامه
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("حریم خصوصی و امنیت برنامه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "تمام اطلاعات پرنده‌های شما فقط روی گوشی ذخیره می‌شود، هیچ حساب کاربری ساخته نمی‌شود و اتصال اینترنت تنها هنگام باز کردن مجله روزانه استفاده می‌گردد.",
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Default.VerifiedUser,
                            contentDescription = "وضعیت منبع نصب",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "منبع نصب: ${integrity.installerLabelFa}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { onOpenMedicalSources() }
                        .padding(vertical = 6.dp)
                        .testTag("settings_medical_sources_row")
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_medical_sources_title),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.settings_medical_sources_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.settings_medical_sources_title)
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (BuildConfig.DEBUG) {
                                versionTaps += 1
                                if (versionTaps >= 7) {
                                    versionTaps = 0
                                    onToggleDevPremium()
                                }
                            }
                        }
                        .padding(vertical = 6.dp)
                        .testTag("settings_version_row")
                ) {
                    Text("درباره طوطی‌یار · نسخه ۱٫۰٫۰", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                        text = if (state.settings.isPremium) "نسخه ویژه" else "نسخه رایگان",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
