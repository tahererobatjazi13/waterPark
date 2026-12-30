package ir.kitgroup.partnerManagement.feature.organization.ui.list

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.entity.AttachmentFileEntity
import ir.kitgroup.partnerManagement.core.database.model.OrganizationWithDetail
import ir.kitgroup.partnerManagement.core.ui.SessionViewModel
import ir.kitgroup.partnerManagement.core.ui.components.*
import ir.kitgroup.partnerManagement.core.ui.theme.LocalPartnerManagementColors
import ir.kitgroup.partnerManagement.core.ui.util.OrganizationStatus
import ir.kitgroup.partnerManagement.core.ui.util.SyncStatus
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.core.ui.util.UserRole
import ir.kitgroup.partnerManagement.core.ui.util.formatJalaliDate
import ir.kitgroup.partnerManagement.feature.dashboard.ui.DashboardViewModel
import java.io.File
import ir.kitgroup.partnerManagement.core.database.entity.VisitorEntity
import ir.kitgroup.partnerManagement.core.ui.util.VisitDateFilter

@Composable
fun OrganizationsListScreen(
    onOrganizationClick: (String) -> Unit,
    onAddOrganizationClick: () -> Unit,
    onLocationClick: ((latitude: Double, longitude: Double) -> Unit)? = null,
    onBatchAddMeetingClick: (List<String>) -> Unit,
    organizationsListViewModel: OrganizationsListViewModel = hiltViewModel(),
    dashboardViewModel: DashboardViewModel = hiltViewModel(),
    sessionViewModel: SessionViewModel = hiltViewModel()
) {

    val roleCode by sessionViewModel.roleCode.collectAsState()
    val currentRole = remember(roleCode) { UserRole.fromCode(roleCode.toString()) }
    val isSupervisor = currentRole == UserRole.SUPERVISOR

    val visitors by organizationsListViewModel.visitors.collectAsStateWithLifecycle()
    val selectedVisitorId = organizationsListViewModel.selectedVisitorId

    val appColors = LocalPartnerManagementColors.current
    val organizations by organizationsListViewModel.organizations.collectAsStateWithLifecycle()
    val statusOptions = remember { OrganizationStatus.entries }

    val context = LocalContext.current
    val snackBarHostState = remember { SnackbarHostState() }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf<OrganizationStatus?>(null) }
    var isWarningOnly by rememberSaveable { mutableStateOf(false) }
    val baseUrl by organizationsListViewModel.baseUrlFlow.collectAsStateWithLifecycle()

    val selectedRegionName = organizationsListViewModel.selectedRegionName
    val availableRegions by organizationsListViewModel.availableRegions.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    var selectedVisitDateFilter by rememberSaveable { mutableStateOf<VisitDateFilter?>(null) }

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

    LaunchedEffect(organizationsListViewModel.uiEvent) {
        organizationsListViewModel.uiEvent.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackBarHostState.showSnackbar(
                    event.message.asString(context)
                )

                is UiEvent.ShowError -> snackBarHostState.showSnackbar(event.error.asString(context))
            }
        }
    }


    val filteredOrganizations =
        remember(
            organizations,
            searchQuery,
            selectedStatus,
            isWarningOnly,
            selectedRegionName,
            selectedVisitorId,
            selectedVisitDateFilter,
            isSupervisor
        ) {
            organizations?.filter { item ->
                val query = searchQuery.trim()
                val matchesSearch = query.isBlank() ||
                        item.organization.name.orEmpty().contains(query, ignoreCase = true) ||
                        item.organization.code.orEmpty().contains(query, ignoreCase = true) ||
                        item.organization.orgCode.orEmpty().contains(query, ignoreCase = true) ||
                        item.organization.address.orEmpty().contains(query, ignoreCase = true) ||
                        item.organization.phone.orEmpty().contains(query) ||
                        item.cityName.contains(query, ignoreCase = true) ||
                        item.regionName.contains(query, ignoreCase = true)

                val matchesStatus =
                    selectedStatus == null || item.organization.status == selectedStatus!!.id
                val matchesWarning = !isWarningOnly || (item.organization.countWarning ?: 0) > 0
                val matchesRegion =
                    selectedRegionName == null || item.regionName == selectedRegionName

                val matchesVisitor = !isSupervisor || selectedVisitorId == null || run {
                    val targetVisitorId = selectedVisitorId.trim()
                    val orgActiveVisitorId = item.organization.activeVisitorId?.trim()
                    val orgVisitorId = item.organization.visitorId?.trim()

                    (orgActiveVisitorId?.equals(targetVisitorId, ignoreCase = true) == true) ||
                            (orgVisitorId?.equals(targetVisitorId, ignoreCase = true) == true)
                }
                val matchesVisitDate = when (val filter = selectedVisitDateFilter) {
                    null -> true
                    VisitDateFilter.NOT_VISITED -> {
                        item.organization.lastVisitDate.isNullOrBlank()
                    }

                    else -> {
                        val visitDateStr = item.organization.lastVisitDate
                        if (visitDateStr.isNullOrBlank()) {
                            false
                        } else {
                            try {
                                val format = java.text.SimpleDateFormat(
                                    "yyyy-MM-dd'T'HH:mm:ss",
                                    java.util.Locale.US
                                )
                                val date = format.parse(visitDateStr)
                                if (date != null) {
                                    val calNow = java.util.Calendar.getInstance().apply {
                                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                                        set(java.util.Calendar.MINUTE, 0)
                                        set(java.util.Calendar.SECOND, 0)
                                        set(java.util.Calendar.MILLISECOND, 0)
                                    }

                                    val calVisit = java.util.Calendar.getInstance().apply {
                                        time = date
                                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                                        set(java.util.Calendar.MINUTE, 0)
                                        set(java.util.Calendar.SECOND, 0)
                                        set(java.util.Calendar.MILLISECOND, 0)
                                    }

                                    val diffDays =
                                        ((calVisit.timeInMillis - calNow.timeInMillis) / (24 * 60 * 60 * 1000)).toInt()

                                    when (filter) {
                                        VisitDateFilter.NOT_VISITED -> false

                                        VisitDateFilter.TODAY -> diffDays == 0

                                        VisitDateFilter.YESTERDAY -> diffDays == -1

                                        VisitDateFilter.TOMORROW -> diffDays == 1

                                        VisitDateFilter.LAST_WEEK -> diffDays in -7..-1

                                        VisitDateFilter.LAST_TWO_WEEKS -> diffDays in -14..-1

                                        VisitDateFilter.LAST_MONTH -> diffDays in -30..-1

                                        VisitDateFilter.NEXT_WEEK -> diffDays in 1..7

                                        VisitDateFilter.NEXT_TWO_WEEKS -> diffDays in 1..14

                                        VisitDateFilter.NEXT_MONTH -> diffDays in 1..30

                                        else -> false
                                    }
                                } else false
                            } catch (e: Exception) {
                                false
                            }
                        }
                    }
                }

                matchesSearch && matchesStatus && matchesWarning && matchesRegion && matchesVisitor && matchesVisitDate
            }
        }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackBarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    organizationsListViewModel.checkCanNavigateToAddOrganization {
                        onAddOrganizationClick()
                    }
                },
                containerColor = appColors.success,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(50.dp)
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
                        text = stringResource(R.string.label_add_new_organization),
                        style = typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        floatingActionButtonPosition = FabPosition.Center
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            ) {
                // ۱. باکس جستجو
                FilterSection(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    hint = stringResource(R.string.hint_search_organization)
                )

                Spacer(modifier = Modifier.height(8.dp))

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

                        // چیپ بازاریاب ویژه سرپرست
                        if (isSupervisor && visitors.isNotEmpty()) {
                            item {
                                OrganizationsVisitorFilterChip(
                                    visitors = visitors,
                                    selectedVisitorId = selectedVisitorId,
                                    onVisitorSelected = { visitorId ->
                                        organizationsListViewModel.onVisitorSelected(visitorId)
                                    },
                                    onClearVisitor = {
                                        organizationsListViewModel.onVisitorSelected(null)
                                    }
                                )
                            }
                        }

                        // چیپ فیلتر تاریخ آخرین بازدید
                        item {
                            OrganizationsVisitDateFilterChip(
                                selectedFilter = selectedVisitDateFilter,
                                onSelectFilter = { selectedVisitDateFilter = it }
                            )
                        }

                        // چیپ منطقه در کنار چیپ بازاریاب
                        if (availableRegions.isNotEmpty()) {
                            item {
                                OrganizationsRegionFilterChip(
                                    availableRegions = availableRegions,
                                    selectedRegionName = selectedRegionName,
                                    onSelectRegion = { organizationsListViewModel.onSelectRegion(it) }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))


                // چیپ‌های فیلتر سریع (اخطار و وضعیت‌ها)
                OrganizationsQuickFilterChips(
                    selectedStatus = selectedStatus,
                    statusOptions = statusOptions,
                    isWarningOnly = isWarningOnly,
                    onSelectStatus = { selectedStatus = if (selectedStatus == it) null else it },
                    onToggleWarningOnly = { isWarningOnly = !isWarningOnly }
                )

// نمایش تعداد نتایج و دکمه پاک کردن فیلترها و ثبت بازدید گروهی
                if (filteredOrganizations != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${filteredOrganizations.size} سازمان یافت شد",
                                style = typography.labelMedium,
                                color = appColors.textSecondary
                            )

                            if (
                                selectedStatus != null ||
                                isWarningOnly ||
                                selectedRegionName != null ||
                                selectedVisitorId != null ||
                                selectedVisitDateFilter != null ||
                                searchQuery.isNotBlank()
                            ) {
                                Text(
                                    text = "حذف همه فیلترها",
                                    style = typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        selectedStatus = null
                                        isWarningOnly = false
                                        organizationsListViewModel.onSelectRegion(null)
                                        organizationsListViewModel.onVisitorSelected(null)
                                        selectedVisitDateFilter = null
                                        searchQuery = ""
                                    }
                                )
                            }
                        }

                        // دکمه ثبت بازدید گروهی (فقط برای سرپرست وقتی سازمان‌ها فیلتر شده‌اند)
                        if (isSupervisor && filteredOrganizations.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    val orgIds = filteredOrganizations.map { it.organization.organizationId }
                                    onBatchAddMeetingClick(orgIds) // <--- ارسال لیست شناسه‌ها
                                },
                                modifier = Modifier.fillMaxWidth().height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ثبت بازدید گروهی برای این ${filteredOrganizations.size} سازمان",
                                    style = typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // لیست سازمان‌ها
                when {
                    organizations == null -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(36.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    filteredOrganizations?.isEmpty() == true -> {
                        EmptyState(
                            textRes = R.string.msg_no_item_found,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 84.dp)
                        ) {
                            itemsIndexed(
                                items = filteredOrganizations!!,
                                key = { _, item -> item.organization.organizationId }
                            ) { _, organization ->
                                val orgThumbnail =
                                    organization.attachments.firstOrNull { it.isHeader }
                                        ?: organization.attachments.firstOrNull()

                                OrganizationCard(
                                    baseUrl = baseUrl,
                                    item = organization,
                                    thumbnail = orgThumbnail,
                                    onClick = { onOrganizationClick(organization.organization.organizationId) },
                                    onPhoneClick = { phone ->
                                        val intent =
                                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                        context.startActivity(intent)
                                    },
                                    onNavigateMap = { lat, lng ->
                                        if (onLocationClick != null) {
                                            onLocationClick(lat, lng)
                                        } else {
                                            val gmmIntentUri =
                                                Uri.parse("geo:$lat,$lng?q=$lat,$lng")
                                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                                            context.startActivity(mapIntent)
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
}

/**
 * باکس فیلتر بازاریاب (ویژه سرپرست) با استفاده از FilterChipSurface
 */
@Composable
private fun OrganizationsVisitorFilterRow(
    visitors: List<VisitorEntity>,
    selectedVisitorId: String?,
    onVisitorSelected: (String) -> Unit,
    onClearVisitor: () -> Unit
) {
    var visitorExpanded by remember { mutableStateOf(false) }

    val selectedVisitor = visitors.firstOrNull { it.visitorId == selectedVisitorId }
    val visitorText =
        selectedVisitor?.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.label_visitor)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Box {
                    FilterChipSurface(
                        text = visitorText,
                        isActive = selectedVisitorId != null,
                        icon = Icons.Default.Person,
                        onClick = { visitorExpanded = true },
                        onClear = {
                            onClearVisitor()
                            visitorExpanded = false
                        }
                    )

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
    }
}

/**
 * چیپ‌های فیلتر سریع (اخطار و وضعیت‌ها) در یک ردیف
 */
@Composable
private fun OrganizationsQuickFilterChips(
    selectedStatus: OrganizationStatus?,
    statusOptions: List<OrganizationStatus>,
    isWarningOnly: Boolean,
    onSelectStatus: (OrganizationStatus) -> Unit,
    onToggleWarningOnly: () -> Unit
) {
    val appColors = LocalPartnerManagementColors.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ۱. چیپ اخطاردارها
            item {
                FilterChip(
                    selected = isWarningOnly,
                    onClick = onToggleWarningOnly,
                    label = {
                        Text(
                            text = stringResource(R.string.label_has_warnings),
                            style = typography.labelLarge
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isWarningOnly) appColors.warning else appColors.textSecondary
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = appColors.warning.copy(alpha = 0.15f),
                        selectedLabelColor = appColors.warning
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = if (isWarningOnly) appColors.warning else appColors.border,
                        selectedBorderColor = appColors.warning,
                        enabled = true,
                        selected = isWarningOnly
                    ),
                    shape = RoundedCornerShape(10.dp)
                )
            }

            // ۲. چیپ‌های وضعیت‌ها
            items(statusOptions) { status ->
                val isSelected = selectedStatus == status
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectStatus(status) },
                    label = {
                        Text(
                            text = stringResource(status.titleRes),
                            style = typography.labelLarge
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = if (isSelected) MaterialTheme.colorScheme.primary else appColors.border,
                        selectedBorderColor = MaterialTheme.colorScheme.primary,
                        enabled = true,
                        selected = isSelected
                    )
                )
            }
        }
    }
}
/*

*/
/**
 * ردیف مجزا برای فیلتر مناطق (Regions)
 *//*

@Composable
private fun OrganizationsRegionFilterRow(
    availableRegions: List<String>,
    selectedRegionName: String?,
    onSelectRegion: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val appColors = LocalPartnerManagementColors.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LazyRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                val isSelected = selectedRegionName == null
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectRegion(null) },
                    label = {
                        Text(
                            text = "همه مناطق",
                            style = typography.labelLarge
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.tertiary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = if (isSelected) MaterialTheme.colorScheme.tertiary else appColors.border,
                        selectedBorderColor = MaterialTheme.colorScheme.tertiary,
                        enabled = true,
                        selected = isSelected
                    )
                )
            }

            items(availableRegions) { regionName ->
                val isSelected = selectedRegionName == regionName
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectRegion(if (isSelected) null else regionName) },
                    label = {
                        Text(
                            text = regionName,
                            style = typography.labelLarge
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.tertiary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = if (isSelected) MaterialTheme.colorScheme.tertiary else appColors.border,
                        selectedBorderColor = MaterialTheme.colorScheme.tertiary,
                        enabled = true,
                        selected = isSelected
                    )
                )
            }
        }
    }
}

*/

/**
 * چیپ فیلتر منطقه با منوی کشویی (مشابه فیلتر بازاریاب)
 */
@Composable
private fun OrganizationsRegionFilterChip(
    availableRegions: List<String>,
    selectedRegionName: String?,
    onSelectRegion: (String?) -> Unit
) {
    var regionExpanded by remember { mutableStateOf(false) }
    val regionText = selectedRegionName ?: "منطقه"

    Box {
        FilterChipSurface(
            text = regionText,
            isActive = selectedRegionName != null,
            icon = Icons.Default.LocationOn,
            onClick = { regionExpanded = true },
            onClear = {
                onSelectRegion(null)
                regionExpanded = false
            }
        )

        DropdownMenu(
            expanded = regionExpanded,
            onDismissRequest = { regionExpanded = false }
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "همه مناطق",
                        style = typography.labelMedium
                    )
                },
                onClick = {
                    onSelectRegion(null)
                    regionExpanded = false
                }
            )
            availableRegions.forEach { region ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = region,
                            style = typography.labelMedium
                        )
                    },
                    onClick = {
                        onSelectRegion(region)
                        regionExpanded = false
                    }
                )
            }
        }
    }
}


