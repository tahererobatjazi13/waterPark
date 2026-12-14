package ir.kitgroup.partnerManagement.core.tracking

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import javax.inject.Inject
import javax.inject.Singleton

/**
 * مدیریت Alarm برای شروع/پایان خودکار ردیابی
 * از ساعت‌های کاری کاربر (startTime/endTime) استفاده می‌کند
 */
@Singleton
class TrackingScheduler @Inject constructor(
    private val trackingWindow: TrackingWindow
) {
    private companion object {
        const val REQ_START = 2001
        const val REQ_STOP = 2002
    }

    /** 
     * آلارم شروع و پایان بعدی را براساس ساعت‌های کاری کاربر تنظیم می‌کند
     * هر بار که یکی اجرا شد دوباره صدا زده می‌شود
     */
    suspend fun rescheduleAll(context: Context) {
        val startTime = trackingWindow.nextStartTime()
        val endTime = trackingWindow.nextEndTime()

        schedule(
            context, 
            REQ_START, 
            TrackingAlarmReceiver.ACTION_ALARM_START,
            startTime
        )
        
        schedule(
            context, 
            REQ_STOP, 
            TrackingAlarmReceiver.ACTION_ALARM_STOP,
            endTime
        )
    }

    private fun schedule(context: Context, requestCode: Int, action: String, triggerAt: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            context, requestCode,
            Intent(context, TrackingAlarmReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (canExact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }
}
