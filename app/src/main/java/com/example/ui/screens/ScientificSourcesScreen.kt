package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.ui.components.VetDisclaimerBanner

private data class ScientificSourceItem(
    val id: String,
    val name: String,
    val domain: String,
    val url: String,
    val descriptionFa: String
)

private val scientificSources = listOf(
    ScientificSourceItem(
        id = "aav",
        name = "انجمن دامپزشکان پرندگان (AAV)",
        domain = "aav.org",
        url = "https://www.aav.org",
        descriptionFa = "منبع مرجع دامپزشکی بالینی پرندگان برای تشخیص زودهنگام علائم بیماری، ایمنی دارو و مراقبت‌های اورژانسی."
    ),
    ScientificSourceItem(
        id = "lafeber",
        name = "پایگاه علمی LafeberVet",
        domain = "lafeber.com/vet",
        url = "https://lafeber.com/vet/",
        descriptionFa = "راهنماهای دامپزشکی تخصصی تغذیه طوطی‌سانان، مسمومیت‌های غذایی و خانگی و اصول معاینه پرندگان."
    ),
    ScientificSourceItem(
        id = "wpt",
        name = "بنیاد جهانی طوطی‌ها (World Parrot Trust)",
        domain = "parrots.org",
        url = "https://www.parrots.org",
        descriptionFa = "دانشنامه زیست‌شناسی و نگهداری گونه‌های طوطی، استانداردهای قفس، غنی‌سازی محیطی و رفتارشناسی."
    ),
    ScientificSourceItem(
        id = "cornell",
        name = "آزمایشگاه پرنده‌شناسی کرنل (Cornell Lab of Ornithology)",
        domain = "birds.cornell.edu",
        url = "https://www.birds.cornell.edu",
        descriptionFa = "منابع پژوهشی پرنده‌شناسی، رده‌بندی زیستی و بوم‌شناسی گونه‌های پرندگان."
    ),
    ScientificSourceItem(
        id = "merck",
        name = "راهنمای دامپزشکی مرک (Merck Veterinary Manual)",
        domain = "merckvetmanual.com",
        url = "https://www.merckvetmanual.com/exotic-and-laboratory-animals/pet-birds",
        descriptionFa = "مرجع علمی بیماری‌های متابولیک، مسمومیت‌های فلزات سنگین، تنفسی و مدیریت پرندگان زینتی."
    )
)

// صفحه منابع علمی معتبر مورد استفاده در تدوین راهنماهای آفلاین و مجله روزانه
@Composable
fun ScientificSourcesScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        VetDisclaimerBanner()

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "محتوای آموزشی، فهرست خوراکی‌های مجاز و سمی، و هشدارهای نگهداری طوطی‌یار بر اساس مراجع بین‌المللی دامپزشکی پرندگان گردآوری و بومی‌سازی شده‌اند.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        scientificSources.forEach { source ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().testTag("source_card_${source.id}")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = source.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = source.domain,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = source.descriptionFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, source.url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.padding(top = 4.dp).height(44.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مشاهده منبع اصلی")
                    }
                }
            }
        }
    }
}
