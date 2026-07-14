package com.pdm0126.overload.ui.screens.home

import com.pdm0126.overload.domain.model.Routine

data class HomeUiState(
    val isLoading: Boolean = true,
    val activeRoutine: Routine? = null,
    val activeSessionDayId: Long? = null
)