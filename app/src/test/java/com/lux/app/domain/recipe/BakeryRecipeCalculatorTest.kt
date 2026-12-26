package com.lux.app.domain.recipe

import com.lux.app.domain.model.BakeryCategory
import com.lux.app.domain.model.BakeryIngredient
import com.lux.app.domain.model.BakeryRecipe
import com.lux.app.domain.model.BakeryScaleMode
import com.lux.app.domain.model.BakeryTimeKind
import com.lux.app.domain.model.RecipeIngredientUnit
import com.lux.app.domain.model.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Test

class BakeryRecipeCalculatorTest {

    private val chocolateCake = BakeryRecipe(
        category = BakeryCategory.CAKE,
        scaleMode = BakeryScaleMode.PAN_SIZE,
        panSizeCm = 20,
        ingredients = listOf(
            BakeryIngredient("Flour", 200.0, RecipeIngredientUnit.GRAM),
            BakeryIngredient("Sugar", 220.0, RecipeIngredientUnit.GRAM),
            BakeryIngredient("Cocoa", 60.0, RecipeIngredientUnit.GRAM),
            BakeryIngredient("Baking soda", 7.0, RecipeIngredientUnit.GRAM),
            BakeryIngredient("Salt", 3.0, RecipeIngredientUnit.GRAM),
            BakeryIngredient("Eggs", 2.0, RecipeIngredientUnit.PIECE),
            BakeryIngredient("Milk", 200.0, RecipeIngredientUnit.MILLILITER),
            BakeryIngredient("Oil", 90.0, RecipeIngredientUnit.MILLILITER),
        ),
    )

    private val cinnamonRolls = BakeryRecipe(
        category = BakeryCategory.PASTRY,
        scaleMode = BakeryScaleMode.PIECES,
        pieces = 8,
        timeKind = BakeryTimeKind.RISE,
        ingredients = listOf(
            BakeryIngredient("Bread flour", 500.0, RecipeIngredientUnit.GRAM, "Dough"),
            BakeryIngredient("Warm milk", 220.0, RecipeIngredientUnit.MILLILITER, "Dough"),
            BakeryIngredient("Sugar", 60.0, RecipeIngredientUnit.GRAM, "Dough"),
            BakeryIngredient("Butter", 70.0, RecipeIngredientUnit.GRAM, "Dough"),
            BakeryIngredient("Dry yeast", 7.0, RecipeIngredientUnit.GRAM, "Dough"),
            BakeryIngredient("Egg", 1.0, RecipeIngredientUnit.PIECE, "Dough"),
            BakeryIngredient("Salt", 6.0, RecipeIngredientUnit.GRAM, "Dough"),
            BakeryIngredient("Soft butter", 60.0, RecipeIngredientUnit.GRAM, "Filling"),
            BakeryIngredient("Brown sugar", 100.0, RecipeIngredientUnit.GRAM, "Filling"),
            BakeryIngredient("Cinnamon", 10.0, RecipeIngredientUnit.GRAM, "Filling"),
        ),
    )

    @Test
    fun chocolateCakeAtOwnPanKeepsAmounts() {
        val scaled = BakeryRecipeCalculator.scaledIngredients(chocolateCake, chosenPanSizeCm = 20)
        assertEquals(
            listOf(200.0, 220.0, 60.0, 7.0, 3.0, 2.0, 200.0, 90.0),
            scaled.map { it.amount },
        )
        assertEquals("200 G", BakeryRecipeCalculator.formatAmount(200.0, RecipeIngredientUnit.GRAM))
        assertEquals("220 G", BakeryRecipeCalculator.formatAmount(220.0, RecipeIngredientUnit.GRAM))
        assertEquals("60 G", BakeryRecipeCalculator.formatAmount(60.0, RecipeIngredientUnit.GRAM))
        assertEquals("7 G", BakeryRecipeCalculator.formatAmount(7.0, RecipeIngredientUnit.GRAM))
        assertEquals("3 G", BakeryRecipeCalculator.formatAmount(3.0, RecipeIngredientUnit.GRAM))
        assertEquals("2 PCS", BakeryRecipeCalculator.formatAmount(2.0, RecipeIngredientUnit.PIECE))
        assertEquals("200 ML", BakeryRecipeCalculator.formatAmount(200.0, RecipeIngredientUnit.MILLILITER))
        assertEquals("90 ML", BakeryRecipeCalculator.formatAmount(90.0, RecipeIngredientUnit.MILLILITER))
    }

