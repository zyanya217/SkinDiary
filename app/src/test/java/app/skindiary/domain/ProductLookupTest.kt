package app.skindiary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProductLookupTest {
    @Test
    fun detectsIngredientsFromInci() {
        val found = detectIngredients("Aqua, Salicylic Acid, Mandelic Acid, Glycerin, Retinol")
        assertEquals(
            setOf(Ingredient.SALICYLIC, Ingredient.MANDELIC, Ingredient.RETINOID),
            found,
        )
    }

    @Test
    fun doesNotMistakeSimilarNames() {
        assertEquals(emptySet<Ingredient>(), detectIngredients("Aqua, Methyl Salicylate, Sodium Lactate"))
        assertEquals(setOf(Ingredient.LACTIC), detectIngredients("Aqua, Lactic Acid"))
    }

    @Test
    fun detectsChineseNames() {
        assertEquals(
            setOf(Ingredient.SALICYLIC, Ingredient.RETINOID),
            detectIngredients("水、水楊酸、A醇"),
        )
    }

    @Test
    fun guessesCategoryOrNull() {
        assertEquals(Category.CLEANSER, guessCategory("Gentle Cleansing Cream"))
        assertEquals(Category.SUNSCREEN, guessCategory("Daily Sun Cream SPF50"))
        assertEquals(Category.SERUM, guessCategory("Vitamin C Serum"))
        assertNull(guessCategory("Mystery product"))
    }

    @Test
    fun buildsGuessWithoutRepeatingBrand() {
        val a = buildProductGuess("CeraVe Foaming Cleanser", "CeraVe", "", "Aqua")
        assertEquals("CeraVe Foaming Cleanser", a.name)
        val b = buildProductGuess("Foaming Cleanser", "CeraVe", "Face wash", "Aqua")
        assertEquals("CeraVe Foaming Cleanser", b.name)
        assertEquals("Aqua", b.otherIngredients)
        assertEquals("Foaming Cleanser", buildProductGuess("Foaming Cleanser", "", "", "").name)
    }

    @Test
    fun capsLongIngredientText() {
        val guess = buildProductGuess("x", "", "", "a".repeat(2000))
        assertEquals(MAX_OTHER_INGREDIENTS_LENGTH, guess.otherIngredients.length)
    }
}
