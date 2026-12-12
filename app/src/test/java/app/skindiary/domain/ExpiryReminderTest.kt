package app.skindiary.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpiryReminderTest {
    private val today = LocalDate.of(2026, 12, 12)

    private fun product(id: Long, daysLeft: Long?) = Product(
        id = id,
        name = "p$id",
        category = Category.SERUM,
        expiryDate = daysLeft?.let { today.plusDays(it) },
    )

    private fun due(vararg products: Product, sent: Set<String> = emptySet()) =
        dueReminders(products.toList(), today, sent).associate { it.product.id to it.type }

    @Test
    fun picksTypeByDaysLeft() {
        val result = due(
            product(1, 31), product(2, 30), product(3, 1), product(4, 0),
            product(5, -7), product(6, -8), product(7, null),
        )
        assertEquals(
            mapOf(
                2L to ReminderType.SOON,
                3L to ReminderType.SOON,
                4L to ReminderType.EXPIRED,
                5L to ReminderType.EXPIRED,
            ),
            result,
        )
    }

    @Test
    fun notifiesEachReminderOnlyOnce() {
        val soon = product(1, 10)
        val key = Reminder(soon, ReminderType.SOON).key
        assertTrue(due(soon, sent = setOf(key)).isEmpty())
        // 期限改了就重新提醒
        assertEquals(1, due(product(1, 11), sent = setOf(key)).size)
    }

    @Test
    fun expiredIsSeparateFromSoon() {
        val expiring = product(1, 0)
        val soonKey = reminderKey(1, ReminderType.SOON, expiring.expiryDate!!)
        assertEquals(mapOf(1L to ReminderType.EXPIRED), due(expiring, sent = setOf(soonKey)))
    }

    @Test
    fun prunesRecordsOfDeletedOrChangedProducts() {
        val kept = product(1, 10)
        val keptKey = Reminder(kept, ReminderType.SOON).key
        val staleKey = reminderKey(2, ReminderType.SOON, today)
        val changedKey = reminderKey(1, ReminderType.SOON, today.plusDays(99))
        assertEquals(setOf(keptKey), pruneSent(setOf(keptKey, staleKey, changedKey), listOf(kept)))
    }
}
