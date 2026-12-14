package ir.kitgroup.partnerManagement.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import ir.kitgroup.partnerManagement.core.database.entity.MeetingChangeStatusEntity
import ir.kitgroup.partnerManagement.core.database.entity.RequestChangeStatusEntity
import ir.kitgroup.partnerManagement.core.database.entity.VisitorRequestEntity
import ir.kitgroup.partnerManagement.core.database.model.RequestWithDetail
import ir.kitgroup.partnerManagement.core.ui.util.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitorRequestDao {

    @Upsert
    suspend fun upsertAll(items: List<VisitorRequestEntity>)

    @Upsert
    suspend fun upsert(item: VisitorRequestEntity)


    @Query("SELECT * FROM visitor_request")
    fun observeAll(): Flow<List<RequestWithDetail>>

    @Query(
        """
        SELECT * FROM visitor_request
        WHERE organizationId = :organizationId
    """
    )
    fun observeByOrganization(
        organizationId: String
    ): Flow<List<VisitorRequestEntity>>

    @Query("SELECT * FROM visitor_request WHERE visitorRequestId = :id LIMIT 1")
    fun observerRequestById(id: String): Flow<RequestWithDetail?>

    @Query("UPDATE visitor_request SET syncStatus = :status, isLocallyModified = :isLocallyModified WHERE visitorRequestId = :visitorRequestId")
    suspend fun updateSyncStatus(
        visitorRequestId: String,
        status: SyncStatus,
        isLocallyModified: Boolean
    )


    @Query("SELECT COUNT(*) FROM visitor_request")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RequestChangeStatusEntity)


    @Query("DELETE FROM visitor_request WHERE visitorRequestId = :visitorRequestId")
    suspend fun deleteById(visitorRequestId: String)

}

