package com.lux.app.feature.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.lux.app.R
import com.lux.app.core.designsystem.component.DifficultyBadge
import com.lux.app.core.designsystem.component.labelRes
import com.lux.app.core.designsystem.component.pressScale
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.CardTimeGridStyle
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxShapes
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.redesign.recipeTitle

/** Two card sizes. Both use the same layout; only the dimensions and the pill/icon scale change. */
enum class RecipeCardMode {
    /** Fixed 117 x 133 dp card for horizontal rows on Home and the Recipes tab. */
    ROW,

    /** Card that fills its grid column, 1.125:1 aspect ratio. */
    GRID,
}

@Immutable
private data class RecipeCardMetrics(
    val padding: Dp,
    val titleToInfo: Dp,
    val infoGap: Dp,
    val infoRowGap: Dp,
    val badgeHorizontal: Dp,
    val badgeVertical: Dp,
    val starSize: Dp,
    val starGap: Dp,
    val hourglass: Dp,
    val timeGap: Dp,
    val timeStyle: TextStyle,
)

@Composable
private fun rememberCardMetrics(mode: RecipeCardMode): RecipeCardMetrics {
    val typography = MaterialTheme.typography
    return remember(mode, typography) {
        when (mode) {
            RecipeCardMode.ROW -> RecipeCardMetrics(
                padding = LuxDimens.cardPadding,
                titleToInfo = LuxDimens.cardTitleToInfo,
                infoGap = LuxDimens.cardInfoGap,
                infoRowGap = LuxDimens.cardInfoRowGap,
                badgeHorizontal = LuxDimens.badgeHorizontal,
                badgeVertical = LuxDimens.badgeVertical,
                starSize = LuxDimens.starSize,
                starGap = LuxDimens.starGap,
                hourglass = LuxDimens.hourglassSize,
                timeGap = LuxDimens.timeGap,
                timeStyle = typography.labelMedium,
            )
            RecipeCardMode.GRID -> RecipeCardMetrics(
                padding = LuxDimens.gridCardPadding,
                titleToInfo = LuxDimens.gridTitleToInfo,
                infoGap = LuxDimens.gridInfoGap,
                infoRowGap = LuxDimens.gridInfoRowGap,
                badgeHorizontal = LuxDimens.gridBadgeHorizontal,
                badgeVertical = LuxDimens.gridBadgeVertical,
                starSize = LuxDimens.gridStarSize,
                starGap = LuxDimens.gridStarGap,
                hourglass = LuxDimens.gridHourglassSize,
                timeGap = LuxDimens.gridTimeGap,
                timeStyle = CardTimeGridStyle,
            )
        }
    }
}

/**
 * One recipe card for rows and grids: photo, dark bottom gradient, name,
 * difficulty pill with three stars, and hourglass with cook time.
 * At large font scale the card can grow taller than its design size, so text is never cut.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun RecipeCard(
    recipe: Recipe,
    mode: RecipeCardMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = rememberAnimationsEnabled(),
    starStartDelayMillis: Long = 140L,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val picker = LocalCategoryPicker.current
    val metrics = rememberCardMetrics(mode)
    val interactionSource = remember { MutableInteractionSource() }
    val chooseCategoriesLabel = stringResource(R.string.cd_choose_categories)
    val pickRecipe: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        picker(PickerRequest(SavedItemRef.recipe(recipe.id), title = recipeTitle(recipe.name, uppercase = false)))
    }
    val imageRequest = remember(recipe.imageRef) {
        ImageRequest.Builder(context)
            .data(recipe.imageRef.takeIf { it.isNotBlank() })
            .crossfade(true)
            .build()
    }
    val difficultyLabel = stringResource(recipe.difficulty.labelRes)
    val difficultyDescription = stringResource(R.string.cd_recipe_difficulty, difficultyLabel)
    val photoDescription = stringResource(R.string.cd_recipe_photo, recipe.name)
    val extraHeight = LuxDimens.cardFontScaleExtra * ((density.fontScale - 1f).coerceIn(0f, 1f))
    val aspectRatio = when (mode) {
        RecipeCardMode.ROW -> LuxDimens.cardRowAspectRatio
        RecipeCardMode.GRID -> LuxDimens.cardGridAspectRatio
    }
    val sizedModifier = when (mode) {
        RecipeCardMode.ROW -> modifier.width(LuxDimens.cardRowWidth)
        RecipeCardMode.GRID -> modifier.fillMaxWidth()
    }

    BoxWithConstraints(modifier = sizedModifier) {
        val minHeight = maxWidth / aspectRatio + extraHeight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .pressScale(interactionSource = interactionSource, pressedScale = LuxDimens.cardPressScale)
                .clip(LuxShapes.card)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onLongClickLabel = chooseCategoriesLabel,
                    onLongClick = pickRecipe,
                    onClick = onClick,
                )
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(chooseCategoriesLabel) {
                            pickRecipe()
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
            if (isPlaceholderImageRef(recipe.imageRef)) {
                RecipePlaceholderPhoto(
                    kind = recipe.kind,
                    seed = recipe.id,
                    modifier = Modifier.matchParentSize(),
                )
            } else {
                AsyncImage(
                    model = imageRequest,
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
                    .padding(metrics.padding),
            ) {
                Text(
                    text = recipe.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.overlayPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(metrics.titleToInfo))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(metrics.infoGap),
                    verticalArrangement = Arrangement.spacedBy(metrics.infoRowGap),
                ) {
                    DifficultyBadge(
                        difficulty = recipe.difficulty,
                        animateStars = animationsEnabled,
                        contentDescription = difficultyDescription,
                        horizontalPadding = metrics.badgeHorizontal,
                        verticalPadding = metrics.badgeVertical,
                        starSize = metrics.starSize,
                        starGap = metrics.starGap,
                        startDelayMillis = starStartDelayMillis,
                    )
                    CookTime(
                        minutes = recipe.cookTimeMinutes,
                        style = metrics.timeStyle,
                        iconSize = metrics.hourglass,
                        gap = metrics.timeGap,
                    )
                }
            }
        }
    }
}

@Composable
private fun CookTime(
    minutes: Int,
    style: TextStyle,
    iconSize: Dp,
    gap: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.HourglassEmpty,
            contentDescription = null,
            tint = colors.overlayPrimary,
            modifier = Modifier.size(iconSize),
        )
        Spacer(modifier = Modifier.width(gap))
        Text(
            text = stringResource(R.string.cook_time_minutes, minutes),
            style = style,
            color = colors.overlayPrimary,
            maxLines = 1,
            softWrap = false,
        )
    }
}
