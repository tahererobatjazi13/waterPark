package ir.kitgroup.partnerManagement.feature.tracking

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.network.model.LatestTrackingDto
import ir.kitgroup.partnerManagement.core.ui.util.DataState
import ir.kitgroup.partnerManagement.core.ui.util.UiText
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import ir.kitgroup.partnerManagement.feature.tracking.repository.TrackingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LatestTrackingViewModel @Inject constructor(
    private val trackingRepository: TrackingRepository,
    private val mainPreferences: MainPreferences,
    private val appConfigDao: ir.kitgroup.partnerManagement.core.database.dao.AppConfigDao,
    @ApplicationContext private val context: Context
) : ViewModel() {


    private val _latestTracking =
        MutableStateFlow<DataState<List<LatestTrackingDto>>>(DataState.Idle)
    val latestTracking: StateFlow<DataState<List<LatestTrackingDto>>> =
        _latestTracking.asStateFlow()

    // خواندن کلید نقشه نشان از دیتابیس
    val neshanMapKey: StateFlow<String> = appConfigDao
        .observeConfig()
        .map { it?.neshanMobileMapKey.orEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ""
        )


    fun ensureLatestTrackingLoaded(
        date: String,
        isOnline: Boolean
    ) {
        viewModelScope.launch {
            fetchLatestTrackingByDate(
                date = date,
                isOnline = isOnline
            )
        }
    }

    fun retry(
        date: String,
        isOnline: Boolean
    ) {
        viewModelScope.launch {
            fetchLatestTrackingByDate(
                date = date,
                isOnline = isOnline
            )
        }
    }

    private suspend fun fetchLatestTrackingByDate(
        date: String,
        isOnline: Boolean
    ) {
        if (!isOnline) {
            _latestTracking.value = DataState.Error(
                UiText.StringResource(R.string.error_network_internet)
            )
            return
        }

        _latestTracking.value = DataState.Loading

        trackingRepository.fetchLatestTrackingByDate(
            date = date
        ).onSuccess { attendance ->
            _latestTracking.value = DataState.Success(attendance)
        }.onFailure { error ->
            _latestTracking.value = DataState.Error(
                UiText.DynamicString(
                    error.localizedMessage
                        ?: context.getString(R.string.msg_server_error)
                )
            )
        }
    }
}
