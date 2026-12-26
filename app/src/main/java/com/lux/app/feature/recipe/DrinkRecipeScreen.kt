package com.lux.app.feature.recipe

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.component.DifficultyBadge
import com.lux.app.core.designsystem.component.labelRes
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.DrinkRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.recipe.DrinkRecipeCalculator
import com.lux.app.domain.recipe.DrinkVolumeUnit
import com.lux.app.feature.components.RecipePlaceholderPhoto
import com.lux.app.feature.components.isPlaceholderImageRef
import java.util.Locale

@Composable
fun DrinkRecipeContent(
    recipe: Recipe,
    drink: DrinkRecipe,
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
    val glassLine = if (drink.glassType.isNotBlank()) {
        stringResource(R.string.drink_serve_glass, drink.glassType)
    } else {
        null
    }
    val methodLine = stringResource(R.string.drink_serve_method, drink.method.name)
    val garnishLine = if (drink.garnish.isNotBlank()) {
        stringResource(R.string.drink_serve_garnish, drink.garnish)
    } else {
        null
    }
    val serveLines = listOfNotNull(glassLine, methodLine, garnishLine)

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

            DrinkStatsRow(
                drink = drink,
                difficulty = recipe.difficulty,
                timeMinutes = timeMinutes,
                animationsEnabled = animationsEnabled,
                modifier = Modifier.padding(top = 22.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
            RecipeDivider(color = Color(0xFF6B6868))

            GlassesStepper(
                glasses = chosenGlasses,
                maxGlasses = maxGlasses,
                onDecrease = { chosenGlasses = (chosenGlasses - 1).coerceAtLeast(1) },
                onIncrease = { chosenGlasses = (chosenGlasses + 1).coerceAtMost(maxGlasses) },
                modifier = Modifier.padding(top = 16.dp),
            )

            VolumeSwitch(
                selected = volumeUnit,
                onSelect = { volumeUnit = it },
                animationsEnabled = animationsEnabled,
                modifier = Modifier.padding(top = 12.dp),
            )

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
                    val key = "drink:${group.orEmpty()}:${ingredient.name}"
                    RecipeIngredientRowWide(
                        name = ingredient.name,
                        amountText = DrinkRecipeCalculator.formatAmount(
                            amount = ingredient.amount,
                            unit = ingredient.unit,
                            volumeUnit = volumeUnit,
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
            val steps = remember(drink.steps) { drink.steps.sortedBy { it.order } }
            steps.forEachIndexed { index, step ->
                RecipeStepRow(
                    number = index + 1,
                    text = step.text,
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 29.7.sp),
                    numberStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 29.7.sp),
                    verticalPadding = 8.dp,
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            RecipeInfoCard(
                title = stringResource(R.string.drink_serve_title),
                corner = 18.dp,
                titleStyle = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineHeight = 30.sp),
                titleSpacing = 8.dp,
            ) {
                serveLines.forEachIndexed { index, line ->
                    if (index > 0) Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = line.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 21.sp, lineHeight = 25.sp),
                        color = colors.cardContent,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            RecipeInfoCard(
                title = stringResource(R.string.recipe_tips_title),
                corner = 18.dp,
                titleStyle = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineHeight = 30.sp),
                titleSpacing = 8.dp,
            ) {
                if (!recipe.tips.isNullOrBlank()) {
                    Text(
                        text = recipe.tips.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 21.sp, lineHeight = 25.sp),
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
private fun DrinkStatsRow(
    drink: DrinkRecipe,
    difficulty: Difficulty,
    timeMinutes: Int,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val difficultyText = stringResource(difficulty.labelRes)
    val difficultyDescription = stringResource(R.string.cd_recipe_difficulty, difficultyText)
    val minutesText = stringResource(R.string.recipe_minutes_label).uppercase(Locale.getDefault())
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        DrinkStatColumn(
            label = stringResource(R.string.recipe_difficulty_label),
            sub = difficultyText,
            subMuted = false,
            modifier = Modifier.weight(1f),
        ) {
            DifficultyBadge(
                difficulty = difficulty,
                animateStars = animationsEnabled,
                contentDescription = difficultyDescription,
                horizontalPadding = 12.dp,
                verticalPadding = 5.dp,
                starSize = 16.dp,
                starGap = 3.dp,
                startDelayMillis = 160L,
            )
        }
        DrinkStatColumn(
            label = stringResource(R.string.drink_stat_time),
            sub = minutesText,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = timeMinutes.toString(),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp, lineHeight = 36.sp),
                color = colors.topBarContent,
                maxLines = 1,
            )
        }
        val strength = DrinkRecipeCalculator.strengthText(drink)
        if (strength != null) {
            DrinkStatColumn(
                label = stringResource(R.string.drink_stat_strength),
                sub = stringResource(R.string.drink_stat_alcohol),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = strength,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp, lineHeight = 36.sp),
                    color = colors.topBarContent,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DrinkStatColumn(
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
private fun GlassesStepper(
    glasses: Int,
    maxGlasses: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.drink_glasses_label).uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, lineHeight = 28.sp),
            color = colors.topBarContent,
            modifier = Modifier.weight(1f),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RoundStepperButton(
                isPlus = false,
                enabled = glasses > 1,
                description = stringResource(R.string.drink_glasses_decrease_cd),
                onClick = onDecrease,
            )
            Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = glasses.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 26.sp, lineHeight = 30.sp),
                    color = colors.topBarContent,
                    maxLines = 1,
                )
            }
            RoundStepperButton(
                isPlus = true,
                enabled = glasses < maxGlasses,
                description = stringResource(R.string.drink_glasses_increase_cd),
                onClick = onIncrease,
            )
        }
    }
}

