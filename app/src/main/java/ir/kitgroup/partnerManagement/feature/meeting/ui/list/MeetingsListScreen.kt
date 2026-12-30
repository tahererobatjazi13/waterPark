package ir.kitgroup.partnerManagement.feature.meeting.ui.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.entity.VisitSubjectEntity
import ir.kitgroup.partnerManagement.core.database.entity.VisitorEntity
import ir.kitgroup.partnerManagement.core.database.model.MeetingWithDetail
import ir.kitgroup.partnerManagement.core.ui.SessionViewModel
import ir.kitgroup.partnerManagement.core.ui.components.AppScreenPreview
import ir.kitgroup.partnerManagement.core.ui.components.DatePickerDialog
import ir.kitgroup.partnerManagement.core.ui.components.EmptyState
import ir.kitgroup.partnerManagement.core.ui.components.FilterChipSurface
import ir.kitgroup.partnerManagement.core.ui.components.FilterSection
import ir.kitgroup.partnerManagement.core.ui.components.OfflinePendingFooterBanner
import ir.kitgroup.partnerManagement.core.ui.components.StatusBadge
import ir.kitgroup.partnerManagement.core.ui.theme.LocalPartnerManagementColors
import ir.kitgroup.partnerManagement.core.ui.util.MeetingStatus
import ir.kitgroup.partnerManagement.core.ui.util.MeetingType
import ir.kitgroup.partnerManagement.core.ui.util.SyncStatus
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.core.ui.util.UserRole
import ir.kitgroup.partnerManagement.core.ui.util.convertNumbersToEnglish
import ir.kitgroup.partnerManagement.core.ui.util.formatJalaliDate
import ir.kitgroup.partnerManagement.feature.dashboard.ui.DashboardViewModel

