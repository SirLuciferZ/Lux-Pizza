package com.lux.app.domain.search

import com.lux.app.domain.model.Recipe
import java.util.concurrent.ConcurrentHashMap

/**
 * The English recipes behind the localized ones shown in Persian. Search falls back to them for
 * Latin queries (and for keyword tags such as "vegetarian" or "spicy"), so English content stays
 * reachable without keeping a second copy on every screen.
 */
object RecipeOriginals {
    private val byId = ConcurrentHashMap<String, Recipe>()

    fun remember(recipes: List<Recipe>) {
        for (recipe in recipes) byId[recipe.id] = recipe
    }

    fun english(recipe: Recipe): Recipe = byId[recipe.id] ?: recipe

    fun clear() = byId.clear()
}