@Composable
private fun RoundStepperButton(
    isPlus: Boolean,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    Canvas(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clip(CircleShape)
            .background(colors.cardSurface, CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
    ) {
        val stroke = 2.5.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        val arm = 7.dp.toPx()
        val color = colors.cardContent
        drawLine(
            color = color,
            start = Offset(center.x - arm, center.y),
            end = Offset(center.x + arm, center.y),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        if (isPlus) {
            drawLine(
                color = color,
                start = Offset(center.x, center.y - arm),
                end = Offset(center.x, center.y + arm),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun VolumeSwitch(
    selected: DrinkVolumeUnit,
    onSelect: (DrinkVolumeUnit) -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val groupDescription = stringResource(R.string.drink_volume_group_cd)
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
        VolumeOption(
            label = stringResource(R.string.drink_volume_ml),
            selected = selected == DrinkVolumeUnit.ML,
            animationsEnabled = animationsEnabled,
            onClick = { onSelect(DrinkVolumeUnit.ML) },
            modifier = Modifier.weight(1f),
        )
        VolumeOption(
            label = stringResource(R.string.drink_volume_fl_oz),
            selected = selected == DrinkVolumeUnit.FL_OZ,
            animationsEnabled = animationsEnabled,
            onClick = { onSelect(DrinkVolumeUnit.FL_OZ) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun VolumeOption(
    label: String,
    selected: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val background by animateColorAsState(
        targetValue = if (selected) colors.accent else Color.Transparent,
        animationSpec = tween(if (animationsEnabled) 180 else 0),
        label = "volumeOptionBackground",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) colors.onAccent else colors.cardContent,
        animationSpec = tween(if (animationsEnabled) 180 else 0),
        label = "volumeOptionText",
    )
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(background, shape)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp, lineHeight = 24.sp),
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun RelatedRecipesRow(
    recipes: List<Recipe>,
    onRecipeClick: (String) -> Unit,
    onMoreClick: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(recipes, key = { it.id }) { recipe ->
            RelatedRecipeCard(recipe = recipe, onClick = { onRecipeClick(recipe.id) })
        }
        item(key = "more") {
            RelatedMoreCard(onClick = onMoreClick)
        }
    }
}

@Composable
private fun RelatedRecipeCard(
    recipe: Recipe,
    onClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(width = 128.dp, height = 147.dp)
            .clip(shape)
            .background(colors.cardImagePlaceholder, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        if (isPlaceholderImageRef(recipe.imageRef)) {
            RecipePlaceholderPhoto(
                kind = recipe.kind,
                seed = recipe.id,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            AsyncImage(
                model = recipe.imageRef,
                contentDescription = stringResource(R.string.cd_recipe_photo, recipe.name),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(colors.scrim.copy(alpha = 0.86f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Text(
                text = recipe.name.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 18.sp),
                color = colors.overlayPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RelatedMoreCard(onClick: () -> Unit) {
    val colors = LuxTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(width = 128.dp, height = 147.dp)
            .clip(shape)
            .background(colors.cardSurface, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.overlayPrimary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.drink_related_more).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp, lineHeight = 18.sp),
                color = colors.overlayPrimary,
            )
        }
    }
}
