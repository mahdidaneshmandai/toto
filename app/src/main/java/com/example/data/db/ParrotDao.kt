package com.example.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

// رابط دسترسی به داده‌های Room همراه با کوئری‌های واکنش‌گرا و حذف آبشاری تراکنشی
@Dao
interface ParrotDao {

    // پرنده‌ها
    @Query("SELECT * FROM birds ORDER BY createdAt ASC")
    fun observeBirds(): Flow<List<BirdEntity>>

    @Query("SELECT * FROM birds ORDER BY createdAt ASC")
    suspend fun getAllBirdsOnce(): List<BirdEntity>

    @Upsert
    suspend fun upsertBird(bird: BirdEntity)

    @Upsert
    suspend fun insertBirds(birds: List<BirdEntity>)

    @Query("DELETE FROM birds WHERE id = :birdId")
    suspend fun deleteBirdById(birdId: String)

    // وزن‌ها
    @Query("SELECT * FROM weights ORDER BY date DESC, createdAt DESC")
    fun observeAllWeights(): Flow<List<WeightEntryEntity>>

    @Query("SELECT * FROM weights ORDER BY date DESC, createdAt DESC LIMIT :limit")
    fun observeWeights(limit: Int): Flow<List<WeightEntryEntity>>

    @Query("SELECT * FROM weights WHERE birdId = :birdId ORDER BY date DESC, createdAt DESC LIMIT :limit OFFSET :offset")
    fun observeWeightsForBirdPaged(birdId: String, limit: Int, offset: Int): Flow<List<WeightEntryEntity>>

    @Query("SELECT * FROM weights ORDER BY date ASC, createdAt ASC")
    suspend fun getAllWeightsOnce(): List<WeightEntryEntity>

    @Upsert
    suspend fun upsertWeight(entry: WeightEntryEntity)

    @Upsert
    suspend fun insertWeights(entries: List<WeightEntryEntity>)

    @Query("DELETE FROM weights WHERE id = :id")
    suspend fun deleteWeightById(id: String)

    @Query("DELETE FROM weights WHERE birdId = :birdId")
    suspend fun deleteWeightsByBird(birdId: String)

    // مراقبت روزانه
    @Query("SELECT * FROM care_logs ORDER BY date DESC, createdAt DESC")
    fun observeAllCareLogs(): Flow<List<CareLogEntity>>

    @Query("SELECT * FROM care_logs ORDER BY date DESC, createdAt DESC LIMIT :limit")
    fun observeCareLogs(limit: Int): Flow<List<CareLogEntity>>

    @Query("SELECT * FROM care_logs WHERE birdId = :birdId ORDER BY date DESC, createdAt DESC LIMIT :limit OFFSET :offset")
    fun observeCareLogsForBirdPaged(birdId: String, limit: Int, offset: Int): Flow<List<CareLogEntity>>

    @Query("SELECT * FROM care_logs WHERE birdId = :birdId AND date = :date AND type = :type LIMIT 1")
    suspend fun findCareLog(birdId: String, date: String, type: String): CareLogEntity?

    @Query("SELECT * FROM care_logs ORDER BY date DESC, createdAt DESC")
    suspend fun getAllCareLogsOnce(): List<CareLogEntity>

    @Upsert
    suspend fun upsertCareLog(log: CareLogEntity)

    @Upsert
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

    @Upsert
    suspend fun upsertReminder(reminder: ReminderEntity)

    @Upsert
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

    @Upsert
    suspend fun upsertCompletion(completion: ReminderCompletionEntity)

    @Upsert
    suspend fun insertCompletions(completions: List<ReminderCompletionEntity>)

    @Query("DELETE FROM reminder_completions WHERE reminderId = :reminderId AND occurrenceDate = :occurrenceDate")
    suspend fun deleteCompletionForOccurrence(reminderId: String, occurrenceDate: String)

    @Query("DELETE FROM reminder_completions WHERE reminderId = :reminderId")
    suspend fun deleteCompletionsByReminder(reminderId: String)

    // ویزیت دامپزشک
    @Query("SELECT * FROM vet_visits ORDER BY date DESC, createdAt DESC")
    fun observeAllVetVisits(): Flow<List<VetVisitEntity>>

