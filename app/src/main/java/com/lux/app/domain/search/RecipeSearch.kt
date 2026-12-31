package com.lux.app.domain.search

import com.lux.app.core.locale.LuxLanguage
import com.lux.app.core.locale.LuxLocaleState
import com.lux.app.domain.model.BakeryCategory
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.UserRecipeType
import java.util.concurrent.ConcurrentHashMap

/** Ranked recipes, why each matched, live suggestions and a "did you mean" correction. */
data class RecipeSearchResult(
    val recipes: List<Recipe>,
    val reasons: Map<String, MatchReason>,
    val suggestions: List<String>,
    val correction: String?,
)

/**
 * Typo-tolerant search over recipes: names, descriptions, ingredients, steps, notes and
 * category words, with everyday synonyms ("veggie", "dessert", "salami").
 */
object RecipeSearch {
    /**
     * Persian copies of preloaded recipes, supplied by the repository so a Persian query typed in
     * English mode searches the Persian names, descriptions, ingredients and steps.
     */
    @Volatile
    var persianContent: ((Recipe) -> Recipe)? = null

    private class PersianCopies(val english: List<Recipe>, val persian: List<Recipe>)

    @Volatile
    private var persianCache: PersianCopies? = null

    private fun persianCopies(recipes: List<Recipe>): List<Recipe> {
        val content = persianContent ?: return recipes
        val cached = persianCache
        if (cached != null && cached.english === recipes) return cached.persian
        val copies = recipes.map { content(it) }
        persianCache = PersianCopies(recipes, copies)
        return copies
    }

    /** A query typed in Persian letters only (no Latin letters). */
    internal fun isPersianQuery(query: String): Boolean =
        query.none { it in 'a'..'z' || it in 'A'..'Z' } && query.any { it in '\u0600'..'\u06FF' }

    fun search(
        recipes: List<Recipe>,
        query: String,
        notes: Map<String, String> = emptyMap(),
        suggestionLimit: Int = FuzzySearch.DEFAULT_SUGGESTION_LIMIT,
    ): RecipeSearchResult {
        if (query.isBlank()) return RecipeSearchResult(recipes, emptyMap(), emptyList(), null)
        val persian = LuxLocaleState.language == LuxLanguage.PERSIAN
        val latinQuery = query.any { it in 'a'..'z' || it in 'A'..'Z' }
        val persianQuery = isPersianQuery(query)
        // A Latin query in Persian mode searches the English originals, so "margherita" still works.
        val englishDocs = !persian || latinQuery
        // A Persian query in English mode searches the Persian translations, so «مارگاریتا» finds Margherita.
        val persianDocs = !persian && persianQuery
        val source = when {
            persian && latinQuery -> recipes.map { RecipeOriginals.english(it) }
            persianDocs -> persianCopies(recipes)
            else -> recipes
        }
        val documents = documents(source, notes, if (englishDocs) "en" else "fa")
        val synonyms = if (persianQuery || (persian && !latinQuery)) Synonyms.persian else Synonyms.map
        val result = FuzzySearch.search(documents, query, suggestionLimit, synonyms)
        val byId = recipes.associateBy { it.id }
        return RecipeSearchResult(
            recipes = result.hits.mapNotNull { hit -> byId[hit.id] },
            reasons = result.hits.mapNotNull { hit -> hit.reason?.let { hit.id to it } }.toMap(),
            suggestions = result.suggestions,
            correction = result.correction,
        )
    }

    private class CachedDocument(val recipe: Recipe, val note: String?, val document: SearchDocument)

    private val documentCache = ConcurrentHashMap<String, CachedDocument>()

    /**
     * Documents for [recipes], reusing the tokens built for the same recipe object on earlier
     * searches so typing does not re-tokenize all 2,000+ recipes on every key press.
     */
    private fun documents(recipes: List<Recipe>, notes: Map<String, String>, languageTag: String): List<SearchDocument> {
        val result = ArrayList<SearchDocument>(recipes.size)
        for (recipe in recipes) {
            val note = notes[recipe.id]
            val key = recipe.id + ":" + languageTag
            val cached = documentCache[key]
            if (cached != null && cached.recipe === recipe && cached.note == note) {
                result += cached.document
            } else {
                val doc = document(recipe, note)
                if (documentCache.size > MAX_CACHED_DOCUMENTS) documentCache.clear()
                documentCache[key] = CachedDocument(recipe, note, doc)
                result += doc
            }
        }
        return result
    }

    private const val MAX_CACHED_DOCUMENTS = 4_000

    fun document(recipe: Recipe, note: String? = null): SearchDocument = SearchDocument(
        id = recipe.id,
        name = recipe.name,
        fields = fields(recipe, note),
    )

    /** Every searchable field of a recipe besides its name: description, ingredients, tags, steps and note. */
    fun fields(recipe: Recipe, note: String? = null): List<SearchField> = buildList {
            recipe.description?.takeIf { it.isNotBlank() }?.let {
                add(SearchField(it, weight = 1, kind = MatchReasonKind.DESCRIPTION))
            }
            ingredientNames(recipe).forEach {
                add(
                    SearchField(
                        text = it,
                        weight = 2,
                        suggestable = true,
                        kind = MatchReasonKind.INGREDIENT,
                        label = it,
                    ),
                )
            }
            tags(recipe).forEach {
                add(
                    SearchField(
                        text = it,
                        weight = 1,
                        suggestable = true,
                        kind = MatchReasonKind.TAG,
                        label = it,
                    ),
                )
            }
            steps(recipe).takeIf { it.isNotEmpty() }?.let { stepTexts ->
                add(SearchField(stepTexts.joinToString(" "), weight = 1, kind = MatchReasonKind.STEPS))
            }
            note?.takeIf { it.isNotBlank() }?.let {
                add(SearchField(it, weight = 1, kind = MatchReasonKind.NOTE))
            }
        }

