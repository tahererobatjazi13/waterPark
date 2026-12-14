package ir.kitgroup.partnerManagement.feature.request.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.model.RequestWithDetail
import ir.kitgroup.partnerManagement.core.ui.SessionViewModel
import ir.kitgroup.partnerManagement.core.ui.components.EmptyState
import ir.kitgroup.partnerManagement.core.ui.components.OfflinePendingFooterBanner
import ir.kitgroup.partnerManagement.core.ui.components.StatusBadge
import ir.kitgroup.partnerManagement.core.ui.theme.LocalPartnerManagementColors
import ir.kitgroup.partnerManagement.core.ui.util.RequestStatus
import ir.kitgroup.partnerManagement.core.ui.util.SyncStatus
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.core.ui.util.UserRole
import ir.kitgroup.partnerManagement.core.ui.util.formatJalaliDate
import ir.kitgroup.partnerManagement.feature.dashboard.ui.DashboardViewModel
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import ir.kitgroup.partnerManagement.core.ui.components.CustomDialog


@Composable
fun RequestListScreen(
    onRequestClick: (String) -> Unit,
    onAddRequestClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RequestListViewModel = hiltViewModel(),
    sessionViewModel: SessionViewModel = hiltViewModel(),
    dashboardViewModel: DashboardViewModel = hiltViewModel()
) {
    val allRequests by viewModel.requests.collectAsState()
    val requestList = allRequests.orEmpty()

    val appColors = LocalPartnerManagementColors.current
    val colors = MaterialTheme.colorScheme

    val roleCode by sessionViewModel.roleCode.collectAsState()
    val currentRole = remember(roleCode) { UserRole.fromCode(roleCode.toString()) }
    val isSupervisor = currentRole == UserRole.SUPERVISOR

    val context = LocalContext.current
    val snackBarHostState = remember { SnackbarHostState() }

    val lifecycleOwner = LocalLifecycleOwner.current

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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackBarHostState)
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    viewModel.checkCanNavigateToAddRequest {
                        onAddRequestClick()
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
                        text = stringResource(R.string.label_visitor_request),
                        style = typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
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

            when {
                allRequests == null -> {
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

                requestList.isEmpty() -> {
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
                        contentPadding = PaddingValues(
                            top = 6.dp,
                            bottom = 90.dp
                        )
                    ) {
                        items(
                            items = requestList,
                            key = { it.visitorRequest.visitorRequestId }
                        ) { item ->

                            VisitorRequestCard(
                                item = item,
                                isSupervisor = isSupervisor,
                                onClick = {
                                    onRequestClick(
                                        item.visitorRequest.visitorRequestId
                                    )
                                },
                                onDeleteClick = {
                                    viewModel.deleteRequest(item.visitorRequest.visitorRequestId)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VisitorRequestCard(
    item: RequestWithDetail,
    isSupervisor: Boolean,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val appColors = LocalPartnerManagementColors.current
    val colors = MaterialTheme.colorScheme

    val isPendingSync =
        item.visitorRequest.syncStatus != SyncStatus.SYNCED

    var showDeleteDialog by remember {
        mutableStateOf(false)
    }

    val requestStatus =
        RequestStatus.fromId(item.visitorRequest.statusReason)

    // فقط در وضعیت ثبت اولیه یا در حال بررسی
    val canDelete = requestStatus in setOf(
        RequestStatus.INITIAL_REGISTRATION,
        RequestStatus.REVIRE
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember {
                    MutableInteractionSource()
                },
                indication = null
            ) {
                onClick()
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = appColors.cardBackground
        ),
        border = BorderStroke(
            width = if (isPendingSync) 1.dp else 0.8.dp,
            color = if (isPendingSync) {
                appColors.warning.copy(alpha = 0.7f)
            } else {
                appColors.border
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // موضوع، وضعیت و دکمه حذف
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.subjectTypeName,
                    style = typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                StatusBadge(status = requestStatus)
                Spacer(modifier = Modifier.width(6.dp))

                if (canDelete) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .clickable(onClick = {
                                showDeleteDialog = true
                            }),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.label_delete),
                            tint = colors.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            //  شماره و تاریخ درخواست
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                item.visitorRequest.name
                    ?.takeIf { it.isNotBlank() }
                    ?.let { requestNumber ->
                        Text(
                            text = stringResource(
                                R.string.label_request_number_item,
                                requestNumber
                            ),
                            style = typography.bodyMedium,
                            color = appColors.textPrimary,
                        )
                    }

                item.visitorRequest.requestDate
                    ?.takeIf { it.isNotBlank() }
                    ?.let { date ->
                        Text(
                            text = formatJalaliDate(date),
                            style = typography.bodyMedium,
                            color = appColors.textSecondary
                        )
                    }
            }

            // نام سازمان
            item.organizationName
                ?.takeIf { it.isNotBlank() }
                ?.let { organizationName ->

                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                            text = item.organizationName,
                            style = typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = appColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

            // نام درخواست کننده برای سرپرست
            if (isSupervisor) {
                item.visitorRequest.visitorName
                    ?.takeIf { it.isNotBlank() }
                    ?.let { visitorName ->
                        Text(
                            text = stringResource(R.string.label_requester, visitorName),
                            style = typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = appColors.textSecondary
                        )
                    }
            }

            // وضعیت همگام سازی
            if (isPendingSync) {
                Spacer(modifier = Modifier.height(4.dp))
                OfflinePendingFooterBanner()
            }
        }
    }

    // دیالوگ تأیید حذف
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        CustomDialog(
            isVisible = showDeleteDialog,
            title = stringResource(R.string.title_delete_request),
            message = stringResource(R.string.msg_confirm_delete_offer_detail),
            confirmText = stringResource(R.string.label_delete),
            dismissText = stringResource(R.string.label_cancel),
            onConfirm = {
                showDeleteDialog = false
                onDeleteClick()
            },
            onDismiss = {
                showDeleteDialog = false
            },
            confirmColor = colors.error,
            dismissColor = appColors.textSecondary
        )
    }
}