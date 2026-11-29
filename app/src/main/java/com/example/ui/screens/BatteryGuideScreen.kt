package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class BrandBatteryGuide(
    val brandFa: String,
    val steps: List<String>
)

private val brandGuides = listOf(
    BrandBatteryGuide(
        brandFa = "شیائومی، ردمی و پوکو (MIUI / HyperOS)",
        steps = listOf(
            "وارد تنظیمات گوشی ← برنامه‌ها (Apps) ← مدیریت برنامه‌ها (Manage apps) ← طوطی‌یار شوید.",
            "گزینه «شروع خودکار» (Autostart) را روشن کنید.",
            "در بخش «صرفه‌جویی باتری» (Battery saver)، گزینه «بدون محدودیت» (No restrictions) را انتخاب کنید."
        )
    ),
    BrandBatteryGuide(
        brandFa = "سامسونگ (One UI)",
        steps = listOf(
            "وارد تنظیمات گوشی ← برنامه‌ها (Apps) ← طوطی‌یار ← باتری (Battery) شوید و حالت «نامحدود» (Unrestricted) را انتخاب کنید.",
            "در مسیر تنظیمات ← مراقبت از دستگاه (Device care) ← باتری ← محدودیت‌های استفاده در پس‌زمینه، طوطی‌یار را به فهرست «برنامه‌های هرگز نخوابنده» (Never sleeping apps) اضافه کنید."
        )
    ),
    BrandBatteryGuide(
        brandFa = "هواوی و آنر (EMUI / MagicOS)",
        steps = listOf(
            "وارد تنظیمات ← باتری (Battery) ← راه‌اندازی برنامه‌ها (App launch) شوید.",
            "طوطی‌یار را پیدا کرده، حالت «مدیریت خودکار» را خاموش کنید و هر سه گزینه «راه‌اندازی خودکار»، «راه‌اندازی ثانویه» و «اجرا در پس‌زمینه» را روشن بگذارید."
        )
    ),
    BrandBatteryGuide(
        brandFa = "اوپو، ریلمی و وان‌پلاس (ColorOS / Realme UI)",
        steps = listOf(
            "وارد تنظیمات ← مدیریت برنامه (App Management) ← طوطی‌یار ← مصرف باتری شوید.",
            "گزینه‌های «اجازه فعالیت در پس‌زمینه» (Allow background activity) و «شروع خودکار» (Auto-launch) را فعال کنید."
        )
    )
)

// راهنمای فارسی تنظیمات باتری و اجرای پس‌زمینه برای گوشی‌های مختلف جهت جلوگیری از تاخیر اعلان‌ها
@Composable
fun BatteryGuideScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BatteryAlert,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "برخی گوشی‌ها برای صرفه‌جویی در باتری، اعلان‌های زمان‌بندی‌شده را در پس‌زمینه به تعویق می‌اندازند. با انجام ۲ تنظیم زیر برای برند گوشی خود، یادآورهای دارو و غذای طوطی سر ساعت به صدا درمی‌آیند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { openBatteryOptimizationSettings(context) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("open_battery_settings_btn")
            ) {
                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تنظیمات باتری", maxLines = 1)
            }
            OutlinedButton(
                onClick = { openNotificationSettings(context) },
                modifier = Modifier.weight(1f).height(48.dp).testTag("open_notif_settings_btn")
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تنظیمات اعلان", maxLines = 1)
            }
        }

        brandGuides.forEach { guide ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = guide.brandFa,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    guide.steps.forEachIndexed { idx, step ->
                        Text(
                            text = "${com.example.util.PersianDigits.toFa(idx + 1)}. $step",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

private fun openBatteryOptimizationSettings(context: Context) {
    val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val started = runCatching { context.startActivity(batteryIntent) }.isSuccess
    if (!started) openAppDetailsSettings(context)
}

private fun openNotificationSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }
    openAppDetailsSettings(context)
}

private fun openAppDetailsSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
