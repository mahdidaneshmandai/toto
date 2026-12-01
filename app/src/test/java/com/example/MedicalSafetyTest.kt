package com.example

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.ParrotDatabase
import com.example.data.db.ParrotRepository
import com.example.data.db.SettingsDataStore
import com.example.data.model.AppSettings
import com.example.data.model.Bird
import com.example.data.model.Gender
import com.example.domain.usecase.SettingsPremiumUseCase
import com.example.security.IntegrityStatus
import com.example.security.IntegrityReport
import com.example.ui.components.ExistingUserDisclaimerDialog
import com.example.ui.screens.*
import com.example.ui.theme.ParrotYarTheme
import com.example.ui.viewmodel.ParrotUiState
import com.example.util.JalaliUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class MedicalSafetyTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var db: ParrotDatabase
    private lateinit var repository: ParrotRepository

    private val sampleBird = Bird(
        id = "b1",
        name = "کیوی",
        speciesId = "cockatiel",
        gender = Gender.MALE
    )

    private val sampleState = ParrotUiState(
        isLoading = false,
        birds = listOf(sampleBird),
        selectedBird = sampleBird,
        settings = AppSettings(onboardingDone = true, medicalDisclaimerAccepted = true)
    )

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, ParrotDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ParrotRepository(db.parrotDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun vetDisclaimerBannerShownAtTopWithoutScrollingOnAllHealthAndGuideScreens() {
        var screenIndex by mutableStateOf(0)
        composeRule.setContent {
            ParrotYarTheme {
                when (screenIndex) {
                    0 -> HealthHubScreen(
                        selectedBird = sampleBird,
                        onOpenIllness = {},
                        onOpenFirstAid = {},
                        onOpenVetVisits = {},
                        onOpenVetOrders = {},
                        onOpenMeds = {},
                        onOpenReports = {}
                    )
                    1 -> IllnessChecklistScreen()
                    2 -> FirstAidScreen()
                    3 -> VetVisitsScreen(
                        birdId = sampleBird.id,
                        state = sampleState,
                        onSaveVisit = { _, _, _ -> },
                        onDeleteVisit = {}
                    )
                    4 -> VetOrdersScreen(
                        birdId = sampleBird.id,
                        state = sampleState,
                        onSaveOrder = {},
                        onToggleCompleted = {},
                        onDeleteOrder = {}
                    )
                    5 -> MedicationsScreen(
                        birdId = sampleBird.id,
                        state = sampleState,
                        onSaveMed = {},
                        onDeleteMed = {}
                    )
                    6 -> GuidesHubScreen(
                        onOpenMagazine = {},
                        onOpenSpecies = {},
                        onOpenFoods = {},
                        onOpenHazards = {},
                        onOpenHealthHub = {}
                    )
                    7 -> SpeciesListScreen(
                        isPremium = true,
                        onSelectSpecies = {},
                        onUpgradeClick = {}
                    )
                    8 -> SpeciesDetailScreen(
                        speciesId = "cockatiel",
                        isPremium = true,
                        onUpgradeClick = {}
                    )
                    9 -> FoodsScreen(
                        isPremium = true,
                        onUpgradeClick = {}
                    )
                    10 -> HouseholdHazardsScreen()
                    11 -> WeightTabContent(
                        bird = sampleBird,
                        state = sampleState,
                        onSaveWeight = { _, _ -> },
                        onDeleteWeight = {},
                        onUpgradeClick = {}
                    )
                    12 -> CareLogTabContent(
                        bird = sampleBird,
                        state = sampleState,
                        streakDays = 2,
                        onToggleCare = { _, _, _ -> },
                        onSaveDetails = { _, _, _, _, _ -> }
                    )
                    13 -> BirdDetailScreen(
                        birdId = sampleBird.id,
                        initialTab = 3,
                        state = sampleState,
                        streakDays = 2,
                        onDeleteBird = {},
                        onSaveWeight = { _, _ -> },
                        onDeleteWeight = {},
                        onToggleCare = { _, _, _ -> },
                        onSaveCareDetails = { _, _, _, _, _ -> },
                        onSaveSession = {},
                        onDeleteSession = {},
                        onSaveVocab = {},
                        onDeleteVocab = {},
                        onSaveBreedingEvent = {},
                        onDeleteBreedingEvent = {},
                        onEditBird = {},
                        onBirdDeleted = {},
                        onNavigateToVetVisits = {},
                        onNavigateToVetOrders = {},
                        onNavigateToMedications = {},
                        onNavigateToIllness = {},
                        onNavigateToTraining = {},
                        onNavigateToBreeding = {},
                        onNavigateToReport = {},
                        onUpgradeClick = {}
                    )
                    else -> ScientificSourcesScreen()
                }
            }
        }

        val expectedStandardText = app.getString(R.string.vet_disclaimer_standard)
        val expectedEmergencyText = app.getString(R.string.vet_disclaimer_emergency)

        for (index in 0..14) {
            composeRule.runOnIdle { screenIndex = index }
            composeRule.waitForIdle()
            if (index == 2) {
                composeRule.onNodeWithTag("vet_disclaimer_emergency_banner").assertIsDisplayed()
                composeRule.onNodeWithText(expectedEmergencyText).assertIsDisplayed()
            } else {
                composeRule.onNodeWithTag("vet_disclaimer_banner").assertIsDisplayed()
                composeRule.onNodeWithText(expectedStandardText).assertIsDisplayed()
            }
        }
    }

    @Test
    fun onboardingRequiresMedicalDisclaimerCheckboxAndConsentFlagPersistsInDataStore() = runTest {
        val store = SettingsDataStore(app)
        store.setOnboardingDone(false)
        store.setMedicalDisclaimerAccepted(false)

        val initial = store.settingsFlow.first()
        assertFalse(initial.medicalDisclaimerAccepted)

        var demoClicked = false
        var addBirdClicked = false
        composeRule.setContent {
            ParrotYarTheme {
                OnboardingScreen(
                    onAddFirstBird = { addBirdClicked = true },
                    onLoadDemoData = { demoClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("onboarding_demo_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("onboarding_consent_checkbox").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("onboarding_demo_btn").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertTrue(demoClicked)

        // عبور به آخرین اسلاید و بررسی فعال شدن افزودن اولین پرنده پس از تایید چک‌باکس
        composeRule.onNodeWithTag("onboarding_next_btn").performClick()
        composeRule.onNodeWithTag("onboarding_next_btn").performClick()
        composeRule.onNodeWithTag("onboarding_add_bird_btn").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertTrue(addBirdClicked)

        // ثبت رضایت در DataStore از طریق UseCase
        val useCase = SettingsPremiumUseCase(app, repository, store, isDebugBuild = false)
        useCase.acceptMedicalDisclaimer()
        assertTrue(store.settingsFlow.first().medicalDisclaimerAccepted)
    }

    @Test
    fun existingUserMigrationDialogShowsOnceUntilAccepted() = runTest {
        val store = SettingsDataStore(app)
        store.setOnboardingDone(true)
        store.setMedicalDisclaimerAccepted(false)
        val useCase = SettingsPremiumUseCase(app, repository, store, isDebugBuild = false)

        val preMigration = store.settingsFlow.first()
        assertTrue(preMigration.onboardingDone)
        assertFalse(preMigration.medicalDisclaimerAccepted)

        composeRule.setContent {
            ParrotYarTheme {
                var accepted by remember { mutableStateOf(preMigration.medicalDisclaimerAccepted) }
                if (preMigration.onboardingDone && !accepted) {
                    ExistingUserDisclaimerDialog(
                        onAccept = { accepted = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("existing_user_disclaimer_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("migration_consent_confirm_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("migration_consent_checkbox").performClick()
        composeRule.onNodeWithTag("migration_consent_confirm_btn").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("existing_user_disclaimer_dialog").assertDoesNotExist()

        useCase.acceptMedicalDisclaimer()
        assertTrue(store.settingsFlow.first().medicalDisclaimerAccepted)
    }

    @Test
    fun settingsEntryOpensMedicalDisclaimerAndSourcesScreen() {
        var openedSources = false
        composeRule.setContent {
            ParrotYarTheme {
                SettingsScreen(
                    state = sampleState,
                    integrity = IntegrityReport(
                        allowed = true,
                        status = IntegrityStatus.VERIFIED,
                        installerPackage = null,
                        installerLabelFa = "آزمایشی",
                        certSha256 = null,
                        threats = emptyList()
                    ),
                    onSetDarkMode = {},
                    onSetNotificationsEnabled = {},
                    onShowMessage = {},
                    onLoadDemoData = {},
                    onClearDemoData = {},
                    onToggleDevPremium = {},
                    onOpenReports = {},
                    onOpenBatteryGuide = {},
                    onOpenMedicalSources = { openedSources = true }
                )
            }
        }
        composeRule.onNodeWithTag("settings_medical_sources_row").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(openedSources)
    }

    @Test
    fun demoSeedMedicationUsesVetOnlyDoseGuidance() = runTest {
        com.example.domain.service.SeedService.loadDemoData(repository)
        val meds = repository.getAllSnapshot().medications
        assertTrue(meds.isNotEmpty())
        val expected = app.getString(R.string.medication_dose_vet_only)
        meds.forEach { med ->
            assertEquals(expected, med.dose)
            assertFalse(med.dose.orEmpty().contains("قطره"))
            assertFalse(med.dose.orEmpty().contains("سی‌سی"))
        }
    }
}
