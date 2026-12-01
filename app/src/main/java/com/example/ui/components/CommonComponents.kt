package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.*
import com.example.data.staticdata.SpeciesData
import com.example.ui.theme.AppTextStyles
import com.example.ui.theme.Spacing
import com.example.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// آواتار دایره‌ای پرنده (عکس ذخیره‌شده یا نشان رنگی با حرف اول نام)
@Composable
fun BirdAvatar(
    bird: Bird?,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val photo = bird?.photo
    val bitmap by produceState<ImageBitmap?>(
        initialValue = ImageUtils.getCachedBitmap(photo),
        key1 = photo
    ) {
        value = if (photo.isNullOrBlank()) {
            null
        } else {
            ImageUtils.getCachedBitmap(photo) ?: withContext(Dispatchers.Default) {
                ImageUtils.decodeBase64ToImageBitmap(photo)
            }
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = bird?.name ?: "تصویر طوطی",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape)
        )
    } else {
        val initial = bird?.name?.take(1)?.ifBlank { "ط" } ?: "ط"
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                        )
                    )
                )
        ) {
            Text(
                text = initial,
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// انتخاب‌گر سریع پرنده فعال در نوار بالایی برنامه
@Composable
fun BirdSwitcherChip(
    birds: List<Bird>,
    selectedBird: Bird?,
    onSelectBird: (String) -> Unit,
    onAddBird: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("bird_switcher_chip")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
            ) {
                BirdAvatar(bird = selectedBird, size = 30.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = selectedBird?.name ?: "انتخاب پرنده",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "تغییر پرنده",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            birds.forEach { bird ->
                val spName = SpeciesData.findById(bird.speciesId)?.nameFa ?: "نامشخص"
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BirdAvatar(bird = bird, size = 32.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(bird.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    spName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    trailingIcon = {
                        if (bird.id == selectedBird?.id) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "انتخاب‌شده",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectBird(bird.id)
                    }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("افزودن پرنده جدید", color = MaterialTheme.colorScheme.primary) },
                leadingIcon = {
                    Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                onClick = {
                    expanded = false
                    onAddBird()
                }
            )
        }
    }
}

// دروازه اشتراک ویژه (PremiumGate) برای ویژگی‌های قفل‌شده در نسخه رایگان
@Composable
fun PremiumGate(
    isPremium: Boolean,
    featureTitle: String,
    description: String,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (isPremium) {
        content()
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            )
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "نیازمند نسخه ویژه",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = featureTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onUpgradeClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("premium_gate_upgrade_btn")
                ) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ارتقا به نسخه ویژه")
                }
            }
        }
    }
}

// وضعیت خالی با تصویر دوستانه طوطی و دکمه اقدام اصلی
@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_parrot_hero),
                contentDescription = "تصویر طوطی‌یار",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                Button(onClick = onAction, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Text(actionLabel)
                }
            }
        }
    }
}

// دیالوگ تایید دو مرحله‌ای برای عملیات حساس مثل حذف پرنده یا بازیابی پشتیبان
@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String = "تایید",
    dismissLabel: String = "انصراف",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else ButtonDefaults.buttonColors()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel)
            }
        }
    )
}

