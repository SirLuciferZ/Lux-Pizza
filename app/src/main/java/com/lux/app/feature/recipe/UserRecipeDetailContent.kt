package com.lux.app.feature.recipe

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.dough.DoughLimits
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.dough.DoughUnits
import com.lux.app.domain.model.OvenSettings
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeIngredientLine
import com.lux.app.domain.model.RecipeMeal
import com.lux.app.domain.model.UserDoughMode
import com.lux.app.domain.model.UserDough
import com.lux.app.domain.model.UserFoodData
import com.lux.app.domain.model.UserRecipeData
import com.lux.app.domain.model.UserRecipeType
import com.lux.app.domain.recipe.DoughAmountKey
import com.lux.app.domain.recipe.UserRecipeCalculator
import com.lux.app.feature.components.RecipeSection
import com.lux.app.feature.components.RecipeSectionUi
import com.lux.app.feature.doughmaker.DoughFormat
import com.lux.app.feature.doughmaker.DoughSlider
import com.lux.app.feature.doughmaker.DoughStylePills
import com.lux.app.feature.doughmaker.RollingText
import com.lux.app.feature.newrecipe.ballsLineText
import com.lux.app.feature.newrecipe.mealLabel
import com.lux.app.feature.newrecipe.surfaceLabel
import java.util.Locale
import kotlin.math.pow

/**
 * Recipe page body for a user-created recipe. The shared photo header, stats row, description,
 * tips card with notes and related section stay the same as on built-in recipe pages.
 * Pizzas stay interactive (pizza count, size, thickness, DOUGH / PIZZA switch); Food, Dough
 * and Ingredient pages show their saved ingredients, steps, oven and storage.
 */
