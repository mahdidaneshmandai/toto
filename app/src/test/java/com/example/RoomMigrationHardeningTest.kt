package com.example

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.db.ParrotDatabase
import com.example.data.db.ParrotRepository
import com.example.data.model.*
import com.example.domain.service.OccurrenceState
import com.example.domain.service.TodayOccurrence
import com.example.domain.usecase.HealthUseCase
import com.example.domain.usecase.RemindersUseCase
import com.example.util.JalaliUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomMigrationHardeningTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ParrotDatabase::class.java
    )

    @Test
    fun migration1To2PreservesVetVisitsAndAddsVetOrdersTable() {
        val dbName = "mig_helper_1_2_${System.nanoTime()}"
        helper.createDatabase(dbName, 1).use { db ->
            db.execSQL(
                "INSERT INTO birds VALUES ('b1', 'کیوی', 'cockatiel', 'MALE', NULL, NULL, NULL, NULL, NULL, 1000)"
            )
            db.execSQL(
                "INSERT INTO vet_visits (id, birdId, date, clinic, reason, diagnosis, treatment, cost, notes, nextVisitDate, createdAt) " +
                    "VALUES ('v1', 'b1', '2026-10-01', 'کلینیک مهر', 'چکاپ', 'سالم', NULL, 250000, NULL, NULL, 1000)"
            )
        }

        val migrated = helper.runMigrationsAndValidate(dbName, 2, true, ParrotDatabase.MIGRATION_1_2)
        migrated.query("SELECT clinic, vetName, vetOrders FROM vet_visits WHERE id = 'v1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("کلینیک مهر", c.getString(0))
            assertTrue(c.isNull(1))
            assertTrue(c.isNull(2))
        }
        migrated.execSQL(
            "INSERT INTO vet_orders VALUES ('vo1', 'b1', 'v1', 'پلت روزانه', 'DIET', NULL, 0, 2000)"
        )
        migrated.close()
    }

    @Test
    fun migration2To3AddsMagazineCacheAndPreservesExistingData() {
        val dbName = "mig_helper_2_3_${System.nanoTime()}"
        helper.createDatabase(dbName, 2).use { db ->
            db.execSQL(
                "INSERT INTO birds VALUES ('b1', 'توتو', 'budgie', 'FEMALE', NULL, NULL, NULL, NULL, NULL, 1000)"
            )
        }

        val migrated = helper.runMigrationsAndValidate(dbName, 3, true, ParrotDatabase.MIGRATION_2_3)
        migrated.execSQL(
            "INSERT INTO magazine_cache VALUES ('default', '2026-11-29', '{\"articles\":[]}', 5000)"
        )
        migrated.query("SELECT dateISO FROM magazine_cache WHERE cacheKey = 'default'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("2026-11-29", c.getString(0))
        }
        migrated.close()
    }

    @Test
    fun migration3To4RemovesOrphansAndAddsForeignKeysCleanly() {
        val dbName = "mig_helper_3_4_${System.nanoTime()}"
        helper.createDatabase(dbName, 3).use { db ->
            db.execSQL("INSERT INTO birds VALUES ('b1', 'پسته', 'green_cheek', 'MALE', NULL, NULL, NULL, NULL, NULL, 1000)")
            db.execSQL("INSERT INTO weights VALUES ('w_ok', 'b1', 72.0, '2026-11-28', NULL, 1000)")
            db.execSQL("INSERT INTO weights VALUES ('w_orphan', 'missing', 88.0, '2026-11-28', NULL, 1000)")
            db.execSQL("INSERT INTO vet_orders VALUES ('vo1', 'b1', 'missing_visit', 'رطوبت ۴۵٪', 'ENVIRONMENT', NULL, 0, 1000)")
        }

        val migrated = helper.runMigrationsAndValidate(dbName, 4, true, ParrotDatabase.MIGRATION_3_4)
        migrated.query("SELECT id FROM weights").use { c ->
            assertEquals(1, c.count)
            assertTrue(c.moveToFirst())
            assertEquals("w_ok", c.getString(0))
        }
        migrated.query("SELECT visitId FROM vet_orders WHERE id = 'vo1'").use { c ->
            assertTrue(c.moveToFirst())
            assertTrue(c.isNull(0))
        }
        migrated.close()
    }

    @Test
    fun migration4To5And1To5AddAllDateIndexesWithoutDataLoss() {
        val dbName = "mig_helper_1_5_${System.nanoTime()}"
        helper.createDatabase(dbName, 1).use { db ->
            db.execSQL("INSERT INTO birds VALUES ('b1', 'کاکادو', 'cockatiel', 'MALE', NULL, NULL, NULL, NULL, NULL, 1000)")
            db.execSQL("INSERT INTO weights VALUES ('w1', 'b1', 94.0, '2026-11-28', NULL, 1000)")
            db.execSQL("INSERT INTO care_logs VALUES ('c1', 'b1', '2026-11-28', 'FED', NULL, NULL, 1000)")
            db.execSQL("INSERT INTO reminders VALUES ('r1', 'b1', 'FEED', 'غذا', '08:00', '2026-11-28', 'DAILY', '', 1, 1000)")
            db.execSQL("INSERT INTO reminder_completions VALUES ('rc1', 'r1', '2026-11-28', 'DONE', NULL, 1000)")
            db.execSQL("INSERT INTO medications VALUES ('m1', 'b1', 'ویتامین', NULL, 'MORNING', '2026-11-28', NULL, NULL, 1000)")
            db.execSQL("INSERT INTO vocabulary VALUES ('v1', 'b1', 'سلام', '2026-11-28', NULL, 1000)")
        }

        val migrated = helper.runMigrationsAndValidate(
            dbName,
            5,
            true,
            ParrotDatabase.MIGRATION_1_2,
            ParrotDatabase.MIGRATION_2_3,
            ParrotDatabase.MIGRATION_3_4,
            ParrotDatabase.MIGRATION_4_5
        )

        val expectedIndexes = listOf(
            "index_weights_date",
            "index_care_logs_date",
            "index_reminder_completions_occurrenceDate",
            "index_medications_startDate",
            "index_vocabulary_learnedDate"
        )
        migrated.query("SELECT name FROM sqlite_master WHERE type = 'index'").use { cursor ->
            val found = mutableSetOf<String>()
            while (cursor.moveToNext()) {
                found.add(cursor.getString(0))
            }
            expectedIndexes.forEach { idx ->
                assertTrue("Missing index $idx after migration 1->5", idx in found)
            }
        }
        migrated.close()

        // Also test standalone 4->5 step directly
        val db4Name = "mig_helper_4_5_${System.nanoTime()}"
        helper.createDatabase(db4Name, 4).use { db ->
            db.execSQL("INSERT INTO birds VALUES ('b1', 'فندق', 'budgie', 'FEMALE', NULL, NULL, NULL, NULL, NULL, 1000)")
            db.execSQL("INSERT INTO weights VALUES ('w1', 'b1', 39.0, '2026-11-28', NULL, 1000)")
        }
        val migrated45 = helper.runMigrationsAndValidate(db4Name, 5, true, ParrotDatabase.MIGRATION_4_5)
        migrated45.query("SELECT grams FROM weights WHERE id = 'w1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(39.0, c.getDouble(0), 0.01)
        }
        migrated45.close()
    }

    @Test
    fun boundedQueriesPagedQueriesAndTransactionalWritesBehaveCorrectly() = runTest {
        val context: Context = ApplicationProvider.getApplicationContext()
        val db = Room.inMemoryDatabaseBuilder(context, ParrotDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = ParrotRepository(db.parrotDao())
        try {
            repo.upsertBird(Bird("b1", "پسته", "cockatiel", Gender.MALE))
            repeat(15) { i ->
                val day = String.format("%02d", i + 1)
                repo.upsertWeight(WeightEntry("w_$i", "b1", 90.0 + i, "2026-11-$day", createdAt = 1000L + i))
            }

            val limited = repo.weightsFlow(limit = 5).first()
            assertEquals(5, limited.size)
            assertEquals("2026-11-15", limited.first().date)

            val page1 = repo.observeWeightsForBirdPaged("b1", limit = 4, offset = 0).first()
            val page2 = repo.observeWeightsForBirdPaged("b1", limit = 4, offset = 4).first()
            assertEquals(4, page1.size)
            assertEquals(4, page2.size)
            assertEquals("2026-11-15", page1.first().date)
            assertEquals("2026-11-11", page2.first().date)

            // Transactional VetVisit + FollowUpReminder + VetOrders
            val healthUseCase = HealthUseCase(context, repo) { _, _, _ -> }
            healthUseCase.saveVetVisit(
                visit = VetVisit(
                    id = "visit_tx_1",
                    birdId = "b1",
                    date = JalaliUtils.todayISO(),
                    clinic = "کلینیک پرندگان",
                    reason = "چکاپ",
                    vetOrders = "تغییر رژیم به پلت\nبررسی وزن هفتگی",
                    nextVisitDate = JalaliUtils.addDaysISO(JalaliUtils.todayISO(), 14)
                ),
                autoCreateFollowUpReminder = true,
                createOrderLinesFromVetOrders = true,
                notificationsEnabled = true
            )
            val snap = repo.getAllSnapshot()
            assertEquals(1, snap.vetVisits.size)
            assertEquals(1, snap.reminders.size)
            assertEquals(2, snap.vetOrders.size)

            // Transactional markOccurrenceDone + CareLog
            val remindersUseCase = RemindersUseCase(context, repo, scheduleAlarmFn = { _, _, _ -> }, cancelAlarmFn = { _, _ -> }, scheduleSnoozeFn = { _, _, _, _, _, _ -> })
            val feedRem = Reminder("rem_feed_tx", "b1", ReminderKind.FEED, "تغذیه", "08:00", JalaliUtils.todayISO())
            repo.upsertReminder(feedRem)
            val occ = TodayOccurrence(
                id = "occ_1",
                reminderId = feedRem.id,
                birdId = "b1",
                kind = ReminderKind.FEED,
                title = feedRem.title,
                subtitle = null,
                time = "08:00",
                occurrenceDate = JalaliUtils.todayISO(),
                state = OccurrenceState.DUE
            )
            assertTrue(remindersUseCase.markOccurrenceDone(occ, snap.birds))
            assertEquals(1, repo.getAllCompletionsOnce().size)
            assertEquals(1, repo.getAllCareLogsOnce().size)
        } finally {
            db.close()
        }
    }
}
