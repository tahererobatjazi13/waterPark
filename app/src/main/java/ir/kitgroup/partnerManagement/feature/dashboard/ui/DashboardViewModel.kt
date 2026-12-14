package ir.kitgroup.partnerManagement.feature.dashboard.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.dao.AssignStandChangeStatusDao
import ir.kitgroup.partnerManagement.core.database.dao.AssignedStandDao
import ir.kitgroup.partnerManagement.core.database.dao.ContractDao
import ir.kitgroup.partnerManagement.core.database.dao.ContractTerminationDao
import ir.kitgroup.partnerManagement.core.database.dao.MeetingChangeStatusDao
import ir.kitgroup.partnerManagement.core.database.dao.MeetingDao
import ir.kitgroup.partnerManagement.core.database.dao.OrganizationChangeStatusDao
import ir.kitgroup.partnerManagement.core.database.dao.OrganizationDao
import ir.kitgroup.partnerManagement.core.database.dao.OrganizationPersonDao
import ir.kitgroup.partnerManagement.core.database.dao.StatisticDao
import ir.kitgroup.partnerManagement.core.database.dao.WarningDao
import ir.kitgroup.partnerManagement.core.database.entity.StatisticEntity
import ir.kitgroup.partnerManagement.core.database.model.MeetingWithDetail
import ir.kitgroup.partnerManagement.core.repository.AppConfigRepository
import ir.kitgroup.partnerManagement.core.repository.MeetingRepository
import ir.kitgroup.partnerManagement.core.ui.util.DataState
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import ir.kitgroup.partnerManagement.core.ui.util.execute
import ir.kitgroup.partnerManagement.core.ui.util.jalaliToGregorian
import ir.kitgroup.partnerManagement.core.usecase.CheckCanAddContractUseCase
import ir.kitgroup.partnerManagement.core.usecase.CheckCanAddMeetingUseCase
import ir.kitgroup.partnerManagement.core.usecase.CheckCanAddOfferUseCase
import ir.kitgroup.partnerManagement.core.usecase.CheckCanAddOrganizationUseCase
import ir.kitgroup.partnerManagement.feature.dashboard.repository.SyncRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    organizationDao: OrganizationDao,
    organizationPersonDao: OrganizationPersonDao,
    @ApplicationContext private val context: Context,
    contractDao: ContractDao,
    warningDao: WarningDao,
    meetingDao: MeetingDao,
    private val appConfigRepository: AppConfigRepository,
    assignedStandDao: AssignedStandDao,
    organizationChangeStatusDao: OrganizationChangeStatusDao,
    contractTerminationDao: ContractTerminationDao,
    assignStandChangeStatusDao: AssignStandChangeStatusDao,
    meetingChangeStatusDao: MeetingChangeStatusDao,
    private val syncRepository: SyncRepository,
    meetingRepository: MeetingRepository,
    private val mainPreferences: MainPreferences,
    statisticDao: StatisticDao,
    private val checkCanAddOrganizationUseCase: CheckCanAddOrganizationUseCase,
    private val checkCanAddContractUseCase: CheckCanAddContractUseCase,
    private val checkCanAddMeetingUseCase: CheckCanAddMeetingUseCase,
    private val checkCanAddOfferUseCase: CheckCanAddOfferUseCase,
    private val trackingScheduler: ir.kitgroup.partnerManagement.core.tracking.TrackingScheduler,
    private val trackingWindow: ir.kitgroup.partnerManagement.core.tracking.TrackingWindow,
) : ViewModel() {

    val appConfig = appConfigRepository.observeConfig()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val syncState = MutableStateFlow<DataState<Unit>>(DataState.Idle)
    val uploadState = MutableStateFlow<DataState<Unit>>(DataState.Idle)
    private var hasCheckedInitialSync = false

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent = _uiEvent.asSharedFlow()

    val pendingUploadCount: StateFlow<Int> = combine(
        listOf(
            organizationDao.observePendingCount(),
            organizationPersonDao.observePendingCount(),
            contractDao.observePendingCount(),
            warningDao.observePendingCount(),
            meetingDao.observePendingCount(),
            assignedStandDao.observePendingCount(),
            organizationChangeStatusDao.observePendingCount(),
            contractTerminationDao.observePendingCount(),
            assignStandChangeStatusDao.observePendingCount(),
            meetingChangeStatusDao.observePendingCount()
        )
    ) { counts ->
        counts.sum()
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    fun onReceiveDataClick() {
        execute(
            stateFlow = syncState,
            eventFlow = _uiEvent,
            successMessageRes = R.string.msg_data_synced_successfully,
            action = {
                // مپ کردن خروجی به Result<Unit> جهت سازگاری کامل با اکستنشن execute
                syncRepository.syncData().map { }
            }
        )
    }

    fun onSendDataClick() {
        // همان منطق همگام‌سازی یا فراخوانی اکشن اختصاصی ارسال
        execute(
            stateFlow = uploadState,
            eventFlow = _uiEvent,
            successMessageRes = R.string.msg_data_synced_successfully,
            action = {
                syncRepository.syncData().map { }
            }
        )
    }

    val statistics: StateFlow<StatisticEntity?> = statisticDao.observe()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private val todayGregorianDate: String = getTodayGregorianDate()

    private fun getTodayGregorianDate(): String {
        val today = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            today.get(Calendar.YEAR),
            today.get(Calendar.MONTH) + 1,
            today.get(Calendar.DAY_OF_MONTH)
        )
    }

    val todayMeetings: StateFlow<List<MeetingWithDetail>> =
        meetingRepository
            .observeMeetingsByDate(todayGregorianDate)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    fun checkCanNavigateToAddOrganization(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val error = checkCanAddOrganizationUseCase()
            if (error != null) {
                _uiEvent.emit(UiEvent.ShowError(error))
            } else {
                onSuccess()
            }
        }
    }

    fun checkCanNavigateToAddContract(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val error = checkCanAddContractUseCase()
            if (error != null) {
                _uiEvent.emit(UiEvent.ShowError(error))
            } else {
                onSuccess()
            }
        }
    }

    fun checkCanNavigateToAddMeeting(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val error = checkCanAddMeetingUseCase()
            if (error != null) {
                _uiEvent.emit(UiEvent.ShowError(error))
            } else {
                onSuccess()
            }
        }
    }

    fun checkCanNavigateToAddOffer(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val error = checkCanAddOfferUseCase()
            if (error != null) {
                _uiEvent.emit(UiEvent.ShowError(error))
            } else {
                onSuccess()
            }
        }
    }

    /**
     * بررسی و شروع ردیابی اگر در بازه‌ی کاری باشد
     */
    /**
     * بررسی و شروع ردیابی براساس ساعت‌های ذخیره‌شده در دیتابیس
     */
    suspend fun startTrackingIfInWindow(): Boolean {

        // دریافت آخرین تنظیمات ذخیره‌شده در Room
        val config = appConfigRepository.getConfig() ?: run {
            Log.w("TrackingWindow", "تنظیمات برنامه در دیتابیس موجود نیست")
            return false
        }

        val startTime = config.visitorStartTime
        val endTime = config.visitorEndTime

        // بررسی معتبر بودن ساعت‌ها
        if (startTime.isBlank() || endTime.isBlank()) {
            Log.w(
                "TrackingWindow",
                "ساعت شروع یا پایان رهگیری تنظیم نشده است"
            )
            return false
        }

        Log.d("TrackingWindow", "Start Time: $startTime")
        Log.d("TrackingWindow", "End Time: $endTime")

        // تنظیم مجدد زمان‌بندی رهگیری
        trackingScheduler.rescheduleAll(context)

        // بررسی قرار داشتن در بازه مجاز
        return trackingWindow.isInWindow()
    }

    // اضافه کردن State اختصاصی گزارش بازه زمانی
    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var hasLoadedOnce = false

    fun ensureReportLoaded(
        isOnline: Boolean,
        fromDate: String,
        toDate: String
    ) {
        if (hasLoadedOnce && _uiState.value.reportData != null) return
        fetchDashboardReport(isOnline, fromDate, toDate)
    }

    fun retry(
        isOnline: Boolean,
        fromDate: String,
        toDate: String
    ) {
        fetchDashboardReport(isOnline, fromDate, toDate)
    }

    fun fetchDashboardReport(
        isOnline: Boolean,
        fromDate: String,
        toDate: String
    ) {
        Log.d("fromDatefromDate1", fromDate)
        Log.d("fromDatetoDate1", toDate)

        viewModelScope.launch {
            if (!isOnline) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = context.getString(R.string.error_network_internet)
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(isLoading = true, errorMessage = null)
            }

            try {
                val centerId = mainPreferences.getCenterId()
                val visitorId = mainPreferences.getVisitorId()
                val roleCode = mainPreferences.getRoleCode()

                syncRepository.getDashboardReport(
                    centerId = centerId,
                    visitorId = visitorId,
                    roleCode = roleCode,
                    fromDate = jalaliToGregorian(fromDate).toString(),
                    toDate = jalaliToGregorian(toDate).toString()
                )
                    .onSuccess { statisticDto ->
                        hasLoadedOnce = true
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                reportData = statisticDto,
                                errorMessage = null
                            )
                        }
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = error.localizedMessage
                                    ?: context.getString(R.string.msg_server_error)
                            )
                        }
                    }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.localizedMessage
                            ?: context.getString(R.string.msg_server_error)
                    )
                }
            }
        }
    }

    fun syncOnFirstDashboardEntry() {

        if (hasCheckedInitialSync) return

        hasCheckedInitialSync = true

        viewModelScope.launch {

            // فقط در اولین همگام‌سازی اطلاعات دریافت شود
            val isFirstSync = mainPreferences.isFirstSync.first()

            if (!isFirstSync) return@launch

            // اگر اطلاعات آفلاین برای ارسال وجود دارد،
            // بدون دخالت کاربر عملیات ارسال انجام نشود.
            if (pendingUploadCount.value > 0) return@launch

            // جلوگیری از اجرای همزمان
            if (syncState.value is DataState.Loading) return@launch

            Log.d("AUTO_SYNC", "شروع همگام‌سازی اولیه داشبورد")

            onReceiveDataClick()
        }
    }
}
