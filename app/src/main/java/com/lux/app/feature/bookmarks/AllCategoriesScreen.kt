package com.lux.app.feature.bookmarks

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lux.app.R
import com.lux.app.core.designsystem.component.entranceTransform
import com.lux.app.core.designsystem.component.pressScale
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.component.rememberEntranceProgress
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxShapes
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.model.Category
import com.lux.app.domain.model.isSavedItemVisible
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.SettingsRepository
import com.lux.app.feature.components.AppTopBar
import com.lux.app.feature.doughmaker.DoughSnackbarHost
import com.lux.app.feature.navigation.BottomChromeState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AllCategoriesViewModel @Inject constructor(
    private val repository: BookmarkRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val categories: StateFlow<List<CategoryWithItems>> = combine(
        repository.categories,
        repository.savedItems,
        settingsRepository.settings,
    ) { categories, items, settings ->
        val visibleItems = items.filter { settings.isSavedItemVisible(it) }
        categories.map { category ->
            CategoryWithItems(
                category = category,
                items = visibleItems.filter { item -> category.id in item.categoryIds },
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun markOpened(categoryId: String) {
        viewModelScope.launch { repository.markCategoryUsed(categoryId) }
    }
}

/** All Categories sub-page: top bar with back, heading with "+", two-column list of tiles. */
@Composable
fun AllCategoriesRoute(
    onBack: () -> Unit,
    onOpenCategory: (String) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    viewModel: AllCategoriesViewModel = hiltViewModel(),
    actionsViewModel: CategoryActionsViewModel = hiltViewModel(),
) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val allCategories by actionsViewModel.categories.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var dialog by remember { mutableStateOf<CategoryDialogState?>(null) }

    CategoryEventsEffect(viewModel = actionsViewModel, snackbarHostState = snackbarHostState)

    Box(modifier = modifier.fillMaxSize()) {
        AllCategoriesScreen(
            categories = categories,
            onBack = onBack,
            onOpenCategory = { categoryId ->
                viewModel.markOpened(categoryId)
                onOpenCategory(categoryId)
            },
            onCreateCategory = { dialog = CategoryDialogState.New },
            onEditCategory = { dialog = CategoryDialogState.Edit(it) },
            onMergeCategory = { dialog = CategoryDialogState.Merge(it) },
            onDeleteCategory = { dialog = CategoryDialogState.Delete(it) },
            chrome = chrome,
        )
        CategoryDialogs(
            dialog = dialog,
            categories = allCategories,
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
fun AllCategoriesScreen(
    categories: List<CategoryWithItems>,
    onBack: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onCreateCategory: () -> Unit,
    onEditCategory: (Category) -> Unit,
    onMergeCategory: (Category) -> Unit,
    onDeleteCategory: (Category) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .nestedScroll(chrome.nestedScrollConnection),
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
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                val contentWidth = minOf(maxWidth, LuxDimens.contentMaxWidth)
                val columns = gridColumnsFor(contentWidth - LuxDimens.gridHorizontal * 2)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier
                        .widthIn(max = LuxDimens.contentMaxWidth)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = LuxDimens.gridHorizontal,
                        end = LuxDimens.gridHorizontal,
                        bottom = bottomClearance,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(LuxDimens.gridGapHorizontal),
                    verticalArrangement = Arrangement.spacedBy(LuxDimens.categoryTileGridGap),
                ) {
                    item(key = "heading", span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 0.dp,
                                    end = 0.dp,
                                    top = LuxDimens.pageTitleTop,
                                    bottom = 0.dp,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.all_categories_title)
                                    .uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.topBarContent,
                                modifier = Modifier.weight(1f),
                            )
                            AddCategoryButton(onClick = onCreateCategory)
                        }
                    }
                    itemsIndexed(
                        items = categories,
                        key = { _, item -> item.category.id },
                    ) { index, item ->
                        val progress = rememberEntranceProgress(
                            key = "all_category_${item.category.id}",
                            enabled = animationsEnabled,
                            index = index.coerceAtMost(8),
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
                }
            }
        }
    }
}

/** "+" button at the right of the title row. 48 dp touch area. */
@Composable
private fun AddCategoryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val label = stringResource(R.string.cd_create_category)
    Box(
        modifier = modifier
            .size(LuxDimens.categoryAddButton)
            .pressScale(
                interactionSource = interactionSource,
                pressedScale = if (animationsEnabled) 0.86f else 1f,
            )
            .clip(LuxShapes.pill)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = colors.topBarContent,
            modifier = Modifier.size(LuxDimens.categoryAddIcon),
        )
    }
}
