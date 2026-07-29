package com.pdm0126.vane.ui.screens.library

import com.pdm0126.vane.domain.model.Exercise

data class LibraryUiState(
    val selectedTabIndex: Int = 0,
    val localExercises: List<Exercise> = emptyList(),
    val localExercisesIds: Set<String> = emptySet(),
    val selectedMuscles: List<String> = emptyList(),
    val selectedMechanic: String? = null,
    val query: String = "",
    val remoteState: RemoteState = RemoteState(),
    val selectedExercises: List<Exercise> = emptyList()
)

data class RemoteState(
    val isLoading: Boolean = false,
    val results: List<Exercise> = emptyList(),
    val errorMessage: String? = null
)

data class SelectedExercises(
    val selectedExercises: List<Exercise> = emptyList()
)


