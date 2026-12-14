
package ir.kitgroup.partnerManagement.core.tracking

import android.util.Log
import ir.kitgroup.partnerManagement.core.repository.AppConfigRepository
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * بازه مجاز ردیابی خودکار براساس ساعت‌های کاری ذخیره‌شده در Room
 */
@Singleton
class TrackingWindow @Inject constructor(
    private val appConfigRepository: AppConfigRepository
) {

    /**
     * بررسی می‌کند زمان فعلی در بازه کاری کاربر هست یا خیر
     */
    suspend fun isInWindow(
        now: Long = System.currentTimeMillis()
    ): Boolean {

        val config = appConfigRepository.getConfig()

        // اگر تنظیمات هنوز از سرور دریافت نشده باشد، ردیابی انجام نشود
        if (config == null) return false

        val startTime = config.visitorStartTime
        val endTime = config.visitorEndTime

        // اگر ساعت‌ها تنظیم نشده باشند، ردیابی انجام نشود
        if (startTime.isBlank() || endTime.isBlank()) return false

        val startMin = timeStringToMinutes(startTime) ?: return false
        val endMin = timeStringToMinutes(endTime) ?: return false

        val calendar = Calendar.getInstance().apply {
            timeInMillis = now
        }

        val currentMin =
            calendar.get(Calendar.HOUR_OF_DAY) * 60 +
                    calendar.get(Calendar.MINUTE)

        return currentMin in startMin until endMin
    }

    /**
     * محاسبه نزدیک‌ترین زمان شروع کار
     */
    suspend fun nextStartTime(
        now: Long = System.currentTimeMillis()
    ): Long {

        val config = appConfigRepository.getConfig()
        val startTime = config?.visitorStartTime
        Log.d("DashboardDebug", "startTime = $startTime")
        val startMin = timeStringToMinutes(startTime.orEmpty()) ?: 8 * 60

        return nextOccurrence(startMin, now)
    }

    /**
     * محاسبه نزدیک‌ترین زمان پایان کار
     */
    suspend fun nextEndTime(
        now: Long = System.currentTimeMillis()
    ): Long {

        val config = appConfigRepository.getConfig()
        val endTime = config?.visitorEndTime
        Log.d("DashboardDebug", "endTime = $endTime")

        val endMin = timeStringToMinutes(endTime.orEmpty()) ?: 19 * 60

        return nextOccurrence(endMin, now)
    }

    /**
     * تبدیل ساعت به دقیقه از نیمه‌شب
     * مثال: 08:30 = 510
     */
    private fun timeStringToMinutes(time: String): Int? {
        return try {
            val parts = time.split(":")

            if (parts.size != 2) return null

            val hour = parts[0].toInt()
            val minute = parts[1].toInt()

            if (hour !in 0..23 || minute !in 0..59) {
                return null
            }

            hour * 60 + minute

        } catch (e: Exception) {
            null
        }
    }

    /**
     * نزدیک‌ترین زمان آینده برای یک دقیقه مشخص از روز
     */
    private fun nextOccurrence(
        minuteOfDay: Int,
        now: Long = System.currentTimeMillis()
    ): Long {

        val calendar = Calendar.getInstance().apply {
            timeInMillis = now

            set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
            set(Calendar.MINUTE, minuteOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (calendar.timeInMillis <= now) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        return calendar.timeInMillis
    }
}
