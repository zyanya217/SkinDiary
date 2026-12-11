package app.skindiary.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineTest {
    private val today = LocalDate.of(2026, 12, 11)

    private fun product(
        id: Long,
        category: Category,
        vararg ingredients: Ingredient,
        expiry: LocalDate? = null,
    ) = Product(
        id = id,
        name = "p$id",
        category = category,
        ingredients = ingredients.toSet(),
        expiryDate = expiry,
    )

    private val cleanser = product(1, Category.CLEANSER)
    private val toner = product(2, Category.TONER)
    private val salicylic = product(3, Category.SERUM, Ingredient.SALICYLIC)
    private val mandelic = product(4, Category.SERUM, Ingredient.MANDELIC)
    private val retinol = product(5, Category.SERUM, Ingredient.RETINOID)
    private val cream = product(6, Category.CREAM)
    private val shelf = listOf(cream, retinol, mandelic, salicylic, toner, cleanser)

    private val profile = SkinProfile(goals = setOf(Goal.BLACKHEADS), skinType = SkinType.OILY)

    private fun used(product: Product, daysAgo: Long) =
        UsageLog(today.minusDays(daysAgo), product.id, product.ingredients)

    private fun routine(
        skin: SkinProfile = profile,
        logs: List<UsageLog> = emptyList(),
        products: List<Product> = shelf,
    ) = buildRoutine(skin, products, logs, today)

    @Test
    fun ordersStepsAndPicksAcidByGoal() {
        val result = routine()
        assertEquals(listOf(cleanser, toner, salicylic, cream), result.steps)
        assertEquals(RoutineReason.ACID, result.reason)
        assertTrue(RoutineNote.PATCH_TEST in result.notes)
        assertEquals(mandelic, routine(profile.copy(goals = setOf(Goal.DULLNESS))).active)
    }

    @Test
    fun retinolWhenGoalNeedsNoAcid() {
        assertEquals(retinol, routine(profile.copy(goals = setOf(Goal.HYDRATION))).active)
    }

    @Test
    fun acidsNeedTwoClearDays() {
        assertEquals(retinol, routine(logs = listOf(used(salicylic, 2))).active)
        assertEquals(salicylic, routine(logs = listOf(used(salicylic, 3))).active)
    }

    @Test
    fun weeklyLimits() {
        val twice = listOf(used(salicylic, 6), used(mandelic, 3))
        assertEquals(retinol, routine(logs = twice).active)

        val sensitive = profile.copy(skinType = SkinType.SENSITIVE)
        assertEquals(retinol, routine(sensitive, listOf(used(salicylic, 5))).active)

        val full = twice + used(retinol, 2) + used(retinol, 1)
        assertEquals(RoutineReason.REST, routine(logs = full).reason)
    }

    @Test
    fun checkingTonightDoesNotChangeTheList() {
        assertEquals(salicylic, routine(logs = listOf(used(salicylic, 0))).active)
    }

    @Test
    fun pregnancyAndMedicationBlockActives() {
        val pregnant = routine(profile.copy(pregnantOrNursing = true))
        assertNull(pregnant.active)
        assertEquals(listOf(cleanser, toner, cream), pregnant.steps)
        assertEquals(RoutineReason.PAUSE_PREGNANT, pregnant.reason)
        assertEquals(
            RoutineReason.PAUSE_MEDICATION,
            routine(profile.copy(onDermMedication = true)).reason,
        )
    }

    @Test
    fun irritationKeepsCleanseAndMoisturize() {
        val serum = product(7, Category.SERUM)
        val result = routine(profile.copy(irritationDate = today), products = shelf + serum)
        assertEquals(listOf(cleanser, toner, cream), result.steps)
    }

    @Test
    fun skipsExpiredAndNotAutoScheduled() {
        val expired = product(8, Category.SERUM, Ingredient.SALICYLIC, expiry = today.minusDays(1))
        val peroxide = product(9, Category.SERUM, Ingredient.BENZOYL_PEROXIDE)
        val result = routine(products = listOf(expired, peroxide))
        assertTrue(result.steps.isEmpty())
        assertTrue(RoutineNote.EXPIRED_SKIPPED in result.notes)
        assertTrue(RoutineNote.NOT_AUTO_SCHEDULED in result.notes)
        assertTrue(RoutineNote.NO_CLEANSER in result.notes)
    }

    @Test
    fun sunscreenReminderLastsAWeek() {
        val pregnant = profile.copy(pregnantOrNursing = true)
        assertTrue(RoutineNote.SUNSCREEN in routine(pregnant, listOf(used(salicylic, 6))).notes)
        assertFalse(RoutineNote.SUNSCREEN in routine(pregnant, listOf(used(salicylic, 7))).notes)
    }
}
