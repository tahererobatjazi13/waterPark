package ir.kitgroup.partnerManagement.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "request_subjects")
data class RequestSubjectEntity(
    @PrimaryKey
    val subjectTypeId: String,

    val title: String? = null,

    val dependency: Boolean? = null,

    val stateCode: Int? = null

)