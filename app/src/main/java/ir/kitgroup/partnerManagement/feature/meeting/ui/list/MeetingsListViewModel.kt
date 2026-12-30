package ir.kitgroup.partnerManagement.feature.meeting.ui.list

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.core.database.dao.AppConfigDao
import ir.kitgroup.partnerManagement.core.database.model.MeetingWithDetail
import ir.kitgroup.partnerManagement.core.repository.MeetingRepository
import ir.kitgroup.partnerManagement.core.repository.NeshanRepository
import ir.kitgroup.partnerManagement.core.ui.util.AppErrorMapper
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.core.ui.util.UiText
import ir.kitgroup.partnerManagement.core.ui.util.formatJalaliDate
import ir.kitgroup.partnerManagement.core.usecase.CheckCanAddMeetingUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import ir.kitgroup.partnerManagement.core.database.dao.VisitSubjectDao
import ir.kitgroup.partnerManagement.core.database.dao.VisitorDao
import ir.kitgroup.partnerManagement.core.database.entity.VisitSubjectEntity
import ir.kitgroup.partnerManagement.core.database.entity.VisitorEntity
import ir.kitgroup.partnerManagement.core.network.NetworkResult

@HiltViewModel
class MeetingsListViewModel @Inject constructor(
    meetingRepository: MeetingRepository,
    private val appConfigDao: AppConfigDao,
    private val neshanRepository: NeshanRepository,
    private val visitorDao: VisitorDao,
    private val visitSubjectDao: VisitSubjectDao,
    private val checkCanAddMeetingUseCase: CheckCanAddMeetingUseCase
) : ViewModel() {

    // State برای موضوعات بازدید
    val visitSubjects: StateFlow<List<VisitSubjectEntity>> =
        visitSubjectDao.observeAll()
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    // Stateهای نگهداری فیلترهای جدید
    var selectedMeetingType by mutableStateOf<Int?>(null)
        private set

    var selectedSubjectId by mutableStateOf<String?>(null)
        private set

    fun onMeetingTypeSelected(type: Int?) {
        selectedMeetingType = type
    }

    fun onSubjectSelected(subjectId: String?) {
        selectedSubjectId = subjectId
    }

    private val _uiEvent = MutableSharedFlow<UiEvent>(extraBufferCapacity = 1)
    val uiEvent = _uiEvent.asSharedFlow()

    val meetings: StateFlow<List<MeetingWithDetail>?> =
        meetingRepository.observeAll()
            .catch { throwable ->
                if (throwable is CancellationException) throw throwable
                _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(throwable)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null
            )
    val visitors: StateFlow<List<VisitorEntity>> =
        visitorDao.observeAll()
            .catch { throwable ->
                if (throwable is CancellationException) throw throwable

                _uiEvent.emit(
                    UiEvent.ShowError(AppErrorMapper.map(throwable))
                )

                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    fun checkCanNavigateToAddMeeting(onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                val error = checkCanAddMeetingUseCase()

                if (error != null) {
                    _uiEvent.emit(UiEvent.ShowError(error))
                } else {
                    onSuccess()
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiEvent.emit(
                    UiEvent.ShowError(
                        UiText
                            .DynamicString("بررسی امکان ثبت بازدید ناموفق بود")
                    )
                )
            }
        }
    }

    // وضعیت‌های جدید در صورت نیاز در UiState یا متغیرهای ViewModel
    private val _isOptimizing = MutableStateFlow(false)
    val isOptimizing: StateFlow<Boolean> = _isOptimizing.asStateFlow()


    // State مربوط به نمایش دیالوگ تاریخ بهینه‌سازی
    var showOptimizationDatePicker by mutableStateOf(false)
        private set

    fun onOptimizeDateClicked() {
        showOptimizationDatePicker = true
    }

    fun onOptimizationDateDismissed() {
        showOptimizationDatePicker = false
    }

    // در MeetingsListViewModel.kt
    /*    fun optimizeRouteForDate(
            jalaliDate: String,
            onRouteReady: (sortedIds: List<String>) -> Unit
        ) {
            viewModelScope.launch {
                // استفاده از meetings.value به جای _meetings.value
                val allMeetings = meetings.value ?: emptyList()
                val meetingsOnDate = allMeetings.filter { item ->
                    val dateStr = formatJalaliDate(item.meeting.visitDate)
                    dateStr == jalaliDate &&
                            (item.organization?.latitude ?: 0.0) != 0.0 &&
                            (item.organization?.longitude ?: 0.0) != 0.0
                }

                if (meetingsOnDate.isEmpty()) {
                    _uiEvent.emit(UiEvent.ShowError(UiText.DynamicString("هیچ بازدیدی با مختصات معتبر برای این تاریخ یافت نشد.")))
                    return@launch
                }

                val waypointsParam = meetingsOnDate.joinToString("|") { item ->
                    "${item.organization?.latitude},${item.organization?.longitude}"
                }

                val apiKey = appConfigDao.getConfig()?.neshanApiKey.orEmpty()
                if (apiKey.isBlank()) {
                    _uiEvent.emit(UiEvent.ShowError(UiText.DynamicString("کلید API نشان یافت نشد.")))
                    return@launch
                }

                when (val result = neshanRepository.getOptimizedTrip(apiKey, waypointsParam)) {
                    is NetworkResult.Success -> {
                        // ترتیب خود آیتم‌های result.data، همان ترتیب بهینه سفر از مبدا تا مقصد است.
                        // point.index مشخص می‌کند که این نقطه، کدام آیتم از لیست meetingsOnDate اولیه بوده است.
                        val sortedIds = result.data.mapNotNull { point ->
                            meetingsOnDate.getOrNull(point.index)?.organization?.organizationId
                        }
                        onRouteReady(sortedIds)
                    }
                    is NetworkResult.Error -> {
                        _uiEvent.emit(UiEvent.ShowError(UiText.DynamicString(result.message)))
                    }
                    is NetworkResult.Loading -> {}
                }
            }
        }*/


    fun optimizeRouteForDate(
        jalaliDate: String,
        onRouteReady: (sortedIds: List<String>) -> Unit
    ) {
        viewModelScope.launch {
            val allMeetings = meetings.value ?: emptyList()

            // ۱) همهی بازدیدهای این تاریخ (بدون فیلتر مختصات)
            val meetingsOnDate = allMeetings.filter { item ->
                formatJalaliDate(item.meeting.visitDate) == jalaliDate
            }

            // ۲) تفکیک بر اساس داشتن مختصات
            val validMeetings = meetingsOnDate.filter { it.hasValidLocation() }
            val missingMeetings = meetingsOnDate.filterNot { it.hasValidLocation() }

            if (meetingsOnDate.isEmpty()) {
                _uiEvent.emit(UiEvent.ShowError(UiText.DynamicString("هیچ بازدیدی برای این تاریخ یافت نشد.")))
                return@launch
            }
            if (validMeetings.isEmpty()) {
                _uiEvent.emit(UiEvent.ShowError(UiText.DynamicString("هیچ بازدیدی با مختصات معتبر برای این تاریخ یافت نشد.")))
                return@launch
            }

            // ۳) اگر مورد بدون موقعیت وجود دارد: هشدار بده و منتظر تأیید بمان
            if (missingMeetings.isNotEmpty()) {
                missingLocationNames =
                    missingMeetings.map { it.organization?.name ?: "سازمان بدون نام" }
                pendingOptimizeAction = {
                    performOptimize(validMeetings, onRouteReady)
                }
                return@launch
            }

            performOptimize(validMeetings, onRouteReady)
        }
    }

    private suspend fun performOptimize(
        meetingsOnDate: List<MeetingWithDetail>,
        onRouteReady: (sortedIds: List<String>) -> Unit
    ) {
        val waypointsParam = meetingsOnDate.joinToString("|") { item ->
            "${item.organization?.latitude},${item.organization?.longitude}"
        }
        val apiKey = appConfigDao.getConfig()?.neshanApiKey.orEmpty()
        if (apiKey.isBlank()) {
            _uiEvent.emit(UiEvent.ShowError(UiText.DynamicString("کلید API نشان یافت نشد.")))
            return
        }

        when (val result = neshanRepository.getOptimizedTrip(apiKey, waypointsParam)) {
            is NetworkResult.Success -> {
                // point.index به همین لیست validMeetings اشاره میکند — پس ایندکسها درست میمانند
                val sortedIds = result.data.mapNotNull { point ->
                    meetingsOnDate.getOrNull(point.index)?.organization?.organizationId
                }
                onRouteReady(sortedIds)
            }

            is NetworkResult.Error -> _uiEvent.emit(UiEvent.ShowError(UiText.DynamicString(result.message)))
            is NetworkResult.Loading -> {}
        }
    }

    // --- هشدار بازدیدهای بدون موقعیت مکانی ---

    var missingLocationNames by mutableStateOf<List<String>>(emptyList())
        private set

    private var pendingOptimizeAction: (suspend () -> Unit)? = null

    fun onMissingLocationDismissed() {
        missingLocationNames = emptyList()
        pendingOptimizeAction = null
    }

    fun onMissingLocationContinue() {
        missingLocationNames = emptyList()

        val action = pendingOptimizeAction
        pendingOptimizeAction = null

        if (action != null) {
            viewModelScope.launch {
                action()
            }
        }
    }


    private fun MeetingWithDetail.hasValidLocation(): Boolean {
        val lat = organization?.latitude
        val lng = organization?.longitude
        return lat != null && lng != null && lat != 0.0 && lng != 0.0
    }

}

