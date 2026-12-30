package com.lux.app.feature.doughmaker

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughHistoryEntry
import com.lux.app.domain.dough.DoughRecipeCatalog
import com.lux.app.domain.dough.DoughUnits
import com.lux.app.domain.dough.LengthUnit
import com.lux.app.domain.model.DoughDraft
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.UnitSystem
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.redesign.RedesignBackButton
import com.lux.app.feature.redesign.RedesignConfirmCard
import com.lux.app.feature.redesign.RedesignEmptyState
import com.lux.app.feature.redesign.RedesignGlassButton
import com.lux.app.feature.redesign.RedesignHeaderPill
import com.lux.app.feature.redesign.RedesignPinnedScaffold
import com.lux.app.feature.redesign.RedesignRedHeader
import com.lux.app.feature.redesign.glassGradient
import com.lux.app.feature.redesign.glassSurface
import com.lux.app.feature.redesign.headerScrollOffsetPx
import com.lux.app.feature.redesign.headerTopPadding
import com.lux.app.feature.redesign.recipeTitle
import com.lux.app.feature.redesign.redHeaderHeight
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.lux.app.core.locale.mirrorInRtl

@Composable
fun DoughHistoryRoute(
    onBack: () -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    viewModel: DoughHistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedMessage = stringResource(R.string.dough_saved_message)
    val removedMessage = stringResource(R.string.dough_removed_message)
    val undoLabel = stringResource(R.string.dough_undo)

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            val message = when (event) {
                is DoughBookmarkEvent.Saved -> savedMessage
                is DoughBookmarkEvent.Removed -> removedMessage
            }
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoBookmark(event.change)
            }
        }
    }

    DoughHistoryScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onRestore = { config ->
            scope.launch {
                viewModel.restore(config)
                onBack()
            }
        },
        onDelete = viewModel::deleteEntry,
        onClearAll = viewModel::clearAll,
        onToggleSave = viewModel::toggleSave,
        chrome = chrome,
        modifier = modifier,
    )
}

private sealed interface HistoryRow {
    data class Section(val title: String) : HistoryRow
    data class Entry(val entry: DoughHistoryEntry) : HistoryRow
}

/**
 * Dough history: red header with back and Clear all, Today / Earlier sections, cards with the
 * summary, hydration pill, time, Flour / Water / Yeast boxes, Use again and the bookmark.
 * Swipe left deletes one entry; Clear all asks first with a hold-to-confirm button.
 */
