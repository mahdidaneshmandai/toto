package com.example.ui.viewmodel

import com.example.data.db.ParrotRepository
import com.example.data.db.SettingsDataStore
import com.example.data.model.*
import com.example.domain.service.PremiumLimits
import com.example.domain.service.PremiumService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

// وضعیت جامع و واکنش‌گرای برنامه طوطی‌یار
data class ParrotUiState(
    val isLoading: Boolean = true,
    val settings: AppSettings = AppSettings(),
    val birds: List<Bird> = emptyList(),
    val selectedBird: Bird? = null,
    val weights: List<WeightEntry> = emptyList(),
    val careLogs: List<CareLog> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
    val completions: List<ReminderCompletion> = emptyList(),
    val vetVisits: List<VetVisit> = emptyList(),
    val vetOrders: List<VetOrder> = emptyList(),
    val medications: List<Medication> = emptyList(),
    val trainingSessions: List<TrainingSession> = emptyList(),
    val vocabulary: List<VocabularyItem> = emptyList(),
    val breedingEvents: List<BreedingEvent> = emptyList()
) {
    val limits: PremiumLimits get() = PremiumService.limitsFor(settings.isPremium)
}

private data class Tuple5<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

internal fun buildParrotUiStateFlow(
    settingsStore: SettingsDataStore,
    repository: ParrotRepository,
    scope: CoroutineScope
): StateFlow<ParrotUiState> {
    val dataFlowA = combine(
        settingsStore.settingsFlow,
        repository.birdsFlow,
        repository.weightsFlow,
        repository.careLogsFlow,
        repository.remindersFlow
    ) { settings, birds, weights, careLogs, reminders ->
        Tuple5(settings, birds, weights, careLogs, reminders)
    }

    val dataFlowB = combine(
        repository.completionsFlow,
        repository.vetVisitsFlow,
        repository.medicationsFlow,
        repository.trainingSessionsFlow,
        repository.vocabularyFlow
    ) { completions, vetVisits, medications, training, vocab ->
        Tuple5(completions, vetVisits, medications, training, vocab)
    }

    val dataFlowC = combine(
        repository.breedingEventsFlow,
        repository.vetOrdersFlow
    ) { breeding, vetOrders ->
        breeding to vetOrders
    }

    return combine(
        dataFlowA,
        dataFlowB,
        dataFlowC
    ) { a, b, c ->
        val selected = a.second.firstOrNull { it.id == a.first.selectedBirdId } ?: a.second.firstOrNull()
        ParrotUiState(
            isLoading = false,
            settings = a.first,
            birds = a.second,
            selectedBird = selected,
            weights = a.third,
            careLogs = a.fourth,
            reminders = a.fifth,
            completions = b.first,
            vetVisits = b.second,
            vetOrders = c.second,
            medications = b.third,
            trainingSessions = b.fourth,
            vocabulary = b.fifth,
            breedingEvents = c.first
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ParrotUiState()
    )
}
