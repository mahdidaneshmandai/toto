package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// پایگاه داده آفلاین Room (نسخه ۴ با کلیدهای خارجی CASCADE و خروجی Schema)
@Database(
    entities = [
        BirdEntity::class,
        WeightEntryEntity::class,
        CareLogEntity::class,
        ReminderEntity::class,
        ReminderCompletionEntity::class,
        VetVisitEntity::class,
        VetOrderEntity::class,
        MedicationEntity::class,
        TrainingSessionEntity::class,
        VocabularyItemEntity::class,
        BreedingEventEntity::class,
        MagazineCacheEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class ParrotDatabase : RoomDatabase() {
    abstract fun parrotDao(): ParrotDao

    companion object {
        @Volatile
        private var INSTANCE: ParrotDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vet_visits ADD COLUMN vetName TEXT")
                db.execSQL("ALTER TABLE vet_visits ADD COLUMN clinicPhone TEXT")
                db.execSQL("ALTER TABLE vet_visits ADD COLUMN weightAtVisitGrams REAL")
                db.execSQL("ALTER TABLE vet_visits ADD COLUMN testsPerformed TEXT")
                db.execSQL("ALTER TABLE vet_visits ADD COLUMN vetOrders TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `vet_orders` (" +
                        "`id` TEXT NOT NULL, " +
                        "`birdId` TEXT NOT NULL, " +
                        "`visitId` TEXT, " +
                        "`instruction` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`dueDate` TEXT, " +
                        "`completed` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vet_orders_birdId` ON `vet_orders` (`birdId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vet_orders_completed` ON `vet_orders` (`completed`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `magazine_cache` (" +
                        "`cacheKey` TEXT NOT NULL, " +
                        "`dateISO` TEXT NOT NULL, " +
                        "`jsonPayload` TEXT NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`cacheKey`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_magazine_cache_updatedAt` ON `magazine_cache` (`updatedAt`)")
            }
        }

        // مهاجرت واقعی ۳ به ۴: پاک‌سازی رکوردهای بی‌صاحب و افزودن کلیدهای خارجی CASCADE
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("PRAGMA foreign_keys=OFF")

                // پاک‌سازی رکوردهای یتیم پیش از اعمال محدودیت کلید خارجی
                db.execSQL("DELETE FROM weights WHERE birdId NOT IN (SELECT id FROM birds)")
                db.execSQL("DELETE FROM care_logs WHERE birdId NOT IN (SELECT id FROM birds)")
                db.execSQL("DELETE FROM reminders WHERE birdId IS NOT NULL AND birdId NOT IN (SELECT id FROM birds)")
                db.execSQL("DELETE FROM reminder_completions WHERE reminderId NOT IN (SELECT id FROM reminders)")
                db.execSQL("DELETE FROM vet_visits WHERE birdId NOT IN (SELECT id FROM birds)")
                db.execSQL("DELETE FROM vet_orders WHERE birdId NOT IN (SELECT id FROM birds)")
                db.execSQL("UPDATE vet_orders SET visitId = NULL WHERE visitId IS NOT NULL AND visitId NOT IN (SELECT id FROM vet_visits)")
                db.execSQL("DELETE FROM medications WHERE birdId NOT IN (SELECT id FROM birds)")
                db.execSQL("DELETE FROM training_sessions WHERE birdId NOT IN (SELECT id FROM birds)")
                db.execSQL("DELETE FROM vocabulary WHERE birdId NOT IN (SELECT id FROM birds)")
                db.execSQL("DELETE FROM breeding_events WHERE birdId NOT IN (SELECT id FROM birds)")

                // weights
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `weights_new` (" +
                        "`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `grams` REAL NOT NULL, " +
                        "`date` TEXT NOT NULL, `note` TEXT, `createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`birdId`) REFERENCES `birds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("INSERT INTO `weights_new` SELECT `id`, `birdId`, `grams`, `date`, `note`, `createdAt` FROM `weights`")
                db.execSQL("DROP TABLE `weights`")
                db.execSQL("ALTER TABLE `weights_new` RENAME TO `weights`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_weights_birdId_date` ON `weights` (`birdId`, `date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_weights_birdId` ON `weights` (`birdId`)")

                // care_logs
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `care_logs_new` (" +
                        "`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `date` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, `note` TEXT, `photo` TEXT, `createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`birdId`) REFERENCES `birds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("INSERT INTO `care_logs_new` SELECT `id`, `birdId`, `date`, `type`, `note`, `photo`, `createdAt` FROM `care_logs`")
                db.execSQL("DROP TABLE `care_logs`")
                db.execSQL("ALTER TABLE `care_logs_new` RENAME TO `care_logs`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_care_logs_birdId_date` ON `care_logs` (`birdId`, `date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_care_logs_birdId` ON `care_logs` (`birdId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_care_logs_type` ON `care_logs` (`type`)")

                // reminders
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reminders_new` (" +
                        "`id` TEXT NOT NULL, `birdId` TEXT, `kind` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                        "`time` TEXT NOT NULL, `startDate` TEXT NOT NULL, `repeat` TEXT NOT NULL, " +
                        "`weekdaysCsv` TEXT NOT NULL, `active` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`birdId`) REFERENCES `birds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("INSERT INTO `reminders_new` SELECT `id`, `birdId`, `kind`, `title`, `time`, `startDate`, `repeat`, `weekdaysCsv`, `active`, `createdAt` FROM `reminders`")
                db.execSQL("DROP TABLE `reminders`")
                db.execSQL("ALTER TABLE `reminders_new` RENAME TO `reminders`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminders_birdId` ON `reminders` (`birdId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminders_active` ON `reminders` (`active`)")

                // reminder_completions
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reminder_completions_new` (" +
                        "`id` TEXT NOT NULL, `reminderId` TEXT NOT NULL, `occurrenceDate` TEXT NOT NULL, " +
                        "`status` TEXT NOT NULL, `snoozeUntil` INTEGER, `createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`reminderId`) REFERENCES `reminders`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("INSERT INTO `reminder_completions_new` SELECT `id`, `reminderId`, `occurrenceDate`, `status`, `snoozeUntil`, `createdAt` FROM `reminder_completions`")
                db.execSQL("DROP TABLE `reminder_completions`")
                db.execSQL("ALTER TABLE `reminder_completions_new` RENAME TO `reminder_completions`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminder_completions_reminderId_occurrenceDate` ON `reminder_completions` (`reminderId`, `occurrenceDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminder_completions_reminderId` ON `reminder_completions` (`reminderId`)")

                // vet_visits
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `vet_visits_new` (" +
                        "`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `date` TEXT NOT NULL, `clinic` TEXT, " +
                        "`vetName` TEXT, `clinicPhone` TEXT, `weightAtVisitGrams` REAL, `reason` TEXT NOT NULL, " +
                        "`testsPerformed` TEXT, `diagnosis` TEXT, `treatment` TEXT, `vetOrders` TEXT, " +
                        "`cost` INTEGER, `notes` TEXT, `nextVisitDate` TEXT, `createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`birdId`) REFERENCES `birds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL(
                    "INSERT INTO `vet_visits_new` SELECT `id`, `birdId`, `date`, `clinic`, `vetName`, `clinicPhone`, " +
                        "`weightAtVisitGrams`, `reason`, `testsPerformed`, `diagnosis`, `treatment`, `vetOrders`, " +
                        "`cost`, `notes`, `nextVisitDate`, `createdAt` FROM `vet_visits`"
                )
                db.execSQL("DROP TABLE `vet_visits`")
                db.execSQL("ALTER TABLE `vet_visits_new` RENAME TO `vet_visits`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vet_visits_birdId` ON `vet_visits` (`birdId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vet_visits_date` ON `vet_visits` (`date`)")

                // vet_orders
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `vet_orders_new` (" +
                        "`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `visitId` TEXT, `instruction` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, `dueDate` TEXT, `completed` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`birdId`) REFERENCES `birds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                        "FOREIGN KEY(`visitId`) REFERENCES `vet_visits`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)"
                )
                db.execSQL("INSERT INTO `vet_orders_new` SELECT `id`, `birdId`, `visitId`, `instruction`, `category`, `dueDate`, `completed`, `createdAt` FROM `vet_orders`")
                db.execSQL("DROP TABLE `vet_orders`")
                db.execSQL("ALTER TABLE `vet_orders_new` RENAME TO `vet_orders`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vet_orders_birdId` ON `vet_orders` (`birdId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vet_orders_visitId` ON `vet_orders` (`visitId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vet_orders_completed` ON `vet_orders` (`completed`)")

                // medications
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `medications_new` (" +
                        "`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `name` TEXT NOT NULL, `dose` TEXT, " +
                        "`timesCsv` TEXT NOT NULL, `startDate` TEXT NOT NULL, `endDate` TEXT, `notes` TEXT, `createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`birdId`) REFERENCES `birds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("INSERT INTO `medications_new` SELECT `id`, `birdId`, `name`, `dose`, `timesCsv`, `startDate`, `endDate`, `notes`, `createdAt` FROM `medications`")
                db.execSQL("DROP TABLE `medications`")
                db.execSQL("ALTER TABLE `medications_new` RENAME TO `medications`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_medications_birdId` ON `medications` (`birdId`)")

                // training_sessions
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `training_sessions_new` (" +
                        "`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `date` TEXT NOT NULL, `minutes` INTEGER NOT NULL, " +
                        "`skill` TEXT NOT NULL, `rating` INTEGER NOT NULL, `note` TEXT, `createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`birdId`) REFERENCES `birds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("INSERT INTO `training_sessions_new` SELECT `id`, `birdId`, `date`, `minutes`, `skill`, `rating`, `note`, `createdAt` FROM `training_sessions`")
                db.execSQL("DROP TABLE `training_sessions`")
                db.execSQL("ALTER TABLE `training_sessions_new` RENAME TO `training_sessions`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_training_sessions_birdId` ON `training_sessions` (`birdId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_training_sessions_date` ON `training_sessions` (`date`)")

                // vocabulary
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `vocabulary_new` (" +
                        "`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `word` TEXT NOT NULL, " +
                        "`learnedDate` TEXT NOT NULL, `note` TEXT, `createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`birdId`) REFERENCES `birds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("INSERT INTO `vocabulary_new` SELECT `id`, `birdId`, `word`, `learnedDate`, `note`, `createdAt` FROM `vocabulary`")
                db.execSQL("DROP TABLE `vocabulary`")
                db.execSQL("ALTER TABLE `vocabulary_new` RENAME TO `vocabulary`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocabulary_birdId` ON `vocabulary` (`birdId`)")

                // breeding_events
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `breeding_events_new` (" +
                        "`id` TEXT NOT NULL, `birdId` TEXT NOT NULL, `date` TEXT NOT NULL, `type` TEXT NOT NULL, " +
                        "`count` INTEGER, `note` TEXT, `createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`birdId`) REFERENCES `birds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("INSERT INTO `breeding_events_new` SELECT `id`, `birdId`, `date`, `type`, `count`, `note`, `createdAt` FROM `breeding_events`")
                db.execSQL("DROP TABLE `breeding_events`")
                db.execSQL("ALTER TABLE `breeding_events_new` RENAME TO `breeding_events`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_breeding_events_birdId` ON `breeding_events` (`birdId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_breeding_events_date` ON `breeding_events` (`date`)")

                db.execSQL("PRAGMA foreign_keys=ON")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_weights_date` ON `weights` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_care_logs_date` ON `care_logs` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminder_completions_occurrenceDate` ON `reminder_completions` (`occurrenceDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_medications_startDate` ON `medications` (`startDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocabulary_learnedDate` ON `vocabulary` (`learnedDate`)")
            }
        }

        fun getInstance(context: Context): ParrotDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ParrotDatabase::class.java,
                    "parrotyar.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
