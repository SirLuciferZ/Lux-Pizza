package com.lux.app.feature.section

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.feature.components.AppTopBar
import com.lux.app.feature.components.EmptyState
import com.lux.app.feature.components.LoadErrorState
import com.lux.app.feature.components.LoadingState
import com.lux.app.feature.components.RecipeGrid
import com.lux.app.feature.components.SearchBar
import com.lux.app.feature.components.rememberSectionTitle
import com.lux.app.feature.navigation.BottomChromeState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SectionRoute(
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    chrome: BottomChromeState? = null,
    viewModel: SectionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SectionScreen(
        state = uiState,
        onBack = onBack,
        onRecipeClick = onRecipeClick,
        onQueryChange = viewModel::onQueryChange,
        onClearQuery = viewModel::clearQuery,
        onFilterChange = viewModel::onFilterChange,
        modifier = modifier,
        chrome = chrome,
    )
}

/**
 * Section page: top bar with back, page title, search bar, and a grid of recipe cards.
 * Opened with a section id, the title is that section's title. Opened without one
 * (route "section"), the title is "All Recipes" and all recipes are listed.
 *
 * The search bar stays fixed under the title. Only the grid scrolls; the title fades a
 * little when the grid scrolls, without changing the layout.
 *
 * History reuses this screen with [titleOverride], its own empty texts and icon.
 * With [chrome], the bottom bar hides while the grid scrolls down. No sub-page shows the footer.
 */
