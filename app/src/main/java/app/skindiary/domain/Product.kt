package app.skindiary.domain

import java.time.LocalDate

enum class Category{
    CLEANSER,
    TONER,
    SERUM,
    CREAM,
    SUNSCREEN,
    OTHER,
}

/** 推薦規則會用到的成分；其他成分用文字自填 */
enum class Ingredient{
    SALICYLIC,
    MANDELIC,
    GLYCOLIC,
    LACTIC,
    RETINOID,
    BENZOYL_PEROXIDE,
    HYDROQUINONE,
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
