package com.example.data.db

import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// لایه مخزن (Repository) جهت تبدیل مدل‌های پایگاه داده به مدل‌های دامنه
class ParrotRepository(private val dao: ParrotDao) {

    companion object {
        const val DEFAULT_QUERY_LIMIT = 500
    }

    val birdsFlow: Flow<List<Bird>> = dao.observeBirds().map { list -> list.map { it.toDomain() } }
    fun weightsFlow(limit: Int = DEFAULT_QUERY_LIMIT): Flow<List<WeightEntry>> =
        dao.observeWeights(limit).map { list -> list.map { it.toDomain() } }
    val weightsFlow: Flow<List<WeightEntry>> = weightsFlow()

    fun observeWeightsForBirdPaged(birdId: String, limit: Int, offset: Int): Flow<List<WeightEntry>> =
        dao.observeWeightsForBirdPaged(birdId, limit, offset).map { list -> list.map { it.toDomain() } }

    fun careLogsFlow(limit: Int = DEFAULT_QUERY_LIMIT): Flow<List<CareLog>> =
        dao.observeCareLogs(limit).map { list -> list.map { it.toDomain() } }
    val careLogsFlow: Flow<List<CareLog>> = careLogsFlow()

    fun observeCareLogsForBirdPaged(birdId: String, limit: Int, offset: Int): Flow<List<CareLog>> =
        dao.observeCareLogsForBirdPaged(birdId, limit, offset).map { list -> list.map { it.toDomain() } }

    val remindersFlow: Flow<List<Reminder>> = dao.observeAllReminders().map { list -> list.map { it.toDomain() } }
    val completionsFlow: Flow<List<ReminderCompletion>> = dao.observeAllCompletions().map { list -> list.map { it.toDomain() } }

    fun vetVisitsFlow(limit: Int = DEFAULT_QUERY_LIMIT): Flow<List<VetVisit>> =
        dao.observeVetVisits(limit).map { list -> list.map { it.toDomain() } }
    val vetVisitsFlow: Flow<List<VetVisit>> = vetVisitsFlow()

    fun vetOrdersFlow(limit: Int = DEFAULT_QUERY_LIMIT): Flow<List<VetOrder>> =
        dao.observeVetOrders(limit).map { list -> list.map { it.toDomain() } }
    val vetOrdersFlow: Flow<List<VetOrder>> = vetOrdersFlow()

    fun medicationsFlow(limit: Int = DEFAULT_QUERY_LIMIT): Flow<List<Medication>> =
        dao.observeMedications(limit).map { list -> list.map { it.toDomain() } }
    val medicationsFlow: Flow<List<Medication>> = medicationsFlow()

    fun trainingSessionsFlow(limit: Int = DEFAULT_QUERY_LIMIT): Flow<List<TrainingSession>> =
        dao.observeTrainingSessions(limit).map { list -> list.map { it.toDomain() } }
    val trainingSessionsFlow: Flow<List<TrainingSession>> = trainingSessionsFlow()

    fun vocabularyFlow(limit: Int = DEFAULT_QUERY_LIMIT): Flow<List<VocabularyItem>> =
        dao.observeVocabulary(limit).map { list -> list.map { it.toDomain() } }
    val vocabularyFlow: Flow<List<VocabularyItem>> = vocabularyFlow()

    fun breedingEventsFlow(limit: Int = DEFAULT_QUERY_LIMIT): Flow<List<BreedingEvent>> =
        dao.observeBreedingEvents(limit).map { list -> list.map { it.toDomain() } }
    val breedingEventsFlow: Flow<List<BreedingEvent>> = breedingEventsFlow()

    suspend fun upsertBird(bird: Bird) = dao.upsertBird(bird.toEntity())
    suspend fun deleteBirdCascade(birdId: String) = dao.deleteBirdCascade(birdId)

    suspend fun upsertWeight(entry: WeightEntry) = dao.upsertWeight(entry.toEntity())
    suspend fun deleteWeight(id: String) = dao.deleteWeightById(id)

    suspend fun findCareLog(birdId: String, date: String, type: CareType): CareLog? =
        dao.findCareLog(birdId, date, type.name)?.toDomain()

    suspend fun upsertCareLog(log: CareLog) = dao.upsertCareLog(log.toEntity())
    suspend fun deleteCareLogById(id: String) = dao.deleteCareLogById(id)
    suspend fun deleteCareLogByBirdDateType(birdId: String, date: String, type: CareType) =
        dao.deleteCareLogByBirdDateType(birdId, date, type.name)

