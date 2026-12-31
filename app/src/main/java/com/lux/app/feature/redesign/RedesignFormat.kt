package com.lux.app.feature.redesign

import androidx.annotation.StringRes
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.lux.app.R
import com.lux.app.core.locale.LuxStrings
import com.lux.app.domain.search.PersianCollation
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.UserRecipeType
import com.lux.app.domain.model.isAlcoholic
import java.util.Locale

/** Recipe families used by the All recipes chips, the filter popup and the Home circles. */
enum class RecipeCategory { PIZZA, DOUGH, DRINK, BAKERY, FOOD, INGREDIENT, DESSERT, STARTER, SIDE_DISH, OTHER }

/**
 * The recipe's family. Preloaded and user-created recipes are treated the same way:
 * the kind decides first, and a user recipe stored as PIZZA keeps its own type.
 */
fun recipeCategory(recipe: Recipe): RecipeCategory = when (recipe.kind) {
    RecipeKind.PIZZA -> when (recipe.userRecipe?.type) {
        UserRecipeType.DOUGH -> RecipeCategory.DOUGH
        UserRecipeType.FOOD -> RecipeCategory.FOOD
        UserRecipeType.INGREDIENT -> RecipeCategory.INGREDIENT
        else -> RecipeCategory.PIZZA
    }
    RecipeKind.DOUGH -> RecipeCategory.DOUGH
    RecipeKind.DRINK -> RecipeCategory.DRINK
    RecipeKind.BAKERY -> RecipeCategory.BAKERY
    RecipeKind.FOOD -> RecipeCategory.FOOD
    RecipeKind.INGREDIENT -> RecipeCategory.INGREDIENT
    RecipeKind.DESSERT -> RecipeCategory.DESSERT
    RecipeKind.STARTER -> RecipeCategory.STARTER
    RecipeKind.SIDE_DISH -> RecipeCategory.SIDE_DISH
}

/**
 * Card order on the Recipes rows and All recipes: preloaded recipes first, grouped by family
 * (pizza, dough, drinks, bakery, food, ingredient), then sort order and name. User recipes
 * come after the preloaded ones.
 */
val recipeDisplayOrder: Comparator<Recipe> = compareBy<Recipe>(
    { if (it.isPreloaded) 0 else 1 },
    { recipeCategory(it).ordinal },
    { it.sortOrder },
).then(PersianCollation.byName { it.name })

/** Spicy recipes: "spicy" in the name or id, plus the two spicy pizzas (Diavola, Calabrese). */
fun isSpicy(recipe: Recipe): Boolean {
    val name = recipe.name.lowercase(Locale.ROOT)
    val id = recipe.id.lowercase(Locale.ROOT)
    return "spicy" in name || "spicy" in id || recipe.id == "diavola" || recipe.id == "calabrese"
}

/** "45 min", "1 h", "1 h 10 min" (Persian: «۴۵ دقیقه»، «۱ ساعت»، «۱ ساعت و ۱۰ دقیقه»). */
fun recipeTime(minutes: Int): String = when {
    minutes < 60 -> LuxStrings.get(R.string.redesign_time_minutes, minutes) ?: "$minutes min"
    minutes % 60 == 0 -> LuxStrings.get(R.string.redesign_time_hours, minutes / 60) ?: "${minutes / 60} h"
    else -> LuxStrings.get(R.string.redesign_time_hours_minutes, minutes / 60, minutes % 60)
        ?: "${minutes / 60} h ${minutes % 60} min"
}

fun difficultyLabel(difficulty: Difficulty): String = when (difficulty) {
    Difficulty.EASY -> LuxStrings.get(R.string.difficulty_easy) ?: "Easy"
    Difficulty.NORMAL -> LuxStrings.get(R.string.difficulty_normal) ?: "Normal"
    Difficulty.HARD -> LuxStrings.get(R.string.difficulty_hard) ?: "Hard"
}

private fun age18(): String = LuxStrings.get(R.string.redesign_age_18) ?: "18+"

/** "45 min · Easy" or "5 min · 18+" for alcoholic drinks. */
fun recipeMeta(recipe: Recipe): String {
    val time = recipeTime(recipe.cookTimeMinutes)
    return if (recipe.isAlcoholic()) "$time · ${age18()}" else "$time · ${difficultyLabel(recipe.difficulty)}"
}

