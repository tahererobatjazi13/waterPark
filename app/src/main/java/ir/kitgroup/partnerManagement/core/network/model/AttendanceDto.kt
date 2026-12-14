package ir.kitgroup.partnerManagement.core.network.model

import com.google.gson.annotations.SerializedName

data class AttendanceDto(
    @SerializedName("visitorAttendanceId")
    val visitorAttendanceId: String,
    
    @SerializedName("visitorId")
    val visitorId: String,
    
    @SerializedName("attendanceDate")
    val attendanceDate: String, // 2026-12-03T00:00:00
    
    @SerializedName("attendanceTime")
    val attendanceTime: String, // 08:43
    
    @SerializedName("attendanceTimeMinute")
    val attendanceTimeMinute: Int,
    
    @SerializedName("attendanceType")
    val attendanceType: Int, // 1 = ورود، 2 = خروج
    
    @SerializedName("attendanceTypeName")
    val attendanceTypeName: String,
    
    @SerializedName("latitude")
    val latitude: Double?,
    
    @SerializedName("longitude")
    val longitude: Double?
)
