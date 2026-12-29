package com.lux.app.data.local.seed

import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.DishRecipe
import com.lux.app.domain.model.OvenSettings
import com.lux.app.domain.model.OvenSurface
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeIngredientLine
import com.lux.app.domain.model.RecipeIngredientUnit
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.RecipeMeal
import com.lux.app.domain.model.RecipeSection
import com.lux.app.domain.model.RecipeSectionIds
import com.lux.app.domain.model.RecipeStep
import com.lux.app.domain.model.SeedFile
import com.lux.app.domain.model.UserDough
import com.lux.app.domain.model.UserDoughMode
import com.lux.app.domain.model.UserDoughRecipeData
import com.lux.app.domain.model.UserFoodData
import com.lux.app.domain.model.UserIngredientData
import com.lux.app.domain.model.UserRecipeData
import com.lux.app.domain.model.UserRecipeStep
import com.lux.app.domain.model.UserRecipeType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class PreloadedIngredientConfig(
    val name: String,
    val amount: Double,
    val unit: RecipeIngredientUnit = RecipeIngredientUnit.GRAM,
)

@Serializable
data class PreloadedStepConfig(
    val text: String,
    val timerMinutes: Int? = null,
)

@Serializable
data class PreloadedOvenConfig(
    val tempC: Int = 260,
    val preheatMinutes: Int = 45,
    val surface: OvenSurface = OvenSurface.STONE,
)

@Serializable
data class PreloadedDoughConfig(
    val mode: UserDoughMode = UserDoughMode.DOUGH_MAKER,
    val balls: Int = 4,
    val ballWeightG: Int = 250,
    val rows: List<PreloadedIngredientConfig> = emptyList(),
)

@Serializable
data class FoodRecipesConfig(
    val version: Int = 1,
    val section: RecipeSection? = null,
    val recipes: List<FoodRecipeConfig> = emptyList(),
)

@Serializable
data class FoodRecipeConfig(
    val id: String,
    val name: String,
    val description: String? = null,
    val imageRef: String = "placeholder://food",
    val heroImageRef: String? = null,
    val difficulty: Difficulty = Difficulty.EASY,
    val prepMinutes: Int = 0,
    val cookMinutes: Int = 0,
    val tips: String? = null,
    val sortOrder: Int = 0,
    val heroRank: Int? = null,
    val sectionIds: Set<String> = emptySet(),
    val meal: RecipeMeal = RecipeMeal.MAIN,
    val servings: Int = 4,
    val ingredients: List<PreloadedIngredientConfig> = emptyList(),
    val dough: PreloadedDoughConfig? = null,
    val oven: PreloadedOvenConfig? = null,
    val steps: List<PreloadedStepConfig> = emptyList(),
)

@Serializable
data class DoughRecipesConfig(
    val version: Int = 1,
    val section: RecipeSection? = null,
    val recipes: List<DoughRecipeConfig> = emptyList(),
)

@Serializable
data class DoughRecipeConfig(
    val id: String,
    val name: String,
    val description: String? = null,
    val imageRef: String = "placeholder://dough",
    val heroImageRef: String? = null,
    val difficulty: Difficulty = Difficulty.EASY,
    val prepMinutes: Int = 0,
    val restMinutes: Int = 0,
    val tips: String? = null,
    val sortOrder: Int = 0,
    val heroRank: Int? = null,
    val sectionIds: Set<String> = emptySet(),
    val balls: Int = 3,
    val ballWeightG: Int = 480,
    val ingredients: List<PreloadedIngredientConfig> = emptyList(),
    val oven: PreloadedOvenConfig? = null,
    val steps: List<PreloadedStepConfig> = emptyList(),
)

@Serializable
data class IngredientRecipesConfig(
    val version: Int = 1,
    val section: RecipeSection? = null,
    val recipes: List<IngredientRecipeConfig> = emptyList(),
)

