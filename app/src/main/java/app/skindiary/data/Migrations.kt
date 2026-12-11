package app.skindiary.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** 版本 2：新增使用紀錄，保留原有的產品資料 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `routine_log` (" +
                "`epochDay` INTEGER NOT NULL, " +
                "`productId` INTEGER NOT NULL, " +
                "`ingredients` TEXT NOT NULL, " +
                "PRIMARY KEY(`epochDay`, `productId`))",
        )
    }
}