    suspend fun upsertReminder(reminder: Reminder) = dao.upsertReminder(reminder.toEntity())
    suspend fun deleteReminder(id: String) = dao.deleteReminderWithCompletions(id)

    suspend fun upsertCompletion(completion: ReminderCompletion) = dao.upsertCompletion(completion.toEntity())
    suspend fun deleteCompletionForOccurrence(reminderId: String, occurrenceDate: String) =
        dao.deleteCompletionForOccurrence(reminderId, occurrenceDate)

    suspend fun markOccurrenceDoneWithCareLogs(completion: ReminderCompletion, careLogs: List<CareLog>) =
        dao.markOccurrenceDoneWithCareLogs(
            completion = completion.toEntity(),
            careLogs = careLogs.map { it.toEntity() }
        )

    suspend fun upsertVetVisit(visit: VetVisit) = dao.upsertVetVisit(visit.toEntity())
    suspend fun saveVetVisitBundle(
        visit: VetVisit,
        followUpReminder: Reminder?,
        newOrders: List<VetOrder>
    ) = dao.saveVetVisitBundle(
        visit = visit.toEntity(),
        followUpReminder = followUpReminder?.toEntity(),
        newOrders = newOrders.map { it.toEntity() }
    )

    suspend fun getVetOrderInstructionsByVisit(visitId: String): List<String> =
        dao.getVetOrderInstructionsByVisit(visitId)

    suspend fun deleteVetVisit(id: String) = dao.deleteVetVisitById(id)

    suspend fun upsertVetOrder(order: VetOrder) = dao.upsertVetOrder(order.toEntity())
    suspend fun deleteVetOrder(id: String) = dao.deleteVetOrderById(id)

    suspend fun upsertMedication(med: Medication) = dao.upsertMedication(med.toEntity())
    suspend fun deleteMedication(id: String) = dao.deleteMedicationById(id)

    suspend fun upsertTrainingSession(session: TrainingSession) = dao.upsertTrainingSession(session.toEntity())
    suspend fun deleteTrainingSession(id: String) = dao.deleteTrainingSessionById(id)

    suspend fun upsertVocabulary(item: VocabularyItem) = dao.upsertVocabulary(item.toEntity())
    suspend fun deleteVocabulary(id: String) = dao.deleteVocabularyById(id)

    suspend fun upsertBreedingEvent(event: BreedingEvent) = dao.upsertBreedingEvent(event.toEntity())
    suspend fun deleteBreedingEvent(id: String) = dao.deleteBreedingEventById(id)

    suspend fun getAllRemindersOnce(): List<Reminder> = dao.getAllRemindersOnce().map { it.toDomain() }
    suspend fun getAllCompletionsOnce(): List<ReminderCompletion> = dao.getAllCompletionsOnce().map { it.toDomain() }
    suspend fun getAllBirdsOnce(): List<Bird> = dao.getAllBirdsOnce().map { it.toDomain() }
    suspend fun getAllCareLogsOnce(): List<CareLog> = dao.getAllCareLogsOnce().map { it.toDomain() }

    suspend fun clearDemoData() = dao.clearDemoData()

    suspend fun insertSeedBundle(
        birds: List<Bird>,
        weights: List<WeightEntry>,
        careLogs: List<CareLog>,
        reminders: List<Reminder>,
        vetVisits: List<VetVisit>,
        medications: List<Medication>,
        vocabulary: List<VocabularyItem>,
        training: List<TrainingSession>,
        vetOrders: List<VetOrder> = emptyList()
    ) {
        dao.insertSeedBundle(
            birds = birds.map { it.toEntity() },
            weights = weights.map { it.toEntity() },
            careLogs = careLogs.map { it.toEntity() },
            reminders = reminders.map { it.toEntity() },
            vetVisits = vetVisits.map { it.toEntity() },
            vetOrders = vetOrders.map { it.toEntity() },
            medications = medications.map { it.toEntity() },
            vocabulary = vocabulary.map { it.toEntity() },
            training = training.map { it.toEntity() }
        )
    }

