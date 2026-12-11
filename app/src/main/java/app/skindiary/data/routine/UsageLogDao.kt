package app.skindiary.data.routine

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface UsageLogDao {
    @Query("SELECT * FROM routine_log")
    fun observeAll(): Flow<List<UsageLogEntity>>

    @Upsert
    suspend fun upsert(log: UsageLogEntity)

    @Query("DELETE FROM routine_log WHERE epochDay = :epochDay AND productId = :productId")
    suspend fun delete(epochDay: Long, productId: Long)
}
