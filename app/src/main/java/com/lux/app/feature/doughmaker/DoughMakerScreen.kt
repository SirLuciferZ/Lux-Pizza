package com.lux.app.feature.doughmaker

import android.content.pm.ApplicationInfo
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.entranceTransform
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.component.rememberEntranceProgress
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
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
import com.lux.app.domain.dough.StepTiming
import com.lux.app.domain.dough.TimerPhase
import com.lux.app.domain.model.UnitSystem
import com.lux.app.feature.components.AppTopBar
import com.lux.app.feature.navigation.BottomChromeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@Composable
fun DoughMakerRoute(
    onBack: () -> Unit,
    onHistory: () -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    viewModel: DoughMakerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
                viewModel.undoBookmark(event)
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
        onToggleDebugUnits = viewModel::toggleDebugUnits,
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
    onToggleDebugUnits: () -> Unit,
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
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val animationsEnabled = rememberAnimationsEnabled()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    var showHydrationSheet by rememberSaveable { mutableStateOf(false) }
    val isDebuggable = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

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

    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance +
        LuxDimens.doughBottomExtra

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .then(Modifier.nestedScroll(chrome.nestedScrollConnection)),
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
                val twoColumns = maxWidth >= LuxDimens.doughTwoColumnMinWindow
                val available = (maxWidth - LuxDimens.doughPageHorizontal * 2).coerceAtLeast(0.dp)
                val wide = maxWidth >= LuxDimens.doughTwoColumnMinWindowWide
                val contentWidth = when {
                    !twoColumns -> minOf(available, LuxDimens.doughSingleColumnMaxWidth)
                    else -> minOf(available, LuxDimens.doughContentMaxWidth)
                }
                val leftWidth = if (wide) LuxDimens.doughLeftColumnWide else LuxDimens.doughLeftColumnCompact
                val columnGap = if (wide) LuxDimens.doughColumnGapWide else LuxDimens.doughColumnGapCompact

                val leftColumn: @Composable () -> Unit = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SlidersSection(
                            config = state.config,
                            onCountChange = onCountChange,
                            onSizeChange = onSizeChange,
                            animationsEnabled = animationsEnabled,
                        )
                        StylePillsSection(
                            selected = state.config.style,
                            onStyleChange = onStyleChange,
                            animationsEnabled = animationsEnabled,
                        )
                        SummarySection(
                            config = state.config,
                            unitSystem = state.unitSystem,
                            animationsEnabled = animationsEnabled,
                        )
                        StatsSection(
                            config = state.config,
                            recipe = state.recipe,
                            calculation = state.calculation,
                            unitSystem = state.unitSystem,
                            animationsEnabled = animationsEnabled,
                            onHydrationClick = { showHydrationSheet = true },
                        )
                    }
                }

                val rightColumn: @Composable () -> Unit = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        IngredientsSection(
                            recipe = state.recipe,
                            calculation = state.calculation,
                            unitSystem = state.unitSystem,
                            animationsEnabled = animationsEnabled,
                        )
                        InstructionsSection(
                            recipe = state.recipe,
                            unitSystem = state.unitSystem,
                            timers = state.timers,
                            nowMillis = nowMillis,
                            animationsEnabled = animationsEnabled,
                            onStepClick = onStepOpen,
                        )
                        if (isDebuggable) {
                            DebugUnitsChip(
                                unitSystem = state.unitSystem,
                                onClick = onToggleDebugUnits,
                            )
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .width(contentWidth)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = bottomClearance),
                ) {
                    item(key = "dough_content") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val titleProgress = rememberEntranceProgress(
                                key = "dough_title",
                                enabled = animationsEnabled,
                                index = 0,
                                stepMillis = 50L,
                                durationMillis = 340,
                            )
                            DoughTitleRow(
                                title = stringResource(R.string.dough_title),
                                isSaved = state.isSaved,
                                animationsEnabled = animationsEnabled,
                                onSave = onToggleSave,
                                onHistory = onHistory,
                                modifier = Modifier.entranceTransform(titleProgress),
                            )
                            Spacer(modifier = Modifier.height(LuxDimens.doughTitleToDivider))
                            DoughDivider(modifier = Modifier.entranceTransform(titleProgress))

                            if (twoColumns) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = LuxDimens.doughTitleToSliders),
                                ) {
                                    Column(modifier = Modifier.width(leftWidth)) {
                                        leftColumn()
                                    }
                                    Spacer(modifier = Modifier.width(columnGap))
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(top = LuxDimens.doughHeadingTop),
                                    ) {
                                        rightColumn()
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = LuxDimens.doughTitleToSliders),
                                ) {
                                    leftColumn()
                                    rightColumn()
                                }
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

    if (showHydrationSheet) {
        HydrationSheet(
            currentTenths = state.config.hydrationTenths,
            defaultTenths = state.recipe.defaultHydrationTenths,
            minTenths = state.recipe.minHydrationTenths,
            maxTenths = state.recipe.maxHydrationTenths,
            stepTenths = DoughLimits.HYDRATION_INPUT_STEP_TENTHS,
            onValueChange = onHydrationChange,
            onDismiss = { showHydrationSheet = false },
        )
    }

    val openStep = state.openStep?.let { DoughRecipeCatalog.step(state.recipe, it) }
    if (openStep != null) {
        StepTimerSheet(
            step = openStep,
            stepCount = state.recipe.steps.size,
            stepText = DoughFormat.formatStepText(context, openStep, state.unitSystem),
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
        )
    }
}

