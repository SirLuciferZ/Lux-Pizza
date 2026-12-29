package com.lux.app.domain.search

import com.lux.app.domain.model.Recipe
import java.util.concurrent.ConcurrentHashMap

/** One recipe that uses some of the ingredients the user has. */
data class IngredientMatch(
    val recipe: Recipe,
    val matched: List<String>,
    val missing: List<String>,
) {
    val total: Int get() = matched.size + missing.size
}

data class IngredientSearchResult(
    val matches: List<IngredientMatch>,
    val suggestions: List<String>,
    val correction: String?,
)

/**
 * "Cook with what I have": the query is a comma-separated list of ingredients. Recipes are
 * ranked by how many of them they use, then by how few are missing.
 */
object IngredientSearch {
    fun parseIngredients(query: String): List<String> =
        query.split(',', ';', '\n').map { it.trim() }.filter { it.isNotEmpty() }

    fun search(
        recipes: List<Recipe>,
        query: String,
        limit: Int = 60,
    ): IngredientSearchResult {
        val wanted = parseIngredients(query)
        if (wanted.isEmpty()) return IngredientSearchResult(emptyList(), emptyList(), null)
        val matches = recipes.mapNotNull { recipe ->
            val available = availableNames(recipe)
            val matched = mutableListOf<String>()
            val missing = mutableListOf<String>()
            for (ingredient in wanted) {
                val needle = SearchText.normalize(ingredient)
                if (needle.isEmpty()) continue
                if (available.any { name -> ingredientMatches(needle, name) }) {
                    matched += ingredient
                } else {
                    missing += ingredient
                }
            }
            if (matched.isEmpty()) null else IngredientMatch(recipe, matched, missing)
        }.sortedWith(
            compareByDescending<IngredientMatch> { it.matched.size }
                .thenBy { it.missing.size }
                .thenBy { it.recipe.name },
        ).take(limit)
        return IngredientSearchResult(matches, emptyList(), null)
    }

    private class CachedIngredients(val recipe: Recipe, val names: List<String>)

    private val ingredientCache = ConcurrentHashMap<String, CachedIngredients>()

    private fun availableNames(recipe: Recipe): List<String> {
        val cached = ingredientCache[recipe.id]
        if (cached != null && cached.recipe === recipe) return cached.names
        val names = RecipeSearch.ingredientNames(recipe).map { SearchText.normalize(it) }
        if (ingredientCache.size > MAX_CACHED_RECIPES) ingredientCache.clear()
        ingredientCache[recipe.id] = CachedIngredients(recipe, names)
        return names
    }

    private const val MAX_CACHED_RECIPES = 4_000

    private fun ingredientMatches(needle: String, availableName: String): Boolean {
        if (availableName.contains(needle)) return true
        val tokens = availableName.split(' ')
        val needleTokens = needle.split(' ')
        return needleTokens.all { queryToken ->
            tokens.any { token -> FuzzySearch.matchToken(queryToken, token).kind != TokenMatchKind.NONE }
        }
    }
}