// تذکر دلسوزانه و تخصصی دامپزشکی در تمام بخش‌های سلامت و مراقبت
@Composable
fun VetDisclaimerBanner(
    modifier: Modifier = Modifier,
    isEmergency: Boolean = false
) {
    val containerColor = if (isEmergency) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val borderColor = if (isEmergency) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.outline
    }
    val contentColor = if (isEmergency) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val iconTint = if (isEmergency) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    val iconVector = if (isEmergency) Icons.Outlined.Emergency else Icons.Outlined.MedicalInformation
    val iconDescription = stringResource(
        if (isEmergency) R.string.vet_disclaimer_emergency_cd else R.string.vet_disclaimer_info_cd
    )
    val bannerText = stringResource(
        if (isEmergency) R.string.vet_disclaimer_emergency else R.string.vet_disclaimer_standard
    )
    val tag = if (isEmergency) "vet_disclaimer_emergency_banner" else "vet_disclaimer_banner"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = RoundedCornerShape(Spacing.md),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.md)
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = iconDescription,
                tint = iconTint,
                modifier = Modifier.size(Spacing.xl)
            )
            Text(
                text = bannerText,
                style = AppTextStyles.label,
                color = contentColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// دیالوگ تایید یک‌باره هشدار پزشکی برای کاربران قبلی هنگام ارتقا
@Composable
fun ExistingUserDisclaimerDialog(
    onAccept: () -> Unit,
    modifier: Modifier = Modifier
) {
    var accepted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        modifier = modifier.testTag("existing_user_disclaimer_dialog"),
        title = {
            Text(
                text = stringResource(R.string.vet_disclaimer_dialog_title),
                style = AppTextStyles.heading
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Text(
                    text = stringResource(R.string.vet_disclaimer_standard),
                    style = AppTextStyles.body,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { accepted = !accepted }
                ) {
                    Checkbox(
                        checked = accepted,
                        onCheckedChange = { accepted = it },
                        modifier = Modifier.testTag("migration_consent_checkbox")
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = stringResource(R.string.vet_disclaimer_consent_checkbox),
                        style = AppTextStyles.label,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = stringResource(R.string.vet_disclaimer_dialog_confirm),
                enabled = accepted,
                onClick = onAccept,
                modifier = Modifier.testTag("migration_consent_confirm_btn")
            )
        }
    )
}

// کارت هشدار بالینی از دیدگاه دامپزشک دلسوز پرندگان
@Composable
fun VetTriageAlertCard(
    title: String,
    message: String,
    onOpenChecklist: () -> Unit,
    onOpenVetVisits: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.HealthAndSafety,
                    contentDescription = "توصیه فوری دامپزشکی",
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenChecklist,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("ارزیابی علائم")
                }
                if (onOpenVetVisits != null) {
                    OutlinedButton(onClick = onOpenVetVisits) {
                        Text("پرونده و تماس دامپزشک")
                    }
                }
            }
        }
    }
}

// SectionHeader در فایل SectionHeader.kt تعریف شده است.

// آیکون متناظر با هر نوع مراقبت روزانه
fun careTypeIcon(type: CareType): ImageVector = when (type) {
    CareType.FED -> Icons.Default.Restaurant
    CareType.WATER -> Icons.Default.WaterDrop
    CareType.CAGE_CLEANED -> Icons.Default.CleaningServices
    CareType.OUT_OF_CAGE -> Icons.Default.Air
    CareType.BATH -> Icons.Default.Shower
    CareType.MEDICATION -> Icons.Default.Medication
    CareType.NORMAL_DROPPINGS -> Icons.Default.CheckCircle
    CareType.ATE_WELL -> Icons.Default.Verified
    CareType.ACTIVE -> Icons.Default.Bolt
    CareType.LETHARGIC -> Icons.Default.Warning
    CareType.ABNORMAL_DROPPINGS -> Icons.Default.ReportProblem
    CareType.RESPIRATORY_SIGN -> Icons.Default.Air
    CareType.FLUFFED_FEATHERS -> Icons.Default.Sick
    CareType.VOCAL -> Icons.Default.MusicNote
    CareType.PLAYED -> Icons.Default.Toys
}

// آیکون متناظر با نوع یادآور
fun reminderKindIcon(kind: ReminderKind): ImageVector = when (kind) {
    ReminderKind.FEED -> Icons.Default.Restaurant
    ReminderKind.WATER -> Icons.Default.WaterDrop
    ReminderKind.CAGE -> Icons.Default.CleaningServices
    ReminderKind.MEDICATION -> Icons.Default.Medication
    ReminderKind.VET -> Icons.Default.LocalHospital
    ReminderKind.NAILS -> Icons.Default.ContentCut
    ReminderKind.CUSTOM -> Icons.Default.NotificationsActive
}

// نشان وضعیت ایمنی غذا با رنگ + آیکون + متن (هرگز رنگ تنها نیست)
@Composable
fun FoodStatusBadge(status: FoodStatus, modifier: Modifier = Modifier) {
    val (bg, fg, icon) = when (status) {
        FoodStatus.SAFE -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Default.CheckCircle
        )
        FoodStatus.CAUTION -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Default.WarningAmber
        )
        FoodStatus.TOXIC -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Default.Dangerous
        )
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(icon, contentDescription = status.labelFa, tint = fg, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(status.labelFa, style = MaterialTheme.typography.labelMedium, color = fg)
        }
    }
}
