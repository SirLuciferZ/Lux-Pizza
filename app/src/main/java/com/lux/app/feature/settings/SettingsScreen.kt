package com.lux.app.feature.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.BuildConfig
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxNight
import com.lux.app.core.designsystem.theme.LuxPaper
import com.lux.app.core.designsystem.theme.LuxSettingDivider
import com.lux.app.core.designsystem.theme.LuxSwitchOff
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.dough.DoughLimits
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.dough.DoughUnits
import com.lux.app.domain.model.AlcoholAgeAnswer
import com.lux.app.domain.model.PizzaSizeUnit
import com.lux.app.domain.model.TemperatureUnit
import com.lux.app.domain.model.ThemeMode
import com.lux.app.domain.model.UnitSystem
import com.lux.app.feature.agecheck.AgeCheckScreen
import com.lux.app.feature.doughmaker.DoughFormat
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.timer.DoughTimerNotifier
import kotlin.math.roundToInt

private val PageMaxWidth = 600.dp
private val SideMargin = 20.dp
private val CardCorner = 18.dp
private val CardSidePad = 16.dp
private val RowVertPad = 8.dp
private val RowMinHeight = 60.dp
private val StackedVertPad = 12.dp
private val LabelControlGap = 10.dp
private val LabelSize = 22.sp
private val SubtitleSize = 16.sp
private val SectionTitleSize = 28.sp
private val TextSpacing = 0.3.sp