@StringRes
private fun kindRes(category: RecipeCategory): Int = when (category) {
    RecipeCategory.PIZZA -> R.string.redesign_kind_pizza
    RecipeCategory.DOUGH -> R.string.redesign_kind_dough
    RecipeCategory.DRINK -> R.string.redesign_kind_drink
    RecipeCategory.BAKERY -> R.string.redesign_kind_bakery
    RecipeCategory.FOOD -> R.string.redesign_kind_food
    RecipeCategory.INGREDIENT -> R.string.redesign_kind_ingredient
    RecipeCategory.DESSERT -> R.string.redesign_kind_dessert
    RecipeCategory.STARTER -> R.string.redesign_kind_starter
    RecipeCategory.SIDE_DISH -> R.string.redesign_kind_side_dish
    RecipeCategory.OTHER -> R.string.redesign_kind_recipe
}

private fun kindFallback(category: RecipeCategory): String = when (category) {
    RecipeCategory.PIZZA -> "Pizza"
    RecipeCategory.DOUGH -> "Dough"
    RecipeCategory.DRINK -> "Drink"
    RecipeCategory.BAKERY -> "Bakery"
    RecipeCategory.FOOD -> "Food"
    RecipeCategory.INGREDIENT -> "Ingredient"
    RecipeCategory.DESSERT -> "Dessert"
    RecipeCategory.STARTER -> "Starter"
    RecipeCategory.SIDE_DISH -> "Side dish"
    RecipeCategory.OTHER -> "Recipe"
}

/** Recipe family label for the search popup rows: "Pizza", "Drink", "Food", "Side dish" ... */
fun recipeKindLabel(recipe: Recipe): String {
    val category = recipeCategory(recipe)
    return LuxStrings.get(kindRes(category)) ?: kindFallback(category)
}

/** Search popup row subtitle: "Pizza · 25 min", "Drink · 5 min · 18+" for alcoholic drinks. */
fun recipePopupMeta(recipe: Recipe): String {
    val type = recipeKindLabel(recipe)
    val time = recipeTime(recipe.cookTimeMinutes)
    return if (recipe.isAlcoholic()) "$type · $time · ${age18()}" else "$type · $time"
}

/** Home row cards show the time only, as in the mockup. */
fun recipeTimeMeta(recipe: Recipe): String = recipeTime(recipe.cookTimeMinutes)

/** "Quick Bake" → "Quick bake", "Easy Options" → "Easy options", "Weekend Picks" → "Weekend picks". */
fun sentenceCase(title: String): String =
    title.lowercase().replaceFirstChar { it.uppercaseChar() }

/**
 * Card title. Home shows names in capitals; the other screens show title case.
 * Preloaded names are stored in capitals, so they are converted; a user name that
 * already has mixed case is left exactly as the user typed it.
 */
fun recipeTitle(name: String, uppercase: Boolean): String {
    if (uppercase) return name.uppercase(Locale.ROOT)
    if (name != name.uppercase(Locale.ROOT)) return name
    return name.split(' ')
        .filter { it.isNotEmpty() }
        .joinToString(" ") { word ->
            word.lowercase(Locale.ROOT).replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
            }
        }
}

enum class RecipeTypeFilter { ALL, PIZZA, DOUGH, FOOD, DRINKS, BAKERY, DESSERT, STARTER, SIDE_DISH }

enum class LevelFilter { ANY, EASY, NORMAL, HARD }

enum class TimeFilter { ANY, UNDER_30, BETWEEN_30_60, OVER_60 }

/** How search results are ordered. BEST_MATCH keeps the relevance order. */
enum class SortFilter { BEST_MATCH, QUICKEST_FIRST, A_Z }

