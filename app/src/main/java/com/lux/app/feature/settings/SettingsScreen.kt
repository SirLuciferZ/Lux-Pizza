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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.BuildConfig
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.dough.DoughLimits
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.dough.DoughUnits
import com.lux.app.domain.model.AlcoholAgeAnswer
import com.lux.app.domain.model.AppLanguage
import com.lux.app.domain.model.PizzaSizeUnit
import com.lux.app.domain.model.TemperatureUnit
import com.lux.app.domain.model.ThemeMode
import com.lux.app.domain.model.UnitSystem
import com.lux.app.feature.agecheck.AgeCheckScreen
import com.lux.app.feature.doughmaker.DoughFormat
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.redesign.RedesignArrowRow
import com.lux.app.feature.redesign.RedesignBackButton
import com.lux.app.feature.redesign.RedesignCard
import com.lux.app.feature.redesign.RedesignConfirmCard
import com.lux.app.feature.redesign.RedesignDivider
import com.lux.app.feature.redesign.RedesignFooter
import com.lux.app.feature.redesign.RedesignGlassButton
import com.lux.app.feature.redesign.RedesignInfoCard
import com.lux.app.feature.redesign.RedesignPill
import com.lux.app.feature.redesign.RedesignPinnedScaffold
import com.lux.app.feature.redesign.RedesignRedHeader
import com.lux.app.feature.redesign.RedesignSectionTitle
import com.lux.app.feature.redesign.RedesignSegmented
import com.lux.app.feature.redesign.RedesignSettingRow
import com.lux.app.feature.redesign.RedesignStepper
import com.lux.app.feature.redesign.RedesignSwitch
import com.lux.app.feature.redesign.headerScrollOffsetPx
import com.lux.app.feature.redesign.headerTopPadding
import com.lux.app.feature.redesign.redHeaderHeight
import com.lux.app.timer.DoughTimerNotifier
import kotlin.math.roundToInt
import com.lux.app.core.locale.luxDigits
import com.lux.app.core.locale.localizeNumber
import com.lux.app.core.locale.mirrorInRtl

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
        onLanguageChange = viewModel::setLanguage,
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
    onLanguageChange: (AppLanguage) -> Unit,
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
    val colors = RedesignTheme.colors
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
    val listState = rememberLazyListState()
    val topPadding = headerTopPadding()
    val density = LocalDensity.current
    val headerHeightPx = with(density) { redHeaderHeight(1).toPx() }
    val scrollOffset = remember(listState, headerHeightPx) {
        {
            headerScrollOffsetPx(
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
                headerHeightPx = headerHeightPx,
            )
        }
    }

    var manageDataExpanded by rememberSaveable { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf(SettingsDialog.NONE) }
    var ageCheckOpen by rememberSaveable { mutableStateOf(false) }

    val settings = state.settings
    val config = state.doughConfig
    val recipe = state.recipe
    val decreaseCd = stringResource(R.string.settings_stepper_decrease_cd)
    val increaseCd = stringResource(R.string.settings_stepper_increase_cd)

    RedesignPinnedScaffold(
        scrollOffsetPx = scrollOffset,
        buttonTop = topPadding,
        modifier = modifier
            .background(colors.background)
            .nestedScroll(chrome.nestedScrollConnection),
        pinned = {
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
        },
    ) { progress ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomClearance),
        ) {
            item(key = "header") {
                RedesignRedHeader(
                    title = stringResource(R.string.redesign_settings_title),
                    subtitle = stringResource(R.string.redesign_settings_subtitle),
                    progress = progress,
                    left = { RedesignBackButton(onClick = onBack) },
                )
            }

            item(key = "appearance") {
                SettingsSection(stringResource(R.string.redesign_settings_appearance)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.redesign_settings_theme),
                            style = RedesignType.settingLabel,
                            color = colors.title,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        RedesignSegmented(
                            options = listOf(
                                ThemeMode.SYSTEM to stringResource(R.string.redesign_settings_system),
                                ThemeMode.LIGHT to stringResource(R.string.redesign_settings_light),
                                ThemeMode.DARK to stringResource(R.string.redesign_settings_dark),
                            ),
                            selected = settings.themeMode,
                            onSelect = onThemeModeChange,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    RedesignDivider()
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_reduce_motion),
                        trailing = {
                            RedesignSwitch(
                                checked = settings.reduceMotion,
                                onCheckedChange = onReduceMotionChange,
                            )
                        },
                    )
                    RedesignDivider()
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_keep_screen_on),
                        subtitle = stringResource(R.string.redesign_settings_keep_screen_on_sub),
                        trailing = {
                            RedesignSwitch(
                                checked = settings.keepScreenOn,
                                onCheckedChange = onKeepScreenOnChange,
                            )
                        },
                    )
                }
            }

            item(key = "language") {
                SettingsSection(stringResource(R.string.redesign_settings_language)) {
                    LanguageCard(
                        selected = settings.language,
                        onSelect = onLanguageChange,
                    )
                }
            }

            item(key = "units") {
                SettingsSection(stringResource(R.string.redesign_settings_units)) {
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_measurements),
                        trailing = {
                            RedesignSegmented(
                                options = listOf(
                                    UnitSystem.METRIC to stringResource(R.string.redesign_settings_metric),
                                    UnitSystem.IMPERIAL to stringResource(R.string.redesign_settings_imperial),
                                ),
                                selected = settings.unitSystem,
                                onSelect = onUnitSystemChange,
                                fillWidth = false,
                            )
                        },
                    )
                    RedesignDivider()
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_pizza_size),
                        trailing = {
                            RedesignSegmented(
                                options = listOf(
                                    PizzaSizeUnit.INCH to stringResource(R.string.redesign_settings_inch),
                                    PizzaSizeUnit.CENTIMETER to stringResource(R.string.redesign_settings_cm),
                                ),
                                selected = settings.pizzaSizeUnit,
                                onSelect = onPizzaSizeUnitChange,
                                fillWidth = false,
                            )
                        },
                    )
                    RedesignDivider()
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_temperature),
                        trailing = {
                            RedesignSegmented(
                                options = listOf(
                                    TemperatureUnit.CELSIUS to stringResource(R.string.redesign_settings_celsius),
                                    TemperatureUnit.FAHRENHEIT to stringResource(R.string.redesign_settings_fahrenheit),
                                ),
                                selected = settings.temperatureUnit,
                                onSelect = onTemperatureUnitChange,
                                fillWidth = false,
                            )
                        },
                    )
                }
            }

            item(key = "drinks") {
                SettingsSection(stringResource(R.string.redesign_settings_drinks)) {
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_show_alcoholic),
                        subtitle = stringResource(R.string.redesign_settings_show_alcoholic_sub),
                        trailing = {
                            RedesignSwitch(
                                checked = settings.showAlcoholicDrinks,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        ageCheckOpen = true
                                    } else {
                                        onShowAlcoholicDrinksChange(false)
                                    }
                                },
                            )
                        },
                    )
                }
            }

            item(key = "dough_defaults") {
                SettingsSection(stringResource(R.string.redesign_settings_dough)) {
                    val sizeValue = if (settings.pizzaSizeUnit == PizzaSizeUnit.INCH) {
                        stringResource(R.string.redesign_settings_value_in, config.sizeInches)
                    } else {
                        stringResource(
                            R.string.redesign_settings_value_cm,
                            DoughUnits.inchesToCentimeters(config.sizeInches).roundToInt(),
                        )
                    }
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_pizzas),
                        trailing = {
                            RedesignStepper(
                                valueText = config.count.luxDigits(),
                                canDecrease = config.count > DoughLimits.COUNT_MIN,
                                canIncrease = config.count < DoughLimits.COUNT_MAX,
                                onDecrease = { onCountChange(config.count - 1) },
                                onIncrease = { onCountChange(config.count + 1) },
                                decreaseDescription = decreaseCd,
                                increaseDescription = increaseCd,
                            )
                        },
                    )
                    RedesignDivider()
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_pizza_size),
                        trailing = {
                            RedesignStepper(
                                valueText = sizeValue,
                                canDecrease = config.sizeInches > DoughLimits.SIZE_MIN_INCHES,
                                canIncrease = config.sizeInches < DoughLimits.SIZE_MAX_INCHES,
                                onDecrease = { onSizeChange(config.sizeInches - 1) },
                                onIncrease = { onSizeChange(config.sizeInches + 1) },
                                decreaseDescription = decreaseCd,
                                increaseDescription = increaseCd,
                            )
                        },
                    )
                    RedesignDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.redesign_settings_thickness),
                            style = RedesignType.settingLabel,
                            color = colors.title,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        RedesignSegmented(
                            options = listOf(
                                DoughStyle.THIN to stringResource(R.string.redesign_thin),
                                DoughStyle.REGULAR to stringResource(R.string.redesign_regular),
                                DoughStyle.THICK to stringResource(R.string.redesign_thick),
                            ),
                            selected = config.style,
                            onSelect = onStyleChange,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    RedesignDivider()
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_hydration),
                        trailing = {
                            RedesignStepper(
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
                                decreaseDescription = decreaseCd,
                                increaseDescription = increaseCd,
                            )
                        },
                    )
                    RedesignDivider()
                    RedesignArrowRow(
                        label = stringResource(R.string.redesign_settings_reset_dough),
                        onClick = { dialog = SettingsDialog.RESET_DOUGH },
                    )
                }
            }

            item(key = "timers") {
                SettingsSection(stringResource(R.string.redesign_settings_timers)) {
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_notifications),
                        subtitle = stringResource(R.string.redesign_settings_notifications_sub),
                        trailing = {
                            RedesignPill(
                                text = stringResource(
                                    if (state.permissions.notificationsAllowed) {
                                        R.string.redesign_settings_allowed
                                    } else {
                                        R.string.redesign_settings_allow
                                    },
                                ),
                                onClick = onOpenNotifications,
                            )
                        },
                    )
                    RedesignDivider()
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_exact_alarms),
                        subtitle = if (state.permissions.exactAlarmsAllowed) {
                            null
                        } else {
                            stringResource(R.string.redesign_settings_exact_alarms_sub)
                        },
                        trailing = {
                            RedesignPill(
                                text = stringResource(
                                    if (state.permissions.exactAlarmsAllowed) {
                                        R.string.redesign_settings_allowed
                                    } else {
                                        R.string.redesign_settings_allow
                                    },
                                ),
                                onClick = onOpenExactAlarms,
                            )
                        },
                    )
                    RedesignDivider()
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_alarm_sound),
                        trailing = {
                            RedesignSwitch(
                                checked = settings.alarmSound,
                                onCheckedChange = onAlarmSoundChange,
                            )
                        },
                    )
                    RedesignDivider()
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_vibration),
                        trailing = {
                            RedesignSwitch(
                                checked = settings.vibration,
                                onCheckedChange = onVibrationChange,
                            )
                        },
                    )
                    RedesignDivider()
                    RedesignArrowRow(
                        label = stringResource(R.string.redesign_settings_running_timer),
                        onClick = { onOpenChannel(DoughTimerNotifier.CHANNEL_RUNNING) },
                    )
                    RedesignDivider()
                    RedesignArrowRow(
                        label = stringResource(R.string.redesign_settings_alarm_notification),
                        onClick = { onOpenChannel(DoughTimerNotifier.CHANNEL_ALARM) },
                    )
                    RedesignDivider()
                    RedesignArrowRow(
                        label = stringResource(R.string.redesign_settings_test_alarm),
                        subtitle = stringResource(R.string.redesign_settings_test_alarm_sub),
                        onClick = onToggleTestAlarm,
                    )
                }
            }

            item(key = "manage_data") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = RedesignDimens.pageHorizontal)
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
                SettingsSection(stringResource(R.string.redesign_settings_about)) {
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_lux),
                        trailing = {
                            Text(
                                text = stringResource(
                                    R.string.redesign_settings_version,
                                    localizeNumber(BuildConfig.VERSION_NAME),
                                ),
                                style = RedesignType.subtitle,
                                color = colors.gray,
                                maxLines = 1,
                            )
                        },
                    )
                    RedesignDivider()
                    RedesignSettingRow(
                        label = stringResource(R.string.redesign_settings_privacy),
                        subtitle = stringResource(R.string.redesign_settings_privacy_sub),
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = { dialog = SettingsDialog.PRIVACY },
                        ),
                    )
                }
            }

            item(key = "footer") {
                RedesignFooter(
                    modifier = Modifier.padding(horizontal = RedesignDimens.pageHorizontal),
                )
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
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RedesignDimens.pageHorizontal),
    ) {
        RedesignSectionTitle(text = title)
        RedesignCard { content() }
    }
}