    @Query("SELECT * FROM vet_visits ORDER BY date DESC, createdAt DESC LIMIT :limit")
    fun observeVetVisits(limit: Int): Flow<List<VetVisitEntity>>

    @Query("SELECT * FROM vet_visits ORDER BY date DESC, createdAt DESC")
    suspend fun getAllVetVisitsOnce(): List<VetVisitEntity>

    @Upsert
    suspend fun upsertVetVisit(visit: VetVisitEntity)

    @Upsert
    suspend fun insertVetVisits(visits: List<VetVisitEntity>)

    @Query("DELETE FROM vet_visits WHERE id = :id")
    suspend fun deleteVetVisitById(id: String)

    @Query("DELETE FROM vet_visits WHERE birdId = :birdId")
    suspend fun deleteVetVisitsByBird(birdId: String)

    // دستورات و توصیه‌های دامپزشک
    @Query("SELECT * FROM vet_orders ORDER BY completed ASC, createdAt DESC")
    fun observeAllVetOrders(): Flow<List<VetOrderEntity>>

    @Query("SELECT * FROM vet_orders ORDER BY completed ASC, createdAt DESC LIMIT :limit")
    fun observeVetOrders(limit: Int): Flow<List<VetOrderEntity>>

    @Query("SELECT instruction FROM vet_orders WHERE visitId = :visitId")
    suspend fun getVetOrderInstructionsByVisit(visitId: String): List<String>

    @Query("SELECT * FROM vet_orders ORDER BY completed ASC, createdAt DESC")
    suspend fun getAllVetOrdersOnce(): List<VetOrderEntity>

    @Upsert
    suspend fun upsertVetOrder(order: VetOrderEntity)

    @Upsert
    suspend fun insertVetOrders(orders: List<VetOrderEntity>)

    @Query("DELETE FROM vet_orders WHERE id = :id")
    suspend fun deleteVetOrderById(id: String)

    @Query("DELETE FROM vet_orders WHERE birdId = :birdId")
    suspend fun deleteVetOrdersByBird(birdId: String)

    // داروها
    @Query("SELECT * FROM medications ORDER BY startDate DESC, createdAt DESC")
    fun observeAllMedications(): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications ORDER BY startDate DESC, createdAt DESC LIMIT :limit")
    fun observeMedications(limit: Int): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications ORDER BY startDate DESC, createdAt DESC")
    suspend fun getAllMedicationsOnce(): List<MedicationEntity>

    @Upsert
    suspend fun upsertMedication(med: MedicationEntity)

    @Upsert
    suspend fun insertMedications(meds: List<MedicationEntity>)

    @Query("DELETE FROM medications WHERE id = :id")
    suspend fun deleteMedicationById(id: String)

    @Query("DELETE FROM medications WHERE birdId = :birdId")
    suspend fun deleteMedicationsByBird(birdId: String)

    // جلسات آموزش
    @Query("SELECT * FROM training_sessions ORDER BY date DESC, createdAt DESC")
    fun observeAllTrainingSessions(): Flow<List<TrainingSessionEntity>>

    @Query("SELECT * FROM training_sessions ORDER BY date DESC, createdAt DESC LIMIT :limit")
    fun observeTrainingSessions(limit: Int): Flow<List<TrainingSessionEntity>>

    @Query("SELECT * FROM training_sessions ORDER BY date DESC, createdAt DESC")
    suspend fun getAllTrainingSessionsOnce(): List<TrainingSessionEntity>

    @Upsert
    suspend fun upsertTrainingSession(session: TrainingSessionEntity)

    @Upsert
    suspend fun insertTrainingSessions(sessions: List<TrainingSessionEntity>)

    @Query("DELETE FROM training_sessions WHERE id = :id")
    suspend fun deleteTrainingSessionById(id: String)

    @Query("DELETE FROM training_sessions WHERE birdId = :birdId")
    suspend fun deleteTrainingSessionsByBird(birdId: String)

    // کلمات
    @Query("SELECT * FROM vocabulary ORDER BY learnedDate DESC, createdAt DESC")
    fun observeAllVocabulary(): Flow<List<VocabularyItemEntity>>

    @Query("SELECT * FROM vocabulary ORDER BY learnedDate DESC, createdAt DESC LIMIT :limit")
    fun observeVocabulary(limit: Int): Flow<List<VocabularyItemEntity>>

