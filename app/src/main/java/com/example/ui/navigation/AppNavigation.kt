package com.example.ui.navigation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.R
import com.example.data.staticdata.SpeciesData
import com.example.ui.components.BirdSwitcherChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.screens.*
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.ParrotUiState

// مسیرهای ناوبری برنامه
object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val BIRDS = "birds"
    const val BIRD_NEW = "birds/new"
    const val BIRD_DETAIL = "birds/detail/{birdId}?tab={tab}"
    const val BIRD_EDIT = "birds/edit/{birdId}"
    const val REMINDERS = "reminders"
    const val REMINDER_NEW = "reminders/new"
    const val REMINDER_EDIT = "reminders/edit/{reminderId}"
    const val GUIDES = "guides"
    const val SPECIES_LIST = "species"
    const val SPECIES_DETAIL = "species/{speciesId}"
    const val FOODS = "foods"
    const val HAZARDS = "hazards"
    const val HEALTH = "health"
    const val ILLNESS = "health/illness"
    const val FIRST_AID = "health/first_aid"
    const val VET_VISITS = "health/vet/{birdId}"
    const val VET_ORDERS = "health/vet_orders/{birdId}"
    const val MEDICATIONS = "health/meds/{birdId}"
    const val TRAINING = "training/{birdId}"
    const val BREEDING = "breeding/{birdId}"
    const val REPORTS = "reports?birdId={birdId}"
    const val MORE = "more"
    const val PREMIUM = "premium"
    const val SETTINGS = "settings"
    const val MAGAZINE = "magazine"
    const val MAGAZINE_DETAIL = "magazine/article/{articleId}"

    fun birdDetail(birdId: String, tab: Int = 0) = "birds/detail/$birdId?tab=$tab"
    fun birdEdit(birdId: String) = "birds/edit/$birdId"
    fun reminderEdit(reminderId: String) = "reminders/edit/$reminderId"
    fun speciesDetail(speciesId: String) = "species/$speciesId"
    fun vetVisits(birdId: String) = "health/vet/$birdId"
    fun vetOrders(birdId: String) = "health/vet_orders/$birdId"
    fun medications(birdId: String) = "health/meds/$birdId"
    fun training(birdId: String) = "training/$birdId"
    fun breeding(birdId: String) = "breeding/$birdId"
    fun reports(birdId: String? = null) = if (birdId != null) "reports?birdId=$birdId" else "reports"
    fun magazineDetail(articleId: String) = "magazine/article/${android.net.Uri.encode(articleId)}"
}

private data class BottomTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null,
    @DrawableRes val drawableRes: Int? = null,
    val testTag: String
)

private val bottomTabs = listOf(
    BottomTabItem(Routes.HOME, "خانه", Icons.Filled.Home, Icons.Outlined.Home, testTag = "tab_home"),
    BottomTabItem(Routes.BIRDS, "پرنده‌ها", drawableRes = R.drawable.ic_parrot_foot, testTag = "tab_birds"),
    BottomTabItem(Routes.REMINDERS, "یادآور", Icons.Filled.Notifications, Icons.Outlined.Notifications, testTag = "tab_reminders"),
    BottomTabItem(Routes.GUIDES, "راهنما", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, testTag = "tab_guides"),
    BottomTabItem(Routes.MORE, "بیشتر", Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz, testTag = "tab_more")
)

