package com.lux.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RecipeSectionIdsTest {

    @Test
    fun newDrinkAndBakeryGetTheirSection() {
        assertEquals(setOf(RecipeSectionIds.DRINKS), sectionIdsForKind(RecipeKind.DRINK))
        assertEquals(setOf(RecipeSectionIds.BAKERY), sectionIdsForKind(RecipeKind.BAKERY))
        assertEquals(emptySet<String>(), sectionIdsForKind(RecipeKind.PIZZA))
    }

    @Test
    fun changingKindReplacesTheOldKindSection() {
        assertEquals(
            setOf(RecipeSectionIds.BAKERY),
            sectionIdsForKind(RecipeKind.BAKERY, setOf(RecipeSectionIds.DRINKS)),
        )
        assertEquals(
            emptySet<String>(),
            sectionIdsForKind(RecipeKind.PIZZA, setOf(RecipeSectionIds.DRINKS)),
        )
    }

    @Test
    fun dessertStarterAndSideDishGetTheirSections() {
        assertEquals(setOf(RecipeSectionIds.DESSERTS), sectionIdsForKind(RecipeKind.DESSERT))
        assertEquals(setOf(RecipeSectionIds.STARTERS), sectionIdsForKind(RecipeKind.STARTER))
        assertEquals(setOf(RecipeSectionIds.SIDE_DISHES), sectionIdsForKind(RecipeKind.SIDE_DISH))
    }

    @Test
    fun changingKindReplacesTheOldDishSection() {
        assertEquals(
            setOf(RecipeSectionIds.STARTERS),
            sectionIdsForKind(RecipeKind.STARTER, setOf(RecipeSectionIds.DESSERTS)),
        )
        assertEquals(
            setOf("quick_bake", RecipeSectionIds.SIDE_DISHES),
            sectionIdsForKind(RecipeKind.SIDE_DISH, setOf("quick_bake", RecipeSectionIds.STARTERS)),
        )
        assertEquals(
            setOf(RecipeSectionIds.DESSERTS),
            sectionIdsForKind(RecipeKind.DESSERT, setOf(RecipeSectionIds.SIDE_DISHES)),
        )
    }

    @Test
    fun otherSectionsAreKept() {
        assertEquals(
            setOf("quick_bake", RecipeSectionIds.DRINKS),
            sectionIdsForKind(RecipeKind.DRINK, setOf("quick_bake", RecipeSectionIds.BAKERY)),
        )
    }
}
