package ir.kitgroup.partnerManagement.core.network.model

import com.google.gson.annotations.SerializedName

data class TicketIssueResponseDto(
    @SerializedName("isFound")
    val isFound: Boolean?,

    @SerializedName("sourceType")
    val sourceType: Int?,

    @SerializedName("serialNumber")
    val serialNumber: String?,
    @SerializedName("ticketIssueLineId")
    val ticketIssueLineId: String?,

    @SerializedName("ticketStatus")
    val ticketStatus: Int?,

    @SerializedName("ticketStatusName")
    val ticketStatusName: String?,

    @SerializedName("statusUsage")
    val statusUsage: Int?,

    @SerializedName("statusUsageName")
    val statusUsageName: String?,

    @SerializedName("sumPrice")
    val sumPrice: Double?,

    @SerializedName("contractOfferId")
    val contractOfferId: String?,

    @SerializedName("offerName")
    val offerName: String?,

    @SerializedName("serialFrom")
    val serialFrom: String?,

    @SerializedName("serialTo")
    val serialTo: String?,

    @SerializedName("organizationId")
    val organizationId: String?,

    @SerializedName("organizationName")
    val organizationName: String?,

    @SerializedName("organizationCode")
    val organizationCode: String?,

    @SerializedName("organizationOrgCode")
    val organizationOrgCode: String?
)
