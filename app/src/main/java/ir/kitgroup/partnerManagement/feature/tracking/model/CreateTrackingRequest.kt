package ir.kitgroup.partnerManagement.feature.tracking.model

data class CreateTrackingRequest(
    val visitorId: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val trackingDate: String? = null,
    val trackingTime: String? = null,
)