@Composable
private fun DoughTitleRow(
    title: String,
    isSaved: Boolean,
    animationsEnabled: Boolean,
    onSave: () -> Unit,
    onHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = LuxDimens.doughTitleTop)
            .heightIn(min = LuxDimens.doughIconButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FitSingleLineText(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.topBarContent,
            maxFontSize = 24.sp,
            modifier = Modifier.weight(1f),
        )
        DoughSaveButton(
            isSaved = isSaved,
            animationsEnabled = animationsEnabled,
            onClick = onSave,
        )
        Spacer(modifier = Modifier.width(LuxDimens.doughHeaderIconGap))
        DoughIconButton(
            painter = painterResource(R.drawable.ic_dough_history),
            contentDescription = stringResource(R.string.dough_history_cd),
            onClick = onHistory,
        )
    }
}

@Composable
private fun DoughSaveButton(
    isSaved: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && animationsEnabled) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "savePressScale",
    )
    val burst = remember { Animatable(0f) }
    var previousSaved by remember { mutableStateOf(isSaved) }
    LaunchedEffect(isSaved, animationsEnabled) {
        if (isSaved && !previousSaved && animationsEnabled) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
        previousSaved = isSaved
    }
    val description = stringResource(
        if (isSaved) R.string.dough_remove_saved_cd else R.string.dough_save_cd,
    )

    Box(
        modifier = Modifier
            .size(LuxDimens.doughIconButton)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (burst.value > 0f && burst.value < 1f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val progress = burst.value
                val center = Offset(size.width / 2f, size.height / 2f)
                val inner = 13.dp.toPx() + 8.dp.toPx() * progress
                val outer = inner + 5.dp.toPx()
                val alpha = (1f - progress).coerceIn(0f, 1f)
                for (index in 0 until 8) {
                    val angle = Math.toRadians((index * 45.0))
                    val direction = Offset(
                        x = kotlin.math.cos(angle).toFloat(),
                        y = kotlin.math.sin(angle).toFloat(),
                    )
                    drawLine(
                        color = colors.topBarContent.copy(alpha = alpha),
                        start = center + direction * inner,
                        end = center + direction * outer,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
        ) {
            AnimatedContent(
                targetState = isSaved,
                transitionSpec = {
                    (scaleIn(initialScale = 0.6f, animationSpec = tween(200)) +
                        fadeIn(animationSpec = tween(150))) togetherWith
                        (scaleOut(targetScale = 0.6f, animationSpec = tween(140)) +
                            fadeOut(animationSpec = tween(110)))
                },
                label = "saveIconSwap",
            ) { saved ->
                Icon(
                    painter = painterResource(
                        if (saved) R.drawable.ic_dough_bookmark_filled else R.drawable.ic_dough_bookmark_outline,
                    ),
                    contentDescription = null,
                    tint = colors.topBarContent,
                    modifier = Modifier.size(LuxDimens.doughHeaderIcon),
                )
            }
        }
    }
}

@Composable
private fun SlidersSection(
    config: DoughConfig,
    onCountChange: (Int) -> Unit,
    onSizeChange: (Int) -> Unit,
    animationsEnabled: Boolean,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val entryProgress = rememberEntranceProgress(
        key = "dough_sliders",
        enabled = animationsEnabled,
        index = 1,
        stepMillis = 50L,
        durationMillis = 360,
    )
    val sizeText = DoughFormat.formatPizzaSize(context, config.sizeInches)
    val countLabel = stringResource(R.string.dough_pizzas_label, config.count)
    val sizeLabel = stringResource(R.string.dough_size_label, sizeText)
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
        sizeText,
        config.sizeInches - DoughLimits.SIZE_MIN_INCHES + 1,
        DoughLimits.SIZE_MAX_INCHES - DoughLimits.SIZE_MIN_INCHES + 1,
    )
    val labelStyle = MaterialTheme.typography.bodyMedium.copy(letterSpacing = 0.5.sp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .entranceTransform(entryProgress),
    ) {
        DoughSlider(
            value = config.count,
            range = DoughLimits.COUNT_MIN..DoughLimits.COUNT_MAX,
            onValueChange = onCountChange,
            label = pizzasCd,
            contentDescription = pizzasCd,
            stateDescription = pizzasState,
        )
        RollingText(
            text = countLabel,
            style = labelStyle,
            color = colors.topBarContent,
            enabled = animationsEnabled,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(LuxDimens.doughSliderBlockGap))
        DoughSlider(
            value = config.sizeInches,
            range = DoughLimits.SIZE_MIN_INCHES..DoughLimits.SIZE_MAX_INCHES,
            onValueChange = onSizeChange,
            label = sizeCd,
            contentDescription = sizeCd,
            stateDescription = sizeState,
        )
        RollingText(
            text = sizeLabel,
            style = labelStyle,
            color = colors.topBarContent,
            enabled = animationsEnabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StylePillsSection(
    selected: DoughStyle,
    onStyleChange: (DoughStyle) -> Unit,
    animationsEnabled: Boolean,
) {
    val progress = rememberEntranceProgress(
        key = "dough_pills",
        enabled = animationsEnabled,
        index = 2,
        stepMillis = 50L,
        durationMillis = 360,
    )
    DoughStylePills(
        selected = selected,
        onSelect = onStyleChange,
        modifier = Modifier
            .padding(top = LuxDimens.doughPillsTop)
            .entranceTransform(progress),
    )
}

@Composable
private fun SummarySection(
    config: DoughConfig,
    unitSystem: UnitSystem,
    animationsEnabled: Boolean,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val progress = rememberEntranceProgress(
        key = "dough_summary",
        enabled = animationsEnabled,
        index = 3,
        stepMillis = 50L,
        durationMillis = 360,
    )
    val styleLabel = DoughFormat.styleLabel(context, config.style)
    val sizeText = DoughFormat.formatPizzaSize(context, config.sizeInches)
    val summary = pluralStringResource(
        R.plurals.dough_summary,
        config.count,
        config.count,
        styleLabel,
        sizeText,
    )
    RollingFitText(
        text = summary,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 17.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.4.sp,
        ),
        color = colors.topBarContent,
        maxFontSize = 17.sp,
        enabled = animationsEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = LuxDimens.doughSummaryTop)
            .entranceTransform(progress),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun StatsSection(
    config: DoughConfig,
    recipe: DoughRecipeDefinition,
    calculation: DoughCalculation,
    unitSystem: UnitSystem,
    animationsEnabled: Boolean,
    onHydrationClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val progress = rememberEntranceProgress(
        key = "dough_stats",
        enabled = animationsEnabled,
        index = 3,
        stepMillis = 50L,
        durationMillis = 360,
    )
    val flour = DoughFormat.formatWeight(context, calculation.flourGrams.toDouble(), 0, unitSystem)
    val water = DoughFormat.formatWeight(context, calculation.waterGrams.toDouble(), 0, unitSystem)
    val hydrationText = DoughFormat.formatHydrationPercent(config.hydrationTenths)
    val hydrationChanged = config.hydrationTenths != recipe.defaultHydrationTenths

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = LuxDimens.doughStatsTop)
            .entranceTransform(progress),
        verticalAlignment = Alignment.Top,
    ) {
        StatBox(
            label = stringResource(R.string.dough_stat_flour),
            value = flour.value,
            unitLabel = flour.unitLabel,
            animationsEnabled = animationsEnabled,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(LuxDimens.doughStatGap))
        StatBox(
            label = stringResource(R.string.dough_stat_water),
            value = water.value,
            unitLabel = water.unitLabel,
            animationsEnabled = animationsEnabled,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(LuxDimens.doughStatGap))
        HydrationStatBox(
            label = stringResource(R.string.dough_stat_hydration),
            hydrationText = hydrationText,
            changed = hydrationChanged,
            animationsEnabled = animationsEnabled,
            onClick = onHydrationClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatBox(
    label: String,
    value: String,
    unitLabel: String?,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    Column(
        modifier = modifier.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FitSingleLineText(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.mutedText,
            maxFontSize = 15.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(2.dp))
        RollingFitText(
            text = value,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 36.sp,
                lineHeight = 40.sp,
            ),
            color = colors.topBarContent,
            maxFontSize = 36.sp,
            enabled = animationsEnabled,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        if (unitLabel != null) {
            Text(
                text = unitLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.mutedText,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Spacer(modifier = Modifier.height(13.dp))
        }
    }
}

@Composable
private fun HydrationStatBox(
    label: String,
    hydrationText: String,
    changed: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && animationsEnabled) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "hydrationPressScale",
    )
    val pulse = remember { Animatable(1f) }
    var previousTenths by remember { mutableStateOf<Int?>(null) }
    var savedTenths by remember { mutableStateOf<Int?>(null) }
    // The current value is passed as text. Compare the text so this box needs no extra key.
    LaunchedEffect(hydrationText, animationsEnabled) {
        savedTenths = previousTenths
        if (previousTenths != null && previousTenths != hydrationText.hashCode() && animationsEnabled) {
            pulse.snapTo(1.14f)
            pulse.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
            )
        }
        previousTenths = hydrationText.hashCode()
    }
    val stateText = stringResource(
        if (changed) R.string.dough_hydration_box_state else R.string.dough_hydration_box_state_default,
        hydrationText,
    )
    val changedDescription = stringResource(R.string.dough_hydration_changed_cd)

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { stateDescription = stateText }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            FitSingleLineText(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.mutedText,
                maxFontSize = 15.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            androidx.compose.animation.AnimatedVisibility(
                visible = changed,
                enter = fadeIn(tween(220)) + scaleIn(tween(220)),
                exit = fadeOut(tween(160)) + scaleOut(tween(160)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 8.dp)
                    .semantics { contentDescription = changedDescription },
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(colors.accent, CircleShape)
                        .border(1.dp, colors.accentThumbRing, CircleShape),
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        RollingFitText(
            text = hydrationText,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 36.sp,
                lineHeight = 40.sp,
            ),
            color = colors.topBarContent,
            maxFontSize = 36.sp,
            enabled = animationsEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = pulse.value
                    scaleY = pulse.value
                },
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(13.dp))
    }
}

@Composable
private fun IngredientsSection(
    recipe: DoughRecipeDefinition,
    calculation: DoughCalculation,
    unitSystem: UnitSystem,
    animationsEnabled: Boolean,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val progress = rememberEntranceProgress(
        key = "dough_ingredients",
        enabled = animationsEnabled,
        index = 4,
        stepMillis = 50L,
        durationMillis = 360,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = LuxDimens.doughHeadingTop)
            .entranceTransform(progress),
    ) {
        FitSingleLineText(
            text = stringResource(R.string.dough_ingredients_heading),
            style = MaterialTheme.typography.displaySmall,
            color = colors.mutedText,
            maxFontSize = 28.sp,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(LuxDimens.doughHeadingToRows))
        recipe.ingredients.forEachIndexed { index, ingredient ->
            if (index > 0) Spacer(modifier = Modifier.height(LuxDimens.doughIngredientRowGap))
            IngredientRow(
                ingredient = ingredient,
                amount = amountFor(ingredient.id, calculation),
                unitSystem = unitSystem,
                animationsEnabled = animationsEnabled,
            )
        }
        Spacer(modifier = Modifier.height(LuxDimens.doughStatsBottom))
        DoughDivider()
    }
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
    ingredient: DoughIngredientDef,
    amount: Pair<Double, Int>,
    unitSystem: UnitSystem,
    animationsEnabled: Boolean,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val name = stringResource(ingredient.nameRes)
    val subLabel = ingredient.subLabelRes?.let { res ->
        if (ingredient.subLabelTempF != null) {
            stringResource(
                res,
                DoughFormat.formatUnderTemperature(context, ingredient.subLabelTempF, unitSystem),
            )
        } else {
            stringResource(res)
        }
    }
    val weight = DoughFormat.formatWeight(context, amount.first, amount.second, unitSystem)
    val hasSubLabel = subLabel != null

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            ) {
                FitSingleLineText(
                    text = name,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                    color = colors.topBarContent,
                    maxFontSize = 22.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (subLabel != null) {
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.mutedText,
                        maxLines = 2,
                    )
                }
            }
            Row(
                modifier = Modifier.weight(0.92f),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.End,
            ) {
                RollingFitText(
                    text = weight.value,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                    color = colors.topBarContent,
                    maxFontSize = 22.sp,
                    enabled = animationsEnabled,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End,
                )
                if (weight.unitLabel != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = weight.unitLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mutedText,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
            }
        }
        if (hasSubLabel) {
            Spacer(modifier = Modifier.height(LuxDimens.doughIngredientDividerTop))
            Box(
                modifier = Modifier
                    .width(LuxDimens.doughIngredientDividerWidth)
                    .height(LuxDimens.doughDivider)
                    .background(colors.divider),
            )
            Spacer(modifier = Modifier.height(LuxDimens.doughIngredientDividerBottom))
        }
    }
}

