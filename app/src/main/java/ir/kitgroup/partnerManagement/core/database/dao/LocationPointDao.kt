package ir.kitgroup.partnerManagement.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import ir.kitgroup.partnerManagement.core.database.entity.LocationPointEntity

@Dao
interface LocationPointDao {

    @Insert
    suspend fun insert(point: LocationPointEntity): Long

    // دریافت نقاطی که هنوز به سرور ارسال نشده‌اند
    @Query(
        """
        SELECT * FROM location_points
        WHERE synced = 0
        ORDER BY timestamp ASC
        LIMIT :limit
    """
    )
    suspend fun getUnsynced(
        limit: Int = 100
    ): List<LocationPointEntity>

    // علامت‌گذاری نقاط ارسال‌شده
    @Query(
        """
        UPDATE location_points
        SET synced = 1
        WHERE id IN (:ids)
    """
    )
    suspend fun markAsSynced(ids: List<Long>)

    // پاک‌سازی نقاط ارسال‌شده قدیمی
    @Query(
        """
        DELETE FROM location_points
        WHERE synced = 1 AND timestamp < :before
    """
    )
    suspend fun deleteSyncedBefore(before: Long)

    @Upsert
    suspend fun upsert(item: LocationPointEntity): Long
}
