package com.lux.app.feature.recipe

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.dough.DoughLimits
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.dough.DoughUnits
import com.lux.app.domain.dough.LengthUnit
import com.lux.app.domain.model.OvenSettings
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeIngredientLine
import com.lux.app.domain.model.UserDough
import com.lux.app.domain.model.UserDoughMode
import com.lux.app.domain.model.UserFoodData
import com.lux.app.domain.model.UserRecipeData
import com.lux.app.domain.model.UserRecipeType
import com.lux.app.domain.recipe.DoughAmountKey
import com.lux.app.domain.recipe.UserRecipeCalculator
import com.lux.app.feature.doughmaker.DoughFormat
import com.lux.app.feature.doughmaker.RollingText
import com.lux.app.feature.newrecipe.ballsLineText
import com.lux.app.feature.newrecipe.mealLabel
import com.lux.app.feature.newrecipe.surfaceLabel
import com.lux.app.feature.redesign.RedesignSegmented
import com.lux.app.feature.redesign.RedesignStepper
import com.lux.app.timer.TimerKeys
import kotlin.math.pow
import kotlin.math.roundToInt
import com.lux.app.core.locale.luxDigits

/**
 * Recipe page body for a user-created recipe: stat tiles, the controls card, ingredients,
 * step cards with the step timer popup, baking, tips and related recipes.
 */
