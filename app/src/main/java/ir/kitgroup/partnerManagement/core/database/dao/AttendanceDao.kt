package ir.kitgroup.partnerManagement.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import ir.kitgroup.partnerManagement.core.database.entity.AttendanceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {

    @Insert
    suspend fun insert(item: AttendanceEntity): Long

    @Query("SELECT * FROM attendance WHERE visitorId = :visitorId AND timestamp >= :from ORDER BY timestamp ASC")
    fun observeSince(visitorId: String, from: Long): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE visitorId = :visitorId AND date = :date ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastForDate(visitorId: String, date: String): AttendanceEntity?

    @Query("SELECT * FROM attendance WHERE visitorId = :visitorId ORDER BY timestamp DESC")
    fun observeAll(visitorId: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE synced = 0 ORDER BY timestamp ASC LIMIT :limit")
    suspend fun getUnsynced(limit: Int = 100): List<AttendanceEntity>

    @Query("UPDATE attendance SET synced = 1 WHERE id IN (:ids)")
    suspend fun markAsSynced(ids: List<Long>)
}
