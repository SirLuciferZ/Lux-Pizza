package com.lux.app.feature.recipe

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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.model.DrinkRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.recipe.DrinkRecipeCalculator
import com.lux.app.domain.recipe.DrinkVolumeUnit
import com.lux.app.feature.redesign.RedesignSegmented
import com.lux.app.feature.redesign.RedesignStepper
import com.lux.app.timer.TimerKeys
import com.lux.app.core.locale.luxDigits
import com.lux.app.feature.newrecipe.drinkMethodLabel

@Composable
fun DrinkRecipeContent(
    recipe: Recipe,
    drink: DrinkRecipe,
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
    val colors = RedesignTheme.colors
    val appSettings = LocalAppSettings.current
    val maxGlasses = remember(drink.glasses) { DrinkRecipeCalculator.maxGlasses(drink.glasses) }
    var chosenGlasses by rememberSaveable(recipe.id) {
        mutableIntStateOf(drink.glasses.coerceIn(1, maxGlasses))
    }
    var volumeUnit by rememberSaveable(recipe.id) {
        mutableStateOf(DrinkRecipeCalculator.defaultVolumeUnit(appSettings.unitSystem))
    }
    var checkedKeys by rememberSaveable(recipe.id) { mutableStateOf(ArrayList<String>()) }
    val checked = checkedKeys.toSet()
    val scaled = remember(drink, chosenGlasses) {
        DrinkRecipeCalculator.scaledIngredients(drink, chosenGlasses)
    }
    val groups = remember(scaled) { scaled.groupBy { it.group }.toList() }
    val timeMinutes = recipe.prepMinutes ?: drink.prepMinutes
    val strength = DrinkRecipeCalculator.strengthText(drink)
    val steps = remember(drink.steps) { drink.steps.sortedBy { it.order } }

    Column(modifier = modifier) {
        Spacer(modifier = Modifier.height(16.dp))
        RedesignStatTiles(
            tiles = buildList {
                add(difficultyTile(recipe))
                add(
                    RecipeStatTile(
                        label = stringResource(R.string.redesign_recipe_time),
                        value = timeMinutes.luxDigits(),
                        sub = minutesSub(timeMinutes),
                    ),
                )
                if (strength != null) {
                    add(
                        RecipeStatTile(
                            label = stringResource(R.string.redesign_recipe_strength),
                            value = strength,
                            sub = stringResource(R.string.redesign_recipe_alcohol),
                        ),
                    )
                } else {
                    add(
                        RecipeStatTile(
                            label = stringResource(R.string.redesign_recipe_glasses),
                            value = chosenGlasses.luxDigits(),
                            sub = pluralStringResource(R.plurals.redesign_recipe_glasses_unit, chosenGlasses, chosenGlasses),
                        ),
                    )
                }
            },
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
                    text = stringResource(R.string.redesign_recipe_glasses),
                    style = RedesignType.settingLabel,
                    color = colors.title,
                    modifier = Modifier.weight(1f),
                )
                RedesignStepper(
                    valueText = chosenGlasses.luxDigits(),
                    canDecrease = chosenGlasses > 1,
                    canIncrease = chosenGlasses < maxGlasses,
                    onDecrease = { chosenGlasses = (chosenGlasses - 1).coerceAtLeast(1) },
                    onIncrease = { chosenGlasses = (chosenGlasses + 1).coerceAtMost(maxGlasses) },
                    decreaseDescription = stringResource(R.string.drink_glasses_decrease_cd),
                    increaseDescription = stringResource(R.string.drink_glasses_increase_cd),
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
                    text = stringResource(R.string.redesign_recipe_units),
                    style = RedesignType.settingLabel,
                    color = colors.title,
                    modifier = Modifier.weight(1f),
                )
                RedesignSegmented(
                    options = listOf(
                        DrinkVolumeUnit.ML to stringResource(R.string.redesign_recipe_ml),
                        DrinkVolumeUnit.FL_OZ to stringResource(R.string.redesign_recipe_fl_oz),
                    ),
                    selected = volumeUnit,
                    onSelect = { volumeUnit = it },
                    fillWidth = false,
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        RedesignRecipeHeading(title = stringResource(R.string.recipe_ingredients_heading))
        Spacer(modifier = Modifier.height(10.dp))
        RedesignIngredientsCard(
            groups = groups.map { (group, items) ->
                IngredientGroupData(
                    title = group?.takeIf { it.isNotBlank() },
                    rows = items.map { ingredient ->
                        val key = "drink:${group.orEmpty()}:${ingredient.name}"
                        IngredientRowData(
                            name = ingredient.name,
                            amount = DrinkRecipeCalculator.formatAmount(
                                amount = ingredient.amount,
                                unit = ingredient.unit,
                                volumeUnit = volumeUnit,
                            ).lowercase(),
                            checked = key in checked,
                            onCheckedChange = { isChecked ->
                                val next = ArrayList(checkedKeys)
                                if (isChecked) next.add(key) else next.remove(key)
                                checkedKeys = next
                            },
                        )
                    },
                )
            },
        )

        if (steps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(22.dp))
            RedesignRecipeHeading(
                title = stringResource(R.string.recipe_instructions_heading),
                hint = stringResource(R.string.redesign_dough_tap_step),
            )
            Spacer(modifier = Modifier.height(10.dp))
            RedesignStepCards(
                steps = steps.mapIndexed { index, step ->
                    val key = TimerKeys.recipeDoughStep(index + 1)
                    RecipeStepCardData(
                        number = index + 1,
                        text = step.text,
                        timer = timerUi.timers.firstOrNull { it.stepNumber == key },
                        hasTimer = step.timerSeconds != null && step.timerSeconds > 0,
                        onClick = { timerUi.onOpenStep(key) },
                    )
                },
                nowMillis = timerUi.nowMillis,
            )
        }

        val serveRows = buildList {
            if (drink.glassType.isNotBlank()) {
                add(
                    InfoRowData(
                        label = stringResource(R.string.redesign_recipe_glass),
                        value = drink.glassType,
                        valueBig = false,
                    ),
                )
            }
            add(
                InfoRowData(
                    label = stringResource(R.string.redesign_recipe_method),
                    value = drinkMethodLabel(drink.method),
                    valueBig = false,
                ),
            )
            if (drink.garnish.isNotBlank()) {
                add(
                    InfoRowData(
                        label = stringResource(R.string.redesign_recipe_garnish),
                        value = drink.garnish,
                        valueBig = false,
                    ),
                )
            }
        }
        Spacer(modifier = Modifier.height(22.dp))
        RedesignInfoRowsCard(
            title = stringResource(R.string.redesign_recipe_serve),
            rows = serveRows,
        )

        Spacer(modifier = Modifier.height(22.dp))
        RedesignTipsCard(
            tip = recipe.tips?.takeIf { it.isNotBlank() },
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
        steps = steps.map { RecipePopupStep(text = it.text, timerSeconds = it.timerSeconds) },
        keyForIndex = { index -> TimerKeys.recipeDoughStep(index + 1) },
        timerUi = timerUi,
        animationsEnabled = animationsEnabled,
    )
}
