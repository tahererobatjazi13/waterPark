package ir.kitgroup.partnerManagement.feature.organization.ui.add.model

data class OrganizationPersonRequest(
    val id: String? = null,
    val organizationId: String,
    val fullName: String,
    val role: Int,
    val mobile: String?,
    val phone: String?,
    val gender: Int?,
    val statusRelation: Int,
    val description: String?,
    val isCommissionEligible: Boolean,
    val typeRelation: Boolean
)