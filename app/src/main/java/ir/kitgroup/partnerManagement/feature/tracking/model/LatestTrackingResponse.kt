package ir.kitgroup.partnerManagement.feature.tracking.model

import com.google.gson.annotations.SerializedName
import ir.kitgroup.partnerManagement.core.network.model.LatestTrackingDto

data class LatestTrackingResponse(
    @SerializedName("success")
    val success: Boolean,
    
    @SerializedName("message")
    val message: String?,
    
    @SerializedName("data")
    val data: List<LatestTrackingDto>
)