private enum class SettingsDialog {
    NONE,
    CLEAR_RECIPE_HISTORY,
    CLEAR_DOUGH_HISTORY,
    CLEAR_BOOKMARKS,
    RESET_DOUGH,
    RESET_ALL,
    PRIVACY,
}

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshSystemPermissions()
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.stopTestAlarm() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshSystemPermissions()
        if (!granted) openAppNotificationSettings(context)
    }

    SettingsScreen(
        state = state,
        animationsEnabled = rememberAnimationsEnabled(),
        onBack = onBack,
        chrome = chrome,
        modifier = modifier,
        onThemeModeChange = viewModel::setThemeMode,
        onReduceMotionChange = viewModel::setReduceMotion,
        onKeepScreenOnChange = viewModel::setKeepScreenOn,
        onUnitSystemChange = viewModel::setUnitSystem,
        onPizzaSizeUnitChange = viewModel::setPizzaSizeUnit,
        onTemperatureUnitChange = viewModel::setTemperatureUnit,
        onCountChange = viewModel::setCount,
        onSizeChange = viewModel::setSizeInches,
        onStyleChange = viewModel::setStyle,
        onHydrationChange = viewModel::setHydrationTenths,
        onResetDoughValues = viewModel::resetDoughValues,
        onAlarmSoundChange = viewModel::setAlarmSound,
        onVibrationChange = viewModel::setVibration,
        onShowAlcoholicDrinksChange = viewModel::setShowAlcoholicDrinks,
        onAlcoholAgeAnswerChange = viewModel::setAlcoholAgeAnswer,
        onToggleTestAlarm = viewModel::toggleTestAlarm,
        onOpenNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !state.permissions.notificationsAllowed
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                openAppNotificationSettings(context)
            }
        },
        onOpenExactAlarms = { openExactAlarmSettings(context) },
        onOpenChannel = { channelId ->
            viewModel.ensureChannels()
            openChannelSettings(context, channelId)
        },
        onClearRecipeHistory = viewModel::clearRecipeHistory,
        onClearDoughHistory = viewModel::clearDoughHistory,
        onClearBookmarks = viewModel::clearBookmarks,
        onResetAllSettings = viewModel::resetAllSettings,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    animationsEnabled: Boolean,
    onBack: () -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    onThemeModeChange: (ThemeMode) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onUnitSystemChange: (UnitSystem) -> Unit,
    onPizzaSizeUnitChange: (PizzaSizeUnit) -> Unit,
    onTemperatureUnitChange: (TemperatureUnit) -> Unit,
    onCountChange: (Int) -> Unit,
    onSizeChange: (Int) -> Unit,
    onStyleChange: (DoughStyle) -> Unit,
    onHydrationChange: (Int) -> Unit,
    onResetDoughValues: () -> Unit,
    onAlarmSoundChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onShowAlcoholicDrinksChange: (Boolean) -> Unit,
    onAlcoholAgeAnswerChange: (AlcoholAgeAnswer?) -> Unit,
    onToggleTestAlarm: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenExactAlarms: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onClearRecipeHistory: () -> Unit,
    onClearDoughHistory: () -> Unit,
    onClearBookmarks: () -> Unit,
    onResetAllSettings: () -> Unit,
) {
    val colors = LuxTheme.colors
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance

    var manageDataExpanded by rememberSaveable { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf(SettingsDialog.NONE) }
    var ageCheckOpen by rememberSaveable { mutableStateOf(false) }

    val settings = state.settings
    val config = state.doughConfig
    val recipe = state.recipe

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(chrome.nestedScrollConnection),
        ) {
            SettingsHeader(onBack = onBack)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = PageMaxWidth)
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = bottomClearance),
                ) {
                    item(key = "appearance") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SectionTitle(stringResource(R.string.settings_section_appearance))
                            SettingsCard {
                                StackedSegmentRow(
                                    label = stringResource(R.string.settings_theme),
                                    options = listOf(
                                        ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                                        ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                                        ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
                                    ),
                                    selected = settings.themeMode,
                                    onSelect = onThemeModeChange,
                                    animationsEnabled = animationsEnabled,
                                )
                                CardDivider()
                                SwitchRow(
                                    label = stringResource(R.string.settings_reduce_motion),
                                    subtitle = null,
                                    checked = settings.reduceMotion,
                                    onCheckedChange = onReduceMotionChange,
                                    animationsEnabled = animationsEnabled,
                                )
                                CardDivider()
                                SwitchRow(
                                    label = stringResource(R.string.settings_keep_screen_on),
                                    subtitle = stringResource(R.string.settings_keep_screen_on_sub),
                                    checked = settings.keepScreenOn,
                                    onCheckedChange = onKeepScreenOnChange,
                                    animationsEnabled = animationsEnabled,
                                )
                            }
                        }
                    }

                    item(key = "units") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SectionTitle(stringResource(R.string.settings_section_units))
                            SettingsCard {
                                SegmentRow(
                                    label = stringResource(R.string.settings_measurements),
                                    options = listOf(
                                        UnitSystem.METRIC to stringResource(R.string.settings_metric),
                                        UnitSystem.IMPERIAL to stringResource(R.string.settings_imperial),
                                    ),
                                    selected = settings.unitSystem,
                                    onSelect = onUnitSystemChange,
                                    animationsEnabled = animationsEnabled,
                                )
                                CardDivider()
                                SegmentRow(
                                    label = stringResource(R.string.settings_pizza_size),
                                    options = listOf(
                                        PizzaSizeUnit.INCH to stringResource(R.string.settings_inch),
                                        PizzaSizeUnit.CENTIMETER to stringResource(R.string.settings_cm),
                                    ),
                                    selected = settings.pizzaSizeUnit,
                                    onSelect = onPizzaSizeUnitChange,
                                    animationsEnabled = animationsEnabled,
                                )
                                CardDivider()
                                SegmentRow(
                                    label = stringResource(R.string.settings_temperature),
                                    options = listOf(
                                        TemperatureUnit.CELSIUS to stringResource(R.string.settings_celsius),
                                        TemperatureUnit.FAHRENHEIT to stringResource(R.string.settings_fahrenheit),
                                    ),
                                    selected = settings.temperatureUnit,
                                    onSelect = onTemperatureUnitChange,
                                    animationsEnabled = animationsEnabled,
                                )
                            }
                        }
                    }

                    item(key = "drinks") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SectionTitle(stringResource(R.string.settings_section_drinks))
                            SettingsCard {
                                SwitchRow(
                                    label = stringResource(R.string.settings_show_alcoholic_drinks),
                                    subtitle = stringResource(R.string.settings_show_alcoholic_drinks_sub),
                                    checked = settings.showAlcoholicDrinks,
                                    onCheckedChange = { enabled ->
                                        if (enabled) {
                                            ageCheckOpen = true
                                        } else {
                                            onShowAlcoholicDrinksChange(false)
                                        }
                                    },
                                    animationsEnabled = animationsEnabled,
                                )
                            }
                        }
                    }

                    item(key = "dough_defaults") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SectionTitle(stringResource(R.string.settings_section_dough))
                            SettingsCard {
                                val sizeValue = if (settings.pizzaSizeUnit == PizzaSizeUnit.INCH) {
                                    stringResource(R.string.settings_value_in, config.sizeInches)
                                } else {
                                    stringResource(
                                        R.string.settings_value_cm,
                                        DoughUnits.inchesToCentimeters(config.sizeInches).roundToInt(),
                                    )
                                }
                                StepperRow(
                                    label = stringResource(R.string.settings_pizzas),
                                    valueText = config.count.toString(),
                                    canDecrease = config.count > DoughLimits.COUNT_MIN,
                                    canIncrease = config.count < DoughLimits.COUNT_MAX,
                                    onDecrease = { onCountChange(config.count - 1) },
                                    onIncrease = { onCountChange(config.count + 1) },
                                )
                                CardDivider()
                                StepperRow(
                                    label = stringResource(R.string.settings_pizza_size),
                                    valueText = sizeValue,
                                    canDecrease = config.sizeInches > DoughLimits.SIZE_MIN_INCHES,
                                    canIncrease = config.sizeInches < DoughLimits.SIZE_MAX_INCHES,
                                    onDecrease = { onSizeChange(config.sizeInches - 1) },
                                    onIncrease = { onSizeChange(config.sizeInches + 1) },
                                )
                                CardDivider()
                                StackedSegmentRow(
                                    label = stringResource(R.string.settings_thickness),
                                    options = listOf(
                                        DoughStyle.THIN to stringResource(R.string.dough_style_thin),
                                        DoughStyle.REGULAR to stringResource(R.string.dough_style_regular),
                                        DoughStyle.THICK to stringResource(R.string.dough_style_thick),
                                    ),
                                    selected = config.style,
                                    onSelect = onStyleChange,
                                    animationsEnabled = animationsEnabled,
                                )
                                CardDivider()
                                StepperRow(
                                    label = stringResource(R.string.settings_hydration),
                                    valueText = DoughFormat.formatHydrationPercent(config.hydrationTenths),
                                    canDecrease = config.hydrationTenths > recipe.minHydrationTenths,
                                    canIncrease = config.hydrationTenths < recipe.maxHydrationTenths,
                                    onDecrease = {
                                        onHydrationChange(
                                            config.hydrationTenths - DoughLimits.HYDRATION_STEP_TENTHS,
                                        )
                                    },
                                    onIncrease = {
                                        onHydrationChange(
                                            config.hydrationTenths + DoughLimits.HYDRATION_STEP_TENTHS,
                                        )
                                    },
                                )
                                CardDivider()
                                ArrowRow(
                                    label = stringResource(R.string.settings_reset_dough_values),
                                    subtitle = null,
                                    onClick = { dialog = SettingsDialog.RESET_DOUGH },
                                )
                            }
                        }
                    }

                    item(key = "timers") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SectionTitle(stringResource(R.string.settings_section_timers))
                            SettingsCard {
                                StatusRow(
                                    label = stringResource(R.string.settings_notifications),
                                    subtitle = stringResource(R.string.settings_notifications_sub),
                                    pillText = stringResource(
                                        if (state.permissions.notificationsAllowed) {
                                            R.string.settings_allowed
                                        } else {
                                            R.string.settings_blocked
                                        },
                                    ),
                                    onPillClick = onOpenNotifications,
                                )
                                CardDivider()
                                StatusRow(
                                    label = stringResource(R.string.settings_exact_alarms),
                                    subtitle = if (state.permissions.exactAlarmsAllowed) {
                                        null
                                    } else {
                                        stringResource(R.string.settings_exact_alarms_blocked_sub)
                                    },
                                    pillText = stringResource(
                                        if (state.permissions.exactAlarmsAllowed) {
                                            R.string.settings_allowed
                                        } else {
                                            R.string.settings_allow
                                        },
                                    ),
                                    onPillClick = onOpenExactAlarms,
                                )
                                CardDivider()
                                SwitchRow(
                                    label = stringResource(R.string.settings_alarm_sound),
                                    subtitle = null,
                                    checked = settings.alarmSound,
                                    onCheckedChange = onAlarmSoundChange,
                                    animationsEnabled = animationsEnabled,
                                )
                                CardDivider()
                                SwitchRow(
                                    label = stringResource(R.string.settings_vibration),
                                    subtitle = null,
                                    checked = settings.vibration,
                                    onCheckedChange = onVibrationChange,
                                    animationsEnabled = animationsEnabled,
                                )
                                CardDivider()
                                ArrowRow(
                                    label = stringResource(R.string.settings_running_timer_notification),
                                    subtitle = null,
                                    onClick = { onOpenChannel(DoughTimerNotifier.CHANNEL_RUNNING) },
                                )
                                CardDivider()
                                ArrowRow(
                                    label = stringResource(R.string.settings_alarm_notification),
                                    subtitle = null,
                                    onClick = { onOpenChannel(DoughTimerNotifier.CHANNEL_ALARM) },
                                )
                                CardDivider()
                                ArrowRow(
                                    label = stringResource(R.string.settings_test_alarm),
                                    subtitle = stringResource(R.string.settings_test_alarm_sub),
                                    onClick = onToggleTestAlarm,
                                )
                            }
                        }
                    }

                    item(key = "manage_data") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 22.dp),
                        ) {
                            ManageDataCard(
                                expanded = manageDataExpanded,
                                onToggle = { manageDataExpanded = !manageDataExpanded },
                                animationsEnabled = animationsEnabled,
                                recipeCount = state.recipeHistoryCount,
                                doughCount = state.doughHistoryCount,
                                savedCount = state.bookmarksSavedCount,
                                onClearRecipe = { dialog = SettingsDialog.CLEAR_RECIPE_HISTORY },
                                onClearDough = { dialog = SettingsDialog.CLEAR_DOUGH_HISTORY },
                                onClearBookmarks = { dialog = SettingsDialog.CLEAR_BOOKMARKS },
                                onResetAll = { dialog = SettingsDialog.RESET_ALL },
                            )
                        }
                    }

                    item(key = "about") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SectionTitle(stringResource(R.string.settings_section_about))
                            SettingsCard {
                                RowFrame {
                                    SettingLabel(
                                        text = stringResource(R.string.settings_about_name),
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.settings_version,
                                            BuildConfig.VERSION_NAME,
                                        ),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontSize = 20.sp,
                                            lineHeight = 24.sp,
                                            letterSpacing = TextSpacing,
                                        ),
                                        color = colors.cardMuted,
                                        maxLines = 1,
                                    )
                                }
                                CardDivider()
                                RowFrame(
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = LocalIndication.current,
                                        role = Role.Button,
                                        onClick = { dialog = SettingsDialog.PRIVACY },
                                    ),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        SettingLabel(stringResource(R.string.settings_privacy))
                                        SettingSubtitle(stringResource(R.string.settings_privacy_sub))
                                    }
                                }
                            }
                        }
                    }

                    item(key = "footer") {
                        Text(
                            text = stringResource(R.string.settings_footer),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 18.sp,
                                lineHeight = 22.sp,
                                letterSpacing = TextSpacing,
                            ),
                            color = colors.mutedText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 26.dp, bottom = 30.dp),
                        )
                    }
                }
            }
        }
    }

    if (dialog != SettingsDialog.NONE) {
        SettingsConfirmDialog(
            dialog = dialog,
            onDismiss = { dialog = SettingsDialog.NONE },
            onConfirm = {
                val current = dialog
                dialog = SettingsDialog.NONE
                when (current) {
                    SettingsDialog.CLEAR_RECIPE_HISTORY -> onClearRecipeHistory()
                    SettingsDialog.CLEAR_DOUGH_HISTORY -> onClearDoughHistory()
                    SettingsDialog.CLEAR_BOOKMARKS -> onClearBookmarks()
                    SettingsDialog.RESET_DOUGH -> onResetDoughValues()
                    SettingsDialog.RESET_ALL -> onResetAllSettings()
                    else -> Unit
                }
            },
        )
    }
    if (ageCheckOpen) {
        AgeCheckScreen(
            onYes = {
                ageCheckOpen = false
                onShowAlcoholicDrinksChange(true)
                onAlcoholAgeAnswerChange(AlcoholAgeAnswer.YES)
            },
            onNo = {
                ageCheckOpen = false
                onShowAlcoholicDrinksChange(false)
                onAlcoholAgeAnswerChange(AlcoholAgeAnswer.NO)
            },
            onDismiss = { ageCheckOpen = false },
        )
    }
}

