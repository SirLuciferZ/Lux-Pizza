package com.lux.app.feature.recipe

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.HeaderStatusBarIcons
import com.lux.app.core.designsystem.component.KeepScreenOnEffect
import com.lux.app.core.designsystem.component.entranceTransform
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.component.rememberEntranceProgress
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.dough.DoughLimits
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.dough.DoughTimer
import com.lux.app.domain.dough.TimerPhase
import com.lux.app.domain.ingredient.MadeIngredientCatalog
import com.lux.app.domain.model.AlcoholAgeAnswer
import com.lux.app.domain.model.DoughThickness
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.UnitSystem
import com.lux.app.domain.model.isAlcoholic
import com.lux.app.domain.recipe.DoughBreakdown
import com.lux.app.domain.recipe.PizzaGroup
import com.lux.app.domain.recipe.PizzaGroupRows
import com.lux.app.domain.recipe.RecipePageCalculator
import com.lux.app.feature.agecheck.AgeCheckScreen
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.components.AppTopBar
import com.lux.app.feature.components.EmptyState
import com.lux.app.feature.components.LoadingState
import com.lux.app.feature.components.RecipeSection
import com.lux.app.feature.components.RecipeSectionUi
import com.lux.app.feature.doughmaker.DoughBookmarkEvent
import com.lux.app.feature.doughmaker.DoughFormat
import com.lux.app.feature.doughmaker.DoughSlider
import com.lux.app.feature.doughmaker.DoughSnackbarHost
import com.lux.app.feature.doughmaker.DoughStylePills
import com.lux.app.feature.doughmaker.DoughSystemPermissions
import com.lux.app.feature.doughmaker.RollingText
import com.lux.app.feature.doughmaker.StepTimerSheet
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.timer.TimerKeys
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@Composable
fun RecipeDetailRoute(
    onBack: () -> Unit,
    onOpenRecipe: (String) -> Unit,
    onOpenIngredient: (String) -> Unit,
    onOpenRecipes: () -> Unit,
    onOpenRelated: () -> Unit,
    onEditRecipe: (String) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    viewModel: RecipeDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val picker = LocalCategoryPicker.current
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.dough_saved_message)
    val removedMessage = stringResource(R.string.dough_removed_message)
    val undoLabel = stringResource(R.string.dough_undo)

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            val result = snackbarHostState.showSnackbar(
                message = if (event is DoughBookmarkEvent.Saved) savedMessage else removedMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoBookmark(event.change)
            }
        }
    }

    RecipeDetailScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onOpenRecipe = onOpenRecipe,
        onOpenIngredient = onOpenIngredient,
        onOpenRecipes = onOpenRecipes,
        onOpenRelated = onOpenRelated,
        onEditRecipe = onEditRecipe,
        onToggleSave = viewModel::toggleSaved,
        onSaveLongPress = {
            picker(PickerRequest(SavedItemRef.recipe(viewModel.recipeId)))
        },
        onSaveNote = viewModel::saveNote,
        onRemoveNote = viewModel::removeNote,
        onConfirmAge = viewModel::confirmAlcoholAge,
        onRejectAge = viewModel::rejectAlcoholAge,
        onOpenStep = viewModel::openStep,
        onCloseStep = viewModel::closeStepSheet,
        onRefreshPermissions = viewModel::refreshSystemPermissions,
        onStartTimer = viewModel::startTimer,
        onPauseTimer = viewModel::pauseTimer,
        onResumeTimer = viewModel::resumeTimer,
        onResetTimer = viewModel::resetTimer,
        onStopRinging = viewModel::stopRinging,
        chrome = chrome,
        modifier = modifier,
    )
}

/** Timer state and actions shared by the recipe page and its step popup. */
data class RecipeTimerUi(
    val timers: List<DoughTimer> = emptyList(),
    val openStepKey: Int? = null,
    val permissions: DoughSystemPermissions = DoughSystemPermissions(),
    val hasOfferedPermissions: Boolean = false,
    val nowMillis: Long = 0L,
    val onPermissionsOffered: () -> Unit = {},
    val onRefreshPermissions: () -> Unit = {},
    val onOpenStep: (Int) -> Unit = {},
    val onCloseStep: () -> Unit = {},
    val onStart: (Int, Long) -> Unit = { _, _ -> },
    val onPause: (Int) -> Unit = {},
    val onResume: (Int) -> Unit = {},
    val onReset: (Int) -> Unit = {},
    val onStopRinging: (Int) -> Unit = {},
)

