package ir.kitgroup.partnerManagement.feature.profile.ui

import ir.kitgroup.partnerManagement.core.database.dao.AppConfigDao
import ir.kitgroup.partnerManagement.core.database.entity.AppConfigEntity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.core.repository.AppConfigRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject


@HiltViewModel
class CenterInfoViewModel @Inject constructor(
    appConfigRepository: AppConfigRepository
) : ViewModel() {

    val centerInfo: StateFlow<AppConfigEntity?> =
        appConfigRepository.observeConfig()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null
            )
}
