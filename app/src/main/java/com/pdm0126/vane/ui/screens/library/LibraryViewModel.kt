package com.pdm0126.vane.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pdm0126.vane.VaneApplication
import com.pdm0126.vane.domain.model.Exercise
import com.pdm0126.vane.domain.repository.ExerciseRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val exerciseRepository: ExerciseRepository
) : ViewModel() {

    private val _selectedTabIndex = MutableStateFlow(0)
    private val _filters = MutableStateFlow(SearchFilters())
    private val _remoteState = MutableStateFlow(RemoteState())
    private val _selectedExercises = MutableStateFlow<Set<Exercise>>(emptySet())

    private val _rawLocalExercises = exerciseRepository.getLocalExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _localProcessedFlow = combine(_rawLocalExercises, _filters) { localEx, filters ->
        localEx.applyFilters(filters)
    }

    private val _remoteProcessedFlow = combine(_remoteState, _filters) { remote, filters ->
        remote.copy(results = remote.results.applyFilters(filters))
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        _localProcessedFlow,
        _remoteProcessedFlow,
        _selectedTabIndex,
        _selectedExercises,
        _filters
    ) { filteredLocal, processedRemote, tabIndex, selectedExercises, currentFilters ->
        LibraryUiState(
            selectedTabIndex = tabIndex,
            localExercises = filteredLocal,
            filters = currentFilters,
            remoteState = processedRemote,
            selectedExercises = selectedExercises
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState()
    )

    private fun List<Exercise>.applyFilters(filters: SearchFilters): List<Exercise> {
        return this.filter { exercise ->
            val matchesMuscles = filters.muscles.isEmpty() || filters.muscles.any { exercise.muscleGroup.equals(it, ignoreCase = true) }
            val matchesMechanic = filters.mechanic == null || exercise.mechanic.equals(filters.mechanic, ignoreCase = true)
            val matchesQuery = filters.query.isBlank() || exercise.name.contains(filters.query, ignoreCase = true)
            matchesMuscles && matchesMechanic && matchesQuery
        }
    }

    fun onTabSelected(index: Int) {
        if (_selectedTabIndex.value != index) {
            _selectedTabIndex.value = index
            if (index == 1 && _filters.value.query.isNotBlank()) searchRemoteExercises()
        }
    }

    fun onSearchQueryChanged(query: String) {
        _filters.update { it.copy(query = query) }
        if (query.isBlank() && _selectedTabIndex.value == 1) {
            _remoteState.value = RemoteState()
        }
    }

    fun onMuscleFilterSelected(muscle: String?) {
        _filters.update { current ->
            if (muscle == null) {
                current.copy(muscles = emptyList())
            } else {
                val newMuscles = if (current.muscles.contains(muscle)) current.muscles - muscle else current.muscles + muscle
                current.copy(muscles = newMuscles)
            }
        }
    }

    fun onMechanicFilterSelected(mechanic: String?) {
        _filters.update { current ->
            current.copy(mechanic = if (current.mechanic == mechanic) null else mechanic)
        }
    }

    fun searchRemoteExercises() {
        val query = _filters.value.query
        if (query.isBlank() || _selectedTabIndex.value != 1) return

        viewModelScope.launch {
            _remoteState.value = RemoteState(isLoading = true, errorMessage = null)
            exerciseRepository.getRemoteExercises(query)
                .onSuccess { remoteExercises ->
                    _remoteState.value = RemoteState(
                        results = remoteExercises,
                        errorMessage = if (remoteExercises.isEmpty()) "No se encontraron resultados" else null,
                        isLoading = false
                    )
                }
                .onFailure { error ->
                    _remoteState.value = RemoteState(
                        errorMessage = error.message ?: "Error desconocido",
                        isLoading = false
                    )
                }
        }
    }

    suspend fun saveExercise(exercise: Exercise) {
        val localIds = _rawLocalExercises.value.map { it.id }.toSet()
        if (!localIds.contains(exercise.id)) {
            exerciseRepository.saveRemoteExerciseToLocal(exercise)
        }
    }

    suspend fun saveSelectedExercises(exercises: List<Exercise>) {
        val localIds = _rawLocalExercises.value.map { it.id }.toSet()
        val newExercises = exercises.filter { !localIds.contains(it.id) }

        if (newExercises.isNotEmpty()) {
            exerciseRepository.saveExercisesToLocal(newExercises)
        }
    }

    fun toggleExerciseSelection(exercise: Exercise) {
        _selectedExercises.update { current ->
            if (current.contains(exercise)) current - exercise else current + exercise
        }
    }

    fun clearSelectedExercises() {
        viewModelScope.launch {
            delay(400)
            _selectedExercises.value = emptySet()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as VaneApplication
                LibraryViewModel(app.vaneProvider.provideExerciseRepository())
            }
        }
    }
}