    @Test
    fun chocolateCakeAt18CmUsesAreaRatio() {
        val scaled = BakeryRecipeCalculator.scaledIngredients(chocolateCake, chosenPanSizeCm = 18)
        assertEquals(0.81, BakeryRecipeCalculator.scaleFactor(chocolateCake, chosenPanSizeCm = 18), 0.0001)
        assertEquals(
            listOf("162 G", "178 G", "49 G", "5.7 G", "2.4 G", "2 PCS", "162 ML", "73 ML"),
            scaled.map { BakeryRecipeCalculator.formatAmount(it.amount, it.unit) },
        )
        assertEquals("162 G", BakeryRecipeCalculator.formatAmount(162.0, RecipeIngredientUnit.GRAM))
        assertEquals("178 G", BakeryRecipeCalculator.formatAmount(178.2, RecipeIngredientUnit.GRAM))
        assertEquals("49 G", BakeryRecipeCalculator.formatAmount(48.6, RecipeIngredientUnit.GRAM))
        assertEquals("5.7 G", BakeryRecipeCalculator.formatAmount(5.67, RecipeIngredientUnit.GRAM))
        assertEquals("2.4 G", BakeryRecipeCalculator.formatAmount(2.43, RecipeIngredientUnit.GRAM))
        assertEquals("2 PCS", BakeryRecipeCalculator.formatAmount(2.0, RecipeIngredientUnit.PIECE))
        assertEquals("162 ML", BakeryRecipeCalculator.formatAmount(162.0, RecipeIngredientUnit.MILLILITER))
        assertEquals("73 ML", BakeryRecipeCalculator.formatAmount(72.9, RecipeIngredientUnit.MILLILITER))
    }

    @Test
    fun chocolateCakeAt23CmUsesAreaRatio() {
        val scaled = BakeryRecipeCalculator.scaledIngredients(chocolateCake, chosenPanSizeCm = 23)
        assertEquals(1.3225, BakeryRecipeCalculator.scaleFactor(chocolateCake, chosenPanSizeCm = 23), 0.0001)
        assertEquals(
            listOf("265 G", "291 G", "79 G", "9.3 G", "4 G", "3 PCS", "265 ML", "119 ML"),
            scaled.map { BakeryRecipeCalculator.formatAmount(it.amount, it.unit) },
        )
        assertEquals("265 G", BakeryRecipeCalculator.formatAmount(264.5, RecipeIngredientUnit.GRAM))
        assertEquals("291 G", BakeryRecipeCalculator.formatAmount(290.95, RecipeIngredientUnit.GRAM))
        assertEquals("79 G", BakeryRecipeCalculator.formatAmount(79.35, RecipeIngredientUnit.GRAM))
        assertEquals("9.3 G", BakeryRecipeCalculator.formatAmount(9.2575, RecipeIngredientUnit.GRAM))
        assertEquals("4 G", BakeryRecipeCalculator.formatAmount(3.9675, RecipeIngredientUnit.GRAM))
        assertEquals("3 PCS", BakeryRecipeCalculator.formatAmount(3.0, RecipeIngredientUnit.PIECE))
        assertEquals("265 ML", BakeryRecipeCalculator.formatAmount(264.5, RecipeIngredientUnit.MILLILITER))
        assertEquals("119 ML", BakeryRecipeCalculator.formatAmount(119.025, RecipeIngredientUnit.MILLILITER))
    }

