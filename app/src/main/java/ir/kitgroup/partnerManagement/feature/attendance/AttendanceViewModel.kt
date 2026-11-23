package ir.kitgroup.partnerManagement.feature.attendance

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.dao.AttendanceDao
import ir.kitgroup.partnerManagement.core.database.entity.AttendanceEntity
import ir.kitgroup.partnerManagement.core.ui.util.DateTimeParts
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import java.util.Calendar
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AttendanceViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val attendanceDao: AttendanceDao,
    private val mainPreferences: MainPreferences
) : ViewModel() {

    val todayRecords: StateFlow<List<AttendanceEntity>> = flow { emit(mainPreferences.getVisitorId()) }
        .flatMapLatest { id ->
            attendanceDao.observeSince(id, startOfToday())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _messages = MutableSharedFlow<Int>()
    val messages = _messages.asSharedFlow()

    /** ثبت ورود یا خروج (بر اساس آخرین رکورد امروز) با موقعیت GPS در صورت موجود بودن */
    fun registerAttendance() {
        if (_isRecording.value) return
        viewModelScope.launch {
            _isRecording.value = true
            try {
                val visitorId = mainPreferences.getVisitorId()
                if (visitorId.isBlank()) {
                    _messages.emit(R.string.msg_attendance_no_visitor)
                    return@launch
                }
                val nextType = if (attendanceDao.getLastForDate(visitorId, DateTimeParts.date(System.currentTimeMillis()))?.type == AttendanceEntity.TYPE_IN)
                    AttendanceEntity.TYPE_OUT else AttendanceEntity.TYPE_IN

                val location = currentLocation()
                attendanceDao.insert(
                    AttendanceEntity(
                        visitorId = visitorId,
                        type = nextType,
                        timestamp = System.currentTimeMillis(),
                        lat = location?.latitude,
                        lng = location?.longitude
                    )
                )
                // TODO: ارسال به وب‌سرویس (رکوردهای synced = false) پس از آماده شدن API
                _messages.emit(
                    if (location != null) R.string.msg_attendance_saved
                    else R.string.msg_attendance_saved_no_location
                )
            } finally {
                _isRecording.value = false
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(): Location? {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        if (!granted) return null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }

        for (provider in providers) {
            val fresh = withTimeoutOrNull(8_000L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    LocationManagerCompat.getCurrentLocation(
                        lm, provider, signal, ContextCompat.getMainExecutor(context)
                    ) { loc -> if (cont.isActive) cont.resume(loc) }
                }
            }
            if (fresh != null) return fresh
        }
        // آخرین موقعیت شناخته‌شده، اگر کمتر از ۲ دقیقه قدیمی باشد
        return providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .filter { System.currentTimeMillis() - it.time < 2 * 60_000L }
            .maxByOrNull { it.time }
    }

    private fun startOfToday(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
