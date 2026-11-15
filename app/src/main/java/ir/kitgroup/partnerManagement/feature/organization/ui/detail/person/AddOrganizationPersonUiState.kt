package ir.kitgroup.partnerManagement.feature.organization.ui.detail.person
import ir.kitgroup.partnerManagement.core.ui.util.PersonOrganizationRole
import ir.kitgroup.partnerManagement.core.ui.util.isValidIranianMobile

data class AddOrganizationPersonUiState(
    val personId: String? = null,
    val fullName: String = "",
    val role: Int = PersonOrganizationRole.MANAGER.id,
    val mobile: String = "",
    val phone: String = "",
    val gender: Int? = null,
    val description: String = "",
    val isCommissionEligible: Boolean = false,
    val typeRelation: Boolean = false,
    val isSaving: Boolean = false,
    val mobileError: String? = null,
    ) {
    val isEditMode: Boolean
        get() = !personId.isNullOrBlank()

    val isFormValid: Boolean
        get() =
            fullName.isNotBlank() &&
                    mobile.isNotBlank() &&
                    mobileError == null &&
                    isValidIranianMobile(mobile)
}
