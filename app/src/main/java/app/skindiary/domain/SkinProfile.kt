package app.skindiary.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class Goal{
    BLACKHEADS,
    ACNE,
    PORES,
    DULLNESS,
    REDNESS,
    FINE_LINES,
    HYDRATION,
}

enum class SkinType{
    DRY,
    OILY,
    COMBINATION,
    NORMAL,
    SENSITIVE,
}

/** 刺痛脫皮後，停酸和 A 醇的天數 */
const val IRRITATION_PAUSE_DAYS = 7L

data class SkinProfile(
    val goals: Set<Goal> = emptySet(),
    val skinType: SkinType? = null,
    val pregnantOrNursing: Boolean = false,
    val onDermMedication: Boolean = false,
    /** 回報刺痛脫皮的日期 */
    val irritationDate: LocalDate? = null,
) {
    val isCompleted: Boolean get() = skinType != null

    fun isIrritated(today: LocalDate): Boolean =
        irritationDate != null &&
            ChronoUnit.DAYS.between(irritationDate, today) < IRRITATION_PAUSE_DAYS
}

/** 還在暫停期內就沿用原本日期，修改其他答案不會讓 7 天重算 */
fun nextIrritationDate(
    previous: SkinProfile,
    isIrritated: Boolean,
    today: LocalDate,
): LocalDate? = when {
    !isIrritated -> null
    previous.isIrritated(today) -> previous.irritationDate
    else -> today
}
