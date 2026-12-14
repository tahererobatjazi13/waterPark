package ir.kitgroup.partnerManagement.feature.dashboard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import ir.kitgroup.partnerManagement.core.ui.util.toEnglishDigits
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.Red
import androidx.compose.ui.graphics.Color.Companion.Yellow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.ui.components.CustomButton
import ir.kitgroup.partnerManagement.core.ui.components.CustomHeader
import ir.kitgroup.partnerManagement.core.ui.components.DateRangeChip
import ir.kitgroup.partnerManagement.core.ui.components.JalaliRangeCalendar
import ir.kitgroup.partnerManagement.core.ui.theme.*
import ir.kitgroup.partnerManagement.core.ui.util.isInternetAvailable
import ir.kitgroup.partnerManagement.feature.dashboard.model.SummaryCardData
import saman.zamani.persiandate.PersianDate
import java.util.Locale
import ir.kitgroup.partnerManagement.core.ui.SessionViewModel
import ir.kitgroup.partnerManagement.core.ui.util.UserRole

@Composable
fun DashboardReportFilterScreen(
    navController: NavController,
    viewModel: DashboardViewModel = hiltViewModel(),
    sessionViewModel: SessionViewModel = hiltViewModel()

) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val roleCode by sessionViewModel.roleCode.collectAsStateWithLifecycle()
    val isSupervisor = UserRole.fromCode(roleCode.toString()) == UserRole.SUPERVISOR
    var showDateRangeDialog by remember { mutableStateOf(false) }

    val today = PersianDate()
    val formattedDate = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        today.shYear,
        today.shMonth,
        today.shDay
    )
    val context = LocalContext.current

    var fromDate by remember { mutableStateOf(formattedDate) }
    var toDate by remember { mutableStateOf(formattedDate) }

    LaunchedEffect(Unit) {
        viewModel.ensureReportLoaded(
            isOnline = isInternetAvailable(context),
            fromDate = formattedDate,
            toDate = formattedDate
        )
    }

    val appColors = LocalPartnerManagementColors.current

    Scaffold(
        topBar = {
            CustomHeader(
                title = stringResource(R.string.label_advanced_report_title),
                showBackButton = true,
                onBackClick = { navController.popBackStack() }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_select_date_range),
                        style = typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    DateRangeChip(
                        startDate = fromDate,
                        endDate = toDate,
                        onClick = {
                            showDateRangeDialog = true
                        }
                    )

                    Button(
                        onClick = {
                            viewModel.fetchDashboardReport(
                                isOnline = isInternetAvailable(context),
                                fromDate = fromDate,
                                toDate = toDate
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !uiState.isLoading
                    ) {
                        Text(stringResource(R.string.label_fetch_data))
                    }
                }
            }

            // بخش وضعیت لودینگ / خطا / نمایش باکس‌های آماری
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                !uiState.errorMessage.isNullOrBlank() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = uiState.errorMessage.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = typography.bodyMedium
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        CustomButton(
                            text = stringResource(R.string.label_retry),
                            onClick = {
                                viewModel.retry(
                                    isOnline = isInternetAvailable(context),
                                    fromDate = fromDate,
                                    toDate = toDate
                                )
                            },
                            fillMaxWidth = false,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                }

                uiState.reportData != null -> {
                    val data = uiState.reportData!!

                    val totalActiveOrg = stringResource(R.string.label_total_active_organization)
                    val totalInactiveOrg =
                        stringResource(R.string.label_total_inactive_organization)
                    val totalWarningOrg = stringResource(R.string.label_total_warning_organization)
                    val totalOrangeOrg = stringResource(R.string.label_total_orange_organization)
                    val totalVisits = stringResource(R.string.label_total_meetings)
                    val totalAssignedStands = stringResource(R.string.label_total_assigned_stands)
                    val totalAssignedSerials = stringResource(R.string.label_total_assigned_serials)
                    val totalUsingSerials = stringResource(R.string.label_total_using_serials)
                    val totalCanceledSerials = stringResource(R.string.label_total_canceled_serials)
                    val totalWarningsRegistered =
                        stringResource(R.string.label_total_warnings_registered)

                    val reportItems = remember(
                        data,
                        isSupervisor,
                        totalActiveOrg,
                        totalInactiveOrg,
                        totalWarningOrg,
                        totalOrangeOrg,
                        totalVisits,
                        totalAssignedStands,
                        totalAssignedSerials,
                        totalUsingSerials,
                        totalCanceledSerials,
                        totalWarningsRegistered
                    ) {
                        buildList {

                            add(
                                // ۱. سازمان‌های فعال
                                SummaryCardData(
                                    icon = Icons.Filled.CorporateFare,
                                    iconColor = Green,
                                    value = (data.totalActiveOrg ?: 0).toString(),
                                    title = totalActiveOrg,
                                    accent = Green
                                )
                            )

                            add(
                                // ۲. سازمان‌های غیرفعال
                                SummaryCardData(
                                    icon = Icons.Filled.Block,
                                    iconColor = Red,
                                    value = (data.totalInactiveOrg ?: 0).toString(),
                                    title = totalInactiveOrg,
                                    accent = Red
                                )
                            )
                            add(
                                // ۳. سازمان‌های دارای تذکر
                                SummaryCardData(
                                    icon = Icons.Filled.WarningAmber,
                                    iconColor = WarningDark,
                                    value = (data.totalWarningOrg ?: 0).toString(),
                                    title = totalWarningOrg,
                                    accent = WarningDark
                                )
                            )
                            add(
                                // ۴. سازمان‌ها با ارجاع فوری
                                SummaryCardData(
                                    icon = Icons.Filled.ReportProblem,
                                    iconColor = Orange,
                                    value = (data.totalOrangeOrg ?: 0).toString(),
                                    title = totalOrangeOrg,
                                    accent = Orange
                                )
                            )
                            add(
                                // ۵. جلسات و ویزیت‌ها
                                SummaryCardData(
                                    icon = Icons.Filled.Domain,
                                    iconColor = Blue,
                                    value = (data.totalVisits ?: 0).toString(),
                                    title = totalVisits,
                                    accent = Blue
                                )
                            )
                            add(
                                // ۶. استندهای واگذار شده
                                SummaryCardData(
                                    icon = Icons.Filled.Inventory2,
                                    iconColor = Purple,
                                    value = (data.totalAssignedStands ?: 0).toString(),
                                    title = totalAssignedStands,
                                    accent = Purple
                                )
                            )
                            add(
                                // ۷. سریال‌های اختصاص یافته
                                SummaryCardData(
                                    icon = Icons.Filled.ConfirmationNumber,
                                    iconColor = Green,
                                    value = (data.totalAssignedSerials ?: 0).toString(),
                                    title = totalAssignedSerials,
                                    accent = Green
                                )
                            )
                            if (isSupervisor) {
                                add(
                                    SummaryCardData(
                                        icon = Icons.Filled.CheckCircleOutline,
                                        iconColor = Blue,
                                        value = (data.totalUsingSerials ?: 0).toString(),
                                        title = totalUsingSerials,
                                        accent = Blue
                                    )
                                )

                                add(
                                    SummaryCardData(
                                        icon = Icons.Filled.Cancel,
                                        iconColor = Red,
                                        value = (data.totalCanceledSerials ?: 0).toString(),
                                        title = totalCanceledSerials,
                                        accent = Red
                                    )
                                )
                            }

                            // ۱۰: تذکرهای ثبت‌شده
                            add(
                                SummaryCardData(
                                    icon = Icons.Filled.Warning,
                                    iconColor = WarningDark,
                                    value = (data.totalWarningsRegistered ?: 0).toString(),
                                    title = totalWarningsRegistered,
                                    accent = WarningDark
                                )
                            )
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        itemsIndexed(
                            items = reportItems,
                            key = { index, item -> "${index}_${item.title}" }
                        ) { _, item ->
                            GridSummaryCard(item = item)
                        }
                    }
                }
            }
        }
    }

    if (showDateRangeDialog) {
        AlertDialog(
            onDismissRequest = {
                showDateRangeDialog = false
            },
            confirmButton = {},
            dismissButton = {},
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.label_select_date_range),
                        style = typography.titleMedium,
                        color = appColors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    JalaliRangeCalendar(
                        onRangeSelected = { start, end ->
                            fromDate = "${start.year}/${
                                start.month.toString().padStart(2, '0')
                            }/${start.day.toString().padStart(2, '0')}"

                            toDate = "${end.year}/${
                                end.month.toString().padStart(2, '0')
                            }/${end.day.toString().padStart(2, '0')}"

                            showDateRangeDialog = false
                        }
                    )
                }
            }
        )
    }
}

/**
 * کارت آماری گرید هماهنگ با دیزاین داشبورد
 */
@Composable
private fun GridSummaryCard(
    item: SummaryCardData,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(90.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, item.accent.copy(alpha = 0.22f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            item.accent.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(item.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = item.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = item.value,
                    style = typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = item.title,
                style = typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
