package com.example.domain.usecase

import com.example.ai.MagazineUiState
import com.example.ai.ParrotMagazineService
import com.example.util.JalaliUtils

// عملیات دریافت، کش آفلاین و وضعیت نمایش مجله علمی روزانه
class MagazineUseCase(
    private val magazineService: ParrotMagazineService,
    private val todayIsoProvider: () -> String = { JalaliUtils.todayISO() }
) {
    suspend fun loadInitialCachedState(): MagazineUiState? {
        val cached = magazineService.getCachedEdition() ?: return null
        val (cachedDate, articles) = cached
        return MagazineUiState.Success(
            articles = articles,
            dateISO = cachedDate,
            fromCache = true,
            isStale = cachedDate != todayIsoProvider()
        )
    }

    suspend fun refreshDailyMagazine(forceRefresh: Boolean): MagazineUiState {
        return magazineService.fetchDailyMagazine(forceRefresh = forceRefresh)
    }
}
