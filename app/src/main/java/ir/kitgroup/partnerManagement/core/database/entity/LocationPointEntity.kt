package ir.kitgroup.partnerManagement.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.kitgroup.partnerManagement.core.ui.util.DateTimeParts

@Entity(
    tableName = "location_points",
    indices = [Index(value = ["synced"])]
)
data class LocationPointEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val visitorId: String,
    val lat: Double,
    val lng: Double,
    val accuracy: Float,
    val speed: Float,
    val bearing: Float,
    val timestamp: Long,
    @ColumnInfo(defaultValue = "")
    val date: String = DateTimeParts.date(timestamp),
    @ColumnInfo(defaultValue = "")
    val time: String = DateTimeParts.time(timestamp),
    // false هنوز به سرور ارسال نشده
    val synced: Boolean = false
)