@Serializable
data class IngredientRecipeConfig(
    val id: String,
    val name: String,
    val description: String? = null,
    val imageRef: String = "placeholder://ingredient",
    val heroImageRef: String? = null,
    val difficulty: Difficulty = Difficulty.EASY,
    val prepMinutes: Int = 0,
    val cookMinutes: Int = 0,
    val tips: String? = null,
    val sortOrder: Int = 0,
    val heroRank: Int? = null,
    val sectionIds: Set<String> = emptySet(),
    val amountG: Int = 450,
    val ingredients: List<PreloadedIngredientConfig> = emptyList(),
    val storage: String = "",
    val steps: List<PreloadedStepConfig> = emptyList(),
)

@Serializable
data class DishRecipesConfig(
    val version: Int = 1,
    val section: RecipeSection? = null,
    val recipes: List<DishRecipeConfig> = emptyList(),
)

@Serializable
data class DishRecipeConfig(
    val id: String,
    val name: String,
    val description: String? = null,
    val imageRef: String = "placeholder://dish",
    val heroImageRef: String? = null,
    val difficulty: Difficulty = Difficulty.EASY,
    val prepMinutes: Int = 0,
    val cookMinutes: Int = 0,
    val tips: String? = null,
    val sortOrder: Int = 0,
    val heroRank: Int? = null,
    val sectionIds: Set<String> = emptySet(),
    val servings: Int = 4,
    val ingredients: List<PreloadedIngredientConfig> = emptyList(),
    val oven: PreloadedOvenConfig? = null,
    val steps: List<PreloadedStepConfig> = emptyList(),
)

@Serializable
data class PizzaRecipesConfig(
    val version: Int = 1,
    val section: RecipeSection? = null,
    val recipes: List<Recipe> = emptyList(),
)

@Serializable
data class DrinkRecipesConfig(
    val version: Int = 1,
    val section: RecipeSection? = null,
    val recipes: List<Recipe> = emptyList(),
)

@Serializable
data class BakeryRecipesConfig(
    val version: Int = 1,
    val section: RecipeSection? = null,
    val recipes: List<Recipe> = emptyList(),
)

data class PreloadedMergeResult(
    val seed: SeedFile,
    val warnings: List<String> = emptyList(),
)

object PreloadedRecipeConfigs {
    const val PIZZA_CONFIG_FILE = "preloaded/pizza_recipes.json"
    const val DRINK_CONFIG_FILE = "preloaded/drink_recipes.json"
    const val BAKERY_CONFIG_FILE = "preloaded/bakery_recipes.json"
    const val FOOD_CONFIG_FILE = "preloaded/food_recipes.json"
    const val DOUGH_CONFIG_FILE = "preloaded/dough_recipes.json"
    const val INGREDIENT_CONFIG_FILE = "preloaded/ingredient_recipes.json"
    const val DESSERT_CONFIG_FILE = "preloaded/dessert_recipes.json"
    const val STARTER_CONFIG_FILE = "preloaded/starter_recipes.json"
    const val SIDE_DISH_CONFIG_FILE = "preloaded/side_dish_recipes.json"

    val json = Json { ignoreUnknownKeys = true }

    val defaultDrinkSection = RecipeSection(
        id = RecipeSectionIds.DRINKS,
        titleKey = "section_drinks",
        sortOrder = 5,
        showOnHome = false,
        showOnRecipes = true,
    )

    val defaultBakerySection = RecipeSection(
        id = RecipeSectionIds.BAKERY,
        titleKey = "section_bakery",
        sortOrder = 6,
        showOnHome = false,
        showOnRecipes = true,
    )

    val defaultFoodSection = RecipeSection(
        id = RecipeSectionIds.FOOD,
        titleKey = "section_food",
        sortOrder = 7,
        showOnHome = false,
        showOnRecipes = true,
    )

    val defaultDoughSection = RecipeSection(
        id = RecipeSectionIds.DOUGH,
        titleKey = "section_dough",
        sortOrder = 8,
        showOnHome = false,
        showOnRecipes = true,
    )

    val defaultIngredientSection = RecipeSection(
        id = RecipeSectionIds.INGREDIENTS,
        titleKey = "section_ingredients",
        sortOrder = 9,
        showOnHome = false,
        showOnRecipes = true,
    )

    val defaultDessertSection = RecipeSection(
        id = RecipeSectionIds.DESSERTS,
        titleKey = "section_desserts",
        sortOrder = 10,
        showOnHome = false,
        showOnRecipes = true,
    )