// پوسته اصلی ناوبری با ۵ تب پایین، نوار بالایی دارای انتخاب‌گر پرنده و اسنک‌بار پیام‌ها
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParrotYarAppNavigation(
    state: ParrotUiState,
    viewModel: AppViewModel
) {
    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val magazineState by viewModel.magazineState.collectAsStateWithLifecycle()
    val bookmarkedArticles by viewModel.bookmarkedArticles.collectAsStateWithLifecycle()
    val readArticleIds by viewModel.readArticleIds.collectAsStateWithLifecycle()
    val archivedEditions by viewModel.archivedEditions.collectAsStateWithLifecycle()
    val selectedArchiveDateISO by viewModel.selectedArchiveDateISO.collectAsStateWithLifecycle()
    var archiveSheetRequestTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    val startDest = if (state.settings.onboardingDone) Routes.HOME else Routes.ONBOARDING
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in bottomTabs.map { it.route }
    val showTopBar = currentRoute != Routes.ONBOARDING
    val isMagazineRoute = currentRoute == Routes.MAGAZINE || currentRoute == Routes.MAGAZINE_DETAIL

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = {
                        Text(
                            text = screenTitleFor(currentRoute),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        if (!showBottomBar) {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "بازگشت"
                                )
                            }
                        }
                    },
                    actions = {
                        when (currentRoute) {
                            Routes.MAGAZINE -> {
                                IconButton(
                                    onClick = { archiveSheetRequestTick++ },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("magazine_archive_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = "شماره‌های قبلی"
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.loadDailyMagazine(topicHintFa = null, forceRefresh = true) },
                                    enabled = magazineState !is com.example.ai.MagazineUiState.Loading,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("magazine_refresh_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "به‌روزرسانی مجله"
                                    )
                                }
                            }
                            Routes.MAGAZINE_DETAIL -> {
                                val rawId = navBackStackEntry?.arguments?.getString("articleId").orEmpty()
                                val decodedId = android.net.Uri.decode(rawId)
                                val detailArticle = remember(decodedId, magazineState, bookmarkedArticles, archivedEditions) {
                                    viewModel.findMagazineArticleById(decodedId)
                                }
                                val isSaved = detailArticle != null && bookmarkedArticles.any { it.id == detailArticle.id }
                                if (detailArticle != null) {
                                    IconButton(
                                        onClick = { viewModel.toggleMagazineBookmark(detailArticle) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = if (isSaved) "حذف از ذخیره‌شده‌ها" else "ذخیره مقاله",
                                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            else -> {
                                if (!isMagazineRoute && (state.birds.isNotEmpty() || showBottomBar)) {
                                    BirdSwitcherChip(
                                        birds = state.birds,
                                        selectedBird = state.selectedBird,
                                        onSelectBird = { viewModel.selectBird(it) },
                                        onAddBird = {
                                            if (state.birds.size >= state.limits.maxBirds) {
                                                navController.navigate(Routes.PREMIUM)
                                            } else {
                                                navController.navigate(Routes.BIRD_NEW)
                                            }
                                        },
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                when {
                                    tab.drawableRes != null -> Icon(
                                        painter = painterResource(id = tab.drawableRes),
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    tab.selectedIcon != null && tab.unselectedIcon != null -> Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                }
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDest,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    onAddFirstBird = {
                        viewModel.completeOnboarding()
                        navController.navigate(Routes.BIRD_NEW) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    },
                    onLoadDemoData = {
                        viewModel.loadDemoData(finishOnboarding = true)
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.HOME) {
                HomeScreen(
                    state = state,
                    streakDays = state.selectedBird?.let { viewModel.computeCareStreak(it.id) } ?: 0,
                    magazineState = magazineState,
                    onToggleCare = { bId, d, t -> viewModel.toggleCareLog(bId, d, t) },
                    onQuickSaveWeight = { entry, replaceId -> viewModel.saveWeight(entry, replaceId) },
                    onToggleVetOrder = { order -> viewModel.toggleVetOrderCompleted(order) },
                    onDoneOccurrence = { viewModel.markOccurrenceDone(it) },
                    onSnoozeOccurrence = { occ, mins -> viewModel.snoozeOccurrence(occ, mins) },
                    onNavigateToBirdDetail = { id, tab -> navController.navigate(Routes.birdDetail(id, tab)) },
                    onNavigateToAddBird = { navController.navigate(Routes.BIRD_NEW) },
                    onNavigateToReminders = { navController.navigate(Routes.REMINDERS) },
                    onNavigateToFoods = { navController.navigate(Routes.FOODS) },
                    onNavigateToFirstAid = { navController.navigate(Routes.FIRST_AID) },
                    onNavigateToIllness = { navController.navigate(Routes.ILLNESS) },
                    onNavigateToVetVisits = { id -> navController.navigate(Routes.vetVisits(id)) },
                    onNavigateToVetOrders = { id -> navController.navigate(Routes.vetOrders(id)) },
                    onNavigateToReports = { id -> navController.navigate(Routes.reports(id)) },
                    onNavigateToMagazine = { navController.navigate(Routes.MAGAZINE) },
                    onLoadDemoData = { viewModel.loadDemoData(finishOnboarding = true) }
                )
            }

            composable(Routes.BIRDS) {
                BirdsListScreen(
                    state = state,
                    onBirdClick = { id -> navController.navigate(Routes.birdDetail(id)) },
                    onAddBirdClick = { navController.navigate(Routes.BIRD_NEW) },
                    onUpgradeClick = { navController.navigate(Routes.PREMIUM) }
                )
            }

            composable(Routes.BIRD_NEW) {
                BirdEditScreen(
                    existingBird = null,
                    onSave = { bird ->
                        viewModel.saveBird(bird, isNew = true) { savedId ->
                            navController.navigate(Routes.birdDetail(savedId)) {
                                popUpTo(Routes.HOME)
                            }
                        }
                    },
                    onCancel = {
                        if (!navController.popBackStack()) {
                            navController.navigate(Routes.HOME)
                        }
                    }
                )
            }

            composable(
                route = Routes.BIRD_DETAIL,
                arguments = listOf(
                    navArgument("birdId") { type = NavType.StringType },
                    navArgument("tab") { type = NavType.IntType; defaultValue = 0 }
                )
            ) { entry ->
                val birdId = entry.arguments?.getString("birdId") ?: ""
                val tab = entry.arguments?.getInt("tab") ?: 0
                BirdDetailScreen(
                    birdId = birdId,
                    initialTab = tab,
                    state = state,
                    viewModel = viewModel,
                    onEditBird = { id -> navController.navigate(Routes.birdEdit(id)) },
                    onBirdDeleted = { navController.popBackStack() },
                    onNavigateToVetVisits = { id -> navController.navigate(Routes.vetVisits(id)) },
                    onNavigateToVetOrders = { id -> navController.navigate(Routes.vetOrders(id)) },
                    onNavigateToMedications = { id -> navController.navigate(Routes.medications(id)) },
                    onNavigateToIllness = { navController.navigate(Routes.ILLNESS) },
                    onNavigateToTraining = { id -> navController.navigate(Routes.training(id)) },
                    onNavigateToBreeding = { id -> navController.navigate(Routes.breeding(id)) },
                    onNavigateToReport = { id -> navController.navigate(Routes.reports(id)) },
                    onUpgradeClick = { navController.navigate(Routes.PREMIUM) }
                )
            }

            composable(
                route = Routes.BIRD_EDIT,
                arguments = listOf(navArgument("birdId") { type = NavType.StringType })
            ) { entry ->
                val birdId = entry.arguments?.getString("birdId") ?: ""
                val existing = state.birds.firstOrNull { it.id == birdId }
                BirdEditScreen(
                    existingBird = existing,
                    onSave = { bird ->
                        viewModel.saveBird(bird, isNew = false) {
                            navController.popBackStack()
                        }
                    },
                    onCancel = { navController.popBackStack() }
                )
            }

            composable(Routes.REMINDERS) {
                RemindersScreen(
                    state = state,
                    onDoneOccurrence = { viewModel.markOccurrenceDone(it) },
                    onSnoozeOccurrence = { occ, mins -> viewModel.snoozeOccurrence(occ, mins) },
                    onAddReminder = { navController.navigate(Routes.REMINDER_NEW) },
                    onEditReminder = { id -> navController.navigate(Routes.reminderEdit(id)) },
                    onToggleActive = { viewModel.toggleReminderActive(it) },
                    onDeleteReminder = { viewModel.deleteReminder(it) },
                    onUpgradeClick = { navController.navigate(Routes.PREMIUM) }
                )
            }

            composable(Routes.REMINDER_NEW) {
                ReminderEditScreen(
                    existing = null,
                    birds = state.birds,
                    defaultBirdId = state.selectedBird?.id,
                    onSave = { rem -> viewModel.saveReminder(rem) { navController.popBackStack() } },
                    onCancel = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.REMINDER_EDIT,
                arguments = listOf(navArgument("reminderId") { type = NavType.StringType })
            ) { entry ->
                val remId = entry.arguments?.getString("reminderId") ?: ""
                val existing = state.reminders.firstOrNull { it.id == remId }
                ReminderEditScreen(
                    existing = existing,
                    birds = state.birds,
                    defaultBirdId = state.selectedBird?.id,
                    onSave = { rem -> viewModel.saveReminder(rem) { navController.popBackStack() } },
                    onCancel = { navController.popBackStack() }
                )
            }

            composable(Routes.GUIDES) {
                GuidesHubScreen(
                    onOpenMagazine = { navController.navigate(Routes.MAGAZINE) },
                    onOpenSpecies = { navController.navigate(Routes.SPECIES_LIST) },
                    onOpenFoods = { navController.navigate(Routes.FOODS) },
                    onOpenHazards = { navController.navigate(Routes.HAZARDS) },
                    onOpenHealthHub = { navController.navigate(Routes.HEALTH) }
                )
            }

            composable(Routes.MAGAZINE) {
                MagazineScreen(
                    magazineState = magazineState,
                    bookmarkedArticles = bookmarkedArticles,
                    readArticleIds = readArticleIds,
                    archivedEditions = archivedEditions,
                    selectedArchiveDateISO = selectedArchiveDateISO,
                    archiveSheetRequestTick = archiveSheetRequestTick,
                    onRefreshToday = {
                        viewModel.loadDailyMagazine(topicHintFa = null, forceRefresh = true)
                    },
                    onOpenArticle = { article ->
                        viewModel.markMagazineArticleRead(article.id)
                        navController.navigate(Routes.magazineDetail(article.id))
                    },
                    onToggleBookmark = { article ->
                        viewModel.toggleMagazineBookmark(article)
                    },
                    onSelectArchiveEdition = { dateISO ->
                        viewModel.selectArchivedMagazineEdition(dateISO)
                    }
                )
            }

            composable(
                route = Routes.MAGAZINE_DETAIL,
                arguments = listOf(navArgument("articleId") { type = NavType.StringType })
            ) { entry ->
                val rawId = entry.arguments?.getString("articleId").orEmpty()
                val decodedId = android.net.Uri.decode(rawId)
                val article = remember(decodedId, magazineState, bookmarkedArticles, archivedEditions) {
                    viewModel.findMagazineArticleById(decodedId)
                }
                val isBookmarked = article != null && bookmarkedArticles.any { it.id == article.id }
                MagazineArticleDetailScreen(
                    article = article,
                    isBookmarked = isBookmarked,
                    onToggleBookmark = { viewModel.toggleMagazineBookmark(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SPECIES_LIST) {
                SpeciesListScreen(
                    isPremium = state.settings.isPremium,
                    onSelectSpecies = { id -> navController.navigate(Routes.speciesDetail(id)) },
                    onUpgradeClick = { navController.navigate(Routes.PREMIUM) }
                )
            }

            composable(
                route = Routes.SPECIES_DETAIL,
                arguments = listOf(navArgument("speciesId") { type = NavType.StringType })
            ) { entry ->
                val spId = entry.arguments?.getString("speciesId") ?: ""
                SpeciesDetailScreen(
                    speciesId = spId,
                    isPremium = state.settings.isPremium,
                    onUpgradeClick = { navController.navigate(Routes.PREMIUM) }
                )
            }

            composable(Routes.FOODS) {
                FoodsScreen(
                    isPremium = state.settings.isPremium,
                    onUpgradeClick = { navController.navigate(Routes.PREMIUM) }
                )
            }

            composable(Routes.HAZARDS) {
                HouseholdHazardsScreen()
            }

            composable(Routes.HEALTH) {
                val pendingOrders = state.selectedBird?.let { sb ->
                    state.vetOrders.count { it.birdId == sb.id && !it.completed }
                } ?: 0
                HealthHubScreen(
                    selectedBird = state.selectedBird,
                    pendingVetOrdersCount = pendingOrders,
                    onOpenIllness = { navController.navigate(Routes.ILLNESS) },
                    onOpenFirstAid = { navController.navigate(Routes.FIRST_AID) },
                    onOpenVetVisits = { id -> navController.navigate(Routes.vetVisits(id)) },
                    onOpenVetOrders = { id -> navController.navigate(Routes.vetOrders(id)) },
                    onOpenMeds = { id -> navController.navigate(Routes.medications(id)) },
                    onOpenReports = { id -> navController.navigate(Routes.reports(id)) }
                )
            }

            composable(Routes.ILLNESS) { IllnessChecklistScreen() }
            composable(Routes.FIRST_AID) { FirstAidScreen() }

            composable(
                route = Routes.VET_VISITS,
                arguments = listOf(navArgument("birdId") { type = NavType.StringType })
            ) { entry ->
                val birdId = entry.arguments?.getString("birdId") ?: ""
                VetVisitsScreen(
                    birdId = birdId,
                    state = state,
                    onSaveVisit = { visit, autoFollowUp, createOrderLines ->
                        viewModel.saveVetVisit(visit, autoFollowUp, createOrderLines)
                    },
                    onDeleteVisit = { viewModel.deleteVetVisit(it) },
                    onOpenVetOrders = { navController.navigate(Routes.vetOrders(birdId)) }
                )
            }

            composable(
                route = Routes.VET_ORDERS,
                arguments = listOf(navArgument("birdId") { type = NavType.StringType })
            ) { entry ->
                val birdId = entry.arguments?.getString("birdId") ?: ""
                VetOrdersScreen(
                    birdId = birdId,
                    state = state,
                    onSaveOrder = { viewModel.saveVetOrder(it) },
                    onToggleCompleted = { viewModel.toggleVetOrderCompleted(it) },
                    onDeleteOrder = { viewModel.deleteVetOrder(it) }
                )
            }

            composable(
                route = Routes.MEDICATIONS,
                arguments = listOf(navArgument("birdId") { type = NavType.StringType })
            ) { entry ->
                val birdId = entry.arguments?.getString("birdId") ?: ""
                MedicationsScreen(
                    birdId = birdId,
                    state = state,
                    onSaveMed = { viewModel.saveMedication(it) },
                    onDeleteMed = { viewModel.deleteMedication(it) }
                )
            }

            composable(
                route = Routes.TRAINING,
                arguments = listOf(navArgument("birdId") { type = NavType.StringType })
            ) { entry ->
                val birdId = entry.arguments?.getString("birdId") ?: ""
                val bird = state.birds.firstOrNull { it.id == birdId } ?: state.selectedBird
                if (bird != null) {
                    TrainingScreen(
                        bird = bird,
                        state = state,
                        onSaveSession = { viewModel.saveTrainingSession(it) },
                        onDeleteSession = { viewModel.deleteTrainingSession(it) },
                        onSaveVocab = { viewModel.saveVocabulary(it) },
                        onDeleteVocab = { viewModel.deleteVocabulary(it) }
                    )
                } else {
                    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        EmptyStateCard("پرنده‌ای انتخاب نشده", "ابتدا یک پرنده اضافه کنید.")
                    }
                }
            }

            composable(
                route = Routes.BREEDING,
                arguments = listOf(navArgument("birdId") { type = NavType.StringType })
            ) { entry ->
                val birdId = entry.arguments?.getString("birdId") ?: ""
                val bird = state.birds.firstOrNull { it.id == birdId } ?: state.selectedBird
                if (bird != null) {
                    BreedingScreen(
                        bird = bird,
                        state = state,
                        onSaveEvent = { viewModel.saveBreedingEvent(it) },
                        onDeleteEvent = { viewModel.deleteBreedingEvent(it) },
                        onUpgradeClick = { navController.navigate(Routes.PREMIUM) }
                    )
                }
            }

            composable(
                route = Routes.REPORTS,
                arguments = listOf(navArgument("birdId") { type = NavType.StringType; nullable = true; defaultValue = null })
            ) { entry ->
                val bId = entry.arguments?.getString("birdId")
                ReportsScreen(
                    state = state,
                    viewModel = viewModel,
                    initialBirdId = bId,
                    onUpgradeClick = { navController.navigate(Routes.PREMIUM) }
                )
            }

            composable(Routes.MORE) {
                MoreScreen(
                    selectedBirdId = state.selectedBird?.id,
                    isPremium = state.settings.isPremium,
                    onOpenTraining = { id -> navController.navigate(Routes.training(id)) },
                    onOpenBreeding = { id -> navController.navigate(Routes.breeding(id)) },
                    onOpenReports = { navController.navigate(Routes.reports()) },
                    onOpenPremium = { navController.navigate(Routes.PREMIUM) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }

            composable(Routes.PREMIUM) {
                PremiumScreen(
                    isPremium = state.settings.isPremium,
                    onPurchaseClick = { viewModel.triggerPurchasePremium() }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    state = state,
                    viewModel = viewModel,
                    onOpenReports = { navController.navigate(Routes.reports()) }
                )
            }
        }
    }
}

private fun screenTitleFor(route: String?): String = when {
    route == Routes.HOME -> "طوطی‌یار"
    route == Routes.BIRDS -> "پرنده‌های من"
    route == Routes.BIRD_NEW -> "افزودن پرنده"
    route?.startsWith("birds/detail") == true -> "پروفایل پرنده"
    route?.startsWith("birds/edit") == true -> "ویرایش پرنده"
    route == Routes.REMINDERS -> "یادآورها"
    route == Routes.REMINDER_NEW -> "یادآور جدید"
    route?.startsWith("reminders/edit") == true -> "ویرایش یادآور"
    route == Routes.GUIDES -> "راهنما و تغذیه"
    route == Routes.SPECIES_LIST -> "راهنمای گونه‌ها"
    route?.startsWith("species/") == true -> "مشخصات گونه"
    route == Routes.FOODS -> "خوراکی‌های مجاز و سمی"
    route == Routes.HAZARDS -> "خطرات خانگی"
    route == Routes.HEALTH -> "سلامت و اورژانس"
    route == Routes.ILLNESS -> "علائم بیماری"
    route == Routes.FIRST_AID -> "کمک‌های اولیه"
    route?.startsWith("health/vet_orders") == true -> "توصیه‌ها و دستورات دامپزشک"
    route?.startsWith("health/vet") == true -> "ویزیت‌های دامپزشک"
    route?.startsWith("health/meds") == true -> "داروها و مکمل‌ها"
    route?.startsWith("training") == true -> "آموزش و سخن‌گویی"
    route?.startsWith("breeding") == true -> "تولیدمثل"
    route?.startsWith("reports") == true -> "گزارش و پشتیبان"
    route == Routes.MORE -> "بیشتر"
    route == Routes.PREMIUM -> "طوطی‌یار ویژه"
    route == Routes.SETTINGS -> "تنظیمات"
    route == Routes.MAGAZINE -> "مجله طوطی‌یار"
    route?.startsWith("magazine/article") == true -> "مجله طوطی‌یار"
    else -> "طوطی‌یار"
}
