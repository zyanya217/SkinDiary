package app.skindiary.data.product

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM product")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM product WHERE id = :id")
    suspend fun findById(id: Long): ProductEntity?

    @Upsert
    suspend fun upsert(product: ProductEntity)

    @Query("DELETE FROM product WHERE id = :id")
    suspend fun deleteById(id: Long)
}
