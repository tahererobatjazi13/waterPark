package ir.kitgroup.partnerManagement.feature.tracking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import ir.kitgroup.partnerManagement.core.network.model.LatestTrackingDto
import ir.kitgroup.partnerManagement.core.ui.components.BouncingDotsIndicator
import ir.kitgroup.partnerManagement.core.ui.components.CustomButton
import ir.kitgroup.partnerManagement.core.ui.components.EmptyState
import ir.kitgroup.partnerManagement.feature.neshan.NeshanTrackingMap
import ir.kitgroup.partnerManagement.core.ui.theme.Green
import ir.kitgroup.partnerManagement.core.ui.util.DataState
import ir.kitgroup.partnerManagement.core.ui.util.changeDate
import ir.kitgroup.partnerManagement.core.ui.util.formatJalaliDate
import ir.kitgroup.partnerManagement.core.ui.util.getTodayDateString
import ir.kitgroup.partnerManagement.core.ui.util.isInternetAvailable

private const val ONLINE_THRESHOLD_MINUTES = 10

@Composable
fun LatestTrackingScreen(
    onVisitorClick: (visitorId: String, visitorName: String, selectedDate: String) -> Unit,
    latestTrackingViewModel: LatestTrackingViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val latestTrackingState by latestTrackingViewModel.latestTracking.collectAsStateWithLifecycle()
    val neshanMapKey by latestTrackingViewModel.neshanMapKey.collectAsStateWithLifecycle()

    var selectedDate by rememberSaveable {
        mutableStateOf(getTodayDateString())
    }

    var showDatePicker by rememberSaveable {
        mutableStateOf(false)
    }

    // دریافت داده‌ها با تغییر تاریخ
    LaunchedEffect(selectedDate) {
        val online = isInternetAvailable(context)
        latestTrackingViewModel.ensureLatestTrackingLoaded(
            date = selectedDate,
            isOnline = online
        )
    }

    // لیست ویزیتورهای دریافتی از وب‌سرویس
    val trackingList: List<LatestTrackingDto> = remember(latestTrackingState) {
        (latestTrackingState as? DataState.Success)?.data.orEmpty()
    }

    val selectedJalaliDate = remember(selectedDate) {
        formatJalaliDate(selectedDate)
    }

    var selectedVisitorId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    // انتخاب خودکار اولین ویزیتور یا حفظ انتخاب قبلی
    LaunchedEffect(trackingList) {
        if (selectedVisitorId == null || trackingList.none { it.visitorId == selectedVisitorId }) {
            selectedVisitorId = trackingList.firstOrNull()?.visitorId
        }
    }

    val selectedVisitor = remember(trackingList, selectedVisitorId) {
        trackingList.firstOrNull { it.visitorId == selectedVisitorId }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // تاریخ
            TrackingDateSelector(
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

            when (val state = latestTrackingState) {
                is DataState.Idle -> {
                    Spacer(modifier = Modifier.weight(1f))
                }

                is DataState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        BouncingDotsIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                is DataState.Error -> {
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

                                latestTrackingViewModel.retry(
                                    date = selectedDate,
                                    isOnline = online
                                )
                            },
                            fillMaxWidth = false
                        )
                    }
                }

                is DataState.Success -> {

                    if (state.data.isEmpty()) {
                        EmptyState(
                            textRes = R.string.msg_no_item_found,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    } else {
                        // -----------------------------
                        // لیست ویزیتورها
                        // -----------------------------
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.40f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.label_visitors_list),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(modifier = Modifier.weight(1f))

                                Text(
                                    text = "${trackingList.size} ویزیتور",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(
                                    items = trackingList,
                                    key = { it.visitorId }
                                ) { item ->
                                    val isOnline = isVisitorOnline(item.trackingTimeMinute)
                                    val isSelected = selectedVisitorId == item.visitorId

                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedVisitorId = item.visitorId
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(
                                                    alpha = 0.4f
                                                )
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            }
                                        ),
                                        border = if (isSelected) {
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                        } else null
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .background(
                                                            color = if (isOnline) Green else Color.Gray,
                                                            shape = CircleShape
                                                        )
                                                )

                                                Spacer(modifier = Modifier.width(7.dp))

                                                Text(
                                                    text = item.visitorName.ifBlank { "بدون نام" },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(8.dp))

                                            Text(
                                                text = if (isOnline) {
                                                    "هم اکنون فعال (${item.trackingTime})"
                                                } else {
                                                    "آخرین تردد: ${item.trackingTime}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        // -----------------------------
                        // نقشه نشان و جزئیات
                        // -----------------------------
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.60f)
                        ) {
                            Text(
                                text = stringResource(R.string.visitor_locations_on_map),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            // پاس دادن لیست به نقشه نشان
                            NeshanTrackingMap(
                                trackingList = trackingList,
                                selectedVisitorId = selectedVisitorId,
                                onVisitorSelected = { visitorId ->
                                    selectedVisitorId = visitorId
                                },
                                neshanMapKey = neshanMapKey,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )

                            selectedVisitor?.let { item ->
                                val isOnline = isVisitorOnline(item.trackingTimeMinute)

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.visitorName.ifBlank { "ویزیتور" },
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleMedium
                                            )

                                            Spacer(modifier = Modifier.height(5.dp))

                                            Text(
                                                text = "ساعت آخرین ثبت: ${item.trackingTime}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )

                                            Spacer(modifier = Modifier.height(5.dp))

                                            Text(
                                                text = if (isOnline) "آنلاین" else "آفلاین",
                                                color = if (isOnline) Green else Color.Gray,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        FilledTonalButton(
                                            onClick = {
                                                onVisitorClick(
                                                    item.visitorId,
                                                    item.visitorName,
                                                    selectedDate
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(
                                                horizontal = 12.dp,
                                                vertical = 10.dp
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Directions,
                                                contentDescription = "مسیریابی",
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(stringResource(R.string.label_navigation))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun isVisitorOnline(trackingTimeMinute: Int): Boolean {
    val calendar = java.util.Calendar.getInstance()
    val currentMinuteOfDay =
        calendar.get(java.util.Calendar.HOUR_OF_DAY) * 60 + calendar.get(java.util.Calendar.MINUTE)
    val diff = currentMinuteOfDay - trackingTimeMinute
    return diff in 0..ONLINE_THRESHOLD_MINUTES
}

@Composable
private fun TrackingDateSelector(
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
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPreviousDay,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
                ) {
                    Text(stringResource(R.string.label_previous_day))
                }

                Button(
                    onClick = onSelectDate,
                    modifier = Modifier.weight(1.5f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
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
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
                ) {
                    Text(stringResource(R.string.label_next_day))
                }
            }
        }
    }
}
