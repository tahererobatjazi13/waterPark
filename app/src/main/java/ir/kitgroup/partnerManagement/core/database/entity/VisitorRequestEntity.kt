package ir.kitgroup.partnerManagement.core.database.entity


import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.kitgroup.partnerManagement.core.ui.util.SyncStatus

@Entity(
    tableName = "visitor_request",
    indices = [
        Index("visitorId"),
        Index("organizationId"),
        Index("subjectTypeId"),
    ]
)

data class VisitorRequestEntity(

    @PrimaryKey
    val visitorRequestId: String,

    val serverId: String? = null,

    val name: String? = null,

    val visitorId: String? = null,

    val visitorName: String? = null,

    val organizationId: String? = null,

    val organizationName: String? = null,

    val subjectTypeId: String? = null,

    val subjectTypeName: String? = null,

    val statusReason: Int? = null,

    val statusReasonName: String? = null,

    val document: String? = null,

    val approvalDate: String? = null,

    val rejectionReason: String? = null,

    val approvedById: String? = null,

    val approvedByName: String? = null,

    val requestDate: String? = null,

    val stateCode: Int? = null,

    // فیلدهای کنترل سینک
    val syncStatus: SyncStatus = SyncStatus.SYNCED,

    val isLocallyModified: Boolean = false,

    val lastModifiedTimestamp: Long = System.currentTimeMillis()

)