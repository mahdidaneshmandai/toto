package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Food
import com.example.data.model.FoodStatus
import com.example.data.staticdata.FoodsData
import com.example.data.staticdata.SpeciesData
import com.example.data.staticdata.ToxicHouseholdData
import com.example.ui.components.FoodStatusBadge
import com.example.ui.components.PremiumGate
import com.example.ui.components.VetDisclaimerBanner
import com.example.util.PersianDigits

// مرکز راهنماها: دسترسی به مجله روزانه، گونه‌ها، خوراکی‌های مجاز/سمی، خطرات خانه و سلامت
@Composable
fun GuidesHubScreen(
    onOpenMagazine: () -> Unit,
    onOpenSpecies: () -> Unit,
    onOpenFoods: () -> Unit,
    onOpenHazards: () -> Unit,
    onOpenHealthHub: () -> Unit,
    onOpenScientificSources: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { VetDisclaimerBanner() }

        item {
            Text(
                text = "دانشنامه و مجله طوطی‌یار",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "مراجع آفلاین تغذیه و گونه‌ها به همراه مجله روزانه ترجمه‌شده از سایت‌های معتبر جهانی.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            HubNavCard(
                title = "مجله روزانه طوطی‌سانان (آنلاین)",
                subtitle = "ترجمه فارسی مقالات از World Parrot Trust، LafeberVet و AAV",
                iconVector = Icons.Default.AutoStories,
                tint = MaterialTheme.colorScheme.primary,
                tag = "hub_magazine_btn",
                onClick = onOpenMagazine
            )
        }
        item {
            HubNavCard(
                title = "خوراکی‌های مجاز و سمی (${PersianDigits.toFa(FoodsData.all.size)} مورد)",
                subtitle = "جست‌وجوی فوری فارسی و انگلیسی خوراکی‌های خطرناک یا مفید",
                iconVector = Icons.Default.RestaurantMenu,
                tint = MaterialTheme.colorScheme.tertiary,
                tag = "hub_foods_btn",
                onClick = onOpenFoods
            )
        }
        item {
            HubNavCard(
                title = "راهنمای گونه‌های طوطی (${PersianDigits.toFa(SpeciesData.all.size)} گونه)",
                subtitle = "بازه وزن سالم، رژیم غذایی، دما، خواب و بیماری‌های شایع",
                iconRes = R.drawable.ic_parrot_foot,
                tint = MaterialTheme.colorScheme.primary,
                tag = "hub_species_btn",
                onClick = onOpenSpecies
            )
        }
        item {
            HubNavCard(
                title = "خطرات پنهان در خانه (${PersianDigits.toFa(ToxicHouseholdData.all.size)} مورد)",
                subtitle = "ظروف تفلون، شمع و اسپری، گیاهان سمی، سیم‌ها و فلزات",
                iconVector = Icons.Default.HomeRepairService,
                tint = MaterialTheme.colorScheme.error,
                tag = "hub_hazards_btn",
                onClick = onOpenHazards
            )
        }
        item {
            HubNavCard(
                title = "سلامت، بیماری‌ها و کمک‌های اولیه",
                subtitle = "چک‌لیست علائم بیماری، اقدامات اورژانسی، ویزیت و داروها",
                iconVector = Icons.Default.HealthAndSafety,
                tint = MaterialTheme.colorScheme.secondary,
                tag = "hub_health_btn",
                onClick = onOpenHealthHub
            )
        }
        item {
            HubNavCard(
                title = "منابع علمی و مراجع دامپزشکی",
                subtitle = "AAV، LafeberVet، بنیاد جهانی طوطی‌ها، کرنل و راهنمای مرک",
                iconVector = Icons.Default.Verified,
                tint = MaterialTheme.colorScheme.primary,
                tag = "hub_sources_btn",
                onClick = onOpenScientificSources
            )
        }
    }
}

