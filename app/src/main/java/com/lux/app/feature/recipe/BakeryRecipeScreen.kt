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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.model.BakeryRecipe
import com.lux.app.domain.model.BakeryScaleMode
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.recipe.BakeryRecipeCalculator
import com.lux.app.feature.redesign.RedesignSegmented
import com.lux.app.feature.redesign.RedesignStepper
import com.lux.app.timer.TimerKeys
import com.lux.app.core.locale.luxDigits

@Composable
fun BakeryRecipeContent(
    recipe: Recipe,
    bakery: BakeryRecipe,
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
    val context = LocalContext.current
    val appSettings = LocalAppSettings.current
    val panOptions = remember(bakery.panSizeCm) {
        BakeryRecipeCalculator.panSizeOptions(bakery.panSizeCm)
    }
    val pieceOptions = remember(bakery.pieces) {
        BakeryRecipeCalculator.piecesOptions(bakery.pieces)
    }
    var chosenPanSizeCm by rememberSaveable(recipe.id) {
        mutableIntStateOf((bakery.panSizeCm ?: 20).coerceAtLeast(1))
    }
    var chosenPieces by rememberSaveable(recipe.id) {
        mutableIntStateOf((bakery.pieces ?: 8).coerceAtLeast(1))
    }
    var checkedKeys by rememberSaveable(recipe.id) { mutableStateOf(ArrayList<String>()) }
    val checked = checkedKeys.toSet()
    val scaled = remember(bakery, chosenPanSizeCm, chosenPieces) {
        BakeryRecipeCalculator.scaledIngredients(bakery, chosenPanSizeCm, chosenPieces)
    }
    val groups = remember(scaled) { scaled.groupBy { it.group }.toList() }
    val prepMinutes = recipe.prepMinutes ?: bakery.prepMinutes
    val bakeMinutes = bakery.bakeMinutes
    val tempText = BakeryRecipeCalculator.formatTemperature(
        bakery.oven.tempC,
        appSettings.temperatureSystem,
    )
    val storageText = bakery.storage?.takeIf { it.isNotBlank() }
    val tipsText = recipe.tips?.takeIf { it.isNotBlank() }
    val steps = remember(bakery.steps) { bakery.steps.sortedBy { it.order } }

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
                    label = stringResource(R.string.recipe_bake_label),
                    value = bakeMinutes.luxDigits(),
                    sub = minutesSub(bakeMinutes),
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
            if (bakery.scaleMode == BakeryScaleMode.PAN_SIZE) {
                Text(
                    text = stringResource(R.string.redesign_recipe_pan_size),
                    style = RedesignType.settingLabel,
                    color = colors.title,
                )
                Spacer(modifier = Modifier.height(12.dp))
                RedesignSegmented(
                    options = panOptions.map { size ->
                        size to stringResource(R.string.redesign_recipe_pan_cm, size)
                    },
                    selected = chosenPanSizeCm,
                    onSelect = { chosenPanSizeCm = it },
                )
            } else {
                val pieceIndex = pieceOptions.indexOf(chosenPieces).coerceAtLeast(0)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.redesign_recipe_pieces),
                        style = RedesignType.settingLabel,
                        color = colors.title,
                        modifier = Modifier.weight(1f),
                    )
                    RedesignStepper(
                        valueText = chosenPieces.luxDigits(),
                        canDecrease = pieceIndex > 0,
                        canIncrease = pieceIndex < pieceOptions.lastIndex,
                        onDecrease = {
                            chosenPieces = pieceOptions[(pieceIndex - 1).coerceAtLeast(0)]
                        },
                        onIncrease = {
                            chosenPieces = pieceOptions[(pieceIndex + 1).coerceAtMost(pieceOptions.lastIndex)]
                        },
                        decreaseDescription = stringResource(R.string.bakery_pieces_decrease_cd),
                        increaseDescription = stringResource(R.string.bakery_pieces_increase_cd),
                    )
                }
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
                        val key = "bakery:${group.orEmpty()}:${ingredient.name}"
                        IngredientRowData(
                            name = ingredient.name,
                            amount = BakeryRecipeCalculator.formatAmount(
                                amount = ingredient.amount,
                                unit = ingredient.unit,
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
                        text = RecipeFormat.convertTemperatures(
                            context = context,
                            text = step.text,
                            units = appSettings.temperatureSystem,
                        ),
                        timer = timerUi.timers.firstOrNull { it.stepNumber == key },
                        hasTimer = step.timerSeconds != null && step.timerSeconds > 0,
                        onClick = { timerUi.onOpenStep(key) },
                    )
                },
                nowMillis = timerUi.nowMillis,
            )
        }

        val ovenRows = buildList {
            add(
                InfoRowData(
                    label = stringResource(R.string.redesign_recipe_oven),
                    sub = stringResource(R.string.redesign_recipe_preheat, bakery.oven.preheatMinutes),
                    value = tempText,
                    valueBig = true,
                ),
            )
            if (bakery.oven.shelf.isNotBlank()) {
                add(
                    InfoRowData(
                        label = stringResource(R.string.redesign_recipe_oven_shelf),
                        value = bakery.oven.shelf,
                        valueBig = false,
                    ),
                )
            }
            if (!bakery.oven.notes.isNullOrBlank()) {
                add(
                    InfoRowData(
                        label = stringResource(R.string.redesign_recipe_oven_notes),
                        value = bakery.oven.notes,
                        valueBig = false,
                    ),
                )
            }
        }
        Spacer(modifier = Modifier.height(22.dp))
        RedesignInfoRowsCard(
            title = stringResource(R.string.redesign_recipe_oven),
            rows = ovenRows,
        )

        if (storageText != null) {
            Spacer(modifier = Modifier.height(22.dp))
            RedesignInfoRowsCard(
                title = stringResource(R.string.redesign_recipe_storage),
                rows = listOf(
                    InfoRowData(
                        label = stringResource(R.string.redesign_recipe_storage),
                        value = storageText,
                        valueBig = false,
                    ),
                ),
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
        RedesignTipsCard(
            tip = tipsText,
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
        steps = steps.map { step ->
            RecipePopupStep(
                text = RecipeFormat.convertTemperatures(
                    context = context,
                    text = step.text,
                    units = appSettings.temperatureSystem,
                ),
                timerSeconds = step.timerSeconds,
            )
        },
        keyForIndex = { index -> TimerKeys.recipeDoughStep(index + 1) },
        timerUi = timerUi,
        animationsEnabled = animationsEnabled,
    )
}
