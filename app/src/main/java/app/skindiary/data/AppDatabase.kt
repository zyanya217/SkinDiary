package app.skindiary.data

import androidx.room.Database
import androidx.room.RoomDatabase
import app.skindiary.data.product.ProductDao
import app.skindiary.data.product.ProductEntity

@Database(entities = [ProductEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
}
