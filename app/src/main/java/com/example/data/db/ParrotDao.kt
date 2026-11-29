package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

// رابط دسترسی به داده‌های Room همراه با کوئری‌های واکنش‌گرا و حذف آبشاری تراکنشی
@Dao
interface ParrotDao {

    // پرنده‌ها
    @Query("SELECT * FROM birds ORDER BY createdAt ASC")
    fun observeBirds(): Flow<List<BirdEntity>>

    @Query("SELECT * FROM birds ORDER BY createdAt ASC")
    suspend fun getAllBirdsOnce(): List<BirdEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBird(bird: BirdEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBirds(birds: List<BirdEntity>)

    @Query("DELETE FROM birds WHERE id = :birdId")
    suspend fun deleteBirdById(birdId: String)

    // وزن‌ها
    @Query("SELECT * FROM weights ORDER BY date DESC, createdAt DESC")
    fun observeAllWeights(): Flow<List<WeightEntryEntity>>

    @Query("SELECT * FROM weights ORDER BY date ASC, createdAt ASC")
    suspend fun getAllWeightsOnce(): List<WeightEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeight(entry: WeightEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeights(entries: List<WeightEntryEntity>)

    @Query("DELETE FROM weights WHERE id = :id")
    suspend fun deleteWeightById(id: String)

    @Query("DELETE FROM weights WHERE birdId = :birdId")
    suspend fun deleteWeightsByBird(birdId: String)

    // مراقبت روزانه
    @Query("SELECT * FROM care_logs ORDER BY date DESC, createdAt DESC")
    fun observeAllCareLogs(): Flow<List<CareLogEntity>>

    @Query("SELECT * FROM care_logs ORDER BY date DESC, createdAt DESC")
    suspend fun getAllCareLogsOnce(): List<CareLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCareLog(log: CareLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCareLogs(logs: List<CareLogEntity>)

    @Query("DELETE FROM care_logs WHERE id = :id")
    suspend fun deleteCareLogById(id: String)

    @Query("DELETE FROM care_logs WHERE birdId = :birdId AND date = :date AND type = :type")
    suspend fun deleteCareLogByBirdDateType(birdId: String, date: String, type: String)

    @Query("DELETE FROM care_logs WHERE birdId = :birdId")
    suspend fun deleteCareLogsByBird(birdId: String)

    // یادآورها
    @Query("SELECT * FROM reminders ORDER BY time ASC, createdAt ASC")
    fun observeAllReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY time ASC, createdAt ASC")
    suspend fun getAllRemindersOnce(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(reminders: List<ReminderEntity>)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: String)

    @Query("DELETE FROM reminders WHERE birdId = :birdId")
    suspend fun deleteRemindersByBird(birdId: String)

    // تکمیل و تعویق یادآورها
    @Query("SELECT * FROM reminder_completions")
    fun observeAllCompletions(): Flow<List<ReminderCompletionEntity>>

    @Query("SELECT * FROM reminder_completions")
    suspend fun getAllCompletionsOnce(): List<ReminderCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompletion(completion: ReminderCompletionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletions(completions: List<ReminderCompletionEntity>)

    @Query("DELETE FROM reminder_completions WHERE reminderId = :reminderId AND occurrenceDate = :occurrenceDate")
    suspend fun deleteCompletionForOccurrence(reminderId: String, occurrenceDate: String)

    @Query("DELETE FROM reminder_completions WHERE reminderId = :reminderId")
    suspend fun deleteCompletionsByReminder(reminderId: String)

    // ویزیت دامپزشک
    @Query("SELECT * FROM vet_visits ORDER BY date DESC, createdAt DESC")
    fun observeAllVetVisits(): Flow<List<VetVisitEntity>>

    @Query("SELECT * FROM vet_visits ORDER BY date DESC, createdAt DESC")
    suspend fun getAllVetVisitsOnce(): List<VetVisitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVetVisit(visit: VetVisitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVetVisits(visits: List<VetVisitEntity>)

    @Query("DELETE FROM vet_visits WHERE id = :id")
    suspend fun deleteVetVisitById(id: String)

    @Query("DELETE FROM vet_visits WHERE birdId = :birdId")
    suspend fun deleteVetVisitsByBird(birdId: String)

    // دستورات و توصیه‌های دامپزشک
    @Query("SELECT * FROM vet_orders ORDER BY completed ASC, createdAt DESC")
    fun observeAllVetOrders(): Flow<List<VetOrderEntity>>

    @Query("SELECT * FROM vet_orders ORDER BY completed ASC, createdAt DESC")
    suspend fun getAllVetOrdersOnce(): List<VetOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVetOrder(order: VetOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVetOrders(orders: List<VetOrderEntity>)

    @Query("DELETE FROM vet_orders WHERE id = :id")
    suspend fun deleteVetOrderById(id: String)

    @Query("DELETE FROM vet_orders WHERE birdId = :birdId")
    suspend fun deleteVetOrdersByBird(birdId: String)

    // داروها
    @Query("SELECT * FROM medications ORDER BY startDate DESC, createdAt DESC")
    fun observeAllMedications(): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications ORDER BY startDate DESC, createdAt DESC")
    suspend fun getAllMedicationsOnce(): List<MedicationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedication(med: MedicationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedications(meds: List<MedicationEntity>)

    @Query("DELETE FROM medications WHERE id = :id")
    suspend fun deleteMedicationById(id: String)

    @Query("DELETE FROM medications WHERE birdId = :birdId")
    suspend fun deleteMedicationsByBird(birdId: String)

    // جلسات آموزش
    @Query("SELECT * FROM training_sessions ORDER BY date DESC, createdAt DESC")
    fun observeAllTrainingSessions(): Flow<List<TrainingSessionEntity>>

    @Query("SELECT * FROM training_sessions ORDER BY date DESC, createdAt DESC")
    suspend fun getAllTrainingSessionsOnce(): List<TrainingSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrainingSession(session: TrainingSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrainingSessions(sessions: List<TrainingSessionEntity>)

    @Query("DELETE FROM training_sessions WHERE id = :id")
    suspend fun deleteTrainingSessionById(id: String)

    @Query("DELETE FROM training_sessions WHERE birdId = :birdId")
    suspend fun deleteTrainingSessionsByBird(birdId: String)

    // کلمات
    @Query("SELECT * FROM vocabulary ORDER BY learnedDate DESC, createdAt DESC")
    fun observeAllVocabulary(): Flow<List<VocabularyItemEntity>>

    @Query("SELECT * FROM vocabulary ORDER BY learnedDate DESC, createdAt DESC")
    suspend fun getAllVocabularyOnce(): List<VocabularyItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVocabulary(item: VocabularyItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVocabulary(items: List<VocabularyItemEntity>)

    @Query("DELETE FROM vocabulary WHERE id = :id")
    suspend fun deleteVocabularyById(id: String)

    @Query("DELETE FROM vocabulary WHERE birdId = :birdId")
    suspend fun deleteVocabularyByBird(birdId: String)

    // تولیدمثل
    @Query("SELECT * FROM breeding_events ORDER BY date DESC, createdAt DESC")
    fun observeAllBreedingEvents(): Flow<List<BreedingEventEntity>>

    @Query("SELECT * FROM breeding_events ORDER BY date DESC, createdAt DESC")
    suspend fun getAllBreedingEventsOnce(): List<BreedingEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBreedingEvent(event: BreedingEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBreedingEvents(events: List<BreedingEventEntity>)

    @Query("DELETE FROM breeding_events WHERE id = :id")
    suspend fun deleteBreedingEventById(id: String)

    @Query("DELETE FROM breeding_events WHERE birdId = :birdId")
    suspend fun deleteBreedingEventsByBird(birdId: String)

    // حذف آبشاری کامل یک پرنده و تمام رکوردهای وابسته در یک تراکنش
    @Transaction
    suspend fun deleteBirdCascade(birdId: String) {
        deleteWeightsByBird(birdId)
        deleteCareLogsByBird(birdId)
        deleteRemindersByBird(birdId)
        deleteVetOrdersByBird(birdId)
        deleteVetVisitsByBird(birdId)
        deleteMedicationsByBird(birdId)
        deleteTrainingSessionsByBird(birdId)
        deleteVocabularyByBird(birdId)
        deleteBreedingEventsByBird(birdId)
        deleteBirdById(birdId)
    }

    // حذف داده‌های نمونه بر اساس پیشوند demo_
    @Transaction
    suspend fun clearDemoData() {
        clearDemoWeights()
        clearDemoCareLogs()
        clearDemoCompletions()
        clearDemoReminders()
        clearDemoVetOrders()
        clearDemoVetVisits()
        clearDemoMedications()
        clearDemoTraining()
        clearDemoVocabulary()
        clearDemoBreeding()
        clearDemoBirds()
    }

    @Query("DELETE FROM weights WHERE id LIKE 'demo_%'") suspend fun clearDemoWeights()
    @Query("DELETE FROM care_logs WHERE id LIKE 'demo_%'") suspend fun clearDemoCareLogs()
    @Query("DELETE FROM reminder_completions WHERE id LIKE 'demo_%'") suspend fun clearDemoCompletions()
    @Query("DELETE FROM reminders WHERE id LIKE 'demo_%'") suspend fun clearDemoReminders()
    @Query("DELETE FROM vet_orders WHERE id LIKE 'demo_%'") suspend fun clearDemoVetOrders()
    @Query("DELETE FROM vet_visits WHERE id LIKE 'demo_%'") suspend fun clearDemoVetVisits()
    @Query("DELETE FROM medications WHERE id LIKE 'demo_%'") suspend fun clearDemoMedications()
    @Query("DELETE FROM training_sessions WHERE id LIKE 'demo_%'") suspend fun clearDemoTraining()
    @Query("DELETE FROM vocabulary WHERE id LIKE 'demo_%'") suspend fun clearDemoVocabulary()
    @Query("DELETE FROM breeding_events WHERE id LIKE 'demo_%'") suspend fun clearDemoBreeding()
    @Query("DELETE FROM birds WHERE id LIKE 'demo_%'") suspend fun clearDemoBirds()

    // پاک‌سازی کامل جداول پیش از بازیابی نسخه پشتیبان
    @Query("DELETE FROM reminder_completions") suspend fun wipeCompletions()
    @Query("DELETE FROM reminders") suspend fun wipeReminders()
    @Query("DELETE FROM care_logs") suspend fun wipeCareLogs()
    @Query("DELETE FROM weights") suspend fun wipeWeights()
    @Query("DELETE FROM vet_orders") suspend fun wipeVetOrders()
    @Query("DELETE FROM vet_visits") suspend fun wipeVetVisits()
    @Query("DELETE FROM medications") suspend fun wipeMedications()
    @Query("DELETE FROM training_sessions") suspend fun wipeTrainingSessions()
    @Query("DELETE FROM vocabulary") suspend fun wipeVocabulary()
    @Query("DELETE FROM breeding_events") suspend fun wipeBreedingEvents()
    @Query("DELETE FROM birds") suspend fun wipeBirds()

    @Transaction
    suspend fun replaceAllData(
        birds: List<BirdEntity>,
        weights: List<WeightEntryEntity>,
        careLogs: List<CareLogEntity>,
        reminders: List<ReminderEntity>,
        completions: List<ReminderCompletionEntity>,
        vetVisits: List<VetVisitEntity>,
        medications: List<MedicationEntity>,
        training: List<TrainingSessionEntity>,
        vocabulary: List<VocabularyItemEntity>,
        breeding: List<BreedingEventEntity>,
        vetOrders: List<VetOrderEntity> = emptyList()
    ) {
        wipeCompletions()
        wipeReminders()
        wipeCareLogs()
        wipeWeights()
        wipeVetOrders()
        wipeVetVisits()
        wipeMedications()
        wipeTrainingSessions()
        wipeVocabulary()
        wipeBreedingEvents()
        wipeBirds()

        if (birds.isNotEmpty()) insertBirds(birds)
        if (weights.isNotEmpty()) insertWeights(weights)
        if (careLogs.isNotEmpty()) insertCareLogs(careLogs)
        if (reminders.isNotEmpty()) insertReminders(reminders)
        if (completions.isNotEmpty()) insertCompletions(completions)
        if (vetVisits.isNotEmpty()) insertVetVisits(vetVisits)
        if (vetOrders.isNotEmpty()) insertVetOrders(vetOrders)
        if (medications.isNotEmpty()) insertMedications(medications)
        if (training.isNotEmpty()) insertTrainingSessions(training)
        if (vocabulary.isNotEmpty()) insertVocabulary(vocabulary)
        if (breeding.isNotEmpty()) insertBreedingEvents(breeding)
    }

    // آرشیو شماره‌های مجله
    @Query("SELECT * FROM magazine_editions ORDER BY dateISO DESC")
    fun observeMagazineEditions(): Flow<List<MagazineEditionEntity>>

    @Query("SELECT * FROM magazine_editions ORDER BY dateISO DESC")
    suspend fun getMagazineEditionsOnce(): List<MagazineEditionEntity>

    @Query("SELECT * FROM magazine_editions WHERE dateISO = :dateISO LIMIT 1")
    suspend fun getMagazineEditionByDate(dateISO: String): MagazineEditionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMagazineEdition(edition: MagazineEditionEntity)

    // مقاله‌های ذخیره‌شده مجله
    @Query("SELECT * FROM magazine_bookmarks ORDER BY savedAt DESC")
    fun observeMagazineBookmarks(): Flow<List<MagazineBookmarkEntity>>

    @Query("SELECT * FROM magazine_bookmarks ORDER BY savedAt DESC")
    suspend fun getMagazineBookmarksOnce(): List<MagazineBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMagazineBookmark(bookmark: MagazineBookmarkEntity)

    @Query("DELETE FROM magazine_bookmarks WHERE id = :articleId")
    suspend fun deleteMagazineBookmarkById(articleId: String)

    // وضعیت مطالعه مقاله‌های مجله
    @Query("SELECT articleId FROM magazine_read_articles")
    fun observeReadArticleIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markArticleRead(entry: MagazineReadArticleEntity)
}

