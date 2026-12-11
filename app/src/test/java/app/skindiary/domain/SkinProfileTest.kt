package app.skindiary.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkinProfileTest {
    private val today = LocalDate.of(2026, 12, 11)

    private fun irritatedSince(days: Long) = SkinProfile(irritationDate = today.minusDays(days))

    @Test
    fun pauseLastsSevenDays() {
        assertFalse(SkinProfile().isIrritated(today))
        assertTrue(irritatedSince(0).isIrritated(today))
        assertTrue(irritatedSince(6).isIrritated(today))
        assertFalse(irritatedSince(7).isIrritated(today))
    }

    @Test
    fun irritationDate() {
        assertNull(nextIrritationDate(irritatedSince(2), false, today))
        assertEquals(today.minusDays(2), nextIrritationDate(irritatedSince(2), true, today))
        assertEquals(today, nextIrritationDate(irritatedSince(9), true, today))
        assertEquals(today, nextIrritationDate(SkinProfile(), true, today))
    }
}
