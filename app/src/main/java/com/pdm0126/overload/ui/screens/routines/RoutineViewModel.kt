package com.pdm0126.overload.ui.screens.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pdm0126.overload.OverloadApplication
import com.pdm0126.overload.domain.model.TrainingSplit
import com.pdm0126.overload.domain.repository.RoutineRepository
import com.pdm0126.overload.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RoutineViewModel(
    private val routineRepository: RoutineRepository,
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoutinesUiState())
    val uiState: StateFlow<RoutinesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                routineRepository.getAllRoutines(),
                workoutRepository.getActiveSession()
            ) { microcycles, activeSession ->
                val activeId = microcycles.find { it.isActive }?.routineId
                val sortedMicrocycles = microcycles.sortedByDescending { it.isActive }

                RoutinesUiState(
                    savedMicrocycles = sortedMicrocycles,
                    activeMicrocycleId = activeId,
                    isWorkoutSessionActive = activeSession != null
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }
    fun createMicrocycleFromBlueprint(trainingSplit: TrainingSplit) {
        viewModelScope.launch {
            val state = _uiState.value
            val isFirst = state.savedMicrocycles.isEmpty()

            val newMicrocycleId = routineRepository.createRoutine(
                name = "Nuevo: ${trainingSplit.name}",
                trainingSplit = trainingSplit.name,
                isActive = isFirst
            )
            trainingSplit.defaultDays.forEachIndexed { index, dayName ->
                routineRepository.addDay(
                    routineId = newMicrocycleId,
                    order = index + 1,
                    focus = dayName
                )
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as OverloadApplication
                RoutineViewModel(
                    routineRepository = app.overloadProvider.provideRoutineRepository(),
                    workoutRepository = app.overloadProvider.provideWorkoutRepository()
                )
            }
        }
    }
}

