package ir.kitgroup.partnerManagement.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.kitgroup.partnerManagement.core.ui.util.DateTimeParts

@Entity(
    tableName = "attendance",
    indices = [Index(value = ["synced"]), Index(value = ["visitorId", "timestamp"])]
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val visitorId: String,
    /** "IN" یا "OUT" */
    val type: String,
    val timestamp: Long,
    @ColumnInfo(defaultValue = "")
    val date: String = DateTimeParts.date(timestamp),
    @ColumnInfo(defaultValue = "")
    val time: String = DateTimeParts.time(timestamp),
    val lat: Double? = null,
    val lng: Double? = null,
    val synced: Boolean = false
) {
    companion object {
        const val TYPE_IN = "IN"
        const val TYPE_OUT = "OUT"
    }
}
