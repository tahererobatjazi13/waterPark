package ir.kitgroup.partnerManagement.feature.ticket_issue.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.network.model.TicketIssueResponseDto
import ir.kitgroup.partnerManagement.core.ui.util.CustomerType
import ir.kitgroup.partnerManagement.core.ui.util.GenderType
import ir.kitgroup.partnerManagement.core.ui.util.PersonCategory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IssueConsumeDialog(
    ticket: TicketIssueResponseDto,
    viewModel: SerialSearchViewModel,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val scrollState = rememberScrollState()
    val formState = viewModel.formState
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // یک FocusRequester ساختگی برای جذب فوکوس اولیه
    val dummyFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        dummyFocusRequester.requestFocus()
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    // استیت‌های کنترل منوهای آبشاری (Dropdown)
    var customerTypeExpanded by remember { mutableStateOf(false) }
    var genderExpanded by remember { mutableStateOf(false) }
    var ageCategoryExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(
                        R.string.title_ticket_issue_consume_dialog,
                        ticket.serialNumber.orEmpty()
                    ),
                    style = typography.titleLarge
                )

                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 450.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // عنصر نامرئی جهت جذب فوکوس اولیه هنگام باز شدن دیالوگ
                Box(
                    modifier = Modifier
                        .size(1.dp)
                        .focusRequester(dummyFocusRequester)
                        .focusable()
                )

                // ردیف اول: شماره سریال و تاریخ سند
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        DisplayInfoRow(
                            label = stringResource(R.string.label_serial_number),
                            value = ticket.serialNumber.orEmpty()
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        DisplayInfoRow(
                            label = stringResource(R.string.label_usage_date),
                            value = formState.issuedDate
                        )
                    }
                }

                // نام سازمان
                DisplayInfoRow(
                    label = stringResource(R.string.label_organization_name),
                    value = ticket.organizationName.orEmpty()
                )
                Spacer(modifier = Modifier.height(4.dp))

                // نام و نام خانوادگی خریدار و شماره موبایل
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = formState.customerName,
                        onValueChange = { viewModel.updateCustomerName(it) },
                        label = { Text(stringResource(R.string.label_person_full_name)) },
                        placeholder = { Text(stringResource(R.string.hint_buyer_name)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = formState.customerMobile,
                        onValueChange = { viewModel.updateCustomerMobile(it) },
                        label = { Text(stringResource(R.string.label_mobile)) },
                        placeholder = { Text("09xxxxxxxxx") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))

                // نوع خریدار و تعداد
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val selectedCustomerType = remember(formState.personCategory) {
                        CustomerType.entries.firstOrNull { it.id == formState.personCategory }
                    }

                    ExposedDropdownMenuBox(
                        expanded = customerTypeExpanded,
                        onExpandedChange = { customerTypeExpanded = !customerTypeExpanded },
                        modifier = Modifier.weight(1.2f)
                    ) {
                        OutlinedTextField(
                            value = selectedCustomerType?.let { stringResource(it.titleRes) } ?: "انتخاب نوع خریدار...",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("نوع خریدار") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerTypeExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )

                        ExposedDropdownMenu(
                            expanded = customerTypeExpanded,
                            onDismissRequest = { customerTypeExpanded = false }
                        ) {
                            CustomerType.entries.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(type.titleRes)) },
                                    onClick = {
                                        viewModel.updatePersonCategory(type.id)
                                        customerTypeExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // تعداد بلیت
                    OutlinedTextField(
                        value = formState.ticketCount,
                        onValueChange = { viewModel.updateTicketCount(it) },
                        label = { Text(stringResource(R.string.label_count)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))

                // رده سنی و جنسیت
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // جنسیت (صرفاً مرد و زن)
                    val genderType = remember(formState.gender) {
                        GenderType.fromId(formState.gender)
                    }

                    ExposedDropdownMenuBox(
                        expanded = genderExpanded,
                        onExpandedChange = { genderExpanded = !genderExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = if (genderType != GenderType.MALE && genderType != GenderType.FEMALE) {
                                stringResource(R.string.hint_choose_gender)
                            } else {
                                stringResource(genderType.titleRes)
                            },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.label_gender)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )

                        ExposedDropdownMenu(
                            expanded = genderExpanded,
                            onDismissRequest = { genderExpanded = false }
                        ) {
                            listOf(GenderType.MALE, GenderType.FEMALE).forEach { gender ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(gender.titleRes)) },
                                    onClick = {
                                        viewModel.updateGender(gender.id)
                                        genderExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // رده سنی (Dropdown)
                    val ageCategory = remember(formState.ageCategory) {
                        PersonCategory.fromId(formState.ageCategory)
                    }

                    ExposedDropdownMenuBox(
                        expanded = ageCategoryExpanded,
                        onExpandedChange = { ageCategoryExpanded = !ageCategoryExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = if (ageCategory == PersonCategory.UNASSIGNED) {
                                stringResource(R.string.hint_choose_age_category)
                            } else {
                                stringResource(ageCategory.titleRes)
                            },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.label_age_category)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ageCategoryExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )

                        ExposedDropdownMenu(
                            expanded = ageCategoryExpanded,
                            onDismissRequest = { ageCategoryExpanded = false }
                        ) {
                            PersonCategory.entries.filter { it != PersonCategory.UNASSIGNED }.forEach { category ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(category.titleRes)) },
                                    onClick = {
                                        viewModel.updateAgeCategory(category.id)
                                        ageCategoryExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = stringResource(R.string.label_cancellation))
                }

                Button(
                    onClick = onConfirm,
                    enabled = !viewModel.isActionLoading,
                    modifier = Modifier.weight(1f)
                ) {
                    if (viewModel.isActionLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(text = stringResource(R.string.label_register_issue_and_consume_ticket))
                    }
                }
            }
        },
        dismissButton = null
    )
}

@Composable
private fun DisplayInfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = value.ifBlank { "—" },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
