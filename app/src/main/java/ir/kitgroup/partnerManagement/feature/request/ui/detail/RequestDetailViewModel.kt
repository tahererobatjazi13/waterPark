package ir.kitgroup.partnerManagement.feature.request.ui.detail

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.model.RequestWithDetail
import ir.kitgroup.partnerManagement.core.ui.model.StatusChangeUiState
import ir.kitgroup.partnerManagement.core.ui.util.AppErrorMapper
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.core.ui.util.UiText
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import ir.kitgroup.partnerManagement.core.ui.util.isNetworkError
import ir.kitgroup.partnerManagement.feature.attachment.AttachmentsFileUiState
import ir.kitgroup.partnerManagement.feature.request.model.ChangeStatusRequestRequest
import ir.kitgroup.partnerManagement.feature.request.repository.VisitorRequestRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class RequestDetailViewModel @Inject constructor(
    private val visitorRequestRepository: VisitorRequestRepository,
    private val mainPreferences: MainPreferences
) : ViewModel() {

    private val _request = MutableStateFlow<RequestWithDetail?>(null)
    val request: StateFlow<RequestWithDetail?> = _request.asStateFlow()

    fun observeRequestById(visitorRequestId: String) {
        viewModelScope.launch {
            visitorRequestRepository
                .observeRequestById(visitorRequestId)
                .collect { request ->
                    _request.value = request
                }
        }
    }

    private val _uiState = MutableStateFlow(AttachmentsFileUiState())
    val uiState: StateFlow<AttachmentsFileUiState> = _uiState.asStateFlow()

    private val _uiStateChange = MutableStateFlow(StatusChangeUiState())
    val uiStateChange: StateFlow<StatusChangeUiState> = _uiStateChange.asStateFlow()

    private val _uiEvent = MutableSharedFlow<UiEvent>(extraBufferCapacity = 1)
    val uiEvent = _uiEvent.asSharedFlow()

    fun changeStatusRequest(
        visitorRequestId: String,
        newStatusId: Int,
        rejectionReason: String? = null,
        onErrorCallback: (() -> Unit)? = null,
        onSuccessCallback: () -> Unit
    ) {
        if (_uiStateChange.value.isChangeStatus) return

        val currentDetail = request.value?.visitorRequest?.visitorRequestId
        if (currentDetail == null) {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowError(UiText.DynamicString("اطلاعات درخواست یافت نشد.")))
                onErrorCallback?.invoke()
            }
            return
        }

        viewModelScope.launch {
            _uiStateChange.update { it.copy(isChangeStatus = true) }

            try {
                val currentRequest = request.value?.visitorRequest
                val request = ChangeStatusRequestRequest(
                    visitorRequestId = visitorRequestId,
                    statusReason = newStatusId,
                    document = currentRequest?.document,
                    approvalDate = currentRequest?.approvalDate,
                    rejectionReason = rejectionReason
                        ?: currentRequest?.rejectionReason,
                    approvedById = mainPreferences.getVisitorId(),
                )
                Log.d("requestrequeststandDetail", request.toString())

                val result = visitorRequestRepository.changeStatusRequest(request)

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
                                visitorRequestRepository.savOfflineRequestStatusChange(
                                    visitorRequestId = currentRequest!!.visitorRequestId,
                                    statusReason = newStatusId,
                                    document = currentRequest.document!!,
                                    approvalDate = currentRequest.approvalDate!!,
                                    rejectionReason = rejectionReason
                                        ?: currentRequest.rejectionReason!!,
                                    approvedById = currentRequest.approvedById!!,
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
}