@Composable
internal fun SettingsHeader(onBack: () -> Unit, title: String = stringResource(R.string.settings_title)) {
    val colors = LuxTheme.colors
    val backDescription = stringResource(R.string.settings_back_cd)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .background(colors.background),
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = PageMaxWidth)
                .fillMaxWidth()
                .padding(start = 16.dp, top = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(
                modifier = Modifier
                    .size(width = 20.dp, height = 30.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onBack,
                    )
                    .semantics { contentDescription = backDescription },
            ) {
                val strokeWidth = 5.dp.toPx()
                val half = strokeWidth / 2f
                val inset = 1.dp.toPx()
                val path = Path().apply {
                    moveTo(size.width - half - 2.dp.toPx(), half + inset)
                    lineTo(half + inset, size.height / 2f)
                    lineTo(size.width - half - 2.dp.toPx(), size.height - half - inset)
                }
                drawPath(
                    path = path,
                    color = colors.topBarContent,
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 40.sp,
                    lineHeight = 44.sp,
                    letterSpacing = TextSpacing,
                ),
                color = colors.topBarContent,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    val colors = LuxTheme.colors
    Text(
        text = text,
        style = MaterialTheme.typography.displaySmall.copy(
            fontSize = SectionTitleSize,
            lineHeight = 32.sp,
            letterSpacing = TextSpacing,
        ),
        color = colors.mutedText,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SideMargin, end = SideMargin, top = 22.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SideMargin)
            .clip(RoundedCornerShape(CardCorner))
            .background(LuxTheme.colors.cardSurface),
        content = content,
    )
}

