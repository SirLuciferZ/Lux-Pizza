package com.lux.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.components.MAX_ROW_RECIPES
import com.lux.app.feature.components.isPlaceholderImageRef
import com.lux.app.feature.components.rememberSectionTitle
import com.lux.app.feature.redesign.HomeCircle
import com.lux.app.feature.redesign.RedesignCategoryCircle
import com.lux.app.feature.redesign.RedesignEmptyState
import com.lux.app.feature.redesign.RedesignMoreCard
import com.lux.app.feature.redesign.RedesignPhotoCard
import com.lux.app.feature.redesign.RedesignSectionHeading
import com.lux.app.feature.redesign.matches
import com.lux.app.feature.redesign.recipeMeta
import com.lux.app.feature.redesign.recipeTimeMeta
import com.lux.app.feature.redesign.recipeTitle

/** Image model for a recipe card: placeholder refs stay strings, real refs become Coil requests. */
@Composable
fun rememberRecipeImageModel(recipe: Recipe): Any? {
    val context = LocalContext.current
    return remember(recipe.imageRef) {
        when {
            recipe.imageRef.isBlank() -> null
            isPlaceholderImageRef(recipe.imageRef) -> recipe.imageRef
            else -> ImageRequest.Builder(context)
                .data(recipe.imageRef)
                .crossfade(true)
                .build()
        }
    }
}

/** Long press on a recipe card opens the category picker, like the old cards. */
@Composable
fun rememberRecipeLongClick(recipe: Recipe): () -> Unit {
    val haptic = LocalHapticFeedback.current
    val picker = LocalCategoryPicker.current
    return remember(recipe.id, haptic, picker) {
        {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            picker(PickerRequest(SavedItemRef.recipe(recipe.id)))
        }
    }
}

/** The five Home circles: Pizza, Spicy, Dough, Bakery, Drinks. Sideways scroll. */
@Composable
fun HomeCirclesRow(
    recipes: List<Recipe>,
    selected: HomeCircle,
    onSelected: (HomeCircle) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = RedesignDimens.pageHorizontal),
        horizontalArrangement = Arrangement.spacedBy(RedesignDimens.circleGap),
    ) {
        items(items = HomeCircle.entries, key = { it.name }) { circle ->
            val sample = remember(recipes, circle) {
                val matching = recipes.filter { circle.matches(it) }
                matching.firstOrNull { it.imageRef.isNotBlank() } ?: matching.firstOrNull()
            }
            val imageModel = sample?.let { rememberRecipeImageModel(it) }
            RedesignCategoryCircle(
                label = circle.label,
                imageModel = imageModel,
                selected = circle == selected,
                onClick = { onSelected(circle) },
                placeholderKind = sample?.kind ?: circle.placeholderKind(),
                placeholderSeed = sample?.id ?: circle.name,
            )
        }
    }
}

private fun HomeCircle.placeholderKind(): RecipeKind = when (this) {
    HomeCircle.PIZZA, HomeCircle.SPICY -> RecipeKind.PIZZA
    HomeCircle.DOUGH -> RecipeKind.DOUGH
    HomeCircle.BAKERY -> RecipeKind.BAKERY
    HomeCircle.DRINKS -> RecipeKind.DRINK
}

/**
 * "Today's picks": big card 250 high (title 32, "time · difficulty") and up to two small
 * cards 126×120 (title 19, time only).
 */
