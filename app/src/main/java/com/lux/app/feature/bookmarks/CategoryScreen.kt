package com.lux.app.feature.bookmarks

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lux.app.R
import com.lux.app.core.designsystem.component.entranceTransform
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.component.rememberEntranceProgress
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.data.settings.DoughPreferencesRepository
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.model.Category
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemContent
import com.lux.app.domain.model.isSavedItemVisible
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.NoteRepository
import com.lux.app.domain.repository.SettingsRepository
import com.lux.app.feature.components.AppTopBar
import com.lux.app.feature.components.EmptyState
import com.lux.app.feature.components.SearchBar
import com.lux.app.feature.redesign.SearchPopupContent
import com.lux.app.feature.redesign.SearchPopupPanel
import com.lux.app.feature.redesign.SearchPopupRow
import com.lux.app.feature.redesign.SearchPopupViewModel
import com.lux.app.feature.redesign.searchFieldTap
import com.lux.app.feature.navigation.BottomChromeState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CategoryUiState(
    val category: Category? = null,
    /** Saved items in this category, newest added first. */
    val items: List<SavedItem> = emptyList(),
    val isLoaded: Boolean = false,
    /** Recipe notes keyed by recipe id, so search can look inside them. */
    val notes: Map<String, String> = emptyMap(),
)

@HiltViewModel
class CategoryViewModel @Inject constructor(
    private val repository: BookmarkRepository,
    private val doughPreferences: DoughPreferencesRepository,
    savedStateHandle: SavedStateHandle,
    settingsRepository: SettingsRepository,
    noteRepository: NoteRepository,
) : ViewModel() {

    private val categoryId: String = savedStateHandle.get<String>("categoryId").orEmpty()

    private val _openDough = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val openDoughEvents = _openDough.asSharedFlow()

    val uiState: StateFlow<CategoryUiState> = combine(
        repository.observeCategory(categoryId),
        repository.observeCategoryItems(categoryId),
        settingsRepository.settings,
        noteRepository.observeAllNotes(),
    ) { category, items, settings, notes ->
        CategoryUiState(
            category = category,
            items = items.filter { settings.isSavedItemVisible(it) },
            isLoaded = true,
            notes = notes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CategoryUiState(),
    )

    init {
        // Opening a category counts as using it, so it moves to the front of the recent tiles.
        if (categoryId.isNotBlank()) {
            viewModelScope.launch {
                runCatching { repository.markCategoryUsed(categoryId) }
            }
        }
    }

    /** Restores the dough configuration, then asks the app to open Dough Maker. */
    fun openDough(config: DoughConfig) {
        viewModelScope.launch {
            doughPreferences.setConfig(config)
            _openDough.tryEmit(Unit)
        }
    }
}

/** Category page. Same layout as the All Recipes page: back, category name, search, saved items. */
@Composable
fun CategoryRoute(
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenDough: () -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    viewModel: CategoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.openDoughEvents.collect { onOpenDough() }
    }
    // A deleted or merged-away category goes back to the previous page.
    LaunchedEffect(state.isLoaded, state.category) {
        if (state.isLoaded && state.category == null) onBack()
    }

    CategoryScreen(
        state = state,
        onBack = onBack,
        onRecipeClick = onRecipeClick,
        onOpenLesson = onOpenLesson,
        onOpenDough = viewModel::openDough,
        chrome = chrome,
        modifier = modifier,
    )
}

