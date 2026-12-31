package com.lux.app.feature.redesign

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.luxInputFontFamily
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.feature.navigation.LocalOverlayBlockers
import com.lux.app.feature.profile.ProfileAvatar
import java.util.Calendar
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged
import com.lux.app.core.locale.mirrorInRtl
import com.lux.app.core.locale.LuxLocalizedContent

/** Scroll-linked progress of the collapsing header: 0 = expanded, 1 = collapsed to glass. */
@Stable
class HeaderProgress(
    val back: () -> Float,
    val search: () -> Float,
)

/** Header layout in dp from the top of the screen. */
data class HeaderMetrics(
    val headerHeight: Dp,
    val backTop: Dp,
    val searchTop: Dp,
    val searchBottomPadding: Dp = RedesignDimens.subHeaderBottom,
)

/**
 * Where the header search bar really sits, in root coordinates. The search popup opens below
 * the measured bar instead of a fixed metric so taller Persian text does not shift it under
 * the bar; [restTopPx] is the bar's top at scroll 0 and drives the shrink-to-glass button.
 */
@Stable
class SearchBarBounds {
    var bounds: Rect? = null
    var restTopPx by mutableFloatStateOf(0f)
    var atRest: () -> Boolean = { true }

    fun update(rect: Rect) {
        bounds = rect
        if (atRest() && restTopPx != rect.top) restTopPx = rect.top
    }
}

val LocalSearchBarBounds = staticCompositionLocalOf<SearchBarBounds?> { null }

/**
 * Top padding of the header content: 46 dp, or below the status bar when it is taller
 * (phones with a camera cutout have a 52 dp status bar).
 */
@Composable
fun headerTopPadding(): Dp {
    val density = LocalDensity.current
    val statusBarDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    return maxOf(RedesignDimens.subHeaderTop, statusBarDp + 8.dp)
}

/** Home: red block 300 high, search row starts at 212 (both grow with the top padding). */
@Composable
fun homeHeaderMetrics(): HeaderMetrics {
    val top = headerTopPadding()
    val extra = top - RedesignDimens.homeHeaderTop
    return HeaderMetrics(
        headerHeight = RedesignDimens.homeHeaderHeight + extra,
        backTop = top,
        searchTop = 212.dp + extra,
        searchBottomPadding = 36.dp,
    )
}

/** Sub-pages: top padding, buttons 40, gap 16, title 42 per line, gap 8, subtitle 16, gap 16, search 52, bottom 22. */
@Composable
fun subPageHeaderMetrics(titleLines: Int): HeaderMetrics {
    val top = headerTopPadding()
    val extra = top - RedesignDimens.subHeaderTop
    val lines = titleLines.coerceIn(1, 2)
    return HeaderMetrics(
        headerHeight = 216.dp + 42.dp * lines + extra,
        backTop = top,
        searchTop = 142.dp + 42.dp * lines + extra,
        searchBottomPadding = RedesignDimens.subHeaderBottom,
    )
}

/** Scroll offset of the header in px from a list or grid state whose item 0 is the header. */
fun headerScrollOffsetPx(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    headerHeightPx: Float,
): Float = if (firstVisibleItemIndex == 0) {
    firstVisibleItemScrollOffset.toFloat()
} else {
    headerHeightPx + 1f
}

/**
 * Wraps a screen: the scroll content (with the header as item 0) plus the pinned glass
 * back / search / + buttons, the status-bar scrim, the search overlay and the filter popup.
 *
 * Everything is a pure function of the scroll position: the header scrolls with the
 * content; when its back button reaches the top it stays there as a 48 glass button; the
 * search bar shrinks into a 48 glass button on the right as it reaches the top. No timed
 * animation, no jump, no flicker.
 */
