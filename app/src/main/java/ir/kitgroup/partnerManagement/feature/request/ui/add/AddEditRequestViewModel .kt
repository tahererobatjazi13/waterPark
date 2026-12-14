package ir.kitgroup.partnerManagement.feature.request.ui.add

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.dao.OrganizationDao
import ir.kitgroup.partnerManagement.core.database.dao.RequestSubjectDao
import ir.kitgroup.partnerManagement.core.database.dao.VisitorDao
import ir.kitgroup.partnerManagement.core.database.dao.VisitorRequestDao
import ir.kitgroup.partnerManagement.core.database.entity.VisitorRequestEntity
import ir.kitgroup.partnerManagement.core.ui.util.AppErrorMapper
import ir.kitgroup.partnerManagement.core.ui.util.SyncStatus
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.core.ui.util.UiText
import ir.kitgroup.partnerManagement.core.ui.util.UserRole
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import ir.kitgroup.partnerManagement.core.ui.util.isNetworkError
import ir.kitgroup.partnerManagement.feature.meeting.ui.add.VisitorItem
import ir.kitgroup.partnerManagement.feature.request.model.CreateVisitorRequest
import ir.kitgroup.partnerManagement.feature.request.repository.VisitorRequestRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class AddEditRequestViewModel @Inject constructor(
    private val organizationDao: OrganizationDao,
    private val requestSubjectDao: RequestSubjectDao,
    private val visitorDao: VisitorDao,
    private val visitorRequestsDao: VisitorRequestDao,
    private val requestsRepository: VisitorRequestRepository,
    private val mainPreferences: MainPreferences,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val baseUrlFlow: StateFlow<String> = mainPreferences.baseUrlFlow
        .map { it?.trim()?.trimEnd('/').orEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ""
        )

    private val visitorRequestIdArg: String? = savedStateHandle["visitorRequestId"]
    val organizationIdArg: String? = savedStateHandle["organizationId"]
    val isEditMode: Boolean = !visitorRequestIdArg.isNullOrBlank()

    private val _uiState = MutableStateFlow(
        AddEditRequestUiState(
            isEditMode = isEditMode,
            organizationId = organizationIdArg.orEmpty(),
            visitorRequestId = visitorRequestIdArg.orEmpty()
        )
    )
    val uiState = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<UiEvent>(extraBufferCapacity = 1)
    val uiEvent = _uiEvent.asSharedFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitialLoading = true) }
            try {
                val currentVisitorId = mainPreferences.getVisitorId()
                val roleCode = mainPreferences.getRoleCode()
                val isSupervisor = UserRole.fromCode(roleCode.toString()) == UserRole.SUPERVISOR

                val orgs = organizationDao.observeAll().firstOrNull().orEmpty()
                val requestSubjects = requestSubjectDao.observeAll().firstOrNull().orEmpty()
                val visitors = visitorDao.observeAll().firstOrNull().orEmpty().map {
                    VisitorItem(
                        id = it.visitorId,
                        fullName = it.name.orEmpty()
                    )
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
                        requestSubjects = requestSubjects,
                        allVisitors = visitors,
                        isSupervisor = isSupervisor,
                        organizationName = preselectedOrg?.organization?.name.orEmpty(),
                        visitorId = defaultVisitorId,
                        visitorName = defaultVisitorName
                    )
                }

                if (isEditMode && !visitorRequestIdArg.isNullOrBlank()) {
                    loadRequestForEdit(visitorRequestIdArg)
                }

            } catch (e: Exception) {
                Log.e("AddEditRequestVM", "Error loading data", e)
                _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(e)))
            } finally {
                _uiState.update { it.copy(isInitialLoading = false) }
            }
        }
    }

    private suspend fun loadRequestForEdit(visitorRequestId: String) {
        try {
            val requestWithDetail =
                visitorRequestsDao.observerRequestById(visitorRequestId).firstOrNull()

            if (requestWithDetail == null) {
                Log.w(
                    "AddEditRequestVM",
                    "Request not found for edit. visitorRequestId=$visitorRequestId"
                )
                return
            }

            val request = requestWithDetail.visitorRequest

            _uiState.update { state ->
                state.copy(
                    visitorRequestId = request.visitorRequestId,
                    subjectTypeId = request.subjectTypeId.orEmpty(),
                    organizationId = request.organizationId.orEmpty(),
                    organizationName = requestWithDetail.organizationName,
                    document = request.document.orEmpty(),
                    visitorId = request.visitorId,
                    visitorName = requestWithDetail.visitorName
                )
            }
        } catch (e: Exception) {
            Log.e(
                "AddEditRequestVM",
                "Error loading request for edit. visitorRequestId=$visitorRequestId",
                e
            )
            _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(e)))
        }
    }

    fun onOrganizationSelected(orgId: String, orgName: String) {
        _uiState.update {
            it.copy(
                organizationId = orgId,
                organizationName = orgName
            )
        }
    }

    fun onSubjectChanged(subjectId: String) {
        val selectedSubject = _uiState.value.requestSubjects.find { it.subjectTypeId == subjectId }
        val requiresOrg = selectedSubject?.dependency == true

        _uiState.update { current ->
            current.copy(
                subjectTypeId = subjectId,
                organizationId = if (!requiresOrg && organizationIdArg.isNullOrBlank()) "" else current.organizationId,
                organizationName = if (!requiresOrg && organizationIdArg.isNullOrBlank()) "" else current.organizationName
            )
        }
    }

    fun onDescriptionChanged(desc: String) {
        _uiState.update { it.copy(document = desc) }
    }

    fun submitRequest(onSuccessCallback: () -> Unit) {
        val state = _uiState.value
        if (state.isLoading || !state.isFormValid) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                val actualVisitorId = if (state.isSupervisor) {
                    state.visitorId?.takeIf {
                        it.isNotBlank() && it != "00000000-0000-0000-0000-000000000000"
                    }
                } else {
                    mainPreferences.getVisitorId().ifBlank { null }
                }

                val currentTimestamp = System.currentTimeMillis()

                val targetVisitorRequestId =
                    if (state.isEditMode && !state.visitorRequestId.isNullOrBlank()) {
                        state.visitorRequestId
                    } else {
                        UUID.randomUUID().toString()
                    }

                val selectedSubject =
                    state.requestSubjects.firstOrNull { it.subjectTypeId == state.subjectTypeId }

                val selectedVisitorName =
                    state.allVisitors.firstOrNull { it.id == actualVisitorId }?.fullName
                        ?: state.visitorName
                val requiresOrg = selectedSubject?.dependency == true

                val effectiveOrgId = if (requiresOrg) state.organizationId else null

                val request = CreateVisitorRequest(
                    visitorRequestId = if (state.isEditMode) targetVisitorRequestId else null,
                    visitorId = actualVisitorId.orEmpty(),
                    organizationId = effectiveOrgId,
                    subjectTypeId = state.subjectTypeId,
                    document = state.document
                )

                val result = if (state.isEditMode) {
                    requestsRepository.updateRequestAndSync(request)
                } else {
                    requestsRepository.createRequestAndSync(request)
                        .map { it.message }
                }

                result.fold(
                    onSuccess = { serverMsg ->
                        val msg = if (!serverMsg.isNullOrBlank()) {
                            UiText.DynamicString(serverMsg)
                        } else {
                            if (state.isEditMode) {
                                UiText.StringResource(R.string.msg_request_updated)
                            } else {
                                UiText.StringResource(R.string.msg_request_created)
                            }
                        }

                        _uiEvent.emit(UiEvent.ShowMessage(msg))
                        delay(400)
                        onSuccessCallback()
                    },
                    onFailure = { error ->
                        if (error.isNetworkError()) {
                            val pendingStatus = if (state.isEditMode) {
                                SyncStatus.PENDING_UPDATE
                            } else {
                                SyncStatus.PENDING_INSERT
                            }

                            val offlineEntity = VisitorRequestEntity(
                                visitorRequestId = targetVisitorRequestId,
                                name = state.name.ifBlank { null },
                                visitorId = actualVisitorId,
                                visitorName = selectedVisitorName.ifBlank { null },
                                organizationId = state.organizationId.ifBlank { null },
                                organizationName = state.organizationName.ifBlank { null },
                                subjectTypeId = state.subjectTypeId.ifBlank { null },
                                subjectTypeName = selectedSubject?.title?.ifBlank { null },
                                statusReason = null,
                                statusReasonName = null,
                                document = state.document.ifBlank { null },
                                approvalDate = null,
                                rejectionReason = null,
                                approvedById = null,
                                approvedByName = null,
                                stateCode = 0,
                                syncStatus = pendingStatus,
                                isLocallyModified = true,
                                lastModifiedTimestamp = currentTimestamp
                            )

                            visitorRequestsDao.upsert(offlineEntity)

                            _uiEvent.emit(
                                UiEvent.ShowMessage(
                                    UiText.StringResource(
                                        R.string.msg_changes_saved_offline_synchronized_connection
                                    )
                                )
                            )
                            delay(400)
                            onSuccessCallback()
                        } else {
                            _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(error)))
                        }
                    }
                )

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("submitRequest", "Error occurred", e)
                _uiEvent.emit(UiEvent.ShowError(AppErrorMapper.map(e)))
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}
