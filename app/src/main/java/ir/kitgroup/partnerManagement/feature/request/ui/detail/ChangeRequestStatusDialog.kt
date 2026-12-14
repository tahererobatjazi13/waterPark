package ir.kitgroup.partnerManagement.feature.request.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.ui.components.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Dialog
import ir.kitgroup.partnerManagement.core.ui.util.RequestStatus

@Composable
fun ChangeRequestStatusDialog(
    initialStatus: RequestStatus,
    entries: List<RequestStatus>,
    rejectedStatus: RequestStatus,
    isSubmitting: Boolean = false,
    initialRejectionReason: String = "",
    onDismiss: () -> Unit,
    onConfirm: (status: RequestStatus, rejectionReason: String?) -> Unit
) {
    val context = LocalContext.current

    var selectedStatus by rememberSaveable(initialStatus) {
        mutableStateOf(initialStatus)
    }

    var rejectionReason by rememberSaveable {
        mutableStateOf(initialRejectionReason)
    }

    var reasonError by remember {
        mutableStateOf(false)
    }

    val isRejected = selectedStatus == rejectedStatus

    Dialog(onDismissRequest = {
        if (!isSubmitting) onDismiss()
    }) {
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.label_determination_status_request
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    DropdownSelectorField(
                        modifier = Modifier.fillMaxWidth(),
                        value = stringResource(selectedStatus.titleRes),
                        label = stringResource(R.string.label_status),
                        placeholder = "",
                        items = entries.map {
                            context.getString(it.titleRes)
                        },
                        isRequired = true,
                        onItemSelected = { title ->
                            val newStatus = entries.firstOrNull {
                                context.getString(it.titleRes) == title
                            }

                            if (newStatus != null) {
                                selectedStatus = newStatus
                                reasonError = false
                            }
                        }
                    )

                    AnimatedVisibility(visible = isRejected) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CustomDescriptionField(
                                value = rejectionReason,
                                onValueChange = {
                                    rejectionReason = it
                                    reasonError = false
                                },
                                label = stringResource(R.string.label_rejection_reason),
                                placeholder = stringResource(R.string.hint_enter_rejection_reason)
                            )

                            if (reasonError) {
                                Text(
                                    text = stringResource(R.string.error_rejection_reason_required),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    if (isSubmitting) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustomButton(
                            text = stringResource(R.string.label_registration),
                            enabled = !isSubmitting,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (isRejected && rejectionReason.trim().isBlank()) {
                                    reasonError = true
                                    return@CustomButton
                                }

                                onConfirm(
                                    selectedStatus,
                                    if (isRejected) rejectionReason.trim() else null
                                )
                            }
                        )

                        CustomOutlinedButton(
                            text = stringResource(R.string.label_cancel),
                            enabled = !isSubmitting,
                            modifier = Modifier.weight(1f),
                            onClick = onDismiss
                        )
                    }
                }
            }
        }
    }
}