@Composable
fun RedesignHeaderScaffold(
    metrics: HeaderMetrics,
    scrollOffsetPx: () -> Float,
    showBack: Boolean,
    showPlus: Boolean,
    onBack: () -> Unit,
    onPlusClick: (() -> Unit)?,
    query: String,
    onQueryChange: (String) -> Unit,
    searchPlaceholder: String,
    filterActive: Boolean,
    onFilterClick: () -> Unit,
    filterOpen: Boolean,
    filters: RecipeFilters,
    onApplyFilters: (RecipeFilters) -> Unit,
    onDismissFilter: () -> Unit,
    modifier: Modifier = Modifier,
    popup: SearchPopupContent = SearchPopupContent(),
    onPopularPick: ((String) -> Unit)? = null,
    content: @Composable (HeaderProgress, (Rect) -> Unit) -> Unit,
) {
    RedesignHeaderScaffold(
        metrics = metrics,
        scrollOffsetPx = scrollOffsetPx,
        showBack = showBack,
        showPlus = showPlus,
        onBack = onBack,
        onPlusClick = onPlusClick,
        query = query,
        onQueryChange = onQueryChange,
        searchPlaceholder = searchPlaceholder,
        filterActive = filterActive,
        onFilterClick = onFilterClick,
        filterOpen = filterOpen,
        modifier = modifier,
        popup = popup,
        onPopularPick = onPopularPick,
        filterPopup = { anchorBounds ->
            RedesignFilterPopup(
                visible = filterOpen,
                filters = filters,
                anchorBounds = anchorBounds,
                onApply = onApplyFilters,
                onDismiss = onDismissFilter,
            )
        },
        content = content,
    )
}

