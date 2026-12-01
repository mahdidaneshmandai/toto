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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.R
import com.example.data.staticdata.SpeciesData
import com.example.ui.components.BirdSwitcherChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExistingUserDisclaimerDialog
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
    const val BATTERY_GUIDE = "settings/battery_guide"
    const val SCIENTIFIC_SOURCES = "guides/sources"
    const val MAGAZINE = "magazine"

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

    if (state.settings.onboardingDone && !state.settings.medicalDisclaimerAccepted) {
        ExistingUserDisclaimerDialog(
            onAccept = { viewModel.settingsActions.acceptMedicalDisclaimer() }
        )
    }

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
                            IconButton(onClick = { navController.safePopBackStack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "بازگشت"
                                )
                            }
                        }
                    },
                    actions = {
                        if (currentRoute == Routes.MAGAZINE) {
                            IconButton(
                                onClick = { viewModel.loadDailyMagazine(forceRefresh = true) },
                                enabled = magazineState !is com.example.ai.MagazineUiState.Loading,
                                modifier = Modifier.testTag("magazine_refresh_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "به‌روزرسانی مجله"
                                )
                            }
                        } else if (state.birds.isNotEmpty() || showBottomBar) {
                            BirdSwitcherChip(
                                birds = state.birds,
                                selectedBird = state.selectedBird,
                                onSelectBird = { viewModel.birdActions.selectBird(it) },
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
                                    popUpTo(Routes.HOME) {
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
                        viewModel.settingsActions.completeOnboarding()
                        navController.navigate(Routes.BIRD_NEW) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    },
                    onLoadDemoData = {
                        viewModel.birdActions.loadDemoData(finishOnboarding = true)
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.HOME) {
                HomeScreen(
                    state = state,
                    streakDays = state.selectedBird?.let { viewModel.careActions.computeCareStreak(it.id) } ?: 0,
                    magazineState = magazineState,
                    onToggleCare = { bId, d, t -> viewModel.careActions.toggleCareLog(bId, d, t) },
                    onQuickSaveWeight = { entry, replaceId -> viewModel.careActions.saveWeight(entry, replaceId) },
                    onToggleVetOrder = { order -> viewModel.careActions.toggleVetOrderCompleted(order) },
                    onDoneOccurrence = { viewModel.reminderActions.markOccurrenceDone(it) },
                    onSnoozeOccurrence = { occ, mins -> viewModel.reminderActions.snoozeOccurrence(occ, mins) },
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
                    onLoadDemoData = { viewModel.birdActions.loadDemoData(finishOnboarding = true) }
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
                var isSaving by remember { mutableStateOf(false) }
                BirdEditScreen(
                    existingBird = null,
                    isSaving = isSaving,
                    onSave = { bird ->
                        if (!isSaving) {
                            isSaving = true
                            viewModel.birdActions.saveBird(
                                bird = bird,
                                isNew = true,
                                onComplete = { isSaving = false }
                            ) { savedId ->
                                navController.navigate(Routes.birdDetail(savedId)) {
                                    popUpTo(Routes.HOME)
                                }
                            }
                        }
                    },
                    onCancel = {
                        if (!navController.safePopBackStack()) {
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
                    streakDays = viewModel.careActions.computeCareStreak(birdId),
                    onDeleteBird = { viewModel.birdActions.deleteBird(it) },
                    onSaveWeight = { entryWeight, replaceId -> viewModel.careActions.saveWeight(entryWeight, replaceId) },
                    onDeleteWeight = { viewModel.careActions.deleteWeight(it) },
                    onToggleCare = { bId, date, type -> viewModel.careActions.toggleCareLog(bId, date, type) },
                    onSaveCareDetails = { bId, date, type, note, photo ->
                        viewModel.careActions.saveCareLogWithDetails(bId, date, type, note, photo)
                    },
                    onSaveSession = { viewModel.careActions.saveTrainingSession(it) },
                    onDeleteSession = { viewModel.careActions.deleteTrainingSession(it) },
                    onSaveVocab = { viewModel.careActions.saveVocabulary(it) },
                    onDeleteVocab = { viewModel.careActions.deleteVocabulary(it) },
                    onSaveBreedingEvent = { viewModel.careActions.saveBreedingEvent(it) },
                    onDeleteBreedingEvent = { viewModel.careActions.deleteBreedingEvent(it) },
                    onEditBird = { id -> navController.navigate(Routes.birdEdit(id)) },
                    onBirdDeleted = { navController.safePopBackStack() },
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
                var isSaving by remember { mutableStateOf(false) }
                BirdEditScreen(
                    existingBird = existing,
                    isSaving = isSaving,
                    onSave = { bird ->
                        if (!isSaving) {
                            isSaving = true
                            viewModel.birdActions.saveBird(
                                bird = bird,
                                isNew = false,
                                onComplete = { isSaving = false }
                            ) {
                                navController.safePopBackStack()
                            }
                        }
                    },
                    onCancel = { navController.safePopBackStack() }
                )
            }

            composable(Routes.REMINDERS) {
                RemindersScreen(
                    state = state,
                    onDoneOccurrence = { viewModel.reminderActions.markOccurrenceDone(it) },
                    onSnoozeOccurrence = { occ, mins -> viewModel.reminderActions.snoozeOccurrence(occ, mins) },
                    onAddReminder = { navController.navigate(Routes.REMINDER_NEW) },
                    onEditReminder = { id -> navController.navigate(Routes.reminderEdit(id)) },
                    onToggleActive = { viewModel.reminderActions.toggleReminderActive(it) },
                    onDeleteReminder = { viewModel.reminderActions.deleteReminder(it) },
                    onUpgradeClick = { navController.navigate(Routes.PREMIUM) },
                    onEnableNotifications = { viewModel.settingsActions.setNotificationsEnabled(true) },
                    onOpenBatteryGuide = { navController.navigate(Routes.BATTERY_GUIDE) }
                )
            }

            composable(Routes.REMINDER_NEW) {
                var isSaving by remember { mutableStateOf(false) }
                ReminderEditScreen(
                    existing = null,
                    birds = state.birds,
                    defaultBirdId = state.selectedBird?.id,
                    isSaving = isSaving,
                    onSave = { rem ->
                        if (!isSaving) {
                            isSaving = true
                            viewModel.reminderActions.saveReminder(
                                reminder = rem,
                                onComplete = { isSaving = false }
                            ) {
                                navController.safePopBackStack()
                            }
                        }
                    },
                    onCancel = { navController.safePopBackStack() }
                )
            }

            composable(
                route = Routes.REMINDER_EDIT,
                arguments = listOf(navArgument("reminderId") { type = NavType.StringType })
            ) { entry ->
                val remId = entry.arguments?.getString("reminderId") ?: ""
                val existing = state.reminders.firstOrNull { it.id == remId }
                var isSaving by remember { mutableStateOf(false) }
                ReminderEditScreen(
                    existing = existing,
                    birds = state.birds,
                    defaultBirdId = state.selectedBird?.id,
                    isSaving = isSaving,
                    onSave = { rem ->
                        if (!isSaving) {
                            isSaving = true
                            viewModel.reminderActions.saveReminder(
                                reminder = rem,
                                onComplete = { isSaving = false }
                            ) {
                                navController.safePopBackStack()
                            }
                        }
                    },
                    onCancel = { navController.safePopBackStack() }
                )
            }

            composable(Routes.GUIDES) {
                GuidesHubScreen(
                    onOpenMagazine = { navController.navigate(Routes.MAGAZINE) },
                    onOpenSpecies = { navController.navigate(Routes.SPECIES_LIST) },
                    onOpenFoods = { navController.navigate(Routes.FOODS) },
                    onOpenHazards = { navController.navigate(Routes.HAZARDS) },
                    onOpenHealthHub = { navController.navigate(Routes.HEALTH) },
                    onOpenScientificSources = { navController.navigate(Routes.SCIENTIFIC_SOURCES) }
                )
            }

            composable(Routes.SCIENTIFIC_SOURCES) {
                ScientificSourcesScreen()
            }

            composable(Routes.MAGAZINE) {
                MagazineScreen(
                    magazineState = magazineState,
                    onRefresh = { forceRefresh ->
                        viewModel.loadDailyMagazine(forceRefresh = forceRefresh)
                    }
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
                    onOpenReports = { id -> navController.navigate(Routes.reports(id)) },
                    onOpenScientificSources = { navController.navigate(Routes.SCIENTIFIC_SOURCES) }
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
                        viewModel.careActions.saveVetVisit(visit, autoFollowUp, createOrderLines)
                    },
                    onDeleteVisit = { viewModel.careActions.deleteVetVisit(it) },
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
                    onSaveOrder = { viewModel.careActions.saveVetOrder(it) },
                    onToggleCompleted = { viewModel.careActions.toggleVetOrderCompleted(it) },
                    onDeleteOrder = { viewModel.careActions.deleteVetOrder(it) }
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
                    onSaveMed = { viewModel.careActions.saveMedication(it) },
                    onDeleteMed = { viewModel.careActions.deleteMedication(it) }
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
                        onSaveSession = { viewModel.careActions.saveTrainingSession(it) },
                        onDeleteSession = { viewModel.careActions.deleteTrainingSession(it) },
                        onSaveVocab = { viewModel.careActions.saveVocabulary(it) },
                        onDeleteVocab = { viewModel.careActions.deleteVocabulary(it) }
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
                        onSaveEvent = { viewModel.careActions.saveBreedingEvent(it) },
                        onDeleteEvent = { viewModel.careActions.deleteBreedingEvent(it) },
                        onUpgradeClick = { navController.navigate(Routes.PREMIUM) }
                    )
                } else {
                    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        EmptyStateCard("پرنده‌ای انتخاب نشده", "ابتدا یک پرنده اضافه کنید.")
                    }
                }
            }

            composable(
                route = Routes.REPORTS,
                arguments = listOf(navArgument("birdId") { type = NavType.StringType; nullable = true; defaultValue = null })
            ) { entry ->
                val bId = entry.arguments?.getString("birdId")
                ReportsScreen(
                    state = state,
                    initialBirdId = bId,
                    onPrintBirdReport = { ctx, bird -> viewModel.settingsActions.printBirdReport(ctx, bird) },
                    onBuildBackupZipBytes = { viewModel.settingsActions.buildBackupZipBytes() },
                    onRestoreBackupBytes = { bytes -> viewModel.settingsActions.restoreFromBackupBytes(bytes) },
                    onShowMessage = { viewModel.showToast(it) },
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
                val billingState by viewModel.billingState.collectAsStateWithLifecycle()
                PremiumScreen(
                    isPremium = state.settings.isPremium,
                    billingState = billingState,
                    onAppear = { viewModel.refreshPremiumCatalog() },
                    onPurchaseClick = { registry -> viewModel.purchasePremium(registry) },
                    onRestoreClick = { viewModel.restorePurchases(isUserTriggered = true) }
                )
            }

            composable(Routes.SETTINGS) {
                val integrity by viewModel.integrityReport.collectAsStateWithLifecycle()
                SettingsScreen(
                    state = state,
                    integrity = integrity,
                    onSetDarkMode = { viewModel.settingsActions.setDarkMode(it) },
                    onSetNotificationsEnabled = { viewModel.settingsActions.setNotificationsEnabled(it) },
                    onShowMessage = { viewModel.showToast(it) },
                    onLoadDemoData = { viewModel.birdActions.loadDemoData(finishOnboarding = false) },
                    onClearDemoData = { viewModel.birdActions.clearDemoData() },
                    onToggleDevPremium = { viewModel.settingsActions.toggleDevPremium() },
                    onOpenReports = { navController.navigate(Routes.reports()) },
                    onOpenBatteryGuide = { navController.navigate(Routes.BATTERY_GUIDE) },
                    onOpenMedicalSources = { navController.navigate(Routes.SCIENTIFIC_SOURCES) }
                )
            }

            composable(Routes.BATTERY_GUIDE) {
                BatteryGuideScreen()
            }
        }
    }
}

private fun NavHostController.safePopBackStack(): Boolean {
    val state = currentBackStackEntry?.lifecycle?.currentState
    return if (state != null && state.isAtLeast(Lifecycle.State.RESUMED)) {
        popBackStack()
    } else {
        false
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
    route == Routes.BATTERY_GUIDE -> "راهنمای تنظیمات باتری"
    route == Routes.SCIENTIFIC_SOURCES -> "هشدار پزشکی و منابع"
    route == Routes.MAGAZINE -> "مجله طوطی‌یار"
    else -> "طوطی‌یار"
}
