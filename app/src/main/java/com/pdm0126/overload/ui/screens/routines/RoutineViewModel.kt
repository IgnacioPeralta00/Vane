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
            ) { routines, activeSession ->
                val activeId = routines.find { it.isActive }?.routineId
                val sortedRoutines = routines.sortedByDescending { it.isActive }

                RoutinesUiState(
                    savedRoutines = sortedRoutines,
                    activeRoutineId = activeId,
                    isWorkoutSessionActive = activeSession != null
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }
    fun createRoutineFromBlueprint(trainingSplit: TrainingSplit) {
        viewModelScope.launch {
            val state = _uiState.value
            val isFirst = state.savedRoutines.isEmpty()

            val newRoutineId = routineRepository.createRoutine(
                name = "Nuevo: ${trainingSplit.name}",
                trainingSplit = trainingSplit.name,
                isActive = isFirst
            )
            trainingSplit.defaultDays.forEachIndexed { index, dayName ->
                routineRepository.addDay(
                    routineId = newRoutineId,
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