@Composable
fun RedesignHeaderScaffold(
    metrics: HeaderMetrics,
    scrollOffsetPx: () -> Float,
    showBack: Boolean,
    showPlus: Boolean,
    onBack: () -> Unit,
    onPlusClick: (() -> Unit)?,
    query: String,
    onQueryChange: (String) -> Unit,
    searchPlaceholder: String,
    filterActive: Boolean,
    onFilterClick: () -> Unit,
    filterOpen: Boolean,
    modifier: Modifier = Modifier,
    popup: SearchPopupContent = SearchPopupContent(),
    onPopularPick: ((String) -> Unit)? = null,
    filterPopup: @Composable (anchorBounds: Rect?) -> Unit,
    content: @Composable (HeaderProgress, (Rect) -> Unit) -> Unit,
) {
    val colors = RedesignTheme.colors
    val density = LocalDensity.current
    val statusBarPx = WindowInsets.statusBars.getTop(density).toFloat()
    val pinnedTopPx = statusBarPx + with(density) { RedesignDimens.glassTop.toPx() }
    val backTopPx = with(density) { metrics.backTop.toPx() }
    val searchTopPx = with(density) { metrics.searchTop.toPx() }
    val searchHeightPx = with(density) { RedesignDimens.searchHeight.toPx() }
    val popupTopGapPx = with(density) { RedesignDimens.popupTopGap.toPx() }
    val searchBottomPaddingPx = with(density) { metrics.searchBottomPadding.toPx() }
    val searchBounds = remember { SearchBarBounds() }
    val overlaySearchBounds = remember { SearchBarBounds() }
    searchBounds.atRest = { scrollOffsetPx() <= 0.5f }
    val fadePx = with(density) { 16.dp.toPx() }
    val backReachPx = backTopPx - pinnedTopPx
    val measuredSearchTopPx = searchBounds.restTopPx
    val searchReachPx = (if (measuredSearchTopPx > 0f) measuredSearchTopPx else searchTopPx) - pinnedTopPx

    val backProgress = remember(scrollOffsetPx, backReachPx, fadePx) {
        derivedStateOf {
            val start = (backReachPx - fadePx * 0.5f).coerceAtLeast(0f)
            val end = (backReachPx + fadePx * 0.5f).coerceAtLeast(fadePx)
            ((scrollOffsetPx() - start) / (end - start)).coerceIn(0f, 1f)
        }
    }
    val searchProgress = remember(scrollOffsetPx, searchReachPx, fadePx) {
        derivedStateOf {
            val start = (searchReachPx - fadePx).coerceAtLeast(0f)
            val end = (searchReachPx + fadePx).coerceAtLeast(fadePx * 2f)
            ((scrollOffsetPx() - start) / (end - start)).coerceIn(0f, 1f)
        }
    }
    val scrimAlpha = remember(scrollOffsetPx, density) {
        derivedStateOf {
            val distance = with(density) { 48.dp.toPx() }
            (scrollOffsetPx() / distance).coerceIn(0f, 1f)
        }
    }
    val progress = remember(backProgress, searchProgress) {
        HeaderProgress(back = { backProgress.value }, search = { searchProgress.value })
    }

    var searchOpen by remember { mutableStateOf(false) }
    var popupOpen by remember { mutableStateOf(false) }
    var fieldFocused by remember { mutableStateOf(false) }
    var filterAnchor by remember { mutableStateOf<Rect?>(null) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val popupViewModel: SearchPopupViewModel = hiltViewModel()
    val recentSearches by popupViewModel.recent.collectAsStateWithLifecycle()

    val popupVisible = popupOpen && !filterOpen && (query.isBlank() || popup.hasTypingContent)
    val closePopup: (Boolean) -> Unit = { clearFocus ->
        popupOpen = false
        if (clearFocus) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }
    val recordSearch: (String) -> Unit = { text ->
        val trimmed = text.trim()
        if (trimmed.isNotEmpty()) popupViewModel.add(trimmed)
    }
    val submitSearch: () -> Unit = {
        recordSearch(query)
        closePopup(true)
    }
    val pickPopular: (String) -> Unit = { text ->
        recordSearch(text)
        if (onPopularPick != null) onPopularPick(text) else onQueryChange(text)
        closePopup(true)
    }
    val pickRecent: (String) -> Unit = { text ->
        recordSearch(text)
        onQueryChange(text)
        closePopup(true)
    }
    val openRow: (SearchPopupRow) -> Unit = { row ->
        recordSearch(query)
        closePopup(true)
        row.onClick()
    }
    val seeAllResults: () -> Unit = {
        recordSearch(query)
        closePopup(true)
        popup.onSeeAll()
    }
    val fieldActions = SearchFieldActions(
        onTap = { popupOpen = true },
        onSubmit = submitSearch,
        onFocusChanged = { fieldFocused = it },
    )

    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            popupOpen = true
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    LaunchedEffect(filterOpen) {
        if (filterOpen) {
            popupOpen = false
            keyboard?.hide()
        }
    }
    LaunchedEffect(popupVisible, fieldFocused) {
        if (!popupVisible || fieldFocused) return@LaunchedEffect
        repeat(8) {
            withFrameNanos { }
            val focused = runCatching { focusRequester.requestFocus() }.isSuccess
            if (focused) {
                keyboard?.show()
                return@LaunchedEffect
            }
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { scrollOffsetPx() <= 0f }
            .distinctUntilChanged()
            .collect { atTop -> if (atTop) searchOpen = false }
    }
    BackHandler(enabled = searchOpen && !filterOpen && !popupVisible) { searchOpen = false }
    BackHandler(enabled = popupVisible) { closePopup(true) }

    // The search overlay and the filter popup live in the page window: keep the tab swipe off.
    val overlayBlockers = LocalOverlayBlockers.current
    val overlayOwner = remember { Any() }
    val overlayOpen = searchOpen || popupVisible || filterOpen || fieldFocused
    SideEffect { overlayBlockers?.update(overlayOwner, overlayOpen) }
    DisposableEffect(Unit) {
        onDispose { overlayBlockers?.update(overlayOwner, false) }
    }

    val pinnedTopDp = with(density) { pinnedTopPx.toDp() }
    val scrimHeight = with(density) { (statusBarPx + 16.dp.toPx()).toDp() }
    val overlayScrimHeight = with(density) {
        (statusBarPx + RedesignDimens.glassTop.toPx() + RedesignDimens.searchHeight.toPx() + 12.dp.toPx()).toDp()
    }
    val scrimColor = colors.statusBarScrim

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val headerSearchBounds = searchBounds.bounds
        val overlayBounds = overlaySearchBounds.bounds
        val searchBottomPx = if (searchOpen) {
            overlayBounds?.bottom ?: (pinnedTopPx + searchHeightPx)
        } else {
            headerSearchBounds?.bottom ?: (searchTopPx - scrollOffsetPx() + searchHeightPx)
        }
        val panelTopPx = maxOf(pinnedTopPx + searchHeightPx, searchBottomPx) + popupTopGapPx
        val panelTopDp = with(density) { panelTopPx.toDp() }
        val imeBottomDp = with(density) { WindowInsets.ime.getBottom(density).toDp() }
        val popupMaxHeight = (maxHeight - imeBottomDp - panelTopDp - 8.dp).coerceAtLeast(120.dp)
        val headerBottomPx = (headerSearchBounds?.bottom ?: (searchTopPx - scrollOffsetPx() + searchHeightPx)) +
            searchBottomPaddingPx
        val scrimTopDp = with(density) { maxOf(headerBottomPx, panelTopPx).toDp() }

        CompositionLocalProvider(
            LocalSearchFieldActions provides fieldActions,
            LocalSearchFieldFocus provides if (searchOpen) null else focusRequester,
            LocalSearchBarBounds provides searchBounds,
        ) {
        content(progress) { bounds -> filterAnchor = bounds }

        // Status bar scrim: keeps the status bar icons readable over photos.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(scrimHeight)
                .graphicsLayer { alpha = scrimAlpha.value }
                .background(
                    Brush.verticalGradient(
                        0f to scrimColor.copy(alpha = 0.85f),
                        0.65f to scrimColor.copy(alpha = 0.55f),
                        1f to Color.Transparent,
                    ),
                ),
        )

        if (!searchOpen) {
            val backVisible by remember { derivedStateOf { backProgress.value > 0.01f } }
            val searchVisible by remember { derivedStateOf { searchProgress.value > 0.01f } }

            if (showBack && backVisible) {
                RedesignGlassButton(
                    onClick = onBack,
                    contentDescription = stringResource(R.string.cd_back),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = RedesignDimens.glassSide, y = pinnedTopDp)
                        .graphicsLayer {
                            val p = backProgress.value
                            alpha = p
                            scaleX = 0.85f + 0.15f * p
                            scaleY = 0.85f + 0.15f * p
                        },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp).mirrorInRtl(),
                    )
                }
            }
            if (showPlus && onPlusClick != null && backVisible) {
                RedesignGlassButton(
                    onClick = onPlusClick,
                    contentDescription = stringResource(R.string.cd_create_category),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(
                            x = -(RedesignDimens.glassSide + RedesignDimens.glassButton + RedesignDimens.glassGap),
                            y = pinnedTopDp,
                        )
                        .graphicsLayer {
                            val p = backProgress.value
                            alpha = p
                            scaleX = 0.85f + 0.15f * p
                            scaleY = 0.85f + 0.15f * p
                        },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            if (searchVisible) {
                RedesignGlassButton(
                    onClick = { searchOpen = true },
                    contentDescription = stringResource(R.string.redesign_search_cd),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = -RedesignDimens.glassSide, y = pinnedTopDp)
                        .graphicsLayer {
                            val p = searchProgress.value
                            alpha = p
                            scaleX = 0.85f + 0.15f * p
                            scaleY = 0.85f + 0.15f * p
                        },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else {
            // Search overlay: field + filter across the top, keyboard open.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(overlayScrimHeight)
                    .background(
                        Brush.verticalGradient(
                            0f to scrimColor.copy(alpha = 0.92f),
                            0.7f to scrimColor.copy(alpha = 0.75f),
                            1f to Color.Transparent,
                        ),
                    ),
            )
            CompositionLocalProvider(LocalSearchBarBounds provides overlaySearchBounds) {
                RedesignSearchRow(
                    query = query,
                    onQueryChange = onQueryChange,
                    placeholder = searchPlaceholder,
                    filterActive = filterOpen || filterActive,
                    onFilterClick = onFilterClick,
                    focusRequester = focusRequester,
                    onFilterBounds = { filterAnchor = it },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(
                            start = RedesignDimens.glassSide,
                            end = RedesignDimens.glassSide,
                            top = pinnedTopDp,
                        ),
                )
            }
        }
        }

        if (popupVisible) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxSize()
                    .padding(top = scrimTopDp)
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
                onRecentClick = pickRecent,
                onRecentRemove = { popupViewModel.remove(it) },
                onRecentClear = { popupViewModel.clear() },
                onPopularClick = pickPopular,
                onRowClick = openRow,
                onSeeAllClick = seeAllResults,
                onCookClick = { cook ->
                    popupOpen = false
                    cook.onClick()
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(
                        start = RedesignDimens.pageHorizontal,
                        end = RedesignDimens.pageHorizontal,
                        top = panelTopDp,
                    )
                    .fillMaxWidth(),
                maxHeight = popupMaxHeight,
            )
        }

        filterPopup(filterAnchor)
    }
}

