package app.skindiary.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

const val ACID_MAX_PER_WEEK = 2
const val ACID_MAX_PER_WEEK_SENSITIVE = 1
/** 兩次用酸中間至少空 2 天，例如週一用過，週四才能再用 */
const val ACID_MIN_DAYS_APART = 3L
const val RETINOID_MAX_PER_WEEK = 2

val ACIDS = setOf(
    Ingredient.SALICYLIC,
    Ingredient.MANDELIC,
    Ingredient.GLYCOLIC,
    Ingredient.LACTIC,
)

/** 不自動安排，照醫囑或產品指示使用 */
private val NOT_AUTO_SCHEDULED = setOf(Ingredient.BENZOYL_PEROXIDE, Ingredient.HYDROQUINONE)

/** 某天實際用過的一瓶；成分另外存，產品刪掉後次數仍然算得到 */
data class UsageLog(
    val date: LocalDate,
    val productId: Long,
    val ingredients: Set<Ingredient>,
)

enum class RoutineReason {
    ACID,
    RETINOID,
    PAUSE_PREGNANT,
    PAUSE_MEDICATION,
    PAUSE_IRRITATED,
    REST,
    NO_ACTIVE_PRODUCT,
}

enum class RoutineNote {
    PATCH_TEST,
    SKIP_IF_BROKEN_SKIN,
    SUNSCREEN,
    NOT_AUTO_SCHEDULED,
    EXPIRED_SKIPPED,
    NO_CLEANSER,
}

data class Routine(
    val steps: List<Product>,
    /** 今晚的主角；null 代表只做基礎保養 */
    val active: Product?,
    val reason: RoutineReason,
    val notes: Set<RoutineNote>,
)

private val Product.isActive: Boolean get() = ingredients.isNotEmpty()

private val STEP_ORDER =
    listOf(Category.CLEANSER, Category.TONER, Category.SERUM, Category.CREAM)

fun buildRoutine(
    profile: SkinProfile,
    products: List<Product>,
    logs: List<UsageLog>,
    today: LocalDate,
): Routine {
    val (expired, usable) = products.partition {
        expiryStatus(it.expiryDate, today) == ExpiryStatus.EXPIRED
    }
    val evening = usable.filter { it.category in STEP_ORDER }.sortedByExpiry()
    // 只看今天以前的紀錄，今晚打勾後清單才不會跟著變
    val past = logs.filter { it.date < today }

    val pause = when {
        profile.pregnantOrNursing -> RoutineReason.PAUSE_PREGNANT
        profile.onDermMedication -> RoutineReason.PAUSE_MEDICATION
        profile.isIrritated(today) -> RoutineReason.PAUSE_IRRITATED
        else -> null
    }

    val actives = evening.filter { product ->
        product.isActive && product.ingredients.none { it in NOT_AUTO_SCHEDULED }
    }
    val acid = if (pause == null) pickAcid(profile, actives, past, today) else null
    val retinoid = if (pause == null && acid == null) pickRetinoid(actives, past, today) else null
    val active = acid ?: retinoid

    val reason = pause ?: when {
        acid != null -> RoutineReason.ACID
        retinoid != null -> RoutineReason.RETINOID
        actives.isEmpty() -> RoutineReason.NO_ACTIVE_PRODUCT
        else -> RoutineReason.REST
    }

    // 刺痛脫皮時只做清潔和保濕
    val order = if (reason == RoutineReason.PAUSE_IRRITATED) {
        STEP_ORDER - Category.SERUM
    } else {
        STEP_ORDER
    }
    val steps = order.flatMap { category ->
        val basic = evening.firstOrNull { it.category == category && !it.isActive }
        val special = active?.takeIf { it.category == category }
        // 主角是潔面或乳霜時取代基礎款，其他類型兩瓶都用
        if (special != null && (category == Category.CLEANSER || category == Category.CREAM)) {
            listOf(special)
        } else {
            listOfNotNull(basic, special)
        }
    }

    val usesAcid = acid != null
    val recentAcid = logs.any {
        ChronoUnit.DAYS.between(it.date, today) in 0..6 && it.ingredients.any(ACIDS::contains)
    }
    val notes = buildSet {
        if (active != null && logs.none { it.productId == active.id && it.date < today }) {
            add(RoutineNote.PATCH_TEST)
        }
        if (usesAcid) add(RoutineNote.SKIP_IF_BROKEN_SKIN)
        if (usesAcid || recentAcid) add(RoutineNote.SUNSCREEN)
        if (evening.any { p -> p.ingredients.any { it in NOT_AUTO_SCHEDULED } }) {
            add(RoutineNote.NOT_AUTO_SCHEDULED)
        }
        if (expired.isNotEmpty()) add(RoutineNote.EXPIRED_SKIPPED)
        if (steps.none { it.category == Category.CLEANSER }) add(RoutineNote.NO_CLEANSER)
    }

    return Routine(steps, active, reason, notes)
}

private fun List<UsageLog>.daysUsing(ingredients: Set<Ingredient>): Set<LocalDate> =
    filter { log -> log.ingredients.any(ingredients::contains) }
        .map { it.date }
        .toSet()

/** 含今晚在內的 7 天 */
private fun Set<LocalDate>.countThisWeek(today: LocalDate): Int =
    count { ChronoUnit.DAYS.between(it, today) in 1..6 }

private fun acidAllowed(profile: SkinProfile, past: List<UsageLog>, today: LocalDate): Boolean {
    val days = past.daysUsing(ACIDS)
    val max = if (profile.skinType == SkinType.SENSITIVE) {
        ACID_MAX_PER_WEEK_SENSITIVE
    } else {
        ACID_MAX_PER_WEEK
    }
    val last = days.maxOrNull()
    return days.countThisWeek(today) < max &&
        (last == null || ChronoUnit.DAYS.between(last, today) >= ACID_MIN_DAYS_APART)
}

private fun retinoidAllowed(past: List<UsageLog>, today: LocalDate): Boolean =
    past.daysUsing(setOf(Ingredient.RETINOID)).countThisWeek(today) < RETINOID_MAX_PER_WEEK

private fun pickAcid(
    profile: SkinProfile,
    actives: List<Product>,
    past: List<UsageLog>,
    today: LocalDate,
): Product? {
    val preferred = buildList {
        val salicylicGoals = setOf(Goal.BLACKHEADS, Goal.ACNE, Goal.PORES)
        if (profile.goals.any { it in salicylicGoals }) add(Ingredient.SALICYLIC)
        if (Goal.DULLNESS in profile.goals) add(Ingredient.MANDELIC)
    }
    // 想改善的項目用不到酸，就不排
    if (preferred.isEmpty() || !acidAllowed(profile, past, today)) return null

    val candidates = actives.filter { product ->
        product.ingredients.any { it in ACIDS } &&
            (Ingredient.RETINOID !in product.ingredients || retinoidAllowed(past, today))
    }
    return preferred.firstNotNullOfOrNull { wanted ->
        candidates.firstOrNull { wanted in it.ingredients }
    } ?: candidates.firstOrNull()
}

private fun pickRetinoid(
    actives: List<Product>,
    past: List<UsageLog>,
    today: LocalDate,
): Product? {
    if (!retinoidAllowed(past, today)) return null
    return actives.firstOrNull { product ->
        Ingredient.RETINOID in product.ingredients && product.ingredients.none { it in ACIDS }
    }
}
