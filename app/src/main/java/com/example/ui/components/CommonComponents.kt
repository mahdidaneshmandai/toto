package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.*
import com.example.data.staticdata.SpeciesData
import com.example.util.ImageUtils

// آواتار دایره‌ای پرنده (عکس ذخیره‌شده یا نشان رنگی با حرف اول نام)
@Composable
fun BirdAvatar(
    bird: Bird?,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(bird?.photo) { ImageUtils.decodeBase64ToImageBitmap(bird?.photo) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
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
fun VetDisclaimerBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MedicalInformation,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "طوطی‌یار همراه شماست، اما جایگزین معاینه و تشخیص دامپزشک متخصص پرندگان نیست. هر تغییر مشکوک را با پزشک در میان بگذارید.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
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

@Composable
fun SectionHeader(
    title: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (actionText != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionText)
                Spacer(Modifier.width(2.dp))
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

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