@Composable
private fun CardDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CardSidePad)
            .height(1.dp)
            .background(LuxSettingDivider),
    )
}

@Composable
private fun RowFrame(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .padding(horizontal = CardSidePad, vertical = RowVertPad),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun SettingLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LuxTheme.colors.cardContent,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall.copy(
            fontSize = LabelSize,
            lineHeight = 26.sp,
            letterSpacing = TextSpacing,
        ),
        color = color,
        modifier = modifier,
    )
}

@Composable
private fun SettingSubtitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontSize = SubtitleSize,
            lineHeight = 19.sp,
            letterSpacing = TextSpacing,
        ),
        color = LuxTheme.colors.cardMuted,
        modifier = Modifier.padding(top = 2.dp),
    )
}

@Composable
private fun SwitchRow(
    label: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    animationsEnabled: Boolean,
) {
    RowFrame {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = LabelControlGap),
        ) {
            SettingLabel(label)
            if (subtitle != null) SettingSubtitle(subtitle)
        }
        LuxSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            animationsEnabled = animationsEnabled,
        )
    }
}

@Composable
private fun ArrowRow(
    label: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labelColor: Color = LuxTheme.colors.cardContent,
    showArrow: Boolean = true,
) {
    val colors = LuxTheme.colors
    RowFrame(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = LocalIndication.current,
            role = Role.Button,
            onClick = onClick,
        ),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = LabelControlGap),
        ) {
            SettingLabel(text = label, color = labelColor)
            if (subtitle != null) SettingSubtitle(subtitle)
        }
        if (showArrow) {
            Text(
                text = ">",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 26.sp,
                    lineHeight = 26.sp,
                    letterSpacing = TextSpacing,
                ),
                color = colors.cardMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StatusRow(
    label: String,
    subtitle: String?,
    pillText: String,
    onPillClick: () -> Unit,
) {
    RowFrame {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = LabelControlGap),
        ) {
            SettingLabel(label)
            if (subtitle != null) SettingSubtitle(subtitle)
        }
        StatusPill(text = pillText, onClick = onPillClick)
    }
}

