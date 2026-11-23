package ir.kitgroup.partnerManagement.feature.attendance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.entity.AttendanceEntity
import ir.kitgroup.partnerManagement.core.ui.components.CustomHeader
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ir.kitgroup.partnerManagement.core.ui.util.changeDate
import ir.kitgroup.partnerManagement.core.ui.util.dateStringToUtcMillis
import ir.kitgroup.partnerManagement.core.ui.util.getTodayDateString
import ir.kitgroup.partnerManagement.core.ui.components.DatePickerDialog
import ir.kitgroup.partnerManagement.core.ui.util.jalaliToGregorian
import ir.kitgroup.partnerManagement.core.ui.util.formatJalaliDate


@Composable
fun AttendanceHistoryScreen(
    onBack: () -> Unit,
    viewModel: AttendanceHistoryViewModel = hiltViewModel()
) {
    val records by viewModel.records.collectAsStateWithLifecycle()

    // تاریخ انتخاب‌شده؛ مقدار آن دقیقاً با فرمت دیتابیس است.
    var selectedDate by rememberSaveable {
        mutableStateOf(getTodayDateString())
    }

    var showDatePicker by rememberSaveable {
        mutableStateOf(false)
    }

    // فقط ترددهای تاریخ انتخاب‌شده
    val filteredRecords = remember(records, selectedDate) {
        records
            .filter { it.date == selectedDate }
            .sortedByDescending { it.timestamp }
    }

    val selectedJalaliDate = remember(selectedDate) {
        formatJalaliDate(selectedDate)
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {

            CustomHeader(
                title = stringResource(R.string.label_attendance_history_title),
                showBackButton = true,
                onBackClick = onBack
            )

            // انتخاب تاریخ
            AttendanceDateSelector(
                selectedDate = selectedJalaliDate,
                onPreviousDay = {
                    selectedDate = changeDate(selectedDate, -1)
                },
                onNextDay = {
                    selectedDate = changeDate(selectedDate, 1)
                },
                onSelectDate = {
                    showDatePicker = true
                }
            )

            // تعداد ترددهای روز انتخاب‌شده
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ترددهای این روز",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${filteredRecords.size} مورد",
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 6.dp
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (filteredRecords.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "ترددی برای این تاریخ ثبت نشده است",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = "تاریخ دیگری را انتخاب کنید",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        horizontal = 16.dp,
                        vertical = 8.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = filteredRecords,
                        key = { it.id }
                    ) { record ->
                        AttendanceRow(record = record)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            initialMillis = dateStringToUtcMillis(selectedDate),
            onDismiss = {
                showDatePicker = false
            },
            onDateSelected = { jalaliDate ->

                // تبدیل تاریخ انتخاب‌شده شمسی به رشته
                val jalaliString = buildString {
                    append(jalaliDate.year)
                    append("/")
                    append(jalaliDate.month.toString().padStart(2, '0'))
                    append("/")
                    append(jalaliDate.day.toString().padStart(2, '0'))
                }

                // تبدیل تاریخ شمسی به میلادی برای تطبیق با دیتابیس
                selectedDate = jalaliToGregorian(jalaliString).toString()

                // بستن تقویم
                showDatePicker = false
            }
        )
    }
}

@Composable
private fun AttendanceDateSelector(
    selectedDate: String,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectDate: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = "تاریخ موردنظر",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPreviousDay,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        horizontal = 4.dp,
                        vertical = 10.dp
                    )
                ) {
                    Text("روز قبل")
                }

                Button(
                    onClick = onSelectDate,
                    modifier = Modifier.weight(1.5f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(
                        horizontal = 6.dp,
                        vertical = 10.dp
                    )
                ) {
                    Text(
                        text = selectedDate,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onNextDay,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        horizontal = 4.dp,
                        vertical = 10.dp
                    )
                ) {
                    Text("روز بعد")
                }
            }
        }
    }
}

@Composable
private fun AttendanceRow(
    record: AttendanceEntity
) {
    val isIn = record.type == AttendanceEntity.TYPE_IN

    val statusColor = if (isIn) {
        Color(0xFF2E7D32)
    } else {
        Color(0xFFC62828)
    }

    val statusBackground = statusColor.copy(alpha = 0.10f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                // نوع تردد
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBackground
                ) {
                    Text(
                        text = stringResource(
                            if (isIn) {
                                R.string.label_attendance_type_in
                            } else {
                                R.string.label_attendance_type_out
                            }
                        ),
                        modifier = Modifier.padding(
                            horizontal = 14.dp,
                            vertical = 7.dp
                        ),
                        color = statusColor,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                // ساعت
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "ساعت ثبت",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = record.time,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.outlineVariant.copy(
                    alpha = 0.35f
                ),
                shape = RoundedCornerShape(1.dp)
            ) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 0.5.dp)
                )
            }

            // وضعیت موقعیت مکانی
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (record.lat != null && record.lng != null) {
                        "●"
                    } else {
                        "○"
                    },
                    color = if (record.lat != null && record.lng != null) {
                        Color(0xFF2E7D32)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )

                Text(
                    text = stringResource(
                        if (record.lat != null && record.lng != null) {
                            R.string.desc_attendance_has_location
                        } else {
                            R.string.desc_attendance_no_location
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}