@Composable
fun DoughHistoryScreen(
    state: DoughHistoryUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRestore: (DoughConfig) -> Unit,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit,
    onToggleSave: (DoughHistoryEntry) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val topPadding = headerTopPadding()
    val headerHeightPx = with(density) { redHeaderHeight(2).toPx() }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.entries.size) {
        nowMillis = System.currentTimeMillis()
    }
    val clearEnabled = state.entries.isNotEmpty()
    val clearLabel = stringResource(R.string.redesign_dough_history_clear_all)
    val subtitle = pluralStringResource(
        R.plurals.redesign_dough_history_sub,
        state.entries.size,
        state.entries.size,
    )

    val rows = remember(state.entries, nowMillis) {
        buildList {
            val today = state.entries.filter { DoughFormat.isSameDay(it.recordedAt, nowMillis) }
            val earlier = state.entries.filterNot { DoughFormat.isSameDay(it.recordedAt, nowMillis) }
            if (today.isNotEmpty()) {
                add(HistoryRow.Section("today"))
                today.forEach { add(HistoryRow.Entry(it)) }
            }
            if (earlier.isNotEmpty()) {
                add(HistoryRow.Section("earlier"))
                earlier.forEach { add(HistoryRow.Entry(it)) }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .nestedScroll(chrome.nestedScrollConnection),
    ) {
        RedesignPinnedScaffold(
            scrollOffsetPx = {
                headerScrollOffsetPx(
                    listState.firstVisibleItemIndex,
                    listState.firstVisibleItemScrollOffset,
                    headerHeightPx,
                )
            },
            buttonTop = topPadding,
            modifier = Modifier.fillMaxSize(),
            pinned = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RedesignGlassButton(
                        onClick = onBack,
                        contentDescription = stringResource(R.string.cd_back),
                        size = 40.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp).mirrorInRtl(),
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    PinnedClearPill(
                        text = clearLabel,
                        enabled = clearEnabled,
                        onClick = { showClearDialog = true },
                    )
                }
            },
        ) { progress ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomClearance),
            ) {
                item(key = "header") {
                    RedesignRedHeader(
                        title = stringResource(R.string.redesign_dough_history_title),
                        subtitle = subtitle,
                        progress = progress,
                        left = { RedesignBackButton(onClick = onBack) },
                        right = {
                            RedesignHeaderPill(
                                text = clearLabel,
                                onClick = { showClearDialog = true },
                                enabled = clearEnabled,
                            )
                        },
                    )
                }
                if (state.entries.isEmpty()) {
                    item(key = "empty") {
                        RedesignEmptyState(
                            title = stringResource(R.string.dough_history_empty_title),
                            body = stringResource(R.string.dough_history_empty_body),
                            icon = Icons.Rounded.History,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 90.dp, start = 32.dp, end = 32.dp),
                        )
                    }
                } else {
                    items(
                        items = rows,
                        key = { row ->
                            when (row) {
                                is HistoryRow.Section -> "section_${row.title}"
                                is HistoryRow.Entry -> "entry_${row.entry.id}"
                            }
                        },
                    ) { row ->
                        when (row) {
                            is HistoryRow.Section -> {
                                Text(
                                    text = stringResource(
                                        if (row.title == "today") {
                                            R.string.redesign_dough_history_today
                                        } else {
                                            R.string.redesign_dough_history_earlier
                                        },
                                    ),
                                    style = RedesignType.sectionTitle,
                                    color = colors.title,
                                    modifier = Modifier.padding(
                                        start = RedesignDimens.pageHorizontal,
                                        end = RedesignDimens.pageHorizontal,
                                        top = 18.dp,
                                        bottom = 10.dp,
                                    ),
                                )
                            }
                            is HistoryRow.Entry -> {
                                val entry = row.entry
                                HistorySwipeItem(
                                    entry = entry,
                                    unitSystem = state.unitSystem,
                                    isSaved = state.isSaved(entry.config.configKey),
                                    animationsEnabled = animationsEnabled,
                                    nowMillis = nowMillis,
                                    onRestore = { onRestore(entry.config) },
                                    onDelete = { onDelete(entry.id) },
                                    onToggleSave = { onToggleSave(entry) },
                                    modifier = Modifier
                                        .padding(horizontal = RedesignDimens.pageHorizontal)
                                        .animateItem(),
                                )
                            }
                        }
                    }
                }
            }
        }

        DoughSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = RedesignDimens.bottomBarHeight +
                        RedesignDimens.bottomBarBottom +
                        16.dp,
                ),
        )
    }

    if (showClearDialog) {
        RedesignConfirmCard(
            title = stringResource(R.string.redesign_dough_history_clear_title),
            body = pluralStringResource(
                R.plurals.redesign_dough_history_clear_body,
                state.entries.size,
                state.entries.size,
            ),
            confirmLabel = stringResource(R.string.redesign_dough_history_clear_confirm),
            onConfirm = {
                showClearDialog = false
                onClearAll()
            },
            onDismiss = { showClearDialog = false },
        )
    }
}

@Composable
private fun PinnedClearPill(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .height(40.dp)
            .glassSurface(shape)
            .background(glassGradient())
            .border(1.dp, Color.White.copy(alpha = 0.40f), shape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = RedesignType.segment,
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.45f),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistorySwipeItem(
    entry: DoughHistoryEntry,
    unitSystem: UnitSystem,
    isSaved: Boolean,
    animationsEnabled: Boolean,
    nowMillis: Long,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val deleteDescription = stringResource(R.string.dough_history_delete_cd)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        },
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        modifier = modifier,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.red)
                    .padding(end = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = deleteDescription,
                    tint = colors.onRed,
                    modifier = Modifier.size(26.dp),
                )
            }
        },
    ) {
        HistoryCard(
            entry = entry,
            unitSystem = unitSystem,
            isSaved = isSaved,
            animationsEnabled = animationsEnabled,
            nowMillis = nowMillis,
            onRestore = onRestore,
            onToggleSave = onToggleSave,
        )
    }
}