@Composable
fun UserRecipeDetailContent(
    recipe: Recipe,
    user: UserRecipeData,
    related: List<Recipe>,
    note: String?,
    animationsEnabled: Boolean,
    onOpenRecipe: (String) -> Unit,
    onOpenRecipes: () -> Unit,
    onOpenRelated: () -> Unit,
    onAddNote: () -> Unit,
    onEditNote: () -> Unit,
    onRemoveNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val appSettings = LocalAppSettings.current
    val unitSystem = appSettings.unitSystem
    val temperatureSystem = appSettings.temperatureSystem
    val lengthUnit = appSettings.lengthUnit
    val prepMinutes = recipe.prepMinutes ?: 0
    val secondLabelRes = when (user.type) {
        UserRecipeType.PIZZA -> R.string.recipe_bake_label
        UserRecipeType.FOOD -> R.string.recipe_cook_label
        UserRecipeType.DOUGH -> R.string.recipe_rest_label
        UserRecipeType.INGREDIENT -> R.string.recipe_cook_label
        UserRecipeType.DRINK -> R.string.recipe_prep_label
        UserRecipeType.BAKERY -> R.string.recipe_bake_label
    }

    var checkedKeys by rememberSaveable(recipe.id) { mutableStateOf(ArrayList<String>()) }
    val checked = checkedKeys.toSet()
    val toggleCheck: (String) -> Unit = { key ->
        val next = ArrayList(checkedKeys)
        if (!next.remove(key)) next.add(key)
        checkedKeys = next
    }

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LuxDimens.recipeContentHorizontal),
        ) {
            if (!recipe.description.isNullOrBlank()) {
                Text(
                    text = recipe.description.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.mutedText,
                    modifier = Modifier.padding(top = LuxDimens.recipeContentTop),
                )
            }
            RecipeStatsRow(
                difficulty = recipe.difficulty,
                middleLabel = stringResource(R.string.recipe_prep_label),
                middleMinutes = prepMinutes,
                endLabel = stringResource(secondLabelRes),
                endMinutes = user.secondMinutes,
                animationsEnabled = animationsEnabled,
                modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
            )
            Spacer(modifier = Modifier.height(LuxDimens.recipeStatsDividerTop))
            RecipeDivider()

            when (user.type) {
                UserRecipeType.PIZZA -> UserPizzaBody(
                    recipeId = recipe.id,
                    user = user,
                    checked = checked,
                    onToggle = toggleCheck,
                    animationsEnabled = animationsEnabled,
                    temperatureSystem = temperatureSystem,
                    lengthUnit = lengthUnit,
                )
                UserRecipeType.FOOD -> UserFoodBody(
                    recipeId = recipe.id,
                    user = user,
                    checked = checked,
                    onToggle = toggleCheck,
                    temperatureSystem = temperatureSystem,
                )
                UserRecipeType.DOUGH -> UserDoughBody(
                    recipeId = recipe.id,
                    user = user,
                    checked = checked,
                    onToggle = toggleCheck,
                    temperatureSystem = temperatureSystem,
                )
                UserRecipeType.INGREDIENT -> UserIngredientBody(
                    recipeId = recipe.id,
                    user = user,
                    checked = checked,
                    onToggle = toggleCheck,
                    temperatureSystem = temperatureSystem,
                )
                UserRecipeType.DRINK, UserRecipeType.BAKERY -> Unit
            }

            val tips = recipe.tips
            RecipeInfoCard(
                title = stringResource(R.string.recipe_tips_title),
                modifier = Modifier.padding(top = LuxDimens.recipeCardGap),
            ) {
                if (!tips.isNullOrBlank()) {
                    Text(
                        text = RecipeFormat.convertTemperatures(context, tips, temperatureSystem)
                            .uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.cardContent,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                RecipeNoteSection(
                    note = note,
                    onAdd = onAddNote,
                    onEdit = onEditNote,
                    onRemove = onRemoveNote,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (related.isNotEmpty()) {
            RecipeSection(
                section = RecipeSectionUi(
                    id = "related_${recipe.id}",
                    titleKey = "recipe_you_might_also_like",
                    recipes = related,
                ),
                animationsEnabled = animationsEnabled,
                onMoreClick = onOpenRelated,
                onRecipeClick = onOpenRecipe,
                horizontalInset = LuxDimens.recipeContentHorizontal,
                modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

// ---- Pizza ----

@Composable
private fun UserPizzaBody(
    recipeId: String,
    user: UserRecipeData,
    checked: Set<String>,
    onToggle: (String) -> Unit,
    animationsEnabled: Boolean,
    temperatureSystem: com.lux.app.domain.model.UnitSystem,
    lengthUnit: com.lux.app.domain.dough.LengthUnit,
) {
    val context = LocalContext.current
    val appSettings = LocalAppSettings.current
    val unitSystem = appSettings.unitSystem
    val colors = LuxTheme.colors
    val savedPizza = user.pizza
    val savedDough = savedPizza?.dough ?: UserDough()
    val doughMaker = savedDough.mode == UserDoughMode.DOUGH_MAKER
    val savedCount = savedDough.pizzas.coerceIn(1, DoughLimits.COUNT_MAX)
    val savedSize = savedDough.sizeInches.coerceIn(DoughLimits.SIZE_MIN_INCHES, DoughLimits.SIZE_MAX_INCHES)

    var count by rememberSaveable(recipeId) { mutableIntStateOf(savedCount) }
    var sizeInches by rememberSaveable(recipeId) { mutableIntStateOf(savedSize) }
    var styleName by rememberSaveable(recipeId) { mutableStateOf(savedDough.style.name) }
    val style = remember(styleName) {
        runCatching { DoughStyle.valueOf(styleName) }.getOrDefault(DoughStyle.REGULAR)
    }

    val scale = (count / savedCount.toDouble()) *
        (sizeInches / savedSize.toDouble()).pow(2)
    val sauceRows = savedPizza?.sauce.orEmpty().map { line ->
        line to RecipeFormat.recipeLineAmountText(context, line.amount * scale, line.unit, unitSystem)
    }
    val cheeseRows = savedPizza?.cheese.orEmpty().map { line ->
        line to RecipeFormat.recipeLineAmountText(context, line.amount * scale, line.unit, unitSystem)
    }
    val toppingRows = savedPizza?.toppings.orEmpty().map { line ->
        line to RecipeFormat.recipeLineAmountText(context, line.amount * scale, line.unit, unitSystem)
    }
    val hasPizza = sauceRows.isNotEmpty() || cheeseRows.isNotEmpty() || toppingRows.isNotEmpty()

    val doughRows: List<Pair<String, String>> = if (doughMaker) {
        doughAmountRows(
            context = context,
            amounts = UserRecipeCalculator.pizzaDoughAmounts(count, sizeInches, style),
            unitSystem = unitSystem,
        )
    } else {
        savedDough.rows.map { line ->
            line.name to RecipeFormat.recipeLineAmountText(context, line.amount, line.unit, unitSystem)
        }
    }
    val hasDough = doughRows.isNotEmpty()
    var doughMode by rememberSaveable(recipeId) { mutableStateOf(!hasPizza && hasDough) }
    val showDough = doughMode && hasDough
    val showSliders = doughMaker || hasPizza
    val sizeText = DoughFormat.formatPizzaSize(context, sizeInches, lengthUnit)
    val sliderLabelStyle = MaterialTheme.typography.bodyMedium.copy(letterSpacing = 0.5.sp)

    if (showSliders) {
        Column(
            modifier = Modifier
                .padding(top = 10.dp)
                .padding(horizontal = LuxDimens.recipeSliderExtraInset),
        ) {
            val pizzasCd = stringResource(R.string.dough_slider_pizzas_cd)
            val pizzasState = pluralStringResource(
                R.plurals.dough_slider_pizzas_state,
                count,
                count,
                count - DoughLimits.COUNT_MIN + 1,
                DoughLimits.COUNT_MAX - DoughLimits.COUNT_MIN + 1,
            )
            DoughSlider(
                value = count,
                range = DoughLimits.COUNT_MIN..DoughLimits.COUNT_MAX,
                onValueChange = { count = it },
                label = pizzasCd,
                contentDescription = pizzasCd,
                stateDescription = pizzasState,
            )
            RollingText(
                text = stringResource(R.string.recipe_pizzas_label, count)
                    .uppercase(Locale.getDefault()),
                style = sliderLabelStyle,
                color = colors.topBarContent,
                enabled = animationsEnabled,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(LuxDimens.doughSliderBlockGap))
            val sizeCd = stringResource(R.string.dough_slider_size_cd)
            val sizeState = stringResource(
                R.string.dough_slider_size_state,
                sizeText,
                sizeInches - DoughLimits.SIZE_MIN_INCHES + 1,
                DoughLimits.SIZE_MAX_INCHES - DoughLimits.SIZE_MIN_INCHES + 1,
            )
            DoughSlider(
                value = sizeInches,
                range = DoughLimits.SIZE_MIN_INCHES..DoughLimits.SIZE_MAX_INCHES,
                onValueChange = { sizeInches = it },
                label = sizeCd,
                contentDescription = sizeCd,
                stateDescription = sizeState,
            )
            RollingText(
                text = stringResource(R.string.recipe_size_label, sizeText)
                    .uppercase(Locale.getDefault()),
                style = sliderLabelStyle,
                color = colors.topBarContent,
                enabled = animationsEnabled,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (doughMaker) {
        DoughStylePills(
            selected = style,
            onSelect = { styleName = it.name },
            modifier = Modifier.padding(top = LuxDimens.recipePillsTop),
        )
    }

    if (hasDough && hasPizza) {
        RecipeModePills(
            isDoughSelected = doughMode,
            onSelect = { doughMode = it },
            animationsEnabled = animationsEnabled,
            modifier = Modifier.padding(top = 14.dp),
        )
    }

    Crossfade(
        targetState = showDough || !hasPizza,
        animationSpec = tween(durationMillis = if (animationsEnabled) 240 else 0),
        label = "userPizzaMode",
    ) { showDoughContent ->
        Column(modifier = Modifier.fillMaxWidth()) {
            if (showDoughContent && hasDough) {
                UserIngredientList(
                    heading = stringResource(R.string.recipe_ingredients_heading),
                    rows = doughRows,
                    keyPrefix = "dough",
                    checked = checked,
                    onToggle = onToggle,
                    modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
                )
            } else if (hasPizza) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = LuxDimens.recipeBlockGap),
                ) {
                    RecipeSectionHeading(stringResource(R.string.recipe_ingredients_heading))
                    Spacer(modifier = Modifier.height(6.dp))
                    if (sauceRows.isNotEmpty()) {
                        UserPizzaGroup(
                            title = stringResource(R.string.recipe_sauce_heading),
                            rows = sauceRows,
                            keyPrefix = "sauce",
                            checked = checked,
                            onToggle = onToggle,
                            showTopGap = false,
                        )
                    }
                    if (cheeseRows.isNotEmpty()) {
                        UserPizzaGroup(
                            title = stringResource(R.string.recipe_cheese_heading),
                            rows = cheeseRows,
                            keyPrefix = "cheese",
                            checked = checked,
                            onToggle = onToggle,
                            showTopGap = sauceRows.isNotEmpty(),
                        )
                    }
                    if (toppingRows.isNotEmpty()) {
                        UserPizzaGroup(
                            title = stringResource(R.string.recipe_toppings_heading),
                            rows = toppingRows,
                            keyPrefix = "toppings",
                            checked = checked,
                            onToggle = onToggle,
                            showTopGap = sauceRows.isNotEmpty() || cheeseRows.isNotEmpty(),
                        )
                    }
                }
            }
            UserStepsBlock(
                steps = user.steps,
                temperatureSystem = temperatureSystem,
                modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
            )
        }
    }

    val oven = savedPizza?.oven ?: OvenSettings()
    UserBakingCard(
        oven = oven,
        temperatureSystem = temperatureSystem,
        modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
    )
}

@Composable
private fun UserPizzaGroup(
    title: String,
    rows: List<Pair<RecipeIngredientLine, String>>,
    keyPrefix: String,
    checked: Set<String>,
    onToggle: (String) -> Unit,
    showTopGap: Boolean,
) {
    if (showTopGap) Spacer(modifier = Modifier.height(LuxDimens.recipeSubHeadingTop))
    RecipeSubHeading(title)
    Spacer(modifier = Modifier.height(2.dp))
    rows.forEachIndexed { index, (line, amountText) ->
        val key = "pizza:$keyPrefix:$index:${line.name}"
        RecipeIngredientRow(
            name = line.name,
            amountText = amountText,
            checked = key in checked,
            onCheckedChange = { onToggle(key) },
            animationsEnabled = true,
        )
        RecipeDivider(alpha = LuxDimens.recipeRowDividerAlpha)
    }
}

// ---- Food ----

@Composable
private fun UserFoodBody(
    recipeId: String,
    user: UserRecipeData,
    checked: Set<String>,
    onToggle: (String) -> Unit,
    temperatureSystem: com.lux.app.domain.model.UnitSystem,
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val unitSystem = settings.unitSystem
    val colors = LuxTheme.colors
    val food = user.food ?: UserFoodData()
    val mealText = mealLabel(food.meal)
    val servingsText = pluralStringResource(R.plurals.recipe_servings, food.servings, food.servings)
    Text(
        text = stringResource(R.string.user_recipe_meal_servings, mealText, servingsText),
        style = MaterialTheme.typography.bodyLarge,
        color = colors.mutedText,
        modifier = Modifier.padding(top = 10.dp),
    )

    val ingredientRows = food.ingredients.map { line ->
        line to RecipeFormat.recipeLineAmountText(context, line.amount, line.unit, unitSystem)
    }
    val doughMaker = food.dough.mode == UserDoughMode.DOUGH_MAKER
    val doughRows: List<Pair<String, String>> = if (food.addDough) {
        if (doughMaker) {
            doughAmountRows(
                context = context,
                amounts = UserRecipeCalculator.foodDoughAmounts(
                    balls = food.dough.balls,
                    ballWeightG = food.dough.ballWeightG,
                ),
                unitSystem = unitSystem,
            )
        } else {
            food.dough.rows.map { line ->
                line.name to RecipeFormat.recipeLineAmountText(context, line.amount, line.unit, unitSystem)
            }
        }
    } else {
        emptyList()
    }

    if (ingredientRows.isNotEmpty() || doughRows.isNotEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = LuxDimens.recipeBlockGap),
        ) {
            RecipeSectionHeading(stringResource(R.string.recipe_ingredients_heading))
            Spacer(modifier = Modifier.height(6.dp))
            ingredientRows.forEachIndexed { index, (line, amountText) ->
                val key = "food:$index:${line.name}"
                RecipeIngredientRow(
                    name = line.name,
                    amountText = amountText,
                    checked = key in checked,
                    onCheckedChange = { onToggle(key) },
                    animationsEnabled = true,
                )
                RecipeDivider(alpha = LuxDimens.recipeRowDividerAlpha)
            }
            if (doughRows.isNotEmpty()) {
                if (ingredientRows.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(LuxDimens.recipeSubHeadingTop))
                }
                RecipeSubHeading(stringResource(R.string.new_recipe_type_dough))
                Spacer(modifier = Modifier.height(2.dp))
                if (doughMaker) {
                    Text(
                        text = ballsLineText(
                            count = food.dough.balls,
                            weightText = RecipeFormat.gramsText(
                                context,
                                food.dough.ballWeightG.toDouble(),
                                unitSystem,
                            ).uppercase(Locale.getDefault()),
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
                        color = colors.cardMuted,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
                doughRows.forEachIndexed { index, (name, amountText) ->
                    val key = "fooddough:$index:$name"
                    RecipeIngredientRow(
                        name = name,
                        amountText = amountText,
                        checked = key in checked,
                        onCheckedChange = { onToggle(key) },
                        animationsEnabled = true,
                    )
                    RecipeDivider(alpha = LuxDimens.recipeRowDividerAlpha)
                }
            }
        }
    }

    UserStepsBlock(
        steps = user.steps,
        temperatureSystem = temperatureSystem,
        modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
    )
    if (food.addOven) {
        UserBakingCard(
            oven = food.oven,
            temperatureSystem = temperatureSystem,
            modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
        )
    }
}

// ---- Dough type ----

@Composable
private fun UserDoughBody(
    recipeId: String,
    user: UserRecipeData,
    checked: Set<String>,
    onToggle: (String) -> Unit,
    temperatureSystem: com.lux.app.domain.model.UnitSystem,
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val unitSystem = settings.unitSystem
    val colors = LuxTheme.colors
    val dough = user.dough ?: com.lux.app.domain.model.UserDoughRecipeData()
    Text(
        text = ballsLineText(
            count = dough.balls,
            weightText = RecipeFormat.gramsText(
                context,
                dough.ballWeightG.toDouble(),
                unitSystem,
            ).uppercase(Locale.getDefault()),
        ),
        style = MaterialTheme.typography.bodyLarge,
        color = colors.mutedText,
        modifier = Modifier.padding(top = 10.dp),
    )
    val rows = dough.ingredients.map { line ->
        line.name to RecipeFormat.recipeLineAmountText(context, line.amount, line.unit, unitSystem)
    }
    if (rows.isNotEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = LuxDimens.recipeBlockGap),
        ) {
            RecipeSectionHeading(stringResource(R.string.recipe_ingredients_heading))
            Spacer(modifier = Modifier.height(6.dp))
            rows.forEachIndexed { index, (line, amountText) ->
                val key = "dough:$index:$line"
                RecipeIngredientRow(
                    name = line,
                    amountText = amountText,
                    checked = key in checked,
                    onCheckedChange = { onToggle(key) },
                    animationsEnabled = true,
                )
                RecipeDivider(alpha = LuxDimens.recipeRowDividerAlpha)
            }
            val hydration = UserRecipeCalculator.hydrationPercent(dough.ingredients)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.new_recipe_hydration),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                    ),
                    color = colors.mutedText,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.new_recipe_hydration_value, hydration),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                    ),
                    color = colors.mutedText,
                )
            }
        }
    }
    UserStepsBlock(
        steps = user.steps,
        temperatureSystem = temperatureSystem,
        modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
    )
    if (dough.addOven) {
        UserBakingCard(
            oven = dough.oven,
            temperatureSystem = temperatureSystem,
            modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
        )
    }
}

