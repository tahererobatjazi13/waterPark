package ir.kitgroup.partnerManagement.feature.request.ui.add

import ir.kitgroup.partnerManagement.core.database.entity.RequestSubjectEntity
import ir.kitgroup.partnerManagement.core.database.model.OrganizationWithDetail
import ir.kitgroup.partnerManagement.feature.meeting.ui.add.VisitorItem

data class AddEditRequestUiState(
    val visitorRequestId: String? = null,
    val visitorId: String? = null,
    val visitorName: String = "",
    val organizationId: String = "",
    val organizationName: String = "",

    val subjectTypeId: String = "",
    val document: String = "",

    // داده‌های Dropdown
    val organizations: List<OrganizationWithDetail> = emptyList(),
    val requestSubjects: List<RequestSubjectEntity> = emptyList(),
    val allVisitors: List<VisitorItem> = emptyList(),

    // وضعیت‌های صفحه و نقش
    val isSupervisor: Boolean = false,
    val isEditMode: Boolean = false,
    val isLoading: Boolean = false,
    val isInitialLoading: Boolean = false,
    val name: String = ""
) {
    private val selectedSubjectRequiresOrganization: Boolean
        get() = requestSubjects
            .firstOrNull { it.subjectTypeId == subjectTypeId }
            ?.dependency == true

    val isFormValid: Boolean
        get() {
            val hasSelectedSubject = subjectTypeId.isNotBlank()
            val organizationIsValid =
                !selectedSubjectRequiresOrganization ||
                        organizationId.isNotBlank() ||
                        isEditMode

            return hasSelectedSubject && organizationIsValid
        }
}
