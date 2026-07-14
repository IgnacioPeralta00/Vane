package com.pdm0126.overload.ui.screens.dashboard

import com.pdm0126.overload.domain.model.Routine

data class DashboardUiState(
    val isLoading: Boolean = true,
    val activeMicrocycle: Routine? = null,
    val activeSessionDayId: Long? = null
)