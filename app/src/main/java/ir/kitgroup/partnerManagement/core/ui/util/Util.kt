package ir.kitgroup.partnerManagement.core.ui.util

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.network.model.AttachmentFileDto
import ir.kitgroup.partnerManagement.core.ui.model.OrganizationImageItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import saman.zamani.persiandate.PersianDate
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.DecimalFormat
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/** دانلود عکس و ذخیره روی حافظه داخلی */
suspend fun saveBase64ImageToFile(base64Data: String, fileName: String, context: Context): String? {
    return withContext(Dispatchers.IO) {
        try {
            // پاک‌سازی احتمالی header و newlineها
            val cleanedBase64 = base64Data.substringAfter(",").replace("\n", "").replace("\r", "")

            // decode Base64
            val bytes = android.util.Base64.decode(cleanedBase64, android.util.Base64.DEFAULT)

            // ایجاد فایل با پسوند jpg در حافظه داخلی
            val file = File(context.filesDir, "$fileName.jpg")
            file.outputStream().use { it.write(bytes) }

            // بازگرداندن مسیر فایل
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

fun isInternetAvailable(context: Context): Boolean {
    val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    } else {
        val networkInfo = connectivityManager.activeNetworkInfo
        return networkInfo != null && networkInfo.isConnected
    }
}


fun getTypefaceRegular(context: Context): Typeface {
    return ResourcesCompat.getFont(context, R.font.iran_sans)!!
}

fun getColorAttr(ctx: Context, attrId: Int): Int {
    val typedValue = TypedValue()
    ctx.theme.resolveAttribute(attrId, typedValue, true)
    return ContextCompat.getColor(ctx, typedValue.resourceId)
}

fun Context.getColorFromAttr(attr: Int): Int {
    val typedValue = TypedValue()
    theme.resolveAttribute(attr, typedValue, true)
    return typedValue.data
}

fun hideKeyboard(activity: Activity) {
    val imm = activity.getSystemService(Activity.INPUT_METHOD_SERVICE) as InputMethodManager
    var view = activity.currentFocus
    if (view == null) {
        view = View(activity)
    }
    imm.hideSoftInputFromWindow(view.windowToken, 0)
}

class Event<out T>(private val content: T) {

    private var hasBeenHandled = false

    fun getContentIfNotHandled(): T? {
        return if (hasBeenHandled) {
            null
        } else {
            hasBeenHandled = true
            content
        }
    }
}

fun String.toEnglishDigits(): String {

    val persianDigits = "۰۱۲۳۴۵۶۷۸۹"
    val arabicDigits = "٠١٢٣٤٥٦٧٨٩"

    return buildString {

        for (char in this@toEnglishDigits) {

            when {
                char in persianDigits -> {
                    append(
                        ('0'.code + persianDigits.indexOf(char))
                            .toChar()
                    )
                }

                char in arabicDigits -> {
                    append(
                        ('0'.code + arabicDigits.indexOf(char))
                            .toChar()
                    )
                }

                else -> append(char)
            }
        }
    }
}

fun String.fixPersianChars(): String {
    return replace('ي', 'ی')
        .replace('ى', 'ی')
        .replace('ك', 'ک')
}

object ErrorHandler {
    fun getHttpErrorMessage(context: Context, code: Int, message: String?): String {
        return when (code) {
            400 -> context.getString(R.string.error_bad_request)
            401 -> context.getString(R.string.error_unauthorized)
            403 -> context.getString(R.string.error_forbidden)
            404 -> context.getString(R.string.error_not_found)
            500 -> context.getString(R.string.error_internal_server)
            else -> getErrorMessage(context, message)
        }
    }

    private fun getErrorMessage(context: Context, message: String?): String {
        return when {
            message.isNullOrBlank() -> context.getString(R.string.error_unknown)
            message.contains("timeout", ignoreCase = true) ->
                context.getString(R.string.error_timeout)

            message.contains("Unable to resolve host", ignoreCase = true) ->
                context.getString(R.string.error_network_internet)

            else -> message
        }
    }

    fun getExceptionMessage(context: Context, throwable: Throwable): String {
        return when (throwable) {
            is IOException -> context.getString(R.string.error_network_internet)
            is HttpException -> getErrorMessage(context, throwable.message())
            else -> context.getString(R.string.error_unknown)
        }
    }
}


fun isValidIranianMobile(mobile: String): Boolean {
    val normalizedMobile = mobile
        .trim()
        .replace("۰", "0")
        .replace("۱", "1")
        .replace("۲", "2")
        .replace("۳", "3")
        .replace("۴", "4")
        .replace("۵", "5")
        .replace("۶", "6")
        .replace("۷", "7")
        .replace("۸", "8")
        .replace("۹", "9")
        .replace("٠", "0")
        .replace("١", "1")
        .replace("٢", "2")
        .replace("٣", "3")
        .replace("٤", "4")
        .replace("٥", "5")
        .replace("٦", "6")
        .replace("٧", "7")
        .replace("٨", "8")
        .replace("٩", "9")

    return normalizedMobile.matches(Regex("^09\\d{9}$"))
}

fun convertNumbersToEnglish(input: String): String {
    val arabicNumbers = listOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    val persianNumbers = listOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val englishNumbers = listOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9')

    var result = input
    for (i in 0..9) {
        result = result.replace(persianNumbers[i], englishNumbers[i])
        result = result.replace(arabicNumbers[i], englishNumbers[i])
    }
    return result
}
fun formatJalaliDateTime(date: String?): String {
    if (date.isNullOrBlank()) return "-"

    return try {
        val instant = java.time.Instant.parse(date)

        val zonedDateTime = instant
            .atZone(java.time.ZoneId.systemDefault())

        val datePart = formatJalaliDate(
            zonedDateTime.toLocalDate().toString()
        )

        val timePart = zonedDateTime.format(
            java.time.format.DateTimeFormatter.ofPattern("HH:mm")
        )

        "$timePart - $datePart"
    } catch (e: Exception) {
        formatJalaliDate(date)
    }
}
fun formatJalaliDate(dateString: String?): String {
    if (dateString.isNullOrBlank()) return "-"
    return try {
        // اگر تاریخ فقط شامل yyyy-MM-dd بود یا فرمت کامل ISO داشت
        val cleanDate = dateString.substringBefore("T").trim()
        val parts = cleanDate.split("-")
        if (parts.size == 3) {
            val year = parts[0].toInt()
            val month = parts[1].toInt()
            val day = parts[2].toInt()

            val persianDate = PersianDate()
            val jalali = persianDate.gregorian_to_jalali(year, month, day)
            // فرمت خروجی: 1405/07/29
            String.format(
                java.util.Locale.US,
                "%04d/%02d/%02d",
                jalali[0],
                jalali[1],
                jalali[2]
            )
        } else {
            dateString
        }
    } catch (e: Exception) {
        dateString
    }
}


@Composable
fun String?.toAmountDisplay(): String {
    if (isNullOrBlank()) {
        return stringResource(R.string.value_not_available)
    }

    val longValue = this.replace(",", "").toDoubleOrNull()?.toLong()
    val formattedAmount = if (longValue != null) {
        NumberFormat.getNumberInstance(Locale.US).format(longValue)
    } else {
        this
    }

    return stringResource(
        R.string.value_amount_rial,
        formattedAmount
    )
}

fun jalaliToGregorian(date: String): String? {
    return try {
        val normalizedDate = date
            .replace('-', '/')
            .replace('۰', '0')
            .replace('۱', '1')
            .replace('۲', '2')
            .replace('۳', '3')
            .replace('۴', '4')
            .replace('۵', '5')
            .replace('۶', '6')
            .replace('۷', '7')
            .replace('۸', '8')
            .replace('۹', '9')

        val parts = normalizedDate.split("/")

        if (parts.size != 3) return null

        val year = parts[0].toInt()
        val month = parts[1].toInt()
        val day = parts[2].toInt()

        val gregorian = PersianDate().jalali_to_gregorian(
            year,
            month,
            day
        )

        String.format(
            Locale.US,
            "%04d-%02d-%02d",
            gregorian[0],
            gregorian[1],
            gregorian[2]
        )
    } catch (e: Exception) {
        Log.e("jalaliToGregorian", "Date conversion failed: $date", e)
        null
    }
}

fun convertOptionalJalaliDate(value: String?): String? {
    return value
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { jalaliToGregorian(it) }
        ?.takeIf { it.isNotBlank() }
}

fun formatPercentForInput(value: Double?): String {
    if (value == null) return ""

    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        value.toString()
    }
}

fun formatJalali(year: Int, month: Int, day: Int): String {
    return String.format(Locale.US, "%04d/%02d/%02d", year, month, day)
}

fun extractErrorMessage(
    errorBody: String?,
    defaultMessage: String
): String {
    if (errorBody.isNullOrBlank()) {
        return defaultMessage
    }

    return try {
        val json = org.json.JSONObject(errorBody)

        json.optString("message")
            .takeIf { it.isNotBlank() }
            ?: defaultMessage

    } catch (e: Exception) {
        errorBody
    }
}


/** تبدیل millis به ISO-8601 (UTC) برای ارسال به API */
fun convertMillisToIso(millis: Long): String {
    val dateTime = Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
    return dateTime.toInstant(ZoneOffset.UTC)
        .atOffset(ZoneOffset.UTC)
        .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
}

/** تبدیل millis به تاریخ شمسی برای نمایش */
fun convertMillisToJalali(millis: Long): String {
    val persianDate = PersianDate(millis)
    return String.format(
        Locale.US,
        "%04d/%02d/%02d",
        persianDate.shYear,
        persianDate.shMonth,
        persianDate.shDay
    )
}

/** تبدیل شیء JalaliDate به میلی‌ثانیه */
fun jalaliToMillis(jalali: ir.kitgroup.partnerManagement.core.ui.components.JalaliDate): Long {
    return PersianDate().apply {
        shYear = jalali.year
        shMonth = jalali.month
        shDay = jalali.day
        hour = 0
        minute = 0
        second = 0
    }.time
}

fun formatPrice(price: Long?): String {
    if (price == null) return "0"
    return try {
        DecimalFormat("#,###").format(price)
    } catch (_: Exception) {
        price.toString()
    }
}

fun Throwable.isNetworkError(): Boolean {
    return this is IOException ||
            this is UnknownHostException ||
            this is SocketTimeoutException ||
            this is ConnectException
}


object AttachmentMimeTypes {
    val ALLOWED_MIME_TYPES = setOf(
        // تصاویر
        "image/jpeg",
        "image/png",
        "image/webp",
        // اسناد
        "application/pdf",
        "application/msword", // .doc
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document" // .docx
    )

    fun getExtension(mimeType: String?, defaultName: String? = null): String {
        return when (mimeType?.lowercase()) {
            "application/pdf" -> ".pdf"
            "application/msword" -> ".doc"
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> ".docx"
            "image/png" -> ".png"
            "image/webp" -> ".webp"
            "image/jpeg", "image/jpg" -> ".jpg"
            else -> {
                // اگر MimeType نامشخص بود، از روی نام اصلی فایل بررسی می‌کنیم
                defaultName?.substringAfterLast('.', "")?.takeIf { it.isNotBlank() }?.let { ".$it" }
                    ?: ".bin"
            }
        }
    }

    fun isAllowed(mimeType: String?): Boolean {
        if (mimeType == null) return false
        return ALLOWED_MIME_TYPES.any { it.equals(mimeType, ignoreCase = true) }
    }
}

/**
 * دریافت تاریخ امروز با فرمت میلادی yyyy-MM-dd
 */
fun getTodayDateString(): String {
    return SimpleDateFormat(
        "yyyy-MM-dd",
        Locale.US
    ).format(Date())
}

/**
 * تبدیل تاریخ yyyy-MM-dd به میلی‌ثانیه UTC
 */
fun dateStringToUtcMillis(date: String): Long? {
    return runCatching {
        val formatter = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.US
        ).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }

        formatter.parse(date)?.time
    }.getOrNull()
}

