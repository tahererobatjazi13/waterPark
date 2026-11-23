package ir.kitgroup.partnerManagement.core.tracking

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object TrackingScheduler {
    private const val REQ_START = 2001
    private const val REQ_STOP = 2002

    /** آلارم شروع (۰۸:۰۰) و پایان (۱۷:۰۰) بعدی را تنظیم می‌کند؛ هر بار که یکی اجرا شد دوباره صدا زده می‌شود */
    fun rescheduleAll(context: Context) {
        schedule(context, REQ_START, TrackingAlarmReceiver.ACTION_ALARM_START,
            TrackingWindow.nextOccurrence(TrackingWindow.START_MIN))
        schedule(context, REQ_STOP, TrackingAlarmReceiver.ACTION_ALARM_STOP,
            TrackingWindow.nextOccurrence(TrackingWindow.END_MIN))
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
