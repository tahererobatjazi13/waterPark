package ir.kitgroup.partnerManagement.feature.dashboard.ui

import ir.kitgroup.partnerManagement.core.network.model.StatisticDto

data class DashboardUiState(
    val isLoading: Boolean = false,
    val reportData: StatisticDto? = null,
    val errorMessage: String? = null
)
