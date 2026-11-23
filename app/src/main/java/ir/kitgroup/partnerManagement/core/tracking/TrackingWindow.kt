package ir.kitgroup.partnerManagement.core.tracking

import java.util.Calendar

/** بازه‌ی مجاز ردیابی خودکار: هر روز ۰۸:۰۰ تا ۱۷:۰۰ به وقت دستگاه */
object TrackingWindow {
    const val START_MIN = 8 * 60
    const val END_MIN = 17 * 60

    fun isInWindow(now: Long = System.currentTimeMillis()): Boolean {
        val c = Calendar.getInstance().apply { timeInMillis = now }
        val m = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        return m in START_MIN until END_MIN
    }

    /** نزدیک‌ترین زمان آینده‌ی یک دقیقه‌ی مشخص از روز */
    fun nextOccurrence(minuteOfDay: Int, now: Long = System.currentTimeMillis()): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
            set(Calendar.MINUTE, minuteOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (c.timeInMillis <= now) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }
}
