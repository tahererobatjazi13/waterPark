package ir.kitgroup.partnerManagement.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import ir.kitgroup.partnerManagement.core.database.entity.MeetingChangeStatusEntity
import ir.kitgroup.partnerManagement.core.database.entity.RequestChangeStatusEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RequestChangeStatusDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(item: RequestChangeStatusEntity)

    @Query("SELECT * FROM request_change_status")
    suspend fun getAll(): List<RequestChangeStatusEntity>

    @Query("DELETE FROM request_change_status WHERE visitorRequestId = :visitorRequestId")
    suspend fun deleteById(visitorRequestId: String)

    @Query("DELETE FROM  request_change_status")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM request_change_status")
    fun observePendingCount(): Flow<Int>
}
