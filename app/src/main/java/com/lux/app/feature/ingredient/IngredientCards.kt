package com.lux.app.feature.ingredient

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.component.DifficultyBadge
import com.lux.app.core.designsystem.component.labelRes
import com.lux.app.core.designsystem.component.pressScale
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.CardTimeGridStyle
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxShapes
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.ingredient.MadeIngredientDefinition
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.redesign.recipeTitle

/**
 * Card for a made ingredient: photo, bottom gradient, name, difficulty stars and cook time.
 * A tap opens the page; a long-press opens the category picker. With [fixedWidth] it has the
 * row card size used on the Recipes tab; without it the card fills its grid column.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun MadeIngredientCard(
    ingredient: MadeIngredientDefinition,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = rememberAnimationsEnabled(),
    fixedWidth: Dp? = null,
) {
    val colors = LuxTheme.colors
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val picker = LocalCategoryPicker.current
    val interactionSource = remember { MutableInteractionSource() }
    val name = stringResource(ingredient.nameRes).uppercase()
    val photoDescription = stringResource(R.string.cd_made_ingredient_photo, name)
    val difficultyLabel = stringResource(ingredient.difficulty.labelRes)
    val difficultyDescription = stringResource(R.string.cd_recipe_difficulty, difficultyLabel)
    val extraHeight = LuxDimens.cardFontScaleExtra * ((density.fontScale - 1f).coerceIn(0f, 1f))
    val chooseCategoriesLabel = stringResource(R.string.cd_choose_categories)
    val pickerTitle = recipeTitle(stringResource(ingredient.nameRes), uppercase = false)
    val pick: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        picker(PickerRequest(SavedItemRef.madeIngredient(ingredient.id), title = pickerTitle))
    }
    val isRow = fixedWidth != null
    val aspectRatio = if (isRow) LuxDimens.cardRowAspectRatio else LuxDimens.cardGridAspectRatio
    val sizedModifier = if (fixedWidth != null) modifier.width(fixedWidth) else modifier.fillMaxWidth()
    val cardPadding = if (isRow) LuxDimens.cardPadding else LuxDimens.gridCardPadding

    BoxWithConstraints(modifier = sizedModifier) {
        val minHeight = maxWidth / aspectRatio + extraHeight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .pressScale(
                    interactionSource = interactionSource,
                    pressedScale = if (animationsEnabled) LuxDimens.cardPressScale else 1f,
                )
                .clip(LuxShapes.card)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onLongClickLabel = chooseCategoriesLabel,
                    onLongClick = pick,
                    onClick = onClick,
                )
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(chooseCategoriesLabel) {
                            pick()
                            true
                        },
                    )
                },
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.cardImagePlaceholder),
            )
            if (ingredient.imageRef != null) {
                AsyncImage(
                    model = ingredient.imageRef,
                    contentDescription = photoDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.42f to Color.Transparent,
                            0.70f to colors.scrim.copy(alpha = 0.72f),
                            1f to colors.scrim.copy(alpha = 0.96f),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(cardPadding),
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.overlayPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(
                    modifier = Modifier.height(
                        if (isRow) LuxDimens.cardTitleToInfo else LuxDimens.gridTitleToInfo,
                    ),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        if (isRow) LuxDimens.cardInfoGap else LuxDimens.gridInfoGap,
                    ),
                    verticalArrangement = Arrangement.spacedBy(
                        if (isRow) LuxDimens.cardInfoRowGap else LuxDimens.gridInfoRowGap,
                    ),
                ) {
                    DifficultyBadge(
                        difficulty = ingredient.difficulty,
                        animateStars = animationsEnabled,
                        contentDescription = difficultyDescription,
                        horizontalPadding = if (isRow) {
                            LuxDimens.badgeHorizontal
                        } else {
                            LuxDimens.gridBadgeHorizontal
                        },
                        verticalPadding = if (isRow) {
                            LuxDimens.badgeVertical
                        } else {
                            LuxDimens.gridBadgeVertical
                        },
                        starSize = if (isRow) LuxDimens.starSize else LuxDimens.gridStarSize,
                        starGap = if (isRow) LuxDimens.starGap else LuxDimens.gridStarGap,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.HourglassEmpty,
                            contentDescription = null,
                            tint = colors.overlayPrimary,
                            modifier = Modifier.size(
                                if (isRow) LuxDimens.hourglassSize else LuxDimens.gridHourglassSize,
                            ),
                        )
                        Spacer(
                            modifier = Modifier.width(
                                if (isRow) LuxDimens.timeGap else LuxDimens.gridTimeGap,
                            ),
                        )
                        Text(
                            text = stringResource(R.string.recipe_minutes_short, ingredient.cookMinutes)
                                .uppercase(),
                            style = if (isRow) {
                                MaterialTheme.typography.labelMedium
                            } else {
                                CardTimeGridStyle
                            },
                            color = colors.overlayPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

/** "MADE INGREDIENTS" heading and row of made-ingredient cards, shown at the top of the Recipes tab. */
@Composable
fun MadeIngredientsRow(
    ingredients: List<MadeIngredientDefinition>,
    onIngredientClick: (String) -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (ingredients.isEmpty()) return
    val colors = LuxTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.section_made_ingredients).uppercase(),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.sectionTitle,
            modifier = Modifier.padding(
                horizontal = LuxDimens.screenHorizontal,
                vertical = LuxDimens.sectionTitleVertical,
            ),
        )
        Spacer(modifier = Modifier.height(LuxDimens.sectionCardsTop))
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = LuxDimens.screenHorizontal),
            horizontalArrangement = Arrangement.spacedBy(LuxDimens.cardGap),
        ) {
            items(ingredients, key = { it.id }) { ingredient ->
                MadeIngredientCard(
                    ingredient = ingredient,
                    onClick = { onIngredientClick(ingredient.id) },
                    animationsEnabled = animationsEnabled,
                    fixedWidth = LuxDimens.cardRowWidth,
                )
            }
        }
    }
}
