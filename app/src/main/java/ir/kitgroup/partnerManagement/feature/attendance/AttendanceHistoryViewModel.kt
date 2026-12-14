package ir.kitgroup.partnerManagement.feature.attendance

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.network.model.AttendanceDto
import ir.kitgroup.partnerManagement.core.ui.util.DataState
import ir.kitgroup.partnerManagement.core.ui.util.UiText
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import ir.kitgroup.partnerManagement.feature.attendance.repository.AttendanceRepository
import ir.kitgroup.partnerManagement.feature.tracking.repository.TrackingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AttendanceHistoryViewModel @Inject constructor(
    private val attendanceRepository: AttendanceRepository,
    private val mainPreferences: MainPreferences,
    @ApplicationContext private val context: Context
) : ViewModel() {


    private val _attendanceState =
        MutableStateFlow<DataState<List<AttendanceDto>>>(DataState.Idle)
    val attendanceState: StateFlow<DataState<List<AttendanceDto>>> =
        _attendanceState.asStateFlow()
    fun ensureAttendanceLoaded(
        targetVisitorId: String?,
        date: String,
        isOnline: Boolean
    ) {
        viewModelScope.launch {
            val finalVisitorId = targetVisitorId
                ?.takeIf { it.isNotBlank() }
                ?: mainPreferences.getVisitorId()

            fetchAttendanceByDate(
                visitorId = finalVisitorId,
                date = date,
                isOnline = isOnline
            )
        }
    }

    fun retry(
        visitorId: String?,
        date: String,
        isOnline: Boolean
    ) {
        viewModelScope.launch {
            val finalVisitorId = visitorId
                ?.takeIf { it.isNotBlank() }
                ?: mainPreferences.getVisitorId()

            fetchAttendanceByDate(
                visitorId = finalVisitorId,
                date = date,
                isOnline = isOnline
            )
        }
    }

    private suspend fun fetchAttendanceByDate(
        visitorId: String,
        date: String,
        isOnline: Boolean
    ) {
        if (!isOnline) {
            _attendanceState.value = DataState.Error(
                UiText.StringResource(R.string.error_network_internet)
            )
            return
        }

        _attendanceState.value = DataState.Loading

        attendanceRepository.fetchAttendanceByDate(
            visitorId = visitorId,
            date = date
        ).onSuccess { attendance ->
            _attendanceState.value = DataState.Success(attendance)
        }.onFailure { error ->
            _attendanceState.value = DataState.Error(
                UiText.DynamicString(
                    error.localizedMessage
                        ?: context.getString(R.string.msg_server_error)
                )
            )
        }
    }

}
