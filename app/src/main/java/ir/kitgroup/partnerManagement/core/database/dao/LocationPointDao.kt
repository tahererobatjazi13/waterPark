package ir.kitgroup.partnerManagement.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import ir.kitgroup.partnerManagement.core.database.entity.LocationPointEntity

@Dao
interface LocationPointDao {

    @Insert
    suspend fun insert(point: LocationPointEntity): Long

    @Query("SELECT * FROM location_points WHERE synced = 0 ORDER BY timestamp ASC LIMIT :limit")
    suspend fun getUnsynced(limit: Int = 100): List<LocationPointEntity>

    @Query("UPDATE location_points SET synced = 1 WHERE id IN (:ids)")
    suspend fun markAsSynced(ids: List<Long>)

    // پاک‌سازی نقطه‌های ارسال‌شده قدیمی
    @Query("DELETE FROM location_points WHERE synced = 1 AND timestamp < :before")
    suspend fun deleteSyncedBefore(before: Long)
}
