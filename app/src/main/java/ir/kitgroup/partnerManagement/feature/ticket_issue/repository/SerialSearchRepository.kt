package ir.kitgroup.partnerManagement.feature.ticket_issue.repository

import ir.kitgroup.partnerManagement.core.network.apiService.ApiService
import ir.kitgroup.partnerManagement.core.network.model.TicketIssueResponseDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SerialSearchRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getSerialDetails(
        serialNumber: String
    ): Result<TicketIssueResponseDto> {
        return try {
            val response = apiService.getSerialInfo(serialNumber)

            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                // خواندن دقیق متن خطا از بدنه پاسخ سرور (errorBody)
                val errorMsg = response.errorBody()?.string()?.takeIf { it.isNotBlank() }
                    ?: "شماره سریال در سیستم یافت نشد."
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun changeSerialStatus(id: String, status: Int): Result<Unit> {
        return try {
            val response = apiService.serialOfferChangeStatus(id, status)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                val errorMsg = response.errorBody()?.string() ?: "خطا در تغییر وضعیت سریال"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

}


