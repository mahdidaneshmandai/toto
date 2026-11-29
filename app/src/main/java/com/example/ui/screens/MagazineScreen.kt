package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ai.MagazineArticle
import com.example.ai.MagazineUiState
import com.example.security.InputSanitizer
import com.example.ui.components.VetDisclaimerBanner
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

private const val MAGAZINE_ARTICLE_NOTE =
    "این مطلب بازنویسی و خلاصه‌ی فارسی است و جایگزین مشورت دامپزشک نیست."

// صفحه مجله علمی آنلاین طوطی‌یار: نمایش مقالات فارسی با ذکر منبع و دسترسی به نسخه آفلاین
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MagazineScreen(
    magazineState: MagazineUiState,
    activeSpeciesName: String?,
    onRefresh: (topicHint: String?, forceRefresh: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val todayISO = remember { JalaliUtils.todayISO() }
    var selectedTopic by remember { mutableStateOf<String?>(null) }
    var openedArticle by remember { mutableStateOf<MagazineArticle?>(null) }

    val topics = listOf(
        null to "شماره امروز",
        "تغذیه علمی و ویتامین‌ها" to "تغذیه علمی",
        "رفتارشناسی و اعتمادسازی" to "رفتارشناسی",
        "سلامت پرها، منقار و پیشگیری" to "سلامت و پیشگیری",
        "غنی‌سازی محیط و بازی" to "غنی‌سازی"
    )

    LaunchedEffect(Unit) {
        if (magazineState is MagazineUiState.Idle) {
            onRefresh(null, false)
        }
    }

    val editionDateISO = when (magazineState) {
        is MagazineUiState.Success -> magazineState.dateISO
        is MagazineUiState.Error -> magazineState.cachedDateISO ?: todayISO
        else -> todayISO
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "مجله علمی آنلاین طوطی‌یار",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = { onRefresh(selectedTopic, true) },
                            enabled = magazineState !is MagazineUiState.Loading,
                            modifier = Modifier.testTag("magazine_refresh_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "به‌روزرسانی مجله")
                        }
                    }
                    Text(
                        text = "خلاصه و بازنویسی علمی فارسی از مراجع بین‌المللی پرندگان (World Parrot Trust، LafeberVet، AAV، Cornell Lab)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "شماره ${JalaliUtils.formatJalali(editionDateISO, "long")}" +
                                (activeSpeciesName?.let { " · ویژه $it" } ?: ""),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (magazineState is MagazineUiState.Success && (magazineState.isStale || magazineState.fromCache)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                            ) {
                                Text(
                                    text = "آخرین شماره‌ی موجود",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                topics.forEach { (hint, label) ->
                    FilterChip(
                        selected = selectedTopic == hint,
                        onClick = {
                            selectedTopic = hint
                            onRefresh(hint, false)
                        },
                        enabled = magazineState !is MagazineUiState.Loading,
                        label = { Text(label) }
                    )
                }
            }
        }

        when (magazineState) {
            is MagazineUiState.Idle, is MagazineUiState.Loading -> {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "در حال دریافت شماره جدید مجله...",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            is MagazineUiState.Empty -> {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.HourglassEmpty,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = magazineState.message,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "به‌زودی مطالب جدید منتشر می‌شود. کمی بعد دوباره بررسی کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(onClick = { onRefresh(selectedTopic, true) }) {
                                Text("بررسی مجدد")
                            }
                        }
                    }
                }
            }

            is MagazineUiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = magazineState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Button(onClick = { onRefresh(selectedTopic, true) }) {
                                Text("تلاش مجدد")
                            }
                        }
                    }
                }
                items(magazineState.cachedArticles, key = { it.id }) { article ->
                    MagazineArticleCard(article = article, onClick = { openedArticle = article })
                }
            }

            is MagazineUiState.Success -> {
                items(magazineState.articles, key = { it.id }) { article ->
                    MagazineArticleCard(article = article, onClick = { openedArticle = article })
                }
            }
        }

        item {
            VetDisclaimerBanner()
        }
    }

    openedArticle?.let { article ->
        ModalBottomSheet(onDismissRequest = { openedArticle = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AssistChip(
                        onClick = {},
                        label = { Text(article.categoryFa) }
                    )
                    Text(
                        text = "مطالعه ${PersianDigits.toFa(article.readMinutes)} دقیقه",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = article.titleFa,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                if (!article.originalTitle.isNullOrBlank()) {
                    Text(
                        text = article.originalTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        val domainSuffix = if (article.sourceDomain.isNotBlank()) " (${article.sourceDomain})" else ""
                        Text(
                            text = "برگرفته از ${article.sourceName}$domainSuffix",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider()

                if (article.summaryFa.isNotBlank()) {
                    Text(
                        text = article.summaryFa,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                article.bodyParagraphs.forEach { para ->
                    Text(
                        text = para,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                if (article.keyTakeawayFa.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "نکته کلیدی کاربردی",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = article.keyTakeawayFa,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = MAGAZINE_ARTICLE_NOTE,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.fillMaxWidth().padding(10.dp)
                    )
                }

                val safeUrl = article.sourceUrl?.takeIf { InputSanitizer.isSafeHttpsUrl(it) }
                if (safeUrl != null) {
                    OutlinedButton(
                        onClick = { InputSanitizer.openSafeExternalUrl(context, safeUrl) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("مشاهده منبع اصلی (${article.sourceName})")
                    }
                }
            }
        }
    }
}

@Composable
private fun MagazineArticleCard(
    article: MagazineArticle,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = article.categoryFa,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${PersianDigits.toFa(article.readMinutes)} دقیقه مطالعه",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = article.titleFa,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (article.summaryFa.isNotBlank()) {
                Text(
                    text = article.summaryFa,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = MAGAZINE_ARTICLE_NOTE,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "برگرفته از ${article.sourceName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "مطالعه کامل ←",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