// ---- Ingredient type ----

@Composable
private fun UserIngredientBody(
    recipeId: String,
    user: UserRecipeData,
    checked: Set<String>,
    onToggle: (String) -> Unit,
    temperatureSystem: com.lux.app.domain.model.UnitSystem,
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val unitSystem = settings.unitSystem
    val colors = LuxTheme.colors
    val ingredient = user.ingredient ?: com.lux.app.domain.model.UserIngredientData()
    val amountText = RecipeFormat.gramsText(
        context,
        ingredient.amountG.toDouble(),
        unitSystem,
    ).uppercase(Locale.getDefault())
    Text(
        text = stringResource(R.string.user_recipe_makes_amount, amountText),
        style = MaterialTheme.typography.bodyLarge,
        color = colors.mutedText,
        modifier = Modifier.padding(top = 10.dp),
    )
    val rows = ingredient.ingredients.map { line ->
        line.name to RecipeFormat.recipeLineAmountText(context, line.amount, line.unit, unitSystem)
    }
    if (rows.isNotEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = LuxDimens.recipeBlockGap),
        ) {
            RecipeSectionHeading(stringResource(R.string.recipe_ingredients_heading))
            Spacer(modifier = Modifier.height(6.dp))
            rows.forEachIndexed { index, (line, amountTextValue) ->
                val key = "ingredient:$index:$line"
                RecipeIngredientRow(
                    name = line,
                    amountText = amountTextValue,
                    checked = key in checked,
                    onCheckedChange = { onToggle(key) },
                    animationsEnabled = true,
                )
                RecipeDivider(alpha = LuxDimens.recipeRowDividerAlpha)
            }
        }
    }
    UserStepsBlock(
        steps = user.steps,
        temperatureSystem = temperatureSystem,
        modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
    )
    if (ingredient.storage.isNotBlank()) {
        RecipeInfoCard(
            title = stringResource(R.string.recipe_storage_title),
            modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
        ) {
            Text(
                text = RecipeFormat.convertTemperatures(
                    context,
                    ingredient.storage,
                    temperatureSystem,
                ).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.cardContent,
            )
        }
    }
}

