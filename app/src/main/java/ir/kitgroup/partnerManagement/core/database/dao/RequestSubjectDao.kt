package ir.kitgroup.partnerManagement.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import ir.kitgroup.partnerManagement.core.database.entity.RequestSubjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RequestSubjectDao {

    @Upsert
    suspend fun upsertAll(items: List<RequestSubjectEntity>)

    // اصلاح نام جدول به request_subjects و نگاشت ستون subjectVisitId به subjectTypeId در صورت لزوم
    @Query("SELECT subjectTypeId AS subjectTypeId, title, dependency, stateCode FROM request_subjects ORDER BY title")
    fun observeAll(): Flow<List<RequestSubjectEntity>>

    @Query("DELETE FROM request_subjects")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM request_subjects")
    suspend fun getCount(): Int
}