@Composable
fun UserRecipeDetailContent(
    recipe: Recipe,
    user: UserRecipeData,
    related: List<Recipe>,
    note: String?,
    animationsEnabled: Boolean,
    timerUi: RecipeTimerUi,
    onOpenRecipe: (String) -> Unit,
    onOpenRecipes: () -> Unit,
    onOpenRelated: () -> Unit,
    onAddNote: () -> Unit,
    onEditNote: () -> Unit,
    onRemoveNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
    val visibleSteps = remember(user.steps) { user.steps.filter { it.text.isNotBlank() } }

    Column(modifier = modifier) {
        Spacer(modifier = Modifier.height(16.dp))
        RedesignStatTiles(
            tiles = listOf(
                difficultyTile(recipe),
                RecipeStatTile(
                    label = stringResource(R.string.recipe_prep_label),
                    value = prepMinutes.luxDigits(),
                    sub = minutesSub(prepMinutes),
                ),
                RecipeStatTile(
                    label = stringResource(secondLabelRes),
                    value = user.secondMinutes.luxDigits(),
                    sub = minutesSub(user.secondMinutes),
                ),
            ),
        )

        when (user.type) {
            UserRecipeType.PIZZA -> UserPizzaBody(
                recipeId = recipe.id,
                user = user,
                checked = checked,
                onToggle = toggleCheck,
                animationsEnabled = animationsEnabled,
                timerUi = timerUi,
                temperatureSystem = temperatureSystem,
                lengthUnit = lengthUnit,
            )
            UserRecipeType.FOOD -> UserFoodBody(
                user = user,
                checked = checked,
                onToggle = toggleCheck,
                timerUi = timerUi,
                temperatureSystem = temperatureSystem,
            )
            UserRecipeType.DOUGH -> UserDoughBody(
                user = user,
                checked = checked,
                onToggle = toggleCheck,
                timerUi = timerUi,
                temperatureSystem = temperatureSystem,
            )
            UserRecipeType.INGREDIENT -> UserIngredientBody(
                user = user,
                checked = checked,
                onToggle = toggleCheck,
                timerUi = timerUi,
                temperatureSystem = temperatureSystem,
            )
            UserRecipeType.DRINK, UserRecipeType.BAKERY -> Unit
        }

        Spacer(modifier = Modifier.height(22.dp))
        RedesignTipsCard(
            tip = recipe.tips?.takeIf { it.isNotBlank() }?.let {
                RecipeFormat.convertTemperatures(context, it, temperatureSystem)
            },
            note = note,
            onAddNote = onAddNote,
            onEditNote = onEditNote,
            onRemoveNote = onRemoveNote,
        )

        if (related.isNotEmpty()) {
            Spacer(modifier = Modifier.height(22.dp))
            RedesignRelatedRow(
                related = related,
                onOpenRecipe = onOpenRecipe,
                onOpenRelated = onOpenRelated,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    RecipeStepTimerPopup(
        openKey = timerUi.openStepKey,
        steps = visibleSteps.map { step ->
            RecipePopupStep(
                text = RecipeFormat.convertTemperatures(context, step.text, temperatureSystem),
                timerSeconds = step.timerMinutes?.takeIf { it > 0 }?.times(60),
            )
        },
        keyForIndex = { index -> TimerKeys.recipeDoughStep(index + 1) },
        timerUi = timerUi,
        animationsEnabled = animationsEnabled,
    )
}

@Composable
private fun UserLine(text: String) {
    Text(
        text = text,
        style = RedesignType.subtitle,
        color = RedesignTheme.colors.gray,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
    )
}

// ---- Pizza ----

@Composable
private fun UserPizzaBody(
    recipeId: String,
    user: UserRecipeData,
    checked: Set<String>,
    onToggle: (String) -> Unit,
    animationsEnabled: Boolean,
    timerUi: RecipeTimerUi,
    temperatureSystem: com.lux.app.domain.model.UnitSystem,
    lengthUnit: LengthUnit,
) {
    val context = LocalContext.current
    val appSettings = LocalAppSettings.current
    val unitSystem = appSettings.unitSystem
    val colors = RedesignTheme.colors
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
    val sizeValue = when (lengthUnit) {
        LengthUnit.INCHES -> stringResource(R.string.redesign_settings_value_in, sizeInches)
        LengthUnit.CENTIMETERS -> stringResource(
            R.string.redesign_settings_value_cm,
            DoughUnits.inchesToCentimeters(sizeInches).roundToInt(),
        )
    }

    if (showSliders || doughMaker) {
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.card)
                .padding(16.dp),
        ) {
            if (showSliders) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.redesign_dough_pizzas),
                        style = RedesignType.settingLabel,
                        color = colors.title,
                        modifier = Modifier.weight(1f),
                    )
                    RedesignStepper(
                        valueText = count.luxDigits(),
                        canDecrease = count > DoughLimits.COUNT_MIN,
                        canIncrease = count < DoughLimits.COUNT_MAX,
                        onDecrease = { count = (count - 1).coerceAtLeast(DoughLimits.COUNT_MIN) },
                        onIncrease = { count = (count + 1).coerceAtMost(DoughLimits.COUNT_MAX) },
                        decreaseDescription = stringResource(R.string.redesign_recipe_decrease_pizzas),
                        increaseDescription = stringResource(R.string.redesign_recipe_increase_pizzas),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.dividerLine),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.redesign_dough_size),
                        style = RedesignType.settingLabel,
                        color = colors.title,
                        modifier = Modifier.weight(1f),
                    )
                    RedesignStepper(
                        valueText = sizeValue,
                        canDecrease = sizeInches > DoughLimits.SIZE_MIN_INCHES,
                        canIncrease = sizeInches < DoughLimits.SIZE_MAX_INCHES,
                        onDecrease = {
                            sizeInches = (sizeInches - 1).coerceAtLeast(DoughLimits.SIZE_MIN_INCHES)
                        },
                        onIncrease = {
                            sizeInches = (sizeInches + 1).coerceAtMost(DoughLimits.SIZE_MAX_INCHES)
                        },
                        decreaseDescription = stringResource(R.string.redesign_recipe_decrease_size),
                        increaseDescription = stringResource(R.string.redesign_recipe_increase_size),
                    )
                }
            }
            if (doughMaker) {
                if (showSliders) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.dividerLine),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                RedesignSegmented(
                    options = listOf(
                        DoughStyle.THIN to stringResource(R.string.redesign_thin),
                        DoughStyle.REGULAR to stringResource(R.string.redesign_regular),
                        DoughStyle.THICK to stringResource(R.string.redesign_thick),
                    ),
                    selected = style,
                    onSelect = { styleName = it.name },
                )
            }
        }
    }

    if (hasDough && hasPizza) {
        Spacer(modifier = Modifier.height(16.dp))
        RedesignSegmented(
            options = listOf(
                false to stringResource(R.string.recipe_mode_pizza),
                true to stringResource(R.string.recipe_mode_dough),
            ),
            selected = doughMode,
            onSelect = { doughMode = it },
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }

    Crossfade(
        targetState = showDough || !hasPizza,
        animationSpec = tween(durationMillis = if (animationsEnabled) 240 else 0),
        label = "userPizzaMode",
    ) { showDoughContent ->
        Column(modifier = Modifier.fillMaxWidth()) {
            val groups = if (showDoughContent && hasDough) {
                listOf(
                    IngredientGroupData(
                        title = null,
                        rows = doughRows.mapIndexed { index, (name, amountText) ->
                            val key = "dough:$index:$name"
                            IngredientRowData(
                                name = name,
                                amount = amountText,
                                checked = key in checked,
                                onCheckedChange = { onToggle(key) },
                            )
                        },
                    ),
                )
            } else if (hasPizza) {
                buildList {
                    if (sauceRows.isNotEmpty()) {
                        add(
                            IngredientGroupData(
                                title = stringResource(R.string.recipe_sauce_heading),
                                rows = sauceRows.mapIndexed { index, (line, amountText) ->
                                    val key = "pizza:sauce:$index:${line.name}"
                                    IngredientRowData(
                                        name = line.name,
                                        amount = amountText,
                                        checked = key in checked,
                                        onCheckedChange = { onToggle(key) },
                                    )
                                },
                            ),
                        )
                    }
                    if (cheeseRows.isNotEmpty()) {
                        add(
                            IngredientGroupData(
                                title = stringResource(R.string.recipe_cheese_heading),
                                rows = cheeseRows.mapIndexed { index, (line, amountText) ->
                                    val key = "pizza:cheese:$index:${line.name}"
                                    IngredientRowData(
                                        name = line.name,
                                        amount = amountText,
                                        checked = key in checked,
                                        onCheckedChange = { onToggle(key) },
                                    )
                                },
                            ),
                        )
                    }
                    if (toppingRows.isNotEmpty()) {
                        add(
                            IngredientGroupData(
                                title = stringResource(R.string.recipe_toppings_heading),
                                rows = toppingRows.mapIndexed { index, (line, amountText) ->
                                    val key = "pizza:toppings:$index:${line.name}"
                                    IngredientRowData(
                                        name = line.name,
                                        amount = amountText,
                                        checked = key in checked,
                                        onCheckedChange = { onToggle(key) },
                                    )
                                },
                            ),
                        )
                    }
                }
            } else {
                emptyList()
            }
            if (groups.any { it.rows.isNotEmpty() }) {
                Spacer(modifier = Modifier.height(22.dp))
                RedesignRecipeHeading(title = stringResource(R.string.recipe_ingredients_heading))
                Spacer(modifier = Modifier.height(10.dp))
                RedesignIngredientsCard(groups = groups)
            }
            UserStepsBlock(
                steps = user.steps,
                temperatureSystem = temperatureSystem,
                timerUi = timerUi,
            )
        }
    }

    val oven = savedPizza?.oven ?: OvenSettings()
    UserBakingCard(
        oven = oven,
        temperatureSystem = temperatureSystem,
    )
}

