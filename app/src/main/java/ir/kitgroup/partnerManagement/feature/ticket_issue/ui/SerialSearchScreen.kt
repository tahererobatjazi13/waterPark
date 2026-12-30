package ir.kitgroup.partnerManagement.feature.ticket_issue.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.ui.components.StatusBadge
import ir.kitgroup.partnerManagement.core.ui.theme.LocalPartnerManagementColors
import ir.kitgroup.partnerManagement.core.ui.util.TicketStatus
import ir.kitgroup.partnerManagement.core.ui.util.formatPrice
import ir.kitgroup.partnerManagement.core.ui.util.isInternetAvailable

@Composable
fun SerialSearchScreen(
    viewModel: SerialSearchViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val appColors = LocalPartnerManagementColors.current
    val colors = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current

    val result = viewModel.searchResult
    val errorMessage = viewModel.errorMessage
    val emptyDash = stringResource(R.string.serial_search_empty_dash)

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        errorMessage?.let { error ->
            snackbarHostState.showSnackbar(
                message = error,
                duration = SnackbarDuration.Short
            )
            viewModel.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // کارت ورودی جستجو و دکمه بررسی
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = viewModel.searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        label = { Text(stringResource(R.string.hint_serial_search_input_label)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboardController?.hide()
                                val online = isInternetAvailable(context)
                                viewModel.searchSerial(online)
                            }
                        ),
                        trailingIcon = {
                            if (viewModel.searchQuery.isNotEmpty()) {
                                IconButton(onClick = viewModel::clearSearchQuery) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = null,
                                        tint = appColors.textSecondary
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    )

                    Button(
                        onClick = {
                            keyboardController?.hide()
                            val online = isInternetAvailable(context)
                            viewModel.searchSerial(online)
                        },
                        enabled = !viewModel.isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (viewModel.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = colors.primary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.label_serial_search_button_check),
                                style = typography.titleMedium
                            )
                        }
                    }
                }
            }

            // نمایش کارت نتیجه استعلام
            result?.let { info ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, appColors.border)
                ) {
                    val ticketStatus = remember(info.ticketStatus) {
                        TicketStatus.fromId(info.ticketStatus)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // هدر نتیجه با برچسب وضعیت
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.label_serial_search_result_header,
                                    info.serialNumber.orEmpty()
                                ),
                                style = typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )

                            StatusBadge(status = ticketStatus)
                        }

                        HorizontalDivider(color = appColors.border.copy(alpha = 0.5f))

                        DetailRowItem(
                            label = stringResource(R.string.label_ticket_status_item),
                            value = info.ticketStatusName
                                ?: stringResource(R.string.ticket_status_not_issued_ready)
                        )
                        DetailRowItem(
                            label = stringResource(R.string.label_status_usage),
                            value = info.statusUsageName
                                ?: stringResource(R.string.ticket_status_usage_none)
                        )
                        DetailRowItem(
                            label = stringResource(R.string.label_organization_name) + ":",
                            value = info.organizationName
                        )
                        DetailRowItem(
                            label = stringResource(R.string.label_organization_code) + ":",
                            value = info.organizationCode
                        )
                        DetailRowItem(
                            label = stringResource(R.string.label_system_organization_code) + ":",
                            value = info.organizationOrgCode
                        )
                        DetailRowItem(
                            label = stringResource(R.string.label_serial_offer_name),
                            value = info.offerName
                        )

                        val serialRangeText =
                            if (!info.serialFrom.isNullOrBlank() || !info.serialTo.isNullOrBlank()) {
                                stringResource(
                                    R.string.serial_search_serial_range_format,
                                    info.serialFrom ?: emptyDash,
                                    info.serialTo ?: emptyDash
                                )
                            } else {
                                emptyDash
                            }
                        DetailRowItem(
                            label = stringResource(R.string.label_serial_serial_range),
                            value = serialRangeText
                        )

                        val priceText = info.sumPrice?.let { priceDouble ->
                            val formattedNumber = formatPrice(priceDouble.toLong())
                            stringResource(R.string.label_price_with_currency, formattedNumber)
                        } ?: emptyDash

                        DetailRowItem(
                            label = stringResource(R.string.label_search_sum_price),
                            value = priceText
                        )

                        /*
                        // نمایش دکمه‌ها منحصراً در وضعیت ASSIGNED_NOT_ISSUED
                        if (ticketStatus == TicketStatus.ASSIGNED_NOT_ISSUED) {
                            HorizontalDivider(color = appColors.border.copy(alpha = 0.5f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // دکمه صدور و مصرف بلیت
                                Button(
                                    onClick = { viewModel.openIssueDialog(info) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    enabled = !viewModel.isActionLoading
                                ) {
                                    if (viewModel.isActionLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.action_issue_and_consume_ticket),
                                                style = typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }

                                // دکمه ابطال سریال
                                Button(
                                    onClick = {
                                        info.ticketIssueLineId?.let { id ->
                                            val online = isInternetAvailable(context)
                                            viewModel.cancelSerial(id, online)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    enabled = !viewModel.isActionLoading
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.action_cancel_serial),
                                            style = typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onError
                                        )
                                    }
                                }
                            }
                        }
                        */
                    }
                }
            }
        }

        if (viewModel.showIssueDialog) {
            viewModel.selectedTicketForIssue?.let { ticket ->
                IssueConsumeDialog(
                    ticket = ticket,
                    viewModel = viewModel,
                    onDismiss = { viewModel.dismissIssueDialog() },
                    onConfirm = {
                        val online = isInternetAvailable(context)
                        ticket.ticketIssueLineId?.let { id ->
                            viewModel.confirmAndIssueTicket(id, online)
                        }
                    }
                )
            }
        }


    }
}

@Composable
private fun DetailRowItem(label: String, value: String?) {
    val appColors = LocalPartnerManagementColors.current
    val fallbackDash = stringResource(R.string.serial_search_empty_dash)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = typography.bodySmall,
            color = appColors.textSecondary
        )
        Text(
            text = value ?: fallbackDash,
            style = typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = appColors.textPrimary
        )
    }
}
