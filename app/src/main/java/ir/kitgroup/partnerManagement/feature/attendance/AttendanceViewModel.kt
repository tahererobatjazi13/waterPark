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
import ir.kitgroup.partnerManagement.core.ui.util.AppErrorMapper
import ir.kitgroup.partnerManagement.core.ui.util.AttendanceType
import ir.kitgroup.partnerManagement.core.ui.util.DateTimeParts
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.core.ui.util.UiText
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import ir.kitgroup.partnerManagement.feature.attendance.model.CreateAttendanceRequest
import ir.kitgroup.partnerManagement.feature.attendance.repository.AttendanceRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject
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
    private val attendanceRepository: AttendanceRepository,
    private val mainPreferences: MainPreferences
) : ViewModel() {

    val todayRecords: StateFlow<List<AttendanceEntity>> = flow { emit(mainPreferences.getVisitorId()) }
        .flatMapLatest { id ->
            attendanceDao.observeSince(id, startOfToday())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _uiEvent = MutableSharedFlow<UiEvent>(extraBufferCapacity = 1)
    val uiEvent = _uiEvent.asSharedFlow()

    /** ثبت هوشمند ورود (1) یا خروج (2) با پشتیبانی کامل از حالت آفلاین */
    fun registerAttendance() {
        if (_isRecording.value) return
        viewModelScope.launch {
            _isRecording.value = true
            try {
                val visitorId = mainPreferences.getVisitorId()
                if (visitorId.isBlank()) {
                    _uiEvent.emit(UiEvent.ShowError(UiText.StringResource(R.string.msg_attendance_no_visitor)))
                    return@launch
                }

                // تشخیص نوع تردد بر اساس آخرین رکورد امروز (ورود = 1، خروج = 2)
                val todayDateStr = DateTimeParts.date(System.currentTimeMillis())
                val lastRecord = attendanceDao.getLastForDate(visitorId, todayDateStr)

                val nextType = if (lastRecord?.attendanceType == AttendanceType.ENTRY.value) {
                    AttendanceType.EXIT.value
                } else {
                    AttendanceType.ENTRY.value
                }

                val location = currentLocation()
                val timestamp = System.currentTimeMillis()

                val dateFormatted = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timestamp))
                val timeFormatted = SimpleDateFormat("HH:mm", Locale.US).format(Date(timestamp))

                val entity = AttendanceEntity(
                    visitorId = visitorId,
                    attendanceType = nextType,
                    timestamp = timestamp,
                    date = dateFormatted,
                    time = timeFormatted,
                    latitude = location?.latitude,
                    longitude = location?.longitude,
                    synced = false
                )

                val request = CreateAttendanceRequest(
                    visitorId = visitorId,
                    attendanceDate = dateFormatted,
                    attendanceTime = timeFormatted,
                    attendanceType = nextType,
                    latitude = location?.latitude ?: 0.0,
                    longitude = location?.longitude ?: 0.0
                )

                val result = attendanceRepository.createAttendance(entity, request)


                result.fold(

                    onSuccess = { serverMsg ->

                        val msg = if (!serverMsg.isNullOrBlank()) {
                            UiText.DynamicString(serverMsg)
                        } else {
                            UiText.StringResource(
                                R.string.msg_attendance_saved
                            )
                        }

                        // نمایش پیام ثبت موفق
                        _uiEvent.emit(UiEvent.ShowMessage(msg))

                        /*   // همگام‌سازی داشبورد در پس‌زمینه
                           viewModelScope.launch {
                               runCatching {
                                   attendanceRepository.refreshDashboardData()
                               }
                           }*/
                    },

                    onFailure = { error ->

                        // خطا را با خطای واقعی جایگزین پیام آفلاین عمومی کن
                        _uiEvent.emit(
                            UiEvent.ShowError(AppErrorMapper.map(error))
                        )
                    }
                )

            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(e)))
            } finally {
                _isRecording.value = false
            }
        }
    }


    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(): Location? {

        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) return null

        val lm = context.getSystemService(
            Context.LOCATION_SERVICE
        ) as LocationManager

        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER
        ).filter {
            runCatching { lm.isProviderEnabled(it) }
                .getOrDefault(false)
        }

        fun isValid(location: Location): Boolean {
            return location.latitude in -90.0..90.0 &&
                    location.longitude in -180.0..180.0 &&
                    (location.latitude != 0.0 || location.longitude != 0.0) &&
                    System.currentTimeMillis() - location.time < 2 * 60_000L
        }

        // ابتدا آخرین موقعیت معتبر؛ بدون انتظار
        val lastKnown = providers
            .mapNotNull {
                runCatching { lm.getLastKnownLocation(it) }.getOrNull()
            }
            .filter(::isValid)
            .maxByOrNull { it.time }

        if (lastKnown != null) return lastKnown

        // در صورت نبود موقعیت قبلی، دریافت موقعیت جدید
        for (provider in providers) {

            val fresh = withTimeoutOrNull(2_500L) {
                suspendCancellableCoroutine<Location?> { cont ->

                    val signal = CancellationSignal()

                    cont.invokeOnCancellation {
                        signal.cancel()
                    }

                    LocationManagerCompat.getCurrentLocation(
                        lm,
                        provider,
                        signal,
                        ContextCompat.getMainExecutor(context)
                    ) { location ->
                        if (cont.isActive) {
                            cont.resume(location, onCancellation = null)
                        }
                    }
                }
            }

            if (fresh != null && isValid(fresh)) {
                return fresh
            }
        }

        return null
    }

    private fun startOfToday(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