    suspend fun getAllSnapshot(): DatabaseSnapshot = DatabaseSnapshot(
        birds = dao.getAllBirdsOnce().map { it.toDomain() },
        weights = dao.getAllWeightsOnce().map { it.toDomain() },
        careLogs = dao.getAllCareLogsOnce().map { it.toDomain() },
        reminders = dao.getAllRemindersOnce().map { it.toDomain() },
        completions = dao.getAllCompletionsOnce().map { it.toDomain() },
        vetVisits = dao.getAllVetVisitsOnce().map { it.toDomain() },
        medications = dao.getAllMedicationsOnce().map { it.toDomain() },
        training = dao.getAllTrainingSessionsOnce().map { it.toDomain() },
        vocabulary = dao.getAllVocabularyOnce().map { it.toDomain() },
        breeding = dao.getAllBreedingEventsOnce().map { it.toDomain() },
        vetOrders = dao.getAllVetOrdersOnce().map { it.toDomain() }
    )

    suspend fun restoreSnapshot(snapshot: DatabaseSnapshot) {
        dao.replaceAllData(
            birds = snapshot.birds.map { it.toEntity() },
            weights = snapshot.weights.map { it.toEntity() },
            careLogs = snapshot.careLogs.map { it.toEntity() },
            reminders = snapshot.reminders.map { it.toEntity() },
            completions = snapshot.completions.map { it.toEntity() },
            vetVisits = snapshot.vetVisits.map { it.toEntity() },
            medications = snapshot.medications.map { it.toEntity() },
            training = snapshot.training.map { it.toEntity() },
            vocabulary = snapshot.vocabulary.map { it.toEntity() },
            breeding = snapshot.breeding.map { it.toEntity() },
            vetOrders = snapshot.vetOrders.map { it.toEntity() }
        )
    }

    suspend fun getMagazineCache(cacheKey: String): MagazineCacheEntity? = dao.getMagazineCache(cacheKey)

    suspend fun getLatestMagazineCache(): MagazineCacheEntity? = dao.getLatestMagazineCache()

    suspend fun saveMagazineCache(cacheKey: String, dateISO: String, jsonPayload: String, updatedAt: Long) {
        dao.upsertMagazineCache(
            MagazineCacheEntity(
                cacheKey = cacheKey,
                dateISO = dateISO,
                jsonPayload = jsonPayload,
                updatedAt = updatedAt
            )
        )
    }
}

data class DatabaseSnapshot(
    val birds: List<Bird>,
    val weights: List<WeightEntry>,
    val careLogs: List<CareLog>,
    val reminders: List<Reminder>,
    val completions: List<ReminderCompletion>,
    val vetVisits: List<VetVisit>,
    val medications: List<Medication>,
    val training: List<TrainingSession>,
    val vocabulary: List<VocabularyItem>,
    val breeding: List<BreedingEvent>,
    val vetOrders: List<VetOrder> = emptyList()
)

// توابع نگاشت بین Entity و Domain Model
private fun BirdEntity.toDomain() = Bird(
    id = id,
    name = name,
    speciesId = speciesId,
    gender = runCatching { Gender.valueOf(gender) }.getOrDefault(Gender.UNKNOWN),
    birthday = birthday,
    adoptionDate = adoptionDate,
    photo = photo,
    cageNote = cageNote,
    notes = notes,
    createdAt = createdAt
)

private fun Bird.toEntity() = BirdEntity(
    id = id,
    name = name,
    speciesId = speciesId,
    gender = gender.name,
    birthday = birthday,
    adoptionDate = adoptionDate,
    photo = photo,
    cageNote = cageNote,
    notes = notes,
    createdAt = createdAt
)

private fun WeightEntryEntity.toDomain() = WeightEntry(id, birdId, grams, date, note, createdAt)
private fun WeightEntry.toEntity() = WeightEntryEntity(id, birdId, grams, date, note, createdAt)

private fun CareLogEntity.toDomain() = CareLog(
    id = id,
    birdId = birdId,
    date = date,
    type = runCatching { CareType.valueOf(type) }.getOrDefault(CareType.FED),
    note = note,
    photo = photo,
    createdAt = createdAt
)

private fun CareLog.toEntity() = CareLogEntity(id, birdId, date, type.name, note, photo, createdAt)

private fun ReminderEntity.toDomain() = Reminder(
    id = id,
    birdId = birdId,
    kind = runCatching { ReminderKind.valueOf(kind) }.getOrDefault(ReminderKind.CUSTOM),
    title = title,
    time = time,
    startDate = startDate,
    repeat = runCatching { RepeatType.valueOf(repeat) }.getOrDefault(RepeatType.DAILY),
    weekdays = weekdaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() },
    active = active,
    createdAt = createdAt
)