@Composable
fun MeetingsListScreen(
    onMeetingClick: (String) -> Unit,
    onAddMeetingClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MeetingsListViewModel = hiltViewModel(),
    sessionViewModel: SessionViewModel = hiltViewModel(),
    dashboardViewModel: DashboardViewModel = hiltViewModel(),
    onNavigateToOptimizedRoute: (List<String>) -> Unit = {}

) {
    val allMeetings by viewModel.meetings.collectAsState()
    val appColors = LocalPartnerManagementColors.current
    val colors = MaterialTheme.colorScheme
    val isOptimizing by viewModel.isOptimizing.collectAsStateWithLifecycle()

    val pickDateLabel = stringResource(R.string.label_pick_date)
    var selectedVisitorId by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    val visitors by viewModel.visitors.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedStartDate by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedStatus by rememberSaveable {
        mutableStateOf<Int?>(MeetingStatus.PLANNED.id)
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val roleCode by sessionViewModel.roleCode.collectAsState()
    val currentRole = remember(roleCode) { UserRole.fromCode(roleCode.toString()) }
    val isSupervisor = currentRole == UserRole.SUPERVISOR

    val context = LocalContext.current
    val snackBarHostState = remember { SnackbarHostState() }

    val lifecycleOwner = LocalLifecycleOwner.current
    val visitSubjects by viewModel.visitSubjects.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                dashboardViewModel.onReceiveDataClick()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(viewModel.uiEvent) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackBarHostState.showSnackbar(event.message.asString(context))
                }

                is UiEvent.ShowError -> {
                    snackBarHostState.showSnackbar(event.error.asString(context))
                }
            }
        }
    }

    val statusOptions = remember { MeetingStatus.entries }

    val filteredItems = remember(
        allMeetings,
        searchQuery,
        selectedStartDate,
        selectedStatus,
        selectedVisitorId,
        viewModel.selectedMeetingType,
        viewModel.selectedSubjectId
    ) {
        allMeetings?.filter { item ->
            val matchesSearch = searchQuery.isBlank() ||
                    item.subjectVisitName.contains(searchQuery, ignoreCase = true) ||
                    item.organizationName.contains(searchQuery, ignoreCase = true) ||
                    item.visitorName.contains(searchQuery, ignoreCase = true)

            val matchesStatus =
                selectedStatus == null || item.meeting.status == selectedStatus

            val matchesDateRange = selectedStartDate == null || run {
                val rawVisitDate = item.meeting.visitDate ?: return@run false
                val itemJalaliDate = formatJalaliDate(rawVisitDate)
                val itemNormalized = convertNumbersToEnglish(itemJalaliDate)
                val startNormalized = convertNumbersToEnglish(selectedStartDate!!)
                itemNormalized == startNormalized
            }

            val matchesVisitor =
                !isSupervisor ||
                        selectedVisitorId == null ||
                        item.meeting.visitorId?.toString() == selectedVisitorId

            // فیلتر جدید: نوع بازدید
            val matchesType =
                viewModel.selectedMeetingType == null ||
                        item.meeting.type == viewModel.selectedMeetingType

            // فیلتر جدید: موضوع بازدید
            val matchesSubject =
                viewModel.selectedSubjectId == null ||
                        item.meeting.subjectVisitId == viewModel.selectedSubjectId

            matchesSearch && matchesStatus && matchesDateRange && matchesVisitor && matchesType && matchesSubject
        }
    }


    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackBarHostState)
        },
        floatingActionButton = {
            if (isSupervisor) {
                ExtendedFloatingActionButton(
                    onClick = {
                        viewModel.checkCanNavigateToAddMeeting {
                            onAddMeetingClick()
                        }
                    },
                    containerColor = appColors.success,
                    contentColor = colors.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(52.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.label_register_visit),
                            style = typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        floatingActionButtonPosition = FabPosition.Center
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
        ) {
            // کادر جستجو
            FilterSection(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                hint = stringResource(R.string.label_search)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // ردیف فیلترهای وضعیت و تاریخ
            MeetingFiltersRow(
                selectedDate = selectedStartDate ?: pickDateLabel,
                selectedStatus = selectedStatus,
                statusOptions = statusOptions,
                onDateClick = { showDatePicker = true },
                onClearDate = { selectedStartDate = null },
                onStatusSelected = { selectedStatus = it },
                onClearStatus = { selectedStatus = null },
                isDateFiltered = selectedStartDate != null,
                isSupervisor = isSupervisor,
                visitors = visitors,
                selectedVisitorId = selectedVisitorId,
                onVisitorSelected = { selectedVisitorId = it },
                onClearVisitor = { selectedVisitorId = null },
                visitSubjects = visitSubjects,
                selectedSubjectId = viewModel.selectedSubjectId,
                onSubjectSelected = viewModel::onSubjectSelected,
                onClearSubject = { viewModel.onSubjectSelected(null) },
                selectedMeetingType = viewModel.selectedMeetingType,
                onMeetingTypeSelected = viewModel::onMeetingTypeSelected,
                onClearMeetingType = { viewModel.onMeetingTypeSelected(null) }

            )

            Spacer(modifier = Modifier.height(6.dp))


            Button(
                shape = RoundedCornerShape(12.dp),
                onClick = { viewModel.onOptimizeDateClicked() },
                enabled = !isOptimizing,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                if (isOptimizing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }

                Text(text = stringResource(R.string.label_sorting_Visit_routes))
            }

            when {
                filteredItems == null -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(36.dp),
                            color = colors.primary
                        )
                    }
                }

                filteredItems.isEmpty() -> {
                    EmptyState(
                        textRes = R.string.msg_no_item_found,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 90.dp)
                    ) {
                        items(
                            items = filteredItems,
                            key = { it.meeting.meetingId }
                        ) { item ->
                            MeetingCard(
                                item = item,
                                isSupervisor = isSupervisor,
                                onClick = { onMeetingClick(item.meeting.meetingId) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismiss = { showDatePicker = false },
            onDateSelected = { date ->
                selectedStartDate = convertNumbersToEnglish(
                    "${date.year}/${date.month.toString().padStart(2, '0')}/${
                        date.day.toString().padStart(2, '0')
                    }"
                )
                showDatePicker = false
            }
        )
    }

// دیالوگ انتخاب تاریخ مخصوص بهینه‌سازی مسیر
    if (viewModel.showOptimizationDatePicker) {
        DatePickerDialog(
            onDismiss = { viewModel.onOptimizationDateDismissed() },
            onDateSelected = { date ->
                viewModel.onOptimizationDateDismissed()
                val formattedDate = "${date.year}/${date.month.toString().padStart(2, '0')}/${
                    date.day.toString().padStart(2, '0')
                }"

                viewModel.optimizeRouteForDate(formattedDate) { sortedIds ->
                    onNavigateToOptimizedRoute(sortedIds)
                }
            }
        )
    }

    if (viewModel.missingLocationNames.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { viewModel.onMissingLocationDismissed() },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.missing_locations_title),
                    style = typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.missing_locations_message),
                        style = typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // کادر اسکرول‌شونده و متمایز برای لیست سازمان‌ها
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 150.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(viewModel.missingLocationNames) { name ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(MaterialTheme.colorScheme.error, CircleShape)
                                )
                                Text(
                                    text = name,
                                    style = typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.onMissingLocationContinue() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(stringResource(R.string.continue_routing))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.onMissingLocationDismissed() }
                ) {
                    Text(
                        text = stringResource(R.string.label_cancellation),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

}

@Composable
private fun MeetingFiltersRow(
    selectedDate: String,
    selectedStatus: Int?,
    statusOptions: List<MeetingStatus>,
    onDateClick: () -> Unit,
    onClearDate: () -> Unit,
    onStatusSelected: (Int) -> Unit,
    onClearStatus: () -> Unit,
    isDateFiltered: Boolean,
    isSupervisor: Boolean,
    visitors: List<VisitorEntity>,
    selectedVisitorId: String?,
    onVisitorSelected: (String) -> Unit,
    onClearVisitor: () -> Unit,
    visitSubjects: List<VisitSubjectEntity>,
    selectedSubjectId: String?,
    onSubjectSelected: (String) -> Unit,
    onClearSubject: () -> Unit,
    selectedMeetingType: Int?,
    onMeetingTypeSelected: (Int) -> Unit,
    onClearMeetingType: () -> Unit
) {
    val appColors = LocalPartnerManagementColors.current
    val colors = MaterialTheme.colorScheme
    var statusExpanded by remember { mutableStateOf(false) }
    var visitorExpanded by remember { mutableStateOf(false) }

    var subjectExpanded by remember { mutableStateOf(false) }
    var typeExpanded by remember { mutableStateOf(false) }

    val meetingTypes = remember { MeetingType.entries }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // لیبل نشان‌دهنده فیلترها
            item {
                Row(
                    modifier = Modifier.height(38.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_filter),
                        contentDescription = null,
                        tint = appColors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.label_filters),
                        color = appColors.textSecondary,
                        style = typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // چیپ دراپ‌داون وضعیت
            item {
                val statusText = selectedStatus?.let { id ->
                    MeetingStatus.fromId(id).let {
                        stringResource(it.titleRes)
                    }
                } ?: stringResource(R.string.label_status)

                val isStatusActive = selectedStatus != null

                val bgColor =
                    if (isStatusActive) {
                        colors.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        appColors.cardBackground
                    }

                val contentColor =
                    if (isStatusActive) colors.primary
                    else appColors.textPrimary

                val borderColor =
                    if (isStatusActive) colors.primary.copy(alpha = 0.5f)
                    else appColors.border

                Box {
                    Surface(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                statusExpanded = !statusExpanded
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = bgColor,
                        border = BorderStroke(0.8.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = 10.dp,
                                vertical = 6.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterAlt,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(15.dp)
                            )

                            Spacer(Modifier.width(6.dp))

                            Text(
                                text = statusText,
                                style = typography.labelSmall,
                                fontWeight = if (isStatusActive) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                                color = contentColor,
                                maxLines = 1
                            )

                            Spacer(Modifier.width(4.dp))

                            Icon(
                                imageVector = if (isStatusActive) {
                                    Icons.Default.Close
                                } else {
                                    Icons.Default.KeyboardArrowDown
                                },
                                contentDescription = null,
                                tint = if (isStatusActive) {
                                    colors.primary
                                } else {
                                    appColors.textSecondary
                                },
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable {
                                        if (isStatusActive) {
                                            onClearStatus()
                                            statusExpanded = false
                                        } else {
                                            statusExpanded = !statusExpanded
                                        }
                                    }
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = statusExpanded,
                        onDismissRequest = {
                            statusExpanded = false
                        },
                        modifier = Modifier,
                    ) {
                        statusOptions.forEach { status ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(status.titleRes),
                                        style = typography.labelMedium,
                                        color = appColors.textPrimary
                                    )
                                },
                                onClick = {
                                    onStatusSelected(status.id)
                                    statusExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            item {
                val selectedSubject =
                    visitSubjects.firstOrNull { it.subjectVisitId == selectedSubjectId }
                val subjectText =
                    selectedSubject?.title ?: "موضوع بازدید"

                Box {
                    FilterChipSurface(
                        text = subjectText,
                        isActive = selectedSubjectId != null,
                        onClick = { subjectExpanded = true },
                        onClear = { onClearSubject() }
                    )

                    DropdownMenu(
                        expanded = subjectExpanded,
                        onDismissRequest = { subjectExpanded = false }
                    ) {
                        visitSubjects.forEach { subject ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = subject.title.orEmpty(),
                                        style = typography.labelMedium
                                    )
                                },
                                onClick = {
                                    onSubjectSelected(subject.subjectVisitId)
                                    subjectExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // چیپ نوع بازدید (MeetingType)
            item {
                val selectedTypeEnum = selectedMeetingType?.let { MeetingType.fromValue(it) }
                val typeText = selectedTypeEnum?.let { stringResource(it.titleRes) } ?: "نوع بازدید"

                Box {
                    FilterChipSurface(
                        text = typeText,
                        isActive = selectedMeetingType != null,
                        onClick = { typeExpanded = true },
                        onClear = { onClearMeetingType() }
                    )

                    DropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        meetingTypes.forEach { type ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(type.titleRes),
                                        style = typography.labelMedium
                                    )
                                },
                                onClick = {
                                    onMeetingTypeSelected(type.value)
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }
            }
            if (isSupervisor) {
                item {
                    val selectedVisitor = visitors.firstOrNull {
                        it.visitorId == selectedVisitorId
                    }

                    val visitorText = selectedVisitor?.name?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.label_visitor)

                    Box {
                        Surface(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { visitorExpanded = true },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedVisitorId != null) {
                                colors.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                appColors.cardBackground
                            },
                            border = BorderStroke(
                                0.8.dp,
                                if (selectedVisitorId != null) {
                                    colors.primary.copy(alpha = 0.5f)
                                } else {
                                    appColors.border
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = if (selectedVisitorId != null) {
                                        colors.primary
                                    } else {
                                        appColors.textSecondary
                                    },
                                    modifier = Modifier.size(15.dp)
                                )

                                Spacer(Modifier.width(6.dp))

                                Text(
                                    text = visitorText,
                                    style = typography.labelSmall,
                                    color = if (selectedVisitorId != null) {
                                        colors.primary
                                    } else {
                                        appColors.textPrimary
                                    },
                                    fontWeight = if (selectedVisitorId != null) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(Modifier.width(4.dp))

                                Icon(
                                    imageVector = if (selectedVisitorId != null) {
                                        Icons.Default.Close
                                    } else {
                                        Icons.Default.KeyboardArrowDown
                                    },
                                    contentDescription = null,
                                    tint = if (selectedVisitorId != null) {
                                        colors.primary
                                    } else {
                                        appColors.textSecondary
                                    },
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            if (selectedVisitorId != null) {
                                                onClearVisitor()
                                            } else {
                                                visitorExpanded = true
                                            }
                                        }
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = visitorExpanded,
                            onDismissRequest = { visitorExpanded = false }
                        ) {
                            visitors.forEach { visitor ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = visitor.name.orEmpty(),
                                            style = typography.labelMedium
                                        )
                                    },
                                    onClick = {
                                        onVisitorSelected(visitor.visitorId)
                                        visitorExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // چیپ انتخاب تاریخ
            item {
                val bgColor =
                    if (isDateFiltered) colors.primaryContainer.copy(alpha = 0.45f) else appColors.cardBackground
                val contentColor = if (isDateFiltered) colors.primary else appColors.textPrimary
                val borderColor =
                    if (isDateFiltered) colors.primary.copy(alpha = 0.5f) else appColors.border

                Surface(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onDateClick() },
                    shape = RoundedCornerShape(10.dp),
                    color = bgColor,
                    border = BorderStroke(0.8.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = selectedDate,
                            style = typography.labelSmall,
                            fontWeight = if (isDateFiltered) FontWeight.Bold else FontWeight.Normal,
                            color = contentColor,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (isDateFiltered) Icons.Default.Close else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = if (isDateFiltered) colors.primary else appColors.textSecondary,
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (isDateFiltered) onClearDate() else onDateClick()
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MeetingCard(
    item: MeetingWithDetail,
    isSupervisor: Boolean,
    onClick: () -> Unit
) {
    val appColors = LocalPartnerManagementColors.current
    val colors = MaterialTheme.colorScheme
    val isPendingSync = item.meeting.syncStatus != SyncStatus.SYNCED
    val meetingType = remember(item.meeting.type) { MeetingType.fromValue(item.meeting.type) }
    val orgCode = item.organization?.orgCode.orEmpty()
    val orgName = item.organization?.name.orEmpty()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardBackground),
        border = BorderStroke(
            width = if (isPendingSync) 1.dp else 0.8.dp,
            color = if (isPendingSync) appColors.warning.copy(alpha = 0.7f) else appColors.border
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // ردیف اول: موضوع بازدید + نشان وضعیت
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.subjectVisitName,
                    style = typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = appColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                StatusBadge(status = MeetingStatus.fromId(item.meeting.status))
            }

            // ردیف دوم: نام سازمان و نوع جلسه (در دو باکس کاربردی)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // نام سازمان
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Business,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = colors.primary
                    )
                    Text(
                        text = buildString {
                            if (orgCode.isNotBlank()) {
                                append("$orgCode - ")
                            }
                            append(orgName)
                        },
                        style = typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = appColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // چیپ نوع جلسه
                MeetingTypeChip(
                    text = stringResource(id = meetingType.titleRes),
                    icon = meetingType.icon
                )
            }
            if (isSupervisor && item.visitorName.isNotBlank()) {
                val hasVisitor = !item.meeting.visitorName.isNullOrBlank() &&
                        item.meeting.visitorId != null

                if (hasVisitor) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = appColors.textSecondary
                        )
                        Text(
                            text = item.visitorName,
                            style = typography.labelMedium,
                            color = appColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.6.dp,
                color = appColors.border.copy(alpha = 0.5f)
            )

            // فوتر کارت: تاریخ و ساعت جلسه در یک ردیف منظم و خوانا
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // تاریخ شمسی
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = appColors.textSecondary
                    )
                    Text(
                        text = formatJalaliDate(item.meeting.visitDate ?: "—"),
                        style = typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                /*   // ساعت جلسه در صورت وجود
                   if (!item.meeting.visitTime.isNullOrBlank()) {
                       Row(
                           verticalAlignment = Alignment.CenterVertically,
                           horizontalArrangement = Arrangement.spacedBy(4.dp)
                       ) {
                           Icon(
                               imageVector = Icons.Default.AccessTime,
                               contentDescription = null,
                               modifier = Modifier.size(14.dp),
                               tint = appColors.textSecondary
                           )
                           Text(
                               text = item.meeting.visitTime,
                               style = typography.labelMedium,
                               color = appColors.textSecondary
                           )
                       }
                   }*/
            }

            // بنر وضعیت سینک آفلاین در صورت نیاز
            if (isPendingSync) {
                Spacer(modifier = Modifier.height(4.dp))
                OfflinePendingFooterBanner()
            }
        }
    }
}

@Composable
fun MeetingTypeChip(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = colors.primaryContainer.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                color = colors.primary,
                style = typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun MeetingsListScreenPreview() {
    AppScreenPreview {
        MeetingsListScreen(
            onMeetingClick = {},
            onAddMeetingClick = {}
        )
    }
}
