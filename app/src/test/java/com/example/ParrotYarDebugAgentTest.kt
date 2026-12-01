package com.example

import android.content.Context
import android.util.Base64
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.ParrotDatabase
import com.example.data.db.ParrotRepository
import com.example.data.model.*
import com.example.domain.service.BackupService
import com.example.domain.service.ReportService
import com.example.domain.service.SeedService
import com.example.security.InputSanitizer
import com.example.security.IntegrityStatus
import com.example.security.SecureVault
import com.example.security.SecurityIntegrityManager
import com.example.security.StoreLicenseVerifier
import com.example.util.JalaliUtils
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.KeyPairGenerator
import java.security.Signature

// ایجنت دیباگر و تست جامع رگرسیون: دیتابیس Room، مهاجرت، پشتیبان‌گیری، گزارش دامپزشک و لایه‌های امنیتی
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ParrotYarDebugAgentTest {

    private lateinit var context: Context
    private lateinit var db: ParrotDatabase
    private lateinit var repository: ParrotRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ParrotDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ParrotRepository(db.parrotDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun roomDatabaseV2CrudCascadeAndDemoClearWorkCleanly() = runTest {
        val birdId = SeedService.loadDemoData(repository)
        val snapBefore = repository.getAllSnapshot()
        assertEquals(2, snapBefore.birds.size)
        assertTrue(snapBefore.vetVisits.isNotEmpty())
        assertTrue(snapBefore.vetOrders.isNotEmpty())

        val extraVisit = VetVisit(
            id = "custom_visit_1",
            birdId = birdId,
            date = JalaliUtils.todayISO(),
            clinic = "کلینیک پرندگان زینتی",
            vetName = "دکتر کریمی",
            clinicPhone = "02188776655",
            weightAtVisitGrams = 92.5,
            reason = "چکاپ دوره‌ای",
            testsPerformed = "آزمایش مدفوع",
            diagnosis = "سالم",
            treatment = "ادامه رژیم پلت",
            vetOrders = "تامین رطوبت ۴۵٪",
            nextVisitDate = JalaliUtils.addDaysISO(JalaliUtils.todayISO(), 180)
        )
        repository.upsertVetVisit(extraVisit)
        repository.upsertVetOrder(
            VetOrder(
                id = "custom_order_1",
                birdId = birdId,
                visitId = extraVisit.id,
                instruction = "مصرف مکمل طبق دستور",
                category = VetOrderCategory.DIET,
                completed = false
            )
        )

        val snapWithCustom = repository.getAllSnapshot()
        val fetchedVisit = snapWithCustom.vetVisits.firstOrNull { it.id == "custom_visit_1" }
        assertNotNull(fetchedVisit)
        assertEquals("دکتر کریمی", fetchedVisit?.vetName)
        assertEquals(92.5, fetchedVisit?.weightAtVisitGrams ?: 0.0, 0.01)
        assertTrue(snapWithCustom.vetOrders.any { it.id == "custom_order_1" })

        // ایجاد پرنده اختصاصی کاربر همراه با دستور دامپزشک
        repository.upsertBird(Bird("custom_bird_1", "طلا", "budgie", Gender.FEMALE))
        repository.upsertVetOrder(
            VetOrder("custom_order_2", "custom_bird_1", null, "قرنطینه ۷ روزه", VetOrderCategory.ENVIRONMENT)
        )

        // پاک کردن داده‌های نمونه با FK CASCADE فقط داده‌های demo_ را حذف می‌کند و داده‌های کاربر باقی می‌مانند
        repository.clearDemoData()
        val afterClearDemo = repository.getAllSnapshot()
        assertTrue(afterClearDemo.birds.none { it.id.startsWith("demo_") })
        assertTrue(afterClearDemo.birds.any { it.id == "custom_bird_1" })
        assertTrue(afterClearDemo.vetOrders.any { it.id == "custom_order_2" })

        // حذف آبشاری پرنده کاربر، تمام رکوردهای وابسته آن را پاک می‌کند
        repository.deleteBirdCascade("custom_bird_1")
        val afterCascade = repository.getAllSnapshot()
        assertTrue(afterCascade.birds.none { it.id == "custom_bird_1" })
        assertTrue(afterCascade.vetOrders.none { it.birdId == "custom_bird_1" })
    }

    @Test
    fun roomMigration1To2UpgradesSchemaWithoutDataLoss() {
        val dbName = "migration_test_${System.nanoTime()}.db"
        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `vet_visits` (" +
                        "`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `date` TEXT NOT NULL, " +
                        "`clinic` TEXT, `reason` TEXT NOT NULL, `diagnosis` TEXT, " +
                        "`treatment` TEXT, `cost` INTEGER, `notes` TEXT, " +
                        "`nextVisitDate` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "INSERT INTO `vet_visits` (`id`, `birdId`, `date`, `clinic`, `reason`, `createdAt`) " +
                        "VALUES ('v1', 'b1', '2026-10-01', 'مطب دکتر', 'چکاپ', 1000)"
                )
            }
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        val rawDb = helper.writableDatabase
        ParrotDatabase.MIGRATION_1_2.migrate(rawDb)

        rawDb.query("SELECT id, vetName, clinicPhone, weightAtVisitGrams, testsPerformed, vetOrders FROM vet_visits WHERE id='v1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("v1", c.getString(0))
            assertTrue(c.isNull(1))
        }
        rawDb.execSQL(
            "INSERT INTO `vet_orders` (`id`, `birdId`, `visitId`, `instruction`, `category`, `dueDate`, `completed`, `createdAt`) " +
                "VALUES ('vo1', 'b1', 'v1', 'آزمایش مدفوع', 'LAB_TEST', NULL, 0, 2000)"
        )
        rawDb.query("SELECT instruction FROM vet_orders WHERE id='vo1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("آزمایش مدفوع", c.getString(0))
        }
        rawDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun backupServiceRoundTripV2SupportsV1AndRejectsInvalidPayloads() = runTest {
        SeedService.loadDemoData(repository)
        val exported = BackupService.exportJson(repository)
        assertTrue(exported.contains("\"version\": 2"))
        assertTrue(exported.contains("\"vetOrders\""))

        val parsed = BackupService.parseAndValidate(exported)
        assertTrue("Valid v2 backup should parse", parsed.isSuccess)
        val snap = parsed.getOrThrow()
        assertEquals(2, snap.birds.size)
        assertTrue(snap.vetOrders.isNotEmpty())
        assertTrue(snap.vetVisits.any { !it.vetName.isNullOrBlank() })

        // سازگاری رو به عقب با نسخه ۱ پشتیبان بدون جدول vetOrders
        val v1Json = """
            {
              "version": 1,
              "tables": {
                "birds": [{"id":"b1","name":"فندق","speciesId":"cockatiel","gender":"MALE","createdAt":1000}],
                "weights": [{"id":"w1","birdId":"b1","grams":90.0,"date":"2026-11-28","createdAt":1000}]
              }
            }
        """.trimIndent()
        val parsedV1 = BackupService.parseAndValidate(v1Json)
        assertTrue(parsedV1.isSuccess)
        assertEquals(1, parsedV1.getOrThrow().birds.size)
        assertTrue(parsedV1.getOrThrow().vetOrders.isEmpty())

        // رد کردن وزن غیرمجاز یا تاریخ نامعتبر یا JSON خراب
        val badWeightJson = """
            {
              "version": 2,
              "tables": {
                "birds": [{"id":"b1","name":"فندق","speciesId":"cockatiel"}],
                "weights": [{"id":"w1","birdId":"b1","grams":9500.0,"date":"2026-11-28"}]
              }
            }
        """.trimIndent()
        assertTrue(BackupService.parseAndValidate(badWeightJson).isFailure)

        val badDateJson = """
            {
              "version": 2,
              "tables": {
                "birds": [{"id":"b1","name":"فندق","speciesId":"cockatiel"}],
                "weights": [{"id":"w1","birdId":"b1","grams":95.0,"date":"not-a-date"}]
              }
            }
        """.trimIndent()
        assertTrue(BackupService.parseAndValidate(badDateJson).isFailure)
        assertTrue(BackupService.parseAndValidate("{corrupt").isFailure)
    }

    @Test
    fun reportServiceIncludesClinicalDetailsAndEscapesHtml() {
        val bird = Bird("b1", "کیوی <script>alert(1)</script>", "cockatiel", Gender.MALE)
        val visit = VetVisit(
            id = "v1",
            birdId = "b1",
            date = JalaliUtils.todayISO(),
            clinic = "کلینیک مهر",
            vetName = "دکتر راد",
            clinicPhone = "02144556677",
            weightAtVisitGrams = 94.0,
            reason = "چکاپ",
            testsPerformed = "آزمایش مدفوع",
            vetOrders = "افزایش پلت"
        )
        val order = VetOrder("vo1", "b1", "v1", "جدا کردن از دان روغنی <img src=x>", VetOrderCategory.DIET)
        val med = Medication("m1", "b1", "پروبیوتیک", "مقدار را فقط دامپزشک تعیین می‌کند", listOf(MedTimeSlot.MORNING), JalaliUtils.todayISO(), notes = "تکمیل دوره")
        val warnLog = CareLog("cl1", "b1", JalaliUtils.todayISO(), CareType.ABNORMAL_DROPPINGS, note = "تغییر رنگ")

        val html = ReportService.buildReportHtml(
            bird = bird,
            weights = listOf(WeightEntry("w1", "b1", 94.0, JalaliUtils.todayISO())),
            careLogs = listOf(warnLog),
            medications = listOf(med),
            vetVisits = listOf(visit),
            vetOrders = listOf(order)
        )

        assertFalse("Raw script tags must be escaped", html.contains("<script>"))
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"))
        assertTrue(html.contains("علائم هشدار مشاهده‌شده"))
        assertTrue(html.contains("توصیه‌ها و دستورات دامپزشک"))
        assertTrue(html.contains("دکتر راد"))
        assertTrue(html.contains("آزمایش مدفوع"))
        assertTrue(html.contains("تکمیل دوره"))
    }

    @Test
    fun securityIntegrityPolicyBlocksCracksSideloadAndTamperInRelease() {
        val expectedCert = "AABBCCDD11223344"

        // در بیلد دیباگ همیشه اجازه تست/پیش‌نمایش می‌دهد
        val devReport = SecurityIntegrityManager.evaluatePolicy(
            isDebugBuild = true,
            installerPackage = null,
            certSha256 = "DEAD",
            expectedReleaseCertSha256 = expectedCert,
            debuggableFlag = true,
            debuggerAttached = true,
            hasTamperApps = true,
            hasHookLibraries = true,
            hasSuBinary = true
        )
        assertTrue(devReport.allowed)

        // نصب از کافه‌بازار با گواهی منطبق و محیط پاک -> مجاز
        val bazaarClean = SecurityIntegrityManager.evaluatePolicy(
            isDebugBuild = false,
            installerPackage = StoreLicenseVerifier.BAZAAR_PACKAGE,
            certSha256 = expectedCert,
            expectedReleaseCertSha256 = expectedCert,
            debuggableFlag = false,
            debuggerAttached = false,
            hasTamperApps = false,
            hasHookLibraries = false,
            hasSuBinary = false
        )
        assertTrue(bazaarClean.allowed)
        assertEquals(IntegrityStatus.VERIFIED, bazaarClean.status)

        // نصب از مایکت -> مجاز
        val myketClean = SecurityIntegrityManager.evaluatePolicy(
            isDebugBuild = false,
            installerPackage = StoreLicenseVerifier.MYKET_PACKAGE,
            certSha256 = expectedCert,
            expectedReleaseCertSha256 = expectedCert,
            debuggableFlag = false,
            debuggerAttached = false,
            hasTamperApps = false,
            hasHookLibraries = false,
            hasSuBinary = false
        )
        assertTrue(myketClean.allowed)

        // ارسال مستقیم فایل APK بدون فروشگاه -> مسدود
        val sideload = SecurityIntegrityManager.evaluatePolicy(
            isDebugBuild = false,
            installerPackage = null,
            certSha256 = expectedCert,
            expectedReleaseCertSha256 = expectedCert,
            debuggableFlag = false,
            debuggerAttached = false,
            hasTamperApps = false,
            hasHookLibraries = false,
            hasSuBinary = false
        )
        assertFalse(sideload.allowed)
        assertEquals(IntegrityStatus.UNTRUSTED_INSTALLER, sideload.status)

        // امضای دستکاری‌شده (Re-sign APK) -> مسدود
        val reSigned = SecurityIntegrityManager.evaluatePolicy(
            isDebugBuild = false,
            installerPackage = StoreLicenseVerifier.BAZAAR_PACKAGE,
            certSha256 = "000011112222",
            expectedReleaseCertSha256 = expectedCert,
            debuggableFlag = false,
            debuggerAttached = false,
            hasTamperApps = false,
            hasHookLibraries = false,
            hasSuBinary = false
        )
        assertFalse(reSigned.allowed)
        assertEquals(IntegrityStatus.INVALID_SIGNATURE, reSigned.status)

        // وجود ابزار کرک / Frida / Xposed / روت -> مسدود
        val hooked = SecurityIntegrityManager.evaluatePolicy(
            isDebugBuild = false,
            installerPackage = StoreLicenseVerifier.BAZAAR_PACKAGE,
            certSha256 = expectedCert,
            expectedReleaseCertSha256 = expectedCert,
            debuggableFlag = false,
            debuggerAttached = false,
            hasTamperApps = true,
            hasHookLibraries = true,
            hasSuBinary = false
        )
        assertFalse(hooked.allowed)
        assertEquals(IntegrityStatus.TAMPER_OR_HOOK_DETECTED, hooked.status)

        // مقدار TEMP برای گواهی پیکربندی‌نشده نباید باعث قفل نسخه انتشار شود
        val tempCertReport = SecurityIntegrityManager.evaluatePolicy(
            isDebugBuild = false,
            installerPackage = StoreLicenseVerifier.BAZAAR_PACKAGE,
            certSha256 = "DEADCAFE",
            expectedReleaseCertSha256 = "TEMP",
            debuggableFlag = false,
            debuggerAttached = false,
            hasTamperApps = false,
            hasHookLibraries = false,
            hasSuBinary = false
        )
        assertTrue(tempCertReport.allowed)

        // اگر سیستم‌عامل نتوانست اثرانگشت گواهی را بخواند (null)، نباید خریدار واقعی مسدود شود
        val nullCertReport = SecurityIntegrityManager.evaluatePolicy(
            isDebugBuild = false,
            installerPackage = StoreLicenseVerifier.PLAY_PACKAGE,
            certSha256 = null,
            expectedReleaseCertSha256 = expectedCert,
            debuggableFlag = false,
            debuggerAttached = false,
            hasTamperApps = false,
            hasHookLibraries = false,
            hasSuBinary = false
        )
        assertTrue(nullCertReport.allowed)
    }

    @Test
    fun medicalAndHazardStaticDataContainsNoDrugDosesOrBrassAdvice() {
        val allFirstAidText = com.example.data.staticdata.FirstAidData.cards.joinToString("\n") {
            "${it.titleFa} ${it.urgencyNote} ${it.steps.joinToString(" ")} ${it.doNotDo}"
        }
        val allHazardsText = com.example.data.staticdata.ToxicHouseholdData.all.joinToString("\n") {
            "${it.titleFa} ${it.description} ${it.prevention}"
        }
        val forbidden = listOf("اکسی‌توسین", "کلسیم تزریقی", "بتادین", "کورتون", "آنتی‌بیوتیک")
        forbidden.forEach { term ->
            assertFalse("FirstAidData should not contain $term", allFirstAidText.contains(term))
        }
        assertFalse(allHazardsText.contains("برنجی"))
    }

    @Test
    fun storeLicenseVerifierVerifiesRsaSignatureAndRejectsTampering() {
        val kpg = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }
        val kp = kpg.generateKeyPair()
        val pubBase64 = Base64.encodeToString(kp.public.encoded, Base64.NO_WRAP)

        val receiptJson = """{"orderId":"GPA.1234","packageName":"com.aistudio.parrotyar.mkrxqp","productId":"parrotyar_premium_lifetime","purchaseState":0}"""
        val signer = Signature.getInstance("SHA1withRSA").apply {
            initSign(kp.private)
            update(receiptJson.toByteArray(Charsets.UTF_8))
        }
        val sigBase64 = Base64.encodeToString(signer.sign(), Base64.NO_WRAP)

        assertTrue(StoreLicenseVerifier.verifyRsaPurchaseSignature(receiptJson, sigBase64, pubBase64))
        assertFalse(StoreLicenseVerifier.verifyRsaPurchaseSignature(receiptJson.replace("0", "1"), sigBase64, pubBase64))
        assertFalse(StoreLicenseVerifier.verifyRsaPurchaseSignature(receiptJson, "ZmFrZXNpZw==", pubBase64))
        assertFalse(StoreLicenseVerifier.verifyRsaPurchaseSignature(receiptJson, sigBase64, ""))
    }

    @Test
    fun secureVaultSealsEntitlementAndDetectsTampering() {
        SecureVault.sealPremiumEntitlement(context, isPremium = false)
        assertFalse(SecureVault.verifyPremiumEntitlement(context))

        SecureVault.sealPremiumEntitlement(context, isPremium = true, storeId = "bazaar", purchaseToken = "tok-999")
        assertTrue(SecureVault.verifyPremiumEntitlement(context))

        // شبیه‌سازی دستکاری فایل SharedPreferences توسط ابزار هک
        val prefs = context.getSharedPreferences("parrotyar_secure_vault", Context.MODE_PRIVATE)
        prefs.edit().putString("entitlement_hmac", "tampered_hmac_value").commit()
        assertFalse(SecureVault.verifyPremiumEntitlement(context))

        SecureVault.sealPremiumEntitlement(context, isPremium = false)
        assertFalse(SecureVault.verifyPremiumEntitlement(context))
    }

    @Test
    fun inputSanitizerEnforcesHttpsPublicUrlsAndValidDates() {
        assertTrue(InputSanitizer.isSafeHttpsUrl("https://elara.addresskekey.workers.dev/daily"))
        assertTrue(InputSanitizer.isSafeHttpsUrl("https://lafeber.com/vet/bird-care"))

        assertFalse(InputSanitizer.isSafeHttpsUrl("http://lafeber.com/vet"))
        assertFalse(InputSanitizer.isSafeHttpsUrl("javascript:alert(1)"))
        assertFalse(InputSanitizer.isSafeHttpsUrl("https://localhost/feed"))
        assertFalse(InputSanitizer.isSafeHttpsUrl("https://127.0.0.1/feed"))
        assertFalse(InputSanitizer.isSafeHttpsUrl("https://192.168.1.10/feed"))
        assertFalse(InputSanitizer.isSafeHttpsUrl("https://10.0.0.5/feed"))

        assertTrue(InputSanitizer.isValidIsoDate("2026-11-28"))
        assertFalse(InputSanitizer.isValidIsoDate("2026-13-01"))
        assertFalse(InputSanitizer.isValidIsoDate("28-11-2026"))
    }
}