// ---- Food ----

@Composable
private fun UserFoodBody(
    user: UserRecipeData,
    checked: Set<String>,
    onToggle: (String) -> Unit,
    timerUi: RecipeTimerUi,
    temperatureSystem: com.lux.app.domain.model.UnitSystem,
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val unitSystem = settings.unitSystem
    val food = user.food ?: UserFoodData()
    val mealText = mealLabel(food.meal)
    val servingsText = pluralStringResource(R.plurals.recipe_servings, food.servings, food.servings)
    UserLine(stringResource(R.string.user_recipe_meal_servings, mealText, servingsText))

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
        val groups = buildList {
            if (ingredientRows.isNotEmpty()) {
                add(
                    IngredientGroupData(
                        title = null,
                        rows = ingredientRows.mapIndexed { index, (line, amountText) ->
                            val key = "food:$index:${line.name}"
                            IngredientRowData(
                                name = line.name,
                                amount = amountText,
                                checked = key in checked,
                                onCheckedChange = { onToggle(key) },
                            )
                        },
                    ),
                )
            }
            if (doughRows.isNotEmpty()) {
                add(
                    IngredientGroupData(
                        title = stringResource(R.string.new_recipe_type_dough),
                        rows = doughRows.mapIndexed { index, (name, amountText) ->
                            val key = "fooddough:$index:$name"
                            IngredientRowData(
                                name = name,
                                amount = amountText,
                                checked = key in checked,
                                onCheckedChange = { onToggle(key) },
                            )
                        },
                    ),
                )
            }
        }
        Spacer(modifier = Modifier.height(22.dp))
        RedesignRecipeHeading(title = stringResource(R.string.recipe_ingredients_heading))
        Spacer(modifier = Modifier.height(10.dp))
        RedesignIngredientsCard(groups = groups)
    }

    UserStepsBlock(
        steps = user.steps,
        temperatureSystem = temperatureSystem,
        timerUi = timerUi,
    )
    if (food.addOven) {
        UserBakingCard(
            oven = food.oven,
            temperatureSystem = temperatureSystem,
        )
    }
}

