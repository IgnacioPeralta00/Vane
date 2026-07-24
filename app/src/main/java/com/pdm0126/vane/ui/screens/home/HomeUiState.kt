package com.pdm0126.vane.ui.screens.home

import com.pdm0126.vane.domain.model.Routine

data class HomeUiState(
    val isLoading: Boolean = true,
    val activeRoutine: Routine? = null,
    val activeSessionDayId: Long? = null
)