// ---- Shared user-page blocks ----

@Composable
private fun UserIngredientList(
    heading: String,
    rows: List<Pair<String, String>>,
    keyPrefix: String,
    checked: Set<String>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        RecipeSectionHeading(heading)
        Spacer(modifier = Modifier.height(6.dp))
        rows.forEachIndexed { index, (name, amountText) ->
            val key = "$keyPrefix:$index:$name"
            RecipeIngredientRow(
                name = name,
                amountText = amountText,
                checked = key in checked,
                onCheckedChange = { onToggle(key) },
                animationsEnabled = true,
            )
            RecipeDivider(alpha = LuxDimens.recipeRowDividerAlpha)
        }
    }
}

@Composable
private fun UserStepsBlock(
    steps: List<com.lux.app.domain.model.UserRecipeStep>,
    temperatureSystem: com.lux.app.domain.model.UnitSystem,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val visible = steps.filter { it.text.isNotBlank() }
    if (visible.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth()) {
        RecipeSectionHeading(stringResource(R.string.recipe_instructions_heading))
        Spacer(modifier = Modifier.height(8.dp))
        visible.forEachIndexed { index, step ->
            if (index > 0) Spacer(modifier = Modifier.height(LuxDimens.recipeStepGap))
            RecipeStepRow(
                number = index + 1,
                text = RecipeFormat.convertTemperatures(context, step.text, temperatureSystem),
            )
        }
    }
}

