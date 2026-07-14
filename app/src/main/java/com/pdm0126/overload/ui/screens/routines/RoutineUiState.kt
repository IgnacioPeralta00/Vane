package com.pdm0126.overload.ui.screens.routines

import com.pdm0126.overload.domain.model.Routine

data class RoutinesUiState(
    val savedMicrocycles: List<Routine> = emptyList(),
    val activeMicrocycleId: Long? = null,
    val isWorkoutSessionActive: Boolean = false
)

