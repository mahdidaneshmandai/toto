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
import com.example.util.ImageUtils
import com.example.util.JalaliUtils
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DataSafetyTest {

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
    fun parentUpsertPreservesChildrenAndDeleteCascadesViaForeignKey() = runTest {
        val bird = Bird("b1", "کیوی", "cockatiel", Gender.MALE)
        repository.upsertBird(bird)
        repository.upsertWeight(WeightEntry("w1", "b1", 92.0, JalaliUtils.todayISO()))
        repository.upsertCareLog(CareLog("c1", "b1", JalaliUtils.todayISO(), CareType.FED))
        val visit = VetVisit("v1", "b1", JalaliUtils.todayISO(), reason = "چکاپ")
        repository.upsertVetVisit(visit)
        repository.upsertVetOrder(VetOrder("vo1", "b1", "v1", "توزین هفتگی"))

        // به‌روزرسانی پرنده با @Upsert نباید رکوردهای فرزند را با CASCADE پاک کند
        repository.upsertBird(bird.copy(name = "کیوی جدید", notes = "یادداشت جدید"))
        val afterUpsert = repository.getAllSnapshot()
        assertEquals("کیوی جدید", afterUpsert.birds.single().name)
        assertEquals(1, afterUpsert.weights.size)
        assertEquals(1, afterUpsert.careLogs.size)
        assertEquals(1, afterUpsert.vetVisits.size)
        assertEquals(1, afterUpsert.vetOrders.size)

        // با حذف ویزیت، visitId در VetOrder با SET_NULL تهی می‌شود ولی خود سفارش باقی می‌ماند
        repository.deleteVetVisit("v1")
        val afterVisitDelete = repository.getAllSnapshot()
        assertEquals(1, afterVisitDelete.vetOrders.size)
        assertNull(afterVisitDelete.vetOrders.single().visitId)

        // با حذف مستقیم پرنده از DAO، کلید خارجی CASCADE تمام رکوردهای فرزند را پاک می‌کند
        db.parrotDao().deleteBirdById("b1")
        val afterBirdDelete = repository.getAllSnapshot()
        assertTrue(afterBirdDelete.birds.isEmpty())
        assertTrue(afterBirdDelete.weights.isEmpty())
        assertTrue(afterBirdDelete.careLogs.isEmpty())
        assertTrue(afterBirdDelete.vetOrders.isEmpty())
    }

    @Test
    fun migration3To4RemovesOrphansAndAddsForeignKeysCleanly() {
        val dbName = "mig_3_4_${System.nanoTime()}.db"
        val callback = object : SupportSQLiteOpenHelper.Callback(3) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE `birds` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `speciesId` TEXT NOT NULL, `gender` TEXT NOT NULL, `birthday` TEXT, `adoptionDate` TEXT, `photo` TEXT, `cageNote` TEXT, `notes` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE `weights` (`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `grams` REAL NOT NULL, `date` TEXT NOT NULL, `note` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE `care_logs` (`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `date` TEXT NOT NULL, `type` TEXT NOT NULL, `note` TEXT, `photo` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE `reminders` (`id` TEXT NOT NULL, `birdId` TEXT, `kind` TEXT NOT NULL, `title` TEXT NOT NULL, `time` TEXT NOT NULL, `startDate` TEXT NOT NULL, `repeat` TEXT NOT NULL, `weekdaysCsv` TEXT NOT NULL, `active` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE `reminder_completions` (`id` TEXT NOT NULL, `reminderId` TEXT NOT NULL, `occurrenceDate` TEXT NOT NULL, `status` TEXT NOT NULL, `snoozeUntil` INTEGER, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE `vet_visits` (`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `date` TEXT NOT NULL, `clinic` TEXT, `vetName` TEXT, `clinicPhone` TEXT, `weightAtVisitGrams` REAL, `reason` TEXT NOT NULL, `testsPerformed` TEXT, `diagnosis` TEXT, `treatment` TEXT, `vetOrders` TEXT, `cost` INTEGER, `notes` TEXT, `nextVisitDate` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE `vet_orders` (`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `visitId` TEXT, `instruction` TEXT NOT NULL, `category` TEXT NOT NULL, `dueDate` TEXT, `completed` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE `medications` (`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `name` TEXT NOT NULL, `dose` TEXT, `timesCsv` TEXT NOT NULL, `startDate` TEXT NOT NULL, `endDate` TEXT, `notes` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE `training_sessions` (`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `date` TEXT NOT NULL, `minutes` INTEGER NOT NULL, `skill` TEXT NOT NULL, `rating` INTEGER NOT NULL, `note` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE `vocabulary` (`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `word` TEXT NOT NULL, `learnedDate` TEXT NOT NULL, `note` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE `breeding_events` (`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `date` TEXT NOT NULL, `type` TEXT NOT NULL, `count` INTEGER, `note` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE `magazine_cache` (`cacheKey` TEXT NOT NULL, `dateISO` TEXT NOT NULL, `jsonPayload` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`cacheKey`))")

                db.execSQL("INSERT INTO birds VALUES ('b1', 'توتو', 'budgie', 'MALE', NULL, NULL, NULL, NULL, NULL, 1000)")
                db.execSQL("INSERT INTO weights VALUES ('w_ok', 'b1', 38.0, '2026-11-28', NULL, 1000)")
                db.execSQL("INSERT INTO weights VALUES ('w_orphan', 'missing_bird', 40.0, '2026-11-28', NULL, 1000)")
                db.execSQL("INSERT INTO vet_orders VALUES ('vo1', 'b1', 'missing_visit', 'بررسی پرها', 'GENERAL', NULL, 0, 1000)")
            }
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(dbName).callback(callback).build()
        )
        val rawDb = helper.writableDatabase
        ParrotDatabase.MIGRATION_3_4.migrate(rawDb)

        rawDb.query("SELECT id FROM weights").use { c ->
            assertEquals(1, c.count)
            assertTrue(c.moveToFirst())
            assertEquals("w_ok", c.getString(0))
        }
        rawDb.query("SELECT visitId FROM vet_orders WHERE id='vo1'").use { c ->
            assertTrue(c.moveToFirst())
            assertTrue(c.isNull(0))
        }
        rawDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun backupZipRoundTripsPhotosVerifiesSha256AndBlocksZipSlip() = runTest {
        val sampleImageBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3, 4)
        val photoDataUri = "data:image/jpeg;base64," + Base64.encodeToString(sampleImageBytes, Base64.NO_WRAP)

        repository.upsertBird(Bird("b1", "پسته", "green_cheek", Gender.FEMALE, photo = photoDataUri))
        repository.upsertCareLog(CareLog("c1", "b1", JalaliUtils.todayISO(), CareType.BATH, photo = photoDataUri))
        repository.upsertWeight(WeightEntry("w1", "b1", 72.5, JalaliUtils.todayISO()))

        val zipBytes = BackupService.exportZipBytes(repository)
        val entryNames = mutableListOf<String>()
        var manifestText = ""
        var dataText = ""

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            while (true) {
                val e = zis.nextEntry ?: break
                entryNames.add(e.name)
                val content = zis.readBytes()
                if (e.name == "manifest.json") manifestText = String(content, Charsets.UTF_8)
                if (e.name == "data.json") dataText = String(content, Charsets.UTF_8)
                zis.closeEntry()
            }
        }

        assertTrue("manifest.json" in entryNames)
        assertTrue("data.json" in entryNames)
        assertTrue("photos/bird_b1.jpg" in entryNames)
        assertTrue("photos/care_c1.jpg" in entryNames)
        assertTrue(manifestText.contains("\"sha256\""))
        val dataJson = org.json.JSONObject(dataText)
        val firstBirdRef = dataJson.getJSONObject("tables").getJSONArray("birds").getJSONObject(0).getString("photoRef")
        assertEquals("photos/bird_b1.jpg", firstBirdRef)
        assertFalse(dataText.contains("data:image/jpeg;base64"))

        // بازیابی کامل از ZIP باید عکس‌های Base64 و جداول را دقیقاً برگرداند
        val parsed = BackupService.parseBackupBytes(zipBytes)
        assertTrue(parsed.isSuccess)
        val restored = parsed.getOrThrow()
        assertEquals(photoDataUri, restored.birds.single().photo)
        assertEquals(photoDataUri, restored.careLogs.single().photo)
        assertEquals(72.5, restored.weights.single().grams, 0.01)

        // رد کردن فایل دستکاری‌شده با عدم تطابق SHA-256
        val badManifest = manifestText.replace(Regex("\"sha256\": \"[0-9a-f]+\""), "\"sha256\": \"0000deadbeef\"")
        val tamperedZip = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zos ->
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write(badManifest.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("data.json"))
                zos.write(dataText.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }.toByteArray()
        assertTrue(BackupService.parseBackupBytes(tamperedZip).isFailure)

        // محافظت ضد ZipSlip
        assertFalse(BackupService.isSafeZipEntryName("../../etc/passwd"))
        assertFalse(BackupService.isSafeZipEntryName("/abs/path.json"))
        val zipSlipBytes = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zos ->
                zos.putNextEntry(ZipEntry("../../evil.txt"))
                zos.write("bad".toByteArray())
                zos.closeEntry()
            }
        }.toByteArray()
        assertTrue(BackupService.parseBackupBytes(zipSlipBytes).isFailure)
    }

    @Test
    fun atomicRestoreLeavesDatabaseUntouchedOnHostileOrCorruptInputs() = runTest {
        repository.upsertBird(Bird("keep_bird", "طوطی اصلی", "cockatiel", Gender.MALE))
        repository.upsertWeight(WeightEntry("keep_weight", "keep_bird", 95.0, JalaliUtils.todayISO()))

        suspend fun assertRestoreRejectedAndDbIntact(payload: ByteArray, label: String) {
            val res = BackupService.restoreBackupBytes(repository, payload)
            assertTrue("Expected failure for $label", res.isFailure)
            val snap = repository.getAllSnapshot()
            assertEquals("Bird count altered after $label", 1, snap.birds.size)
            assertEquals("keep_bird", snap.birds.single().id)
            assertEquals("Weight count altered after $label", 1, snap.weights.size)
            assertEquals("keep_weight", snap.weights.single().id)
        }

        // ۱) فایل کاملاً خالی
        assertRestoreRejectedAndDbIntact(ByteArray(0), "empty_bytes")

        // ۲) فایل ZIP خالی بدون هیچ ورودی
        val emptyZip = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { }
        }.toByteArray()
        assertRestoreRejectedAndDbIntact(emptyZip, "empty_zip")

        // ۳) فایل ZIP خراب / بریده‌شده (Truncated)
        val validZip = BackupService.exportZipBytes(repository)
        val truncatedZip = validZip.copyOfRange(0, validZip.size / 2)
        assertRestoreRejectedAndDbIntact(truncatedZip, "truncated_zip")

        // ۴) امضای PK\x03\x04 همراه با داده نامعتبر
        val corruptZip = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 1, 2, 3, 4, 5, 6)
        assertRestoreRejectedAndDbIntact(corruptZip, "corrupt_zip")

        // ۵) نسخه اشتباه (version = 99) در JSON و ZIP
        val wrongVersionJson = """{"version":99,"tables":{"birds":[{"id":"evil","name":"X","speciesId":"budgie"}]}}"""
            .toByteArray(Charsets.UTF_8)
        assertRestoreRejectedAndDbIntact(wrongVersionJson, "wrong_version_json")

        val wrongVersionZip = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zos ->
                val dataBytes = """{"version":3,"tables":{"birds":[{"id":"evil","name":"X","speciesId":"budgie"}]}}"""
                    .toByteArray(Charsets.UTF_8)
                val sha = java.security.MessageDigest.getInstance("SHA-256").digest(dataBytes)
                    .joinToString("") { "%02x".format(it) }
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write("""{"format":"parrotyar-backup","version":99,"sha256":"$sha"}""".toByteArray())
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("data.json"))
                zos.write(dataBytes)
                zos.closeEntry()
            }
        }.toByteArray()
        assertRestoreRejectedAndDbIntact(wrongVersionZip, "wrong_version_zip")

        // ۶) حمله ZipSlip، نام پوشه نامعتبر، بک‌اسلش، پیوند نمادین و فایل ناشناس
        assertFalse(BackupService.isSafeZipEntryName("photos/test\u0000.jpg"))
        assertFalse(BackupService.isSafeZipEntryName("C:\\Windows\\system32\\evil.jpg"))
        assertFalse(BackupService.isSafeZipEntryName("photos\\evil.jpg"))
        assertFalse(BackupService.isSafeZipEntryName("./data.json"))
        assertFalse(BackupService.isSafeZipEntryName("photos/link->target.jpg"))
        assertFalse(BackupService.isSafeZipEntryName("other.txt"))
        assertFalse(BackupService.isSafeZipDirectoryName("../../evil/"))
        assertTrue(BackupService.isSafeZipDirectoryName("photos/"))
        val zipSlipBytes = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zos ->
                zos.putNextEntry(ZipEntry("photos/../../evil.jpg"))
                zos.write(byteArrayOf(1, 2, 3))
                zos.closeEntry()
            }
        }.toByteArray()
        assertRestoreRejectedAndDbIntact(zipSlipBytes, "zip_slip")

        val symlinkLikeEntryZip = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zos ->
                zos.putNextEntry(ZipEntry("photos/a->b.jpg"))
                zos.write(byteArrayOf(1, 2, 3))
                zos.closeEntry()
            }
        }.toByteArray()
        assertRestoreRejectedAndDbIntact(symlinkLikeEntryZip, "symlink_like_entry")

        val unknownEntryZip = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zos ->
                zos.putNextEntry(ZipEntry("extra.txt"))
                zos.write("hi".toByteArray())
                zos.closeEntry()
            }
        }.toByteArray()
        assertRestoreRejectedAndDbIntact(unknownEntryZip, "unknown_entry")

        // ۷) فایل تکراری داخل ZIP (پچ نام ورودی تا ZipInputStream دو فایل همنام ببیند و BackupService آن را رد کند)
        val rawDuplicateZip = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zos ->
                zos.putNextEntry(ZipEntry("data.json"))
                zos.write("{}".toByteArray(Charsets.UTF_8))
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("datb.json"))
                zos.write("{}".toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }.toByteArray()
        val targetBytes = "datb.json".toByteArray(Charsets.US_ASCII)
        val replacementBytes = "data.json".toByteArray(Charsets.US_ASCII)
        val duplicateEntryZip = rawDuplicateZip.copyOf()
        var patchedCount = 0
        for (i in 0..(duplicateEntryZip.size - targetBytes.size)) {
            var match = true
            for (j in targetBytes.indices) {
                if (duplicateEntryZip[i + j] != targetBytes[j]) {
                    match = false
                    break
                }
            }
            if (match) {
                replacementBytes.copyInto(duplicateEntryZip, i)
                patchedCount++
            }
        }
        assertTrue(patchedCount >= 1)
        assertRestoreRejectedAndDbIntact(duplicateEntryZip, "duplicate_entry")

        // ۸) رد شدن ورودی بزرگ‌تر از حد مجاز
        val oversized = ByteArray(BackupService.MAX_TOTAL_BYTES + 64)
        assertRestoreRejectedAndDbIntact(oversized, "oversized_payload")
    }

    @Test
    fun restoreRejectsSingleOversizedZipEntryWithoutAlteringDb() = runTest {
        repository.upsertBird(Bird("keep_bird", "طوطی اصلی", "cockatiel", Gender.MALE))
        repository.upsertWeight(WeightEntry("keep_weight", "keep_bird", 95.0, JalaliUtils.todayISO()))

        val dataBytes = """{"version":3,"tables":{"birds":[{"id":"b2","name":"جديد","speciesId":"budgie"}]}}"""
            .toByteArray(Charsets.UTF_8)
        val sha = java.security.MessageDigest.getInstance("SHA-256").digest(dataBytes)
            .joinToString("") { "%02x".format(it) }
        val oversizedEntryPayload = ByteArray(BackupService.MAX_ENTRY_BYTES + 2048)

        val bombZip = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zos ->
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write("""{"format":"parrotyar-backup","version":3,"sha256":"$sha"}""".toByteArray(Charsets.UTF_8))
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("data.json"))
                zos.write(dataBytes)
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("photos/bird_b2.jpg"))
                zos.write(oversizedEntryPayload)
                zos.closeEntry()
            }
        }.toByteArray()

        assertTrue(bombZip.size < BackupService.MAX_TOTAL_BYTES)
        val result = BackupService.restoreBackupBytes(repository, bombZip)
        assertTrue(result.isFailure)

        val snap = repository.getAllSnapshot()
        assertEquals(1, snap.birds.size)
        assertEquals("keep_bird", snap.birds.single().id)
        assertEquals("keep_weight", snap.weights.single().id)
    }

    @Test
    fun atomicRestoreRollsBackOnMidTransactionDatabaseFailure() = runTest {
        repository.upsertBird(Bird("keep_bird", "طوطی اصلی", "cockatiel", Gender.MALE))
        repository.upsertWeight(WeightEntry("keep_weight", "keep_bird", 95.0, JalaliUtils.todayISO()))

        // تریگر SQLite که پس از پاک شدن و درج پرنده جدید، هنگام درج وزن عمداً خطا می‌دهد تا بازگشت تراکنش بررسی شود
        db.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_mid_restore BEFORE INSERT ON weights
            WHEN NEW.id = 'w_fail_mid'
            BEGIN
                SELECT RAISE(ABORT, 'simulated failure mid restore transaction');
            END;
            """.trimIndent()
        )

        val dataJson = """
            {
              "version": 3,
              "tables": {
                "birds": [{"id": "new_bird", "name": "جدید", "speciesId": "budgie"}],
                "weights": [{"id": "w_fail_mid", "birdId": "new_bird", "grams": 42.0, "date": "${JalaliUtils.todayISO()}"}]
              }
            }
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val sha = java.security.MessageDigest.getInstance("SHA-256").digest(dataJson)
            .joinToString("") { "%02x".format(it) }

        val validZip = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zos ->
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write("""{"format":"parrotyar-backup","version":3,"sha256":"$sha"}""".toByteArray(Charsets.UTF_8))
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("data.json"))
                zos.write(dataJson)
                zos.closeEntry()
            }
        }.toByteArray()

        val restoreResult = BackupService.restoreBackupBytes(repository, validZip)
        assertTrue(restoreResult.isFailure)

        val snapAfterRollback = repository.getAllSnapshot()
        assertEquals(1, snapAfterRollback.birds.size)
        assertEquals("keep_bird", snapAfterRollback.birds.single().id)
        assertEquals(1, snapAfterRollback.weights.size)
        assertEquals("keep_weight", snapAfterRollback.weights.single().id)
    }

    @Test
    fun backupRejectsInvalidDatesTimesAndMissingPhotoRef() {
        val validDate = JalaliUtils.todayISO()

        val badTimeJson = """
            {"version":2,"tables":{"birds":[{"id":"b1","name":"کیوی","speciesId":"cockatiel"}],
            "reminders":[{"id":"r1","birdId":"b1","kind":"FEED","title":"غذا","time":"25:99","startDate":"$validDate","repeat":"DAILY"}]}}
        """.trimIndent()
        assertTrue(BackupService.parseAndValidate(badTimeJson).isFailure)

        val badMedDateJson = """
            {"version":2,"tables":{"birds":[{"id":"b1","name":"کیوی","speciesId":"cockatiel"}],
            "medications":[{"id":"m1","birdId":"b1","name":"دارو","times":["MORNING"],"startDate":"invalid-date"}]}}
        """.trimIndent()
        assertTrue(BackupService.parseAndValidate(badMedDateJson).isFailure)

        val badTrainingDateJson = """
            {"version":2,"tables":{"birds":[{"id":"b1","name":"کیوی","speciesId":"cockatiel"}],
            "trainingSessions":[{"id":"t1","birdId":"b1","date":"9999-99-99","minutes":10,"skill":"step","rating":5}]}}
        """.trimIndent()
        assertTrue(BackupService.parseAndValidate(badTrainingDateJson).isFailure)

        val badVocabDateJson = """
            {"version":2,"tables":{"birds":[{"id":"b1","name":"کیوی","speciesId":"cockatiel"}],
            "vocabulary":[{"id":"v1","birdId":"b1","word":"سلام","learnedDate":"1404/01/01"}]}}
        """.trimIndent()
        assertTrue(BackupService.parseAndValidate(badVocabDateJson).isFailure)

        val badBreedingDateJson = """
            {"version":2,"tables":{"birds":[{"id":"b1","name":"کیوی","speciesId":"cockatiel"}],
            "breedingEvents":[{"id":"be1","birdId":"b1","date":"2026-13-01","type":"EGG_LAID","count":2}]}}
        """.trimIndent()
        assertTrue(BackupService.parseAndValidate(badBreedingDateJson).isFailure)

        val badCompletionDateJson = """
            {"version":2,"tables":{"birds":[{"id":"b1","name":"کیوی","speciesId":"cockatiel"}],
            "reminders":[{"id":"r1","birdId":"b1","kind":"FEED","title":"غذا","time":"09:00","startDate":"$validDate","repeat":"DAILY"}],
            "reminderCompletions":[{"id":"c1","reminderId":"r1","occurrenceDate":"bad","status":"DONE"}]}}
        """.trimIndent()
        assertTrue(BackupService.parseAndValidate(badCompletionDateJson).isFailure)

        val missingPhotoRefJson = """
            {"version":3,"tables":{"birds":[{"id":"b1","name":"کیوی","speciesId":"cockatiel","photoRef":"photos/missing.jpg","photo":"data:image/jpeg;base64,AAAA"}]}}
        """.trimIndent()
        assertTrue(BackupService.parseAndValidate(missingPhotoRefJson, extractedPhotos = emptyMap()).isFailure)
    }

    @Test
    fun imageUtilsCachesDecodedBitmapAndRejectsMalformedOrOversizedBase64() {
        val bmp = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        bmp.recycle()
        val dataUri = "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)

        val decoded = ImageUtils.decodeBase64ToImageBitmap(dataUri)
        assertNotNull(decoded)
        val cached = ImageUtils.getCachedBitmap(dataUri)
        assertSame(decoded, cached)

        assertNull(ImageUtils.decodeBase64ToImageBitmap(null))
        assertNull(ImageUtils.decodeBase64ToImageBitmap(""))
        assertNull(ImageUtils.decodeBase64ToImageBitmap("%%%not_base64%%%"))
        assertNull(ImageUtils.decodeBase64ToImageBitmap("A".repeat(2_500_001)))
    }
}
