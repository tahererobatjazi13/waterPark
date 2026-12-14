package ir.kitgroup.partnerManagement.core.network.model

import com.google.gson.annotations.SerializedName

data class NeshanAddressResponse(
    val status: String?,

    @SerializedName("formatted_address")
    val formattedAddress: String?,

    @SerializedName("route_name")
    val routeName: String?,

    @SerializedName("route_type")
    val routeType: String?,

    val neighbourhood: String?,
    val city: String?,
    val state: String?,
    val place: String?,

    @SerializedName("municipality_zone")
    val municipalityZone: String?,

    @SerializedName("in_traffic_zone")
    val inTrafficZone: Boolean?,

    @SerializedName("in_odd_even_zone")
    val inOddEvenZone: Boolean?,

    val village: String?,
    val county: String?,
    val district: String?
)