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
        BreedingEventEntity::class
    ],
    version = 2,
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

        fun getInstance(context: Context): ParrotDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ParrotDatabase::class.java,
                    "parrotyar.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
