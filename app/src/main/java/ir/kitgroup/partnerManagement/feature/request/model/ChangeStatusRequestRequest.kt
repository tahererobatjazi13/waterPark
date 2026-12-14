package ir.kitgroup.partnerManagement.feature.request.model

data class ChangeStatusRequestRequest(
    val visitorRequestId: String? = null,
    val statusReason: Int,
    val document: String? = null,
    val approvalDate: String? = null,
    val rejectionReason: String? = null,
    val approvedById: String? = null,
)