@Composable
private fun InstructionsSection(
    recipe: DoughRecipeDefinition,
    unitSystem: UnitSystem,
    timers: List<DoughTimer>,
    nowMillis: Long,
    animationsEnabled: Boolean,
    onStepClick: (Int) -> Unit,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val progress = rememberEntranceProgress(
        key = "dough_instructions",
        enabled = animationsEnabled,
        index = 5,
        stepMillis = 50L,
        durationMillis = 360,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = LuxDimens.doughInstructionsTop)
            .entranceTransform(progress),
    ) {
        FitSingleLineText(
            text = stringResource(R.string.dough_instructions_heading),
            style = MaterialTheme.typography.displaySmall,
            color = colors.mutedText,
            maxFontSize = 28.sp,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(LuxDimens.doughHeadingToRows))
        recipe.steps.forEach { step ->
            StepRow(
                step = step,
                stepText = DoughFormat.formatStepText(context, step, unitSystem),
                timer = timers.firstOrNull { it.stepNumber == step.number },
                nowMillis = nowMillis,
                animationsEnabled = animationsEnabled,
                onClick = { onStepClick(step.number) },
            )
        }
    }
}

@Composable
private fun StepRow(
    step: DoughStepDef,
    stepText: String,
    timer: DoughTimer?,
    nowMillis: Long,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val animations = rememberAnimationsEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && animationsEnabled) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "stepPressScale",
    )
    val phase = timer?.phase ?: TimerPhase.IDLE
    val hasTimer = step.timing != StepTiming.None
    val showBadge = hasTimer && (phase == TimerPhase.RUNNING || phase == TimerPhase.PAUSED || phase == TimerPhase.RINGING)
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
    val stepStyle = MaterialTheme.typography.titleLarge.copy(
        fontSize = 19.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.2.sp,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = LuxDimens.doughStepMinHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                if (stateText != null) stateDescription = stateText
            }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${step.number}.",
            style = stepStyle,
            color = colors.topBarContent,
            modifier = Modifier.width(LuxDimens.doughStepNumberWidth),
        )
        Text(
            text = stepText,
            style = stepStyle,
            color = colors.topBarContent,
            modifier = Modifier.weight(1f),
        )
        if (showBadge) {
            Spacer(modifier = Modifier.width(8.dp))
            TimerRowBadge(
                phase = phase,
                remainingText = remainingText,
                animationsEnabled = animations && animationsEnabled,
            )
        }
    }
}

