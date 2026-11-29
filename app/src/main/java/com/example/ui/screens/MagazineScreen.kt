package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Toys
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.MagazineArticle
import com.example.ai.MagazineUiState
import com.example.security.InputSanitizer
import com.example.ui.theme.ParrotYarTheme
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

const val MAGAZINE_CATEGORY_ALL = "همه"

val MAGAZINE_CATEGORIES = listOf(
    MAGAZINE_CATEGORY_ALL,
    "تغذیه علمی",
    "رفتارشناسی",
    "سلامت و پیشگیری",
    "غنی‌سازی محیط"
)

private const val MAGAZINE_SUBTITLE =
    "بازنویسی فارسی مطالب معتبر نگهداری و سلامت طوطی، همراه با لینک منبع اصلی"

private const val MAGAZINE_ARTICLE_NOTE =
    "این مطلب بازنویسی و خلاصه‌ی فارسی است و جایگزین مشورت دامپزشک نیست."

private const val MAGAZINE_MEDICAL_DISCLAIMER =
    "مطالب این مجله صرفاً آموزشی است و جایگزین معاینه و نظر دامپزشک متخصص پرندگان نیست."

fun normalizeMagazineCategory(raw: String): String {
    return raw
        .replace("\u200C", "")
        .replace('ي', 'ی')
        .replace('ى', 'ی')
        .replace('ك', 'ک')
        .replace(Regex("\\s+"), " ")
        .trim()
}

fun filterMagazineArticles(
    articles: List<MagazineArticle>,
    selectedCategory: String
): List<MagazineArticle> {
    val normalizedSelected = normalizeMagazineCategory(selectedCategory)
    if (normalizedSelected.isEmpty() || normalizedSelected == normalizeMagazineCategory(MAGAZINE_CATEGORY_ALL)) {
        return articles
    }
    return articles.filter { article ->
        normalizeMagazineCategory(article.categoryFa) == normalizedSelected
    }
}

fun countMagazineCategoryArticles(
    articles: List<MagazineArticle>,
    category: String
): Int = filterMagazineArticles(articles, category).size