/**
 * تبدیل میلی‌ثانیه UTC به تاریخ yyyy-MM-dd
 */
fun utcMillisToDateString(millis: Long): String {
    return SimpleDateFormat(
        "yyyy-MM-dd",
        Locale.US
    ).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date(millis))
}

/**
 * تغییر تاریخ به تعداد روز مشخص
 *
 * amount = -1 روز قبل
 * amount =  1 روز بعد
 */
fun changeDate(
    date: String,
    amount: Int
): String {
    val millis = dateStringToUtcMillis(date) ?: return date

    val calendar = Calendar.getInstance(
        TimeZone.getTimeZone("UTC"),
        Locale.US
    ).apply {
        timeInMillis = millis
        add(Calendar.DAY_OF_MONTH, amount)
    }

    return utcMillisToDateString(calendar.timeInMillis)
}

fun mapDtosToImageItems(
    context: Context,
    attachments: List<AttachmentFileDto>,
    currentBaseUrl: String
): List<OrganizationImageItem> {
    val imagesDir = File(context.filesDir, "attachments")
    return attachments.map { attachment ->
        val extension = if (!attachment.fileExtension.isNullOrBlank()) {
            if (attachment.fileExtension.startsWith(".")) attachment.fileExtension else ".${attachment.fileExtension}"
        } else ".jpg"

        val localFile = File(imagesDir, "${attachment.attachmentFileId}$extension")
        val localUri = if (localFile.exists()) Uri.fromFile(localFile) else null

        val serverImageUrl = when {
            !attachment.fileUrl.isNullOrBlank() && attachment.fileUrl.startsWith("http", true) -> {
                attachment.fileUrl
            }

            !attachment.fileUrl.isNullOrBlank() -> {
                val cleanPath = attachment.fileUrl.removePrefix("/")
                "$currentBaseUrl/$cleanPath"
            }

            else -> {
                "$currentBaseUrl/api/OrgAttachmentFiles/download/${attachment.attachmentFileId}"
            }
        }

        OrganizationImageItem(
            uri = localUri,
            fileType = attachment.fileType,
            description = attachment.description.orEmpty(),
            uploadedFileId = attachment.attachmentFileId,
            serverImageUrl = serverImageUrl
        )
    }


}

 fun calculateDistance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
    val location1 = android.location.Location("").apply {
        latitude = lat1
        longitude = lng1
    }
    val location2 = android.location.Location("").apply {
        latitude = lat2
        longitude = lng2
    }
    return location1.distanceTo(location2)
}