/** The recipes filter popup state: Type, Level, Time, Sort and the section's own Category. */
data class RecipeFilters(
    val type: RecipeTypeFilter = RecipeTypeFilter.ALL,
    val level: LevelFilter = LevelFilter.ANY,
    val time: TimeFilter = TimeFilter.ANY,
    /** Section-only category (Drinks / Bakery old chips); [SECTION_FILTER_ALL] means any. */
    val section: String = SECTION_FILTER_ALL,
    val sort: SortFilter = SortFilter.BEST_MATCH,
) {
    val activeCount: Int
        get() = (if (type != RecipeTypeFilter.ALL) 1 else 0) +
            (if (level != LevelFilter.ANY) 1 else 0) +
            (if (time != TimeFilter.ANY) 1 else 0) +
            (if (section != SECTION_FILTER_ALL) 1 else 0) +
            (if (sort != SortFilter.BEST_MATCH) 1 else 0)

    val isDefault: Boolean get() = activeCount == 0

    fun matchesType(recipe: Recipe): Boolean = when (type) {
        RecipeTypeFilter.ALL -> true
        RecipeTypeFilter.PIZZA -> recipeCategory(recipe) == RecipeCategory.PIZZA
        RecipeTypeFilter.DOUGH -> recipeCategory(recipe) == RecipeCategory.DOUGH
        RecipeTypeFilter.FOOD -> recipeCategory(recipe) == RecipeCategory.FOOD
        RecipeTypeFilter.DRINKS -> recipeCategory(recipe) == RecipeCategory.DRINK
        RecipeTypeFilter.BAKERY -> recipeCategory(recipe) == RecipeCategory.BAKERY
        RecipeTypeFilter.DESSERT -> recipeCategory(recipe) == RecipeCategory.DESSERT
        RecipeTypeFilter.STARTER -> recipeCategory(recipe) == RecipeCategory.STARTER
        RecipeTypeFilter.SIDE_DISH -> recipeCategory(recipe) == RecipeCategory.SIDE_DISH
    }

    fun matchesLevel(difficulty: Difficulty): Boolean = when (level) {
        LevelFilter.ANY -> true
        LevelFilter.EASY -> difficulty == Difficulty.EASY
        LevelFilter.NORMAL -> difficulty == Difficulty.NORMAL
        LevelFilter.HARD -> difficulty == Difficulty.HARD
    }

    fun matchesTime(minutes: Int): Boolean = when (time) {
        TimeFilter.ANY -> true
        TimeFilter.UNDER_30 -> minutes < 30
        TimeFilter.BETWEEN_30_60 -> minutes in 30..60
        TimeFilter.OVER_60 -> minutes > 60
    }

    fun matches(difficulty: Difficulty, cookTimeMinutes: Int): Boolean =
        matchesLevel(difficulty) && matchesTime(cookTimeMinutes)

    fun matches(recipe: Recipe): Boolean =
        matchesType(recipe) && matchesLevel(recipe.difficulty) && matchesTime(recipe.cookTimeMinutes)
}

fun applyLabel(activeCount: Int): String = when (activeCount) {
    0 -> LuxStrings.get(R.string.redesign_filter_apply) ?: "Apply"
    1 -> LuxStrings.get(R.string.redesign_filter_apply_one) ?: "Apply · 1 filter"
    else -> LuxStrings.get(R.string.redesign_filter_apply_many, activeCount)
        ?: "Apply · $activeCount filters"
}

/** Saves the filter popup state across rotation and process death. */
val RecipeFiltersSaver: Saver<RecipeFilters, Any> = listSaver(
    save = { listOf(it.type.name, it.level.name, it.time.name, it.section, it.sort.name) },
    restore = {
        RecipeFilters(
            type = RecipeTypeFilter.valueOf(it[0]),
            level = LevelFilter.valueOf(it[1]),
            time = TimeFilter.valueOf(it[2]),
            section = it.getOrNull(3) ?: SECTION_FILTER_ALL,
            sort = it.getOrNull(4)?.let { name -> SortFilter.entries.firstOrNull { sort -> sort.name == name } }
                ?: SortFilter.BEST_MATCH,
        )
    },
)

/**
 * Applies the chosen sort to a list of recipes. BEST_MATCH keeps the order it is given
 * (relevance order for search results, display order otherwise).
 */
fun sortRecipes(recipes: List<Recipe>, sort: SortFilter): List<Recipe> = when (sort) {
    SortFilter.BEST_MATCH -> recipes
    SortFilter.QUICKEST_FIRST -> recipes.sortedWith(
        compareBy<Recipe> { it.cookTimeMinutes }.then(recipeDisplayOrder),
    )
    SortFilter.A_Z -> recipes.sortedWith(
        PersianCollation.byName<Recipe> { it.name }.then(recipeDisplayOrder),
    )
}