    @Test
    fun chocolateCakeAt26CmUsesAreaRatio() {
        val scaled = BakeryRecipeCalculator.scaledIngredients(chocolateCake, chosenPanSizeCm = 26)
        assertEquals(1.69, BakeryRecipeCalculator.scaleFactor(chocolateCake, chosenPanSizeCm = 26), 0.0001)
        assertEquals(
            listOf("338 G", "372 G", "101 G", "12 G", "5.1 G", "3 PCS", "338 ML", "152 ML"),
            scaled.map { BakeryRecipeCalculator.formatAmount(it.amount, it.unit) },
        )
        assertEquals("338 G", BakeryRecipeCalculator.formatAmount(338.0, RecipeIngredientUnit.GRAM))
        assertEquals("372 G", BakeryRecipeCalculator.formatAmount(371.8, RecipeIngredientUnit.GRAM))
        assertEquals("101 G", BakeryRecipeCalculator.formatAmount(101.4, RecipeIngredientUnit.GRAM))
        assertEquals("12 G", BakeryRecipeCalculator.formatAmount(11.83, RecipeIngredientUnit.GRAM))
        assertEquals("5.1 G", BakeryRecipeCalculator.formatAmount(5.07, RecipeIngredientUnit.GRAM))
        assertEquals("3 PCS", BakeryRecipeCalculator.formatAmount(3.0, RecipeIngredientUnit.PIECE))
        assertEquals("338 ML", BakeryRecipeCalculator.formatAmount(338.0, RecipeIngredientUnit.MILLILITER))
        assertEquals("152 ML", BakeryRecipeCalculator.formatAmount(152.1, RecipeIngredientUnit.MILLILITER))
    }

    @Test
    fun eggsRoundToWholeNumbersWithMinimumOne() {
        val oneEgg = chocolateCake.copy(
            ingredients = listOf(BakeryIngredient("Egg", 1.0, RecipeIngredientUnit.PIECE)),
        )
        val at14 = BakeryRecipeCalculator.scaledIngredients(oneEgg, chosenPanSizeCm = 14)
        assertEquals(1.0, at14.single().amount, 0.0)
        val at18 = BakeryRecipeCalculator.scaledIngredients(oneEgg, chosenPanSizeCm = 18)
        assertEquals(1.0, at18.single().amount, 0.0)
        val at26 = BakeryRecipeCalculator.scaledIngredients(oneEgg, chosenPanSizeCm = 26)
        assertEquals(2.0, at26.single().amount, 0.0)
    }

    @Test
    fun cinnamonRollsAtOwnPiecesKeepsAmounts() {
        val scaled = BakeryRecipeCalculator.scaledIngredients(cinnamonRolls, chosenPieces = 8)
        assertEquals(
            listOf(500.0, 220.0, 60.0, 70.0, 7.0, 1.0, 6.0, 60.0, 100.0, 10.0),
            scaled.map { it.amount },
        )
        assertEquals("Dough", scaled.first().group)
        assertEquals("Filling", scaled.last().group)
    }

    @Test
    fun cinnamonRollsAt4PiecesHalvesAmounts() {
        val scaled = BakeryRecipeCalculator.scaledIngredients(cinnamonRolls, chosenPieces = 4)
        assertEquals(0.5, BakeryRecipeCalculator.scaleFactor(cinnamonRolls, chosenPieces = 4), 0.0)
        assertEquals(
            listOf(250.0, 110.0, 30.0, 35.0, 3.5, 1.0, 3.0, 30.0, 50.0, 5.0),
            scaled.map { it.amount },
        )
        assertEquals("3.5 G", BakeryRecipeCalculator.formatAmount(3.5, RecipeIngredientUnit.GRAM))
        assertEquals("1 PCS", BakeryRecipeCalculator.formatAmount(1.0, RecipeIngredientUnit.PIECE))
    }

    @Test
    fun cinnamonRollsAt12PiecesScalesByOneAndHalf() {
        val scaled = BakeryRecipeCalculator.scaledIngredients(cinnamonRolls, chosenPieces = 12)
        assertEquals(1.5, BakeryRecipeCalculator.scaleFactor(cinnamonRolls, chosenPieces = 12), 0.0)
        assertEquals(
            listOf(750.0, 330.0, 90.0, 105.0, 10.5, 2.0, 9.0, 90.0, 150.0, 15.0),
            scaled.map { it.amount },
        )
        assertEquals("11 G", BakeryRecipeCalculator.formatAmount(10.5, RecipeIngredientUnit.GRAM))
        assertEquals("2 PCS", BakeryRecipeCalculator.formatAmount(2.0, RecipeIngredientUnit.PIECE))
    }

    @Test
    fun cinnamonRollsAt24PiecesTriplesAmounts() {
        val scaled = BakeryRecipeCalculator.scaledIngredients(cinnamonRolls, chosenPieces = 24)
        assertEquals(3.0, BakeryRecipeCalculator.scaleFactor(cinnamonRolls, chosenPieces = 24), 0.0)
        assertEquals(
            listOf(1500.0, 660.0, 180.0, 210.0, 21.0, 3.0, 18.0, 180.0, 300.0, 30.0),
            scaled.map { it.amount },
        )
    }

