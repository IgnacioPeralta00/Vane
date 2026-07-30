package com.pdm0126.vane.ui.screens.routines.editor.day

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pdm0126.vane.VaneApplication
import com.pdm0126.vane.domain.model.Exercise
import com.pdm0126.vane.domain.model.RoutineDay
import com.pdm0126.vane.domain.repository.RoutineRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DayEditorUiState(
    val isLoading: Boolean = true,
    val day: RoutineDay? = null
)

class DayEditorViewModel(
    private val dayId: Long,
    private val routineRepository: RoutineRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DayEditorUiState())
    val uiState: StateFlow<DayEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            routineRepository.getRoutineDay(dayId).collect { routineDay ->
                _uiState.update { it.copy(isLoading = false, day = routineDay) }
            }
        }
    }

    fun addExercise(exerciseId: String) {
        viewModelScope.launch {
            val currentDay = routineRepository.getRoutineDay(dayId).firstOrNull()
            val nextOrder = (currentDay?.dayExercises?.maxOfOrNull { it.order } ?: 0) + 1

            routineRepository.addExercise(
                dayId = dayId,
                exerciseId = exerciseId,
                order = nextOrder,
                targetSets = 3,
                targetReps = null
            )
        }
    }

    fun getDayExercises() : List<Exercise>  {
        return uiState.value.day?.dayExercises?.map { it.exercise } ?: emptyList()
    }

    fun addExercises(exercises: List<Exercise>) {
        viewModelScope.launch {
            val currentDay = routineRepository.getRoutineDay(dayId).firstOrNull()
            val currentMaxOrder = currentDay?.dayExercises?.maxOfOrNull { it.order } ?: 0
            routineRepository.addExercises(dayId, exercises, currentMaxOrder)
        }
    }

    fun updateTargetSets(dayExerciseId: Long, newSets: Int) {
        if (newSets in 1..10) {
            viewModelScope.launch {
                routineRepository.updateTargetSets(dayExerciseId, newSets)
            }
        }
    }
    fun updateTargetReps(dayExerciseId: Long, newReps: Int?) {
        if (newReps == null || newReps in 1..20) {
            viewModelScope.launch {
                routineRepository.updateTargetReps(dayExerciseId, newReps)
            }
        }
    }

    fun removeExercise(dayExerciseId: Long?) {
        viewModelScope.launch { routineRepository.removeExercise(dayExerciseId) }
    }

    fun updateDayName(newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            routineRepository.updateDayFocus(dayId, newName.trim())
        }
    }

    fun deleteDay() {
        viewModelScope.launch {
            routineRepository.deleteDay(dayId)
        }
    }

    companion object {
        fun provideFactory(dayId: Long) = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as VaneApplication
                DayEditorViewModel(dayId, app.vaneProvider.provideRoutineRepository())
            }
        }
    }
}