    val defaultStarterSection = RecipeSection(
        id = RecipeSectionIds.STARTERS,
        titleKey = "section_starters",
        sortOrder = 11,
        showOnHome = false,
        showOnRecipes = true,
    )

    val defaultSideDishSection = RecipeSection(
        id = RecipeSectionIds.SIDE_DISHES,
        titleKey = "section_side_dishes",
        sortOrder = 12,
        showOnHome = false,
        showOnRecipes = true,
    )

    fun parsePizza(text: String): PizzaRecipesConfig = json.decodeFromString(text)

    fun parseDrink(text: String): DrinkRecipesConfig = json.decodeFromString(text)

    fun parseBakery(text: String): BakeryRecipesConfig = json.decodeFromString(text)

    fun parseFood(text: String): FoodRecipesConfig = json.decodeFromString(text)

    fun parseDough(text: String): DoughRecipesConfig = json.decodeFromString(text)

    fun parseIngredient(text: String): IngredientRecipesConfig = json.decodeFromString(text)

    fun parseDessert(text: String): DishRecipesConfig = json.decodeFromString(text)

    fun parseStarter(text: String): DishRecipesConfig = json.decodeFromString(text)

    fun parseSideDish(text: String): DishRecipesConfig = json.decodeFromString(text)

    fun merge(
        main: SeedFile,
        pizza: PizzaRecipesConfig? = null,
        drink: DrinkRecipesConfig? = null,
        bakery: BakeryRecipesConfig? = null,
        food: FoodRecipesConfig? = null,
        dough: DoughRecipesConfig? = null,
        ingredient: IngredientRecipesConfig? = null,
        dessert: DishRecipesConfig? = null,
        starter: DishRecipesConfig? = null,
        sideDish: DishRecipesConfig? = null,
        version: Int = main.version,
    ): PreloadedMergeResult {
        val warnings = mutableListOf<String>()
        val usedIds = main.recipes.map { it.id }.toMutableSet()
        val sections = main.sections.toMutableList()
        val recipes = main.recipes.toMutableList()

        fun addSectionIfNeeded(section: RecipeSection) {
            if (sections.none { it.id == section.id }) sections += section
        }

        fun addRecipes(
            label: String,
            section: RecipeSection?,
            mapped: List<Recipe>,
            validate: (Recipe) -> String? = { null },
        ) {
            val accepted = mutableListOf<Recipe>()
            mapped.forEach { recipe ->
                val invalidReason = validate(recipe)
                when {
                    recipe.id.isBlank() || recipe.name.isBlank() -> {
                        warnings += "$label: skipped a recipe with a blank id or name"
                    }
                    invalidReason != null -> {
                        warnings += "$label: skipped '${recipe.id}': $invalidReason"
                    }
                    !usedIds.add(recipe.id) -> {
                        warnings += "$label: skipped duplicate recipe id '${recipe.id}'"
                    }
                    else -> {
                        accepted += if (section != null) {
                            recipe.copy(sectionIds = recipe.sectionIds + section.id)
                        } else {
                            recipe
                        }
                    }
                }
            }
            if (accepted.isNotEmpty()) {
                if (section != null) addSectionIfNeeded(section)
                recipes += accepted
            }
        }

        if (pizza != null) {
            addRecipes(
                label = "pizza_recipes.json",
                section = pizza.section,
                mapped = pizza.recipes.map { it.asPreloaded(RecipeKind.PIZZA) },
                validate = { recipe ->
                    if (recipe.dough == null || recipe.pizza == null) {
                        "missing dough or pizza payload"
                    } else {
                        null
                    }
                },
            )
        }
        if (drink != null) {
            addRecipes(
                label = "drink_recipes.json",
                section = drink.section ?: defaultDrinkSection,
                mapped = drink.recipes.map { it.asPreloaded(RecipeKind.DRINK) },
                validate = { recipe ->
                    if (recipe.drink == null) "missing drink payload" else null
                },
            )
        }
        if (bakery != null) {
            addRecipes(
                label = "bakery_recipes.json",
                section = bakery.section ?: defaultBakerySection,
                mapped = bakery.recipes.map { it.asPreloaded(RecipeKind.BAKERY) },
                validate = { recipe ->
                    if (recipe.bakery == null) "missing bakery payload" else null
                },
            )
        }
        if (food != null) {
            addRecipes(
                label = "food_recipes.json",
                section = food.section ?: defaultFoodSection,
                mapped = food.recipes.map { it.toRecipe() },
            )
        }
        if (dough != null) {
            addRecipes(
                label = "dough_recipes.json",
                section = dough.section ?: defaultDoughSection,
                mapped = dough.recipes.map { it.toRecipe() },
            )
        }
        if (ingredient != null) {
            addRecipes(
                label = "ingredient_recipes.json",
                section = ingredient.section ?: defaultIngredientSection,
                mapped = ingredient.recipes.map { it.toRecipe() },
            )
        }
        if (dessert != null) {
            addRecipes(
                label = "dessert_recipes.json",
                section = dessert.section ?: defaultDessertSection,
                mapped = dessert.recipes.map { it.toRecipe(RecipeKind.DESSERT) },
            )
        }
        if (starter != null) {
            addRecipes(
                label = "starter_recipes.json",
                section = starter.section ?: defaultStarterSection,
                mapped = starter.recipes.map { it.toRecipe(RecipeKind.STARTER) },
            )
        }
        if (sideDish != null) {
            addRecipes(
                label = "side_dish_recipes.json",
                section = sideDish.section ?: defaultSideDishSection,
                mapped = sideDish.recipes.map { it.toRecipe(RecipeKind.SIDE_DISH) },
            )
        }

        return PreloadedMergeResult(
            seed = SeedFile(version = version, sections = sections, recipes = recipes),
            warnings = warnings,
        )
    }