/** Home header: red block 300 high, avatar 44, greeting + name, bell 40, title, search 52. */
@Composable
fun RedesignHomeHeader(
    progress: HeaderProgress,
    query: String,
    onQueryChange: (String) -> Unit,
    topPadding: Dp,
    userName: String,
    avatarPath: String?,
    onEditPfp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val bellLabel = stringResource(R.string.cd_notifications)
    val shape = RoundedCornerShape(bottomStart = RedesignDimens.headerCorner, bottomEnd = RedesignDimens.headerCorner)
    val extra = topPadding - RedesignDimens.homeHeaderTop
    var avatarMenuOpen by remember { mutableStateOf(false) }
    var avatarBounds by remember { mutableStateOf<Rect?>(null) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RedesignDimens.homeHeaderHeight + extra)
            .clip(shape)
            .background(colors.red),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = RedesignDimens.pageHorizontal,
                    end = RedesignDimens.pageHorizontal,
                    top = topPadding,
                    bottom = 36.dp,
                ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(RedesignDimens.avatarSize)
                        .clip(CircleShape)
                        .onGloballyPositioned { avatarBounds = it.boundsInWindow() }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = { avatarMenuOpen = true },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    ProfileAvatar(
                        picturePath = avatarPath,
                        size = RedesignDimens.avatarSize,
                    )
                    if (avatarMenuOpen) {
                        ProfileAvatarMenu(
                            anchorBounds = avatarBounds,
                            onDismiss = { avatarMenuOpen = false },
                            onEditPfp = {
                                avatarMenuOpen = false
                                onEditPfp()
                            },
                        )
                    }
                }
                Spacer(modifier = Modifier.width(RedesignDimens.avatarGap))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rememberGreeting(),
                        style = RedesignType.greeting,
                        color = colors.onRedMuted,
                    )
                    Text(
                        text = userName,
                        style = RedesignType.name,
                        color = colors.onRed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(RedesignDimens.bellSize)
                        .clip(CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        .semantics { contentDescription = bellLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_notification),
                        contentDescription = null,
                        tint = colors.onRed,
                        modifier = Modifier.size(RedesignDimens.bellIcon),
                    )
                }
            }
            Spacer(modifier = Modifier.height(RedesignDimens.homeTitleTop))
            Text(
                text = stringResource(R.string.redesign_home_title),
                style = RedesignType.pageTitle,
                color = colors.onRed,
                maxLines = 2,
            )
            Spacer(modifier = Modifier.height(RedesignDimens.homeSearchTop))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = progress.search()
                        alpha = 1f - p
                        scaleX = 1f - 0.08f * p
                        scaleY = 1f - 0.08f * p
                        transformOrigin = TransformOrigin(1f, 0.5f)
                    },
            ) {
                HomeSearchField(
                    query = query,
                    onQueryChange = onQueryChange,
                )
            }
        }
    }
}

