package ir.kitgroup.partnerManagement.core.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 
 * پس از ریست دستگاه، آلارم‌های خودکار را براساس ساعت‌های کاری کاربر تنظیم می‌کند
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var trackingScheduler: TrackingScheduler

    @Inject
    lateinit var trackingWindow: TrackingWindow

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                // تنظیم آلارم‌های خودکار براساس startTime/endTime کاربر
                trackingScheduler.rescheduleAll(context)
                
                // اگر در ساعت کاری است، شروع کن
                if (trackingWindow.isInWindow()) {
                    context.sendBroadcast(
                        Intent(context, TrackingAlarmReceiver::class.java)
                            .setAction(TrackingAlarmReceiver.ACTION_ALARM_START)
                    )
                }
            } finally {
                pending.finish()
            }
        }
    }
}
