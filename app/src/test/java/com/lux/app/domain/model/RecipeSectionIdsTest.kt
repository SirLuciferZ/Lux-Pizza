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
    fun otherSectionsAreKept() {
        assertEquals(
            setOf("quick_bake", RecipeSectionIds.DRINKS),
            sectionIdsForKind(RecipeKind.DRINK, setOf("quick_bake", RecipeSectionIds.BAKERY)),
        )
    }
}
