package com.lux.app.feature.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lux.app.R
import com.lux.app.core.designsystem.component.entranceTransform
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.component.rememberEntranceProgress
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxShapes
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.core.locale.mirrorInRtl

/** Rows show up to this many recipes, then the "more" card. The section page shows all. */
const val MAX_ROW_RECIPES = 6

private const val ROW_STAGGER_STEP_MS = 90L
private const val CARD_STAGGER_STEP_MS = 45L
private const val CARD_START_OFFSET_MS = 60L

/**
 * One row: title with chevron (opens the section page), then a horizontal list of
 * row-size recipe cards and a "more" card at the end. Hidden when the section is empty.
 */
@Composable
fun RecipeSection(
    section: RecipeSectionUi,
    animationsEnabled: Boolean,
    onMoreClick: () -> Unit,
    onRecipeClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    entranceIndex: Int = 0,
    horizontalInset: Dp = LuxDimens.screenHorizontal,
) {
    if (section.recipes.isEmpty()) return
    val colors = LuxTheme.colors
    val density = LocalDensity.current
    val title = rememberSectionTitle(section.id, section.titleKey).uppercase()
    val sectionDescription = stringResource(R.string.cd_more_recipes, title)
    val recipes = remember(section.recipes) { section.recipes.take(MAX_ROW_RECIPES) }

    val titleInteraction = remember { MutableInteractionSource() }
    val titlePressed by titleInteraction.collectIsPressedAsState()
    val chevronShift by animateDpAsState(
        targetValue = if (titlePressed && animationsEnabled) LuxDimens.sectionChevronNudge else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "sectionChevronNudge",
    )
    val baseDelay = entranceIndex.coerceAtMost(6) * ROW_STAGGER_STEP_MS + CARD_START_OFFSET_MS

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(horizontal = horizontalInset)
                .heightIn(min = LuxDimens.sectionTitleMinHeight)
                .clip(LuxShapes.card)
                .clickable(
                    interactionSource = titleInteraction,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onMoreClick,
                )
                .semantics { contentDescription = sectionDescription }
                .padding(vertical = LuxDimens.sectionTitleVertical),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.sectionTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(modifier = Modifier.width(LuxDimens.sectionTitleGap))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.sectionChevron,
                modifier = Modifier
                    .size(LuxDimens.sectionArrowSize)
                    .mirrorInRtl()
                    .graphicsLayer {
                        translationX = with(density) { chevronShift.toPx() }
                    },
            )
        }

        Spacer(modifier = Modifier.height(LuxDimens.sectionCardsTop))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = horizontalInset),
            horizontalArrangement = Arrangement.spacedBy(LuxDimens.cardGap),
        ) {
            itemsIndexed(
                items = recipes,
                key = { _, recipe -> recipe.id },
            ) { index, recipe ->
                val progress = rememberEntranceProgress(
                    key = "card_${section.id}_${recipe.id}",
                    enabled = animationsEnabled,
                    index = index,
                    stepMillis = CARD_STAGGER_STEP_MS,
                    baseDelayMillis = baseDelay,
                )
                RecipeCard(
                    recipe = recipe,
                    mode = RecipeCardMode.ROW,
                    onClick = { onRecipeClick(recipe.id) },
                    animationsEnabled = animationsEnabled,
                    starStartDelayMillis = 140L + baseDelay + index * CARD_STAGGER_STEP_MS,
                    modifier = Modifier.entranceTransform(progress),
                )
            }

            item(key = "more_${section.id}") {
                val progress = rememberEntranceProgress(
                    key = "more_${section.id}",
                    enabled = animationsEnabled,
                    index = recipes.size,
                    stepMillis = CARD_STAGGER_STEP_MS,
                    baseDelayMillis = baseDelay,
                )
                MoreCard(
                    sectionTitle = title,
                    onClick = onMoreClick,
                    animationsEnabled = animationsEnabled,
                    modifier = Modifier.entranceTransform(progress),
                )
            }
        }
    }
}
