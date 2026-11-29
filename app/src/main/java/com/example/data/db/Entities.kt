package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// موجودیت جدول پرنده‌ها در پایگاه داده Room
@Entity(tableName = "birds")
data class BirdEntity(
    @PrimaryKey val id: String,
    val name: String,
    val speciesId: String,
    val gender: String,
    val birthday: String?,
    val adoptionDate: String?,
    val photo: String?,
    val cageNote: String?,
    val notes: String?,
    val createdAt: Long
)

// موجودیت جدول ثبت وزن
@Entity(
    tableName = "weights",
    indices = [Index(value = ["birdId", "date"]), Index(value = ["birdId"])]
)
data class WeightEntryEntity(
    @PrimaryKey val id: String,
    val birdId: String,
    val grams: Double,
    val date: String,
    val note: String?,
    val createdAt: Long
)

// موجودیت جدول مراقبت روزانه
@Entity(
    tableName = "care_logs",
    indices = [Index(value = ["birdId", "date"]), Index(value = ["birdId"]), Index(value = ["type"])]
)
data class CareLogEntity(
    @PrimaryKey val id: String,
    val birdId: String,
    val date: String,
    val type: String,
    val note: String?,
    val photo: String?,
    val createdAt: Long
)

// موجودیت جدول یادآورها
@Entity(
    tableName = "reminders",
    indices = [Index(value = ["birdId"]), Index(value = ["active"])]
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val birdId: String?,
    val kind: String,
    val title: String,
    val time: String,
    val startDate: String,
    val repeat: String,
    val weekdaysCsv: String,
    val active: Boolean,
    val createdAt: Long
)

// موجودیت جدول انجام یا تعویق یادآورها
@Entity(
    tableName = "reminder_completions",
    indices = [Index(value = ["reminderId", "occurrenceDate"]), Index(value = ["reminderId"])]
)
data class ReminderCompletionEntity(
    @PrimaryKey val id: String,
    val reminderId: String,
    val occurrenceDate: String,
    val status: String,
    val snoozeUntil: Long?,
    val createdAt: Long
)

// موجودیت جدول ویزیت دامپزشک
@Entity(
    tableName = "vet_visits",
    indices = [Index(value = ["birdId"]), Index(value = ["date"])]
)
data class VetVisitEntity(
    @PrimaryKey val id: String,
    val birdId: String,
    val date: String,
    val clinic: String?,
    val vetName: String?,
    val clinicPhone: String?,
    val weightAtVisitGrams: Double?,
    val reason: String,
    val testsPerformed: String?,
    val diagnosis: String?,
    val treatment: String?,
    val vetOrders: String?,
    val cost: Long?,
    val notes: String?,
    val nextVisitDate: String?,
    val createdAt: Long
)

// موجودیت جدول دستورات و توصیه‌های دامپزشک
@Entity(
    tableName = "vet_orders",
    indices = [Index(value = ["birdId"]), Index(value = ["completed"])]
)
data class VetOrderEntity(
    @PrimaryKey val id: String,
    val birdId: String,
    val visitId: String?,
    val instruction: String,
    val category: String,
    val dueDate: String?,
    val completed: Boolean,
    val createdAt: Long
)

// موجودیت جدول داروها
@Entity(
    tableName = "medications",
    indices = [Index(value = ["birdId"])]
)
data class MedicationEntity(
    @PrimaryKey val id: String,
    val birdId: String,
    val name: String,
    val dose: String?,
    val timesCsv: String,
    val startDate: String,
    val endDate: String?,
    val notes: String?,
    val createdAt: Long
)

// موجودیت جدول جلسات آموزش
@Entity(
    tableName = "training_sessions",
    indices = [Index(value = ["birdId"]), Index(value = ["date"])]
)
data class TrainingSessionEntity(
    @PrimaryKey val id: String,
    val birdId: String,
    val date: String,
    val minutes: Int,
    val skill: String,
    val rating: Int,
    val note: String?,
    val createdAt: Long
)

// موجودیت جدول دایره لغات پرنده
@Entity(
    tableName = "vocabulary",
    indices = [Index(value = ["birdId"])]
)
data class VocabularyItemEntity(
    @PrimaryKey val id: String,
    val birdId: String,
    val word: String,
    val learnedDate: String,
    val note: String?,
    val createdAt: Long
)

// موجودیت جدول رویدادهای تولیدمثل
@Entity(
    tableName = "breeding_events",
    indices = [Index(value = ["birdId"]), Index(value = ["date"])]
)
data class BreedingEventEntity(
    @PrimaryKey val id: String,
    val birdId: String,
    val date: String,
    val type: String,
    val count: Int?,
    val note: String?,
    val createdAt: Long
)

// آرشیو محلی شماره‌های دریافت‌شده مجله بر اساس تاریخ میلادی
@Entity(tableName = "magazine_editions")
data class MagazineEditionEntity(
    @PrimaryKey val dateISO: String,
    val articlesJson: String,
    val fetchedAt: Long
)

// مقاله‌های ذخیره‌شده (نشانک‌شده) مجله توسط کاربر
@Entity(
    tableName = "magazine_bookmarks",
    indices = [Index(value = ["savedAt"])]
)
data class MagazineBookmarkEntity(
    @PrimaryKey val id: String,
    val titleFa: String,
    val categoryFa: String,
    val sourceName: String,
    val sourceDomain: String,
    val sourceUrl: String?,
    val originalTitle: String?,
    val readMinutes: Int,
    val summaryFa: String,
    val bodyParagraphsJson: String,
    val keyTakeawayFa: String,
    val publishedDateISO: String,
    val savedAt: Long
)

// شناسه مقاله‌های مطالعه‌شده مجله برای کم‌رنگ‌نمایی آرام در فهرست
@Entity(tableName = "magazine_read_articles")
data class MagazineReadArticleEntity(
    @PrimaryKey val articleId: String,
    val readAt: Long
)