/**
 * کارت مدرن سازمان با پشتیبانی از اقدامات سریع (تماس، نقشه) و چیدمان روان
 */
@Composable
fun OrganizationCard(
    baseUrl: String,
    item: OrganizationWithDetail,
    thumbnail: AttachmentFileEntity? = null,
    onClick: () -> Unit,
    onPhoneClick: (String) -> Unit,
    onNavigateMap: (Double, Double) -> Unit
) {
    val appColors = LocalPartnerManagementColors.current
    val colors = MaterialTheme.colorScheme
    val isPendingSync = item.organization.syncStatus != SyncStatus.SYNCED

    val warningCount = item.organization.countWarning ?: 0
    val orgGrade = item.organization.grade ?: 0
    val orgName = item.organization.name.orEmpty()
    val code = item.organization.code.orEmpty()
    val orgCode = item.organization.orgCode.orEmpty()
    val phone = item.organization.phone?.trim()

    val lat = item.organization.latitude
    val lng = item.organization.longitude
    val hasValidLocation = (lat != null && lng != null && lat != 0.0 && lng != 0.0)

    val serverImageUrl: String? = when {
        thumbnail == null -> null
        thumbnail.attachmentFileId.isNotBlank() -> {
            "${baseUrl.trimEnd('/')}/api/OrgAttachmentFiles/download/${thumbnail.attachmentFileId}"
        }

        !thumbnail.fileUrl.isNullOrBlank() -> {
            val path = thumbnail.fileUrl.removePrefix("/")
            "${baseUrl.trimEnd('/')}/$path"
        }

        else -> null
    }

    val imageModel: Any = when {
        !thumbnail?.localPath.isNullOrBlank() && File(thumbnail!!.localPath!!).exists() -> {
            File(thumbnail.localPath!!)
        }

        !serverImageUrl.isNullOrBlank() -> serverImageUrl
        else -> R.drawable.ic_logo_placeholder
    }

    val locationText = when {
        !item.organization.address.isNullOrBlank() -> item.organization.address
        item.cityName.isNotBlank() || item.regionName.isNotBlank() -> {
            listOf(item.cityName, item.regionName).filter { it.isNotBlank() }.joinToString("، ")
        }

        else -> "-"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(
            width = if (isPendingSync) 1.dp else 0.7.dp,
            color = if (isPendingSync) appColors.warning.copy(alpha = 0.7f) else appColors.border
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageModel)
                        .crossfade(true)
                        .placeholder(R.drawable.ic_logo_placeholder)
                        .error(R.drawable.ic_logo_placeholder)
                        .build(),
                    contentDescription = orgName,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildString {
                                if (orgCode.isNotBlank()) {
                                    append("$orgCode - ")
                                }
                                append(orgName)
                            },
                            style = typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        StatusBadge(status = OrganizationStatus.fromId(item.organization.status))
                    }

                    if (code.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.label_system_code, code),
                            style = typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Rating(orgGrade)

                        if (warningCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = appColors.warning.copy(alpha = 0.15f),
                                border = BorderStroke(width = 0.5.dp, color = appColors.warning)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = appColors.warning,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "$warningCount تذکر",
                                        style = typography.labelSmall,
                                        color = appColors.warning,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            HorizontalDivider(color = appColors.border.copy(alpha = 0.5f), thickness = 0.6.dp)

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = appColors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = locationText,
                    style = typography.bodySmall,
                    color = appColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val lastVisitDate = formatJalaliDate(item.organization.lastVisitDate)

                if (!lastVisitDate.isNullOrBlank()) {
                    Text(
                        text = "تاریخ آخرین بازدید: $lastVisitDate",
                        style = typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!phone.isNullOrBlank()) {
                        IconButton(
                            onClick = { onPhoneClick(phone) },
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "تماس سریع",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (hasValidLocation) {
                        IconButton(
                            onClick = { onNavigateMap(lat!!, lng!!) },
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    color = appColors.success.copy(alpha = 0.15f),
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Directions,
                                contentDescription = "مسیریابی",
                                tint = appColors.success,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (isPendingSync) {
                Spacer(modifier = Modifier.height(8.dp))
                OfflinePendingFooterBanner()
            }
        }
    }
}

/**
 * چیپ فیلتر تاریخ آخرین بازدید با منوی کشویی
 */
@Composable
private fun OrganizationsVisitDateFilterChip(
    selectedFilter: VisitDateFilter?,
    onSelectFilter: (VisitDateFilter?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val filterText = selectedFilter?.title ?: "تاریخ آخرین بازدید"

    Box {
        FilterChipSurface(
            text = filterText,
            isActive = selectedFilter != null,
            icon = Icons.Default.DateRange,
            onClick = { expanded = true },
            onClear = {
                onSelectFilter(null)
                expanded = false
            }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("همه تاریخ‌ها", style = typography.labelMedium) },
                onClick = {
                    onSelectFilter(null)
                    expanded = false
                }
            )
            VisitDateFilter.entries.forEach { filter ->
                DropdownMenuItem(
                    text = { Text(filter.title, style = typography.labelMedium) },
                    onClick = {
                        onSelectFilter(filter)
                        expanded = false
                    }
                )
            }
        }
    }
}

/**
 * چیپ فیلتر بازاریاب (ویژه سرپرست) با منوی کشویی
 */
@Composable
private fun OrganizationsVisitorFilterChip(
    visitors: List<VisitorEntity>,
    selectedVisitorId: String?,
    onVisitorSelected: (String) -> Unit,
    onClearVisitor: () -> Unit
) {
    var visitorExpanded by remember { mutableStateOf(false) }

    val selectedVisitor = visitors.firstOrNull { it.visitorId == selectedVisitorId }
    val visitorText =
        selectedVisitor?.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.label_visitor)

    Box {
        FilterChipSurface(
            text = visitorText,
            isActive = selectedVisitorId != null,
            icon = Icons.Default.Person,
            onClick = { visitorExpanded = true },
            onClear = {
                onClearVisitor()
                visitorExpanded = false
            }
        )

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
