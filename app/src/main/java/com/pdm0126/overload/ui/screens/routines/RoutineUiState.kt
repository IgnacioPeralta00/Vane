package com.pdm0126.overload.ui.screens.routines

import com.pdm0126.overload.domain.model.Routine

data class RoutinesUiState(
    val savedRoutines: List<Routine> = emptyList(),
    val activeRoutineId: Long? = null,
    val isWorkoutSessionActive: Boolean = false
)