private fun Reminder.toEntity() = ReminderEntity(
    id = id,
    birdId = birdId,
    kind = kind.name,
    title = title,
    time = time,
    startDate = startDate,
    repeat = repeat.name,
    weekdaysCsv = weekdays.joinToString(","),
    active = active,
    createdAt = createdAt
)

private fun ReminderCompletionEntity.toDomain() = ReminderCompletion(
    id = id,
    reminderId = reminderId,
    occurrenceDate = occurrenceDate,
    status = runCatching { CompletionStatus.valueOf(status) }.getOrDefault(CompletionStatus.DONE),
    snoozeUntil = snoozeUntil,
    createdAt = createdAt
)

private fun ReminderCompletion.toEntity() = ReminderCompletionEntity(
    id = id,
    reminderId = reminderId,
    occurrenceDate = occurrenceDate,
    status = status.name,
    snoozeUntil = snoozeUntil,
    createdAt = createdAt
)

private fun VetVisitEntity.toDomain() = VetVisit(
    id = id,
    birdId = birdId,
    date = date,
    clinic = clinic,
    vetName = vetName,
    clinicPhone = clinicPhone,
    weightAtVisitGrams = weightAtVisitGrams,
    reason = reason,
    testsPerformed = testsPerformed,
    diagnosis = diagnosis,
    treatment = treatment,
    vetOrders = vetOrders,
    cost = cost,
    notes = notes,
    nextVisitDate = nextVisitDate,
    createdAt = createdAt
)

private fun VetVisit.toEntity() = VetVisitEntity(
    id = id,
    birdId = birdId,
    date = date,
    clinic = clinic,
    vetName = vetName,
    clinicPhone = clinicPhone,
    weightAtVisitGrams = weightAtVisitGrams,
    reason = reason,
    testsPerformed = testsPerformed,
    diagnosis = diagnosis,
    treatment = treatment,
    vetOrders = vetOrders,
    cost = cost,
    notes = notes,
    nextVisitDate = nextVisitDate,
    createdAt = createdAt
)

private fun VetOrderEntity.toDomain() = VetOrder(
    id = id,
    birdId = birdId,
    visitId = visitId,
    instruction = instruction,
    category = runCatching { VetOrderCategory.valueOf(category) }.getOrDefault(VetOrderCategory.GENERAL),
    dueDate = dueDate,
    completed = completed,
    createdAt = createdAt
)

private fun VetOrder.toEntity() = VetOrderEntity(
    id = id,
    birdId = birdId,
    visitId = visitId,
    instruction = instruction,
    category = category.name,
    dueDate = dueDate,
    completed = completed,
    createdAt = createdAt
)

private fun MedicationEntity.toDomain() = Medication(
    id = id,
    birdId = birdId,
    name = name,
    dose = dose,
    times = timesCsv.split(",").mapNotNull { runCatching { MedTimeSlot.valueOf(it.trim()) }.getOrNull() },
    startDate = startDate,
    endDate = endDate,
    notes = notes,
    createdAt = createdAt
)

private fun Medication.toEntity() = MedicationEntity(
    id = id,
    birdId = birdId,
    name = name,
    dose = dose,
    timesCsv = times.joinToString(",") { it.name },
    startDate = startDate,
    endDate = endDate,
    notes = notes,
    createdAt = createdAt
)

private fun TrainingSessionEntity.toDomain() = TrainingSession(
    id, birdId, date, minutes, skill, rating, note, createdAt
)

private fun TrainingSession.toEntity() = TrainingSessionEntity(
    id, birdId, date, minutes, skill, rating, note, createdAt
)

private fun VocabularyItemEntity.toDomain() = VocabularyItem(id, birdId, word, learnedDate, note, createdAt)
private fun VocabularyItem.toEntity() = VocabularyItemEntity(id, birdId, word, learnedDate, note, createdAt)

private fun BreedingEventEntity.toDomain() = BreedingEvent(
    id = id,
    birdId = birdId,
    date = date,
    type = runCatching { BreedingEventType.valueOf(type) }.getOrDefault(BreedingEventType.EGG_LAID),
    count = count,
    note = note,
    createdAt = createdAt
)

private fun BreedingEvent.toEntity() = BreedingEventEntity(
    id = id,
    birdId = birdId,
    date = date,
    type = type.name,
    count = count,
    note = note,
    createdAt = createdAt
)
