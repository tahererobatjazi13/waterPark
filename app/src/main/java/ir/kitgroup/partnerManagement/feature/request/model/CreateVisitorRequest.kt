package ir.kitgroup.partnerManagement.feature.request.model

data class CreateVisitorRequest(
    val visitorRequestId: String? = null,
    val visitorId: String? = null,
    val organizationId: String? = null,
    val subjectTypeId: String,
    val document: String? = null,
)