    private fun Recipe.asPreloaded(kind: RecipeKind): Recipe = when (kind) {
        RecipeKind.PIZZA -> copy(
            kind = kind,
            isPreloaded = true,
            isUserCreated = false,
            userRecipe = null,
            drink = null,
            bakery = null,
        )
        RecipeKind.DRINK -> copy(
            kind = kind,
            isPreloaded = true,
            isUserCreated = false,
            userRecipe = null,
            dough = null,
            pizza = null,
            bakery = null,
        )
        RecipeKind.BAKERY -> copy(
            kind = kind,
            isPreloaded = true,
            isUserCreated = false,
            userRecipe = null,
            dough = null,
            pizza = null,
            drink = null,
        )
        else -> copy(kind = kind, isPreloaded = true, isUserCreated = false)
    }

    private fun FoodRecipeConfig.toRecipe(): Recipe {
        val lines = ingredients.mapNotNull { it.toLineOrNull() }
        val userSteps = steps.mapNotNull { it.toUserStepOrNull() }
        val doughConfig = dough
        val userDough = UserDough(
            mode = doughConfig?.mode ?: UserDoughMode.DOUGH_MAKER,
            balls = doughConfig?.balls ?: 4,
            ballWeightG = doughConfig?.ballWeightG ?: 250,
            rows = doughConfig?.rows?.mapNotNull { it.toLineOrNull() }.orEmpty(),
        )
        return Recipe(
            id = id.trim(),
            kind = RecipeKind.FOOD,
            name = name.trim(),
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            imageRef = imageRef,
            heroImageRef = heroImageRef,
            difficulty = difficulty,
            cookTimeMinutes = prepMinutes + cookMinutes,
            sectionIds = sectionIds,
            isPreloaded = true,
            isUserCreated = false,
            sortOrder = sortOrder,
            heroRank = heroRank,
            prepMinutes = prepMinutes,
            tips = tips?.trim()?.takeIf { it.isNotEmpty() },
            userRecipe = UserRecipeData(
                type = UserRecipeType.FOOD,
                secondMinutes = cookMinutes,
                steps = userSteps,
                food = UserFoodData(
                    meal = meal,
                    servings = servings,
                    ingredients = lines,
                    addDough = doughConfig != null,
                    dough = userDough,
                    addOven = oven != null,
                    oven = oven?.toOvenSettings() ?: OvenSettings(),
                ),
            ),
        )
    }

