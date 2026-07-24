package com.pdm0126.vane.ui.screens.detail

import com.pdm0126.vane.domain.model.Exercise

data class DetailUiState(
    val isLoading: Boolean = true,
    val exercise: Exercise? = null,
    val isBookmarked: Boolean = false,
    val errorMessage: String? = null,
    val isWorkoutSessionActive: Boolean = false
)
