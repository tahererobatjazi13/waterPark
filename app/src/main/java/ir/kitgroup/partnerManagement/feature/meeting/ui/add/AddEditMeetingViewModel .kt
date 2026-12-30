package ir.kitgroup.partnerManagement.feature.meeting.ui.add

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.dao.AttachmentFileDao
import ir.kitgroup.partnerManagement.core.database.dao.OrganizationDao
import ir.kitgroup.partnerManagement.core.database.dao.OrganizationPersonDao
import ir.kitgroup.partnerManagement.core.database.dao.VisitSubjectDao
import ir.kitgroup.partnerManagement.core.database.dao.VisitorDao
import ir.kitgroup.partnerManagement.core.database.entity.MeetingEntity
import ir.kitgroup.partnerManagement.core.database.mapper.toDto
import ir.kitgroup.partnerManagement.core.network.model.AttachmentUploadResponse
import ir.kitgroup.partnerManagement.core.repository.AttachmentFileRepository
import ir.kitgroup.partnerManagement.core.repository.MeetingRepository
import ir.kitgroup.partnerManagement.core.ui.model.OrganizationImageItem
import ir.kitgroup.partnerManagement.core.ui.util.AppErrorMapper
import ir.kitgroup.partnerManagement.core.ui.util.DataState
import ir.kitgroup.partnerManagement.core.ui.util.MeetingStatus
import ir.kitgroup.partnerManagement.core.ui.util.MeetingType
import ir.kitgroup.partnerManagement.core.ui.util.SyncStatus
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.core.ui.util.UiText
import ir.kitgroup.partnerManagement.core.ui.util.UserRole
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import ir.kitgroup.partnerManagement.core.ui.util.formatJalaliDate
import ir.kitgroup.partnerManagement.core.ui.util.isNetworkError
import ir.kitgroup.partnerManagement.core.ui.util.jalaliToGregorian
import ir.kitgroup.partnerManagement.core.ui.util.mapDtosToImageItems
import ir.kitgroup.partnerManagement.feature.meeting.model.CreateMeetingRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import saman.zamani.persiandate.PersianDate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class AddEditMeetingViewModel @Inject constructor(
    private val organizationDao: OrganizationDao,
    private val visitSubjectDao: VisitSubjectDao,
    private val organizationPersonDao: OrganizationPersonDao,
    private val visitorDao: VisitorDao,
    private val meetingRepository: MeetingRepository,
    private val mainPreferences: MainPreferences,
    private val attachmentFileRepository: AttachmentFileRepository,
    private val attachmentFileDao: AttachmentFileDao,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val baseUrlFlow: StateFlow<String> = mainPreferences.baseUrlFlow
        .map { it?.trim()?.trimEnd('/').orEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ""
        )

    // ابتدا خواندن آرگومان‌های سازمان‌ها
    private val organizationIdsArg: List<String>? = savedStateHandle.get<String>("organizationIds")
        ?.split(",")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }

    private val initialOrgIds = organizationIdsArg.orEmpty()
    val isBatchMode: Boolean = initialOrgIds.isNotEmpty()

    // اگر حالت گروهی باشد نباید هیچ‌وقت حالت ویرایش تلقی شود:
    private val meetingIdArg: String? = if (isBatchMode) null else savedStateHandle["meetingId"]
    val organizationIdArg: String? = savedStateHandle["organizationId"]
    val isEditMode: Boolean = !isBatchMode && !meetingIdArg.isNullOrBlank()

    private val _uiState = MutableStateFlow(
        AddEditMeetingUiState(
            meetingId = meetingIdArg,
            isEditMode = isEditMode,
            organizationId = savedStateHandle.get<String>("preselectedOrganizationId") ?: "",
            organizationIds = initialOrgIds,
            isBatchMode = isBatchMode
        )
    )
    val uiState = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<UiEvent>(extraBufferCapacity = 1)
    val uiEvent = _uiEvent.asSharedFlow()

    init {
        initializeDefaultDateTime()
        loadInitialData()
    }

    private fun initializeDefaultDateTime() {
        val today = PersianDate()
        val defaultDate = "${today.shYear}/${String.format(Locale.US, "%02d", today.shMonth)}/${
            String.format(Locale.US, "%02d", today.shDay)
        }"
        val calendar = Calendar.getInstance()
        val defaultTime = String.format(
            Locale.US,
            "%02d:%02d",
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE)
        )

        _uiState.update {
            it.copy(
                visitScheduledDate = defaultDate,
                visitScheduledTime = defaultTime,
                visitRealDate = defaultDate,
                visitRealTime = defaultTime
            )
        }
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitialLoading = true) }
            try {
                val currentVisitorId = mainPreferences.getVisitorId()
                val roleCode = mainPreferences.getRoleCode()
                val isSupervisor = UserRole.fromCode(roleCode.toString()) == UserRole.SUPERVISOR

                val orgs = organizationDao.observeAll().firstOrNull().orEmpty()
                val subjects = visitSubjectDao.observeAll().firstOrNull().orEmpty()
                val visitors = visitorDao.observeAll().firstOrNull().orEmpty().map {
                    VisitorItem(id = it.visitorId, fullName = it.name.orEmpty())
                }

                val preselectedOrg =
                    orgs.firstOrNull { it.organization.organizationId == organizationIdArg }

                val defaultVisitorId = preselectedOrg?.organization?.activeVisitorId
                    ?.takeIf { it.isNotBlank() && it != "00000000-0000-0000-0000-000000000000" }
                    ?: preselectedOrg?.organization?.visitorId
                        ?.takeIf { it.isNotBlank() && it != "00000000-0000-0000-0000-000000000000" }
                    ?: currentVisitorId

                val defaultVisitorName =
                    visitors.firstOrNull { it.id == defaultVisitorId }?.fullName.orEmpty()

                _uiState.update {
                    it.copy(
                        organizations = orgs,
                        visitSubjects = subjects,
                        allVisitors = visitors,
                        isSupervisor = isSupervisor,
                        organizationName = preselectedOrg?.organization?.name.orEmpty(),
                        visitorId = defaultVisitorId,
                        visitorName = defaultVisitorName
                    )
                }

                // لود لیست اشخاص سازمان انتخابی اولیه
                if (!organizationIdArg.isNullOrBlank()) {
                    loadPersonsForOrg(organizationIdArg)
                }

                // در حالت ویرایش: لود اطلاعات جلسه
                if (isEditMode && !meetingIdArg.isNullOrBlank()) {
                    val meetingWithDetail =
                        meetingRepository.observeMeetingById(meetingIdArg).firstOrNull()

                    meetingWithDetail?.let { detail ->
                        val entity = detail.meeting
                        val targetOrgId = entity.organizationId.orEmpty()
                        val targetVisitorId = entity.visitorId
                            ?: detail.organization?.activeVisitorId
                            ?: detail.organization?.visitorId
                            ?: defaultVisitorId

                        val vName = entity.visitorName?.takeIf { it.isNotBlank() }
                            ?: visitors.firstOrNull { it.id == targetVisitorId }?.fullName.orEmpty()

                        loadPersonsForOrg(targetOrgId)

                        _uiState.update { current ->
                            current.copy(
                                meetingId = meetingIdArg,
                                organizationId = targetOrgId,
                                organizationName = detail.organization?.name.orEmpty(),
                                subjectVisitId = entity.subjectVisitId.orEmpty(),
                                organizationPersonId = entity.organizationPersonId,
                                organizationPersonName = entity.organizationPersonName.orEmpty(),
                                visitorId = targetVisitorId,
                                visitorName = vName,
                                visitType = MeetingType.fromValue(entity.type),
                                status = MeetingStatus.fromId(entity.status),
                                visitScheduledDate = entity.visitDate?.takeIf { it.isNotBlank() }
                                    ?.let { formatJalaliDate(it) } ?: current.visitScheduledDate,
                                visitRealDate = entity.visitRealDate?.takeIf { it.isNotBlank() }
                                    ?.let { formatJalaliDate(it) } ?: current.visitRealDate,
                                visitRealTime = entity.visitTime.orEmpty()
                                    .ifBlank { current.visitRealTime },
                                countPresentCustomer = entity.countPresentCustomer.toString(),
                                description = entity.description.orEmpty(),
                                latitude = entity.latitude,
                                longitude = entity.longitude
                            )
                        }

                        // مدیریت پیوست‌ها (کش و سرور)
                        val currentMeetingId = meetingIdArg
                        val currentBaseUrl =
                            mainPreferences.baseUrlFlow.firstOrNull().orEmpty().trimEnd('/')

                        // الف: نمایش فوری از دیتابیس محلی (فقط فایل‌های مختص همین بازدید)
                        val cachedEntities = try {
                            attachmentFileDao.getMeetingAttachments(targetOrgId, currentMeetingId)
                        } catch (e: Exception) {
                            emptyList()
                        }

                        if (cachedEntities.isNotEmpty()) {
                            val localDtos = cachedEntities.map { it.toDto() }
                            val meetingOnlyLocalList = localDtos.filter {
                                !it.meetingid.isNullOrBlank() && it.meetingid.equals(
                                    currentMeetingId,
                                    ignoreCase = true
                                )
                            }
                            _uiState.update {
                                it.copy(
                                    images = mapDtosToImageItems(
                                        context,
                                        meetingOnlyLocalList,
                                        currentBaseUrl
                                    )
                                )
                            }
                        }

                        // ب: دریافت از سرور و آپدیت نهایی
                        val result = attachmentFileRepository.getAttachmentsByOrgId(targetOrgId)
                        val dtoList = result.getOrDefault(emptyList())

                        if (dtoList.isNotEmpty()) {
                            // ذخیره در دیتابیس با meetingId واقعی هر DTO
                            attachmentFileRepository.saveAttachmentsToDatabase(
                                orgId = targetOrgId,
                                meetingId = null,
                                attachments = dtoList,
                                baseUrl = currentBaseUrl
                            )

                            // ✅ فقط فایلوهایی که meetingid آن‌ها برابر با شناسه جلسه جاری است نمایش داده شوند
                            val meetingOnlyList = dtoList.filter {
                                !it.meetingid.isNullOrBlank() && it.meetingid.equals(
                                    currentMeetingId,
                                    ignoreCase = true
                                )
                            }

                            // آپدیت UI با دیتاهای تازه سرور
                            _uiState.update {
                                it.copy(
                                    images = mapDtosToImageItems(
                                        context,
                                        meetingOnlyList,
                                        currentBaseUrl
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("AddEditMeetingVM", "Error loading data", e)
                _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(e)))
            } finally {
                _uiState.update { it.copy(isInitialLoading = false) }
            }
        }
    }

    private fun loadPersonsForOrg(orgId: String) {
        viewModelScope.launch {
            val persons =
                organizationPersonDao.observeByOrganizationId(orgId).firstOrNull().orEmpty()

            _uiState.update { state ->
                val shouldSetDefault = state.organizationPersonId.isNullOrBlank() ||
                        persons.none { it.orgPersonId == state.organizationPersonId }

                val defaultPerson = if (shouldSetDefault) persons.firstOrNull() else null

                state.copy(
                    organizationPersons = persons,
                    organizationPersonId = if (shouldSetDefault) defaultPerson?.orgPersonId else state.organizationPersonId,
                    organizationPersonName = if (shouldSetDefault) defaultPerson?.fullName.orEmpty() else state.organizationPersonName
                )
            }
        }
    }


    // هندلرهای تغییر فیلدهای فرم
    fun onOrganizationSelected(orgId: String, orgName: String) {
        _uiState.update {
            it.copy(
                organizationId = orgId,
                organizationName = orgName,
                organizationPersonId = null,
                organizationPersonName = ""
            )
        }
        loadPersonsForOrg(orgId)
    }

    fun onSubjectChanged(subjectId: String) =
        _uiState.update { it.copy(subjectVisitId = subjectId) }

    fun onVisitTypeChanged(type: MeetingType) = _uiState.update { it.copy(visitType = type) }
    fun onStatusChanged(status: MeetingStatus) = _uiState.update { it.copy(status = status) }
    fun onVisitorSelected(id: String, name: String) =
        _uiState.update { it.copy(visitorId = id, visitorName = name) }

    fun onPersonSelected(personId: String?, personName: String) = _uiState.update {
        it.copy(
            organizationPersonId = personId,
            organizationPersonName = personName
        )
    }

    fun onScheduledDateChanged(date: String) =
        _uiState.update { it.copy(visitScheduledDate = date) }

    fun onScheduledTimeChanged(time: String) =
        _uiState.update { it.copy(visitScheduledTime = time) }

    fun onRealDateChanged(date: String) = _uiState.update { it.copy(visitRealDate = date) }
    fun onRealTimeChanged(time: String) = _uiState.update { it.copy(visitRealTime = time) }
    fun onCountPresentCustomerChanged(value: String) {
        _uiState.update {
            it.copy(countPresentCustomer = value.filter { char -> char.isDigit() })
        }
    }

    fun onDescriptionChanged(desc: String) = _uiState.update { it.copy(description = desc) }
    fun onLocationUpdated(latitude: Double, longitude: Double) {
        _uiState.update {
            it.copy(
                latitude = latitude,
                longitude = longitude
            )
        }
    }

    private fun getCurrentIsoUtcTimestamp(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")
        return dateFormat.format(Date())
    }

    fun submitMeeting(onSuccessCallback: () -> Unit) {
        val state = _uiState.value
        if (state.isBatchMode && state.organizationIds.isNotEmpty()) {
            submitBatchMeetings(onSuccessCallback)
            return
        }

        if (state.isLoading) return


        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                val actualVisitorId = if (state.isSupervisor) {
                    state.visitorId?.takeIf { it.isNotBlank() && it != "00000000-0000-0000-0000-000000000000" }
                } else {
                    mainPreferences.getVisitorId().ifBlank { null }
                }

                // تاریخ اصلی بازدید (visitDate)
                val formattedVisitDate = when {
                    // اگر حضوری برنامه‌ریزی‌شده باشد، از تاریخ برنامه‌ریزی‌شده استفاده شود
                    state.visitType == MeetingType.PLANNED_IN_PERSON -> {
                        jalaliToGregorian(state.visitScheduledDate)
                    }
                    // در غیر این صورت اگر تاریخ واقعی پر شده باشد، از آن استفاده شود
                    state.visitRealDate.isNotBlank() -> {
                        jalaliToGregorian(state.visitRealDate)
                    }
                    // در نهایت اگر هیچ‌کدام نبود از تاریخ برنامه‌ریزی‌شده پیش‌فرض استفاده شود
                    else -> {
                        jalaliToGregorian(state.visitScheduledDate)
                    }
                }


                val formattedRealDate = if (state.visitRealDate.isNotBlank()) {
                    jalaliToGregorian(state.visitRealDate)
                } else null

                val finalVisitTime = if (state.visitRealTime.isNotBlank()) {
                    state.visitRealTime
                } else {
                    state.visitScheduledTime.ifBlank { null }
                }


                val currentTimestamp = System.currentTimeMillis()
                val isoTimestamp = getCurrentIsoUtcTimestamp()
                val isVisitInPerson = state.visitType == MeetingType.PLANNED_IN_PERSON ||
                        state.visitType == MeetingType.UNPLANNED_IN_PERSON

                val requestLatitude = if (isVisitInPerson) state.latitude else null
                val requestLongitude = if (isVisitInPerson) state.longitude else null
                val targetMeetingId = if (state.isEditMode) {
                    meetingIdArg ?: state.meetingId.orEmpty()
                } else {
                    UUID.randomUUID().toString()
                }

                val request = CreateMeetingRequest(
                    meetingId = targetMeetingId,
                    organizationId = state.organizationId,
                    // اگر بازدید حضوری برنامه‌ریزی‌شده است، شخص سازمان ارسال نشود
                    organizationPersonId = if (state.isScheduledInPersonVisit) {
                        null
                    } else {
                        state.organizationPersonId?.takeIf {
                            it.isNotBlank() && it != "00000000-0000-0000-0000-000000000000"
                        }
                    },
                    visitorId = actualVisitorId,
                    subjectVisitId = state.subjectVisitId,
                    countPresentCustomer = state.countPresentCustomer.toIntOrNull()?.toString()
                        ?: "0",
                    description = state.description.trim().ifEmpty { null },
                    visitDate = formattedVisitDate,
                    visitRealDate = formattedRealDate,
                    visitTime = finalVisitTime,
                    status = state.status.id,
                    type = state.visitType.value,
                    latitude = requestLatitude,
                    longitude = requestLongitude
                )
                Log.d("requestrequest", request.toString())

                if (state.isEditMode && !targetMeetingId.isNullOrBlank()) {
                    val targetId = meetingIdArg!!
                    val existingMeeting =
                        meetingRepository.observeMeetingById(targetId).firstOrNull()?.meeting
                    val result = meetingRepository.updateMeetingAndSync(request)

                    result.fold(
                        onSuccess = { serverMsg ->
                            if (_uiState.value.images.any { it.uploadedFileId == null }) {
                                uploadImagesForMeeting(meetingIdArg, organizationIdArg!!)
                            }
                            val msg =
                                if (!serverMsg.isNullOrBlank()) UiText.DynamicString(serverMsg)
                                else UiText.StringResource(R.string.msg_meeting_updated)
                            _uiEvent.emit(UiEvent.ShowMessage(msg))
                            delay(400)
                            onSuccessCallback()
                        },
                        onFailure = {
                            val nextSyncStatus =
                                if (existingMeeting?.syncStatus == SyncStatus.SYNCED) {
                                    SyncStatus.PENDING_UPDATE
                                } else {
                                    existingMeeting?.syncStatus ?: SyncStatus.PENDING_INSERT
                                }
                            // برای ذخیره لوکال آفلاین (هم در ایجاد و هم ویرایش)
                            val targetPersonId = if (state.isScheduledInPersonVisit) {
                                null
                            } else {
                                state.organizationPersonId?.takeIf { it.isNotBlank() && it != "00000000-0000-0000-0000-000000000000" }
                            }

                            val targetPersonName = if (state.isScheduledInPersonVisit) {
                                null
                            } else {
                                state.organizationPersonName.ifBlank { null }
                            }

                            val offlineEntity = MeetingEntity(
                                meetingId = targetId,
                                subjectVisitId = state.subjectVisitId,
                                organizationId = state.organizationId,
                                visitorId = actualVisitorId,
                                organizationPersonId = targetPersonId,
                                organizationPersonName = targetPersonName,
                                type = state.visitType.value,
                                status = state.status.id,
                                visitDate = formattedVisitDate,
                                visitRealDate = formattedRealDate,
                                visitTime = finalVisitTime,
                                description = state.description,
                                latitude = state.latitude,
                                longitude = state.longitude,
                                stateCode = 0,
                                modifiedOn = isoTimestamp,
                                flagInsUp = true,
                                countPresentCustomer = state.countPresentCustomer.toIntOrNull()
                                    ?: 0,
                                syncStatus = nextSyncStatus,
                                isLocallyModified = true,
                                lastModifiedTimestamp = currentTimestamp
                            )
                            meetingRepository.saveLocal(offlineEntity)
                            _uiEvent.emit(UiEvent.ShowMessage(UiText.StringResource(R.string.msg_changes_saved_offline_synchronized_connection)))
                            delay(400)
                            onSuccessCallback()
                        }
                    )
                } else {
                    val result = meetingRepository.createMeetingAndSync(request)

                    result.fold(
                        onSuccess = { response ->
                            val newMeetingId = response.data
                            if (newMeetingId.isNullOrBlank()) {
                                _uiEvent.emit(
                                    UiEvent.ShowError(
                                        UiText.DynamicString("شناسه بازدید از سمت سرور دریافت نشد.")
                                    )
                                )
                                return@fold
                            }
                            if (_uiState.value.images.isNotEmpty()) {
                                uploadImagesForMeeting(newMeetingId, state.organizationId)
                            }

                            val msg = response.message
                                .takeIf { it.isNotBlank() }
                                ?.let { UiText.DynamicString(it) }
                                ?: UiText.StringResource(R.string.msg_meeting_created)
                            _uiEvent.emit(UiEvent.ShowMessage(msg))
                            delay(400)

                            onSuccessCallback()
                        },
                        onFailure = { error ->
                            if (error.isNetworkError()) {
                                val offlineEntity = MeetingEntity(
                                    meetingId = targetMeetingId,
                                    subjectVisitId = state.subjectVisitId,
                                    organizationId = state.organizationId,
                                    visitorId = actualVisitorId,
                                    organizationPersonId = state.organizationPersonId,
                                    organizationPersonName = state.organizationPersonName.ifBlank { null },
                                    type = state.visitType.value,
                                    status = state.status.id,
                                    visitDate = formattedVisitDate,
                                    visitRealDate = formattedRealDate,
                                    visitTime = state.visitRealTime,
                                    description = state.description,
                                    latitude = state.latitude,
                                    longitude = state.longitude,
                                    stateCode = 0,
                                    modifiedOn = isoTimestamp,
                                    flagInsUp = false,
                                    countPresentCustomer = state.countPresentCustomer.toIntOrNull()
                                        ?: 0,
                                    syncStatus = SyncStatus.PENDING_INSERT,
                                    isLocallyModified = true,
                                    lastModifiedTimestamp = currentTimestamp
                                )
                                meetingRepository.saveLocal(offlineEntity)
                                _uiEvent.emit(UiEvent.ShowMessage(UiText.StringResource(R.string.msg_changes_saved_offline_synchronized_connection)))
                                delay(400)
                                onSuccessCallback()
                            } else {
                                _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(error)))
                            }
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("submitMeeting", "Error occurred", e)
                _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(e)))
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private val _uploadState =
        MutableStateFlow<DataState<AttachmentUploadResponse>>(DataState.Idle)
    val uploadState = _uploadState.asStateFlow()

    private fun uploadFileForMeeting(
        fileUri: Uri,
        organizationId: String,
        meetingId: String,
        fileType: Int,
        fileName: String?,
        description: String?
    ) {
        viewModelScope.launch {
            _uploadState.value = DataState.Loading

            val result = attachmentFileRepository.uploadAttachmentFile(
                context = context,
                uri = fileUri,
                organizationId = organizationId,
                meetingId = meetingId,
                fileType = fileType,
                name = fileName,
                description = description
            )

            result.onSuccess { response ->
                _uploadState.value = DataState.Success(response)
                _uiEvent.emit(UiEvent.ShowMessage(UiText.StringResource(R.string.msg_file_uploaded_successfully)))

                attachmentFileRepository.upsertUploadedAttachment(
                    orgId = organizationId,
                    meetingId = meetingId,
                    response = response,
                    fileType = fileType,
                    description = description
                )
            }.onFailure { error ->
                _uploadState.value = DataState.Error(
                    error.localizedMessage?.let { UiText.DynamicString(it) }
                        ?: UiText.StringResource(R.string.error_unknown)
                )
            }
        }
    }

    fun onRemoveImage(index: Int) {
        val currentList = _uiState.value.images.toMutableList()
        if (index in currentList.indices) {
            currentList.removeAt(index)
            _uiState.update { it.copy(images = currentList) }
        }
    }

    fun onAddLocalAttachment(uri: Uri, fileType: Int, description: String) {
        val (originalFileName, extension) = getFileNameAndExtension(uri)

        val currentList = _uiState.value.images.toMutableList()
        currentList.add(
            OrganizationImageItem(
                uri = uri,
                fileType = fileType,
                description = description
            )
        )
        _uiState.update { it.copy(images = currentList) }

    }

    private fun getFileNameAndExtension(uri: Uri): Pair<String, String> {
        var fileName = ""
        // تلاش برای خواندن نام اصلی فایل از ContentResolver
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1 && cursor.moveToFirst()) {
                fileName = cursor.getString(nameIndex) ?: ""
            }
        }

        // استخراج پسوند از نام فایل
        var ext = fileName.substringAfterLast('.', "").lowercase().trim()

        // اگر از روی نام پیدا نشد، از روی MimeType شناسایی شود
        if (ext.isEmpty()) {
            val mimeType = context.contentResolver.getType(uri) ?: ""
            ext = when {
                mimeType.contains("wordprocessingml", ignoreCase = true) ||
                        mimeType.contains("msword", ignoreCase = true) -> "docx"

                mimeType.contains("pdf", ignoreCase = true) -> "pdf"
                mimeType.contains("png", ignoreCase = true) -> "png"
                mimeType.contains("jpeg", ignoreCase = true) || mimeType.contains(
                    "jpg",
                    ignoreCase = true
                ) -> "jpg"

                else -> MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: "jpg"
            }
        }

        val finalExtension = if (ext.startsWith(".")) ext else ".$ext"
        val finalName =
            if (fileName.isNotBlank()) fileName else "file_${System.currentTimeMillis()}$finalExtension"

        return Pair(finalName, finalExtension)
    }

    private suspend fun uploadImagesForMeeting(meetingId: String, organizationId: String) {
        val imagesToUpload = _uiState.value.images.filter { it.uploadedFileId == null }
        if (imagesToUpload.isEmpty()) return

        for (img in imagesToUpload) {
            val uri = img.uri ?: continue
            val (originalFileName, extension) = getFileNameAndExtension(uri)
            val finalFileName = originalFileName.ifBlank {
                "meeting_${System.currentTimeMillis()}_${img.fileType}$extension"
            }


            val uploadResult = attachmentFileRepository.uploadAttachmentFile(
                context = context,
                uri = uri,
                organizationId = organizationId,
                meetingId = meetingId,
                fileType = img.fileType,
                name = finalFileName,
                description = img.description
            )

            uploadResult.fold(
                onSuccess = { response ->
                    attachmentFileRepository.upsertUploadedAttachment(
                        orgId = organizationId,
                        meetingId = meetingId,
                        response = response,
                        fileType = img.fileType,
                        description = img.description
                    )

                    // به‌روزرسانی شناسه در State تا فایل آپلودشده تلقی شود
                    _uiState.update { state ->
                        val updatedImages = state.images.map { currentImg ->
                            if (currentImg.uri == img.uri) {
                                currentImg.copy(uploadedFileId = response.attachmentFileId)
                            } else {
                                currentImg
                            }
                        }
                        state.copy(images = updatedImages)
                    }
                },
                onFailure = { error ->
                    error.printStackTrace()
                }
            )
        }
    }

    fun deleteAttachment(
        attachmentId: String,
        isHeader: Boolean = false,
        isOnline: Boolean,
        onSuccessCallback: (() -> Unit)? = null
    ) {
        // جلوگیری از کلیک‌های همزمان اگر در حال حذف یا پردازش دیگری باشد
        if (_uiState.value.isDeletingAttachmentId != null) return

        if (!isOnline) {
            viewModelScope.launch {
                _uiEvent.emit(
                    UiEvent.ShowError(
                        UiText.StringResource(R.string.error_network_internet)
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            // فعال کردن وضعیت لودینگ حذف برای این آیتم مشخص
            _uiState.update { it.copy(isDeletingAttachmentId = attachmentId) }

            try {
                val result = attachmentFileRepository.deleteAttachmentFile(attachmentId)

                result.fold(
                    onSuccess = { serverMessage ->
                        val uiMessage = if (!serverMessage.isNullOrBlank()) {
                            UiText.DynamicString(serverMessage)
                        } else {
                            UiText.StringResource(R.string.msg_attachment_delete_success)
                        }

                        // به‌روزرسانی لیست تصاویر در UI (حذف آیتم از لیست)
                        _uiState.update { state ->
                            // اگر بخش هدر (Header) جداگانه دارید:
                            // if (isHeader) state.copy(headerAttachment = null) else ...
                            state.copy(
                                images = state.images.filterNot { it.uploadedFileId == attachmentId }
                            )
                        }

                        _uiEvent.emit(UiEvent.ShowMessage(uiMessage))
                        onSuccessCallback?.invoke()
                    },
                    onFailure = { error ->
                        _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(error)))
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(e)))
            } finally {
                // غیرفعال کردن لودینگ حذف
                _uiState.update { it.copy(isDeletingAttachmentId = null) }
            }
        }
    }

    // متد کمکی برای حذف فایل‌های محلی (آپلود نشده)
    fun removeLocalAttachment(index: Int) {
        _uiState.update { state ->
            val currentImages = state.images.toMutableList()
            if (index in currentImages.indices) {
                currentImages.removeAt(index)
            }
            state.copy(images = currentImages)
        }
    }

    fun submitBatchMeetings(onSuccessCallback: () -> Unit) {
        val state = _uiState.value
        if (state.isLoading) return

        val orgIds = state.organizationIds.filter { it.isNotBlank() }
        if (orgIds.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                val actualVisitorId = if (state.isSupervisor) {
                    state.visitorId?.takeIf { it.isNotBlank() && it != "00000000-0000-0000-0000-000000000000" }
                } else {
                    mainPreferences.getVisitorId().ifBlank { null }
                }

                val formattedVisitDate = when {
                    state.visitType == MeetingType.PLANNED_IN_PERSON -> jalaliToGregorian(state.visitScheduledDate)
                    state.visitRealDate.isNotBlank() -> jalaliToGregorian(state.visitRealDate)
                    else -> jalaliToGregorian(state.visitScheduledDate)
                }

                val formattedRealDate = if (state.visitRealDate.isNotBlank()) {
                    jalaliToGregorian(state.visitRealDate)
                } else null

                val finalVisitTime = if (state.visitRealTime.isNotBlank()) {
                    state.visitRealTime
                } else {
                    state.visitScheduledTime.ifBlank { null }
                }

                val currentTimestamp = System.currentTimeMillis()
                val isoTimestamp = getCurrentIsoUtcTimestamp()
                val isVisitInPerson = state.visitType == MeetingType.PLANNED_IN_PERSON ||
                        state.visitType == MeetingType.UNPLANNED_IN_PERSON

                val requestLatitude = if (isVisitInPerson) state.latitude else null
                val requestLongitude = if (isVisitInPerson) state.longitude else null

                var successCount = 0
                var failureCount = 0

                for (orgId in orgIds) {
                    val newMeetingId = UUID.randomUUID().toString()
                    val request = CreateMeetingRequest(
                        meetingId = newMeetingId,
                        organizationId = orgId,
                        organizationPersonId = null,
                        visitorId = actualVisitorId,
                        subjectVisitId = state.subjectVisitId,
                        countPresentCustomer = state.countPresentCustomer.toIntOrNull()?.toString()
                            ?: "0",
                        description = state.description.trim().ifEmpty { null },
                        visitDate = formattedVisitDate,
                        visitRealDate = null,
                        visitTime = null,
                        status = state.status.id,
                        type = state.visitType.value,
                        latitude = requestLatitude,
                        longitude = requestLongitude
                    )

                    try {
                        val result = meetingRepository.createMeetingAndSync(request)
                        result.fold(
                            onSuccess = { response ->
                                successCount++
                                val createdId = response.data ?: newMeetingId
                                if (_uiState.value.images.isNotEmpty()) {
                                    uploadImagesForMeeting(createdId, orgId)
                                }
                            },
                            onFailure = { error ->
                                if (error.isNetworkError()) {
                                    // ذخیره آفلاین برای سازمانی که اینترنت قطع بوده
                                    val offlineEntity = MeetingEntity(
                                        meetingId = newMeetingId,
                                        subjectVisitId = state.subjectVisitId,
                                        organizationId = orgId,
                                        visitorId = actualVisitorId,
                                        organizationPersonId = null,
                                        organizationPersonName = null,
                                        type = state.visitType.value,
                                        status = state.status.id,
                                        visitDate = formattedVisitDate,
                                        visitRealDate = null,
                                        visitTime = null,
                                        description = state.description,
                                        latitude = state.latitude,
                                        longitude = state.longitude,
                                        stateCode = 0,
                                        modifiedOn = isoTimestamp,
                                        flagInsUp = false,
                                        countPresentCustomer = state.countPresentCustomer.toIntOrNull()
                                            ?: 0,
                                        syncStatus = SyncStatus.PENDING_INSERT,
                                        isLocallyModified = true,
                                        lastModifiedTimestamp = currentTimestamp
                                    )
                                    meetingRepository.saveLocal(offlineEntity)
                                    successCount++ // در حالت آفلاین موفق در نظر می‌گیریم تا کاربر معطل نشود
                                } else {
                                    failureCount++
                                }
                            }
                        )
                    } catch (e: Exception) {
                        failureCount++
                    }
                }

                val message = if (failureCount == 0) {
                    "بازدید برای $successCount سازمان با موفقیت ثبت شد."
                } else {
                    "بازدید برای $successCount سازمان ثبت شد و $failureCount مورد با خطا مواجه شد."
                }

                _uiEvent.emit(UiEvent.ShowMessage(UiText.DynamicString(message)))
                delay(400)
                onSuccessCallback()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("submitBatchMeetings", "Error occurred", e)
                _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(e)))
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }


}