    private fun DoughRecipeConfig.toRecipe(): Recipe {
        val lines = ingredients.mapNotNull { it.toLineOrNull() }
        val userSteps = steps.mapNotNull { it.toUserStepOrNull() }
        return Recipe(
            id = id.trim(),
            kind = RecipeKind.DOUGH,
            name = name.trim(),
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            imageRef = imageRef,
            heroImageRef = heroImageRef,
            difficulty = difficulty,
            cookTimeMinutes = prepMinutes + restMinutes,
            sectionIds = sectionIds,
            isPreloaded = true,
            isUserCreated = false,
            sortOrder = sortOrder,
            heroRank = heroRank,
            prepMinutes = prepMinutes,
            tips = tips?.trim()?.takeIf { it.isNotEmpty() },
            userRecipe = UserRecipeData(
                type = UserRecipeType.DOUGH,
                secondMinutes = restMinutes,
                steps = userSteps,
                dough = UserDoughRecipeData(
                    balls = balls,
                    ballWeightG = ballWeightG,
                    ingredients = lines,
                    addOven = oven != null,
                    oven = oven?.toOvenSettings() ?: OvenSettings(),
                ),
            ),
        )
    }

    private fun IngredientRecipeConfig.toRecipe(): Recipe {
        val lines = ingredients.mapNotNull { it.toLineOrNull() }
        val userSteps = steps.mapNotNull { it.toUserStepOrNull() }
        return Recipe(
            id = id.trim(),
            kind = RecipeKind.INGREDIENT,
            name = name.trim(),
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            imageRef = imageRef,
            heroImageRef = heroImageRef,
            difficulty = difficulty,
            cookTimeMinutes = prepMinutes + cookMinutes,
            sectionIds = sectionIds,
            isPreloaded = true,
            isUserCreated = false,
            sortOrder = sortOrder,
            heroRank = heroRank,
            prepMinutes = prepMinutes,
            tips = tips?.trim()?.takeIf { it.isNotEmpty() },
            userRecipe = UserRecipeData(
                type = UserRecipeType.INGREDIENT,
                secondMinutes = cookMinutes,
                steps = userSteps,
                ingredient = UserIngredientData(
                    amountG = amountG,
                    ingredients = lines,
                    storage = storage.trim(),
                ),
            ),
        )
    }

    private fun DishRecipeConfig.toRecipe(kind: RecipeKind): Recipe = Recipe(
        id = id.trim(),
        kind = kind,
        name = name.trim(),
        description = description?.trim()?.takeIf { it.isNotEmpty() },
        imageRef = imageRef,
        heroImageRef = heroImageRef,
        difficulty = difficulty,
        cookTimeMinutes = prepMinutes + cookMinutes,
        sectionIds = sectionIds,
        isPreloaded = true,
        isUserCreated = false,
        sortOrder = sortOrder,
        heroRank = heroRank,
        prepMinutes = prepMinutes,
        tips = tips?.trim()?.takeIf { it.isNotEmpty() },
        dish = DishRecipe(
            servings = servings.coerceAtLeast(1),
            ingredients = ingredients.mapNotNull { it.toLineOrNull() },
            steps = steps.mapNotNull { it.toRecipeStepOrNull() }
                .mapIndexed { index, step -> step.copy(order = index + 1) },
            oven = oven?.toOvenSettings(),
        ),
    )

    private fun PreloadedStepConfig.toRecipeStepOrNull(): RecipeStep? =
        text.trim().takeIf { it.isNotEmpty() }?.let { clean ->
            RecipeStep(order = 0, text = clean, timerSeconds = timerMinutes?.takeIf { it > 0 }?.times(60))
        }

    private fun PreloadedIngredientConfig.toLineOrNull(): RecipeIngredientLine? =
        name.trim().takeIf { it.isNotEmpty() }?.let { cleanName ->
            RecipeIngredientLine(name = cleanName, amount = amount, unit = unit)
        }

    private fun PreloadedStepConfig.toUserStepOrNull(): UserRecipeStep? =
        text.trim().takeIf { it.isNotEmpty() }?.let { cleanText ->
            UserRecipeStep(text = cleanText, timerMinutes = timerMinutes?.takeIf { it > 0 })
        }

    private fun PreloadedOvenConfig.toOvenSettings(): OvenSettings = OvenSettings(
        tempC = tempC,
        preheatMinutes = preheatMinutes,
        surface = surface,
    )
}
