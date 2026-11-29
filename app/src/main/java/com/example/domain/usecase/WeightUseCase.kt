package com.example.domain.usecase

import com.example.data.db.ParrotRepository
import com.example.data.model.WeightEntry
import com.example.domain.service.WeightService
import com.example.domain.service.WeightStats
import java.util.UUID

// عملیات ثبت، ویرایش، حذف و تحلیل وزن پرنده‌ها
class WeightUseCase(
    private val repository: ParrotRepository
) {
    suspend fun saveWeight(entry: WeightEntry, replaceExistingSameDayId: String? = null): String {
        val id = replaceExistingSameDayId ?: entry.id.ifBlank { UUID.randomUUID().toString() }
        repository.upsertWeight(entry.copy(id = id))
        return id
    }

    suspend fun deleteWeight(id: String) {
        repository.deleteWeight(id)
    }

    fun computeStats(entries: List<WeightEntry>): WeightStats {
        return WeightService.computeStats(entries)
    }
}
