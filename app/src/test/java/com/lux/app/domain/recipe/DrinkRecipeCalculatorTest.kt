package com.lux.app.domain.recipe

import com.lux.app.domain.model.DrinkIngredient
import com.lux.app.domain.model.DrinkRecipe
import com.lux.app.domain.model.RecipeIngredientUnit
import com.lux.app.domain.model.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DrinkRecipeCalculatorTest {

    private val martini = DrinkRecipe(
        alcoholic = true,
        strengthPercent = 30,
        glasses = 1,
        ingredients = listOf(
            DrinkIngredient("Gin", 60.0, RecipeIngredientUnit.MILLILITER),
            DrinkIngredient("Dry vermouth", 10.0, RecipeIngredientUnit.MILLILITER),
            DrinkIngredient("Ice cubes", 8.0, RecipeIngredientUnit.PIECE),
            DrinkIngredient("Lemon peel", 1.0, RecipeIngredientUnit.PIECE),
        ),
    )

    @Test
    fun scalesClassicMartiniAtOneGlass() {
        val scaled = DrinkRecipeCalculator.scaledIngredients(martini, 1)
        assertEquals(listOf(60.0, 10.0, 8.0, 1.0), scaled.map { it.amount })
        assertEquals("60 ML", DrinkRecipeCalculator.formatAmount(60.0, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.ML))
        assertEquals("10 ML", DrinkRecipeCalculator.formatAmount(10.0, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.ML))
        assertEquals("8 PCS", DrinkRecipeCalculator.formatAmount(8.0, RecipeIngredientUnit.PIECE, DrinkVolumeUnit.ML))
        assertEquals("1 PCS", DrinkRecipeCalculator.formatAmount(1.0, RecipeIngredientUnit.PIECE, DrinkVolumeUnit.ML))
    }

    @Test
    fun scalesClassicMartiniAtTwoGlasses() {
        val scaled = DrinkRecipeCalculator.scaledIngredients(martini, 2)
        assertEquals(listOf(120.0, 20.0, 16.0, 2.0), scaled.map { it.amount })
    }

    @Test
    fun scalesClassicMartiniAtEightGlasses() {
        val scaled = DrinkRecipeCalculator.scaledIngredients(martini, 8)
        assertEquals(listOf(480.0, 80.0, 64.0, 8.0), scaled.map { it.amount })
    }

    @Test
    fun convertsMillilitersToFluidOunces() {
        assertEquals(
            "2.0 FL OZ",
            DrinkRecipeCalculator.formatAmount(60.0, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.FL_OZ),
        )
        assertEquals(
            "0.3 FL OZ",
            DrinkRecipeCalculator.formatAmount(10.0, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.FL_OZ),
        )
        assertEquals(
            "16 FL OZ",
            DrinkRecipeCalculator.formatAmount(480.0, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.FL_OZ),
        )
        assertEquals(
            "2.7 FL OZ",
            DrinkRecipeCalculator.formatAmount(80.0, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.FL_OZ),
        )
    }

    @Test
    fun fluidOunceRoundingUsesOneDecimalUnderTenAndWholeAtTen() {
        assertEquals(
            "10 FL OZ",
            DrinkRecipeCalculator.formatAmount(295.7, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.FL_OZ),
        )
        assertEquals(
            "10 FL OZ",
            DrinkRecipeCalculator.formatAmount(295.6, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.FL_OZ),
        )
        assertEquals(
            "9.8 FL OZ",
            DrinkRecipeCalculator.formatAmount(290.0, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.FL_OZ),
        )
        assertEquals(
            "1.0 FL OZ",
            DrinkRecipeCalculator.formatAmount(29.57, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.FL_OZ),
        )
        assertEquals(
            "0.5 FL OZ",
            DrinkRecipeCalculator.formatAmount(14.785, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.FL_OZ),
        )
    }

    @Test
    fun metricRoundingUsesOneDecimalUnderTenAndWholeAtTen() {
        assertEquals("7.5 ML", DrinkRecipeCalculator.formatAmount(7.5, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.ML))
        assertEquals("10 ML", DrinkRecipeCalculator.formatAmount(9.96, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.ML))
        assertEquals("10 ML", DrinkRecipeCalculator.formatAmount(10.4, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.ML))
        assertEquals("225 G", DrinkRecipeCalculator.formatAmount(225.0, RecipeIngredientUnit.GRAM, DrinkVolumeUnit.ML))
        assertEquals("0.5 G", DrinkRecipeCalculator.formatAmount(0.5, RecipeIngredientUnit.GRAM, DrinkVolumeUnit.ML))
    }

    @Test
    fun scalesByRecipeGlassesAndRoundsPieces() {
        val recipe = DrinkRecipe(
            glasses = 2,
            ingredients = listOf(
                DrinkIngredient("Lime juice", 15.0, RecipeIngredientUnit.MILLILITER),
                DrinkIngredient("Ice cubes", 8.0, RecipeIngredientUnit.PIECE),
                DrinkIngredient("Lemon peel", 1.0, RecipeIngredientUnit.PIECE),
            ),
        )
        val scaled = DrinkRecipeCalculator.scaledIngredients(recipe, 1)
        assertEquals(listOf(7.5, 4.0, 1.0), scaled.map { it.amount })
        assertEquals("7.5 ML", DrinkRecipeCalculator.formatAmount(7.5, RecipeIngredientUnit.MILLILITER, DrinkVolumeUnit.ML))
    }

    @Test
    fun formatsLitersTeaspoonsAndOunces() {
        assertEquals("500 ML", DrinkRecipeCalculator.formatAmount(0.5, RecipeIngredientUnit.LITER, DrinkVolumeUnit.ML))
        assertEquals("1.5 L", DrinkRecipeCalculator.formatAmount(1.5, RecipeIngredientUnit.LITER, DrinkVolumeUnit.ML))
        assertEquals("1 L", DrinkRecipeCalculator.formatAmount(1.0, RecipeIngredientUnit.LITER, DrinkVolumeUnit.ML))
        assertEquals("34 FL OZ", DrinkRecipeCalculator.formatAmount(1.0, RecipeIngredientUnit.LITER, DrinkVolumeUnit.FL_OZ))
        assertEquals("2 TSP", DrinkRecipeCalculator.formatAmount(2.0, RecipeIngredientUnit.TEASPOON, DrinkVolumeUnit.ML))
        assertEquals("1.5 OZ", DrinkRecipeCalculator.formatAmount(1.5, RecipeIngredientUnit.OUNCE, DrinkVolumeUnit.ML))
        assertEquals("11 OZ", DrinkRecipeCalculator.formatAmount(10.5, RecipeIngredientUnit.OUNCE, DrinkVolumeUnit.ML))
    }

    @Test
    fun strengthTextHandlesAlcoholicAndNonAlcoholicDrinks() {
        assertEquals("30%", DrinkRecipeCalculator.strengthText(martini))
        assertEquals("—", DrinkRecipeCalculator.strengthText(martini.copy(strengthPercent = null)))
        assertEquals("100%", DrinkRecipeCalculator.strengthText(martini.copy(strengthPercent = 150)))
        assertNull(DrinkRecipeCalculator.strengthText(martini.copy(alcoholic = false)))
    }

    @Test
    fun glassRangeExtendsToRecipeGlasses() {
        assertEquals(8, DrinkRecipeCalculator.maxGlasses(1))
        assertEquals(8, DrinkRecipeCalculator.maxGlasses(8))
        assertEquals(12, DrinkRecipeCalculator.maxGlasses(12))
    }

    @Test
    fun defaultVolumeUnitFollowsAppUnitSystem() {
        assertEquals(DrinkVolumeUnit.ML, DrinkRecipeCalculator.defaultVolumeUnit(UnitSystem.METRIC))
        assertEquals(DrinkVolumeUnit.FL_OZ, DrinkRecipeCalculator.defaultVolumeUnit(UnitSystem.IMPERIAL))
    }

    @Test
    fun scaleFactorGuardsZeroAndNegativeValues() {
        assertEquals(1.0, DrinkRecipeCalculator.scaleFactor(0, 1), 0.0)
        assertEquals(1.0, DrinkRecipeCalculator.scaleFactor(1, 0), 0.0)
        assertEquals(2.0, DrinkRecipeCalculator.scaleFactor(1, 2), 0.0)
    }
}