    /** Every ingredient name of the recipe, whatever its kind. Used by search and "Cook with what I have". */
    fun ingredientNames(recipe: Recipe): List<String> = buildList {
        recipe.pizza?.let { pizza ->
            pizza.sauce?.let { sauce ->
                add(sauce.name)
                sauce.ingredients.forEach { add(it.name) }
            }
            pizza.toppings.forEach { add(it.name) }
        }
        recipe.dough?.let { dough ->
            (listOfNotNull(dough.formula, dough.glutenFreeFormula)).forEach { formula ->
                formula.flours.forEach { add(it.name) }
                formula.extras.forEach { add(it.name) }
            }
        }
        recipe.drink?.let { drink ->
            drink.ingredients.forEach { add(it.name) }
            add(drink.garnish)
            add(drink.glassType)
        }
        recipe.bakery?.let { bakery ->
            bakery.ingredients.forEach { add(it.name) }
        }
        recipe.dish?.let { dish ->
            dish.ingredients.forEach { add(it.name) }
        }
        recipe.userRecipe?.let { user ->
            user.pizza?.let { pizza ->
                (pizza.sauce + pizza.cheese + pizza.toppings).forEach { add(it.name) }
                pizza.dough.rows.forEach { add(it.name) }
            }
            user.food?.let { food ->
                food.ingredients.forEach { add(it.name) }
                food.dough.rows.forEach { add(it.name) }
            }
            user.drink?.let { drink ->
                drink.ingredients.forEach { add(it.name) }
                add(drink.garnish)
                add(drink.glassType)
            }
            user.bakery?.ingredients?.forEach { add(it.name) }
            user.dough?.ingredients?.forEach { add(it.name) }
            user.ingredient?.ingredients?.forEach { add(it.name) }
        }
    }.map { it.trim() }.filter { it.isNotEmpty() }

    private fun steps(recipe: Recipe): List<String> = buildList {
        recipe.dough?.steps?.forEach { add(it.text) }
        recipe.pizza?.let { pizza ->
            pizza.sauce?.steps?.forEach { add(it.text) }
            pizza.assemblySteps.forEach { add(it.text) }
        }
        recipe.drink?.steps?.forEach { add(it.text) }
        recipe.bakery?.steps?.forEach { add(it.text) }
        recipe.dish?.steps?.forEach { add(it.text) }
        recipe.userRecipe?.steps?.forEach { add(it.text) }
    }.map { it.trim() }.filter { it.isNotEmpty() }

    private fun tags(recipe: Recipe): List<String> = buildList {
        add(recipe.kind.name)
        recipe.userRecipe?.type?.let { add(it.name) }
        when (recipe.kind) {
            RecipeKind.DRINK -> {
                val drink = recipe.drink
                val userDrink = recipe.userRecipe?.drink
                (drink?.category ?: userDrink?.category)?.let { add(it.name) }
                val alcoholic = drink?.alcoholic ?: userDrink?.alcoholic ?: false
                add(if (alcoholic) "alcoholic" else "non alcoholic")
            }
            RecipeKind.BAKERY -> {
                (recipe.bakery?.category ?: recipe.userRecipe?.bakery?.category)?.let { add(it.name) }
            }
            RecipeKind.FOOD -> {
                recipe.userRecipe?.food?.meal?.let { add(it.name) }
            }
            else -> Unit
        }
        val original = RecipeOriginals.english(recipe)
        val ingredients = ingredientNames(original).map { SearchText.normalize(it) }
        val name = SearchText.normalize(original.name)
        if (ingredients.none { ingredient -> MEAT_FISH.any { ingredient.contains(it) } }) {
            add("vegetarian")
        }
        if (name.contains("spicy") || recipe.id == "diavola" || recipe.id == "calabrese" ||
            ingredients.any { ingredient -> SPICY_WORDS.any { ingredient.contains(it) } }
        ) {
            add("spicy")
        }
        if (recipe.kind == RecipeKind.DESSERT || recipe.kind == RecipeKind.BAKERY ||
            SWEET_WORDS.any { name.contains(it) }
        ) {
            add("sweet")
        }
        if (recipe.kind == RecipeKind.BAKERY || recipe.kind == RecipeKind.DESSERT ||
            recipe.kind == RecipeKind.PIZZA || recipe.dish?.oven != null
        ) {
            add("baked")
        }
    }

    private val MEAT_FISH = listOf(
        "chicken", "beef", "pork", "lamb", "ham", "prosciutto", "bacon", "sausage", "salami",
        "pepperoni", "chorizo", "turkey", "duck", "veal", "meat", "steak", "mince", "fish", "tuna",
        "salmon", "anchovy", "anchovies", "shrimp", "prawn", "crab", "lobster", "seafood", "calamari",
        "squid", "mussel", "clam", "cod", "sardine", "gelatin", "lard", "pancetta", "bresaola",
        "mortadella", "nduja", "oyster",
    )

    private val SPICY_WORDS = listOf(
        "chili", "chilli", "jalapeno", "jalapenos", "pepper flakes", "hot sauce", "sriracha",
        "cayenne", "harissa", "gochujang",
    )

    private val SWEET_WORDS = listOf(
        "cake", "cookie", "cookies", "brownie", "pie", "tart", "pudding", "cheesecake", "sweet",
        "dessert", "doughnut", "donut", "pancake", "waffle", "ice cream", "tiramisu",
    )
}
