package ir.kitgroup.partnerManagement.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import ir.kitgroup.partnerManagement.core.database.entity.AttendanceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
    @Insert
    suspend fun insert(item: AttendanceEntity): Long

    @Upsert
    suspend fun upsert(item: AttendanceEntity): Long

    @Upsert
    suspend fun upsert(items: List<AttendanceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AttendanceEntity>)

    @Query("SELECT * FROM attendance WHERE visitorId = :visitorId AND timestamp >= :startTime ORDER BY timestamp DESC")
    fun observeSince(visitorId: String, startTime: Long): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE visitorId = :visitorId ORDER BY timestamp DESC")
    fun observeAll(visitorId: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE visitorId = :visitorId AND date = :date ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastForDate(visitorId: String, date: String): AttendanceEntity?

    @Query("UPDATE attendance SET synced = :synced WHERE id = :id")
    suspend fun updateSyncStatus(id: Long, synced: Boolean)

    @Query("DELETE FROM attendance")
    suspend fun deleteAll()
}
