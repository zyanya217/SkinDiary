package app.skindiary.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpiryTest {
    private val today = LocalDate.of(2026, 12, 11)

    @Test
    fun status() {
        assertEquals(ExpiryStatus.UNKNOWN, expiryStatus(null, today))
        assertEquals(ExpiryStatus.EXPIRED, expiryStatus(today.minusDays(1), today))
        assertEquals(ExpiryStatus.EXPIRING_SOON, expiryStatus(today, today))
        assertEquals(ExpiryStatus.EXPIRING_SOON, expiryStatus(today.plusDays(30), today))
        assertEquals(ExpiryStatus.OK, expiryStatus(today.plusDays(31), today))
    }

    @Test
    fun sortsByExpiryWithBlankLast() {
        fun product(name: String, expiry: LocalDate?) =
            Product(name = name, category = Category.OTHER, expiryDate = expiry)

        val sorted = listOf(
            product("none", null),
            product("later", today.plusDays(90)),
            product("soon", today.plusDays(3)),
        ).sortedByExpiry()

        assertEquals(listOf("soon", "later", "none"), sorted.map { it.name })
    }

    @Test
    fun opened() {
        assertNull(openedDuration(null, today))
        assertEquals(OpenedDuration.Days(10), openedDuration(today.minusDays(10), today))
        assertEquals(OpenedDuration.Months(2), openedDuration(today.minusMonths(2), today))
    }
}
