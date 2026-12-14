package ir.kitgroup.partnerManagement.core.network.model

import com.google.gson.annotations.SerializedName

data class LatestTrackingDto(

    @SerializedName("visitorId")
    val visitorId: String,

    @SerializedName("visitorName")
    val visitorName: String,

    @SerializedName("latitude")
    val latitude: Double?,

    @SerializedName("longitude")
    val longitude: Double?,

    @SerializedName("trackingTime")
    val trackingTime: String, // 08:43
    
    @SerializedName("trackingTimeMinute")
    val trackingTimeMinute: Int,
)
