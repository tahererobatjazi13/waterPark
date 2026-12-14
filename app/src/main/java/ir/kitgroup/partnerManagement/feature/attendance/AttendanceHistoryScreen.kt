package ir.kitgroup.partnerManagement.feature.attendance

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.network.model.AttendanceDto
import ir.kitgroup.partnerManagement.core.ui.components.CustomButton
import ir.kitgroup.partnerManagement.core.ui.theme.LocalPartnerManagementColors
import ir.kitgroup.partnerManagement.core.ui.util.changeDate
import ir.kitgroup.partnerManagement.core.ui.util.dateStringToUtcMillis
import ir.kitgroup.partnerManagement.core.ui.util.formatJalaliDate
import ir.kitgroup.partnerManagement.core.ui.util.jalaliToGregorian
import ir.kitgroup.partnerManagement.core.ui.util.getTodayDateString
import ir.kitgroup.partnerManagement.core.ui.components.DatePickerDialog
import ir.kitgroup.partnerManagement.core.ui.components.EmptyState
import ir.kitgroup.partnerManagement.core.ui.util.DataState
import ir.kitgroup.partnerManagement.core.ui.util.isInternetAvailable
import ir.kitgroup.partnerManagement.core.ui.components.BouncingDotsIndicator

@Composable
fun AttendanceHistoryScreen(
    visitorId: String? = null,
    onBack: () -> Unit,
    onLocationClick: (Double, Double) -> Unit = { _, _ -> },
    viewModel: AttendanceHistoryViewModel = hiltViewModel()
) {
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()

    val context = LocalContext.current

    var selectedDate by rememberSaveable {
        mutableStateOf(getTodayDateString())
    }

    var showDatePicker by rememberSaveable {
        mutableStateOf(false)
    }

    // بارگذاری تردد‌ها هنگام تغییر تاریخ
    LaunchedEffect(selectedDate) {
        val online = isInternetAvailable(context)

        viewModel.ensureAttendanceLoaded(
            targetVisitorId = visitorId,
            date = selectedDate,
            isOnline = online
        )
    }

    // فقط ترددهای تاریخ انتخاب‌شده
    val filteredRecords = remember(attendanceState) {
        (attendanceState as? DataState.Success)
            ?.data
            .orEmpty()
    }

    val selectedJalaliDate = remember(selectedDate) {
        formatJalaliDate(selectedDate)
    }

    val openLocation: (AttendanceDto) -> Unit = { record ->
        val lat = record.latitude
        val lng = record.longitude

        if (lat == null || lng == null) {
            Toast.makeText(
                context,
                "برای این تردد موقعیت مکانی ثبت نشده است",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng")
            val intent = Intent(Intent.ACTION_VIEW, uri)

            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "برنامه نقشه‌ای روی گوشی پیدا نشد",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(it)
        ) {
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

            when (val state = attendanceState) {

                is DataState.Idle -> {
                    Spacer(modifier = Modifier.weight(1f))
                }

                is DataState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        BouncingDotsIndicator(
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                is DataState.Error -> {
                    val errorMessage = (attendanceState as DataState.Error).error.asString(context)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {

                        Text(
                            text = state.error.asString(context),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        CustomButton(
                            text = stringResource(R.string.label_retry),
                            onClick = {
                                val online = isInternetAvailable(context)

                                viewModel.retry(
                                    visitorId = visitorId,

                                    date = selectedDate,
                                    isOnline = online
                                )
                            },
                            fillMaxWidth = false
                        )
                    }
                }

                is DataState.Success -> {
                    attendanceState
                    if (state.data.isEmpty()) {

                        EmptyState(
                            textRes = R.string.msg_no_item_found,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )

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
                                items = state.data

                            ) { record ->

                                AttendanceRow(
                                    record = record,
                                    onClick = {
                                        record.latitude?.let { lat ->
                                            record.longitude?.let { lng ->
                                                onLocationClick(lat, lng)
                                            }
                                        }
                                    }
                                )
                            }
                        }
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
                val jalaliString = buildString {
                    append(jalaliDate.year)
                    append("/")
                    append(jalaliDate.month.toString().padStart(2, '0'))
                    append("/")
                    append(jalaliDate.day.toString().padStart(2, '0'))
                }
                selectedDate = jalaliToGregorian(jalaliString).toString()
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
                    Text(stringResource(R.string.label_previous_day))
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
                    Text(stringResource(R.string.label_next_day))
                }
            }
        }
    }
}

@Composable
private fun AttendanceRow(
    record: AttendanceDto,
    onClick: () -> Unit
) {
    // طبق Swagger سرور: 1 = ورود، 2 = خروج
    val isIn = record.attendanceType == 1
    val hasLocation = record.latitude?.let { lat ->
        record.longitude?.let { lng ->
            lat != 0.0 &&
                    lng != 0.0 &&
                    lat in -90.0..90.0 &&
                    lng in -180.0..180.0
        }
    } ?: false

    val statusColor = if (isIn) {
        Color(0xFF2E7D32)
    } else {
        Color(0xFFC62828)
    }
    val appColors = LocalPartnerManagementColors.current
    val statusBackground = statusColor.copy(alpha = 0.10f)

    Card(
        onClick = { if (hasLocation) onClick() },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(width = 0.8.dp, color = appColors.border.copy(alpha = 0.8f))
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
                        text = record.attendanceTime ?: "--:--",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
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
                    text = if (hasLocation) "●" else "○",
                    color = if (hasLocation) {
                        Color(0xFF2E7D32)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )

                Text(
                    text = if (hasLocation)
                        stringResource(R.string.desc_attendance_has_location) + " (مشاهده روی نقشه)"
                    else
                        stringResource(R.string.desc_attendance_no_location),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