@Composable
private fun HubNavCard(
    title: String,
    subtitle: String,
    iconVector: androidx.compose.ui.graphics.vector.ImageVector? = null,
    @DrawableRes iconRes: Int? = null,
    tint: androidx.compose.ui.graphics.Color,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(18.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tint.copy(alpha = 0.14f),
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when {
                        iconRes != null -> Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(26.dp)
                        )
                        iconVector != null -> Icon(iconVector, contentDescription = null, tint = tint)
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

// لیست گونه‌های طوطی با جست‌وجو و فیلتر اندازه/سروصدا (۵ گونه اول رایگان)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeciesListScreen(
    isPremium: Boolean,
    onSelectSpecies: (String) -> Unit,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var maxNoise by remember { mutableStateOf<Int?>(null) }

    val filtered = remember(query, maxNoise) {
        SpeciesData.all.filter { sp ->
            val q = query.trim().lowercase()
            val matchText = q.isEmpty() || sp.nameFa.lowercase().contains(q) || sp.nameEn.lowercase().contains(q)
            val matchNoise = maxNoise == null || sp.noiseLevel <= maxNoise!!
            matchText && matchNoise
        }
    }

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        VetDisclaimerBanner()
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("جست‌وجوی گونه (مثلاً کاسکو یا Cockatiel)") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = maxNoise == null, onClick = { maxNoise = null }, label = { Text("همه گونه‌ها") })
            FilterChip(selected = maxNoise == 2, onClick = { maxNoise = 2 }, label = { Text("کم‌صدا (آپارتمانی)") })
            FilterChip(selected = maxNoise == 3, onClick = { maxNoise = 3 }, label = { Text("صدای متوسط") })
        }
        Spacer(Modifier.height(10.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { sp ->
                val unlocked = isPremium || sp.freeTier
                Card(
                    onClick = { if (unlocked) onSelectSpecies(sp.id) else onUpgradeClick() },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(16.dp).alpha(if (unlocked) 1f else 0.65f)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sp.nameFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${sp.nameEn} · وزن سالم: ${PersianDigits.toFa(sp.weightRange.first)}-${PersianDigits.toFa(sp.weightRange.second)} گرم",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "عمر: ${sp.lifespanYears} · سروصدا: ${PersianDigits.toFa(sp.noiseLevel)}/۵ · سخن‌گویی: ${PersianDigits.toFa(sp.talkingAbility)}/۵",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (!unlocked) {
                            Icon(Icons.Default.Lock, contentDescription = "نسخه ویژه", tint = MaterialTheme.colorScheme.secondary)
                        } else {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}

// صفحه جزئیات کامل یک گونه
@Composable
fun SpeciesDetailScreen(
    speciesId: String,
    isPremium: Boolean,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sp = SpeciesData.findById(speciesId)
    if (sp == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("گونه مورد نظر یافت نشد.")
        }
        return
    }

    if (!isPremium && !sp.freeTier) {
        Box(modifier = modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            PremiumGate(
                isPremium = false,
                featureTitle = "راهنمای کامل ${sp.nameFa}",
                description = "۵ گونه پرطرفدار در نسخه رایگان باز هستند. برای دسترسی به تمامی ۱۲ راهنمای گونه‌ها به نسخه ویژه ارتقا دهید.",
                onUpgradeClick = onUpgradeClick
            ) {}
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        VetDisclaimerBanner()
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(sp.nameFa, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(sp.nameEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text(sp.temperament, style = MaterialTheme.typography.bodyMedium)
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("جثه: ${sp.sizeCm} (${sp.sizeCategory})", style = MaterialTheme.typography.bodyMedium)
                Text("وزن سالم: ${PersianDigits.toFa(sp.weightRange.first)} تا ${PersianDigits.toFa(sp.weightRange.second)} گرم", style = MaterialTheme.typography.bodyMedium)
                Text("طول عمر: ${sp.lifespanYears}", style = MaterialTheme.typography.bodyMedium)
                Text("حداقل ابعاد قفس: ${sp.minCageSizeCm}", style = MaterialTheme.typography.bodyMedium)
                Text("دمای مناسب: ${sp.temperatureC}", style = MaterialTheme.typography.bodyMedium)
                Text("خواب شبانه: ${sp.sleepHours}", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("سهم رژیم غذایی پیشنهادی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "پلت: ${PersianDigits.toFa(sp.dietPercent.pellets)}٪ · سبزیجات: ${PersianDigits.toFa(sp.dietPercent.vegetables)}٪ · میوه: ${PersianDigits.toFa(sp.dietPercent.fruit)}٪ · دانه: ${PersianDigits.toFa(sp.dietPercent.seeds)}٪ · تشویقی: ${PersianDigits.toFa(sp.dietPercent.treats)}٪",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(sp.dietNotes, style = MaterialTheme.typography.bodySmall)
            }
        }

        BulletSectionCard("بیماری‌های شایع", sp.commonDiseases)
        BulletSectionCard("غنی‌سازی و بازی", sp.enrichment)
        BulletSectionCard("نکات کلیدی نگهداری", sp.careTips)
    }
}

@Composable
private fun BulletSectionCard(title: String, items: List<String>) {
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            items.forEach { item ->
                Text("• $item", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

// صفحه جست‌وجوی ۸۵+ خوراکی مجاز، با احتیاط و سمی (۳۰ مورد اول رایگان، بقیه قابل جست‌وجو با قفل ویژه)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoodsScreen(
    isPremium: Boolean,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<FoodStatus?>(null) }

    val filtered = remember(query, statusFilter) {
        val q = query.trim().lowercase()
        FoodsData.all.filter { food ->
            val matchQuery = q.isEmpty() ||
                food.nameFa.lowercase().contains(q) ||
                food.nameEn.lowercase().contains(q)
            val matchStatus = statusFilter == null || food.status == statusFilter
            matchQuery && matchStatus
        }
    }

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        VetDisclaimerBanner()
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("جست‌وجوی خوراکی (فارسی یا انگلیسی)") },
            placeholder = { Text("مثلاً آووکادو، سیب، شکلات، Broccoli") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("foods_search_input")
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("همه (${PersianDigits.toFa(FoodsData.all.size)})") })
            FoodStatus.entries.forEach { st ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = if (statusFilter == st) null else st },
                    label = { Text(st.labelFa) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { food ->
                val unlocked = isPremium || food.freeTier
                FoodRowCard(food = food, unlocked = unlocked, onUpgradeClick = onUpgradeClick)
            }
        }
    }
}

@Composable
private fun FoodRowCard(
    food: Food,
    unlocked: Boolean,
    onUpgradeClick: () -> Unit
) {
    Card(
        onClick = { if (!unlocked) onUpgradeClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(food.nameFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${food.nameEn} · ${food.category.labelFa}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (unlocked) {
                    FoodStatusBadge(status = food.status)
                } else {
                    AssistChip(
                        onClick = onUpgradeClick,
                        label = { Text("نسخه ویژه") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
            if (unlocked) {
                Spacer(Modifier.height(8.dp))
                Text(food.reason, style = MaterialTheme.typography.bodySmall)
                if (!food.servingTip.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "نکته: ${food.servingTip}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "توضیحات ایمنی و روش سرو این خوراکی در نسخه ویژه باز می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alpha(0.7f)
                )
            }
        }
    }
}

// صفحه خطرات پنهان خانگی (تفلون، شمع، سیم، فلزات و...)
@Composable
fun HouseholdHazardsScreen(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { VetDisclaimerBanner() }
        items(ToxicHouseholdData.all, key = { it.id }) { hazard ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(hazard.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        FoodStatusBadge(status = hazard.severity)
                    }
                    Text(hazard.description, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "پیشگیری: ${hazard.prevention}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
