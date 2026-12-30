
package ir.kitgroup.partnerManagement.feature.tracking.repository

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.kitgroup.partnerManagement.core.database.dao.LocationPointDao
import ir.kitgroup.partnerManagement.core.database.entity.LocationPointEntity
import ir.kitgroup.partnerManagement.core.network.apiService.ApiService
import ir.kitgroup.partnerManagement.core.network.exception.ApiException
import ir.kitgroup.partnerManagement.core.network.exception.ApiRequestExecutor
import ir.kitgroup.partnerManagement.core.network.model.LatestTrackingDto
import ir.kitgroup.partnerManagement.core.network.model.TrackingDto
import ir.kitgroup.partnerManagement.feature.tracking.model.CreateTrackingRequest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrackingRepository @Inject constructor(
    private val locationPointDao: LocationPointDao,
    private val apiService: ApiService,
    @ApplicationContext private val context: Context
) {

    // ذخیره نقطه مکانی در دیتابیس
    suspend fun saveLocal(entity: LocationPointEntity): Long {
        return locationPointDao.upsert(entity)
    }

    /**
     * ثبت یک نقطه جدید:
     * ابتدا ذخیره محلی، سپس ارسال به سرور
     */
    suspend fun createTracking(
        entity: LocationPointEntity,
        request: CreateTrackingRequest
    ): Result<String?> {

        // ابتدا نقطه را به‌صورت ارسال‌نشده ذخیره می‌کنیم
        val localId = locationPointDao.upsert(
            entity.copy(synced = false)
        )

        // ارسال به سرویس createTracking
        // توجه: سرور فقط HH:mm می‌خواد (5 کاراکتر)، نه HH:mm:ss
        val adjustedRequest = request.copy(
            trackingTime = request.trackingTime?.take(5)
        )

        return ApiRequestExecutor.execute(
            defaultMessage = "خطا در ثبت موقعیت"
        ) {
            apiService.createTracking(adjustedRequest)
        }.fold(

            onSuccess = { response ->

                if (response.success) {

                    // ارسال موفق؛ تغییر وضعیت به synced = true
                    locationPointDao.markAsSynced(listOf(localId))

                    Result.success(response.message)

                } else {

                    Result.failure(
                        ApiException(response.message)
                    )
                }
            },

            onFailure = { error ->
                // ارسال ناموفق؛ نقطه در دیتابیس باقی می‌ماند
                Result.failure(error)
            }
        )
    }

    /**
     * ارسال نقاط ارسال‌نشده به‌صورت تکی
     * با استفاده از همان API موجود createTracking
     *
     * خروجی: تعداد نقاط ارسال‌شده
     */
    suspend fun uploadPendingBatch(): Result<Int> {

        // دریافت حداکثر ۱۰۰ نقطه ارسال‌نشده
        val points = locationPointDao.getUnsynced(BATCH_SIZE)
        Log.d(TAG, "📦 تعداد نقاط ارسال‌نشده: ${points.size}")

        if (points.isEmpty()) {
            return Result.success(0)
        }

        var sentCount = 0

        for (point in points) {

            // ساخت درخواست مطابق مدل واقعی API
            // توجه: سرور فقط HH:mm می‌خواد (5 کاراکتر)، نه HH:mm:ss
            val request = CreateTrackingRequest(
                visitorId = point.visitorId,
                latitude = point.lat,
                longitude = point.lng,
                trackingDate = point.date,
                trackingTime = point.time.take(5) // "20:46:09" -> "20:46"
            )

            Log.d(TAG, "📤 ارسال نقطه ID=${point.id}: visitor=${point.visitorId}, date=${point.date}, time=${point.time}")

            // ارسال هر نقطه به سرور
            val result = ApiRequestExecutor.execute(
                defaultMessage = "خطا در ارسال موقعیت"
            ) {
                apiService.createTracking(request)
            }.fold(

                onSuccess = { response ->

                    if (response.success) {
                        Log.i(TAG, "✅ نقطه ID=${point.id} با موفقیت ارسال شد")

                        // فقط همین نقطه ارسال‌شده علامت‌گذاری می‌شود
                        locationPointDao.markAsSynced(
                            listOf(point.id)
                        )

                        Result.success(Unit)

                    } else {
                        Log.e(TAG, "❌ سرور نقطه ID=${point.id} را رد کرد: ${response.message}")

                        Result.failure(
                            ApiException(response.message)
                        )
                    }
                },

                onFailure = { error ->
                    Log.e(TAG, "❌ خطای شبکه در ارسال نقطه ID=${point.id}: ${error.message}", error)
                    Result.failure(error)
                }
            )

            // اگر ارسال یک نقطه شکست خورد، ادامه ارسال متوقف می‌شود
            if (result.isFailure) {
                Log.w(TAG, "⚠️ توقف ارسال - $sentCount نقطه ارسال شد")
                return Result.failure(
                    result.exceptionOrNull()
                        ?: Exception("خطا در ارسال موقعیت")
                )
            }

            sentCount++
        }

        Log.i(TAG, "✅ همه نقاط ارسال شدند - تعداد: $sentCount")
        return Result.success(sentCount)
    }

    // دریافت مسیر یک ویزیتور در تاریخ مشخص
    suspend fun fetchTrackingByDate(
        visitorId: String,
        date: String
    ): Result<List<TrackingDto>> {
Log.d("fetchTrackingByDatevisitorId",visitorId)
Log.d("fetchTrackingByDatedate",date)
        return try {

            val response = apiService.getTracking(visitorId, date)

            if (response.isSuccessful && response.body() != null) {

                Result.success(response.body()!!.data)

            } else {

                val errorMsg = response.errorBody()?.string()
                    ?: "خطا در دریافت اطلاعات. کد: ${response.code()}"

                Result.failure(Exception(errorMsg))
            }

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // دریافت آخرین موقعیت ویزیتورها در تاریخ مشخص
    suspend fun fetchLatestTrackingByDate(
        date: String
    ): Result<List<LatestTrackingDto>> {

        return try {

            val response = apiService.getLatestTracking(date)

            if (response.isSuccessful && response.body() != null) {

                Result.success(response.body()!!.data)

            } else {

                val errorMsg = response.errorBody()?.string()
                    ?: "خطا در دریافت اطلاعات. کد: ${response.code()}"

                Result.failure(Exception(errorMsg))
            }

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // حذف نقاط ارسال‌شده قدیمی‌تر از ۷ روز
    suspend fun cleanup() {

        locationPointDao.deleteSyncedBefore(
            System.currentTimeMillis() - RETENTION_MS
        )
    }

    private companion object {
        private const val TAG = "TrackingRepository"
        const val BATCH_SIZE = 100

        const val RETENTION_MS =
            7L * 24 * 60 * 60 * 1000
    }
}