@Composable
fun SectionScreen(
    state: SectionUiState,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onFilterChange: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    titleOverride: String? = null,
    emptyTitleOverride: String? = null,
    emptyBodyOverride: String? = null,
    emptyIconOverride: ImageVector? = null,
    chrome: BottomChromeState? = null,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val density = LocalDensity.current
    val gridState = rememberLazyGridState()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance
    // While the keyboard is open the dock and footer stay behind it, so the grid only
    // needs to clear the keyboard. This keeps the grid visible in short landscape windows.
    val gridBottomPadding = if (imeBottom > 0.dp) {
        imeBottom + LuxDimens.bottomContentClearance
    } else {
        bottomClearance
    }

    val baseTitle = when {
        titleOverride != null -> titleOverride
        state.sectionId == null -> stringResource(R.string.all_recipes_title)
        else -> rememberSectionTitle(state.sectionId, state.titleKey)
    }
    val title = baseTitle.uppercase(Locale.getDefault())

    val fadeDistancePx = with(density) { LuxDimens.sectionTitleScrollDistance.toPx() }
    val titleShiftPx = with(density) { LuxDimens.sectionTitleScrollShift.toPx() }
    val scrollProgress = remember(gridState, fadeDistancePx) {
        derivedStateOf {
            val scrolled = gridState.firstVisibleItemIndex * fadeDistancePx +
                gridState.firstVisibleItemScrollOffset
            (scrolled / fadeDistancePx).coerceIn(0f, 1f)
        }
    }

    // Short scale of the grid when the page opens.
    val gridScale = remember { Animatable(if (animationsEnabled) 0.96f else 1f) }
    LaunchedEffect(Unit) {
        if (animationsEnabled) {
            gridScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            )
        } else {
            gridScale.snapTo(1f)
        }
    }

    val hasResults = state.recipes.isNotEmpty()
    val sectionIsEmpty = state.allRecipes.isEmpty()
    val hasActiveFilter = state.selectedFilter != SectionFilters.ALL
    val emptyTitle = emptyTitleOverride ?: stringResource(
        if (sectionIsEmpty) R.string.section_empty_title else R.string.search_empty_title,
    )
    val emptyBody = emptyBodyOverride ?: stringResource(
        when {
            sectionIsEmpty -> R.string.section_empty_body
            hasActiveFilter && state.query.isNotBlank() -> R.string.section_filter_search_empty_body
            hasActiveFilter -> R.string.section_filter_empty_body
            else -> R.string.search_empty_body
        },
    )
    val emptyIconImage = emptyIconOverride ?: if (sectionIsEmpty) {
        Icons.Rounded.LocalPizza
    } else {
        Icons.Rounded.SearchOff
    }
    val scrollChromeModifier = if (chrome != null) {
        Modifier.nestedScroll(chrome.nestedScrollConnection)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(scrollChromeModifier)
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                    ),
                ),
        ) {
            AppTopBar(
                showBack = true,
                onBack = onBack,
                animationsEnabled = animationsEnabled,
            )

            when {
                state.isLoading -> LoadingState(
                    animationsEnabled = animationsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
                state.loadFailed && sectionIsEmpty -> LoadErrorState(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
                else -> BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    // Pick the column count from the width the content really has, so cards stay
                    // close to their design size: 2 on phones, 3 or 4 on tablets and in landscape.
                    val contentWidth = minOf(maxWidth, LuxDimens.contentMaxWidth)
                    val availableWidth = contentWidth - LuxDimens.gridHorizontal * 2
                    val columns = (
                        (availableWidth + LuxDimens.gridGapHorizontal) /
                            (LuxDimens.gridColumnTargetWidth + LuxDimens.gridGapHorizontal)
                        ).roundToInt().coerceIn(
                        LuxDimens.gridColumnsMin,
                        LuxDimens.gridColumnsMax,
                    )
                    Column(
                        modifier = Modifier
                            .widthIn(max = LuxDimens.contentMaxWidth)
                            .fillMaxWidth()
                            .fillMaxHeight(),
                    ) {
                        // The title folds away while the keyboard is open, so the grid gets the room.
                        AnimatedVisibility(
                            visible = imeBottom == 0.dp,
                            enter = fadeIn(animationSpec = tween(200)) +
                                expandVertically(animationSpec = tween(220)),
                            exit = fadeOut(animationSpec = tween(140)) +
                                shrinkVertically(animationSpec = tween(180)),
                        ) {
                            Column {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colors.topBarContent,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .padding(
                                            start = LuxDimens.pageTitleHorizontal,
                                            end = LuxDimens.pageTitleEnd,
                                            top = LuxDimens.pageTitleTop,
                                        )
                                        .graphicsLayer {
                                            val progress = scrollProgress.value
                                            alpha = 1f - LuxDimens.sectionTitleScrollFade * progress
                                            translationY = -titleShiftPx * progress
                                        },
                                )
                                Spacer(modifier = Modifier.height(LuxDimens.pageTitleToSearch))
                            }
                        }
                        SearchBar(
                            query = state.query,
                            onQueryChange = onQueryChange,
                            onClear = onClearQuery,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = LuxDimens.searchHorizontal),
                        )
                        if (state.filterOptions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            SectionFilterChips(
                                options = state.filterOptions,
                                selected = state.selectedFilter,
                                onSelect = onFilterChange,
                                animationsEnabled = animationsEnabled,
                            )
                        }
                        Spacer(modifier = Modifier.height(LuxDimens.searchToGrid))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = gridScale.value
                                    scaleY = gridScale.value
                                },
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            RecipeGrid(
                                recipes = state.recipes,
                                columns = columns,
                                onRecipeClick = onRecipeClick,
                                animationsEnabled = animationsEnabled,
                                state = gridState,
                                contentPadding = PaddingValues(
                                    start = LuxDimens.gridHorizontal,
                                    end = LuxDimens.gridHorizontal,
                                    bottom = gridBottomPadding,
                                ),
                                modifier = Modifier.fillMaxSize(),
                            )
                            EmptyOverlay(
                                visible = !hasResults,
                                title = emptyTitle,
                                body = emptyBody,
                                icon = emptyIconImage,
                                modifier = Modifier.align(Alignment.TopCenter),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionFilterChips(
    options: List<SectionFilterOption>,
    selected: String,
    onSelect: (String) -> Unit,
    animationsEnabled: Boolean,
) {
    val colors = LuxTheme.colors
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        contentPadding = PaddingValues(horizontal = LuxDimens.searchHorizontal),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(options, key = { it.id }) { option ->
            val isSelected = option.id == selected
            val background by animateColorAsState(
                targetValue = if (isSelected) colors.accent else colors.pillSurface,
                animationSpec = tween(if (animationsEnabled) 180 else 0),
                label = "sectionFilterBackground",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.onAccent else colors.pillContent,
                animationSpec = tween(if (animationsEnabled) 180 else 0),
                label = "sectionFilterText",
            )
            val shape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(shape)
                    .background(background, shape)
                    .selectable(
                        selected = isSelected,
                        onClick = { onSelect(option.id) },
                        role = Role.RadioButton,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    )
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(option.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** Animated empty state that floats over the grid. Kept outside ColumnScope so the fade and scale play correctly. */
@Composable
private fun EmptyOverlay(
    visible: Boolean,
    title: String,
    body: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(260, delayMillis = 120)) +
            scaleIn(initialScale = 0.92f, animationSpec = tween(300)),
        exit = fadeOut(animationSpec = tween(140)) +
            scaleOut(targetScale = 0.96f, animationSpec = tween(140)),
    ) {
        EmptyState(
            title = title,
            body = body,
            icon = icon,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = LuxDimens.placeholderHorizontal,
                    end = LuxDimens.placeholderHorizontal,
                    top = LuxDimens.emptyTop,
                ),
        )
    }
}
