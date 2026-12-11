package app.skindiary.data.product

import androidx.room.Entity
import androidx.room.PrimaryKey
import app.skindiary.domain.Category
import app.skindiary.domain.Ingredient
import app.skindiary.domain.Product
import java.time.LocalDate

@Entity(tableName = "product")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    /** enum 名稱用逗號串起來 */
    val ingredients: String,
    val otherIngredients: String,
    val salicylicPercent: Double?,
    val expiryEpochDay: Long?,
    val openedEpochDay: Long?,
)

fun ProductEntity.toDomain() = Product(
    id = id,
    name = name,
    category = Category.entries.firstOrNull { it.name == category } ?: Category.OTHER,
    ingredients = ingredients.split(",")
        .mapNotNull { key -> Ingredient.entries.firstOrNull { it.name == key } }
        .toSet(),
    otherIngredients = otherIngredients,
    salicylicPercent = salicylicPercent,
    expiryDate = expiryEpochDay?.let(LocalDate::ofEpochDay),
    openedDate = openedEpochDay?.let(LocalDate::ofEpochDay),
)

fun Product.toEntity() = ProductEntity(
    id = id,
    name = name,
    category = category.name,
    ingredients = ingredients.joinToString(",") { it.name },
    otherIngredients = otherIngredients,
    salicylicPercent = salicylicPercent,
    expiryEpochDay = expiryDate?.toEpochDay(),
    openedEpochDay = openedDate?.toEpochDay(),
)
