package ir.kitgroup.partnerManagement.feature.attendance.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.dao.AttendanceDao
import ir.kitgroup.partnerManagement.core.database.entity.AttendanceEntity
import ir.kitgroup.partnerManagement.core.network.apiService.ApiService
import ir.kitgroup.partnerManagement.core.network.exception.ApiRequestExecutor
import ir.kitgroup.partnerManagement.core.network.model.AttendanceDto
import ir.kitgroup.partnerManagement.feature.attendance.model.CreateAttendanceRequest
import ir.kitgroup.partnerManagement.feature.dashboard.repository.SyncRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AttendanceRepository @Inject constructor(
    private val attendanceDao: AttendanceDao,
    private val apiService: ApiService,
    private val syncRepository: SyncRepository,
    @ApplicationContext private val context: Context
) {

    suspend fun saveLocal(entity: AttendanceEntity): Long {
        return attendanceDao.upsert(entity)
    }

    suspend fun createAttendance(
        entity: AttendanceEntity,
        request: CreateAttendanceRequest
    ): Result<String?> {
        // ۱. ابتدا ذخیره محلی با وضعیت synced = false
        val localId = attendanceDao.upsert(entity.copy(synced = false))

        // ۲. ارسال آنلاین به سرور با استفاده از ApiRequestExecutor پروژه
        return ApiRequestExecutor.execute(
            defaultMessage = context.getString(R.string.error_attendance_create)
        ) {
            apiService.createAttendance(request)
        }.fold(
            onSuccess = { response ->
                // در صورت موفقیت، آپدیت وضعیت سینک به true
                attendanceDao.updateSyncStatus(localId, true)
                // همگام‌سازی سایر اطلاعات داشبورد
                //syncRepository.syncData()
                Result.success(response.message)
            },
            onFailure = { error ->
                // در صورت قطعی اینترنت یا خطا، رکورد آفلاین در دیتابیس باقی می‌ماند
                Result.failure(error)
            }
        )
    }

    suspend fun fetchAttendanceByDate(
        visitorId: String,
        date: String
    ): Result<List<AttendanceDto>> {
        return try {
            val response = apiService.getAttendance(visitorId, date)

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
/*
    *//**
     * ذخیره تردد‌های دریافت‌شده در دیتابیس محلی
     *//*
    suspend fun saveAttendance(attendances: List<AttendanceDto>, visitorId: String) =
        withContext(Dispatchers.IO) {
            val entities = attendances.map { it.toEntity(visitorId) }
            attendanceDao.upsert(entities)
        }

    *//**
     * تبدیل DTO به Entity
     *//*
    private fun AttendanceDto.toEntity(visitorId: String): AttendanceEntity {
        // استخراج تاریخ از attendanceDate (2026-12-03T00:00:00 → 2026-12-03)
        val dateString = attendanceDate.substringBefore("T")

        return AttendanceEntity(
            id = 0, // Room با autoGenerate خودش ID می‌سازد
            visitorId = visitorId,
            date = dateString,
            time = attendanceTime,
            attendanceType = if (attendanceType == 1) 1 else 2, // 1 = ورود، 2 = خروج
            latitude = latitude,
            longitude = longitude,
            timestamp = System.currentTimeMillis(),
            synced = true // از API آمده، پس synced است
        )
    }*/
}