private class AvatarMenuPositionProvider(
    private val avatarBounds: Rect,
    private val gapPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = avatarBounds.left.roundToInt()
            .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val y = (avatarBounds.bottom + gapPx).roundToInt()
            .coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
        return IntOffset(x, y)
    }
}

/** Small dark popup below the avatar that grows from its top-left corner: "Edit profile". */
@Composable
internal fun ProfileAvatarMenu(
    anchorBounds: Rect?,
    onDismiss: () -> Unit,
    onEditPfp: () -> Unit,
) {
    if (anchorBounds == null) return
    val colors = RedesignTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val gapPx = with(LocalDensity.current) { 8.dp.roundToPx() }
    val progress = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    val positionProvider = remember(anchorBounds, gapPx) {
        AvatarMenuPositionProvider(anchorBounds, gapPx)
    }

    LaunchedEffect(animationsEnabled) {
        if (animationsEnabled) {
            progress.animateTo(1f, tween(durationMillis = 160))
        } else {
            progress.snapTo(1f)
        }
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        LuxLocalizedContent {
        val shape = RoundedCornerShape(18.dp)
        Row(
            modifier = Modifier
                .graphicsLayer {
                    val value = progress.value
                    alpha = value
                    scaleX = 0.6f + 0.4f * value
                    scaleY = 0.6f + 0.4f * value
                    transformOrigin = TransformOrigin(0f, 0f)
                }
                .shadow(
                    elevation = 12.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.30f),
                    spotColor = Color.Black.copy(alpha = 0.35f),
                )
                .clip(shape)
                .background(colors.dark, shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onEditPfp,
                )
                .height(48.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = colors.onDark,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.profile_edit_pfp),
                style = RedesignType.settingLabel,
                color = colors.onDark,
                maxLines = 1,
            )
        }
            }
    }
}

