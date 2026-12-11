package app.skindiary.data.routine

import app.skindiary.domain.Ingredient
import app.skindiary.domain.Product
import app.skindiary.domain.UsageLog
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class UsageLogRepository @Inject constructor(
    private val dao: UsageLogDao,
) {
    val logs: Flow<List<UsageLog>> = dao.observeAll().map { list ->
        list.map { entity ->
            UsageLog(
                date = LocalDate.ofEpochDay(entity.epochDay),
                productId = entity.productId,
                ingredients = entity.ingredients.split(",")
                    .mapNotNull { key -> Ingredient.entries.firstOrNull { it.name == key } }
                    .toSet(),
            )
        }
    }

    suspend fun setUsed(product: Product, date: LocalDate, used: Boolean) {
        if (used) {
            dao.upsert(
                UsageLogEntity(
                    epochDay = date.toEpochDay(),
                    productId = product.id,
                    ingredients = product.ingredients.joinToString(",") { it.name },
                ),
            )
        } else {
            dao.delete(date.toEpochDay(), product.id)
        }
    }
}