    @Query("SELECT * FROM vocabulary ORDER BY learnedDate DESC, createdAt DESC")
    suspend fun getAllVocabularyOnce(): List<VocabularyItemEntity>

    @Upsert
    suspend fun upsertVocabulary(item: VocabularyItemEntity)

    @Upsert
    suspend fun insertVocabulary(items: List<VocabularyItemEntity>)

    @Query("DELETE FROM vocabulary WHERE id = :id")
    suspend fun deleteVocabularyById(id: String)

    @Query("DELETE FROM vocabulary WHERE birdId = :birdId")
    suspend fun deleteVocabularyByBird(birdId: String)

    // تولیدمثل
    @Query("SELECT * FROM breeding_events ORDER BY date DESC, createdAt DESC")
    fun observeAllBreedingEvents(): Flow<List<BreedingEventEntity>>

    @Query("SELECT * FROM breeding_events ORDER BY date DESC, createdAt DESC LIMIT :limit")
    fun observeBreedingEvents(limit: Int): Flow<List<BreedingEventEntity>>

    @Query("SELECT * FROM breeding_events ORDER BY date DESC, createdAt DESC")
    suspend fun getAllBreedingEventsOnce(): List<BreedingEventEntity>

    @Upsert
    suspend fun upsertBreedingEvent(event: BreedingEventEntity)

    @Upsert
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

    // حذف اتمی یادآور همراه با سوابق تکمیل آن
    @Transaction
    suspend fun deleteReminderWithCompletions(reminderId: String) {
        deleteCompletionsByReminder(reminderId)
        deleteReminderById(reminderId)
    }

    // درج اتمی بسته داده‌های نمونه
    @Transaction
    suspend fun insertSeedBundle(
        birds: List<BirdEntity>,
        weights: List<WeightEntryEntity>,
        careLogs: List<CareLogEntity>,
        reminders: List<ReminderEntity>,
        vetVisits: List<VetVisitEntity>,
        vetOrders: List<VetOrderEntity>,
        medications: List<MedicationEntity>,
        vocabulary: List<VocabularyItemEntity>,
        training: List<TrainingSessionEntity>
    ) {
        if (birds.isNotEmpty()) insertBirds(birds)
        if (weights.isNotEmpty()) insertWeights(weights)
        if (careLogs.isNotEmpty()) insertCareLogs(careLogs)
        if (reminders.isNotEmpty()) insertReminders(reminders)
        if (vetVisits.isNotEmpty()) insertVetVisits(vetVisits)
        if (vetOrders.isNotEmpty()) insertVetOrders(vetOrders)
        if (medications.isNotEmpty()) insertMedications(medications)
        if (vocabulary.isNotEmpty()) insertVocabulary(vocabulary)
        if (training.isNotEmpty()) insertTrainingSessions(training)
    }

    // ذخیره اتمی ویزیت دامپزشک + یادآور پیگیری + دستورات استخراج‌شده
    @Transaction
    suspend fun saveVetVisitBundle(
        visit: VetVisitEntity,
        followUpReminder: ReminderEntity?,
        newOrders: List<VetOrderEntity>
    ) {
        upsertVetVisit(visit)
        if (followUpReminder != null) {
            upsertReminder(followUpReminder)
        }
        if (newOrders.isNotEmpty()) {
            insertVetOrders(newOrders)
        }
    }

    // ثبت اتمی انجام یادآور + ثبت لاگ‌های مراقبت روزانه مرتبط
    @Transaction
    suspend fun markOccurrenceDoneWithCareLogs(
        completion: ReminderCompletionEntity,
        careLogs: List<CareLogEntity>
    ) {
        upsertCompletion(completion)
        if (careLogs.isNotEmpty()) {
            insertCareLogs(careLogs)
        }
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

    // کش آفلاین مجله روزانه
    @Query("SELECT * FROM magazine_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getMagazineCache(cacheKey: String): MagazineCacheEntity?

    @Query("SELECT * FROM magazine_cache ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestMagazineCache(): MagazineCacheEntity?

    @Upsert
    suspend fun upsertMagazineCache(entry: MagazineCacheEntity)

    @Query("DELETE FROM magazine_cache")
    suspend fun clearMagazineCache()
}
