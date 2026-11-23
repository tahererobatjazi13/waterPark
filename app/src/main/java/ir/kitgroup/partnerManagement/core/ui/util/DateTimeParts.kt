package ir.kitgroup.partnerManagement.core.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateTimeParts {
    fun date(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

    fun time(millis: Long): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(millis))
}
