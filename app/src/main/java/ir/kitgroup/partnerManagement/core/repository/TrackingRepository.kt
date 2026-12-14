/*
package ir.kitgroup.partnerManagement.core.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.kitgroup.partnerManagement.core.database.dao.LocationPointDao
import ir.kitgroup.partnerManagement.core.network.apiService.ApiService
import ir.kitgroup.partnerManagement.core.network.exception.ApiException
import ir.kitgroup.partnerManagement.core.network.exception.ApiRequestExecutor
import ir.kitgroup.partnerManagement.core.network.model.LocationPointDto
import ir.kitgroup.partnerManagement.core.network.model.UploadLocationsRequest
import javax.inject.Inject

class TrackingRepository @Inject constructor(
    private val locationPointDao: LocationPointDao,
    private val apiService: ApiService,
    @ApplicationContext private val context: Context
) {
    */
/**
     * یک دسته از نقطه‌های ارسال‌نشده را می‌فرستد.
     * خروجی: تعداد نقطه‌های ارسال‌شده (۰ یعنی چیزی برای ارسال نبود).
     *//*

    suspend fun uploadPendingBatch(): Result<Int> {
        val points = locationPointDao.getUnsynced(BATCH_SIZE)
        if (points.isEmpty()) return Result.success(0)

        val request = UploadLocationsRequest(
            points = points.map {
                LocationPointDto(
                    visitorId = it.visitorId,
                    lat = it.lat,
                    lng = it.lng,
                    accuracy = it.accuracy,
                    speed = it.speed,
                    bearing = it.bearing,
                    timestamp = it.timestamp
                )
            }
        )

        return ApiRequestExecutor.execute(
            defaultMessage = "خطا در ارسال مسیر"
        ) {
            apiService.uploadLocations(request)
        }.fold(
            onSuccess = { response ->
                if (response.success) {
                    locationPointDao.markAsSynced(points.map { it.id })
                    Result.success(points.size)
                } else {
                    Result.failure(ApiException(response.message))
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    // نقطه‌های ارسال‌شده‌ی قدیمی‌تر از ۷ روز پاک می‌شوند
    suspend fun cleanup() {
        locationPointDao.deleteSyncedBefore(System.currentTimeMillis() - RETENTION_MS)
    }

    private companion object {
        const val BATCH_SIZE = 100
        const val RETENTION_MS = 7L * 24 * 60 * 60 * 1000
    }
}
*/
