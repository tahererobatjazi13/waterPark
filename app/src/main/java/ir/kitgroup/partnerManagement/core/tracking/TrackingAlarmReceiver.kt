package ir.kitgroup.partnerManagement.core.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import ir.kitgroup.partnerManagement.core.ui.util.datastore.MainPreferences
import ir.kitgroup.partnerManagement.service.TrackingService
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 
 * دریافت آلارم‌های شروع/پایان خودکار و بوت دستگاه
 * از ساعت‌های کاری کاربر استفاده می‌کند
 */
@AndroidEntryPoint
class TrackingAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var mainPreferences: MainPreferences

    @Inject
    lateinit var trackingScheduler: TrackingScheduler

    @Inject
    lateinit var trackingWindow: TrackingWindow

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                // همیشه آلارم‌های بعدی را براساس ساعت‌های کاری کاربر تنظیم کن
                trackingScheduler.rescheduleAll(context)

                val visitorId = mainPreferences.getVisitorId()
                val roleCode = mainPreferences.roleCode.first()
                val isVisitor = visitorId.isNotBlank() && roleCode != SUPERVISOR_ROLE_CODE
                if (!isVisitor) return@launch

                when (intent.action) {
                    ACTION_ALARM_START -> {
                        // شروع خودکار در ساعت کاری
                        startService(context, TrackingService.ACTION_START)
                    }
                    ACTION_ALARM_STOP -> {
                        // توقف خودکار در پایان ساعت کاری
                        startService(context, TrackingService.ACTION_STOP)
                    }
                    Intent.ACTION_BOOT_COMPLETED -> {
                        // اگر دستگاه بوت شد و در ساعت کاری است، شروع کن
                        if (trackingWindow.isInWindow()) {
                            startService(context, TrackingService.ACTION_START)
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun startService(context: Context, action: String) {
        try {
            ContextCompat.startForegroundService(
                context,
                Intent(context, TrackingService::class.java).setAction(action)
            )
        } catch (_: Exception) {
            // ممکن است سیستم شروع سرویس از پس‌زمینه را رد کند
        }
    }

    companion object {
        const val ACTION_ALARM_START = "ir.kitgroup.partnerManagement.action.ALARM_START_TRACKING"
        const val ACTION_ALARM_STOP = "ir.kitgroup.partnerManagement.action.ALARM_STOP_TRACKING"
        private const val SUPERVISOR_ROLE_CODE = 1
    }
}
