package com.example.domain.usecase

import android.content.Context
import com.example.data.db.ParrotRepository
import com.example.data.model.*
import com.example.notifications.NotificationService
import com.example.security.InputSanitizer
import com.example.util.JalaliUtils
import java.util.UUID

// عملیات مراقبت روزانه، ویزیت دامپزشک، دستورات پزشک، داروها، آموزش و تولیدمثل
class HealthUseCase(
    private val appContext: Context,
    private val repository: ParrotRepository,
    private val scheduleAlarmFn: (Context, Reminder, Boolean) -> Unit = { ctx, rem, en ->
        NotificationService.scheduleNative(ctx, rem, en)
    }
) {
    suspend fun toggleCareLog(birdId: String, dateISO: String, type: CareType): String {
        val existing = repository.findCareLog(birdId, dateISO, type)
        return if (existing != null) {
            repository.deleteCareLogById(existing.id)
            "مورد «${type.labelFa}» حذف شد."
        } else {
            repository.upsertCareLog(
                CareLog(
                    id = UUID.randomUUID().toString(),
                    birdId = birdId,
                    date = dateISO,
                    type = type
                )
            )
            if (type.isWarning) {
                "علامت هشدار «${type.labelFa}» ثبت شد؛ لطفاً وضعیت پرنده را با دامپزشک بررسی کنید."
            } else {
                "«${type.labelFa}» ثبت شد."
            }
        }
    }

    suspend fun saveCareLogWithDetails(
        birdId: String,
        dateISO: String,
        type: CareType,
        note: String?,
        photo: String?
    ) {
        val existing = repository.findCareLog(birdId, dateISO, type)
        val item = CareLog(
            id = existing?.id ?: UUID.randomUUID().toString(),
            birdId = birdId,
            date = dateISO,
            type = type,
            note = note?.trim()?.ifBlank { null },
            photo = photo,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        repository.upsertCareLog(item)
    }

    suspend fun deleteCareLog(id: String) {
        repository.deleteCareLogById(id)
    }

    fun computeCareStreak(
        birdId: String,
        careLogs: List<CareLog>,
        todayISO: String = JalaliUtils.todayISO()
    ): Int {
        val loggedDates = careLogs
            .filter { it.birdId == birdId && (it.type == CareType.FED || it.type == CareType.WATER) }
            .map { it.date }
            .toSet()
        if (loggedDates.isEmpty()) return 0
        var streak = 0
        var checkDate = todayISO
        if (checkDate !in loggedDates) {
            val yesterday = JalaliUtils.addDaysISO(checkDate, -1)
            if (yesterday in loggedDates) checkDate = yesterday else return 0
        }
        while (checkDate in loggedDates) {
            streak++
            checkDate = JalaliUtils.addDaysISO(checkDate, -1)
        }
        return streak
    }

    suspend fun saveVetVisit(
        visit: VetVisit,
        autoCreateFollowUpReminder: Boolean,
        createOrderLinesFromVetOrders: Boolean,
        notificationsEnabled: Boolean
    ) {
        val finalVisit = if (visit.id.isBlank()) visit.copy(id = UUID.randomUUID().toString()) else visit
        val nextDate = finalVisit.nextVisitDate
        val followUpReminder = if (
            autoCreateFollowUpReminder &&
            !nextDate.isNullOrBlank() &&
            InputSanitizer.isValidIsoDate(nextDate)
        ) {
            Reminder(
                id = "vet_followup_${finalVisit.id}",
                birdId = finalVisit.birdId,
                kind = ReminderKind.VET,
                title = "مراجعه بعدی دامپزشک (${finalVisit.clinic ?: finalVisit.reason})",
                time = "10:00",
                startDate = nextDate,
                repeat = RepeatType.NONE,
                active = true
            )
        } else {
            null
        }

        val newOrders = if (createOrderLinesFromVetOrders && !finalVisit.vetOrders.isNullOrBlank()) {
            val existingOrdersForVisit = repository.getVetOrderInstructionsByVisit(finalVisit.id).toSet()
            finalVisit.vetOrders
                .split('\n', '؛')
                .map { it.trim().trimStart('-', '•', '*').trim() }
                .filter { it.length >= 3 && it !in existingOrdersForVisit }
                .distinct()
                .map { line ->
                    VetOrder(
                        id = UUID.randomUUID().toString(),
                        birdId = finalVisit.birdId,
                        visitId = finalVisit.id,
                        instruction = line,
                        category = VetOrderCategory.GENERAL,
                        dueDate = finalVisit.nextVisitDate,
                        completed = false
                    )
                }
        } else {
            emptyList()
        }

        repository.saveVetVisitBundle(
            visit = finalVisit,
            followUpReminder = followUpReminder,
            newOrders = newOrders
        )
        if (followUpReminder != null) {
            scheduleAlarmFn(appContext, followUpReminder, notificationsEnabled)
        }
    }

    suspend fun deleteVetVisit(id: String) = repository.deleteVetVisit(id)

    suspend fun saveVetOrder(order: VetOrder) {
        repository.upsertVetOrder(
            if (order.id.isBlank()) order.copy(id = UUID.randomUUID().toString()) else order
        )
    }

    suspend fun toggleVetOrderCompleted(order: VetOrder): VetOrder {
        val updated = order.copy(completed = !order.completed)
        repository.upsertVetOrder(updated)
        return updated
    }

    suspend fun deleteVetOrder(id: String) = repository.deleteVetOrder(id)

    suspend fun saveMedication(med: Medication) {
        repository.upsertMedication(
            if (med.id.isBlank()) med.copy(id = UUID.randomUUID().toString()) else med
        )
    }

    suspend fun deleteMedication(id: String) = repository.deleteMedication(id)

    suspend fun saveTrainingSession(session: TrainingSession) {
        repository.upsertTrainingSession(
            if (session.id.isBlank()) session.copy(id = UUID.randomUUID().toString()) else session
        )
    }

    suspend fun deleteTrainingSession(id: String) = repository.deleteTrainingSession(id)

    suspend fun saveVocabulary(item: VocabularyItem) {
        repository.upsertVocabulary(
            if (item.id.isBlank()) item.copy(id = UUID.randomUUID().toString()) else item
        )
    }

    suspend fun deleteVocabulary(id: String) = repository.deleteVocabulary(id)

    suspend fun saveBreedingEvent(event: BreedingEvent) {
        repository.upsertBreedingEvent(
            if (event.id.isBlank()) event.copy(id = UUID.randomUUID().toString()) else event
        )
    }

    suspend fun deleteBreedingEvent(id: String) = repository.deleteBreedingEvent(id)
}