@Composable
private fun HomeSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val colors = RedesignTheme.colors
    val searchLabel = stringResource(R.string.redesign_search_cd)
    val clearLabel = stringResource(R.string.cd_clear_search)
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val sharedFocus = LocalSearchFieldFocus.current
    val fieldActions = LocalSearchFieldActions.current
    val boundsHolder = LocalSearchBarBounds.current
    val currentActions = rememberUpdatedState(fieldActions)
    DisposableEffect(Unit) {
        onDispose { currentActions.value?.onFocusChanged?.invoke(false) }
    }
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .height(RedesignDimens.searchHeight)
            .onGloballyPositioned { boundsHolder?.update(it.boundsInRoot()) }
            .clip(RoundedCornerShape(RedesignDimens.searchRadius))
            .background(colors.searchSurface)
            .searchFieldTap(fieldActions?.onTap)
            .focusRequester(focusRequester)
            .then(if (sharedFocus != null) Modifier.focusRequester(sharedFocus) else Modifier)
            .onFocusChanged { currentActions.value?.onFocusChanged?.invoke(it.isFocused) },
        singleLine = true,
        textStyle = RedesignType.searchText.copy(
            color = colors.searchText,
            fontFamily = luxInputFontFamily(query),
        ),
        cursorBrush = SolidColor(colors.searchText),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                fieldActions?.onSubmit?.invoke()
                keyboard?.hide()
            },
        ),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = RedesignDimens.searchIconStart, end = RedesignDimens.homeSearchButtonInset),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.redesign_search_home),
                            style = RedesignType.searchText,
                            color = colors.searchPlaceholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { onQueryChange("") },
                            )
                            .semantics { contentDescription = clearLabel },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = colors.searchIcon,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (query.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(RedesignDimens.searchGap))
                }
                Box(
                    modifier = Modifier
                        .size(RedesignDimens.homeSearchButton)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.filterButton)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                focusRequester.requestFocus()
                                keyboard?.show()
                            },
                        )
                        .semantics { contentDescription = searchLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.filterButtonIcon,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
    )
}

/** Sub-page header: red, bottom corners 36, top 46, sides 20, bottom 22. */
@Composable
fun RedesignSubPageHeader(
    title: String,
    subtitle: String,
    progress: HeaderProgress,
    query: String,
    onQueryChange: (String) -> Unit,
    searchPlaceholder: String,
    filterActive: Boolean,
    onFilterClick: () -> Unit,
    onFilterBounds: (Rect) -> Unit,
    onBack: () -> Unit,
    topPadding: Dp,
    modifier: Modifier = Modifier,
    rightAction: (@Composable () -> Unit)? = null,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(bottomStart = RedesignDimens.headerCorner, bottomEnd = RedesignDimens.headerCorner)
    val backLabel = stringResource(R.string.cd_back)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.red),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = RedesignDimens.pageHorizontal,
                    end = RedesignDimens.pageHorizontal,
                    top = topPadding,
                    bottom = RedesignDimens.subHeaderBottom,
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(RedesignDimens.backSize),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer { alpha = 1f - progress.back() }
                        .size(RedesignDimens.backSize)
                        .clip(CircleShape)
                        .border(RedesignDimens.backBorder, Color.White.copy(alpha = 0.35f), CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onBack,
                        )
                        .semantics { contentDescription = backLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = colors.onRed,
                        modifier = Modifier.size(RedesignDimens.backIcon).mirrorInRtl(),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (rightAction != null) {
                    Box(modifier = Modifier.graphicsLayer { alpha = 1f - progress.back() }) {
                        rightAction()
                    }
                }
            }
            Spacer(modifier = Modifier.height(RedesignDimens.titleToButtons))
            Text(
                text = title,
                style = RedesignType.pageTitle,
                color = colors.onRed,
                maxLines = 2,
            )
            Spacer(modifier = Modifier.height(RedesignDimens.titleToSubtitle))
            Text(
                text = subtitle,
                style = RedesignType.subtitle,
                color = colors.onRedMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(RedesignDimens.subtitleToSearch))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = progress.search()
                        alpha = 1f - p
                        scaleX = 1f - 0.08f * p
                        scaleY = 1f - 0.08f * p
                        transformOrigin = TransformOrigin(1f, 0.5f)
                    },
            ) {
                RedesignSearchRow(
                    query = query,
                    onQueryChange = onQueryChange,
                    placeholder = searchPlaceholder,
                    filterActive = filterActive,
                    onFilterClick = onFilterClick,
                    onFilterBounds = onFilterBounds,
                )
            }
        }
    }
}

/** 40 light circle with a dark plus (All categories header action). */
@Composable
fun RedesignAddCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val label = stringResource(R.string.cd_create_category)
    Box(
        modifier = modifier
            .size(RedesignDimens.actionSize)
            .clip(CircleShape)
            .background(colors.light)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = colors.onLight,
            modifier = Modifier.size(RedesignDimens.actionIcon),
        )
    }
}

@Composable
fun rememberGreeting(): String {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    return when {
        hour < 12 -> stringResource(R.string.redesign_good_morning)
        hour < 17 -> stringResource(R.string.redesign_good_afternoon)
        else -> stringResource(R.string.redesign_good_evening)
    }
}
