package com.lux.app.feature.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lux.app.core.designsystem.component.entranceTransform
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.component.rememberEntranceProgress
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.domain.model.Recipe

/** Only the first visible cards get a stagger delay, so long results stay fast. */
private const val GRID_STAGGER_LIMIT = 8
private const val GRID_STAGGER_STEP_MS = 45L
private const val GRID_STAGGER_BASE_DELAY_MS = 70L

/**
 * Grid of grid-size recipe cards. Cards use animateItem, so they fade, slide and
 * reorder smoothly when search results change.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecipeGrid(
    recipes: List<Recipe>,
    columns: Int,
    onRecipeClick: (String) -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = state,
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(LuxDimens.gridGapHorizontal),
        verticalArrangement = Arrangement.spacedBy(LuxDimens.gridGapVertical),
    ) {
        itemsIndexed(
            items = recipes,
            key = { _, recipe -> recipe.id },
        ) { index, recipe ->
            val staggerIndex = index.coerceAtMost(GRID_STAGGER_LIMIT)
            val progress = rememberEntranceProgress(
                key = "grid_${recipe.id}",
                enabled = animationsEnabled,
                index = staggerIndex,
                stepMillis = GRID_STAGGER_STEP_MS,
                baseDelayMillis = GRID_STAGGER_BASE_DELAY_MS,
            )
            RecipeCard(
                recipe = recipe,
                mode = RecipeCardMode.GRID,
                onClick = { onRecipeClick(recipe.id) },
                animationsEnabled = animationsEnabled,
                starStartDelayMillis = 140L + GRID_STAGGER_BASE_DELAY_MS + staggerIndex * GRID_STAGGER_STEP_MS,
                modifier = Modifier
                    .animateItem()
                    .entranceTransform(progress),
            )
        }
    }
}