// ---- Dough type ----

@Composable
private fun UserDoughBody(
    user: UserRecipeData,
    checked: Set<String>,
    onToggle: (String) -> Unit,
    timerUi: RecipeTimerUi,
    temperatureSystem: com.lux.app.domain.model.UnitSystem,
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val unitSystem = settings.unitSystem
    val dough = user.dough ?: com.lux.app.domain.model.UserDoughRecipeData()
    UserLine(
        ballsLineText(
            count = dough.balls,
            weightText = RecipeFormat.gramsText(
                context,
                dough.ballWeightG.toDouble(),
                unitSystem,
            ),
        ),
    )
    val rows = dough.ingredients.map { line ->
        line.name to RecipeFormat.recipeLineAmountText(context, line.amount, line.unit, unitSystem)
    }
    if (rows.isNotEmpty()) {
        Spacer(modifier = Modifier.height(22.dp))
        RedesignRecipeHeading(title = stringResource(R.string.recipe_ingredients_heading))
        Spacer(modifier = Modifier.height(10.dp))
        RedesignIngredientsCard(
            groups = listOf(
                IngredientGroupData(
                    title = null,
                    rows = rows.mapIndexed { index, (line, amountText) ->
                        val key = "dough:$index:$line"
                        IngredientRowData(
                            name = line,
                            amount = amountText,
                            checked = key in checked,
                            onCheckedChange = { onToggle(key) },
                        )
                    },
                ),
            ),
        )
        val hydration = UserRecipeCalculator.hydrationPercent(dough.ingredients)
        Spacer(modifier = Modifier.height(10.dp))
        RedesignInfoRowsCard(
            title = stringResource(R.string.new_recipe_hydration),
            rows = listOf(
                InfoRowData(
                    label = stringResource(R.string.redesign_dough_hydration),
                    value = stringResource(R.string.new_recipe_hydration_value, hydration),
                    valueBig = true,
                ),
            ),
        )
    }
    UserStepsBlock(
        steps = user.steps,
        temperatureSystem = temperatureSystem,
        timerUi = timerUi,
    )
    if (dough.addOven) {
        UserBakingCard(
            oven = dough.oven,
            temperatureSystem = temperatureSystem,
        )
    }
}

// ---- Ingredient type ----

@Composable
private fun UserIngredientBody(
    user: UserRecipeData,
    checked: Set<String>,
    onToggle: (String) -> Unit,
    timerUi: RecipeTimerUi,
    temperatureSystem: com.lux.app.domain.model.UnitSystem,
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val unitSystem = settings.unitSystem
    val ingredient = user.ingredient ?: com.lux.app.domain.model.UserIngredientData()
    val amountText = RecipeFormat.gramsText(
        context,
        ingredient.amountG.toDouble(),
        unitSystem,
    )
    UserLine(stringResource(R.string.user_recipe_makes_amount, amountText))
    val rows = ingredient.ingredients.map { line ->
        line.name to RecipeFormat.recipeLineAmountText(context, line.amount, line.unit, unitSystem)
    }
    if (rows.isNotEmpty()) {
        Spacer(modifier = Modifier.height(22.dp))
        RedesignRecipeHeading(title = stringResource(R.string.recipe_ingredients_heading))
        Spacer(modifier = Modifier.height(10.dp))
        RedesignIngredientsCard(
            groups = listOf(
                IngredientGroupData(
                    title = null,
                    rows = rows.mapIndexed { index, (line, amountTextValue) ->
                        val key = "ingredient:$index:$line"
                        IngredientRowData(
                            name = line,
                            amount = amountTextValue,
                            checked = key in checked,
                            onCheckedChange = { onToggle(key) },
                        )
                    },
                ),
            ),
        )
    }
    UserStepsBlock(
        steps = user.steps,
        temperatureSystem = temperatureSystem,
        timerUi = timerUi,
    )
    if (ingredient.storage.isNotBlank()) {
        Spacer(modifier = Modifier.height(22.dp))
        RedesignInfoRowsCard(
            title = stringResource(R.string.redesign_recipe_storage),
            rows = listOf(
                InfoRowData(
                    label = stringResource(R.string.redesign_recipe_storage),
                    value = RecipeFormat.convertTemperatures(
                        context,
                        ingredient.storage,
                        temperatureSystem,
                    ),
                    valueBig = false,
                ),
            ),
        )
    }
}

