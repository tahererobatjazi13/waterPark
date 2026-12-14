package ir.kitgroup.partnerManagement.feature.attendance.model

data class CreateAttendanceRequest(
    val visitorId: String? = null,
    val attendanceDate: String? = null,// فرمت: yyyy-MM-dd
    val attendanceTime: String? = null,// فرمت: HH:mm
    val attendanceType: Int, // 1 = ورود، 2 = خروج
    val latitude: Double? = null,
    val longitude: Double? = null,
)