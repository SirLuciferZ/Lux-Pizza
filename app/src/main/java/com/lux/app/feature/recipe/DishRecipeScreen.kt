package com.lux.app.feature.recipe

import androidx.compose.foundation.background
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.model.DishRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.feature.newrecipe.surfaceLabel
import com.lux.app.feature.redesign.RedesignStepper
import com.lux.app.feature.redesign.recipeTime
import com.lux.app.timer.TimerKeys
import com.lux.app.core.locale.luxDigits

internal val DISH_KINDS = setOf(RecipeKind.DESSERT, RecipeKind.STARTER, RecipeKind.SIDE_DISH)

private const val SERVINGS_MIN = 1
private const val SERVINGS_MAX = 12

@Composable
fun DishRecipeContent(
    recipe: Recipe,
    dish: DishRecipe,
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
    val colors = RedesignTheme.colors
    val prepMinutes = recipe.prepMinutes ?: 0
    val cookMinutes = (recipe.cookTimeMinutes - prepMinutes).coerceAtLeast(0)
    var servings by rememberSaveable(recipe.id) {
        mutableIntStateOf(dish.servings.coerceIn(SERVINGS_MIN, SERVINGS_MAX))
    }
    var checkedKeys by rememberSaveable(recipe.id) { mutableStateOf(ArrayList<String>()) }
    val checked = checkedKeys.toSet()
    val toggleCheck: (String) -> Unit = { key ->
        val next = ArrayList(checkedKeys)
        if (!next.remove(key)) next.add(key)
        checkedKeys = next
    }
    val visibleSteps = remember(dish.steps) { dish.steps.filter { it.text.isNotBlank() } }

    Column(modifier = modifier) {
        Spacer(modifier = Modifier.height(16.dp))
        RedesignStatTiles(
            tiles = listOf(
                difficultyTile(recipe),
                RecipeStatTile(
                    label = stringResource(R.string.recipe_prep_label),
                    value = recipeTime(prepMinutes),
                ),
                RecipeStatTile(
                    label = stringResource(
                        if (dish.oven != null) R.string.recipe_bake_label else R.string.recipe_cook_label,
                    ),
                    value = recipeTime(cookMinutes),
                ),
            ),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.card)
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.redesign_recipe_servings),
                    style = RedesignType.settingLabel,
                    color = colors.title,
                    modifier = Modifier.weight(1f),
                )
                RedesignStepper(
                    valueText = servings.luxDigits(),
                    canDecrease = servings > SERVINGS_MIN,
                    canIncrease = servings < SERVINGS_MAX,
                    onDecrease = { servings = (servings - 1).coerceAtLeast(SERVINGS_MIN) },
                    onIncrease = { servings = (servings + 1).coerceAtMost(SERVINGS_MAX) },
                    decreaseDescription = stringResource(R.string.redesign_recipe_decrease_servings),
                    increaseDescription = stringResource(R.string.redesign_recipe_increase_servings),
                )
            }
        }

        if (dish.ingredients.isNotEmpty()) {
            val scale = servings / dish.servings.coerceAtLeast(1).toDouble()
            val rows = dish.ingredients.mapIndexed { index, line ->
                val key = "dish:$index:${line.name}"
                IngredientRowData(
                    name = line.name,
                    amount = RecipeFormat.recipeLineAmountText(
                        context = context,
                        amount = line.amount * scale,
                        unit = line.unit,
                        units = unitSystem,
                    ),
                    checked = key in checked,
                    onCheckedChange = { toggleCheck(key) },
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            RedesignRecipeHeading(title = stringResource(R.string.recipe_ingredients_heading))
            Spacer(modifier = Modifier.height(10.dp))
            RedesignIngredientsCard(groups = listOf(IngredientGroupData(title = null, rows = rows)))
        }

        if (visibleSteps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(22.dp))
            RedesignRecipeHeading(
                title = stringResource(R.string.recipe_instructions_heading),
                hint = stringResource(R.string.redesign_dough_tap_step),
            )
            Spacer(modifier = Modifier.height(10.dp))
            RedesignStepCards(
                steps = visibleSteps.mapIndexed { index, step ->
                    val key = TimerKeys.recipeDoughStep(index + 1)
                    RecipeStepCardData(
                        number = index + 1,
                        text = RecipeFormat.convertTemperatures(context, step.text, temperatureSystem),
                        timer = timerUi.timers.firstOrNull { it.stepNumber == key },
                        hasTimer = step.timerSeconds != null && step.timerSeconds > 0,
                        onClick = { timerUi.onOpenStep(key) },
                    )
                },
                nowMillis = timerUi.nowMillis,
            )
        }

        val oven = dish.oven
        if (oven != null) {
            Spacer(modifier = Modifier.height(22.dp))
            RedesignInfoRowsCard(
                title = stringResource(R.string.recipe_baking_title),
                rows = listOf(
                    InfoRowData(
                        label = stringResource(R.string.redesign_recipe_oven),
                        sub = stringResource(R.string.redesign_recipe_preheat, oven.preheatMinutes),
                        value = RecipeFormat.formatTemp(context, oven.tempC, temperatureSystem),
                        valueBig = true,
                    ),
                    InfoRowData(
                        label = stringResource(R.string.redesign_recipe_surface),
                        value = surfaceLabel(oven.surface),
                        valueBig = false,
                    ),
                ),
            )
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
                timerSeconds = step.timerSeconds?.takeIf { it > 0 },
            )
        },
        keyForIndex = { index -> TimerKeys.recipeDoughStep(index + 1) },
        timerUi = timerUi,
        animationsEnabled = animationsEnabled,
    )
}
