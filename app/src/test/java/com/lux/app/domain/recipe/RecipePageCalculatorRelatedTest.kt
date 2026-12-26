package com.lux.app.domain.recipe

import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import org.junit.Assert.assertEquals
import org.junit.Test

class RecipePageCalculatorRelatedTest {

    @Test
    fun drinkOnlySuggestsOtherDrinksEvenWithoutSections() {
        val drink = recipe("user_drink", RecipeKind.DRINK)
        val all = listOf(
            drink,
            recipe("seed_drink", RecipeKind.DRINK, sortOrder = 2),
            recipe("pizza", RecipeKind.PIZZA, sectionIds = setOf("drinks")),
            recipe("cake", RecipeKind.BAKERY),
        )

        val related = RecipePageCalculator.relatedRecipes(drink, all)

        assertEquals(listOf("seed_drink"), related.map { it.id })
    }

    @Test
    fun bakeryOnlySuggestsOtherBakeryRecipes() {
        val loaf = recipe("user_loaf", RecipeKind.BAKERY)
        val all = listOf(
            loaf,
            recipe("bread", RecipeKind.BAKERY, sortOrder = 1),
            recipe("drink", RecipeKind.DRINK, sectionIds = setOf("bakery")),
            recipe("pizza", RecipeKind.PIZZA),
        )

        val related = RecipePageCalculator.relatedRecipes(loaf, all)

        assertEquals(listOf("bread"), related.map { it.id })
    }

    @Test
    fun pizzaStillPrefersSharedSections() {
        val pizza = recipe("pizza", sectionIds = setOf("quick"))
        val all = listOf(
            pizza,
            recipe("other", sectionIds = setOf("other")),
            recipe("quick_one", sectionIds = setOf("quick")),
        )

        val related = RecipePageCalculator.relatedRecipes(pizza, all)

        assertEquals(listOf("quick_one"), related.map { it.id })
    }

    private fun recipe(
        id: String,
        kind: RecipeKind = RecipeKind.PIZZA,
        sectionIds: Set<String> = emptySet(),
        sortOrder: Int = 0,
    ) = Recipe(
        id = id,
        kind = kind,
        name = id,
        imageRef = "",
        difficulty = Difficulty.EASY,
        cookTimeMinutes = 0,
        sectionIds = sectionIds,
        sortOrder = sortOrder,
    )
}
