package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.MagazineArticle
import com.example.ai.MagazineUiState
import com.example.data.db.MagazineEditionArchive
import com.example.security.InputSanitizer
import com.example.util.JalaliUtils
import com.example.util.PersianDigits

private enum class MagazineFilter(val labelFa: String) {
    ALL("همه"),
    NUTRITION("تغذیه علمی"),
    BEHAVIOR("رفتارشناسی"),
    HEALTH("سلامت و پیشگیری"),
    ENRICHMENT("غنی‌سازی محیط"),
    BOOKMARKS("ذخیره‌شده‌ها")
}

// صفحه فهرست مجله طوطی‌یار: طراحی خلوت، آرام و خوانا با پشتیبانی از نشانک، آرشیو و مرور آفلاین
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MagazineScreen(
    magazineState: MagazineUiState,
    bookmarkedArticles: List<MagazineArticle>,
    readArticleIds: Set<String>,
    archivedEditions: List<MagazineEditionArchive>,
    selectedArchiveDateISO: String?,
    archiveSheetRequestTick: Int,
    onRefreshToday: () -> Unit,
    onOpenArticle: (MagazineArticle) -> Unit,
    onToggleBookmark: (MagazineArticle) -> Unit,
    onSelectArchiveEdition: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayISO = remember { JalaliUtils.todayISO() }
    var selectedFilter by remember { mutableStateOf(MagazineFilter.ALL) }
    var showArchiveSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (magazineState is MagazineUiState.Idle && archivedEditions.isEmpty()) {
            onRefreshToday()
        }
    }

    LaunchedEffect(archiveSheetRequestTick) {
        if (archiveSheetRequestTick > 0) {
            showArchiveSheet = true
        }
    }

    val bookmarkedIds = remember(bookmarkedArticles) {
        bookmarkedArticles.map { it.id }.toSet()
    }

    val selectedArchive = remember(selectedArchiveDateISO, archivedEditions) {
        selectedArchiveDateISO?.let { target -> archivedEditions.firstOrNull { it.dateISO == target } }
    }

    val liveArticles: List<MagazineArticle> = remember(magazineState, archivedEditions) {
        when (magazineState) {
            is MagazineUiState.Success -> magazineState.articles
            is MagazineUiState.Error -> {
                if (magazineState.cachedArticles.isNotEmpty()) magazineState.cachedArticles
                else archivedEditions.firstOrNull()?.articles.orEmpty()
            }
            is MagazineUiState.Loading, is MagazineUiState.Idle -> archivedEditions.firstOrNull()?.articles.orEmpty()
        }
    }

    val baseArticles = selectedArchive?.articles ?: liveArticles

    val editionDateISO = remember(selectedArchive, magazineState, archivedEditions, todayISO) {
        when {
            selectedArchive != null -> selectedArchive.dateISO
            magazineState is MagazineUiState.Success -> magazineState.dateISO
            magazineState is MagazineUiState.Error -> {
                magazineState.cachedDateISO ?: archivedEditions.firstOrNull()?.dateISO ?: todayISO
            }
            else -> archivedEditions.firstOrNull()?.dateISO ?: todayISO
        }
    }

    val isStale = selectedArchive == null &&
        magazineState is MagazineUiState.Success &&
        magazineState.isStale

    val isLoadingInitial = (magazineState is MagazineUiState.Loading || magazineState is MagazineUiState.Idle) &&
        baseArticles.isEmpty() &&
        selectedArchive == null &&
        selectedFilter != MagazineFilter.BOOKMARKS

    val isPullRefreshing = magazineState is MagazineUiState.Loading && baseArticles.isNotEmpty() && selectedArchive == null

    val errorBannerText: String? = if (selectedArchive == null && magazineState is MagazineUiState.Error) {
        sanitizeErrorMessage(magazineState.message)
    } else null

    val filteredArticles = remember(baseArticles, bookmarkedArticles, selectedFilter) {
        filterMagazineArticles(
            editionArticles = baseArticles,
            bookmarkedArticles = bookmarkedArticles,
            filter = selectedFilter
        )
    }

    PullToRefreshBox(
        isRefreshing = isPullRefreshing,
        onRefresh = {
            if (selectedArchive != null) {
                onSelectArchiveEdition(null)
            }
            onRefreshToday()
        },
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("magazine_list"),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // هدر باریک زیر نوار بالا بدون کارت و بدون نشان اضافه
            item(key = "slim_header") {
                MagazineSlimHeader(
                    editionDateISO = editionDateISO,
                    isStale = isStale,
                    isViewingArchive = selectedArchive != null,
                    onReturnToToday = { onSelectArchiveEdition(null) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // نوار افقی تک‌ردیفه چیپ‌های فیلتر محلی
            item(key = "filter_chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("magazine_filter_row")
                ) {
                    items(MagazineFilter.entries, key = { it.name }) { filter ->
                        val selected = selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFilter = filter },
                            label = {
                                Text(
                                    text = filter.labelFa,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("filter_chip_${filter.name}")
                        )
                    }
                }
            }

            // بنر باریک خطا در بالای فهرست بدون باکس قرمز بزرگ؛ نسخه کش‌شده پایین آن باقی می‌ماند
            if (errorBannerText != null) {
                item(key = "error_banner") {
                    SlimMagazineErrorBanner(
                        message = errorBannerText,
                        onRetry = onRefreshToday,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // محتوای اصلی بر اساس وضعیت بارگذاری یا داده‌های موجود
            if (isLoadingInitial) {
                item(key = "skeleton_loader") {
                    MagazineSkeletonList(modifier = Modifier.padding(horizontal = 16.dp))
                }
            } else if (filteredArticles.isEmpty()) {
                item(key = "empty_state") {
                    MagazineEmptyState(
                        filter = selectedFilter,
                        hasBaseArticles = baseArticles.isNotEmpty(),
                        onShowAll = { selectedFilter = MagazineFilter.ALL },
                        onRetry = onRefreshToday,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            } else {
                itemsIndexed(
                    items = filteredArticles,
                    key = { _, item -> "${selectedFilter.name}_${item.id}" }
                ) { index, article ->
                    val isFeatured = index == 0
                    val isSaved = article.id in bookmarkedIds
                    val isRead = article.id in readArticleIds
                    MagazineArticleCard(
                        article = article,
                        featured = isFeatured,
                        isBookmarked = isSaved,
                        isRead = isRead,
                        onClick = { onOpenArticle(article) },
                        onToggleBookmark = { onToggleBookmark(article) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // تذکر کوتاه دامپزشکی فقط یک‌بار در انتهای فهرست
            item(key = "disclaimer_footer") {
                Text(
                    text = "این مطالب جایگزین معاینه و مشورت با دامپزشک متخصص پرندگان نیست.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                )
            }
        }
    }

    if (showArchiveSheet) {
        ArchiveEditionsBottomSheet(
            editions = archivedEditions,
            activeDateISO = if (selectedArchive != null) selectedArchive.dateISO else editionDateISO,
            isArchiveMode = selectedArchive != null,
            onSelectEdition = { dateISO ->
                onSelectArchiveEdition(dateISO)
                selectedFilter = MagazineFilter.ALL
                showArchiveSheet = false
            },
            onReturnToLive = {
                onSelectArchiveEdition(null)
                showArchiveSheet = false
            },
            onDismiss = { showArchiveSheet = false }
        )
    }
}

@Composable
private fun MagazineSlimHeader(
    editionDateISO: String,
    isStale: Boolean,
    isViewingArchive: Boolean,
    onReturnToToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = JalaliUtils.formatJalali(editionDateISO, "long"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isStale) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "آخرین شماره‌ی موجود",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            if (isViewingArchive) {
                Surface(
                    onClick = onReturnToToday,
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                ) {
                    Text(
                        text = "بازگشت به شماره امروز",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
        Text(
            text = "بازنویسی فارسی مطالب معتبر نگهداری و سلامت طوطی",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SlimMagazineErrorBanner(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .testTag("magazine_error_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onRetry,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("تلاش مجدد", maxLines = 1)
            }
        }
    }
}

@Composable
private fun MagazineArticleCard(
    article: MagazineArticle,
    featured: Boolean,
    isBookmarked: Boolean,
    isRead: Boolean,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(
        if (featured) 2.dp else 1.dp
    )
    val contentAlpha = if (isRead) 0.66f else 1f

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (featured) "magazine_featured_card" else "magazine_compact_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(if (featured) 10.dp else 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .alpha(contentAlpha)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                CategoryPill(categoryFa = article.categoryFa)
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("bookmark_btn_${article.id}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isBookmarked) "حذف از ذخیره‌شده‌ها" else "ذخیره مقاله",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = article.titleFa,
                style = if (featured) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = article.summaryFa,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${PersianDigits.toFa(article.readMinutes)} دقیقه مطالعه · ${article.sourceName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CategoryPill(
    categoryFa: String,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val (bg, fg) = categoryPillColors(categoryFa, isDark)
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = categoryFa,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private fun categoryPillColors(categoryFa: String, isDark: Boolean): Pair<Color, Color> {
    return when {
        categoryFa.contains("تغذیه") -> {
            if (isDark) Color(0xFF163826) to Color(0xFFA7F3D0)
            else Color(0xFFDCFCE7) to Color(0xFF14532D)
        }
        categoryFa.contains("رفتار") -> {
            if (isDark) Color(0xFF3E2D12) to Color(0xFFFDE68A)
            else Color(0xFFFEF3C7) to Color(0xFF78350F)
        }
        categoryFa.contains("سلامت") || categoryFa.contains("پیشگیری") -> {
            if (isDark) Color(0xFF133A36) to Color(0xFF99F6E4)
            else Color(0xFFD6F5EF) to Color(0xFF0B6E61)
        }
        categoryFa.contains("غنی") || categoryFa.contains("محیط") -> {
            if (isDark) Color(0xFF282848) to Color(0xFFC7D2FE)
            else Color(0xFFE0E7FF) to Color(0xFF312E81)
        }
        else -> {
            if (isDark) Color(0xFF24332F) to Color(0xFFCFE0DC)
            else Color(0xFFEBF3F1) to Color(0xFF354A45)
        }
    }
}

@Composable
private fun MagazineSkeletonList(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val baseColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val highlightColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f)

    val shimmerBrush = if (reducedMotion) {
        Brush.linearGradient(listOf(baseColor, baseColor))
    } else {
        val transition = rememberInfiniteTransition(label = "magazine_shimmer")
        val progress by transition.animateFloat(
            initialValue = -400f,
            targetValue = 1200f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_offset"
        )
        Brush.linearGradient(
            colors = listOf(baseColor, highlightColor, baseColor),
            start = Offset(progress, 0f),
            end = Offset(progress + 360f, 180f)
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("magazine_skeleton_list")
    ) {
        SkeletonCard(featured = true, brush = shimmerBrush)
        SkeletonCard(featured = false, brush = shimmerBrush)
        SkeletonCard(featured = false, brush = shimmerBrush)
    }
}

@Composable
private fun SkeletonCard(featured: Boolean, brush: Brush) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceColorAtElevation(if (featured) 2.dp else 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(50))
                    .background(brush)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(if (featured) 22.dp else 18.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(if (featured) 22.dp else 18.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush)
            )
            Box(
                modifier = Modifier
                    .width(150.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush)
            )
        }
    }
}

@Composable
private fun MagazineEmptyState(
    filter: MagazineFilter,
    hasBaseArticles: Boolean,
    onShowAll: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (message, buttonText, onAction) = when {
        filter == MagazineFilter.BOOKMARKS -> Triple(
            "هنوز مطلبی را ذخیره نکرده‌اید",
            "مشاهده همه مطالب",
            onShowAll
        )
        filter != MagazineFilter.ALL && hasBaseArticles -> Triple(
            "در این دسته‌بندی مطلبی در شماره‌ی امروز نیست",
            "مشاهده همه مطالب",
            onShowAll
        )
        else -> Triple(
            "مجله در حال آماده‌سازی است",
            "تلاش مجدد",
            onRetry
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = 16.dp)
            .testTag("magazine_empty_state")
    ) {
        ParrotFriendlyVector(modifier = Modifier.size(96.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        OutlinedButton(
            onClick = onAction,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(buttonText)
        }
    }
}

// تصویر برداری ساده و آرام طوطی برای وضعیت خالی
@Composable
private fun ParrotFriendlyVector(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val softBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // هاله پس‌زمینه آرام
        drawCircle(
            color = softBg,
            radius = w * 0.44f,
            center = Offset(w * 0.5f, h * 0.5f)
        )

        // چوب نشستن
        drawLine(
            color = onSurface.copy(alpha = 0.28f),
            start = Offset(w * 0.2f, h * 0.78f),
            end = Offset(w * 0.8f, h * 0.78f),
            strokeWidth = w * 0.045f,
            cap = StrokeCap.Round
        )

        // بدن طوطی
        drawRoundRect(
            color = primary,
            topLeft = Offset(w * 0.34f, h * 0.30f),
            size = Size(w * 0.32f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )

        // سینه روشن‌تر
        drawOval(
            color = surface.copy(alpha = 0.88f),
            topLeft = Offset(w * 0.38f, h * 0.42f),
            size = Size(w * 0.20f, h * 0.26f)
        )

        // بال کناری
        drawOval(
            color = primary.copy(alpha = 0.8f),
            topLeft = Offset(w * 0.48f, h * 0.40f),
            size = Size(w * 0.18f, h * 0.28f)
        )

        // تاج کاکل آرام
        val crest = Path().apply {
            moveTo(w * 0.48f, h * 0.30f)
            quadraticTo(w * 0.56f, h * 0.18f, w * 0.62f, h * 0.24f)
        }
        drawPath(
            path = crest,
            color = secondary,
            style = Stroke(width = w * 0.035f, cap = StrokeCap.Round)
        )

        // منقار
        val beak = Path().apply {
            moveTo(w * 0.34f, h * 0.37f)
            lineTo(w * 0.24f, h * 0.41f)
            quadraticTo(w * 0.26f, h * 0.47f, w * 0.34f, h * 0.44f)
            close()
        }
        drawPath(path = beak, color = secondary)

        // چشم
        drawCircle(
            color = onSurface,
            radius = w * 0.025f,
            center = Offset(w * 0.41f, h * 0.37f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArchiveEditionsBottomSheet(
    editions: List<MagazineEditionArchive>,
    activeDateISO: String,
    isArchiveMode: Boolean,
    onSelectEdition: (String) -> Unit,
    onReturnToLive: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "شماره‌های قبلی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (isArchiveMode) {
                    TextButton(
                        onClick = onReturnToLive,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("شماره امروز")
                    }
                }
            }

            if (editions.isEmpty()) {
                Text(
                    text = "هنوز شماره‌ای در آرشیو دستگاه ذخیره نشده است.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.heightIn(max = 360.dp)
                ) {
                    items(editions, key = { it.dateISO }) { edition ->
                        val isSelected = edition.dateISO == activeDateISO
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectEdition(edition.dateISO) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = JalaliUtils.formatJalali(edition.dateISO, "long"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${PersianDigits.toFa(edition.articles.size)} مقاله",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "شماره فعال",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// صفحه خواندن کامل مقاله مجله با عرض محدودشده برای خوانایی راحت و فاصله خطوط ~۱٫۷
@Composable
fun MagazineArticleDetailScreen(
    article: MagazineArticle?,
    isBookmarked: Boolean,
    onToggleBookmark: (MagazineArticle) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    if (article == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ParrotFriendlyVector(modifier = Modifier.size(88.dp))
                Text(
                    text = "مطلب مورد نظر در دسترس نیست",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("بازگشت به مجله")
                }
            }
        }
        return
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .padding(bottom = 24.dp)
                .testTag("magazine_article_detail")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                CategoryPill(categoryFa = article.categoryFa)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${PersianDigits.toFa(article.readMinutes)} دقیقه مطالعه · ${JalaliUtils.formatJalali(article.publishedDateISO, "long")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = article.titleFa,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 21.sp,
                    lineHeight = 32.sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "منبع: ${article.sourceName} (${article.sourceDomain})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!article.originalTitle.isNullOrBlank()) {
                    Text(
                        text = article.originalTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            if (article.summaryFa.isNotBlank() &&
                article.bodyParagraphs.firstOrNull()?.trim() != article.summaryFa.trim()
            ) {
                Text(
                    text = article.summaryFa,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f)
                )
            }

            article.bodyParagraphs.forEach { para ->
                Text(
                    text = para,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        lineHeight = 28.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (article.keyTakeawayFa.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "نکته کلیدی کاربردی",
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

            val safeUrl = article.sourceUrl?.takeIf { InputSanitizer.isSafeHttpsUrl(it) }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (safeUrl != null) {
                    OutlinedButton(
                        onClick = { InputSanitizer.openSafeExternalUrl(context, safeUrl) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("مشاهده منبع اصلی", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                FilledTonalIconToggleButton(
                    checked = isBookmarked,
                    onCheckedChange = { onToggleBookmark(article) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isBookmarked) "حذف از ذخیره‌شده‌ها" else "ذخیره مقاله"
                    )
                }
            }

            Text(
                text = "این مطلب بازنویسی و خلاصه‌ی فارسی است و جایگزین مشورت دامپزشک نیست.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }
    }
}

private fun filterMagazineArticles(
    editionArticles: List<MagazineArticle>,
    bookmarkedArticles: List<MagazineArticle>,
    filter: MagazineFilter
): List<MagazineArticle> {
    return when (filter) {
        MagazineFilter.ALL -> editionArticles
        MagazineFilter.BOOKMARKS -> bookmarkedArticles
        MagazineFilter.NUTRITION -> editionArticles.filter { it.categoryFa.contains("تغذیه") }
        MagazineFilter.BEHAVIOR -> editionArticles.filter { it.categoryFa.contains("رفتار") }
        MagazineFilter.HEALTH -> editionArticles.filter {
            it.categoryFa.contains("سلامت") || it.categoryFa.contains("پیشگیری")
        }
        MagazineFilter.ENRICHMENT -> editionArticles.filter {
            it.categoryFa.contains("غنی") || it.categoryFa.contains("محیط")
        }
    }
}

private fun sanitizeErrorMessage(raw: String): String {
    val lower = raw.lowercase()
    val hasTechnicalText = lower.contains("timeout") ||
        lower.contains("http") ||
        lower.contains("exception") ||
        lower.contains("503") ||
        lower.contains("429") ||
        lower.contains("404") ||
        lower.contains("500") ||
        raw.contains("کد ")
    return if (hasTechnicalText || raw.isBlank()) {
        "امکان دریافت شماره جدید در این لحظه وجود ندارد"
    } else {
        raw
    }
}
