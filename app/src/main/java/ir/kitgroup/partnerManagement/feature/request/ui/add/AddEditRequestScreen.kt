package ir.kitgroup.partnerManagement.feature.request.ui.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.kitgroup.partnerManagement.R
import ir.kitgroup.partnerManagement.core.database.model.OrganizationWithDetail
import ir.kitgroup.partnerManagement.core.ui.components.CustomButton
import ir.kitgroup.partnerManagement.core.ui.components.CustomDescriptionField
import ir.kitgroup.partnerManagement.core.ui.components.CustomSelectorField
import ir.kitgroup.partnerManagement.core.ui.components.DropdownSelectorField
import ir.kitgroup.partnerManagement.core.ui.util.UiEvent
import ir.kitgroup.partnerManagement.feature.organization.ui.list.OrganizationListBottomSheet

@Composable
fun AddEditRequestScreen(
    onSuccessSave: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddEditRequestViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackBarHostState = remember { SnackbarHostState() }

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

    AddEditRequestContent(
        uiState = uiState,
        snackBarHostState = snackBarHostState,
        isPreselected = !viewModel.organizationIdArg.isNullOrBlank(),
        onOrganizationSelected = { org ->
            viewModel.onOrganizationSelected(
                org.organization.organizationId,
                org.organization.name.orEmpty()
            )
        },
        onSubjectSelected = viewModel::onSubjectChanged,
        onDescriptionChanged = viewModel::onDescriptionChanged,
        onSubmit = {
            viewModel.submitRequest(onSuccessSave)
        },
        modifier = modifier
    )
}

@Composable
fun AddEditRequestContent(
    uiState: AddEditRequestUiState,
    snackBarHostState: SnackbarHostState,
    isPreselected: Boolean,
    onOrganizationSelected: (OrganizationWithDetail) -> Unit,
    onSubjectSelected: (String) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showOrganizationSheet by remember { mutableStateOf(false) }

    val selectedRequestSubject =
        uiState.requestSubjects.firstOrNull { it.subjectTypeId == uiState.subjectTypeId }

    // وابستگی به سازمان بر اساس موضوع انتخاب‌شده
    val requiresOrganization = selectedRequestSubject?.dependency == true

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackBarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    // موضوع درخواست
                    DropdownSelectorField(
                        value = selectedRequestSubject?.title.orEmpty(),
                        label = stringResource(R.string.label_visit_request),
                        placeholder = stringResource(R.string.hint_enter_visit_request),
                        items = uiState.requestSubjects.mapNotNull {
                            it.title?.takeIf { title -> title.isNotBlank() }
                        },
                        isRequired = true,
                        onItemSelected = { selectedTitle ->
                            uiState.requestSubjects
                                .firstOrNull { it.title == selectedTitle }
                                ?.let { subject ->
                                    onSubjectSelected(subject.subjectTypeId)
                                }
                        }
                    )

                    // فیلد انتخاب سازمان: تنها در صورت نیازِ موضوع انتخابی نمایش داده می‌شود
                    if (requiresOrganization && !isPreselected) {
                        CustomSelectorField(
                            value = uiState.organizationName,
                            label = stringResource(R.string.label_organization_name),
                            placeholder = stringResource(R.string.hint_choose_organization_name),
                            isExpanded = showOrganizationSheet,
                            isRequired = true,
                            onClick = { showOrganizationSheet = true }
                        )
                    }

                    // توضیحات
                    CustomDescriptionField(
                        label = stringResource(R.string.label_description),
                        value = uiState.document,
                        onValueChange = onDescriptionChanged,
                        placeholder = stringResource(R.string.hint_description)
                    )

                    Spacer(modifier = Modifier.height(32.dp))
                }

                // دکمه ثبت بر اساس isFormValid فعال یا غیرفعال می‌شود
                CustomButton(
                    text = if (uiState.isEditMode) {
                        stringResource(R.string.label_visitor_request_update)
                    } else {
                        stringResource(R.string.label_visitor_request)
                    },
                    isLoading = uiState.isLoading,
                    enabled = uiState.isFormValid,
                    onClick = onSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                )
            }
        }

        if (showOrganizationSheet && !isPreselected && requiresOrganization) {
            OrganizationListBottomSheet(
                list = uiState.organizations,
                onDismiss = { showOrganizationSheet = false },
                onItemSelected = { item ->
                    onOrganizationSelected(item)
                    showOrganizationSheet = false
                }
            )
        }
    }
}