// صفحه مجله علمی آنلاین طوطی‌یار با فیلتر محلی دسته‌بندی و کش آفلاین
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MagazineScreen(
    magazineState: MagazineUiState,
    onRefresh: (forceRefresh: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val todayISO = remember { JalaliUtils.todayISO() }
    var selectedCategory by rememberSaveable { mutableStateOf(MAGAZINE_CATEGORY_ALL) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var openedArticle by remember { mutableStateOf<MagazineArticle?>(null) }

    // نگهداری آخرین داده‌های معتبر برای نمایش پیوسته هنگام pull-to-refresh
    var lastArticles by remember { mutableStateOf<List<MagazineArticle>>(emptyList()) }
    var lastDateISO by remember { mutableStateOf<String?>(null) }
    var lastFromCacheOrStale by remember { mutableStateOf(false) }

    LaunchedEffect(magazineState) {
        when (magazineState) {
            is MagazineUiState.Success -> {
                lastArticles = magazineState.articles
                lastDateISO = magazineState.dateISO
                lastFromCacheOrStale = magazineState.isStale || magazineState.fromCache
            }
            is MagazineUiState.Error -> {
                if (magazineState.cachedArticles.isNotEmpty()) {
                    lastArticles = magazineState.cachedArticles
                    lastDateISO = magazineState.cachedDateISO ?: lastDateISO
                    lastFromCacheOrStale = true
                }
            }
            is MagazineUiState.Empty -> {
                lastArticles = emptyList()
                lastFromCacheOrStale = false
            }
            is MagazineUiState.Idle, is MagazineUiState.Loading -> Unit
        }
    }

    LaunchedEffect(Unit) {
        if (magazineState is MagazineUiState.Idle) {
            onRefresh(false)
        }
    }

    val allArticles: List<MagazineArticle> = when (magazineState) {
        is MagazineUiState.Success -> magazineState.articles
        is MagazineUiState.Error -> magazineState.cachedArticles
        is MagazineUiState.Loading -> lastArticles
        is MagazineUiState.Idle, is MagazineUiState.Empty -> emptyList()
    }

    val editionDateISO: String = when (magazineState) {
        is MagazineUiState.Success -> magazineState.dateISO
        is MagazineUiState.Error -> magazineState.cachedDateISO ?: todayISO
        is MagazineUiState.Loading -> lastDateISO ?: todayISO
        is MagazineUiState.Idle, is MagazineUiState.Empty -> todayISO
    }

    val showLatestAvailableChip = when (magazineState) {
        is MagazineUiState.Success -> magazineState.isStale || magazineState.fromCache
        is MagazineUiState.Error -> magazineState.cachedArticles.isNotEmpty()
        is MagazineUiState.Loading -> lastFromCacheOrStale && lastArticles.isNotEmpty()
        is MagazineUiState.Idle, is MagazineUiState.Empty -> false
    }

    val filteredArticles = remember(allArticles, selectedCategory) {
        filterMagazineArticles(allArticles, selectedCategory)
    }

    val isInitialLoading = (magazineState is MagazineUiState.Idle || magazineState is MagazineUiState.Loading) &&
        allArticles.isEmpty()
    val isPullRefreshing = magazineState is MagazineUiState.Loading && allArticles.isNotEmpty()

    PullToRefreshBox(
        isRefreshing = isPullRefreshing,
        onRefresh = { onRefresh(true) },
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "magazine_header") {
                    MagazineSlimHeader(
                        editionDateISO = editionDateISO,
                        showLatestAvailableChip = showLatestAvailableChip
                    )
                }

                item(key = "magazine_category_selector") {
                    CategorySelectorPill(
                        selectedCategory = selectedCategory,
                        articleCount = countMagazineCategoryArticles(allArticles, selectedCategory),
                        hasArticles = allArticles.isNotEmpty(),
                        onClick = { showCategorySheet = true }
                    )
                }

                if (magazineState is MagazineUiState.Error) {
                    item(key = "magazine_error_banner") {
                        MagazineErrorBanner(
                            message = magazineState.message,
                            onRetry = { onRefresh(true) }
                        )
                    }
                }

                when {
                    isInitialLoading -> {
                        item(key = "magazine_skeleton_featured") {
                            MagazineSkeletonCard(featured = true)
                        }
                        item(key = "magazine_skeleton_compact_1") {
                            MagazineSkeletonCard(featured = false)
                        }
                        item(key = "magazine_skeleton_compact_2") {
                            MagazineSkeletonCard(featured = false)
                        }
                    }

                    magazineState is MagazineUiState.Empty && allArticles.isEmpty() -> {
                        item(key = "magazine_empty_state") {
                            MagazineEmptyCard(
                                message = magazineState.message,
                                onRetry = { onRefresh(true) }
                            )
                        }
                    }

                    allArticles.isNotEmpty() && filteredArticles.isEmpty() -> {
                        item(key = "magazine_category_empty") {
                            MagazineCategoryEmptyCard(
                                onShowAll = { selectedCategory = MAGAZINE_CATEGORY_ALL }
                            )
                        }
                    }

                    else -> {
                        itemsIndexed(
                            items = filteredArticles,
                            key = { _, item -> item.id }
                        ) { index, article ->
                            if (index == 0) {
                                FeaturedMagazineArticleCard(
                                    article = article,
                                    onClick = { openedArticle = article }
                                )
                            } else {
                                CompactMagazineArticleCard(
                                    article = article,
                                    onClick = { openedArticle = article }
                                )
                            }
                        }
                    }
                }

                if (filteredArticles.isNotEmpty()) {
                    item(key = "magazine_medical_disclaimer") {
                        Text(
                            text = MAGAZINE_MEDICAL_DISCLAIMER,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }

    if (showCategorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCategorySheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "انتخاب دسته‌بندی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                MAGAZINE_CATEGORIES.forEach { category ->
                    val isSelected = normalizeMagazineCategory(selectedCategory) == normalizeMagazineCategory(category)
                    val count = countMagazineCategoryArticles(allArticles, category)
                    val rowBackground = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        Color.Transparent
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = rowBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectedCategory = category
                                showCategorySheet = false
                            }
                            .testTag("magazine_category_option_$category")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = category,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Text(
                                    text = PersianDigits.toFa(count),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Box(
                                modifier = Modifier.size(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "انتخاب‌شده",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    openedArticle?.let { article ->
        MagazineArticleDetailSheet(
            article = article,
            onDismiss = { openedArticle = null },
            onOpenSource = { safeUrl ->
                InputSanitizer.openSafeExternalUrl(context, safeUrl)
            },
            onShareArticle = {
                val shareBody = buildString {
                    appendLine(article.titleFa)
                    if (article.summaryFa.isNotBlank()) {
                        appendLine()
                        appendLine(article.summaryFa)
                    }
                    if (article.bodyParagraphs.isNotEmpty()) {
                        appendLine()
                        appendLine(article.bodyParagraphs.joinToString("\n\n"))
                    }
                    if (article.keyTakeawayFa.isNotBlank()) {
                        appendLine()
                        appendLine("نکته‌ی کلیدی: ${article.keyTakeawayFa}")
                    }
                    appendLine()
                    append("برگرفته از ${article.sourceName}")
                    article.sourceUrl?.takeIf { InputSanitizer.isSafeHttpsUrl(it) }?.let { url ->
                        append(" - $url")
                    }
                }
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, article.titleFa)
                    putExtra(Intent.EXTRA_TEXT, shareBody)
                }
                val chooser = Intent.createChooser(sendIntent, "اشتراک‌گذاری مقاله").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(chooser) }
            }
        )
    }
}

@Composable
private fun MagazineSlimHeader(
    editionDateISO: String,
    showLatestAvailableChip: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "شماره ${JalaliUtils.formatJalali(editionDateISO, "long")}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            if (showLatestAvailableChip) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = "آخرین شماره‌ی موجود",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
        Text(
            text = MAGAZINE_SUBTITLE,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CategorySelectorPill(
    selectedCategory: String,
    articleCount: Int,
    hasArticles: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("magazine_category_selector")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = categoryIcon(selectedCategory),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (hasArticles) {
                    "دسته‌بندی: $selectedCategory (${PersianDigits.toFa(articleCount)})"
                } else {
                    "دسته‌بندی: $selectedCategory"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "تغییر دسته‌بندی",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MagazineErrorBanner(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onRetry,
                modifier = Modifier.testTag("magazine_retry_btn")
            ) {
                Text("تلاش مجدد")
            }
        }
    }
}

@Composable
private fun MagazineSkeletonCard(featured: Boolean) {
    val context = LocalContext.current
    val isReducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val pulseAlpha = if (isReducedMotion) {
        0.55f
    } else {
        val transition = rememberInfiniteTransition(label = "magazine_skeleton")
        val animated by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "magazine_skeleton_alpha"
        )
        animated
    }

    val blockColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = pulseAlpha)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(if (featured) 18.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(50))
                    .background(blockColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(if (featured) 22.dp else 18.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(blockColor)
            )
            if (featured) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(22.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(blockColor)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(blockColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(blockColor)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(blockColor)
                )
                Box(
                    modifier = Modifier
                        .width(108.dp)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(blockColor)
                )
            }
        }
    }
}

@Composable
private fun MagazineEmptyCard(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.HourglassEmpty,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = message,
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
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("بررسی مجدد")
            }
        }
    }
}