@Composable
private fun StatusPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.accent, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 18.sp,
                lineHeight = 21.sp,
                letterSpacing = TextSpacing,
            ),
            color = colors.onAccent,
            maxLines = 1,
        )
    }
}

@Composable
private fun <T> SegmentRow(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    animationsEnabled: Boolean,
) {
    RowFrame {
        SettingLabel(
            text = label,
            modifier = Modifier
                .weight(1f)
                .padding(end = LabelControlGap),
        )
        SegmentedControl(
            options = options,
            selected = selected,
            onSelect = onSelect,
            animationsEnabled = animationsEnabled,
            fillWidth = false,
        )
    }
}

@Composable
private fun <T> StackedSegmentRow(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    animationsEnabled: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CardSidePad, vertical = StackedVertPad),
    ) {
        SettingLabel(label)
        Spacer(modifier = Modifier.height(8.dp))
        SegmentedControl(
            options = options,
            selected = selected,
            onSelect = onSelect,
            animationsEnabled = animationsEnabled,
            fillWidth = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun <T> SegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    animationsEnabled: Boolean,
    fillWidth: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val trackShape = RoundedCornerShape(22.dp)
    Row(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .clip(trackShape)
            .background(LuxNight)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val background by animateColorAsState(
                targetValue = if (isSelected) colors.accent else Color.Transparent,
                animationSpec = if (animationsEnabled) tween(180) else snap(),
                label = "segmentBackground",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.onAccent else colors.cardContent,
                animationSpec = if (animationsEnabled) tween(180) else snap(),
                label = "segmentText",
            )
            val optionShape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .then(
                        if (fillWidth) {
                            Modifier.weight(1f)
                        } else {
                            Modifier.widthIn(min = 52.dp)
                        },
                    )
                    .height(36.dp)
                    .clip(optionShape)
                    .background(background, optionShape)
                    .selectable(
                        selected = isSelected,
                        onClick = { onSelect(value) },
                        role = Role.RadioButton,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    )
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 19.sp,
                        lineHeight = 22.sp,
                        letterSpacing = TextSpacing,
                    ),
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun LuxSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val trackShape = RoundedCornerShape(15.dp)
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accent else LuxSwitchOff,
        animationSpec = if (animationsEnabled) tween(160) else snap(),
        label = "switchTrack",
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 25.dp else 3.dp,
        animationSpec = if (animationsEnabled) tween(160) else snap(),
        label = "switchKnob",
    )
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(trackShape)
            .background(trackColor, trackShape)
            .toggleable(
                value = checked,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = onCheckedChange,
            ),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = knobOffset)
                .size(24.dp)
                .background(LuxPaper, CircleShape),
        )
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val decreaseDescription = stringResource(R.string.settings_stepper_decrease_cd)
    val increaseDescription = stringResource(R.string.settings_stepper_increase_cd)
    RowFrame {
        SettingLabel(
            text = label,
            modifier = Modifier
                .weight(1f)
                .padding(end = LabelControlGap),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StepperButton(
                isPlus = false,
                enabled = canDecrease,
                description = decreaseDescription,
                onClick = onDecrease,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = LabelSize,
                    lineHeight = 26.sp,
                    letterSpacing = TextSpacing,
                ),
                color = LuxTheme.colors.cardContent,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.width(48.dp),
            )
            StepperButton(
                isPlus = true,
                enabled = canIncrease,
                description = increaseDescription,
                onClick = onIncrease,
            )
        }
    }
}