    @Test
    fun panSizeOptionsIncludeStandardSizesAndOwnSize() {
        assertEquals(listOf(18, 20, 23, 26), BakeryRecipeCalculator.panSizeOptions(20))
        assertEquals(listOf(14, 18, 20, 23, 26), BakeryRecipeCalculator.panSizeOptions(14))
        assertEquals(listOf(18, 20, 23, 26, 32), BakeryRecipeCalculator.panSizeOptions(32))
        assertEquals(listOf(18, 20, 23, 26), BakeryRecipeCalculator.panSizeOptions(null))
    }

    @Test
    fun piecesOptionsUseStepTwoAndIncludeOwnCount() {
        assertEquals(
            listOf(4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24),
            BakeryRecipeCalculator.piecesOptions(8),
        )
        assertEquals(
            listOf(1, 4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24),
            BakeryRecipeCalculator.piecesOptions(1),
        )
        assertEquals(
            listOf(4, 6, 8, 10, 12, 14, 16, 18, 20, 22, 24, 30),
            BakeryRecipeCalculator.piecesOptions(30),
        )
        assertEquals(
            listOf(4, 6, 7, 8, 10, 12, 14, 16, 18, 20, 22, 24),
            BakeryRecipeCalculator.piecesOptions(7),
        )
    }

    @Test
    fun roundingUsesOneDecimalUnderTenAndWholeAtTen() {
        assertEquals("7.5 G", BakeryRecipeCalculator.formatAmount(7.5, RecipeIngredientUnit.GRAM))
        assertEquals("10 G", BakeryRecipeCalculator.formatAmount(9.96, RecipeIngredientUnit.GRAM))
        assertEquals("10 G", BakeryRecipeCalculator.formatAmount(10.4, RecipeIngredientUnit.GRAM))
        assertEquals("225 G", BakeryRecipeCalculator.formatAmount(225.0, RecipeIngredientUnit.GRAM))
        assertEquals("0.5 G", BakeryRecipeCalculator.formatAmount(0.5, RecipeIngredientUnit.GRAM))
    }

    @Test
    fun formatsLitersTeaspoonsAndOunces() {
        assertEquals("500 ML", BakeryRecipeCalculator.formatAmount(0.5, RecipeIngredientUnit.LITER))
        assertEquals("1.5 L", BakeryRecipeCalculator.formatAmount(1.5, RecipeIngredientUnit.LITER))
        assertEquals("1 L", BakeryRecipeCalculator.formatAmount(1.0, RecipeIngredientUnit.LITER))
        assertEquals("2 TSP", BakeryRecipeCalculator.formatAmount(2.0, RecipeIngredientUnit.TEASPOON))
        assertEquals("1.5 OZ", BakeryRecipeCalculator.formatAmount(1.5, RecipeIngredientUnit.OUNCE))
        assertEquals("11 OZ", BakeryRecipeCalculator.formatAmount(10.5, RecipeIngredientUnit.OUNCE))
    }

    @Test
    fun nonEggPiecesRoundToWholeNumbers() {
        val recipe = BakeryRecipe(
            scaleMode = BakeryScaleMode.PIECES,
            pieces = 8,
            ingredients = listOf(BakeryIngredient("Vanilla pods", 1.0, RecipeIngredientUnit.PIECE)),
        )
        val scaled = BakeryRecipeCalculator.scaledIngredients(recipe, chosenPieces = 4)
        assertEquals(1.0, scaled.single().amount, 0.0)
    }

    @Test
    fun temperatureFollowsAppUnitSystem() {
        assertEquals("175°C", BakeryRecipeCalculator.formatTemperature(175, UnitSystem.METRIC))
        assertEquals("347°F", BakeryRecipeCalculator.formatTemperature(175, UnitSystem.IMPERIAL))
        assertEquals("356°F", BakeryRecipeCalculator.formatTemperature(180, UnitSystem.IMPERIAL))
        assertEquals("428°F", BakeryRecipeCalculator.formatTemperature(220, UnitSystem.IMPERIAL))
    }

    @Test
    fun timeLabelFollowsRiseOrCool() {
        assertEquals("COOL", BakeryRecipeCalculator.timeLabel(chocolateCake))
        assertEquals("RISE", BakeryRecipeCalculator.timeLabel(cinnamonRolls))
    }
}