@Composable
private fun UserBakingCard(
    oven: OvenSettings,
    temperatureSystem: com.lux.app.domain.model.UnitSystem,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LuxTheme.colors
    RecipeInfoCard(
        title = stringResource(R.string.recipe_baking_title),
        modifier = modifier,
    ) {
        val tempText = RecipeFormat.formatTemp(context, oven.tempC, temperatureSystem)
        val preheatText = stringResource(R.string.recipe_minutes_short, oven.preheatMinutes)
            .uppercase(Locale.getDefault())
        Text(
            text = stringResource(R.string.recipe_baking_oven, tempText, preheatText)
                .uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.titleLarge,
            color = colors.cardContent,
        )
        val surface = surfaceLabel(oven.surface)
        if (surface.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.recipe_baking_surface, surface)
                    .uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.titleLarge,
                color = colors.cardContent,
            )
        }
    }
}

@Composable
private fun doughAmountRows(
    context: android.content.Context,
    amounts: List<com.lux.app.domain.recipe.DoughAmount>,
    unitSystem: com.lux.app.domain.model.UnitSystem,
): List<Pair<String, String>> {
    val names = mapOf(
        DoughAmountKey.FLOUR to stringResource(R.string.dough_ingredient_flour),
        DoughAmountKey.WATER to stringResource(R.string.dough_ingredient_water),
        DoughAmountKey.YEAST to stringResource(R.string.dough_ingredient_yeast),
        DoughAmountKey.SALT to stringResource(R.string.dough_ingredient_salt),
        DoughAmountKey.SUGAR to stringResource(R.string.dough_ingredient_sugar),
        DoughAmountKey.OLIVE_OIL to stringResource(R.string.dough_ingredient_olive_oil),
    )
    return amounts.map { amount ->
        names[amount.key].orEmpty() to RecipeFormat.gramsText(context, amount.grams, unitSystem)
    }
}
