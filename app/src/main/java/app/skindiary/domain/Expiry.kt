package app.skindiary.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

const val EXPIRING_SOON_DAYS = 30L

enum class ExpiryStatus { EXPIRED, EXPIRING_SOON, OK, UNKNOWN }

fun expiryStatus(expiryDate: LocalDate?, today: LocalDate): ExpiryStatus {
    if (expiryDate == null) return ExpiryStatus.UNKNOWN
    val daysLeft = ChronoUnit.DAYS.between(today, expiryDate)
    return when {
        daysLeft < 0 -> ExpiryStatus.EXPIRED
        daysLeft <= EXPIRING_SOON_DAYS -> ExpiryStatus.EXPIRING_SOON
        else -> ExpiryStatus.OK
    }
}

/** 快到期的排前面，沒填期限的排最後 */
fun List<Product>.sortedByExpiry(): List<Product> =
    sortedWith(compareBy<Product, LocalDate?>(nullsLast()) { it.expiryDate }.thenBy { it.name })

sealed interface OpenedDuration {
    data class Months(val count: Long) : OpenedDuration
    data class Days(val count: Long) : OpenedDuration
}

fun openedDuration(openedDate: LocalDate?, today: LocalDate): OpenedDuration? {
    if (openedDate == null) return null
    val months = ChronoUnit.MONTHS.between(openedDate, today)
    return if (months >= 1) {
        OpenedDuration.Months(months)
    } else {
        OpenedDuration.Days(ChronoUnit.DAYS.between(openedDate, today).coerceAtLeast(0))
    }
}
