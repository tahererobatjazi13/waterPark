package ir.kitgroup.partnerManagement.feature.meeting.trip.model

data class NeshanTripResponse(
    val points: List<NeshanTripPoint>
)

data class NeshanTripPoint(
    val name: String?,
    val location: List<Double>,
    val index: Int
)
