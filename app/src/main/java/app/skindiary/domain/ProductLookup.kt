package app.skindiary.domain

/** 條碼查到的資料，換算成表單要填的欄位 */
data class ProductGuess(
    val name: String,
    val category: Category?,
    val ingredients: Set<Ingredient>,
    val otherIngredients: String,
)

private val INGREDIENT_KEYWORDS: Map<Ingredient, List<String>> = mapOf(
    Ingredient.SALICYLIC to listOf("salicylic", "水楊酸"),
    Ingredient.MANDELIC to listOf("mandelic", "杏仁酸"),
    Ingredient.GLYCOLIC to listOf("glycolic", "甘醇酸"),
    Ingredient.LACTIC to listOf("lactic acid", "乳酸"),
    Ingredient.RETINOID to listOf(
        "retinol", "retinal", "retinoic", "tretinoin", "adapalene", "視黃醇", "視黃醛", "a醇",
    ),
    Ingredient.BENZOYL_PEROXIDE to listOf("benzoyl peroxide", "過氧化苯甲醯"),
    Ingredient.HYDROQUINONE to listOf("hydroquinone", "對苯二酚", "氫醌"),
)

/** 類別要依序比對：防曬、洗臉、化妝水、精華，最後才是乳霜 */
private val CATEGORY_KEYWORDS: List<Pair<Category, List<String>>> = listOf(
    Category.SUNSCREEN to listOf("sunscreen", "sun cream", "spf", "防曬"),
    Category.CLEANSER to listOf("cleanser", "cleansing", "face wash", "洗面", "洗顏", "潔面", "潔顏"),
    Category.TONER to listOf("toner", "化妝水", "爽膚水", "柔膚水"),
    Category.SERUM to listOf("serum", "ampoule", "essence", "精華", "安瓶"),
    Category.CREAM to listOf("cream", "moisturi", "lotion", "乳霜", "面霜", "乳液"),
)

/** 成分文字裡找得到的成分；都是比對字串，所以只能當作「建議勾選」 */
fun detectIngredients(text: String): Set<Ingredient> {
    val lower = text.lowercase()
    return INGREDIENT_KEYWORDS
        .filterValues { words -> words.any { it in lower } }
        .keys
}

fun guessCategory(text: String): Category? {
    val lower = text.lowercase()
    return CATEGORY_KEYWORDS.firstOrNull { (_, words) -> words.any { it in lower } }?.first
}

const val MAX_OTHER_INGREDIENTS_LENGTH = 500

/** 品牌已經在品名裡就不重複加 */
fun buildProductGuess(
    name: String,
    brand: String,
    categories: String,
    ingredientsText: String,
): ProductGuess {
    val fullName = when {
        brand.isBlank() -> name.trim()
        name.contains(brand, ignoreCase = true) -> name.trim()
        else -> "${brand.trim()} ${name.trim()}".trim()
    }
    return ProductGuess(
        name = fullName,
        category = guessCategory("$name $categories"),
        ingredients = detectIngredients(ingredientsText),
        otherIngredients = ingredientsText.trim().take(MAX_OTHER_INGREDIENTS_LENGTH),
    )
}
