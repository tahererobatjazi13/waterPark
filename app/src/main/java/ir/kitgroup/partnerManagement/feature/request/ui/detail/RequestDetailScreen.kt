package ir.kitgroup.partnerManagement.feature.request.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.ui.components.*
import ir.kitgroup.partnerManagement.core.ui.theme.LocalPartnerManagementColors
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Edit
import ir.kitgroup.partnerManagement.core.database.model.RequestWithDetail
import ir.kitgroup.partnerManagement.core.ui.SessionViewModel
import ir.kitgroup.partnerManagement.core.ui.util.RequestStatus
import ir.kitgroup.partnerManagement.core.ui.util.SecondaryButtonVariant
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.core.ui.util.UserRole
import ir.kitgroup.partnerManagement.core.ui.util.formatJalaliDateTime

@Composable
fun RequestDetailScreen(
    visitorRequestId: String,
    onEditClick: (String) -> Unit,
    onStatusChangeSuccess: () -> Unit,
    viewModel: RequestDetailViewModel = hiltViewModel(),
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    val appColors = LocalPartnerManagementColors.current
    val context = LocalContext.current

    val request by viewModel.request.collectAsStateWithLifecycle()

    val roleCode by sessionViewModel.roleCode.collectAsStateWithLifecycle()

    val isSupervisor = remember(roleCode) {
        roleCode?.let { UserRole.fromCode(it.toString()) == UserRole.SUPERVISOR } ?: false
    }
    var showStatusChangeDialog by rememberSaveable { mutableStateOf(false) }
    val uiStateChange by viewModel.uiStateChange.collectAsStateWithLifecycle()
    val snackBarHostState = remember { SnackbarHostState() }

    LaunchedEffect(visitorRequestId) {
        if (visitorRequestId.isNotBlank()) {
            viewModel.observeRequestById(visitorRequestId)
        }
    }

    LaunchedEffect(viewModel.uiEvent) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackBarHostState.showSnackbar(
                    event.message.asString(
                        context
                    )
                )

                is UiEvent.ShowError -> snackBarHostState.showSnackbar(event.error.asString(context))
            }
        }
    }

    val currentRequest = request
    // استخراج وضعیت جاری درخواست
    val currentStatus = remember(currentRequest?.visitorRequest?.statusReason) {
        currentRequest?.visitorRequest?.statusReason?.let { RequestStatus.fromId(it) }
    }

    // بررسی وضعیت‌های مجاز برای ویزیتور: ثبت اولیه یا در حال بررسی
    // نام مقادیر enum را مطابق با تعاریف پروژه خود (مثلاً INITIAL_SUBMIT و UNDER_REVIEW یا PENDING) قرار دهید:
    val isEditableStatus = remember(currentStatus) {
        currentStatus == RequestStatus.INITIAL_REGISTRATION || currentStatus == RequestStatus.REVIRE
    }

    val canEdit = isSupervisor || isEditableStatus

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackBarHostState) },
        bottomBar = {
            if (currentRequest != null) {

                val showBottomBar = isSupervisor || canEdit

                if (showBottomBar) {
                    DualActionButtonBottomBar(
                        primaryText = stringResource(R.string.label_visitor_request_update),
                        primaryIcon = Icons.Outlined.Edit,
                        onPrimaryClick = {
                            onEditClick(
                                currentRequest.visitorRequest.visitorRequestId
                            )
                        },
                        showPrimary = canEdit,
                        secondaryText = stringResource(R.string.label_change_status),
                        secondaryIcon = Icons.Outlined.Cancel,
                        onSecondaryClick = {
                            if (!uiStateChange.isChangeStatus) {
                                showStatusChangeDialog = true
                            }
                        },
                        showSecondary = isSupervisor,

                        isSecondaryLoading = uiStateChange.isChangeStatus,
                        secondaryVariant = SecondaryButtonVariant.FILLED,
                        buttonHeight = 44.dp
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = innerPadding.calculateTopPadding(),
                    bottom = innerPadding.calculateBottomPadding()
                ),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = appColors.screenBackground
        ) {
            if (currentRequest == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    BouncingDotsIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {

                    Spacer(Modifier.height(12.dp))

                    VisitorInfoCard(
                        item = currentRequest
                    )

                    Spacer(Modifier.height(12.dp))

                    currentRequest.visitorRequest.document
                        ?.takeIf { it.isNotBlank() }
                        ?.let { desc ->

                            Spacer(Modifier.height(16.dp))

                            SectionTitle(stringResource(R.string.label_description))

                            Spacer(Modifier.height(8.dp))

                            CustomDescriptionCard(
                                description = desc
                            )
                        }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
    if (showStatusChangeDialog && currentRequest != null) {

        val initialStatus = RequestStatus.fromId(
            currentRequest.visitorRequest.statusReason
        )

        ChangeRequestStatusDialog(
            initialStatus = initialStatus,
            entries = RequestStatus.entries,
            rejectedStatus = RequestStatus.REJECTED,
            initialRejectionReason = currentRequest.visitorRequest.rejectionReason.orEmpty(),
            isSubmitting = uiStateChange.isChangeStatus,
            onDismiss = {
                if (!uiStateChange.isChangeStatus) {
                    showStatusChangeDialog = false
                }
            },

            onConfirm = { newStatus, rejectionReason ->
                viewModel.changeStatusRequest(
                    visitorRequestId = currentRequest.visitorRequest.visitorRequestId,
                    newStatusId = newStatus.id,
                    rejectionReason = rejectionReason,
                    onErrorCallback = {
                        showStatusChangeDialog = false
                    },
                    onSuccessCallback = {
                        showStatusChangeDialog = false
                        onStatusChangeSuccess()
                    }
                )
            }
        )
    }
}


@Composable
private fun VisitorInfoCard(
    item: RequestWithDetail,
) {
    val appColors = LocalPartnerManagementColors.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = appColors.cardBackground),
        border = BorderStroke(width = 0.7.dp, color = appColors.border)
    ) {
        Column {

            InfoRow(
                label = stringResource(R.string.label_request_number),
                value = item.visitorRequest.name,
                icon = Icons.Default.Numbers
            )

            HorizontalDivider(color = appColors.border.copy(alpha = 0.5f))

            InfoRow(
                label = stringResource(R.string.label_visit_request),
                value = item.subjectTypeName,
                icon = Icons.Default.Description
            )

            HorizontalDivider(color = appColors.border.copy(alpha = 0.5f))

            item.organizationName
                ?.takeIf { it.isNotBlank() }
                ?.let { organizationName ->

                    InfoRow(
                        label = stringResource(R.string.label_organization_name),
                        value = organizationName,
                        icon = Icons.Default.Business
                    )

                    HorizontalDivider(
                        color = appColors.border.copy(alpha = 0.5f)
                    )
                }
            InfoRow(
                label = stringResource(R.string.label_request_name),
                value = item.visitorName,
                icon = Icons.Default.Badge
            )
            HorizontalDivider(color = appColors.border.copy(alpha = 0.5f))

            if (!item.visitorRequest.approvedByName.isNullOrBlank()) {
                InfoRow(
                    label = stringResource(R.string.label_approved_by),
                    value = item.visitorRequest.approvedByName,
                    icon = Icons.Default.Person
                )
            }

            HorizontalDivider(color = appColors.border.copy(alpha = 0.5f))

            InfoRow(
                label = stringResource(R.string.label_request_date),
                value = formatJalaliDateTime(item.visitorRequest.requestDate),
                icon = Icons.Default.Event
            )

            HorizontalDivider(color = appColors.border.copy(alpha = 0.5f))

            InfoRow(
                label = stringResource(R.string.label_status),
                value = null,
                icon = Icons.Default.EventAvailable,
                status = item.visitorRequest.statusReason
            )

            item.visitorRequest.rejectionReason?.takeIf { it.isNotBlank() }?.let { reason ->
                HorizontalDivider(color = appColors.border.copy(alpha = 0.5f))
                InfoRow(
                    label = stringResource(R.string.label_rejection_reason),
                    value = reason,
                    icon = Icons.Default.Feedback
                )
            }

            item.visitorRequest.approvalDate?.takeIf { it.isNotBlank() }?.let { dateStr ->
                HorizontalDivider(color = appColors.border.copy(alpha = 0.5f))
                InfoRow(
                    label = stringResource(R.string.label_request_approval_date),
                    value = formatJalaliDateTime(dateStr),
                    icon = Icons.Default.EventAvailable
                )
            }
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String? = null,
    icon: ImageVector,
    status: Int? = null
) {
    val appColors = LocalPartnerManagementColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "$label :",
                style = typography.labelMedium,
                color = appColors.textSecondary
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        if (status != null) {
            StatusBadge(status = RequestStatus.fromId(status))
        } else {
            Text(
                text = value ?: "-",
                style = typography.labelMedium,
                color = appColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start
            )
        }
    }
}


