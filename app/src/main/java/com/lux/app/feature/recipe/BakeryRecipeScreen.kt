package com.lux.app.feature.recipe

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lux.app.R
import com.lux.app.core.designsystem.component.DifficultyBadge
import com.lux.app.core.designsystem.component.labelRes
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.model.BakeryRecipe
import com.lux.app.domain.model.BakeryScaleMode
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.recipe.BakeryRecipeCalculator
import java.util.Locale

@Composable
fun BakeryRecipeContent(
    recipe: Recipe,
    bakery: BakeryRecipe,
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
    val timeMinutes = bakery.timeMinutes
    val timeLabel = BakeryRecipeCalculator.timeLabel(bakery)
    val tempText = BakeryRecipeCalculator.formatTemperature(
        bakery.oven.tempC,
        appSettings.temperatureSystem,
    )
    val ovenLine = stringResource(R.string.bakery_oven_line, tempText, bakery.oven.preheatMinutes)
    val storageText = bakery.storage?.takeIf { it.isNotBlank() }
    val tipsText = recipe.tips?.takeIf { it.isNotBlank() }

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            if (!recipe.description.isNullOrBlank()) {
                Text(
                    text = recipe.description.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, lineHeight = 25.sp),
                    color = colors.mutedText,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }

            BakeryStatsRow(
                bakery = bakery,
                difficulty = recipe.difficulty,
                prepMinutes = prepMinutes,
                bakeMinutes = bakeMinutes,
                timeMinutes = timeMinutes,
                timeLabel = timeLabel,
                animationsEnabled = animationsEnabled,
                modifier = Modifier.padding(top = 22.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
            RecipeDivider(color = Color(0xFF6B6868))

            if (bakery.scaleMode == BakeryScaleMode.PAN_SIZE) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Text(
                        text = stringResource(R.string.bakery_pan_size_label)
                            .uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 24.sp,
                            lineHeight = 28.sp,
                        ),
                        color = colors.topBarContent,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    BakerySwitch(
                        options = panOptions.map { size ->
                            size to stringResource(R.string.bakery_pan_size_cm, size)
                        },
                        selected = chosenPanSizeCm,
                        onSelect = { chosenPanSizeCm = it },
                        animationsEnabled = animationsEnabled,
                        groupDescription = stringResource(R.string.bakery_pan_group_cd),
                    )
                }
            } else {
                val pieceIndex = pieceOptions.indexOf(chosenPieces).coerceAtLeast(0)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.bakery_pieces_label)
                            .uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 24.sp,
                            lineHeight = 28.sp,
                        ),
                        color = colors.topBarContent,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RoundStepperButton(
                            isPlus = false,
                            enabled = pieceIndex > 0,
                            description = stringResource(R.string.bakery_pieces_decrease_cd),
                            onClick = {
                                chosenPieces = pieceOptions[(pieceIndex - 1).coerceAtLeast(0)]
                            },
                        )
                        Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = chosenPieces.toString(),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 26.sp,
                                    lineHeight = 30.sp,
                                ),
                                color = colors.topBarContent,
                                maxLines = 1,
                            )
                        }
                        RoundStepperButton(
                            isPlus = true,
                            enabled = pieceIndex < pieceOptions.lastIndex,
                            description = stringResource(R.string.bakery_pieces_increase_cd),
                            onClick = {
                                chosenPieces = pieceOptions[
                                    (pieceIndex + 1).coerceAtMost(pieceOptions.lastIndex)
                                ]
                            },
                        )
                    }
                }
            }

            RecipeSectionHeading(
                text = stringResource(R.string.recipe_ingredients_heading),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 36.sp),
                modifier = Modifier.padding(top = 24.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))

            groups.forEachIndexed { groupIndex, (group, items) ->
                if (!group.isNullOrBlank()) {
                    if (groupIndex > 0) Spacer(modifier = Modifier.height(12.dp))
                    RecipeSubHeading(
                        text = group,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 21.sp, lineHeight = 25.sp),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                items.forEach { ingredient ->
                    val key = "bakery:${group.orEmpty()}:${ingredient.name}"
                    RecipeIngredientRowWide(
                        name = ingredient.name,
                        amountText = BakeryRecipeCalculator.formatAmount(
                            amount = ingredient.amount,
                            unit = ingredient.unit,
                        ),
                        checked = key in checked,
                        onCheckedChange = { isChecked ->
                            val next = ArrayList(checkedKeys)
                            if (isChecked) next.add(key) else next.remove(key)
                            checkedKeys = next
                        },
                        animationsEnabled = animationsEnabled,
                    )
                    RecipeDivider(color = Color(0xFF454242))
                }
            }

            RecipeSectionHeading(
                text = stringResource(R.string.recipe_instructions_heading),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 36.sp),
                modifier = Modifier.padding(top = 24.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            val steps = remember(bakery.steps) { bakery.steps.sortedBy { it.order } }
            steps.forEachIndexed { index, step ->
                RecipeStepRow(
                    number = index + 1,
                    text = RecipeFormat.convertTemperatures(
                        context = context,
                        text = step.text,
                        units = appSettings.temperatureSystem,
                    ),
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 29.7.sp),
                    numberStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 29.7.sp),
                    verticalPadding = 8.dp,
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            RecipeInfoCard(
                title = stringResource(R.string.bakery_oven_title),
                corner = 18.dp,
                titleStyle = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineHeight = 30.sp),
                titleSpacing = 8.dp,
            ) {
                Text(
                    text = ovenLine.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 21.sp, lineHeight = 25.sp),
                    color = colors.cardContent,
                )
                if (bakery.oven.shelf.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = bakery.oven.shelf.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 21.sp, lineHeight = 25.sp),
                        color = colors.cardContent,
                    )
                }
                if (!bakery.oven.notes.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = bakery.oven.notes.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 21.sp, lineHeight = 25.sp),
                        color = colors.cardContent,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            RecipeInfoCard(
                title = stringResource(R.string.bakery_storage_title),
                corner = 18.dp,
                titleStyle = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineHeight = 30.sp),
                titleSpacing = 8.dp,
            ) {
                if (storageText != null) {
                    Text(
                        text = storageText.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 21.sp, lineHeight = 25.sp),
                        color = colors.cardContent,
                    )
                }
                if (storageText != null && tipsText != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                }
                if (tipsText != null) {
                    Text(
                        text = tipsText.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 21.sp, lineHeight = 25.sp),
                        color = colors.cardContent,
                    )
                }
                if (storageText != null || tipsText != null) {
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
            Column(modifier = Modifier.padding(top = 22.dp)) {
                RecipeHeadingLink(
                    text = stringResource(R.string.recipe_you_might_also_like),
                    onClick = onOpenRelated,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                RelatedRecipesRow(
                    recipes = related,
                    onRecipeClick = onOpenRecipe,
                    onMoreClick = onOpenRelated,
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun BakeryStatsRow(
    bakery: BakeryRecipe,
    difficulty: Difficulty,
    prepMinutes: Int,
    bakeMinutes: Int,
    timeMinutes: Int,
    timeLabel: String,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val difficultyText = stringResource(difficulty.labelRes)
    val difficultyDescription = stringResource(R.string.cd_recipe_difficulty, difficultyText)
    val minutesText = stringResource(R.string.bakery_stat_min).uppercase(Locale.getDefault())
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        BakeryStatColumn(
            label = stringResource(R.string.recipe_difficulty_label),
            sub = difficultyText,
            subMuted = false,
            modifier = Modifier.weight(1f),
        ) {
            DifficultyBadge(
                difficulty = difficulty,
                animateStars = animationsEnabled,
                contentDescription = difficultyDescription,
                horizontalPadding = 10.dp,
                verticalPadding = 5.dp,
                starSize = 14.dp,
                starGap = 2.dp,
                startDelayMillis = 160L,
            )
        }
        BakeryStatColumn(
            label = stringResource(R.string.bakery_stat_prep),
            sub = minutesText,
            modifier = Modifier.weight(1f),
        ) {
            BakeryStatNumber(prepMinutes)
        }
        if (bakery.scaleMode == BakeryScaleMode.PIECES) {
            BakeryStatColumn(
                label = timeLabel,
                sub = minutesText,
                modifier = Modifier.weight(1f),
            ) {
                BakeryStatNumber(timeMinutes)
            }
            BakeryStatColumn(
                label = stringResource(R.string.bakery_stat_bake),
                sub = minutesText,
                modifier = Modifier.weight(1f),
            ) {
                BakeryStatNumber(bakeMinutes)
            }
        } else {
            BakeryStatColumn(
                label = stringResource(R.string.bakery_stat_bake),
                sub = minutesText,
                modifier = Modifier.weight(1f),
            ) {
                BakeryStatNumber(bakeMinutes)
            }
            BakeryStatColumn(
                label = timeLabel,
                sub = minutesText,
                modifier = Modifier.weight(1f),
            ) {
                BakeryStatNumber(timeMinutes)
            }
        }
    }
}

@Composable
private fun BakeryStatColumn(
    label: String,
    sub: String,
    modifier: Modifier = Modifier,
    subMuted: Boolean = true,
    value: @Composable () -> Unit,
) {
    val colors = LuxTheme.colors
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 19.sp, lineHeight = 22.sp),
            color = colors.mutedText,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier.height(LuxDimens.recipeStatsValueHeight),
            contentAlignment = Alignment.Center,
        ) {
            value()
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = sub.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, lineHeight = 19.sp),
            color = if (subMuted) colors.mutedText else colors.topBarContent,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun BakeryStatNumber(value: Int) {
    Text(
        text = value.toString(),
        style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp, lineHeight = 36.sp),
        color = LuxTheme.colors.topBarContent,
        maxLines = 1,
    )
}

@Composable
private fun <T> BakerySwitch(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    animationsEnabled: Boolean,
    groupDescription: String,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.cardSurface)
            .padding(4.dp)
            .selectableGroup()
            .semantics { contentDescription = groupDescription },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val background by animateColorAsState(
                targetValue = if (isSelected) colors.accent else Color.Transparent,
                animationSpec = tween(if (animationsEnabled) 180 else 0),
                label = "bakeryOptionBackground",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.onAccent else colors.cardContent,
                animationSpec = tween(if (animationsEnabled) 180 else 0),
                label = "bakeryOptionText",
            )
            val shape = RoundedCornerShape(20.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(shape)
                    .background(background, shape)
                    .selectable(
                        selected = isSelected,
                        onClick = { onSelect(value) },
                        role = Role.RadioButton,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                    ),
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
