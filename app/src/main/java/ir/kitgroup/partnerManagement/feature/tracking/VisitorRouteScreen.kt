package ir.kitgroup.partnerManagement.feature.tracking

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.ui.components.DatePickerDialog
import ir.kitgroup.partnerManagement.core.ui.components.DropdownSelectorField
import ir.kitgroup.partnerManagement.core.ui.util.dateStringToUtcMillis
import ir.kitgroup.partnerManagement.core.ui.util.formatJalaliDate
import ir.kitgroup.partnerManagement.core.ui.util.getTodayDateString
import ir.kitgroup.partnerManagement.core.ui.util.jalaliToGregorian
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun VisitorRouteScreen(
    visitorId: String,
    initialDate: String? = null,
    visitorName: String,
    onShowRoute: (visitorId: String, from: Long, to: Long, travelType: String) -> Unit
) {

    val travelTypes = listOf(
        "car" to stringResource(R.string.travel_type_car),
        "motorcycle" to stringResource(R.string.travel_type_motorcycle),
        "pedestrian" to stringResource(R.string.travel_type_pedestrian)
    )

    var travelType by remember { mutableStateOf("car") }

    // اگر تاریخ اولیه فرستاده شده بود آن را استفاده کن وگرنه امروز
    var selectedDate by remember(initialDate) {
        mutableStateOf(initialDate ?: getTodayDateString())
    }

    var showDatePicker by remember {
        mutableStateOf(false)
    }

    // ساعت‌های قابل انتخاب
    val hours = remember {
        (0..23).map {
            "%02d:00".format(it)
        }
    }

    var fromH by remember {
        mutableStateOf("08:00")
    }

    var toH by remember {
        mutableStateOf("17:00")
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    // نمایش تاریخ شمسی
    val selectedJalaliDate = remember(selectedDate) {
        formatJalaliDate(selectedDate)
    }

    // انتخاب تاریخ
    if (showDatePicker) {
        DatePickerDialog(
            initialMillis = dateStringToUtcMillis(selectedDate),
            onDismiss = {
                showDatePicker = false
            },
            onDateSelected = { jalaliDate ->

                val jalaliString = buildString {
                    append(jalaliDate.year)
                    append("/")
                    append(jalaliDate.month.toString().padStart(2, '0'))
                    append("/")
                    append(jalaliDate.day.toString().padStart(2, '0'))
                }

                // تبدیل تاریخ شمسی به میلادی
                selectedDate = jalaliToGregorian(jalaliString).toString()

                showDatePicker = false
                errorMessage = null
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                Text(
                    text = "ویزیتور: $visitorName",
                    style = MaterialTheme.typography.titleMedium
                )

                // انتخاب تاریخ
                Text(
                    text = stringResource(R.string.label_tracking_date),
                    style = MaterialTheme.typography.labelLarge
                )

                OutlinedButton(
                    onClick = {
                        showDatePicker = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(selectedJalaliDate)
                }

                // انتخاب ساعت شروع و پایان
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        Text(stringResource(R.string.label_from_hour))

                        Spacer(Modifier.height(6.dp))

                        DropdownSelectorField(
                            value = fromH,
                            label = stringResource(R.string.label_start_hour),
                            items = hours,
                            onItemSelected = {
                                fromH = it
                                errorMessage = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {

                        Text(stringResource(R.string.label_to_hour))

                        Spacer(Modifier.height(6.dp))

                        DropdownSelectorField(
                            value = toH,
                            label = stringResource(R.string.label_end_hour),
                            items = hours + "23:59",
                            onItemSelected = {
                                toH = it
                                errorMessage = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                // انتخاب نوع مسیریابی
                Text(
                    text = stringResource(R.string.label_navigation_type),
                    style = MaterialTheme.typography.labelLarge
                )

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    travelTypes.forEachIndexed { index, item ->
                        SegmentedButton(
                            selected = travelType == item.first,
                            onClick = {
                                travelType = item.first
                                errorMessage = null
                            },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = travelTypes.size
                            )
                        ) {
                            Text(item.second)
                        }
                    }
                }
                // پیام خطا
                errorMessage?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                // نمایش مسیر
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {

                        if (fromH >= toH) {
                            errorMessage =
                                "ساعت پایان باید بعد از ساعت شروع باشد"
                            return@Button
                        }

                        //  try {

                        val formatter = SimpleDateFormat(
                            "yyyy-MM-dd HH:mm",
                            Locale.US
                        ).apply {
                            isLenient = false
                        }

                        // زمان شروع
                        val from = formatter
                            .parse("$selectedDate $fromH")!!
                            .time

                        // زمان پایان
                        val to = formatter
                            .parse("$selectedDate $toH")!!
                            .time + 59_999L

                        errorMessage = null

                        // ارسال اطلاعات به صفحه نقشه
                        onShowRoute(
                            visitorId,
                            from,
                            to, travelType
                        )

                    }
                ) {
                    Text(stringResource(R.string.label_navigation_show))
                }
            }
        }
    }
}
