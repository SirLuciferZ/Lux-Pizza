package com.lux.app.feature.bookmarks

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.entranceTransform
import com.lux.app.core.designsystem.component.pressScale
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.component.rememberEntranceProgress
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.model.Category
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemContent
import com.lux.app.feature.components.AppTopBar
import com.lux.app.feature.components.EmptyState
import com.lux.app.feature.components.SearchBar
import com.lux.app.feature.doughmaker.DoughSnackbarHost
import java.util.Locale

/**
 * Bookmarks tab root. Top bar with back to Home, "CATEGORIES >" opens All Categories,
 * a 2x2 grid of the four most recently used categories, the search bar, then the
 * ALL BOOKMARKS grid with every bookmarked recipe and saved dough, newest first.
 */
@Composable
fun BookmarksRoute(
    onBack: () -> Unit,
    onOpenAllCategories: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onRecipeClick: (String) -> Unit,
    onOpenIngredient: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenDough: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BookmarksViewModel = hiltViewModel(),
    actionsViewModel: CategoryActionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val categories by actionsViewModel.categories.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var dialog by remember { mutableStateOf<CategoryDialogState?>(null) }

    LaunchedEffect(Unit) {
        viewModel.openDoughEvents.collect { onOpenDough() }
    }
    CategoryEventsEffect(viewModel = actionsViewModel, snackbarHostState = snackbarHostState)

    Box(modifier = modifier.fillMaxSize()) {
        BookmarksScreen(
            state = state,
            onBack = onBack,
            onOpenAllCategories = onOpenAllCategories,
            onOpenCategory = onOpenCategory,
            onRecipeClick = onRecipeClick,
            onOpenIngredient = onOpenIngredient,
            onOpenLesson = onOpenLesson,
            onOpenDough = viewModel::openDough,
            onEditCategory = { dialog = CategoryDialogState.Edit(it) },
            onMergeCategory = { dialog = CategoryDialogState.Merge(it) },
            onDeleteCategory = { dialog = CategoryDialogState.Delete(it) },
        )
        CategoryDialogs(
            dialog = dialog,
            categories = categories,
            viewModel = actionsViewModel,
            onDismiss = { dialog = null },
        )
        DoughSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = LuxDimens.bottomBarHeight +
                        LuxDimens.archRise +
                        LuxDimens.doughSnackbarBottomGap,
                ),
        )
    }
}

