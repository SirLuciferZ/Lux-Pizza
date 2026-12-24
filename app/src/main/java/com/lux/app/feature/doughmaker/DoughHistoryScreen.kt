package com.lux.app.feature.doughmaker

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.entranceTransform
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.component.rememberEntranceProgress
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughHistoryEntry
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.model.DoughDraft
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.UnitSystem
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.bookmarks.SaveToggleButton
import com.lux.app.feature.components.AppTopBar
import com.lux.app.feature.navigation.BottomChromeState
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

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
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance +
        LuxDimens.doughBottomExtra
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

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
                val listWidth = minOf(
                    maxWidth,
                    LuxDimens.doughHistoryListMaxWidth + LuxDimens.doughPageHorizontal * 2,
                )
                Column(
                    modifier = Modifier
                        .width(listWidth)
                        .fillMaxHeight(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = LuxDimens.doughPageHorizontal,
                                end = 12.dp,
                                top = LuxDimens.doughTitleTop,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FitSingleLineText(
                            text = stringResource(R.string.dough_history_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.topBarContent,
                            maxFontSize = 24.sp,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { showClearDialog = true },
                            enabled = state.entries.isNotEmpty(),
                        ) {
                            Text(
                                text = stringResource(R.string.dough_history_clear_all),
                                style = MaterialTheme.typography.titleLarge,
                                color = if (state.entries.isNotEmpty()) {
                                    colors.topBarContent
                                } else {
                                    colors.mutedText.copy(alpha = 0.5f)
                                },
                            )
                        }
                    }

                    if (state.entries.isEmpty()) {
                        EmptyHistory(
                            bottomClearance = bottomClearance,
                            animationsEnabled = animationsEnabled,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(
                                start = LuxDimens.doughPageHorizontal,
                                end = LuxDimens.doughPageHorizontal,
                                top = 8.dp,
                                bottom = bottomClearance,
                            ),
                            verticalArrangement = Arrangement.spacedBy(LuxDimens.doughHistoryCardGap),
                        ) {
                            itemsIndexed(
                                items = state.entries,
                                key = { _, entry -> entry.id },
                            ) { index, entry ->
                                val entrance = rememberEntranceProgress(
                                    key = "history_${entry.id}",
                                    enabled = animationsEnabled,
                                    index = index,
                                    stepMillis = 45L,
                                    durationMillis = 340,
                                )
                                HistorySwipeItem(
                                    entry = entry,
                                    unitSystem = state.unitSystem,
                                    isSaved = state.isSaved(entry.config.configKey),
                                    animationsEnabled = animationsEnabled,
                                    entranceProgress = entrance,
                                    onRestore = { onRestore(entry.config) },
                                    onDelete = { onDelete(entry.id) },
                                    onToggleSave = { onToggleSave(entry) },
                                    modifier = Modifier.animateItem(),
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
                    bottom = LuxDimens.bottomBarHeight +
                        LuxDimens.archRise +
                        LuxDimens.doughSnackbarBottomGap,
                ),
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = colors.cardSurface,
            titleContentColor = colors.cardContent,
            textContentColor = colors.cardContent,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = stringResource(R.string.dough_history_clear_title),
                    style = MaterialTheme.typography.headlineMedium,
                )
            },
            text = {
                Text(
                    text = pluralStringResource(
                        R.plurals.dough_history_clear_body,
                        state.entries.size,
                        state.entries.size,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    onClearAll()
                }) {
                    Text(
                        text = stringResource(R.string.dough_history_clear_confirm),
                        color = colors.errorText,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(
                        text = stringResource(R.string.dough_history_cancel),
                        color = colors.cardContent,
                    )
                }
            },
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
    entranceProgress: Float,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val picker = LocalCategoryPicker.current
    val pickDough: () -> Unit = {
        picker(
            PickerRequest(
                ref = SavedItemRef.dough(entry.config.configKey),
                dough = DoughDraft(
                    config = entry.config,
                    snapshot = entry.snapshot,
                    savedAt = System.currentTimeMillis(),
                ),
            ),
        )
    }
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
        modifier = modifier.entranceTransform(entranceProgress),
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(LuxDimens.doughHistoryCardCorner))
                    .background(colors.deleteSurface)
                    .padding(end = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = deleteDescription,
                    tint = colors.deleteContent,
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
            onRestore = onRestore,
            onToggleSave = onToggleSave,
            onSaveLongPress = pickDough,
        )
    }
}

@Composable
private fun HistoryCard(
    entry: DoughHistoryEntry,
    unitSystem: UnitSystem,
    isSaved: Boolean,
    animationsEnabled: Boolean,
    onRestore: () -> Unit,
    onToggleSave: () -> Unit,
    onSaveLongPress: () -> Unit,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && animationsEnabled) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "historyCardScale",
    )
    val styleLabel = DoughFormat.styleLabel(context, entry.config.style)
    val shortSize = DoughFormat.formatPizzaSizeShort(
        context,
        entry.config.sizeInches,
        LocalAppSettings.current.lengthUnit,
    )
    val summary = stringResource(
        R.string.dough_history_summary,
        entry.config.count,
        shortSize,
        styleLabel,
    )
    val hydration = stringResource(
        R.string.dough_history_hydration,
        DoughFormat.formatHydrationPercent(entry.config.hydrationTenths),
    )
    val flour = DoughFormat.formatWeight(context, entry.snapshot.flourG, 0, unitSystem)
    val water = DoughFormat.formatWeight(context, entry.snapshot.waterG, 0, unitSystem)
    val yeast = DoughFormat.formatWeight(context, entry.snapshot.yeastG, 1, unitSystem)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(LuxDimens.doughHistoryCardCorner))
            .background(colors.cardSurface)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onRestore,
            )
            .padding(
                start = LuxDimens.doughHistoryCardPadding,
                end = 6.dp,
                top = 8.dp,
                bottom = LuxDimens.doughHistoryCardPadding,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                FitSingleLineText(
                    text = summary,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                    color = colors.cardContent,
                    maxFontSize = 22.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = DoughFormat.formatHistoryDate(entry.recordedAt),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.cardMuted,
                    maxLines = 2,
                )
                Text(
                    text = hydration,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.cardMuted,
                    maxLines = 1,
                )
            }
            SaveToggleButton(
                isSaved = isSaved,
                animationsEnabled = animationsEnabled,
                onClick = onToggleSave,
                onLongClick = onSaveLongPress,
                iconSize = 26.dp,
                tint = colors.cardContent,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            HistoryStat(
                label = stringResource(R.string.dough_stat_flour),
                weight = flour,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            HistoryStat(
                label = stringResource(R.string.dough_stat_water),
                weight = water,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            HistoryStat(
                label = stringResource(R.string.dough_ingredient_yeast),
                weight = yeast,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HistoryStat(
    label: String,
    weight: WeightText,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    Column(modifier = modifier) {
        FitSingleLineText(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.cardMuted,
            maxFontSize = 12.sp,
            modifier = Modifier.fillMaxWidth(),
        )
        FitSingleLineText(
            text = weight.value,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
            color = colors.cardContent,
            maxFontSize = 20.sp,
            modifier = Modifier.fillMaxWidth(),
        )
        if (weight.unitLabel != null) {
            Text(
                text = weight.unitLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.cardMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EmptyHistory(
    bottomClearance: androidx.compose.ui.unit.Dp,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val progress = rememberEntranceProgress(
        key = "history_empty",
        enabled = animationsEnabled,
        index = 0,
        stepMillis = 60L,
        durationMillis = 380,
    )
    Column(
        modifier = modifier
            .padding(horizontal = 32.dp)
            .padding(bottom = bottomClearance)
            .entranceTransform(progress),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = null,
            tint = colors.mutedText,
            modifier = Modifier.size(48.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.dough_history_empty_title),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.topBarContent,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.dough_history_empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.mutedText,
            textAlign = TextAlign.Center,
        )
    }
}