/**
 * Recipe page. Full-width photo header with liquid glass back and save buttons, then the
 * description, the three stat columns, pizza count / size sliders, thickness pills, the
 * DOUGH / PIZZA switch, live ingredients and instructions, baking and tips cards, and related
 * recipe cards. The bottom bar hides while the page scrolls down and returns on scroll up.
 */
@Composable
fun RecipeDetailScreen(
    state: RecipeDetailUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onOpenRecipe: (String) -> Unit,
    onOpenIngredient: (String) -> Unit,
    onOpenRecipes: () -> Unit,
    onOpenRelated: () -> Unit,
    onEditRecipe: (String) -> Unit,
    onToggleSave: () -> Unit,
    onSaveLongPress: () -> Unit,
    onSaveNote: (String) -> Unit,
    onRemoveNote: () -> Unit,
    onConfirmAge: () -> Unit,
    onRejectAge: () -> Unit,
    onOpenStep: (Int) -> Unit,
    onCloseStep: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onStartTimer: (Int, Long) -> Unit,
    onPauseTimer: (Int) -> Unit,
    onResumeTimer: (Int) -> Unit,
    onResetTimer: (Int) -> Unit,
    onStopRinging: (Int) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    var hasOfferedPermissions by rememberSaveable { mutableStateOf(false) }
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
    val timerUi = RecipeTimerUi(
        timers = state.timers,
        openStepKey = state.openStepKey,
        permissions = state.permissions,
        hasOfferedPermissions = hasOfferedPermissions,
        nowMillis = nowMillis,
        onPermissionsOffered = { hasOfferedPermissions = true },
        onRefreshPermissions = onRefreshPermissions,
        onOpenStep = onOpenStep,
        onCloseStep = onCloseStep,
        onStart = onStartTimer,
        onPause = onPauseTimer,
        onResume = onResumeTimer,
        onReset = onResetTimer,
        onStopRinging = onStopRinging,
    )
    val appSettings = LocalAppSettings.current
    KeepScreenOnEffect(enabled = appSettings.keepScreenOn)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance +
        16.dp
    val recipe = state.recipe
    val alcoholic = recipe?.isAlcoholic() == true
    if (alcoholic && !state.showAlcoholicDrinks) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    if (alcoholic && state.alcoholAgeAnswer == null) {
        AgeCheckScreen(
            onYes = onConfirmAge,
            onNo = onRejectAge,
            onDismiss = onBack,
        )
        return
    }
    if (alcoholic && state.alcoholAgeAnswer == AlcoholAgeAnswer.NO) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val isDrinkOrBakery = recipe?.kind == RecipeKind.DRINK || recipe?.kind == RecipeKind.BAKERY
    var noteDialogOpen by rememberSaveable(recipe?.id) { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    var headerSize by remember { mutableStateOf(IntSize.Zero) }
    val statusBarPx = with(density) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx()
    }
    val headerHeightPx = with(density) { LuxDimens.recipeHeaderHeight.toPx() }
    val controlsBottomPx = if (isDrinkOrBakery) {
        with(density) { (44.dp + 48.dp).toPx() }
    } else {
        statusBarPx + with(density) {
            (LuxDimens.recipeGlassTop + LuxDimens.recipeGlassHeight).toPx()
        }
    }
    val statusBarFadePx = with(density) { LuxDimens.recipeStatusBarFadeDistance.toPx() }
    val scrollPx by remember(headerHeightPx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                headerHeightPx.toInt()
            } else {
                listState.firstVisibleItemScrollOffset
            }
        }
    }
    // The photo sits behind the glass controls until it scrolls past them.
    val photoBehindControls = scrollPx < headerHeightPx - controlsBottomPx
    // Solid status bar background fades in as the photo bottom leaves the status bar.
    val statusBarScrimAlpha = (
        (scrollPx - (headerHeightPx - statusBarPx - statusBarFadePx)) / statusBarFadePx
        ).coerceIn(0f, 1f)
    val overPhoto = statusBarScrimAlpha < 0.5f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .nestedScroll(chrome.nestedScrollConnection),
    ) {
        if (recipe == null) {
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
                if (state.isLoading) {
                    LoadingState(
                        animationsEnabled = animationsEnabled,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = LuxDimens.placeholderHorizontal),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyState(
                            title = stringResource(R.string.recipe_load_error_title),
                            body = stringResource(R.string.recipe_load_error_body),
                            icon = Icons.Rounded.LocalPizza,
                        )
                    }
                }
            }
        } else {
            HeaderStatusBarIcons(overPhoto = overPhoto)
            val photoModel = (recipe.heroImageRef ?: recipe.imageRef)
                .takeIf { it.isNotBlank() }
            val userRecipe = recipe.userRecipe
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomClearance),
            ) {
                item(key = "header") {
                    val headerTag = if (recipe.isAlcoholic()) {
                        stringResource(R.string.drink_alcohol_tag)
                    } else {
                        null
                    }
                    val placeholderLabel = when (recipe.kind) {
                        RecipeKind.DRINK -> stringResource(R.string.drink_photo_label)
                        RecipeKind.BAKERY -> stringResource(R.string.bakery_photo_label)
                        else -> null
                    }
                    RecipeHeader(
                        title = recipe.name,
                        imageModel = photoModel,
                        photoDescription = stringResource(R.string.cd_recipe_photo, recipe.name),
                        onHeaderSize = { headerSize = it },
                        tagText = headerTag,
                        titleSize = if (isDrinkOrBakery) 44.sp else 34.sp,
                        titleLineHeight = if (isDrinkOrBakery) 46.sp else 36.sp,
                        titleHorizontalInset = if (isDrinkOrBakery) 20.dp else LuxDimens.recipeHeaderTitleInset,
                        titleBottomInset = if (isDrinkOrBakery) 18.dp else LuxDimens.recipeHeaderTitleBottom,
                        placeholderKind = recipe.kind,
                        placeholderLabel = placeholderLabel,
                    )
                }
                item(key = "content") {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val drink = recipe.drink
                        val bakery = recipe.bakery
                        if (recipe.kind == RecipeKind.DRINK && drink != null) {
                            DrinkRecipeContent(
                                recipe = recipe,
                                drink = drink,
                                related = state.related,
                                note = state.note,
                                animationsEnabled = animationsEnabled,
                                onOpenRecipe = onOpenRecipe,
                                onOpenRecipes = onOpenRecipes,
                                onOpenRelated = onOpenRelated,
                                onAddNote = { noteDialogOpen = true },
                                onEditNote = { noteDialogOpen = true },
                                onRemoveNote = onRemoveNote,
                                modifier = Modifier
                                    .widthIn(max = LuxDimens.recipeContentMaxWidth)
                                    .fillMaxWidth(),
                            )
                        } else if (recipe.kind == RecipeKind.BAKERY && bakery != null) {
                            BakeryRecipeContent(
                                recipe = recipe,
                                bakery = bakery,
                                related = state.related,
                                note = state.note,
                                animationsEnabled = animationsEnabled,
                                onOpenRecipe = onOpenRecipe,
                                onOpenRecipes = onOpenRecipes,
                                onOpenRelated = onOpenRelated,
                                onAddNote = { noteDialogOpen = true },
                                onEditNote = { noteDialogOpen = true },
                                onRemoveNote = onRemoveNote,
                                modifier = Modifier
                                    .widthIn(max = LuxDimens.recipeContentMaxWidth)
                                    .fillMaxWidth(),
                            )
                        } else if (userRecipe != null) {
                            UserRecipeDetailContent(
                                recipe = recipe,
                                user = userRecipe,
                                related = state.related,
                                note = state.note,
                                animationsEnabled = animationsEnabled,
                                onOpenRecipe = onOpenRecipe,
                                onOpenRecipes = onOpenRecipes,
                                onOpenRelated = onOpenRelated,
                                onAddNote = { noteDialogOpen = true },
                                onEditNote = { noteDialogOpen = true },
                                onRemoveNote = onRemoveNote,
                                modifier = Modifier
                                    .widthIn(max = LuxDimens.recipeContentMaxWidth)
                                    .fillMaxWidth(),
                            )
                        } else {
                            RecipeDetailContent(
                                recipe = recipe,
                                related = state.related,
                                note = state.note,
                                unitSystem = state.unitSystem,
                                animationsEnabled = animationsEnabled,
                                timerUi = timerUi,
                                onOpenRecipe = onOpenRecipe,
                                onOpenIngredient = onOpenIngredient,
                                onOpenRecipes = onOpenRecipes,
                                onOpenRelated = onOpenRelated,
                                onAddNote = { noteDialogOpen = true },
                                onEditNote = { noteDialogOpen = true },
                                onRemoveNote = onRemoveNote,
                                modifier = Modifier
                                    .widthIn(max = LuxDimens.recipeContentMaxWidth)
                                    .fillMaxWidth(),
                            )
                        }
                    }
                }
            }
            RecipeHeaderControls(
                imageModel = photoModel,
                headerSize = headerSize,
                statusBarScrimAlpha = statusBarScrimAlpha,
                photoBehindControls = photoBehindControls,
                backdropShiftPx = scrollPx,
                collapsed = !photoBehindControls,
                isSaved = state.isSaved,
                animationsEnabled = animationsEnabled,
                onBack = onBack,
                onSaveClick = onToggleSave,
                onSaveLongClick = onSaveLongPress,
                modifier = Modifier.align(Alignment.TopStart),
                onEditClick = if (userRecipe != null && recipe.isUserCreated) {
                    { onEditRecipe(recipe.id) }
                } else {
                    null
                },
                controlsHorizontalInset = if (isDrinkOrBakery) 14.dp else LuxDimens.recipeGlassHorizontal,
                controlsTopInset = if (isDrinkOrBakery) 44.dp else LuxDimens.recipeGlassTop,
                controlsTopIsAbsolute = isDrinkOrBakery,
                pillHeight = if (isDrinkOrBakery) 48.dp else LuxDimens.recipeGlassHeight,
                saveButtonSize = if (isDrinkOrBakery) 48.dp else LuxDimens.doughIconButton,
            )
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

    if (noteDialogOpen && recipe != null) {
        RecipeNoteDialog(
            initial = state.note.orEmpty(),
            onDismiss = { noteDialogOpen = false },
            onSave = onSaveNote,
        )
    }
}

