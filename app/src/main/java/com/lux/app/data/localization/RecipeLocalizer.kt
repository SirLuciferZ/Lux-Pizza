package com.lux.app.data.localization

import android.content.Context
import android.util.Log
import com.lux.app.R
import com.lux.app.core.locale.LuxLanguage
import com.lux.app.core.locale.LuxStrings
import com.lux.app.domain.model.BakeInstruction
import com.lux.app.domain.model.BakeryIngredient
import com.lux.app.domain.model.BakeryOven
import com.lux.app.domain.model.BakeryRecipe
import com.lux.app.domain.model.Category
import com.lux.app.domain.model.DishRecipe
import com.lux.app.domain.model.DoughFormula
import com.lux.app.domain.model.DoughRecipe
import com.lux.app.domain.model.DrinkIngredient
import com.lux.app.domain.model.DrinkRecipe
import com.lux.app.domain.model.ExtraIngredient
import com.lux.app.domain.model.FermentationPlan
import com.lux.app.domain.model.FlourPart
import com.lux.app.domain.model.IngredientAmount
import com.lux.app.domain.model.PizzaRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeIngredientLine
import com.lux.app.domain.model.RecipeStep
import com.lux.app.domain.model.SauceRecipe
import com.lux.app.domain.model.Topping
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json

/**
 * Persian recipe content. `assets/translations/recipes_fa.json` maps every English recipe text
 * (names, descriptions, tips, ingredients, steps, notes, storage, shelf, glass, garnish...) to its
 * Persian translation. Preloaded recipes are translated on the way to the screens; user-created
 * recipes, amounts, ids, images and timers stay exactly as they are.
 */
@Singleton
class RecipeLocalizer @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dictionary: Map<String, String> by lazy { load() }

    private fun load(): Map<String, String> = runCatching {
        val text = context.assets.open(DICTIONARY_FILE).bufferedReader().use { it.readText() }
        Json.decodeFromString<Map<String, String>>(text)
    }.onFailure { Log.e(TAG, "$DICTIONARY_FILE could not be read", it) }.getOrDefault(emptyMap())

    val hasTranslations: Boolean get() = dictionary.isNotEmpty()

    /** Reads the dictionary off the main thread so the first Persian screen does not wait for it. */
    fun warmUp() {
        dictionary
    }

    /** Translation of a required text; the English text stays when there is no entry. */
    private fun tr(value: String): String = if (value.isBlank()) value else dictionary[value] ?: value

    /** Translation of an optional text; null stays null. */
    fun text(value: String?): String? = value?.let(::tr)

    /** The built-in "Pizza Dough" category keeps its stored name; only the shown name follows the language. */
    fun localizeCategory(category: Category, language: LuxLanguage): Category {
        if (language != LuxLanguage.PERSIAN || !category.isBuiltIn) return category
        val name = LuxStrings.get(R.string.redesign_builtin_pizza_dough) ?: context.getString(R.string.redesign_builtin_pizza_dough)
        return category.copy(name = name)
    }

    fun localize(recipe: Recipe, language: LuxLanguage): Recipe {
        if (language != LuxLanguage.PERSIAN || !recipe.isPreloaded || dictionary.isEmpty()) return recipe
        return recipe.copy(
            name = tr(recipe.name),
            description = text(recipe.description),
            tips = text(recipe.tips),
            dough = recipe.dough?.localized(),
            pizza = recipe.pizza?.localized(),
            drink = recipe.drink?.localized(),
            bakery = recipe.bakery?.localized(),
            dish = recipe.dish?.localized(),
        )
    }

    private fun DoughRecipe.localized(): DoughRecipe = copy(
        formula = formula.localized(),
        glutenFreeFormula = glutenFreeFormula?.localized(),
        steps = steps.localized(),
    )

    private fun DoughFormula.localized(): DoughFormula = copy(
        flours = flours.map { FlourPart(name = tr(it.name), percentOfTotalFlour = it.percentOfTotalFlour) },
        extras = extras.map { ExtraIngredient(name = tr(it.name), bakerPercent = it.bakerPercent) },
        fermentation = fermentation?.localized(),
    )

    private fun FermentationPlan.localized(): FermentationPlan = copy(note = text(note))

    private fun PizzaRecipe.localized(): PizzaRecipe = copy(
        sauce = sauce?.localized(),
        toppings = toppings.map { it.localized() },
        assemblySteps = assemblySteps.localized(),
        baking = baking.localized(),
    )

    private fun SauceRecipe.localized(): SauceRecipe = copy(
        name = tr(name),
        ingredients = ingredients.map { it.localized() },
        steps = steps.localized(),
    )

    private fun IngredientAmount.localized(): IngredientAmount = copy(
        name = tr(name),
        note = text(note),
    )

    private fun Topping.localized(): Topping = copy(
        name = tr(name),
        preparation = text(preparation),
    )

    private fun BakeInstruction.localized(): BakeInstruction = copy(
        surface = text(surface),
        notes = text(notes),
    )

    private fun DrinkRecipe.localized(): DrinkRecipe = copy(
        ingredients = ingredients.map { it.localized() },
        glassType = tr(glassType),
        garnish = tr(garnish),
        steps = steps.localized(),
    )

    private fun DrinkIngredient.localized(): DrinkIngredient = copy(
        name = tr(name),
        group = text(group),
    )

    private fun BakeryRecipe.localized(): BakeryRecipe = copy(
        ingredients = ingredients.map { it.localized() },
        oven = oven.localized(),
        storage = text(storage),
        steps = steps.localized(),
    )

    private fun BakeryIngredient.localized(): BakeryIngredient = copy(
        name = tr(name),
        group = text(group),
    )

    private fun BakeryOven.localized(): BakeryOven = copy(
        shelf = tr(shelf),
        notes = text(notes),
    )

    private fun DishRecipe.localized(): DishRecipe = copy(
        ingredients = ingredients.map { RecipeIngredientLine(name = tr(it.name), amount = it.amount, unit = it.unit) },
        steps = steps.localized(),
    )

    private fun List<RecipeStep>.localized(): List<RecipeStep> = map { it.copy(text = tr(it.text)) }

    private companion object {
        const val TAG = "RecipeLocalizer"
        const val DICTIONARY_FILE = "translations/recipes_fa.json"
    }
}