@Composable
private fun HistoryCard(
    entry: DoughHistoryEntry,
    unitSystem: UnitSystem,
    isSaved: Boolean,
    animationsEnabled: Boolean,
    nowMillis: Long,
    onRestore: () -> Unit,
    onToggleSave: () -> Unit,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    val picker = LocalCategoryPicker.current
    val pickerTitle = recipeTitle(stringResource(DoughRecipeCatalog.find(entry.config.recipeId).nameRes), uppercase = false)
    val appSettings = LocalAppSettings.current
    val sizeText = when (appSettings.lengthUnit) {
        LengthUnit.INCHES -> stringResource(R.string.redesign_settings_value_in, entry.config.sizeInches)
        LengthUnit.CENTIMETERS -> stringResource(
            R.string.redesign_settings_value_cm,
            DoughUnits.inchesToCentimeters(entry.config.sizeInches).roundToInt(),
        )
    }
    val styleText = stringResource(styleLabelRes(entry.config.style))
    val summary = stringResource(
        R.string.redesign_dough_history_summary,
        entry.config.count,
        sizeText,
        styleText,
    )
    val hydration = DoughFormat.formatHydrationPercent(entry.config.hydrationTenths)
    val stamp = DoughFormat.formatHistoryStamp(entry.recordedAt, nowMillis)
    val flour = DoughFormat.formatWeight(context, entry.snapshot.flourG, 0, unitSystem)
    val water = DoughFormat.formatWeight(context, entry.snapshot.waterG, 0, unitSystem)
    val yeast = DoughFormat.formatWeight(context, entry.snapshot.yeastG, 1, unitSystem)
    val useAgainLabel = stringResource(R.string.redesign_dough_history_use_again)
    val useAgainCd = stringResource(R.string.redesign_dough_history_use_again_cd)
    val saveLabel = stringResource(
        if (isSaved) R.string.dough_remove_saved_cd else R.string.dough_save_cd,
    )
    val pickDough: () -> Unit = {
        picker(
            PickerRequest(
                ref = SavedItemRef.dough(entry.config.configKey),
                title = pickerTitle,
                dough = DoughDraft(
                    config = entry.config,
                    snapshot = entry.snapshot,
                    savedAt = System.currentTimeMillis(),
                ),
            ),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = summary,
                style = RedesignType.rowTitle,
                color = colors.title,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.red)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    text = hydration,
                    style = RedesignType.pill,
                    color = colors.onRed,
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stamp,
            style = RedesignType.note,
            color = colors.gray,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HistoryStatBox(
                label = stringResource(R.string.redesign_dough_history_flour),
                weight = flour,
                unitSystem = unitSystem,
                modifier = Modifier.weight(1f),
            )
            HistoryStatBox(
                label = stringResource(R.string.redesign_dough_history_water),
                weight = water,
                unitSystem = unitSystem,
                modifier = Modifier.weight(1f),
            )
            HistoryStatBox(
                label = stringResource(R.string.redesign_dough_history_yeast),
                weight = yeast,
                unitSystem = unitSystem,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val shape = RoundedCornerShape(16.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(shape)
                    .background(colors.light, shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onRestore,
                    )
                    .semantics { contentDescription = useAgainCd },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = useAgainLabel,
                    style = RedesignType.noteLink,
                    color = colors.onLight,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.dark)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onToggleSave,
                    )
                    .semantics { contentDescription = saveLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        if (isSaved) R.drawable.ic_dough_bookmark_filled else R.drawable.ic_dough_bookmark_outline,
                    ),
                    contentDescription = null,
                    tint = colors.onDark,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun HistoryStatBox(
    label: String,
    weight: WeightText,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val unit = when {
        weight.unitLabel == null -> ""
        unitSystem == UnitSystem.METRIC -> stringResource(R.string.redesign_dough_gram_short)
        else -> weight.unitLabel.lowercase()
    }
    Column(
        modifier = modifier
            .height(65.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.background)
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = RedesignType.note.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
            color = colors.gray,
            maxLines = 1,
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = weight.value,
                style = RedesignType.rowTitle.copy(fontSize = 22.sp, lineHeight = 24.sp),
                color = colors.title,
                maxLines = 1,
                softWrap = false,
            )
            if (unit.isNotEmpty()) {
                Text(
                    text = unit,
                    style = RedesignType.note.copy(fontSize = 11.sp),
                    color = colors.gray,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp),
                )
            }
        }
    }
}
