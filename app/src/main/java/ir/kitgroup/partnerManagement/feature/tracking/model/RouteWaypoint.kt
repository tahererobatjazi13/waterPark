package ir.kitgroup.partnerManagement.feature.tracking.model

data class RouteWaypoint(
    val lat: Double,
    val lng: Double,
    val time: String,
    val title: String = "",       // اضافه شدن نام سازمان
    val sequenceNumber: Int = 0   // شماره ترتیب ایستگاه
)
