package ir.kitgroup.partnerManagement.core.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** پس از ریست دستگاه، آلارم‌ها را دوباره تنظیم می‌کند */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            TrackingScheduler.rescheduleAll(context)
            if (TrackingWindow.isInWindow()) {
                // فقط برای ارسال به گیرنده‌ی داخلی، با اکشن اختصاصی خودمان
                context.sendBroadcast(
                    Intent(context, TrackingAlarmReceiver::class.java)
                        .setAction(TrackingAlarmReceiver.ACTION_ALARM_START)
                )
            }
        }
    }
}
