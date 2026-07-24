package com.pdm0126.vane.ui.screens.routines

import com.pdm0126.vane.domain.model.Routine

data class RoutinesUiState(
    val savedRoutines: List<Routine> = emptyList(),
    val activeRoutineId: Long? = null,
    val isWorkoutSessionActive: Boolean = false
)

