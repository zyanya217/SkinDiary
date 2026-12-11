package app.skindiary.data.record

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SkinRecordDao {
    @Query("SELECT * FROM skin_record ORDER BY takenAt DESC")
    fun observeAll(): Flow<List<SkinRecordEntity>>

    @Insert
    suspend fun insert(record: SkinRecordEntity)

    @Query("DELETE FROM skin_record WHERE id = :id")
    suspend fun delete(id: Long)
}
