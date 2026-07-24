package com.pdm0126.vane.ui.screens.home.workout

import com.pdm0126.vane.domain.model.RoutineDay
import com.pdm0126.vane.domain.model.WorkoutSession
import com.pdm0126.vane.domain.model.WorkoutSet

data class ActiveWorkoutUiState(
    val isLoading: Boolean = true,
    val activeSession: WorkoutSession? = null,
    val activeDay: RoutineDay? = null,
    val sessionSets: List<WorkoutSet> = emptyList(),
    val lastSets: Map<String, List<WorkoutSet>> = emptyMap()
)