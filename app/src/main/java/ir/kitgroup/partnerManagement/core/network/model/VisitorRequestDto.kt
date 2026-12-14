package ir.kitgroup.partnerManagement.core.network.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class VisitorRequestDto(
    val visitorRequestId: String,

    @Transient
    val serverId: String? = null,

    val name: String? = null,
    val visitorId: String? = null,
    val visitorName: String? = null,
    val organizationId: String? = null,
    val organizationName: String? = null,
    val subjectTypeId: String? = null,
    val subjectTypeName: String? = null,
    val statusReason: Int? = null,
    val statusReasonName: String? = null,
    val document: String? = null,
    val approvalDate: String? = null,
    val rejectionReason: String? = null,
    val approvedById: String? = null,
    val approvedByName: String? = null,
    val requestDate: String? = null,
    val stateCode: Int?
)