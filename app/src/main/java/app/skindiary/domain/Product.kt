package app.skindiary.domain

import java.time.LocalDate

enum class Category(val label: String) {
    CLEANSER("潔面"),
    TONER("化妝水"),
    SERUM("精華"),
    CREAM("乳液／乳霜"),
    SUNSCREEN("防曬"),
    OTHER("其他"),
}

/** 推薦規則會用到的成分；其他成分用文字自填 */
enum class Ingredient(val label: String) {
    SALICYLIC("水楊酸"),
    MANDELIC("杏仁酸"),
    GLYCOLIC("甘醇酸"),
    LACTIC("乳酸"),
    RETINOID("A 醇／A 酸類"),
    BENZOYL_PEROXIDE("過氧化苯"),
    HYDROQUINONE("對苯二酚"),
}

data class Product(
    val id: Long = 0,
    val name: String,
    val category: Category,
    val ingredients: Set<Ingredient> = emptySet(),
    val otherIngredients: String = "",
    val salicylicPercent: Double? = null,
    val expiryDate: LocalDate? = null,
    val openedDate: LocalDate? = null,
)
