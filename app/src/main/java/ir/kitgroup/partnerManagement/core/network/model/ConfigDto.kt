package ir.kitgroup.partnerManagement.core.network.model

import kotlinx.serialization.Serializable

@Serializable
data class ConfigDto(
    val centerName: String,
    val brandName: String,
    val phone: String,
    val supportPhone: String,
    val address: String,
    val webSite: String,
    val latitude: Double,
    val longitude: Double,
    val visitorStartTime: String,
    val visitorEndTime: String,
    val neshanApiKey: String,
    val neshanMobileMapKey: String,
    val lastVerApp: String,
    val statusUpApp: String,
    val linkUpdateApp: String,
    val distanceTracking: String,
    val timeTracking: String,
    val approximateVisitorDistance: String
)