@Composable
private fun TimerRowBadge(
    phase: TimerPhase,
    remainingText: String,
    animationsEnabled: Boolean,
) {
    val colors = LuxTheme.colors
    val infinite = rememberInfiniteTransition(label = "rowRingPulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.25f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "rowRingPulseValue",
    )
    val dotScale = if (phase == TimerPhase.RINGING && animationsEnabled) pulse else 1f
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .graphicsLayer {
                    scaleX = dotScale
                    scaleY = dotScale
                }
                .background(colors.accent, CircleShape)
                .border(1.dp, colors.accentThumbRing, CircleShape),
        )
        Column(horizontalAlignment = Alignment.End) {
            if (phase == TimerPhase.RINGING) {
                Text(
                    text = stringResource(R.string.dough_timer_times_up),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.topBarContent,
                    maxLines = 1,
                )
            } else {
                Text(
                    text = remainingText,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.topBarContent,
                    maxLines = 1,
                )
            }
            if (phase == TimerPhase.PAUSED) {
                Text(
                    text = stringResource(R.string.dough_timer_paused),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedText,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DebugUnitsChip(
    unitSystem: UnitSystem,
    onClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    val unitName = stringResource(
        when (unitSystem) {
            UnitSystem.METRIC -> R.string.dough_unit_metric
            UnitSystem.IMPERIAL -> R.string.dough_unit_imperial
        },
    )
    val description = stringResource(R.string.dough_debug_units_cd)
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .border(1.dp, colors.divider, CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics { contentDescription = description }
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text(
                text = stringResource(R.string.dough_debug_units, unitName),
                style = MaterialTheme.typography.labelLarge,
                color = colors.mutedText,
            )
        }
    }
}
