package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.security.IntegrityReport
import com.example.security.IntegrityStatus
import com.example.security.StoreLicenseVerifier
import com.example.ui.navigation.ParrotYarAppNavigation
import com.example.ui.theme.ParrotYarTheme
import com.example.ui.viewmodel.AppViewModel

// اکتیویتی اصلی برنامه طوطی‌یار با پشتیبانی از Edge-to-Edge، App Check، بررسی اصالت انتشار و بازیابی خطا
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // گام ۱: پیکربندی App Check با Intent ورودی پیش از رندر UI و ویومدل‌ها
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val viewModel: AppViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val integrity by viewModel.integrityReport.collectAsStateWithLifecycle()
            var resetKey by remember { mutableIntStateOf(0) }

            ParrotYarTheme(darkModePref = state.settings.darkMode) {
                key(resetKey) {
                    AppSafeHost(
                        onReset = { resetKey += 1 }
                    ) {
                        if (!integrity.allowed) {
                            StoreIntegrityGateScreen(
                                report = integrity,
                                onRecheck = { viewModel.recheckIntegrity() }
                            )
                        } else {
                            ParrotYarAppNavigation(
                                state = state,
                                viewModel = viewModel
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreIntegrityGateScreen(
    report: IntegrityReport,
    onRecheck: () -> Unit
) {
    val context = LocalContext.current
    val reasonText = when (report.status) {
        IntegrityStatus.UNTRUSTED_INSTALLER ->
            "نسخه طوطی‌یار روی این دستگاه از فروشگاه‌های رسمی (کافه‌بازار یا مایکت) نصب نشده است. برای حمایت از تولید محتوای علمی و دسترسی ایمن، برنامه را فقط از کافه‌بازار یا مایکت دریافت کنید."
        IntegrityStatus.INVALID_SIGNATURE ->
            "امضای دیجیتال این فایل با نسخه اصلی طوطی‌یار مطابقت ندارد و ممکن است دستکاری شده باشد."
        IntegrityStatus.TAMPER_OR_HOOK_DETECTED ->
            "محیط اجرای غیرعادی یا ابزار دستکاری روی دستگاه شناسایی شد. برای حفظ امنیت داده‌های شما، دسترسی به نسخه رسمی محدود شده است."
        IntegrityStatus.VERIFIED -> ""
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("store_integrity_gate")
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "محافظت نسخه رسمی",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "نیاز به دریافت نسخه رسمی طوطی‌یار",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = reasonText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = { StoreLicenseVerifier.openOfficialStore(context, preferMyket = false) },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("دریافت از کافه‌بازار")
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { StoreLicenseVerifier.openOfficialStore(context, preferMyket = true) },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("دریافت از مایکت")
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onRecheck) {
                Text("بررسی مجدد اصالت")
            }
        }
    }
}

@Composable
private fun AppSafeHost(
    onReset: () -> Unit,
    content: @Composable () -> Unit
) {
    // کانتینر اصلی با امکان بازنشانی وضعیت در صورت نیاز
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        content()
    }
}

// صفحه جایگزین دوستانه در صورت خطای غیرمنتظره
@Composable
fun FriendlyErrorFallback(onReset: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize().padding(24.dp)
        ) {
            Text(
                text = "مشکلی در نمایش این بخش پیش آمد",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "داده‌های شما به‌صورت ایمن روی گوشی نگهداری می‌شوند.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onReset) {
                Text("بازنشانی صفحه")
            }
        }
    }
}
