package app.skindiary.data

import androidx.room.Database
import androidx.room.RoomDatabase
import app.skindiary.data.product.ProductDao
import app.skindiary.data.product.ProductEntity
import app.skindiary.data.routine.UsageLogDao
import app.skindiary.data.routine.UsageLogEntity

@Database(entities = [ProductEntity::class, UsageLogEntity::class], version = 2)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun usageLogDao(): UsageLogDao
}