@Composable
fun BookmarksScreen(
    state: BookmarksUiState,
    onBack: () -> Unit,
    onOpenAllCategories: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onRecipeClick: (String) -> Unit,
    onOpenIngredient: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenDough: (DoughConfig) -> Unit,
    onEditCategory: (Category) -> Unit,
    onMergeCategory: (Category) -> Unit,
    onDeleteCategory: (Category) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val animationsEnabled = rememberAnimationsEnabled()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance
    val gridState = rememberLazyGridState()
    var query by rememberSaveable { mutableStateOf("") }
    val needle = query.trim()
    val filtered = remember(state.allItems, query) {
        if (needle.isEmpty()) {
            state.allItems
        } else {
            state.allItems.filter { item ->
                savedItemName(context, item).contains(needle, ignoreCase = true)
            }
        }
    }
    val emptyTitle = stringResource(
        if (state.allItems.isEmpty()) {
            R.string.bookmarks_empty_title
        } else {
            R.string.bookmarks_search_empty_title
        },
    )
    val emptyBody = stringResource(
        if (state.allItems.isEmpty()) {
            R.string.bookmarks_empty_body
        } else {
            R.string.bookmarks_search_empty_body
        },
    )
    val emptyIcon = if (state.allItems.isEmpty()) Icons.Rounded.BookmarkBorder else Icons.Rounded.SearchOff

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                    ),
                ),
            contentAlignment = Alignment.TopCenter,
        ) {
            val contentWidth = minOf(maxWidth, LuxDimens.contentMaxWidth)
            val columns = gridColumnsFor(contentWidth - LuxDimens.gridHorizontal * 2)
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = gridState,
                modifier = Modifier
                    .widthIn(max = LuxDimens.contentMaxWidth)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = LuxDimens.gridHorizontal,
                    end = LuxDimens.gridHorizontal,
                    bottom = bottomClearance,
                ),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(
                    LuxDimens.gridGapHorizontal,
                ),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(
                    LuxDimens.gridGapVertical,
                ),
            ) {
                // Category tiles stay two per row whatever the column count is.
                val categorySpan = if (columns % 2 == 0) columns / 2 else 1

                item(key = "top_bar", span = { GridItemSpan(maxLineSpan) }) {
                    val progress = rememberEntranceProgress(
                        key = "top_bar",
                        enabled = animationsEnabled,
                        index = 0,
                        stepMillis = 55L,
                    )
                    AppTopBar(
                        showBack = true,
                        onBack = onBack,
                        animationsEnabled = animationsEnabled,
                        modifier = Modifier
                            .offset(x = -LuxDimens.gridHorizontal)
                            .entranceTransform(progress),
                    )
                }

                item(key = "categories_heading", span = { GridItemSpan(maxLineSpan) }) {
                    val progress = rememberEntranceProgress(
                        key = "categories_heading",
                        enabled = animationsEnabled,
                        index = 1,
                        stepMillis = 55L,
                    )
                    CategoriesHeading(
                        onClick = onOpenAllCategories,
                        modifier = Modifier.entranceTransform(progress),
                    )
                }

                itemsIndexed(
                    items = state.recentCategories,
                    key = { _, item -> "recent_category_${item.category.id}" },
                    span = { _, _ -> GridItemSpan(categorySpan) },
                ) { index, item ->
                    val progress = rememberEntranceProgress(
                        key = "recent_category_${item.category.id}",
                        enabled = animationsEnabled,
                        index = index + 2,
                        stepMillis = 55L,
                    )
                    CategoryTile(
                        category = item.category,
                        items = item.items,
                        onClick = { onOpenCategory(item.category.id) },
                        onEdit = { onEditCategory(item.category) },
                        onMerge = { onMergeCategory(item.category) },
                        onDelete = { onDeleteCategory(item.category) },
                        animationsEnabled = animationsEnabled,
                        modifier = Modifier
                            .animateItem()
                            .entranceTransform(progress),
                    )
                }

                item(key = "search", span = { GridItemSpan(maxLineSpan) }) {
                    val progress = rememberEntranceProgress(
                        key = "search",
                        enabled = animationsEnabled,
                        index = 3,
                        stepMillis = 55L,
                    )
                    SearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        onClear = { query = "" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = LuxDimens.bookmarkSearchTop)
                            .entranceTransform(progress),
                    )
                }

                item(key = "all_heading", span = { GridItemSpan(maxLineSpan) }) {
                    val progress = rememberEntranceProgress(
                        key = "all_heading",
                        enabled = animationsEnabled,
                        index = 4,
                        stepMillis = 55L,
                    )
                    Text(
                        text = stringResource(R.string.bookmarks_all_heading)
                            .uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.sectionTitle,
                        modifier = Modifier
                            .padding(top = LuxDimens.bookmarkSectionTitleTop)
                            .entranceTransform(progress),
                    )
                }

                if (filtered.isEmpty()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            title = emptyTitle,
                            body = emptyBody,
                            icon = emptyIcon,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = LuxDimens.placeholderHorizontal,
                                    end = LuxDimens.placeholderHorizontal,
                                    top = LuxDimens.emptyTop,
                                ),
                        )
                    }
                } else {
                    itemsIndexed(
                        items = filtered,
                        key = { _, item -> "saved_${item.ref.type.name}_${item.ref.id}" },
                    ) { index, item ->
                        val staggerIndex = index.coerceAtMost(8)
                        val progress = rememberEntranceProgress(
                            key = "saved_${item.ref.type.name}_${item.ref.id}",
                            enabled = animationsEnabled,
                            index = staggerIndex,
                            stepMillis = 45L,
                            baseDelayMillis = 70L,
                        )
                        SavedItemCard(
                            item = item,
                            onClick = {
                                when (val content = item.content) {
                                    is SavedItemContent.RecipeItem -> onRecipeClick(content.recipe.id)
                                    is SavedItemContent.DoughItem -> onOpenDough(content.dough.config)
                                    is SavedItemContent.MadeIngredientItem ->
                                        onOpenIngredient(content.ingredient.id)
                                    is SavedItemContent.LessonItem -> onOpenLesson(content.lesson.id)
                                }
                            },
                            animationsEnabled = animationsEnabled,
                            starStartDelayMillis = 140L + 70L + staggerIndex * 45L,
                            modifier = Modifier
                                .animateItem()
                                .entranceTransform(progress),
                        )
                    }
                }
            }
        }
    }
}

/** "CATEGORIES >" heading. Tapping it opens All Categories. */
@Composable
private fun CategoriesHeading(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val description = stringResource(R.string.cd_open_categories)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = LuxDimens.categoryAddButton)
            .pressScale(
                interactionSource = interactionSource,
                pressedScale = LuxDimens.menuRowPressScale,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.bookmarks_categories_heading)
                .uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.sectionTitle,
        )
        Spacer(modifier = Modifier.width(LuxDimens.sectionTitleGap))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.sectionChevron,
            modifier = Modifier
                .size(LuxDimens.categoryHeadingChevron)
                .graphicsLayer { translationX = 0f },
        )
    }
}
