package com.lux.app.feature.doughmaker

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.dough.DoughCalculation
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughIngredientDef
import com.lux.app.domain.dough.DoughIngredientId
import com.lux.app.domain.dough.DoughLimits
import com.lux.app.domain.dough.DoughRecipeCatalog
import com.lux.app.domain.dough.DoughRecipeDefinition
import com.lux.app.domain.dough.DoughStepDef
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.dough.DoughTimer
import com.lux.app.domain.dough.DoughUnits
import com.lux.app.domain.dough.LengthUnit
import com.lux.app.domain.dough.StepTiming
import com.lux.app.domain.dough.TimerPhase
import com.lux.app.domain.model.DoughDraft
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.UnitSystem
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.redesign.RedesignBackButton
import com.lux.app.feature.redesign.RedesignCircleButton
import com.lux.app.feature.redesign.RedesignGlassButton
import com.lux.app.feature.redesign.RedesignPinnedScaffold
import com.lux.app.feature.redesign.recipeTitle
import com.lux.app.feature.redesign.RedesignRedHeader
import com.lux.app.feature.redesign.RedesignSegmented
import com.lux.app.feature.redesign.RedesignSlider
import com.lux.app.feature.redesign.glassGradient
import com.lux.app.feature.redesign.glassSurface
import com.lux.app.feature.redesign.headerScrollOffsetPx
import com.lux.app.feature.redesign.headerTopPadding
import com.lux.app.feature.redesign.redHeaderHeight
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import com.lux.app.core.locale.luxDigits
import com.lux.app.core.locale.mirrorInRtl
import com.lux.app.core.locale.localizeNumber

@Composable
fun DoughMakerRoute(
    onBack: () -> Unit,
    onHistory: () -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    viewModel: DoughMakerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val picker = LocalCategoryPicker.current
    val doughTitle = recipeTitle(stringResource(DoughRecipeCatalog.find(state.config.recipeId).nameRes), uppercase = false)
    val snackbarHostState = remember { SnackbarHostState() }
    var hasOfferedPermissions by rememberSaveable { mutableStateOf(false) }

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

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshSystemPermissions()
    }

    DoughMakerScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        hasOfferedPermissions = hasOfferedPermissions,
        onPermissionsOffered = { hasOfferedPermissions = true },
        onRefreshPermissions = viewModel::refreshSystemPermissions,
        onBack = onBack,
        onHistory = onHistory,
        onCountChange = viewModel::setCount,
        onSizeChange = viewModel::setSizeInches,
        onStyleChange = viewModel::setStyle,
        onHydrationChange = viewModel::setHydrationTenths,
        onToggleSave = viewModel::toggleSave,
        onSaveLongPress = {
            val existing = state.savedForConfig
            picker(
                PickerRequest(
                    ref = SavedItemRef.dough(state.config.configKey),
                    title = doughTitle,
                    dough = DoughDraft(
                        config = state.config,
                        snapshot = existing?.snapshot ?: state.calculation.snapshot(),
                        savedAt = existing?.savedAt ?: System.currentTimeMillis(),
                    ),
                ),
            )
        },
        onStepOpen = viewModel::openStep,
        onStepSheetDismiss = viewModel::closeStepSheet,
        onStartTimer = viewModel::startTimer,
        onPauseTimer = viewModel::pauseTimer,
        onResumeTimer = viewModel::resumeTimer,
        onResetTimer = viewModel::resetTimer,
        onStopRinging = viewModel::stopRinging,
        onAdjustDuration = viewModel::adjustDuration,
        chrome = chrome,
        modifier = modifier,
    )
}

/**
 * Dough maker: red header with back, save and history, the Pizzas / Size / style card, the
 * light summary box (tap Hydration to edit), the ingredients card and the step cards that
 * open the step timer popup. The header buttons stay pinned as glass while scrolling.
 */
