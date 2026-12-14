package ir.kitgroup.partnerManagement.core.network.model

import com.google.gson.annotations.SerializedName

data class NeshanDirectionResponse(
    val routes: List<NeshanRoute>?
)

data class NeshanRoute(

    @SerializedName("overview_polyline")
    val overviewPolyline: NeshanPolyline?
)

data class NeshanPolyline(

    @SerializedName(
        value = "encodedPolyline",
        alternate = ["points"]
    )
    val encodedPolyline: String?
)