@Composable
fun CategoryScreen(
    state: CategoryUiState,
    onBack: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenDough: (DoughConfig) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val animationsEnabled = rememberAnimationsEnabled()
    val density = LocalDensity.current
    val gridState = rememberLazyGridState()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance
    val gridBottomPadding = if (imeBottom > 0.dp) {
        imeBottom + LuxDimens.bottomContentClearance
    } else {
        bottomClearance
    }

    val title = (state.category?.name ?: "").uppercase()
    var query by rememberSaveable { mutableStateOf("") }
    val search = remember(state.items, query, state.notes) {
        searchSavedItems(state.items, query, { item -> savedItemName(context, item) }, state.notes)
    }
    val filtered = search.items
    val searchPopupViewModel: SearchPopupViewModel = hiltViewModel()
    val recentSearches by searchPopupViewModel.recent.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var popupOpen by remember { mutableStateOf(false) }
    var searchBarBounds by remember { mutableStateOf<Rect?>(null) }
    var rootTop by remember { mutableStateOf(0f) }
    val popup = SearchPopupContent(
        rows = if (query.isNotBlank()) {
            search.items.take(4).map { item ->
                SearchPopupRow.SavedRow(item) {
                    when (val content = item.content) {
                        is SavedItemContent.RecipeItem -> onRecipeClick(content.recipe.id)
                        is SavedItemContent.DoughItem -> onOpenDough(content.dough.config)
                        is SavedItemContent.LessonItem -> onOpenLesson(content.lesson.id)
                    }
                }
            }
        } else {
            emptyList()
        },
        total = if (query.isNotBlank()) search.items.size else 0,
        correction = if (query.isNotBlank()) search.correction else null,
        onCorrection = { query = it },
    )
    val popupVisible = popupOpen && (query.isBlank() || popup.hasTypingContent)
    val closePopup: (Boolean) -> Unit = { clearFocus ->
        popupOpen = false
        if (clearFocus) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }
    val recordSearch: (String) -> Unit = { text ->
        val trimmed = text.trim()
        if (trimmed.isNotEmpty()) searchPopupViewModel.add(trimmed)
    }
    BackHandler(enabled = popupVisible) { closePopup(true) }
    val categoryIsEmpty = state.items.isEmpty()
    val emptyTitle = stringResource(
        if (categoryIsEmpty) R.string.category_empty_title else R.string.bookmarks_search_empty_title,
    )
    val emptyBody = stringResource(
        if (categoryIsEmpty) R.string.category_empty_body else R.string.bookmarks_search_empty_body,
    )
    val emptyIcon: ImageVector = if (categoryIsEmpty) {
        Icons.Rounded.BookmarkBorder
    } else {
        Icons.Rounded.SearchOff
    }

    val fadeDistancePx = with(density) { LuxDimens.sectionTitleScrollDistance.toPx() }
    val titleShiftPx = with(density) { LuxDimens.sectionTitleScrollShift.toPx() }
    val scrollProgress = remember(gridState, fadeDistancePx) {
        derivedStateOf {
            val scrolled = gridState.firstVisibleItemIndex * fadeDistancePx +
                gridState.firstVisibleItemScrollOffset
            (scrolled / fadeDistancePx).coerceIn(0f, 1f)
        }
    }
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .nestedScroll(chrome.nestedScrollConnection)
            .onGloballyPositioned { rootTop = it.positionInRoot().y },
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
                val availableWidth = contentWidth - LuxDimens.gridHorizontal * 2
                val columns = gridColumnsFor(availableWidth)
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
                        query = query,
                        onQueryChange = { query = it },
                        onClear = { query = "" },
                        onSubmit = {
                            recordSearch(query)
                            closePopup(true)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LuxDimens.searchHorizontal)
                            .searchFieldTap { popupOpen = true }
                            .onGloballyPositioned { searchBarBounds = it.boundsInRoot() },
                    )
                    Spacer(modifier = Modifier.height(LuxDimens.searchToGrid))
                    val hasResults = filtered.isNotEmpty()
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
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            state = gridState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = LuxDimens.gridHorizontal,
                                end = LuxDimens.gridHorizontal,
                                bottom = gridBottomPadding,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(LuxDimens.gridGapHorizontal),
                            verticalArrangement = Arrangement.spacedBy(LuxDimens.gridGapVertical),
                        ) {
                            itemsIndexed(
                                items = filtered,
                                key = { _, item -> "${item.ref.type.name}_${item.ref.id}" },
                            ) { index, item ->
                                val staggerIndex = index.coerceAtMost(8)
                                val progress = rememberEntranceProgress(
                                    key = "category_${item.ref.type.name}_${item.ref.id}",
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
                        EmptyOverlay(
                            visible = !hasResults,
                            title = emptyTitle,
                            body = emptyBody,
                            icon = emptyIcon,
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }
                }
            }
        }
        val bounds = searchBarBounds
        if (popupVisible && bounds != null) {
            val barBottomDp = with(density) { (bounds.bottom - rootTop).toDp() }
            val popupTopDp = barBottomDp + RedesignDimens.popupTopGap
            val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
            val maxPanelHeight = (screenHeightDp - imeBottom - popupTopDp - 8.dp).coerceAtLeast(120.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxSize()
                    .padding(top = barBottomDp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { closePopup(true) },
                    )
                    .background(Color.Black.copy(alpha = 0.10f)),
            )
            SearchPopupPanel(
                query = query,
                content = popup,
                recent = recentSearches,
                onRecentClick = { text ->
                    recordSearch(text)
                    query = text
                    closePopup(true)
                },
                onRecentRemove = { searchPopupViewModel.remove(it) },
                onRecentClear = { searchPopupViewModel.clear() },
                onPopularClick = { text ->
                    recordSearch(text)
                    query = text
                    closePopup(true)
                },
                onRowClick = { row ->
                    recordSearch(query)
                    closePopup(true)
                    row.onClick()
                },
                onSeeAllClick = {
                    recordSearch(query)
                    closePopup(true)
                },
                onCookClick = {},
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(
                        top = popupTopDp,
                        start = LuxDimens.searchHorizontal,
                        end = LuxDimens.searchHorizontal,
                    )
                    .fillMaxWidth(),
                maxHeight = maxPanelHeight,
            )
        }
    }
}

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
