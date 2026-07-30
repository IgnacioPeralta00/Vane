package com.pdm0126.vane.ui.screens.library

import com.pdm0126.vane.domain.model.Exercise

data class LibraryUiState(
    val selectedTabIndex: Int = 0,
    val localExercises: List<Exercise> = emptyList(),
    val filters: SearchFilters = SearchFilters(),
    val remoteState: RemoteState = RemoteState(),
    val selectedExercises: Set<Exercise> = emptySet()
)

data class SearchFilters(
    val query: String = "",
    val muscles: List<String> = emptyList(),
    val mechanic: String? = null
)

data class RemoteState(
    val isLoading: Boolean = false,
    val results: List<Exercise> = emptyList(),
    val errorMessage: String? = null
)


