package ir.kitgroup.partnerManagement.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "request_change_status")
data class RequestChangeStatusEntity(
    @PrimaryKey
    val visitorRequestId: String,
    val statusReason: Int,
    val document: String,
    val approvalDate: String,
    val rejectionReason: String,
    val approvedById: String,
    val createdAt: Long = System.currentTimeMillis()
)

