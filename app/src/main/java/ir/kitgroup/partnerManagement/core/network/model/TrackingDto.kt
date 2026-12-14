package ir.kitgroup.partnerManagement.core.network.model

import com.google.gson.annotations.SerializedName

data class TrackingDto(

    @SerializedName("trackingId")
    val trackingId: String,

    @SerializedName("visitorId")
    val visitorId: String,

    @SerializedName("latitude")
    val latitude: Double?,

    @SerializedName("longitude")
    val longitude: Double?,

    @SerializedName("trackingDate")
    val trackingDate: String,

    @SerializedName("trackingTime")
    val trackingTime: String,

)