@Composable
private fun MagazineCategoryEmptyCard(
    onShowAll: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "در این دسته‌بندی مطلبی در شماره‌ی امروز نیست",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            TextButton(onClick = onShowAll) {
                Text("نمایش همه دسته‌ها")
            }
        }
    }
}

@Composable
private fun FeaturedMagazineArticleCard(
    article: MagazineArticle,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("magazine_article_featured_${article.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CategoryPillBadge(category = article.categoryFa)

            Text(
                text = article.titleFa,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (article.summaryFa.isNotBlank()) {
                Text(
                    text = article.summaryFa,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ArticleCardFooter(
                readMinutes = article.readMinutes,
                sourceName = article.sourceName
            )
        }
    }
}

@Composable
private fun CompactMagazineArticleCard(
    article: MagazineArticle,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("magazine_article_compact_${article.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CategoryPillBadge(category = article.categoryFa)

            Text(
                text = article.titleFa,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (article.summaryFa.isNotBlank()) {
                Text(
                    text = article.summaryFa,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ArticleCardFooter(
                readMinutes = article.readMinutes,
                sourceName = article.sourceName
            )
        }
    }
}

@Composable
private fun ArticleCardFooter(
    readMinutes: Int,
    sourceName: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "${PersianDigits.toFa(readMinutes)} دقیقه",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = sourceName,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CategoryPillBadge(category: String) {
    val (bg, fg) = categoryColors(category)
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = category,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun categoryColors(category: String): Pair<Color, Color> {
    return when (normalizeMagazineCategory(category)) {
        normalizeMagazineCategory("تغذیه علمی") ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        normalizeMagazineCategory("رفتارشناسی") ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        normalizeMagazineCategory("سلامت و پیشگیری") ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        normalizeMagazineCategory("غنی‌سازی محیط") ->
            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        else ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
}

private fun categoryIcon(category: String): ImageVector {
    return when (normalizeMagazineCategory(category)) {
        normalizeMagazineCategory("تغذیه علمی") -> Icons.Default.Restaurant
        normalizeMagazineCategory("رفتارشناسی") -> Icons.Default.Psychology
        normalizeMagazineCategory("سلامت و پیشگیری") -> Icons.Default.HealthAndSafety
        normalizeMagazineCategory("غنی‌سازی محیط") -> Icons.Default.Toys
        else -> Icons.Default.AllInclusive
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MagazineArticleDetailSheet(
    article: MagazineArticle,
    onDismiss: () -> Unit,
    onOpenSource: (String) -> Unit,
    onShareArticle: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ۱. نشان دسته‌بندی
            CategoryPillBadge(category = article.categoryFa)

            // ۲. عنوان مقاله
            Text(
                text = article.titleFa,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // ۳. ردیف متادیتای ملایم (مدت مطالعه · منبع · تاریخ)
            Text(
                text = "${PersianDigits.toFa(article.readMinutes)} دقیقه مطالعه · ${article.sourceName} · ${JalaliUtils.formatJalali(article.publishedDateISO, "long")}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // ۴. بلوک خلاصه
            if (article.summaryFa.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = article.summaryFa,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // ۵. پاراگراف‌های بدنه با فاصله ۱۶dp و ارتفاع خط ~۱.۷ برابر
            if (article.bodyParagraphs.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    article.bodyParagraphs.forEach { para ->
                        Text(
                            text = para,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 16.sp,
                                lineHeight = 28.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // ۶. نکته‌ی کلیدی برجسته
            if (article.keyTakeawayFa.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "نکته‌ی کلیدی",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = article.keyTakeawayFa,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            // ۷. یادداشت بازنویسی و تذکر دامپزشکی
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = MAGAZINE_ARTICLE_NOTE,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }

            // ۸. کارت انتساب منبع با دکمه باز کردن لینک اصلی
            val safeUrl = article.sourceUrl?.takeIf { InputSanitizer.isSafeHttpsUrl(it) }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "برگرفته از ${article.sourceName}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (safeUrl != null) {
                        OutlinedButton(
                            onClick = { onOpenSource(safeUrl) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInBrowser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("مطالعه متن اصلی در منبع")
                        }
                    }
                }
            }

            // ۹. دکمه اشتراک‌گذاری متنی
            TextButton(
                onClick = onShareArticle,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("magazine_share_article_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("اشتراک‌گذاری متن مقاله")
            }
        }
    }
}

private fun samplePreviewArticles(count: Int, longTitle: Boolean = false): List<MagazineArticle> {
    val pool = listOf(
        MagazineArticle(
            id = "prev-1",
            titleFa = if (longTitle) {
                "راهنمای جامع تنظیم رژیم غذایی پلت و سبزیجات تازه برای پیشگیری از بیماری کبد چرب در طوطی‌های خانگی با سنین مختلف"
            } else {
                "اصول تغذیه پلت و سبزیجات در طوطی‌های خانگی"
            },
            categoryFa = "تغذیه علمی",
            sourceName = "World Parrot Trust",
            sourceDomain = "parrots.org",
            sourceUrl = "https://www.parrots.org/care/diet",
            originalTitle = "Balanced Diet for Companion Parrots",
            readMinutes = 4,
            summaryFa = "ترکیب متعادل پلت باکیفیت و سبزیجات برگ‌سبز تازه خطر کمبود ویتامین A و کبد چرب را به‌طور چشمگیری کاهش می‌دهد.",
            bodyParagraphs = listOf(
                "بسیاری از طوطی‌ها در صورت دسترسی آزاد به تخمه آفتابگردان، فقط دانه‌های پرچرب را انتخاب می‌کنند.",
                "تغییر تدریجی به پلت استاندارد و سبزیجات تازه باید زیر نظر دامپزشک پرندگان انجام شود."
            ),
            keyTakeawayFa = "دانه‌های روغنی نباید بیشتر از ۱۰ تا ۱۵ درصد جیره روزانه باشند.",
            publishedDateISO = "2026-11-29"
        ),
        MagazineArticle(
            id = "prev-2",
            titleFa = "چگونه با غنی‌سازی محیطی استرس و پرکنی را کاهش دهیم",
            categoryFa = "غنی‌سازی محیط",
            sourceName = "LafeberVet",
            sourceDomain = "lafeber.com",
            sourceUrl = "https://lafeber.com/pet-birds/foraging",
            readMinutes = 5,
            summaryFa = "جست‌وجوی غذا (Foraging) غریزه طبیعی طوطی را فعال می‌کند و جلوی خستگی ذهنی در قفس را می‌گیرد.",
            bodyParagraphs = listOf("پنهان کردن خوراکی‌های سالم در اسباب‌بازی‌های کاغذی ایمن، ساعت‌ها پرنده را سرگرم نگه می‌دارد."),
            keyTakeawayFa = "اسباب‌بازی‌های قفس را هر یک تا دو هفته جابه‌جا و جایگزین کنید.",
            publishedDateISO = "2026-11-29"
        ),
        MagazineArticle(
            id = "prev-3",
            titleFa = "نشانه‌های پنهان بیماری در پرندگان و زمان مراجعه به دامپزشک",
            categoryFa = "سلامت و پیشگیری",
            sourceName = "AAV",
            sourceDomain = "aav.org",
            sourceUrl = "https://www.aav.org/signs-of-illness",
            readMinutes = 6,
            summaryFa = "طوطی‌ها بیماری را پنهان می‌کنند؛ تغییر وزن یا پف‌کردگی مداوم زنگ خطر اولیه است.",
            bodyParagraphs = listOf("توزین منظم هفتگی دقیق‌ترین راه کشف زودهنگام مشکلات تنفسی و گوارشی است."),
            keyTakeawayFa = "کاهش بیش از ۵ درصد وزن ظرف چند روز نیازمند بررسی دامپزشک است.",
            publishedDateISO = "2026-11-29"
        ),
        MagazineArticle(
            id = "prev-4",
            titleFa = "اعتمادسازی بدون اجبار با زبان بدن طوطی",
            categoryFa = "رفتارشناسی",
            sourceName = "Cornell Lab",
            sourceDomain = "birds.cornell.edu",
            sourceUrl = "https://www.birds.cornell.edu/behavior",
            readMinutes = 3,
            summaryFa = "احترام به فاصله امن پرنده و تشویق مثبت کلید رابطه‌ای آرام و بدون گازگرفتگی است.",
            bodyParagraphs = listOf("هنگامی که پرنده عقب می‌کشد، توقف حرکت دست احساس امنیت ایجاد می‌کند."),
            keyTakeawayFa = "جلسات تمرین کوتاه ۵ دقیقه‌ای و منظم بهترین نتیجه را می‌دهند.",
            publishedDateISO = "2026-11-29"
        )
    )
    return pool.take(count)
}

@Preview(showBackground = true)
@Composable
private fun MagazinePreviewEmpty() {
    ParrotYarTheme {
        MagazineScreen(
            magazineState = MagazineUiState.Empty(),
            onRefresh = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MagazinePreviewOneArticle() {
    ParrotYarTheme {
        MagazineScreen(
            magazineState = MagazineUiState.Success(
                articles = samplePreviewArticles(1),
                dateISO = "2026-11-29",
                fromCache = false,
                isStale = false
            ),
            onRefresh = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MagazinePreviewTwoArticles() {
    ParrotYarTheme {
        MagazineScreen(
            magazineState = MagazineUiState.Success(
                articles = samplePreviewArticles(2),
                dateISO = "2026-11-29",
                fromCache = false,
                isStale = false
            ),
            onRefresh = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MagazinePreviewFourArticles() {
    ParrotYarTheme {
        MagazineScreen(
            magazineState = MagazineUiState.Success(
                articles = samplePreviewArticles(4),
                dateISO = "2026-11-29",
                fromCache = false,
                isStale = false
            ),
            onRefresh = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MagazinePreviewLongTitle() {
    ParrotYarTheme {
        MagazineScreen(
            magazineState = MagazineUiState.Success(
                articles = samplePreviewArticles(2, longTitle = true),
                dateISO = "2026-11-29",
                fromCache = false,
                isStale = false
            ),
            onRefresh = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MagazinePreviewStale() {
    ParrotYarTheme {
        MagazineScreen(
            magazineState = MagazineUiState.Success(
                articles = samplePreviewArticles(2),
                dateISO = "2026-11-28",
                fromCache = true,
                isStale = true
            ),
            onRefresh = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MagazinePreviewErrorWithCache() {
    ParrotYarTheme {
        MagazineScreen(
            magazineState = MagazineUiState.Error(
                message = "خطا در برقراری ارتباط با سرور؛ نمایش آخرین شماره‌ی ذخیره‌شده.",
                cachedArticles = samplePreviewArticles(2),
                cachedDateISO = "2026-11-28"
            ),
            onRefresh = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MagazinePreviewLoading() {
    ParrotYarTheme {
        MagazineScreen(
            magazineState = MagazineUiState.Loading,
            onRefresh = {}
        )
    }
}
