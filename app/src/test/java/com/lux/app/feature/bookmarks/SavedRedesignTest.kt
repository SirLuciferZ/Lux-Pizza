package com.lux.app.feature.bookmarks

import com.lux.app.domain.model.Category
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemContent
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.feature.redesign.LevelFilter
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeTypeFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedRedesignTest {

    private fun recipe(
        id: String,
        name: String,
        kind: RecipeKind = RecipeKind.PIZZA,
        difficulty: Difficulty = Difficulty.EASY,
        minutes: Int = 30,
    ) = Recipe(
        id = id,
        kind = kind,
        name = name,
        imageRef = "placeholder://pizza",
        difficulty = difficulty,
        cookTimeMinutes = minutes,
    )

    private fun savedRecipe(recipe: Recipe, categoryIds: Set<String> = emptySet()) = SavedItem(
        ref = SavedItemRef.recipe(recipe.id),
        savedAt = 0L,
        categoryIds = categoryIds,
        content = SavedItemContent.RecipeItem(recipe),
    )

    private val margherita = recipe("margherita", "MARGHERITA", minutes = 45)
    private val diavola = recipe("diavola", "DIAVOLA", difficulty = Difficulty.NORMAL, minutes = 50)
    private val mojito = recipe("mojito", "MOJITO", kind = RecipeKind.DRINK, minutes = 5)
    private val lesson = SavedItem(
        ref = SavedItemRef.lesson("dough_basics"),
        savedAt = 0L,
        categoryIds = setOf("favorites"),
        content = SavedItemContent.LessonItem(
            Lesson(id = "dough_basics", type = "VIDEO", title = "Dough basics", topic = "dough", level = "easy", length = 5),
        ),
    )

    private val favorites = Category("favorites", "My favorites", null, false, 2L, 1L)
    private val easyPizza = Category("easy_pizza", "Easy pizza", null, false, 1L, 1L)
    private val pizzaDough = Category("pizza_dough", "Pizza Dough", null, true, 0L, 0L)

    private val items = listOf(
        savedRecipe(margherita, setOf("favorites", "easy_pizza")),
        savedRecipe(diavola, setOf("favorites")),
        savedRecipe(mojito, setOf("favorites")),
        lesson,
    )

    private val state = BookmarksUiState(
        recentCategories = listOf(
            CategoryWithItems(favorites, items.filter { "favorites" in it.categoryIds }),
            CategoryWithItems(easyPizza, items.filter { "easy_pizza" in it.categoryIds }),
            CategoryWithItems(pizzaDough, emptyList()),
        ),
        allItems = items,
        categoryCount = 3,
    )

    private val nameOf: (SavedItem) -> String = { item ->
        when (val content = item.content) {
            is SavedItemContent.RecipeItem -> content.recipe.name
            is SavedItemContent.LessonItem -> content.lesson.title
            else -> ""
        }
    }

    @Test
    fun noSearchOrFilterShowsEverything() {
        val feed = buildSavedFeed(state, "", RecipeFilters(), nameOf)
        assertEquals(4, feed.items.size)
        assertEquals(listOf("favorites", "easy_pizza", "pizza_dough"), feed.categories.map { it.category.id })
    }

    @Test
    fun searchFiltersItemsAndKeepsMatchingCategories() {
        val feed = buildSavedFeed(state, "marg", RecipeFilters(), nameOf)
        assertEquals(listOf("margherita"), feed.items.map { it.ref.id })
        assertEquals(listOf("favorites", "easy_pizza"), feed.categories.map { it.category.id })

        val none = buildSavedFeed(state, "sushi", RecipeFilters(), nameOf)
        assertTrue(none.items.isEmpty())
        assertTrue(none.categories.isEmpty())
    }

    @Test
    fun searchMatchesCategoryNamesToo() {
        val feed = buildSavedFeed(state, "pizza dough", RecipeFilters(), nameOf)
        assertTrue(feed.items.isEmpty())
        assertEquals(listOf("pizza_dough"), feed.categories.map { it.category.id })
    }

    @Test
    fun recipeFilterKeepsMatchingRecipesAndHidesNonRecipeItems() {
        val drinks = buildSavedFeed(state, "", RecipeFilters(type = RecipeTypeFilter.DRINKS), nameOf)
        assertEquals(listOf("mojito"), drinks.items.map { it.ref.id })
        assertEquals(listOf("favorites"), drinks.categories.map { it.category.id })

        val hard = buildSavedFeed(state, "", RecipeFilters(level = LevelFilter.HARD), nameOf)
        assertTrue(hard.items.isEmpty())
        assertTrue(hard.categories.isEmpty())
    }

    @Test
    fun allCategoriesFeedFiltersByNameAndItems() {
        val all = listOf(
            CategoryWithItems(favorites, items.filter { "favorites" in it.categoryIds }),
            CategoryWithItems(easyPizza, items.filter { "easy_pizza" in it.categoryIds }),
            CategoryWithItems(pizzaDough, emptyList()),
        )
        assertEquals(3, buildAllCategoriesFeed(all, "", RecipeFilters(), nameOf).size)
        assertEquals(
            listOf("favorites", "easy_pizza"),
            buildAllCategoriesFeed(all, "marg", RecipeFilters(), nameOf).map { it.category.id },
        )
        assertEquals(
            listOf("pizza_dough"),
            buildAllCategoriesFeed(all, "pizza dough", RecipeFilters(), nameOf).map { it.category.id },
        )
        assertEquals(
            listOf("favorites"),
            buildAllCategoriesFeed(all, "", RecipeFilters(type = RecipeTypeFilter.DRINKS), nameOf).map { it.category.id },
        )
        assertTrue(
            buildAllCategoriesFeed(all, "pizza dough", RecipeFilters(type = RecipeTypeFilter.DRINKS), nameOf).isEmpty(),
        )
    }

    @Test
    fun searchAndFilterCombine() {
        val feed = buildSavedFeed(state, "diavola", RecipeFilters(level = LevelFilter.NORMAL), nameOf)
        assertEquals(listOf("diavola"), feed.items.map { it.ref.id })
        assertEquals(listOf("favorites"), feed.categories.map { it.category.id })

        val mismatch = buildSavedFeed(state, "diavola", RecipeFilters(level = LevelFilter.EASY), nameOf)
        assertTrue(mismatch.items.isEmpty())
        assertTrue(mismatch.categories.isEmpty())
    }
}