// ---- Shared user-page blocks ----

@Composable
private fun UserStepsBlock(
    steps: List<com.lux.app.domain.model.UserRecipeStep>,
    temperatureSystem: com.lux.app.domain.model.UnitSystem,
    timerUi: RecipeTimerUi,
) {
    val context = LocalContext.current
    val visible = steps.filter { it.text.isNotBlank() }
    if (visible.isEmpty()) return
    Spacer(modifier = Modifier.height(22.dp))
    RedesignRecipeHeading(
        title = stringResource(R.string.recipe_instructions_heading),
        hint = stringResource(R.string.redesign_dough_tap_step),
    )
    Spacer(modifier = Modifier.height(10.dp))
    RedesignStepCards(
        steps = visible.mapIndexed { index, step ->
            val key = TimerKeys.recipeDoughStep(index + 1)
            RecipeStepCardData(
                number = index + 1,
                text = RecipeFormat.convertTemperatures(context, step.text, temperatureSystem),
                timer = timerUi.timers.firstOrNull { it.stepNumber == key },
                hasTimer = step.timerMinutes != null && step.timerMinutes > 0,
                onClick = { timerUi.onOpenStep(key) },
            )
        },
        nowMillis = timerUi.nowMillis,
    )
}

@Composable
private fun UserBakingCard(
    oven: OvenSettings,
    temperatureSystem: com.lux.app.domain.model.UnitSystem,
) {
    val context = LocalContext.current
    val tempText = RecipeFormat.formatTemp(context, oven.tempC, temperatureSystem)
    val surface = surfaceLabel(oven.surface)
    val rows = buildList {
        add(
            InfoRowData(
                label = stringResource(R.string.redesign_recipe_oven),
                sub = stringResource(R.string.redesign_recipe_preheat, oven.preheatMinutes),
                value = tempText,
                valueBig = true,
            ),
        )
        if (surface.isNotBlank()) {
            add(
                InfoRowData(
                    label = stringResource(R.string.redesign_recipe_surface),
                    value = surface,
                    valueBig = false,
                ),
            )
        }
    }
    Spacer(modifier = Modifier.height(22.dp))
    RedesignInfoRowsCard(
        title = stringResource(R.string.recipe_baking_title),
        rows = rows,
    )
}

@Composable
private fun doughAmountRows(
    context: android.content.Context,
    amounts: List<com.lux.app.domain.recipe.DoughAmount>,
    unitSystem: com.lux.app.domain.model.UnitSystem,
): List<Pair<String, String>> {
    val names = mapOf(
        DoughAmountKey.FLOUR to stringResource(R.string.redesign_dough_ingredient_flour),
        DoughAmountKey.WATER to stringResource(R.string.redesign_dough_ingredient_water),
        DoughAmountKey.YEAST to stringResource(R.string.redesign_dough_ingredient_yeast),
        DoughAmountKey.SALT to stringResource(R.string.redesign_dough_ingredient_salt),
        DoughAmountKey.SUGAR to stringResource(R.string.redesign_dough_ingredient_sugar),
        DoughAmountKey.OLIVE_OIL to stringResource(R.string.redesign_dough_ingredient_olive_oil),
    )
    return amounts.map { amount ->
        names[amount.key].orEmpty() to RecipeFormat.gramsText(context, amount.grams, unitSystem)
    }
}