/** Language card: header row with the current choice and a chevron; tapping expands the three options. */
@Composable
private fun LanguageCard(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
) {
    val colors = RedesignTheme.colors
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = { expanded = !expanded },
                )
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.redesign_settings_app_language),
                style = RedesignType.settingLabel,
                color = colors.title,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = languageLabel(selected),
                style = RedesignType.settingLabel,
                color = colors.title,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = colors.gray,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = if (expanded) 180f else 0f },
            )
        }
        if (expanded) {
            RedesignDivider()
            LanguageOptionRow(
                label = stringResource(R.string.redesign_settings_language_match),
                selected = selected == AppLanguage.MATCH_PHONE,
                onClick = { onSelect(AppLanguage.MATCH_PHONE) },
            )
            RedesignDivider()
            LanguageOptionRow(
                label = stringResource(R.string.redesign_settings_language_english),
                selected = selected == AppLanguage.ENGLISH,
                onClick = { onSelect(AppLanguage.ENGLISH) },
            )
            RedesignDivider()
            LanguageOptionRow(
                label = stringResource(R.string.redesign_settings_language_persian),
                selected = selected == AppLanguage.PERSIAN,
                onClick = { onSelect(AppLanguage.PERSIAN) },
            )
        }
    }
}

@Composable
private fun LanguageOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = RedesignTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = RedesignType.settingLabel,
            color = colors.title,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.title,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun languageLabel(language: AppLanguage): String = when (language) {
    AppLanguage.MATCH_PHONE -> stringResource(R.string.redesign_settings_language_match)
    AppLanguage.ENGLISH -> stringResource(R.string.redesign_settings_language_english)
    AppLanguage.PERSIAN -> stringResource(R.string.redesign_settings_language_persian)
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
    val colors = RedesignTheme.colors
    val arrowDescription = stringResource(R.string.settings_manage_data_cd)
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (animationsEnabled) tween(220) else snap(),
        label = "manageDataArrow",
    )
    RedesignCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onToggle,
                )
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            ) {
                Text(
                    text = stringResource(R.string.redesign_settings_manage_data),
                    style = RedesignType.settingLabel,
                    color = colors.title,
                )
                Text(
                    text = stringResource(R.string.redesign_settings_manage_data_sub),
                    style = RedesignType.settingSub,
                    color = colors.gray,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = arrowDescription,
                tint = colors.gray,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { rotationZ = rotation },
            )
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
                RedesignDivider()
                RedesignArrowRow(
                    label = stringResource(R.string.redesign_settings_clear_recipe),
                    subtitle = pluralStringResource(
                        R.plurals.redesign_entries,
                        recipeCount,
                        recipeCount,
                    ),
                    onClick = onClearRecipe,
                    showArrow = false,
                )
                RedesignDivider()
                RedesignArrowRow(
                    label = stringResource(R.string.redesign_settings_clear_dough),
                    subtitle = pluralStringResource(
                        R.plurals.redesign_entries,
                        doughCount,
                        doughCount,
                    ),
                    onClick = onClearDough,
                    showArrow = false,
                )
                RedesignDivider()
                RedesignArrowRow(
                    label = stringResource(R.string.redesign_settings_clear_bookmarks),
                    subtitle = stringResource(R.string.redesign_saved_count, savedCount),
                    onClick = onClearBookmarks,
                    showArrow = false,
                )
                RedesignDivider()
                RedesignArrowRow(
                    label = stringResource(R.string.redesign_settings_reset_all),
                    subtitle = stringResource(R.string.redesign_settings_reset_all_sub),
                    onClick = onResetAll,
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
    if (dialog == SettingsDialog.PRIVACY) {
        RedesignInfoCard(
            title = stringResource(R.string.redesign_settings_privacy),
            body = stringResource(R.string.settings_privacy_body),
            buttonText = stringResource(R.string.redesign_close),
            onDismiss = onDismiss,
        )
        return
    }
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
            -> R.string.redesign_clear

            else -> R.string.redesign_reset
        },
    )
    RedesignConfirmCard(
        title = title,
        body = body,
        confirmLabel = confirmText,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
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

/** Old-style header kept for the Learn screens (not part of the redesign). */
@Composable
internal fun SettingsHeader(onBack: () -> Unit, title: String = stringResource(R.string.settings_title)) {
    val colors = com.lux.app.core.designsystem.theme.LuxTheme.colors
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
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(start = 16.dp, top = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.foundation.Canvas(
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
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width - half - 2.dp.toPx(), half + inset)
                    lineTo(half + inset, size.height / 2f)
                    lineTo(size.width - half - 2.dp.toPx(), size.height - half - inset)
                }
                drawPath(
                    path = path,
                    color = colors.topBarContent,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = strokeWidth,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round,
                    ),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = androidx.compose.material3.MaterialTheme.typography.displayLarge.copy(
                    fontSize = 40.sp,
                    lineHeight = 44.sp,
                    letterSpacing = 0.3.sp,
                ),
                color = colors.topBarContent,
                maxLines = 1,
            )
        }
    }
}