@Composable
fun HomeTodaysPicks(
    picks: List<Recipe>,
    onRecipeClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (picks.isEmpty()) return
    val chooseCategories = stringResource(R.string.cd_choose_categories)
    Column(modifier = modifier.fillMaxWidth()) {
        RedesignSectionHeading(title = stringResource(R.string.redesign_todays_picks))
        Spacer(modifier = Modifier.height(RedesignDimens.sectionHeadingBottom))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = RedesignDimens.pageHorizontal),
            horizontalArrangement = Arrangement.spacedBy(RedesignDimens.cardGap),
        ) {
            val big = picks[0]
            RedesignPhotoCard(
                title = recipeTitle(big.name, uppercase = true),
                meta = recipeMeta(big),
                imageModel = rememberRecipeImageModel(big),
                placeholderKind = big.kind,
                placeholderSeed = big.id,
                titleStyle = RedesignType.bigPickTitle.copy(lineBreak = LineBreak.Heading),
                titleMaxLines = 2,
                onClick = { onRecipeClick(big.id) },
                onLongClick = rememberRecipeLongClick(big),
                longClickLabel = chooseCategories,
                modifier = Modifier
                    .width(RedesignDimens.bigPickWidth)
                    .height(RedesignDimens.bigPickHeight),
            )
            val small = picks.drop(1).take(2)
            if (small.isNotEmpty()) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(RedesignDimens.cardGap),
                ) {
                    small.forEach { recipe ->
                        RedesignPhotoCard(
                            title = recipeTitle(recipe.name, uppercase = true),
                            meta = recipeTimeMeta(recipe),
                            imageModel = rememberRecipeImageModel(recipe),
                            placeholderKind = recipe.kind,
                            placeholderSeed = recipe.id,
                            titleStyle = RedesignType.smallPickTitle.copy(lineBreak = LineBreak.Heading),
                            titleMaxLines = 2,
                            onClick = { onRecipeClick(recipe.id) },
                            onLongClick = rememberRecipeLongClick(recipe),
                            longClickLabel = chooseCategories,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(RedesignDimens.smallPickHeight),
                        )
                    }
                }
            }
        }
    }
}

/** One Home row: heading + "All →", 150×200 cards, More card at the end. */
@Composable
fun HomeRecipeRow(
    row: HomeRowUi,
    onRecipeClick: (String) -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chooseCategories = stringResource(R.string.cd_choose_categories)
    val title = sentenceCase(rememberSectionTitle(row.id, row.titleKey))
    val recipes = remember(row.recipes) { row.recipes.take(MAX_ROW_RECIPES) }
    Column(modifier = modifier.fillMaxWidth()) {
        RedesignSectionHeading(title = title, onAllClick = onMoreClick)
        Spacer(modifier = Modifier.height(RedesignDimens.sectionHeadingBottom))
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = RedesignDimens.pageHorizontal),
            horizontalArrangement = Arrangement.spacedBy(RedesignDimens.cardGap),
        ) {
            items(items = recipes, key = { it.id }) { recipe ->
                RedesignPhotoCard(
                    title = recipeTitle(recipe.name, uppercase = true),
                    meta = recipeTimeMeta(recipe),
                    imageModel = rememberRecipeImageModel(recipe),
                    placeholderKind = recipe.kind,
                    placeholderSeed = recipe.id,
                    onClick = { onRecipeClick(recipe.id) },
                    onLongClick = rememberRecipeLongClick(recipe),
                    longClickLabel = chooseCategories,
                    modifier = Modifier
                        .width(RedesignDimens.rowCardWidth)
                        .height(RedesignDimens.rowCardHeight),
                )
            }
            item(key = "more_${row.id}") {
                RedesignMoreCard(
                    sectionTitle = title,
                    onClick = onMoreClick,
                    modifier = Modifier
                        .width(RedesignDimens.rowCardWidth)
                        .height(RedesignDimens.rowCardHeight),
                )
            }
        }
    }
}

/** Empty Home feed: different words when a search is active. */
@Composable
fun HomeEmptyState(
    searching: Boolean,
    modifier: Modifier = Modifier,
) {
    RedesignEmptyState(
        title = stringResource(
            if (searching) R.string.redesign_empty_search_title else R.string.redesign_empty_home_title,
        ),
        body = stringResource(
            if (searching) R.string.redesign_empty_search_body else R.string.redesign_empty_home_body,
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = RedesignDimens.emptyTop, start = 32.dp, end = 32.dp),
    )
}

/** "Quick Bake" → "Quick bake", "Easy Options" → "Easy options", "Weekend Picks" → "Weekend picks". */
internal fun sentenceCase(title: String): String =
    title.lowercase().replaceFirstChar { it.uppercaseChar() }
