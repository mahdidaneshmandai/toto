package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// پایگاه داده آفلاین Room برای ذخیره ایمن تمام اطلاعات طوطی‌ها روی دستگاه کاربر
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
        MagazineEditionEntity::class,
        MagazineBookmarkEntity::class,
        MagazineReadArticleEntity::class
    ],
    version = 3,
    exportSchema = false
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
                    "CREATE TABLE IF NOT EXISTS `magazine_editions` (" +
                        "`dateISO` TEXT NOT NULL, " +
                        "`articlesJson` TEXT NOT NULL, " +
                        "`fetchedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`dateISO`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `magazine_bookmarks` (" +
                        "`id` TEXT NOT NULL, " +
                        "`titleFa` TEXT NOT NULL, " +
                        "`categoryFa` TEXT NOT NULL, " +
                        "`sourceName` TEXT NOT NULL, " +
                        "`sourceDomain` TEXT NOT NULL, " +
                        "`sourceUrl` TEXT, " +
                        "`originalTitle` TEXT, " +
                        "`readMinutes` INTEGER NOT NULL, " +
                        "`summaryFa` TEXT NOT NULL, " +
                        "`bodyParagraphsJson` TEXT NOT NULL, " +
                        "`keyTakeawayFa` TEXT NOT NULL, " +
                        "`publishedDateISO` TEXT NOT NULL, " +
                        "`savedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_magazine_bookmarks_savedAt` ON `magazine_bookmarks` (`savedAt`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `magazine_read_articles` (" +
                        "`articleId` TEXT NOT NULL, " +
                        "`readAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`articleId`))"
                )
            }
        }

        fun getInstance(context: Context): ParrotDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ParrotDatabase::class.java,
                    "parrotyar.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
