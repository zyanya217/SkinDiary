package app.skindiary.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkinRecordTest {
    private val today = LocalDate.of(2026, 12, 11)

    @Test
    fun asksPauseOnlyForNewStinging() {
        val stinging = setOf(Symptom.STINGING)
        assertTrue(shouldAskPause(stinging, SkinProfile(), today))
        assertFalse(shouldAskPause(setOf(Symptom.DRY), SkinProfile(), today))
        assertFalse(shouldAskPause(stinging, SkinProfile(irritationDate = today), today))
    }

    @Test
    fun comparesAtMostTwo() {
        assertEquals(listOf(1L, 2L), toggleCompare(listOf(1L), 2L))
        assertEquals(listOf(2L, 3L), toggleCompare(listOf(1L, 2L), 3L))
        assertEquals(listOf(2L), toggleCompare(listOf(1L, 2L), 1L))
    }
}
