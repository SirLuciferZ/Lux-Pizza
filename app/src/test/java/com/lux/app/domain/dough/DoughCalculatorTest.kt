package com.lux.app.domain.dough

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DoughCalculatorTest {

    private val recipe = DoughRecipeCatalog.doughMaker

    private fun config(
        count: Int = 3,
        size: Int = 16,
        style: DoughStyle = DoughStyle.REGULAR,
        hydrationTenths: Int = 620,
    ) = DoughConfig(
        recipeId = recipe.id,
        count = count,
        sizeInches = size,
        style = style,
        hydrationTenths = hydrationTenths,
    )

    @Test
    fun referenceThinRecipeMatchesExactly() {
        val result = DoughCalculator.calculate(recipe, config(style = DoughStyle.THIN))
        assertEquals(409, result.ballWeightGrams)
        assertEquals(727, result.flourGrams)
        assertEquals(451, result.waterGrams)
        assertEquals(2.9, result.yeastGrams, 0.0)
        assertEquals(18, result.saltGrams)
        assertEquals(15, result.sugarGrams)
        assertEquals(24, result.oliveOilGrams)
    }

    @Test
    fun referenceRegularRecipeMatchesExactly() {
        val result = DoughCalculator.calculate(recipe, config(style = DoughStyle.REGULAR))
        assertEquals(480, result.ballWeightGrams)
        assertEquals(853, result.flourGrams)
        assertEquals(529, result.waterGrams)
        assertEquals(3.4, result.yeastGrams, 0.0)
        assertEquals(21, result.saltGrams)
        assertEquals(17, result.sugarGrams)
        assertEquals(28, result.oliveOilGrams)
    }

    @Test
    fun referenceThickRecipeMatchesExactly() {
        val result = DoughCalculator.calculate(recipe, config(style = DoughStyle.THICK))
        assertEquals(626, result.ballWeightGrams)
        assertEquals(1111, result.flourGrams)
        assertEquals(689, result.waterGrams)
        assertEquals(4.4, result.yeastGrams, 0.0)
        assertEquals(28, result.saltGrams)
        assertEquals(22, result.sugarGrams)
        assertEquals(37, result.oliveOilGrams)
    }

    @Test
    fun oneRegularPizzaOfTenInches() {
        val result = DoughCalculator.calculate(
            recipe,
            config(count = 1, size = 10, style = DoughStyle.REGULAR),
        )
        assertEquals(111.07, result.rawFlourG, 0.02)
        assertEquals(68.86, result.rawWaterG, 0.02)
        assertEquals(111, result.flourGrams)
        assertEquals(69, result.waterGrams)
    }

    @Test
    fun hydrationChangesKeepTheIngredientTotalWeight() {
        val regular = DoughCalculator.calculate(recipe, config())
        val defaultTotal = regular.rawFlourG * (1.0 + 0.62 + 0.082)

        for (tenths in listOf(700, 550)) {
            val changed = DoughCalculator.calculate(recipe, config(hydrationTenths = tenths))
            val expectedRatio = tenths / 1000.0
            assertEquals(defaultTotal, changed.totalRawWeightG, 0.0001)
            assertEquals(expectedRatio, changed.rawWaterG / changed.rawFlourG, 0.0000001)
            assertEquals(changed.rawFlourG * 0.004, changed.rawYeastG, 0.0000001)
            assertEquals(changed.rawFlourG * 0.025, changed.rawSaltG, 0.0000001)
            assertEquals(changed.rawFlourG * 0.02, changed.rawSugarG, 0.0000001)
            assertEquals(changed.rawFlourG * 0.033, changed.rawOliveOilG, 0.0000001)
            // Ball weight does not change with hydration.
            assertEquals(regular.rawBallWeightG, changed.rawBallWeightG, 0.0)
        }
    }

    @Test
    fun flourScalesWithPizzaAreaAndCount() {
        val three = DoughCalculator.calculate(recipe, config(count = 3, size = 16))
        val six = DoughCalculator.calculate(recipe, config(count = 6, size = 16))
        val sixLarge = DoughCalculator.calculate(recipe, config(count = 6, size = 18))

        assertEquals(three.rawFlourG * 2.0, six.rawFlourG, 0.0001)
        assertEquals(three.rawFlourG * 2.0 * (18.0 / 16.0) * (18.0 / 16.0), sixLarge.rawFlourG, 0.0001)
        assertEquals(three.rawBallWeightG * (18.0 / 16.0) * (18.0 / 16.0), sixLarge.rawBallWeightG, 0.0001)
    }

    @Test
    fun roundingIsHalfUpOnlyAtTheEnd() {
        assertEquals(13, DoughCalculator.roundHalfUp(12.5))
        assertEquals(12, DoughCalculator.roundHalfUp(12.499))
        assertEquals(1, DoughCalculator.roundHalfUp(0.5))
        assertEquals(0, DoughCalculator.roundHalfUp(0.499))
        assertEquals(2.3, DoughCalculator.roundOneDecimal(2.25), 0.0)
        assertEquals(2.2, DoughCalculator.roundOneDecimal(2.24), 0.0)
        assertEquals(3.5, DoughCalculator.roundOneDecimal(3.45), 0.0)
    }

    @Test
    fun yeastIsRoundedToExactlyOneDecimal() {
        val values = listOf(10, 11, 12, 13, 14, 15, 16, 17, 18)
        for (size in values) {
            val result = DoughCalculator.calculate(recipe, config(size = size))
            val oneDecimal = DoughCalculator.roundOneDecimal(result.rawYeastG)
            assertEquals(oneDecimal, result.yeastGrams, 0.0)
            val scaled = Math.round(result.yeastGrams * 10.0)
            assertTrue(scaled >= 0)
            assertEquals(result.yeastGrams * 10.0, scaled.toDouble(), 0.000001)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun hydrationBelowFiftyIsRejected() {
        DoughCalculator.calculate(recipe, config(hydrationTenths = 499))
    }

    @Test(expected = IllegalArgumentException::class)
    fun hydrationAboveNinetyIsRejected() {
        DoughCalculator.calculate(recipe, config(hydrationTenths = 901))
    }
}
