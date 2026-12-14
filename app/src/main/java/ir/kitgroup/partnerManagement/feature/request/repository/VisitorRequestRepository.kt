package ir.kitgroup.partnerManagement.feature.request.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.dao.VisitorRequestDao
import ir.kitgroup.partnerManagement.core.database.entity.RequestChangeStatusEntity
import ir.kitgroup.partnerManagement.core.database.entity.VisitorRequestEntity
import ir.kitgroup.partnerManagement.core.database.model.RequestWithDetail
import ir.kitgroup.partnerManagement.core.network.apiService.ApiService
import ir.kitgroup.partnerManagement.core.network.exception.ApiException
import ir.kitgroup.partnerManagement.core.network.exception.ApiRequestExecutor
import ir.kitgroup.partnerManagement.core.network.model.ModelResponse
import ir.kitgroup.partnerManagement.core.ui.util.SyncStatus
import ir.kitgroup.partnerManagement.feature.dashboard.repository.SyncRepository
import ir.kitgroup.partnerManagement.feature.request.model.ChangeStatusRequestRequest
import ir.kitgroup.partnerManagement.feature.request.model.CreateVisitorRequest
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class VisitorRequestRepository @Inject constructor(
    private val visitorRequestsDao: VisitorRequestDao,
    private val apiService: ApiService,
    private val syncRepository: SyncRepository,
    @ApplicationContext private val context: Context
) {
    suspend fun saveLocal(request: VisitorRequestEntity) {
        visitorRequestsDao.upsert(request)
    }

    fun observeAll(): Flow<List<RequestWithDetail>> {
        return visitorRequestsDao.observeAll()
    }

    fun observeRequestById(
        visitorRequestId: String
    ): Flow<RequestWithDetail?> {
        return visitorRequestsDao.observerRequestById(visitorRequestId)
    }

    suspend fun createRequestAndSync(request: CreateVisitorRequest): Result<ModelResponse> {
        return ApiRequestExecutor.execute(
            defaultMessage = context.getString(R.string.error_request_create)
        ) {
            apiService.createRequest(
                request.copy(visitorRequestId = null)
            )
        }.fold(
            onSuccess = { response ->
                if (response.success) {
                    syncRepository.syncData()
                    Result.success(response)
                } else {
                    Result.failure(ApiException(response.message))
                }
            },
            onFailure = { error ->
                Result.failure(error)
            }
        )
    }

    suspend fun updateRequestAndSync(request: CreateVisitorRequest): Result<String?> {
        return ApiRequestExecutor.execute(
            defaultMessage = context.getString(R.string.error_request_update)
        ) {
            apiService.updateRequest(request)
        }.fold(
            onSuccess = { response ->
                if (!request.visitorRequestId.isNullOrBlank()) {
                    // این متد باید در DAO شما وجود داشته باشد
                    visitorRequestsDao.updateSyncStatus(
                        visitorRequestId = request.visitorRequestId,
                        status = SyncStatus.SYNCED,
                        isLocallyModified = false
                    )
                }
                syncRepository.syncData()
                Result.success(response.message)
            },
            onFailure = { error ->
                Result.failure(error)
            }
        )
    }

    suspend fun changeStatusRequest(
        request: ChangeStatusRequestRequest
    ): Result<String?> {
        return ApiRequestExecutor.execute(
            defaultMessage = context.getString(R.string.error_change_status)
        ) {
            apiService.changeRequestStatus(request)
        }.fold(
            onSuccess = { response ->
                if (response.success) {
                    syncRepository.syncData()
                    Result.success(response.message)
                } else {
                    Result.failure(ApiException(response.message))
                }
            },
            onFailure = { error ->
                Result.failure(error)
            }
        )
    }

    suspend fun savOfflineRequestStatusChange(
        visitorRequestId: String,
        statusReason: Int,
        document: String,
        approvalDate: String,
        rejectionReason: String,
        approvedById: String,
    ) {
        visitorRequestsDao.insert(
            RequestChangeStatusEntity(
                visitorRequestId = visitorRequestId,
                statusReason = statusReason,
                document = document,
                approvalDate = approvalDate,
                rejectionReason = rejectionReason,
                approvedById = approvedById
            )
        )
        visitorRequestsDao.updateSyncStatus(
            visitorRequestId = visitorRequestId,
            status = SyncStatus.PENDING_INSERT,
            isLocallyModified = true
        )
    }

    suspend fun deleteRequest(
        visitorRequestId: String
    ): Result<String?> {
        return ApiRequestExecutor.execute(
            defaultMessage = context.getString(R.string.error_delete_request)
        ) {
            apiService.deleteRequest(visitorRequestId)
        }.fold(
            onSuccess = { response ->
                visitorRequestsDao.deleteById(visitorRequestId)
                Result.success(response.message)
            },
            onFailure = { error ->
                Result.failure(error)
            }
        )
    }
}
