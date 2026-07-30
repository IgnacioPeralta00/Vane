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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class FilterState(
    val muscles: List<String>,
    val mechanic: String?,
    val query: String
)

class LibraryViewModel(
    private val exerciseRepository: ExerciseRepository
) : ViewModel() {

    private val _selectedTabIndex = MutableStateFlow(0)
    private val _selectedMuscles = MutableStateFlow<List<String>>(emptyList())
    private val _selectedMechanic = MutableStateFlow<String?>(null)
    private val _query = MutableStateFlow("")
    private val _remoteState = MutableStateFlow(RemoteState())
    private val _selectedExercises = MutableStateFlow<Set<Exercise>>(emptySet())

    private val _filtersFlow = combine(_selectedMuscles, _selectedMechanic, _query) { muscles, mechanic, query ->
        FilterState(muscles, mechanic, query)
    }
    private val _localProcessedFlow = combine(exerciseRepository.getLocalExercises(), _filtersFlow) { localDb, filters ->
        val allLocalIds = localDb.map { it.id }.toSet() // BUG SOLUCIONADO: Mapea antes de filtrar
        val filteredList = localDb.applyFilters(filters.muscles, filters.mechanic, filters.query)
        Pair(allLocalIds, filteredList)
    }
    private val _remoteProcessedFlow = combine(_remoteState, _filtersFlow) { remote, filters ->
        remote.copy(results = remote.results.applyFilters(filters.muscles, filters.mechanic, filters.query))
    }
    val uiState: StateFlow<LibraryUiState> = combine(
        _localProcessedFlow,
        _remoteProcessedFlow,
        _selectedTabIndex,
        _selectedExercises,
        _filtersFlow
    ) { (allLocalIds, filteredLocal), processedRemote, tabIndex, selected, filters ->
        LibraryUiState(
            selectedTabIndex = tabIndex,
            localExercises = filteredLocal,
            localExercisesIds = allLocalIds,
            selectedMuscles = filters.muscles,
            selectedMechanic = filters.mechanic,
            query = filters.query,
            remoteState = processedRemote,
            selectedExercises = selected.toList()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState()
    )

    private fun List<Exercise>.applyFilters(muscles: List<String>, mechanic: String?, query: String): List<Exercise> {
        return this.filter { exercise ->
            val matchesMuscles = muscles.isEmpty() || muscles.any { exercise.muscleGroup.equals(it, ignoreCase = true) }
            val matchesMechanic = mechanic == null || exercise.mechanic.equals(mechanic, ignoreCase = true)
            val matchesQuery = query.isBlank() || exercise.name.contains(query, ignoreCase = true)
            matchesMuscles && matchesMechanic && matchesQuery
        }
    }

    fun onTabSelected(index: Int) {
        if (_selectedTabIndex.value != index) {
            _selectedTabIndex.value = index
            if (index == 1 && _query.value.isNotBlank()) searchRemoteExercises()
        }
    }

    fun onSearchQueryChanged(query: String) {
        _query.value = query
        if (query.isBlank() && _selectedTabIndex.value == 1) {
            _remoteState.value = RemoteState()
        }
    }

    fun onMuscleFilterSelected(muscle: String?) {
        if (muscle == null) {
            _selectedMuscles.value = emptyList()
        } else {
            _selectedMuscles.update { current ->
                if (current.contains(muscle)) current - muscle else current + muscle
            }
        }
    }
    fun onMechanicFilterSelected(mechanic: String?) {
        _selectedMechanic.value = if (_selectedMechanic.value == mechanic) null else mechanic
    }

    fun searchRemoteExercises() {
        if (_query.value.isBlank() || _selectedTabIndex.value != 1) return
        viewModelScope.launch {
            _remoteState.value = RemoteState(isLoading = true, errorMessage = null)
            exerciseRepository.getRemoteExercises(_query.value)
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
        if (!uiState.value.localExercisesIds.contains(exercise.id)) {
            exerciseRepository.saveRemoteExerciseToLocal(exercise)
        }
    }

    suspend fun saveSelectedExercises(exercises: List<Exercise>) {
        val newExercises = exercises.filter { exercise ->
            !uiState.value.localExercisesIds.contains(exercise.id)
        }
        if (newExercises.isNotEmpty()) {
            exerciseRepository.saveExercisesToLocal(newExercises)
        }
    }

    fun isExerciseSelected(exercise: Exercise): Boolean = _selectedExercises.value.contains(exercise)

    fun toggleExerciseSelection(exercise: Exercise) {
        _selectedExercises.update { current ->
            if (current.contains(exercise)) current - exercise else current + exercise
        }
    }

    fun clearSelectedExercises() {
        _selectedExercises.value = emptySet()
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