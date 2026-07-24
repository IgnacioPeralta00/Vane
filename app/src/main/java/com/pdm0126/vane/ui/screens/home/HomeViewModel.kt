package com.pdm0126.vane.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pdm0126.vane.VaneApplication
import com.pdm0126.vane.domain.repository.RoutineRepository
import com.pdm0126.vane.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class HomeViewModel(
    private val routineRepository: RoutineRepository,
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                routineRepository.getActiveRoutine(),
                workoutRepository.getActiveSession()
            ) { routine, activeSession ->
                HomeUiState(
                    isLoading = false,
                    activeRoutine = routine,
                    activeSessionDayId = activeSession?.dayId
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun startWorkout(dayId: Long, onSessionStarted: () -> Unit) {
        viewModelScope.launch {
            workoutRepository.startSession(dayId)
            onSessionStarted()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as VaneApplication
                HomeViewModel(
                    routineRepository = app.vaneProvider.provideRoutineRepository(),
                    workoutRepository = app.vaneProvider.provideWorkoutRepository()
                )
            }
        }
    }
}