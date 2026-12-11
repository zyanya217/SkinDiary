package app.skindiary.data.routine

import androidx.room.Entity

@Entity(tableName = "routine_log", primaryKeys = ["epochDay", "productId"])
data class UsageLogEntity(
    val epochDay: Long,
    val productId: Long,
    /** enum 名稱用逗號串起來 */
    val ingredients: String,
)
