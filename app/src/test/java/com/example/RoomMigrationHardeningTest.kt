package com.example

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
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
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomMigrationHardeningTest {

    private fun loadSchemaJson(version: Int): JSONObject {
        val candidates = listOf(
            File("schemas/com.example.data.db.ParrotDatabase/$version.json"),
            File("app/schemas/com.example.data.db.ParrotDatabase/$version.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Missing Room schema file for version $version in ${candidates.map { it.absolutePath }}")
        return JSONObject(file.readText(Charsets.UTF_8)).getJSONObject("database")
    }

    private fun createDatabaseAtSchemaVersion(
        context: Context,
        dbName: String,
        version: Int
    ): SupportSQLiteDatabase {
        val schema = loadSchemaJson(version)
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = schema.getJSONArray("entities")
                    for (i in 0 until entities.length()) {
                        val entity = entities.getJSONObject(i)
                        val tableName = entity.getString("tableName")
                        val createSql = entity.getString("createSql").replace("\${TABLE_NAME}", tableName)
                        db.execSQL(createSql)
                        val indices = entity.optJSONArray("indices")
                        if (indices != null) {
                            for (j in 0 until indices.length()) {
                                val idxSql = indices.getJSONObject(j).getString("createSql")
                                    .replace("\${TABLE_NAME}", tableName)
                                db.execSQL(idxSql)
                            }
                        }
                    }
                    val setupQueries = schema.optJSONArray("setupQueries")
                    if (setupQueries != null) {
                        for (i in 0 until setupQueries.length()) {
                            db.execSQL(setupQueries.getString(i))
                        }
                    }
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
    }

    private fun runMigrationsAndValidateSchema(
        context: Context,
        dbName: String,
        targetVersion: Int,
        vararg migrations: Migration
    ): SupportSQLiteDatabase {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(targetVersion) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    var current = oldVersion
                    val sorted = migrations.sortedBy { it.startVersion }
                    for (m in sorted) {
                        if (m.startVersion == current && m.endVersion <= newVersion) {
                            m.migrate(db)
                            current = m.endVersion
                        }
                    }
                    assertEquals("Did not reach target version $newVersion", newVersion, current)
                }
            })
            .build()
        val db = FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase

        // Validate every table, column, and index in exported target schema JSON
        val targetSchema = loadSchemaJson(targetVersion)
        val entities = targetSchema.getJSONArray("entities")
        for (i in 0 until entities.length()) {
            val entity = entities.getJSONObject(i)
            val tableName = entity.getString("tableName")
            val actualCols = mutableSetOf<String>()
            db.query("PRAGMA table_info(`$tableName`)").use { c ->
                while (c.moveToNext()) {
                    actualCols.add(c.getString(c.getColumnIndexOrThrow("name")))
                }
            }
            val expectedFields = entity.getJSONArray("fields")
            for (j in 0 until expectedFields.length()) {
                val colName = expectedFields.getJSONObject(j).getString("columnName")
                assertTrue("Missing column $tableName.$colName at v$targetVersion", colName in actualCols)
            }
            val expectedIndices = entity.optJSONArray("indices")
            if (expectedIndices != null) {
                val actualIndices = mutableSetOf<String>()
                db.query("PRAGMA index_list(`$tableName`)").use { c ->
                    while (c.moveToNext()) {
                        actualIndices.add(c.getString(c.getColumnIndexOrThrow("name")))
                    }
                }
                for (j in 0 until expectedIndices.length()) {
                    val idxName = expectedIndices.getJSONObject(j).getString("name")
                    assertTrue("Missing index $idxName on $tableName at v$targetVersion", idxName in actualIndices)
                }
            }
        }
        return db
    }

    @Test
    fun migration1To2PreservesVetVisitsAndAddsVetOrdersTable() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val dbName = "mig_helper_1_2_${System.nanoTime()}.db"
        createDatabaseAtSchemaVersion(context, dbName, 1).use { db ->
            db.execSQL(
                "INSERT INTO birds VALUES ('b1', 'کیوی', 'cockatiel', 'MALE', NULL, NULL, NULL, NULL, NULL, 1000)"
            )
            db.execSQL(
                "INSERT INTO vet_visits (id, birdId, date, clinic, reason, diagnosis, treatment, cost, notes, nextVisitDate, createdAt) " +
                    "VALUES ('v1', 'b1', '2026-10-01', 'کلینیک مهر', 'چکاپ', 'سالم', NULL, 250000, NULL, NULL, 1000)"
            )
        }

        val migrated = runMigrationsAndValidateSchema(context, dbName, 2, ParrotDatabase.MIGRATION_1_2)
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
        val context: Context = ApplicationProvider.getApplicationContext()
        val dbName = "mig_helper_2_3_${System.nanoTime()}.db"
        createDatabaseAtSchemaVersion(context, dbName, 2).use { db ->
            db.execSQL(
                "INSERT INTO birds VALUES ('b1', 'توتو', 'budgie', 'FEMALE', NULL, NULL, NULL, NULL, NULL, 1000)"
            )
        }

        val migrated = runMigrationsAndValidateSchema(context, dbName, 3, ParrotDatabase.MIGRATION_2_3)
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
        val context: Context = ApplicationProvider.getApplicationContext()
        val dbName = "mig_helper_3_4_${System.nanoTime()}.db"
        createDatabaseAtSchemaVersion(context, dbName, 3).use { db ->
            db.execSQL("INSERT INTO birds VALUES ('b1', 'پسته', 'green_cheek', 'MALE', NULL, NULL, NULL, NULL, NULL, 1000)")
            db.execSQL("INSERT INTO weights VALUES ('w_ok', 'b1', 72.0, '2026-11-28', NULL, 1000)")
            db.execSQL("INSERT INTO weights VALUES ('w_orphan', 'missing', 88.0, '2026-11-28', NULL, 1000)")
            db.execSQL("INSERT INTO vet_orders VALUES ('vo1', 'b1', 'missing_visit', 'رطوبت ۴۵٪', 'ENVIRONMENT', NULL, 0, 1000)")
        }

        val migrated = runMigrationsAndValidateSchema(context, dbName, 4, ParrotDatabase.MIGRATION_3_4)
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
        val context: Context = ApplicationProvider.getApplicationContext()
        val dbName = "mig_helper_1_5_${System.nanoTime()}.db"
        createDatabaseAtSchemaVersion(context, dbName, 1).use { db ->
            db.execSQL("INSERT INTO birds VALUES ('b1', 'کاکادو', 'cockatiel', 'MALE', NULL, NULL, NULL, NULL, NULL, 1000)")
            db.execSQL("INSERT INTO weights VALUES ('w1', 'b1', 94.0, '2026-11-28', NULL, 1000)")
            db.execSQL("INSERT INTO care_logs VALUES ('c1', 'b1', '2026-11-28', 'FED', NULL, NULL, 1000)")
            db.execSQL("INSERT INTO reminders VALUES ('r1', 'b1', 'FEED', 'غذا', '08:00', '2026-11-28', 'DAILY', '', 1, 1000)")
            db.execSQL("INSERT INTO reminder_completions VALUES ('rc1', 'r1', '2026-11-28', 'DONE', NULL, 1000)")
            db.execSQL("INSERT INTO medications VALUES ('m1', 'b1', 'ویتامین', NULL, 'MORNING', '2026-11-28', NULL, NULL, 1000)")
            db.execSQL("INSERT INTO vocabulary VALUES ('v1', 'b1', 'سلام', '2026-11-28', NULL, 1000)")
        }

        val migrated = runMigrationsAndValidateSchema(
            context,
            dbName,
            5,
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

        // Also verify Room's own generated ParrotDatabase schema validator passes end-to-end 1->5
        val dbRoomName = "mig_room_1_5_${System.nanoTime()}.db"
        createDatabaseAtSchemaVersion(context, dbRoomName, 1).use { db ->
            db.execSQL("INSERT INTO birds VALUES ('b1', 'کاکادو', 'cockatiel', 'MALE', NULL, NULL, NULL, NULL, NULL, 1000)")
            db.execSQL("INSERT INTO weights VALUES ('w1', 'b1', 94.0, '2026-11-28', NULL, 1000)")
        }
        val roomDb = Room.databaseBuilder(context, ParrotDatabase::class.java, dbRoomName)
            .addMigrations(
                ParrotDatabase.MIGRATION_1_2,
                ParrotDatabase.MIGRATION_2_3,
                ParrotDatabase.MIGRATION_3_4,
                ParrotDatabase.MIGRATION_4_5
            )
            .allowMainThreadQueries()
            .build()
        try {
            assertEquals(1, roomDb.openHelper.writableDatabase.query("SELECT COUNT(*) FROM weights").use {
                it.moveToFirst(); it.getInt(0)
            })
        } finally {
            roomDb.close()
        }

        // Also test standalone 4->5 step directly
        val db4Name = "mig_helper_4_5_${System.nanoTime()}.db"
        createDatabaseAtSchemaVersion(context, db4Name, 4).use { db ->
            db.execSQL("INSERT INTO birds VALUES ('b1', 'فندق', 'budgie', 'FEMALE', NULL, NULL, NULL, NULL, NULL, 1000)")
            db.execSQL("INSERT INTO weights VALUES ('w1', 'b1', 39.0, '2026-11-28', NULL, 1000)")
        }
        val migrated45 = runMigrationsAndValidateSchema(context, db4Name, 5, ParrotDatabase.MIGRATION_4_5)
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