@Composable
private fun StepperButton(
    isPlus: Boolean,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    Canvas(
        modifier = Modifier
            .size(36.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clip(CircleShape)
            .background(LuxNight, CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
    ) {
        val stroke = 2.5.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        val arm = 6.dp.toPx()
        val color = colors.cardContent
        drawLine(
            color = color,
            start = Offset(center.x - arm, center.y),
            end = Offset(center.x + arm, center.y),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        if (isPlus) {
            drawLine(
                color = color,
                start = Offset(center.x, center.y - arm),
                end = Offset(center.x, center.y + arm),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun ManageDataCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    animationsEnabled: Boolean,
    recipeCount: Int,
    doughCount: Int,
    savedCount: Int,
    onClearRecipe: () -> Unit,
    onClearDough: () -> Unit,
    onClearBookmarks: () -> Unit,
    onResetAll: () -> Unit,
) {
    val colors = LuxTheme.colors
    val arrowDescription = stringResource(R.string.settings_manage_data_cd)
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (animationsEnabled) tween(220) else snap(),
        label = "manageDataArrow",
    )
    SettingsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = RowMinHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onToggle,
                )
                .padding(horizontal = CardSidePad, vertical = RowVertPad)
                .semantics {
                    contentDescription = arrowDescription
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_manage_data),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    letterSpacing = TextSpacing,
                ),
                color = colors.cardContent,
                modifier = Modifier.weight(1f),
            )
            Canvas(
                modifier = Modifier
                    .size(width = 20.dp, height = 12.dp)
                    .graphicsLayer { rotationZ = rotation },
            ) {
                val stroke = 2.dp.toPx()
                val path = Path().apply {
                    moveTo(stroke / 2f, stroke / 2f)
                    lineTo(size.width / 2f, size.height - stroke / 2f)
                    lineTo(size.width - stroke / 2f, stroke / 2f)
                }
                drawPath(
                    path = path,
                    color = colors.cardMuted,
                    style = Stroke(
                        width = stroke,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = if (animationsEnabled) {
                expandVertically(animationSpec = tween(220)) +
                    fadeIn(animationSpec = tween(180))
            } else {
                EnterTransition.None
            },
            exit = if (animationsEnabled) {
                shrinkVertically(animationSpec = tween(180)) +
                    fadeOut(animationSpec = tween(140))
            } else {
                ExitTransition.None
            },
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                CardDivider()
                ArrowRow(
                    label = stringResource(R.string.settings_clear_recipe_history),
                    subtitle = pluralStringResource(
                        R.plurals.settings_entries,
                        recipeCount,
                        recipeCount,
                    ),
                    onClick = onClearRecipe,
                    showArrow = false,
                )
                CardDivider()
                ArrowRow(
                    label = stringResource(R.string.settings_clear_dough_history),
                    subtitle = pluralStringResource(
                        R.plurals.settings_entries,
                        doughCount,
                        doughCount,
                    ),
                    onClick = onClearDough,
                    showArrow = false,
                )
                CardDivider()
                ArrowRow(
                    label = stringResource(R.string.settings_clear_bookmarks),
                    subtitle = stringResource(R.string.settings_clear_bookmarks_sub, savedCount),
                    onClick = onClearBookmarks,
                    showArrow = false,
                )
                CardDivider()
                ArrowRow(
                    label = stringResource(R.string.settings_reset_all),
                    subtitle = stringResource(R.string.settings_reset_all_sub),
                    onClick = onResetAll,
                    labelColor = colors.errorText,
                    showArrow = false,
                )
            }
        }
    }
}

@Composable
private fun SettingsConfirmDialog(
    dialog: SettingsDialog,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = LuxTheme.colors
    val isPrivacy = dialog == SettingsDialog.PRIVACY
    val title = stringResource(
        when (dialog) {
            SettingsDialog.CLEAR_RECIPE_HISTORY -> R.string.settings_clear_recipe_title
            SettingsDialog.CLEAR_DOUGH_HISTORY -> R.string.settings_clear_dough_title
            SettingsDialog.CLEAR_BOOKMARKS -> R.string.settings_clear_bookmarks_title
            SettingsDialog.RESET_DOUGH -> R.string.settings_reset_dough_title
            SettingsDialog.RESET_ALL -> R.string.settings_reset_all_title
            else -> R.string.settings_privacy_title
        },
    )
    val body = stringResource(
        when (dialog) {
            SettingsDialog.CLEAR_RECIPE_HISTORY -> R.string.settings_clear_recipe_body
            SettingsDialog.CLEAR_DOUGH_HISTORY -> R.string.settings_clear_dough_body
            SettingsDialog.CLEAR_BOOKMARKS -> R.string.settings_clear_bookmarks_body
            SettingsDialog.RESET_DOUGH -> R.string.settings_reset_dough_body
            SettingsDialog.RESET_ALL -> R.string.settings_reset_all_body
            else -> R.string.settings_privacy_body
        },
    )
    val confirmText = stringResource(
        when (dialog) {
            SettingsDialog.CLEAR_RECIPE_HISTORY,
            SettingsDialog.CLEAR_DOUGH_HISTORY,
            SettingsDialog.CLEAR_BOOKMARKS,
            -> R.string.settings_clear_confirm

            SettingsDialog.RESET_DOUGH,
            SettingsDialog.RESET_ALL,
            -> R.string.settings_reset_confirm

            else -> R.string.settings_close
        },
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        titleContentColor = colors.cardContent,
        textContentColor = colors.cardContent,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    letterSpacing = TextSpacing,
                ),
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium.copy(
                    letterSpacing = TextSpacing,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = if (isPrivacy) onDismiss else onConfirm) {
                Text(
                    text = confirmText,
                    color = if (isPrivacy) colors.cardContent else colors.errorText,
                )
            }
        },
        dismissButton = if (isPrivacy) {
            null
        } else {
            {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.settings_cancel),
                        color = colors.cardContent,
                    )
                }
            }
        },
    )
}

private fun openAppNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
        .onFailure {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private fun openChannelSettings(context: Context, channelId: String) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
