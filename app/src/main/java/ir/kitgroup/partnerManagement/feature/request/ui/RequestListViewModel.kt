package ir.kitgroup.partnerManagement.feature.request.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.model.RequestWithDetail
import ir.kitgroup.partnerManagement.core.ui.util.AppErrorMapper
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.core.ui.util.UiText
import ir.kitgroup.partnerManagement.core.usecase.CheckCanAddRequestUseCase
import ir.kitgroup.partnerManagement.feature.request.repository.VisitorRequestRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class RequestListViewModel @Inject constructor(
    private val requestsRepository: VisitorRequestRepository,
    private val checkCanAddRequestUseCase: CheckCanAddRequestUseCase
) : ViewModel() {

    private val _uiEvent = MutableSharedFlow<UiEvent>(extraBufferCapacity = 1)
    val uiEvent = _uiEvent.asSharedFlow()

    val requests: StateFlow<List<RequestWithDetail>?> =
        requestsRepository.observeAll()
            .catch { throwable ->
                if (throwable is CancellationException) throw throwable
                _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(throwable)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null
            )

    fun checkCanNavigateToAddRequest(onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                val error = checkCanAddRequestUseCase()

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
                        UiText.DynamicString("بررسی امکان ثبت درخواست ناموفق بود")
                    )
                )
            }
        }
    }

    fun deleteRequest(visitorRequestId: String) {
        viewModelScope.launch {
            try {
                val result = requestsRepository.deleteRequest(visitorRequestId)

                result.onSuccess {
                    _uiEvent.emit(
                        UiEvent.ShowMessage(
                            UiText.StringResource(R.string.msg_request_deleted)
                        )
                    )
                }.onFailure { error ->
                    _uiEvent.emit(
                        UiEvent.ShowError(AppErrorMapper.map(error))
                    )
                }

            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiEvent.emit(
                    UiEvent.ShowError(AppErrorMapper.map(exception))
                )
            }
        }
    }
}