/** Section category value that matches every recipe. */
const val SECTION_FILTER_ALL = "all"

/** The circles on Home. */
enum class HomeCircle(val label: String, @StringRes val labelRes: Int) {
    ALL("All", R.string.redesign_all),
    PIZZA("Pizza", R.string.redesign_filter_pizza),
    BAKERY("Bakery", R.string.redesign_filter_bakery),
    DRINKS("Drinks", R.string.redesign_filter_drinks),
    DESSERTS("Desserts", R.string.redesign_filter_desserts),
    STARTERS("Starters", R.string.redesign_filter_starters),
    SIDE_DISHES("Side dishes", R.string.redesign_filter_side_dishes),
    DOUGH("Dough", R.string.redesign_filter_dough),
}

/** All matches every recipe; the other circles match their category. */
fun HomeCircle.matches(recipe: Recipe): Boolean = when (this) {
    HomeCircle.ALL -> true
    HomeCircle.PIZZA -> recipeCategory(recipe) == RecipeCategory.PIZZA
    HomeCircle.DOUGH -> recipeCategory(recipe) == RecipeCategory.DOUGH
    HomeCircle.BAKERY -> recipeCategory(recipe) == RecipeCategory.BAKERY
    HomeCircle.DRINKS -> recipeCategory(recipe) == RecipeCategory.DRINK
    HomeCircle.DESSERTS -> recipeCategory(recipe) == RecipeCategory.DESSERT
    HomeCircle.STARTERS -> recipeCategory(recipe) == RecipeCategory.STARTER
    HomeCircle.SIDE_DISHES -> recipeCategory(recipe) == RecipeCategory.SIDE_DISH
}

/** The chips on All recipes. */
enum class AllRecipesChip(val label: String, val type: RecipeTypeFilter, @StringRes val labelRes: Int) {
    ALL("All", RecipeTypeFilter.ALL, R.string.redesign_all),
    PIZZA("Pizza", RecipeTypeFilter.PIZZA, R.string.redesign_filter_pizza),
    DOUGH("Dough", RecipeTypeFilter.DOUGH, R.string.redesign_filter_dough),
    DRINKS("Drinks", RecipeTypeFilter.DRINKS, R.string.redesign_filter_drinks),
    BAKERY("Bakery", RecipeTypeFilter.BAKERY, R.string.redesign_filter_bakery),
    DESSERTS("Desserts", RecipeTypeFilter.DESSERT, R.string.redesign_filter_desserts),
    STARTERS("Starters", RecipeTypeFilter.STARTER, R.string.redesign_filter_starters),
    SIDE_DISHES("Side dishes", RecipeTypeFilter.SIDE_DISH, R.string.redesign_filter_side_dishes),
}

fun savedSubtitle(itemCount: Int, categoryCount: Int): String {
    val recipes = LuxStrings.quantity(R.plurals.redesign_saved_subtitle_recipes, itemCount, itemCount)
        ?: if (itemCount == 1) "1 recipe" else "$itemCount recipes"
    val categories = LuxStrings.quantity(R.plurals.redesign_saved_subtitle_categories, categoryCount, categoryCount)
        ?: if (categoryCount == 1) "1 category" else "$categoryCount categories"
    return LuxStrings.get(R.string.redesign_saved_subtitle, recipes, categories) ?: "$recipes in $categories"
}

/** The quote of the day for the Recipes header: one quote per day, the same all day. */
fun dailyQuote(quotes: List<String>, dayOfYear: Int): String =
    if (quotes.isEmpty()) "" else quotes[Math.floorMod(dayOfYear, quotes.size)]

fun recipeCountLabel(count: Int): String =
    LuxStrings.quantity(R.plurals.redesign_recipe_count, count, count)
        ?: if (count == 1) "1 recipe" else "$count recipes"

fun savedCountLabel(count: Int): String =
    LuxStrings.get(R.string.redesign_saved_count, count)
        ?: if (count == 1) "1 saved" else "$count saved"
