package ir.kitgroup.partnerManagement.feature.attendance.model

import com.google.gson.annotations.SerializedName
import ir.kitgroup.partnerManagement.core.network.model.AttendanceDto

data class AttendanceResponse(

    @SerializedName("success")
    val success: Boolean,
    
    @SerializedName("message")
    val message: String?,
    
    @SerializedName("data")
    val data: List<AttendanceDto>
)
