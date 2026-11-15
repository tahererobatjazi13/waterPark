package ir.kitgroup.partnerManagement.feature.meeting.ui.detail

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.dao.AttachmentFileDao
import ir.kitgroup.partnerManagement.core.database.mapper.toDto
import ir.kitgroup.partnerManagement.core.database.model.MeetingWithDetail
import ir.kitgroup.partnerManagement.core.repository.AttachmentFileRepository
import ir.kitgroup.partnerManagement.core.repository.MeetingRepository
import ir.kitgroup.partnerManagement.core.repository.OrganizationRepository
import ir.kitgroup.partnerManagement.core.ui.model.StatusChangeUiState
import ir.kitgroup.partnerManagement.core.ui.util.AppErrorMapper
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.core.ui.util.UiText
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import ir.kitgroup.partnerManagement.core.ui.util.isNetworkError
import ir.kitgroup.partnerManagement.feature.meeting.model.ChangeStatusMeetingRequest
import ir.kitgroup.partnerManagement.feature.attachment.AttachmentsFileUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class MeetingDetailViewModel @Inject constructor(
    private val meetingRepository: MeetingRepository,
    private val attachmentFileRepository: AttachmentFileRepository,
    private val attachmentFileDao: AttachmentFileDao,
    private val organizationRepository: OrganizationRepository,
    @ApplicationContext private val context: Context,
    mainPreferences: MainPreferences,
) : ViewModel() {

    private val _meeting = MutableStateFlow<MeetingWithDetail?>(null)
    val meeting: StateFlow<MeetingWithDetail?> = _meeting.asStateFlow()

    private var currentMeetingId: String? = null
    private var currentOrgId: String? = null

    fun observeMeetingById(meetingId: String) {
        viewModelScope.launch {
            meetingRepository
                .observeMeetingById(meetingId)
                .collect { meetingData ->
                    _meeting.value = meetingData

                    val orgId = meetingData?.meeting?.organizationId
                    val mId = meetingData?.meeting?.meetingId

                    if (!orgId.isNullOrBlank() && !mId.isNullOrBlank() && mId != currentMeetingId) {
                        currentOrgId = orgId
                        currentMeetingId = mId
                        loadMeetingAttachments(orgId, mId)
                    }
                }
        }
    }

    val baseUrlFlow: StateFlow<String> = mainPreferences.baseUrlFlow
        .map { it?.trim()?.trimEnd('/').orEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ""
        )

    //  گرفتن سازمان مربوط به بازدید وقراداد همکاری
    val organization = _meeting
        .flatMapLatest { meetingWithDetail ->
            val orgId = meetingWithDetail?.meeting?.organizationId
            if (!orgId.isNullOrBlank()) {
                organizationRepository.observeById(orgId)
            } else {
                flowOf(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeContractId = organization
        .map { it?.organization?.activeContractId }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)


    private val _uiStateChange = MutableStateFlow(StatusChangeUiState())
    val uiStateChange: StateFlow<StatusChangeUiState> = _uiStateChange.asStateFlow()

    private val _uiEvent = MutableSharedFlow<UiEvent>(extraBufferCapacity = 1)
    val uiEvent = _uiEvent.asSharedFlow()


    fun changeStatusMeeting(
        meetingId: String,
        newStatusId: Int,
        onErrorCallback: (() -> Unit)? = null,
        onSuccessCallback: () -> Unit
    ) {
        if (_uiStateChange.value.isChangeStatus) return

        val currentDetail = meeting.value?.meeting
        if (currentDetail == null) {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowError(UiText.DynamicString("اطلاعات بازدید یافت نشد.")))
                onErrorCallback?.invoke()
            }
            return
        }

        viewModelScope.launch {
            _uiStateChange.update { it.copy(isChangeStatus = true) }

            try {
                val currentMeeting = meeting.value?.meeting
                val request = ChangeStatusMeetingRequest(
                    meetingId = meetingId,
                    status = newStatusId,
                    visitRealDate = currentMeeting?.visitRealDate,
                    latitude = currentMeeting?.latitude,
                    longitude = currentMeeting?.longitude,
                    description = currentMeeting?.description

                )
                Log.d("requestrequeststandDetail", request.toString())

                val result = meetingRepository.changeStatusMeeting(request)

                result.fold(
                    onSuccess = { serverMessage ->
                        val uiMessage = if (!serverMessage.isNullOrBlank()) {
                            UiText.DynamicString(serverMessage)
                        } else {
                            UiText.StringResource(R.string.msg_change_status_success)
                        }

                        _uiEvent.emit(UiEvent.ShowMessage(uiMessage))
                        delay(500)
                        onSuccessCallback()
                    },
                    onFailure = { error ->
                        Log.e(
                            "ChangeStatus",
                            "Error received: ${error.javaClass.simpleName} - ${error.message}"
                        )

                        if (error.isNetworkError()) {
                            try {
                                meetingRepository.savOfflineMeetingStatusChange(
                                    meetingId = currentMeeting!!.meetingId,
                                    status = newStatusId,
                                    visitRealDate = currentMeeting.visitRealDate!!,
                                    latitude = currentMeeting.latitude!!,
                                    longitude = currentMeeting.longitude!!,
                                    description = currentMeeting.description!!,
                                )

                                _uiEvent.emit(
                                    UiEvent.ShowMessage(
                                        UiText.StringResource(R.string.msg_changes_saved_offline_synchronized_connection)
                                    )
                                )
                                delay(500)
                                onSuccessCallback()
                            } catch (dbError: Exception) {
                                Log.e("ChangeStatus", "Database save error", dbError)
                                onErrorCallback?.invoke()
                                _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(dbError)))
                            }
                        } else {
                            onErrorCallback?.invoke()
                            _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(error)))
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onErrorCallback?.invoke()
                _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(e)))
            } finally {
                _uiStateChange.update { it.copy(isChangeStatus = false) }
            }
        }
    }


    private val _uiState = MutableStateFlow(AttachmentsFileUiState())
    val uiState: StateFlow<AttachmentsFileUiState> = _uiState.asStateFlow()


    private fun loadMeetingAttachments(orgId: String, meetingId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImagesLoading = true) }

            try {
                val cachedEntities = attachmentFileDao.getMeetingAttachments(orgId, meetingId)
                if (cachedEntities.isNotEmpty()) {
                    val cachedDtos = cachedEntities.map { it.toDto() }
                    _uiState.update {
                        it.copy(
                            attachments = cachedDtos,
                            isImagesLoading = false
                        )
                    }
                }
            } catch (_: Exception) {
            }

            val result = attachmentFileRepository.getAttachmentsByOrgId(orgId)

            result.onSuccess { dtoList ->
                // ذخیره در دیتابیس با انتقال meetingId مشخص
                attachmentFileRepository.saveAttachmentsToDatabase(
                    orgId = orgId,
                    meetingId = meetingId,
                    attachments = dtoList,
                    baseUrl = baseUrlFlow.value
                )
                val meetingFilesOnly = dtoList.filter { it.meetingid == meetingId }

                _uiState.update {
                    it.copy(
                        attachments = meetingFilesOnly,
                        isImagesLoading = false
                    )
                }
            }.onFailure { error ->
                val cachedEntities = attachmentFileDao.getMeetingAttachments(orgId, meetingId)
                val cachedDtos = cachedEntities.map { it.toDto() }

                _uiState.update {
                    it.copy(
                        attachments = cachedDtos,
                        isImagesLoading = false,
                        errorMessage = if (cachedDtos.isEmpty()) error.localizedMessage else null
                    )
                }
            }
        }
    }

    fun downloadAttachmentManually(
        attachmentId: String,
        fileExtension: String?,
        organizationId: String,
        meetingId: String,
    ) {
        if (attachmentId.isBlank()) {
            viewModelScope.launch {
                _uiEvent.emit(
                    UiEvent.ShowError(
                        UiText.DynamicString("شناسه فایل نامعتبر است.")
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(downloadingAttachmentId = attachmentId) }

            try {
                val imagesDir = File(context.getExternalFilesDir(null), "attachments")
                if (!imagesDir.exists() && !imagesDir.mkdirs()) {
                    throw IOException("امکان ایجاد پوشه ذخیره‌سازی وجود ندارد.")
                }

                val ext = when {
                    fileExtension.isNullOrBlank() -> ".jpg"
                    fileExtension.startsWith(".") -> fileExtension
                    else -> ".$fileExtension"
                }

                val localFile = File(imagesDir, "$attachmentId$ext")
                val result = attachmentFileRepository.downloadAndSaveFile(
                    fileId = attachmentId,
                    outputFile = localFile
                )

                result
                    .onSuccess {
                        attachmentFileDao.updateLocalPath(
                            attachmentId,
                            localFile.absolutePath
                        )

                        val cachedEntities =
                            attachmentFileDao.getMeetingAttachments(organizationId, meetingId)
                        val cachedDtos = cachedEntities.map { it.toDto() }

                        _uiState.update {
                            it.copy(attachments = cachedDtos)
                        }

                        _uiEvent.emit(
                            UiEvent.ShowMessage(
                                UiText.DynamicString("فایل با موفقیت ذخیره شد.")
                            )
                        )
                    }
                    .onFailure { error ->
                        _uiEvent.emit(
                            UiEvent.ShowError(AppErrorMapper.map(error))
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiEvent.emit(
                    UiEvent.ShowError(AppErrorMapper.map(e))
                )
            } finally {
                _uiState.update {
                    it.copy(downloadingAttachmentId = null)
                }
            }
        }
    }

}
