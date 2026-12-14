package ir.kitgroup.partnerManagement.feature.tracking.model

import com.google.gson.annotations.SerializedName
import ir.kitgroup.partnerManagement.core.network.model.TrackingDto

data class TrackingResponse(
    @SerializedName("success")
    val success: Boolean,
    
    @SerializedName("message")
    val message: String?,
    
    @SerializedName("data")
    val data: List<TrackingDto>
)
