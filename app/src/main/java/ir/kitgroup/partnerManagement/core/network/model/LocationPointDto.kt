package ir.kitgroup.partnerManagement.core.network.model

data class LocationPointDto(
    val visitorId: String,
    val lat: Double,
    val lng: Double,
    val accuracy: Float,
    val speed: Float,
    val bearing: Float,
    val timestamp: Long
)

data class UploadLocationsRequest(
    val points: List<LocationPointDto>
)