@Composable
fun DoughMakerScreen(
    state: DoughMakerUiState,
    snackbarHostState: SnackbarHostState,
    hasOfferedPermissions: Boolean,
    onPermissionsOffered: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onBack: () -> Unit,
    onHistory: () -> Unit,
    onCountChange: (Int) -> Unit,
    onSizeChange: (Int) -> Unit,
    onStyleChange: (DoughStyle) -> Unit,
    onHydrationChange: (Int) -> Unit,
    onToggleSave: () -> Unit,
    onSaveLongPress: () -> Unit,
    onStepOpen: (Int) -> Unit,
    onStepSheetDismiss: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onPauseTimer: (Int) -> Unit,
    onResumeTimer: (Int) -> Unit,
    onResetTimer: (Int) -> Unit,
    onStopRinging: (Int) -> Unit,
    onAdjustDuration: (Int, Long) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    val animationsEnabled = rememberAnimationsEnabled()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    var showHydrationSheet by rememberSaveable { mutableStateOf(false) }
    val hasActiveTimer = state.timers.any {
        it.phase == TimerPhase.RUNNING || it.phase == TimerPhase.RINGING
    }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(hasActiveTimer) {
        nowMillis = System.currentTimeMillis()
        while (hasActiveTimer) {
            delay(250L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val topPadding = headerTopPadding()
    val headerHeightPx = with(density) { redHeaderHeight(2).toPx() }
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
    val appSettings = LocalAppSettings.current
    val styleLabel = stringResource(styleLabelRes(state.config.style)).lowercase()
    val sizeLabel = when (appSettings.lengthUnit) {
        LengthUnit.INCHES -> stringResource(R.string.redesign_dough_size_inch, state.config.sizeInches)
        LengthUnit.CENTIMETERS -> stringResource(
            R.string.redesign_dough_size_cm,
            DoughUnits.inchesToCentimeters(state.config.sizeInches).roundToInt(),
        )
    }
    val summary = pluralStringResource(
        R.plurals.redesign_dough_summary,
        state.config.count,
        state.config.count,
        styleLabel,
        sizeLabel,
    )
    val historyLabel = stringResource(R.string.dough_history_cd)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .then(Modifier.nestedScroll(chrome.nestedScrollConnection)),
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
                PinnedSaveButton(
                    isSaved = state.isSaved,
                    onClick = onToggleSave,
                    onLongClick = onSaveLongPress,
                )
                Spacer(modifier = Modifier.width(8.dp))
                RedesignGlassButton(
                    onClick = onHistory,
                    contentDescription = historyLabel,
                    size = 40.dp,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dough_history),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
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
                    title = stringResource(R.string.redesign_dough_title),
                    subtitle = summary,
                    progress = progress,
                    left = { RedesignBackButton(onClick = onBack) },
                    right = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HeaderSaveButton(
                                isSaved = state.isSaved,
                                onClick = onToggleSave,
                                onLongClick = onSaveLongPress,
                            )
                            HeaderHistoryButton(onClick = onHistory, contentDescription = historyLabel)
                        }
                    },
                )
            }
            item(key = "content") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = RedesignDimens.pageHorizontal),
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    ControlsCard(
                        config = state.config,
                        onCountChange = onCountChange,
                        onSizeChange = onSizeChange,
                        onStyleChange = onStyleChange,
                        animationsEnabled = animationsEnabled,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SummaryCard(
                        config = state.config,
                        calculation = state.calculation,
                        unitSystem = state.unitSystem,
                        animationsEnabled = animationsEnabled,
                        onHydrationClick = { showHydrationSheet = true },
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    IngredientsSection(
                        recipe = state.recipe,
                        calculation = state.calculation,
                        unitSystem = state.unitSystem,
                        animationsEnabled = animationsEnabled,
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    InstructionsSection(
                        recipe = state.recipe,
                        timers = state.timers,
                        nowMillis = nowMillis,
                        animationsEnabled = animationsEnabled,
                        onStepClick = onStepOpen,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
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

    if (showHydrationSheet) {
        HydrationSheet(
            currentTenths = state.config.hydrationTenths,
            defaultTenths = state.recipe.defaultHydrationTenths,
            minTenths = state.recipe.minHydrationTenths,
            maxTenths = state.recipe.maxHydrationTenths,
            stepTenths = DoughLimits.HYDRATION_INPUT_STEP_TENTHS,
            flourGrams = state.calculation.flourGrams,
            waterGrams = state.calculation.waterGrams,
            unitSystem = state.unitSystem,
            onValueChange = onHydrationChange,
            onDismiss = { showHydrationSheet = false },
        )
    }

    val openStep = state.openStep?.let { DoughRecipeCatalog.step(state.recipe, it) }
    if (openStep != null) {
        val openStepIndex = state.recipe.steps.indexOfFirst { it.number == openStep.number }
        val nextStep = state.recipe.steps.getOrNull(openStepIndex + 1)
        StepTimerSheet(
            stepNumber = openStep.number,
            stepCount = state.recipe.steps.size,
            stepText = DoughFormat.formatStepText(
                context,
                openStep,
                appSettings.temperatureSystem,
            ),
            timer = state.timers.firstOrNull { it.stepNumber == openStep.number },
            nowMillis = nowMillis,
            animationsEnabled = animationsEnabled,
            permissions = state.permissions,
            hasOfferedPermissions = hasOfferedPermissions,
            onPermissionsOffered = onPermissionsOffered,
            onRefreshPermissions = onRefreshPermissions,
            onStart = { onStartTimer(openStep.number) },
            onPause = { onPauseTimer(openStep.number) },
            onResume = { onResumeTimer(openStep.number) },
            onReset = { onResetTimer(openStep.number) },
            onStopRinging = { onStopRinging(openStep.number) },
            onAdjustDuration = { duration -> onAdjustDuration(openStep.number, duration) },
            onDismiss = onStepSheetDismiss,
            defaultDurationMillis = DoughRecipeCatalog.defaultTimerMillis(openStep),
            range = openStep.timing as? StepTiming.Range,
            hasNext = nextStep != null,
            onNext = { if (nextStep != null) onStepOpen(nextStep.number) },
        )
    }
}

internal fun styleLabelRes(style: DoughStyle): Int = when (style) {
    DoughStyle.THIN -> R.string.redesign_thin
    DoughStyle.REGULAR -> R.string.redesign_regular
    DoughStyle.THICK -> R.string.redesign_thick
}

@Composable
private fun HeaderSaveButton(
    isSaved: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val colors = RedesignTheme.colors
    val haptic = LocalHapticFeedback.current
    val description = stringResource(
        if (isSaved) R.string.dough_remove_saved_cd else R.string.dough_save_cd,
    )
    val longClickLabel = stringResource(R.string.cd_choose_categories)
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .border(1.dp, colors.outline, CircleShape)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onLongClickLabel = longClickLabel,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
                onClick = onClick,
            )
            .semantics {
                contentDescription = description
                customActions = listOf(
                    CustomAccessibilityAction(longClickLabel) {
                        onLongClick()
                        true
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(
                if (isSaved) R.drawable.ic_dough_bookmark_filled else R.drawable.ic_dough_bookmark_outline,
            ),
            contentDescription = null,
            tint = colors.onRed,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun PinnedSaveButton(
    isSaved: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val description = stringResource(
        if (isSaved) R.string.dough_remove_saved_cd else R.string.dough_save_cd,
    )
    val longClickLabel = stringResource(R.string.cd_choose_categories)
    val shape = CircleShape
    Box(
        modifier = Modifier
            .size(40.dp)
            .glassSurface(shape)
            .background(glassGradient())
            .border(1.dp, Color.White.copy(alpha = 0.40f), shape)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onLongClickLabel = longClickLabel,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
                onClick = onClick,
            )
            .semantics {
                contentDescription = description
                customActions = listOf(
                    CustomAccessibilityAction(longClickLabel) {
                        onLongClick()
                        true
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(
                if (isSaved) R.drawable.ic_dough_bookmark_filled else R.drawable.ic_dough_bookmark_outline,
            ),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun HeaderHistoryButton(
    onClick: () -> Unit,
    contentDescription: String,
) {
    val colors = RedesignTheme.colors
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .border(1.dp, colors.outline, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_dough_history),
            contentDescription = null,
            tint = colors.onRed,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ControlsCard(
    config: DoughConfig,
    onCountChange: (Int) -> Unit,
    onSizeChange: (Int) -> Unit,
    onStyleChange: (DoughStyle) -> Unit,
    animationsEnabled: Boolean,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    val appSettings = LocalAppSettings.current
    val sizeValue = when (appSettings.lengthUnit) {
        LengthUnit.INCHES -> stringResource(R.string.redesign_settings_value_in, config.sizeInches)
        LengthUnit.CENTIMETERS -> stringResource(
            R.string.redesign_settings_value_cm,
            DoughUnits.inchesToCentimeters(config.sizeInches).roundToInt(),
        )
    }
    val pizzasCd = stringResource(R.string.dough_slider_pizzas_cd)
    val pizzasState = pluralStringResource(
        R.plurals.dough_slider_pizzas_state,
        config.count,
        config.count,
        config.count - DoughLimits.COUNT_MIN + 1,
        DoughLimits.COUNT_MAX - DoughLimits.COUNT_MIN + 1,
    )
    val sizeCd = stringResource(R.string.dough_slider_size_cd)
    val sizeState = stringResource(
        R.string.dough_slider_size_state,
        DoughFormat.formatPizzaSize(context, config.sizeInches, appSettings.lengthUnit),
        config.sizeInches - DoughLimits.SIZE_MIN_INCHES + 1,
        DoughLimits.SIZE_MAX_INCHES - DoughLimits.SIZE_MIN_INCHES + 1,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.redesign_dough_pizzas),
                style = RedesignType.settingLabel,
                color = colors.title,
                modifier = Modifier.weight(1f),
            )
            RollingText(
                text = config.count.luxDigits(),
                style = RedesignType.tileTitle,
                color = colors.title,
                enabled = animationsEnabled,
                textAlign = TextAlign.End,
                modifier = Modifier.width(64.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        RedesignSlider(
            value = config.count,
            range = DoughLimits.COUNT_MIN..DoughLimits.COUNT_MAX,
            onValueChange = onCountChange,
            contentDescription = pizzasCd,
            stateDescription = pizzasState,
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.redesign_dough_size),
                style = RedesignType.settingLabel,
                color = colors.title,
                modifier = Modifier.weight(1f),
            )
            RollingText(
                text = sizeValue,
                style = RedesignType.tileTitle,
                color = colors.title,
                enabled = animationsEnabled,
                textAlign = TextAlign.End,
                modifier = Modifier.width(120.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        RedesignSlider(
            value = config.sizeInches,
            range = DoughLimits.SIZE_MIN_INCHES..DoughLimits.SIZE_MAX_INCHES,
            onValueChange = onSizeChange,
            contentDescription = sizeCd,
            stateDescription = sizeState,
        )
        Spacer(modifier = Modifier.height(18.dp))
        RedesignSegmented(
            options = listOf(
                DoughStyle.THIN to stringResource(R.string.redesign_thin),
                DoughStyle.REGULAR to stringResource(R.string.redesign_regular),
                DoughStyle.THICK to stringResource(R.string.redesign_thick),
            ),
            selected = config.style,
            onSelect = onStyleChange,
        )
    }
}

@Composable
private fun SummaryCard(
    config: DoughConfig,
    calculation: DoughCalculation,
    unitSystem: UnitSystem,
    animationsEnabled: Boolean,
    onHydrationClick: () -> Unit,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    val flour = DoughFormat.formatWeight(context, calculation.flourGrams.toDouble(), 0, unitSystem)
    val water = DoughFormat.formatWeight(context, calculation.waterGrams.toDouble(), 0, unitSystem)
    val gramsLabel = stringResource(R.string.redesign_dough_grams)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.light)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        SummaryColumn(
            label = stringResource(R.string.redesign_dough_flour),
            value = flour.value,
            sub = flour.unitLabel?.lowercase() ?: gramsLabel,
            animationsEnabled = animationsEnabled,
            modifier = Modifier.weight(1f),
        )
        SummaryColumn(
            label = stringResource(R.string.redesign_dough_water),
            value = water.value,
            sub = water.unitLabel?.lowercase() ?: gramsLabel,
            animationsEnabled = animationsEnabled,
            modifier = Modifier.weight(1f),
        )
        HydrationSummaryColumn(
            tenths = config.hydrationTenths,
            sub = stringResource(R.string.redesign_dough_tap_to_edit),
            onClick = onHydrationClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SummaryColumn(
    label: String,
    value: String,
    sub: String,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    Column(
        modifier = modifier.padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = RedesignType.tileSub.copy(fontWeight = FontWeight.ExtraBold, fontSize = 13.sp),
            color = colors.onLight,
            maxLines = 1,
        )
        RollingFitText(
            text = value,
            style = RedesignType.bigNumber,
            color = colors.onLight,
            maxFontSize = 34.sp,
            enabled = animationsEnabled,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Text(
            text = sub,
            style = RedesignType.note,
            color = colors.onLight.copy(alpha = 0.78f),
            maxLines = 1,
        )
    }
}

@Composable
private fun HydrationSummaryColumn(
    tenths: Int,
    sub: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val text = DoughFormat.formatHydrationPercent(tenths)
    val number = text.removeSuffix("%").removeSuffix("٪")
    val stateText = stringResource(R.string.dough_hydration_box_state, text)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { stateDescription = stateText }
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.redesign_dough_hydration),
            style = RedesignType.tileSub.copy(fontWeight = FontWeight.ExtraBold, fontSize = 13.sp),
            color = colors.onLight,
            maxLines = 1,
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val density = LocalDensity.current
            val em = number.length * 0.62f + 0.9f
            val fitSp = with(density) { (maxWidth / em).toSp() }
            val size = minOf(34f, fitSp.value).coerceAtLeast(12f).sp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = number,
                    style = RedesignType.bigNumber.copy(fontSize = size, lineHeight = size * 1.08f),
                    color = colors.onLight,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = localizeNumber("%"),
                    style = RedesignType.bigNumber.copy(
                        fontSize = size * 0.62f,
                        lineHeight = size * 0.62f * 1.08f,
                    ),
                    color = colors.onLight,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Text(
            text = sub,
            style = RedesignType.note,
            color = colors.onLight.copy(alpha = 0.78f),
            maxLines = 1,
        )
    }
}

@Composable
private fun IngredientsSection(
    recipe: DoughRecipeDefinition,
    calculation: DoughCalculation,
    unitSystem: UnitSystem,
    animationsEnabled: Boolean,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    val appSettings = LocalAppSettings.current
    val totalGrams = recipe.ingredients.sumOf { ingredient ->
        amountFor(ingredient.id, calculation).first
    }
    val totalWeight = DoughFormat.formatWeight(context, totalGrams, 0, unitSystem)
    val totalText = if (totalWeight.unitLabel != null) {
        "${totalWeight.value} ${shortUnit(totalWeight.unitLabel, unitSystem)}"
    } else {
        totalWeight.value
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = stringResource(R.string.redesign_dough_ingredients),
                style = RedesignType.sectionTitle,
                color = colors.title,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.redesign_dough_total, totalText),
                style = RedesignType.subtitle,
                color = colors.gray,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.card)
                .padding(horizontal = 16.dp),
        ) {
            recipe.ingredients.forEachIndexed { index, ingredient ->
                val amount = amountFor(ingredient.id, calculation)
                val weight = DoughFormat.formatWeight(context, amount.first, amount.second, unitSystem)
                val sub = when (ingredient.id) {
                    DoughIngredientId.FLOUR -> stringResource(R.string.redesign_dough_ingredient_flour_sub)
                    DoughIngredientId.WATER -> stringResource(
                        R.string.redesign_dough_ingredient_water_sub,
                        DoughFormat.formatUnderTemperature(
                            context,
                            ingredient.subLabelTempF ?: 60.0,
                            appSettings.temperatureSystem,
                        ),
                    )
                    DoughIngredientId.YEAST -> stringResource(R.string.redesign_dough_ingredient_yeast_sub)
                    else -> null
                }
                IngredientRow(
                    name = stringResource(ingredientNameRes(ingredient.id)),
                    sub = sub,
                    weightValue = weight.value,
                    unitLabel = shortUnit(weight.unitLabel, unitSystem),
                    animationsEnabled = animationsEnabled,
                    showDivider = index < recipe.ingredients.lastIndex,
                )
            }
        }
    }
}

private fun ingredientNameRes(id: DoughIngredientId): Int = when (id) {
    DoughIngredientId.FLOUR -> R.string.redesign_dough_ingredient_flour
    DoughIngredientId.WATER -> R.string.redesign_dough_ingredient_water
    DoughIngredientId.YEAST -> R.string.redesign_dough_ingredient_yeast
    DoughIngredientId.SALT -> R.string.redesign_dough_ingredient_salt
    DoughIngredientId.SUGAR -> R.string.redesign_dough_ingredient_sugar
    DoughIngredientId.OLIVE_OIL -> R.string.redesign_dough_ingredient_olive_oil
}

@Composable
private fun shortUnit(unitLabel: String?, unitSystem: UnitSystem): String = when {
    unitLabel == null -> ""
    unitSystem == UnitSystem.METRIC -> stringResource(R.string.redesign_dough_gram_short)
    else -> unitLabel.lowercase()
}

private fun amountFor(id: DoughIngredientId, calculation: DoughCalculation): Pair<Double, Int> =
    when (id) {
        DoughIngredientId.FLOUR -> calculation.flourGrams.toDouble() to 0
        DoughIngredientId.WATER -> calculation.waterGrams.toDouble() to 0
        DoughIngredientId.YEAST -> calculation.yeastGrams to 1
        DoughIngredientId.SALT -> calculation.saltGrams.toDouble() to 0
        DoughIngredientId.SUGAR -> calculation.sugarGrams.toDouble() to 0
        DoughIngredientId.OLIVE_OIL -> calculation.oliveOilGrams.toDouble() to 0
    }

@Composable
private fun IngredientRow(
    name: String,
    sub: String?,
    weightValue: String,
    unitLabel: String,
    animationsEnabled: Boolean,
    showDivider: Boolean,
) {
    val colors = RedesignTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            ) {
                Text(
                    text = name,
                    style = RedesignType.settingLabel,
                    color = colors.title,
                )
                if (sub != null) {
                    Text(
                        text = sub,
                        style = RedesignType.settingSub,
                        color = colors.gray,
                    )
                }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                RollingFitText(
                    text = weightValue,
                    style = RedesignType.rowTitle,
                    color = colors.title,
                    maxFontSize = 20.sp,
                    enabled = animationsEnabled,
                    modifier = Modifier.width(84.dp),
                    textAlign = TextAlign.End,
                )
                if (unitLabel.isNotEmpty()) {
                    Text(
                        text = unitLabel,
                        style = RedesignType.note,
                        color = colors.gray,
                        modifier = Modifier.padding(start = 3.dp, bottom = 2.dp),
                    )
                }
            }
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.dividerLine),
            )
        }
    }
}

@Composable
private fun InstructionsSection(
    recipe: DoughRecipeDefinition,
    timers: List<DoughTimer>,
    nowMillis: Long,
    animationsEnabled: Boolean,
    onStepClick: (Int) -> Unit,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    val appSettings = LocalAppSettings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = stringResource(R.string.redesign_dough_instructions),
                style = RedesignType.sectionTitle,
                color = colors.title,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.redesign_dough_tap_step),
                style = RedesignType.subtitle,
                color = colors.gray,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            recipe.steps.forEach { step ->
                StepCard(
                    step = step,
                    stepText = DoughFormat.formatStepText(
                        context,
                        step,
                        appSettings.temperatureSystem,
                    ),
                    timer = timers.firstOrNull { it.stepNumber == step.number },
                    nowMillis = nowMillis,
                    animationsEnabled = animationsEnabled,
                    onClick = { onStepClick(step.number) },
                )
            }
        }
    }
}