@Composable
private fun EntranceBlock(
    key: String,
    animationsEnabled: Boolean,
    index: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    val progress = rememberEntranceProgress(
        key = key,
        enabled = animationsEnabled,
        index = index,
        stepMillis = 55L,
        durationMillis = 360,
        baseDelayMillis = 80L,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .entranceTransform(progress),
        content = content,
    )
}

@Composable
private fun RecipeDetailContent(
    recipe: Recipe,
    related: List<Recipe>,
    note: String?,
    unitSystem: UnitSystem,
    animationsEnabled: Boolean,
    timerUi: RecipeTimerUi,
    onOpenRecipe: (String) -> Unit,
    onOpenIngredient: (String) -> Unit,
    onOpenRecipes: () -> Unit,
    onOpenRelated: () -> Unit,
    onAddNote: () -> Unit,
    onEditNote: () -> Unit,
    onRemoveNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val appSettings = LocalAppSettings.current
    val temperatureUnits = appSettings.temperatureSystem
    val lengthUnit = appSettings.lengthUnit
    val dough = recipe.dough ?: return
    val pizza = recipe.pizza ?: return
    val formula = dough.formula
    val hasDough = formula.flours.isNotEmpty() || dough.steps.isNotEmpty()
    val hasPizza = pizza.sauce != null ||
        pizza.toppings.isNotEmpty() ||
        pizza.assemblySteps.isNotEmpty()

    var doughMode by rememberSaveable(recipe.id) { mutableStateOf(!hasPizza && hasDough) }
    var count by rememberSaveable(recipe.id) { mutableIntStateOf(3) }
    var sizeInches by rememberSaveable(recipe.id) { mutableIntStateOf(16) }
    var thicknessName by rememberSaveable(recipe.id) {
        mutableStateOf(dough.thickness.name)
    }
    // Checked ingredient boxes last while the page is open and reset when it closes.
    var checkedKeys by rememberSaveable(recipe.id) { mutableStateOf(ArrayList<String>()) }
    val thickness = remember(thicknessName) {
        runCatching { DoughThickness.valueOf(thicknessName) }
            .getOrDefault(DoughThickness.REGULAR)
    }
    val checked = checkedKeys.toSet()

    fun toggleCheck(key: String) {
        val next = ArrayList(checkedKeys)
        if (!next.remove(key)) next.add(key)
        checkedKeys = next
    }

    val bake = pizza.baking
    val bakeMinutes = remember(pizza) { RecipePageCalculator.bakeMinutesOf(pizza) }
    val preheatMinutes = remember(pizza) { RecipePageCalculator.preheatMinutesOf(pizza) }
    val prepMinutes = remember(recipe) { RecipePageCalculator.prepMinutesOf(recipe) }
    val doughBreakdown = remember(formula, thickness, count, sizeInches) {
        RecipePageCalculator.dough(formula, thickness, count, sizeInches)
    }
    val pizzaGroups = remember(pizza, count, sizeInches) {
        RecipePageCalculator.pizza(pizza, count, sizeInches)
    }
    val doughAheadDays = remember(formula) { RecipePageCalculator.coldFermentDays(formula) }
    val sizeText = DoughFormat.formatPizzaSize(context, sizeInches, lengthUnit)
    val pizzasLabel = stringResource(R.string.recipe_pizzas_label, count).uppercase()
    val sizeLabel = stringResource(R.string.recipe_size_label, sizeText).uppercase()
    val pizzasCd = stringResource(R.string.dough_slider_pizzas_cd)
    val pizzasState = pluralStringResource(
        R.plurals.dough_slider_pizzas_state,
        count,
        count,
        count - DoughLimits.COUNT_MIN + 1,
        DoughLimits.COUNT_MAX - DoughLimits.COUNT_MIN + 1,
    )
    val sizeCd = stringResource(R.string.dough_slider_size_cd)
    val sizeState = stringResource(
        R.string.dough_slider_size_state,
        sizeText,
        sizeInches - DoughLimits.SIZE_MIN_INCHES + 1,
        DoughLimits.SIZE_MAX_INCHES - DoughLimits.SIZE_MIN_INCHES + 1,
    )
    val sliderLabelStyle = MaterialTheme.typography.bodyMedium.copy(letterSpacing = 0.5.sp)

    Column(modifier = modifier) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LuxDimens.recipeContentHorizontal),
    ) {
        EntranceBlock(key = "recipe_description", animationsEnabled = animationsEnabled, index = 0) {
            if (!recipe.description.isNullOrBlank()) {
                Text(
                    text = recipe.description.uppercase(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.mutedText,
                    modifier = Modifier.padding(top = LuxDimens.recipeContentTop),
                )
            }
            if (doughAheadDays != null && hasDough) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.recipe_make_dough_ahead,
                        doughAheadDays,
                        doughAheadDays,
                    ).uppercase(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.topBarContent,
                )
            }
        }

        EntranceBlock(key = "recipe_stats", animationsEnabled = animationsEnabled, index = 1) {
            RecipeStatsRow(
                difficulty = recipe.difficulty,
                middleLabel = stringResource(R.string.recipe_prep_label),
                middleMinutes = prepMinutes,
                endLabel = stringResource(R.string.recipe_bake_label),
                endMinutes = bakeMinutes,
                animationsEnabled = animationsEnabled,
                modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
            )
            Spacer(modifier = Modifier.height(LuxDimens.recipeStatsDividerTop))
            RecipeDivider()
        }

        EntranceBlock(key = "recipe_sliders", animationsEnabled = animationsEnabled, index = 2) {
            Column(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .padding(horizontal = LuxDimens.recipeSliderExtraInset),
            ) {
                DoughSlider(
                    value = count,
                    range = DoughLimits.COUNT_MIN..DoughLimits.COUNT_MAX,
                    onValueChange = { count = it },
                    label = pizzasCd,
                    contentDescription = pizzasCd,
                    stateDescription = pizzasState,
                )
                RollingText(
                    text = pizzasLabel,
                    style = sliderLabelStyle,
                    color = colors.topBarContent,
                    enabled = animationsEnabled,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(LuxDimens.doughSliderBlockGap))
                DoughSlider(
                    value = sizeInches,
                    range = DoughLimits.SIZE_MIN_INCHES..DoughLimits.SIZE_MAX_INCHES,
                    onValueChange = { sizeInches = it },
                    label = sizeCd,
                    contentDescription = sizeCd,
                    stateDescription = sizeState,
                )
                RollingText(
                    text = sizeLabel,
                    style = sliderLabelStyle,
                    color = colors.topBarContent,
                    enabled = animationsEnabled,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        EntranceBlock(key = "recipe_pills", animationsEnabled = animationsEnabled, index = 3) {
            DoughStylePills(
                selected = thickness.toStyle(),
                onSelect = { thicknessName = it.toThickness().name },
                modifier = Modifier.padding(top = LuxDimens.recipePillsTop),
            )
        }

        if (hasDough && hasPizza) {
            EntranceBlock(key = "recipe_mode", animationsEnabled = animationsEnabled, index = 4) {
                RecipeModePills(
                    isDoughSelected = doughMode,
                    onSelect = { doughMode = it },
                    animationsEnabled = animationsEnabled,
                    modifier = Modifier.padding(top = 14.dp),
                )
            }
        }

        Crossfade(
            targetState = doughMode && hasDough,
            animationSpec = tween(durationMillis = if (animationsEnabled) 240 else 0),
            label = "recipeModeContent",
        ) { showDough ->
            Column(modifier = Modifier.fillMaxWidth()) {
                IngredientsBlock(
                    isDoughMode = showDough,
                    doughBreakdown = doughBreakdown,
                    pizzaGroups = pizzaGroups,
                    checked = checked,
                    onToggle = ::toggleCheck,
                    unitSystem = unitSystem,
                    animationsEnabled = animationsEnabled,
                    onOpenIngredient = onOpenIngredient,
                )
                InstructionsBlock(
                    isDoughMode = showDough,
                    recipe = recipe,
                    unitSystem = unitSystem,
                    sizeInches = sizeInches,
                    count = count,
                    bakeMinutes = bakeMinutes,
                    preheatMinutes = preheatMinutes,
                    onStepClick = timerUi.onOpenStep,
                )
            }
        }

        EntranceBlock(key = "recipe_baking", animationsEnabled = animationsEnabled, index = 5) {
            RecipeInfoCard(
                title = stringResource(R.string.recipe_baking_title),
                modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
            ) {
                val tempText = RecipeFormat.formatTemp(context, bake.bakeTempC, temperatureUnits)
                val preheatText = stringResource(R.string.recipe_minutes_short, preheatMinutes)
                    .uppercase()
                Text(
                    text = stringResource(R.string.recipe_baking_oven, tempText, preheatText)
                        .uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.cardContent,
                )
                if (!bake.surface.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.recipe_baking_surface, bake.surface)
                            .uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.cardContent,
                    )
                }
            }
        }

        EntranceBlock(key = "recipe_tips", animationsEnabled = animationsEnabled, index = 6) {
            RecipeInfoCard(
                title = stringResource(R.string.recipe_tips_title),
                modifier = Modifier.padding(top = LuxDimens.recipeCardGap),
            ) {
                val tip = recipe.tips ?: bake.notes
                if (!tip.isNullOrBlank()) {
                    Text(
                        text = RecipeFormat.convertTemperatures(context, tip, temperatureUnits)
                            .uppercase(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.cardContent,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                RecipeNoteSection(
                    note = note,
                    onAdd = onAddNote,
                    onEdit = onEditNote,
                    onRemove = onRemoveNote,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

        if (related.isNotEmpty()) {
            EntranceBlock(key = "recipe_related", animationsEnabled = animationsEnabled, index = 7) {
                RecipeSection(
                    section = RecipeSectionUi(
                        id = "related_${recipe.id}",
                        titleKey = "recipe_you_might_also_like",
                        recipes = related,
                    ),
                    animationsEnabled = animationsEnabled,
                    onMoreClick = onOpenRelated,
                    onRecipeClick = onOpenRecipe,
                    horizontalInset = LuxDimens.recipeContentHorizontal,
                    modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    val openKey = timerUi.openStepKey
    if (openKey != null) {
        val isDoughKey = openKey <= -100 && openKey > -200
        val steps = remember(recipe, isDoughKey) {
            (if (isDoughKey) dough.steps else pizza.assemblySteps).sortedBy { it.order }
        }
        val index = TimerKeys.displayStep(openKey) - 1
        val step = steps.getOrNull(index)
        if (step != null) {
            val stepText = RecipeFormat.formatStepText(
                context = context,
                text = step.text,
                units = temperatureUnits,
                sizeInches = sizeInches,
                count = count,
                bakeMinutes = bakeMinutes,
                preheatMinutes = preheatMinutes,
                bakeTempC = bake.bakeTempC,
                lengthUnit = lengthUnit,
            )
            val defaultDuration = step.timerSeconds?.takeIf { it > 0 }?.let { it * 1000L }
            val nextStep = steps.getOrNull(index + 1)
            StepTimerSheet(
                stepNumber = index + 1,
                stepCount = steps.size,
                stepText = stepText,
                timer = timerUi.timers.firstOrNull { it.stepNumber == openKey },
                nowMillis = timerUi.nowMillis,
                animationsEnabled = animationsEnabled,
                permissions = timerUi.permissions,
                hasOfferedPermissions = timerUi.hasOfferedPermissions,
                onPermissionsOffered = timerUi.onPermissionsOffered,
                onRefreshPermissions = timerUi.onRefreshPermissions,
                onStart = { defaultDuration?.let { timerUi.onStart(openKey, it) } },
                onPause = { timerUi.onPause(openKey) },
                onResume = { timerUi.onResume(openKey) },
                onReset = { timerUi.onReset(openKey) },
                onStopRinging = { timerUi.onStopRinging(openKey) },
                onAdjustDuration = {},
                onDismiss = timerUi.onCloseStep,
                defaultDurationMillis = defaultDuration,
                range = null,
                hasNext = nextStep != null,
                onNext = {
                    if (nextStep != null) {
                        val nextKey = if (isDoughKey) {
                            TimerKeys.recipeDoughStep(index + 2)
                        } else {
                            TimerKeys.recipePizzaStep(index + 2)
                        }
                        timerUi.onOpenStep(nextKey)
                    }
                },
            )
        }
    }
}

@Composable
private fun IngredientsBlock(
    isDoughMode: Boolean,
    doughBreakdown: DoughBreakdown,
    pizzaGroups: List<PizzaGroupRows>,
    checked: Set<String>,
    onToggle: (String) -> Unit,
    unitSystem: UnitSystem,
    animationsEnabled: Boolean,
    onOpenIngredient: (String) -> Unit,
) {
    val context = LocalContext.current
    val hasRows = if (isDoughMode) {
        doughBreakdown.rows.isNotEmpty()
    } else {
        pizzaGroups.any { it.rows.isNotEmpty() }
    }
    if (!hasRows) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = LuxDimens.recipeBlockGap),
    ) {
        RecipeSectionHeading(stringResource(R.string.recipe_ingredients_heading))
        Spacer(modifier = Modifier.height(6.dp))
        if (isDoughMode) {
            doughBreakdown.rows.forEach { row ->
                val name = row.name ?: row.nameRes?.let { stringResource(it) }.orEmpty()
                val key = "dough:${name.uppercase()}"
                RecipeIngredientRow(
                    name = name,
                    amountText = RecipeFormat.gramsText(context, row.grams, unitSystem),
                    checked = key in checked,
                    onCheckedChange = { onToggle(key) },
                    animationsEnabled = animationsEnabled,
                )
                RecipeDivider(alpha = LuxDimens.recipeRowDividerAlpha)
            }
            val ballKey = "dough:ball_weight"
            RecipeIngredientRow(
                name = stringResource(R.string.recipe_ball_weight),
                amountText = RecipeFormat.gramsText(
                    context,
                    doughBreakdown.ballWeightGrams,
                    unitSystem,
                ),
                checked = ballKey in checked,
                onCheckedChange = { onToggle(ballKey) },
                animationsEnabled = animationsEnabled,
            )
            RecipeDivider(alpha = LuxDimens.recipeRowDividerAlpha)
        } else {
            pizzaGroups.forEachIndexed { groupIndex, group ->
                if (groupIndex > 0) Spacer(modifier = Modifier.height(LuxDimens.recipeSubHeadingTop))
                RecipeSubHeading(
                    text = when (group.group) {
                        PizzaGroup.SAUCE -> stringResource(R.string.recipe_sauce_heading)
                        PizzaGroup.CHEESE -> stringResource(R.string.recipe_cheese_heading)
                        PizzaGroup.TOPPINGS -> stringResource(R.string.recipe_toppings_heading)
                    },
                )
                Spacer(modifier = Modifier.height(2.dp))
                group.rows.forEach { row ->
                    val key = "pizza:${group.group.name}:${row.name}"
                    val madeId = row.madeIngredientId
                    val madeName = madeId?.let { id ->
                        MadeIngredientCatalog.find(id)?.let { stringResource(it.nameRes) }
                    }
                    RecipeIngredientRow(
                        name = row.name,
                        amountText = RecipeFormat.amountText(context, row.quantity, row.unit, unitSystem),
                        checked = key in checked,
                        onCheckedChange = { onToggle(key) },
                        chevron = madeId?.let { id -> { onOpenIngredient(id) } },
                        chevronDescription = madeName?.let {
                            stringResource(
                                R.string.recipe_open_made_cd,
                                it.uppercase(),
                            )
                        },
                        animationsEnabled = animationsEnabled,
                    )
                    RecipeDivider(alpha = LuxDimens.recipeRowDividerAlpha)
                }
            }
        }
    }
}

@Composable
private fun InstructionsBlock(
    isDoughMode: Boolean,
    recipe: Recipe,
    unitSystem: UnitSystem,
    sizeInches: Int,
    count: Int,
    bakeMinutes: Int,
    preheatMinutes: Int,
    onStepClick: (Int) -> Unit,
) {
    val context = LocalContext.current
    val appSettings = LocalAppSettings.current
    val dough = recipe.dough ?: return
    val pizza = recipe.pizza ?: return
    val steps = if (isDoughMode) dough.steps else pizza.assemblySteps
    val sorted = remember(steps) { steps.sortedBy { it.order } }
    if (sorted.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = LuxDimens.recipeBlockGap),
    ) {
        RecipeSectionHeading(stringResource(R.string.recipe_instructions_heading))
        Spacer(modifier = Modifier.height(8.dp))
        sorted.forEachIndexed { index, step ->
            if (index > 0) Spacer(modifier = Modifier.height(LuxDimens.recipeStepGap))
            RecipeStepRow(
                number = index + 1,
                text = RecipeFormat.formatStepText(
                    context = context,
                    text = step.text,
                    units = appSettings.temperatureSystem,
                    sizeInches = sizeInches,
                    count = count,
                    bakeMinutes = bakeMinutes,
                    preheatMinutes = preheatMinutes,
                    bakeTempC = pizza.baking.bakeTempC,
                    lengthUnit = appSettings.lengthUnit,
                ),
                onClick = {
                    val key = if (isDoughMode) {
                        TimerKeys.recipeDoughStep(index + 1)
                    } else {
                        TimerKeys.recipePizzaStep(index + 1)
                    }
                    onStepClick(key)
                },
            )
        }
    }
}

private fun DoughThickness.toStyle(): DoughStyle = when (this) {
    DoughThickness.THIN -> DoughStyle.THIN
    DoughThickness.REGULAR -> DoughStyle.REGULAR
    DoughThickness.THICK -> DoughStyle.THICK
}

private fun DoughStyle.toThickness(): DoughThickness = when (this) {
    DoughStyle.THIN -> DoughThickness.THIN
    DoughStyle.REGULAR -> DoughThickness.REGULAR
    DoughStyle.THICK -> DoughThickness.THICK
}
