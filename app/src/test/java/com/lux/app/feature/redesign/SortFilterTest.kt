package com.lux.app.feature.redesign

import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SortFilterTest {

    private fun recipe(id: String, name: String, minutes: Int) = Recipe(
        id = id,
        kind = RecipeKind.PIZZA,
        name = name,
        imageRef = "placeholder://pizza",
        difficulty = Difficulty.EASY,
        cookTimeMinutes = minutes,
    )

    private val margherita = recipe("margherita", "MARGHERITA", 25)
    private val marinara = recipe("marinara", "MARINARA", 40)
    private val calabrese = recipe("calabrese", "CALABRESE", 90)
    private val list = listOf(margherita, calabrese, marinara)

    @Test
    fun bestMatchKeepsTheGivenOrder() {
        assertEquals(listOf("margherita", "calabrese", "marinara"), sortRecipes(list, SortFilter.BEST_MATCH).map { it.id })
    }

    @Test
    fun quickestFirstSortsByCookTime() {
        assertEquals(listOf("margherita", "marinara", "calabrese"), sortRecipes(list, SortFilter.QUICKEST_FIRST).map { it.id })
    }

    @Test
    fun aToZSortsByName() {
        assertEquals(listOf("calabrese", "margherita", "marinara"), sortRecipes(list, SortFilter.A_Z).map { it.id })
    }

    @Test
    fun sortCountsAsAnActiveFilter() {
        assertTrue(RecipeFilters().isDefault)
        assertEquals(0, RecipeFilters().activeCount)
        val sorted = RecipeFilters(sort = SortFilter.QUICKEST_FIRST)
        assertFalse(sorted.isDefault)
        assertEquals(1, sorted.activeCount)
        assertEquals(4, RecipeFilters(type = RecipeTypeFilter.PIZZA, level = LevelFilter.EASY, time = TimeFilter.UNDER_30, sort = SortFilter.A_Z).activeCount)
    }
}