@Composable
private fun StepCard(
    step: DoughStepDef,
    stepText: String,
    timer: DoughTimer?,
    nowMillis: Long,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    val phase = timer?.phase ?: TimerPhase.IDLE
    val hasTimer = step.timing != StepTiming.None
    val showBadge = hasTimer &&
        (phase == TimerPhase.RUNNING || phase == TimerPhase.PAUSED || phase == TimerPhase.RINGING)
    val remaining = timer?.remainingAt(nowMillis) ?: 0L
    val remainingText = DoughFormat.formatRemaining(context, remaining)
    val stateText = when {
        showBadge && phase == TimerPhase.RUNNING -> stringResource(
            R.string.dough_timer_row_running_cd,
            stepText,
            remainingText,
        )
        showBadge && phase == TimerPhase.PAUSED -> stringResource(
            R.string.dough_timer_row_paused_cd,
            stepText,
            remainingText,
        )
        showBadge && phase == TimerPhase.RINGING -> stringResource(
            R.string.dough_timer_row_ringing_cd,
            stepText,
        )
        else -> null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                if (stateText != null) stateDescription = stateText
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(colors.red),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = step.number.luxDigits(),
                style = RedesignType.pill.copy(fontSize = 14.sp, fontWeight = FontWeight.Black),
                color = colors.onRed,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stepText,
            style = RedesignType.stepText,
            color = colors.title,
            modifier = Modifier.weight(1f),
        )
        if (showBadge) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (phase == TimerPhase.RINGING) {
                    stringResource(R.string.dough_timer_times_up_title)
                } else {
                    remainingText
                },
                style = RedesignType.pill,
                color = if (phase == TimerPhase.RINGING) colors.ringProgress else colors.gray,
                maxLines = 1,
            )
        }
    }
}
