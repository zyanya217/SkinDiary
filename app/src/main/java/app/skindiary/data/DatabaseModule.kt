package app.skindiary.data

import android.content.Context
import androidx.room.Room
import app.skindiary.data.product.ProductDao
import app.skindiary.data.record.SkinRecordDao
import app.skindiary.data.routine.UsageLogDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "skindiary.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .build()

    @Provides
    fun provideProductDao(database: AppDatabase): ProductDao = database.productDao()

    @Provides
    fun provideUsageLogDao(database: AppDatabase): UsageLogDao = database.usageLogDao()

    @Provides
    fun provideSkinRecordDao(database: AppDatabase): SkinRecordDao = database.skinRecordDao()
}
