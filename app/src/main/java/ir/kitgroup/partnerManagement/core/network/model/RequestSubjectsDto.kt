package ir.kitgroup.partnerManagement.core.network.model

import kotlinx.serialization.Serializable

@Serializable
data class RequestSubjectsDto(

    val subjectTypeId: String,

    val title: String? = null,

    val dependency: Boolean? = null,

    val stateCode: Int?

)