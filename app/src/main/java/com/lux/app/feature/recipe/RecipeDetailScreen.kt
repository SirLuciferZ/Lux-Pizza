package com.lux.app.feature.recipe

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.KeepScreenOnEffect
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.dough.DoughLimits
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.dough.DoughTimer
import com.lux.app.domain.dough.DoughUnits
import com.lux.app.domain.dough.LengthUnit
import com.lux.app.domain.dough.TimerPhase
import com.lux.app.domain.ingredient.MadeIngredientCatalog
import com.lux.app.domain.model.AlcoholAgeAnswer
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.DoughThickness
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.UnitSystem
import com.lux.app.domain.model.isAlcoholic
import com.lux.app.domain.recipe.PizzaGroup
import com.lux.app.domain.recipe.RecipePageCalculator
import com.lux.app.feature.agecheck.AgeCheckScreen
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.doughmaker.DoughBookmarkEvent
import com.lux.app.feature.doughmaker.DoughFormat
import com.lux.app.feature.doughmaker.DoughSnackbarHost
import com.lux.app.feature.doughmaker.DoughSystemPermissions
import com.lux.app.feature.doughmaker.RollingText
import com.lux.app.feature.doughmaker.StepTimerSheet
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.redesign.RedesignLoadErrorState
import com.lux.app.feature.redesign.RedesignLoadingState
import com.lux.app.feature.redesign.RedesignSegmented
import com.lux.app.feature.redesign.RedesignStepper
import com.lux.app.feature.redesign.difficultyLabel
import com.lux.app.feature.redesign.recipeTitle
import com.lux.app.timer.TimerKeys
import kotlin.math.roundToInt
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
            picker(PickerRequest(SavedItemRef.recipe(viewModel.recipeId), title = state.recipe?.let { recipeTitle(it.name, uppercase = false) }))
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
 * Recipe page: 420 photo hero with the name and description, pinned glass back / edit / save,
 * three stat tiles, the controls card, ingredients, step cards that open the step timer
 * popup, baking, tips and the related row. Works for pizza, dough, drink, bakery and user
 * recipes.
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
    val colors = RedesignTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val appSettings = LocalAppSettings.current
    KeepScreenOnEffect(enabled = appSettings.keepScreenOn)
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
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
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
    var noteDialogOpen by rememberSaveable(recipe?.id) { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val heroHeightPx = with(density) { 420.dp.toPx() }
    val scrimDistancePx = with(density) { 340.dp.toPx() }
    val scrollPx by remember(heroHeightPx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                heroHeightPx
            } else {
                listState.firstVisibleItemScrollOffset.toFloat()
            }
        }
    }
    val scrimAlpha by remember(scrollPx, scrimDistancePx) {
        derivedStateOf { (scrollPx / scrimDistancePx).coerceIn(0f, 1f) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .nestedScroll(chrome.nestedScrollConnection),
    ) {
        if (recipe == null) {
            if (state.isLoading) {
                RedesignLoadingState()
            } else {
                RedesignLoadErrorState()
            }
            RedesignRecipeControls(
                isSaved = false,
                scrimAlpha = 1f,
                onBack = onBack,
                onSaveClick = {},
                onSaveLongClick = {},
                modifier = Modifier.align(Alignment.TopStart),
            )
        } else {
            val photoModel = (recipe.heroImageRef ?: recipe.imageRef)
                .takeIf { it.isNotBlank() }
            val userRecipe = recipe.userRecipe
            val placeholderLabel = when (recipe.kind) {
                RecipeKind.DRINK -> stringResource(R.string.drink_photo_label)
                RecipeKind.BAKERY -> stringResource(R.string.bakery_photo_label)
                RecipeKind.DESSERT -> stringResource(R.string.dessert_photo_label)
                RecipeKind.STARTER -> stringResource(R.string.starter_photo_label)
                RecipeKind.SIDE_DISH -> stringResource(R.string.side_dish_photo_label)
                else -> null
            }
            val aheadDays = recipe.dough?.formula?.let { RecipePageCalculator.coldFermentDays(it) }
            val aheadText = if (aheadDays != null) {
                pluralStringResource(R.plurals.recipe_make_dough_ahead, aheadDays, aheadDays)
            } else {
                null
            }
            val heroDescription = listOfNotNull(
                recipe.description?.takeIf { it.isNotBlank() },
                aheadText,
            ).joinToString(" ").takeIf { it.isNotEmpty() }
            val tagText = if (recipe.isAlcoholic()) {
                stringResource(R.string.drink_alcohol_tag)
            } else {
                null
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomClearance),
            ) {
                item(key = "hero") {
                    RedesignRecipeHero(
                        title = recipeTitle(recipe.name, uppercase = false),
                        description = heroDescription,
                        imageModel = photoModel,
                        photoDescription = stringResource(R.string.cd_recipe_photo, recipe.name),
                        tagText = tagText,
                        placeholderKind = recipe.kind,
                        placeholderLabel = placeholderLabel,
                    )
                }
                item(key = "content") {
                    val drink = recipe.drink
                    val bakery = recipe.bakery
                    val dish = recipe.dish
                    if (recipe.kind == RecipeKind.DRINK && drink != null) {
                        DrinkRecipeContent(
                            recipe = recipe,
                            drink = drink,
                            related = state.related,
                            note = state.note,
                            animationsEnabled = animationsEnabled,
                            timerUi = timerUi,
                            onOpenRecipe = onOpenRecipe,
                            onOpenRecipes = onOpenRecipes,
                            onOpenRelated = onOpenRelated,
                            onAddNote = { noteDialogOpen = true },
                            onEditNote = { noteDialogOpen = true },
                            onRemoveNote = onRemoveNote,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (recipe.kind == RecipeKind.BAKERY && bakery != null) {
                        BakeryRecipeContent(
                            recipe = recipe,
                            bakery = bakery,
                            related = state.related,
                            note = state.note,
                            animationsEnabled = animationsEnabled,
                            timerUi = timerUi,
                            onOpenRecipe = onOpenRecipe,
                            onOpenRecipes = onOpenRecipes,
                            onOpenRelated = onOpenRelated,
                            onAddNote = { noteDialogOpen = true },
                            onEditNote = { noteDialogOpen = true },
                            onRemoveNote = onRemoveNote,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (dish != null && recipe.kind in DISH_KINDS) {
                        DishRecipeContent(
                            recipe = recipe,
                            dish = dish,
                            related = state.related,
                            note = state.note,
                            animationsEnabled = animationsEnabled,
                            timerUi = timerUi,
                            onOpenRecipe = onOpenRecipe,
                            onOpenRecipes = onOpenRecipes,
                            onOpenRelated = onOpenRelated,
                            onAddNote = { noteDialogOpen = true },
                            onEditNote = { noteDialogOpen = true },
                            onRemoveNote = onRemoveNote,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (userRecipe != null) {
                        UserRecipeDetailContent(
                            recipe = recipe,
                            user = userRecipe,
                            related = state.related,
                            note = state.note,
                            animationsEnabled = animationsEnabled,
                            timerUi = timerUi,
                            onOpenRecipe = onOpenRecipe,
                            onOpenRecipes = onOpenRecipes,
                            onOpenRelated = onOpenRelated,
                            onAddNote = { noteDialogOpen = true },
                            onEditNote = { noteDialogOpen = true },
                            onRemoveNote = onRemoveNote,
                            modifier = Modifier.fillMaxWidth(),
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
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            RedesignRecipeControls(
                isSaved = state.isSaved,
                scrimAlpha = scrimAlpha,
                onBack = onBack,
                onSaveClick = onToggleSave,
                onSaveLongClick = onSaveLongPress,
                onEditClick = if (userRecipe != null && recipe.isUserCreated) {
                    { onEditRecipe(recipe.id) }
                } else {
                    null
                },
                modifier = Modifier.align(Alignment.TopStart),
            )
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

    if (noteDialogOpen && recipe != null) {
        RedesignNoteDialog(
            initial = state.note.orEmpty(),
            onDismiss = { noteDialogOpen = false },
            onSave = onSaveNote,
        )
    }
}

@Composable
internal fun minutesSub(minutes: Int): String =
    if (minutes == 1) stringResource(R.string.redesign_recipe_minute) else stringResource(R.string.redesign_recipe_minutes)

@Composable
internal fun difficultyTile(recipe: Recipe): RecipeStatTile {
    val label = difficultyLabel(recipe.difficulty)
    return RecipeStatTile(
        label = stringResource(R.string.recipe_difficulty_label),
        sub = label,
        light = true,
        stars = recipe.difficulty.stars,
        starsDescription = stringResource(R.string.cd_recipe_difficulty, label),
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
    val sizeValue = when (lengthUnit) {
        LengthUnit.INCHES -> stringResource(R.string.redesign_settings_value_in, sizeInches)
        LengthUnit.CENTIMETERS -> stringResource(
            R.string.redesign_settings_value_cm,
            DoughUnits.inchesToCentimeters(sizeInches).roundToInt(),
        )
    }
    val showDough = doughMode && hasDough
    val doughSteps = remember(dough) { dough.steps.sortedBy { it.order } }
    val pizzaSteps = remember(pizza) { pizza.assemblySteps.sortedBy { it.order } }
    val steps = if (showDough) doughSteps else pizzaSteps
    val stepKeyBase = if (showDough) 100 else 200

    Column(modifier = modifier) {
        Spacer(modifier = Modifier.height(16.dp))
        RedesignStatTiles(
            tiles = listOf(
                difficultyTile(recipe),
                RecipeStatTile(
                    label = stringResource(R.string.recipe_prep_label),
                    value = prepMinutes.toString(),
                    sub = minutesSub(prepMinutes),
                ),
                RecipeStatTile(
                    label = stringResource(R.string.recipe_bake_label),
                    value = bakeMinutes.toString(),
                    sub = minutesSub(bakeMinutes),
                ),
            ),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(RedesignTheme.colors.card)
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.redesign_dough_pizzas),
                    style = RedesignType.settingLabel,
                    color = RedesignTheme.colors.title,
                    modifier = Modifier.weight(1f),
                )
                RedesignStepper(
                    valueText = count.toString(),
                    canDecrease = count > DoughLimits.COUNT_MIN,
                    canIncrease = count < DoughLimits.COUNT_MAX,
                    onDecrease = { count = (count - 1).coerceAtLeast(DoughLimits.COUNT_MIN) },
                    onIncrease = { count = (count + 1).coerceAtMost(DoughLimits.COUNT_MAX) },
                    decreaseDescription = stringResource(R.string.redesign_recipe_decrease_pizzas),
                    increaseDescription = stringResource(R.string.redesign_recipe_increase_pizzas),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(RedesignTheme.colors.dividerLine),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.redesign_dough_size),
                    style = RedesignType.settingLabel,
                    color = RedesignTheme.colors.title,
                    modifier = Modifier.weight(1f),
                )
                RedesignStepper(
                    valueText = sizeValue,
                    canDecrease = sizeInches > DoughLimits.SIZE_MIN_INCHES,
                    canIncrease = sizeInches < DoughLimits.SIZE_MAX_INCHES,
                    onDecrease = {
                        sizeInches = (sizeInches - 1).coerceAtLeast(DoughLimits.SIZE_MIN_INCHES)
                    },
                    onIncrease = {
                        sizeInches = (sizeInches + 1).coerceAtMost(DoughLimits.SIZE_MAX_INCHES)
                    },
                    decreaseDescription = stringResource(R.string.redesign_recipe_decrease_size),
                    increaseDescription = stringResource(R.string.redesign_recipe_increase_size),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(RedesignTheme.colors.dividerLine),
            )
            Spacer(modifier = Modifier.height(12.dp))
            RedesignSegmented(
                options = listOf(
                    DoughStyle.THIN to stringResource(R.string.redesign_thin),
                    DoughStyle.REGULAR to stringResource(R.string.redesign_regular),
                    DoughStyle.THICK to stringResource(R.string.redesign_thick),
                ),
                selected = thickness.toStyle(),
                onSelect = { thicknessName = it.toThickness().name },
            )
        }

        if (hasDough && hasPizza) {
            Spacer(modifier = Modifier.height(16.dp))
            RedesignSegmented(
                options = listOf(false to stringResource(R.string.recipe_mode_pizza), true to stringResource(R.string.recipe_mode_dough)),
                selected = doughMode,
                onSelect = { doughMode = it },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        Crossfade(
            targetState = showDough,
            animationSpec = tween(durationMillis = if (animationsEnabled) 240 else 0),
            label = "recipeModeContent",
        ) { showDoughNow ->
            Column(modifier = Modifier.fillMaxWidth()) {
                val groups = if (showDoughNow) {
                    listOf(
                        IngredientGroupData(
                            title = null,
                            rows = doughBreakdown.rows.map { row ->
                                val name = row.name ?: row.nameRes?.let { stringResource(it) }.orEmpty()
                                val key = "dough:${name.uppercase()}"
                                IngredientRowData(
                                    name = name,
                                    amount = RecipeFormat.gramsText(context, row.grams, unitSystem),
                                    checked = key in checked,
                                    onCheckedChange = { toggleCheck(key) },
                                )
                            } + IngredientRowData(
                                name = stringResource(R.string.recipe_ball_weight),
                                amount = RecipeFormat.gramsText(
                                    context,
                                    doughBreakdown.ballWeightGrams,
                                    unitSystem,
                                ),
                                checked = "dough:ball_weight" in checked,
                                onCheckedChange = { toggleCheck("dough:ball_weight") },
                            ),
                        ),
                    )
                } else {
                    pizzaGroups.map { group ->
                        IngredientGroupData(
                            title = when (group.group) {
                                PizzaGroup.SAUCE -> stringResource(R.string.recipe_sauce_heading)
                                PizzaGroup.CHEESE -> stringResource(R.string.recipe_cheese_heading)
                                PizzaGroup.TOPPINGS -> stringResource(R.string.recipe_toppings_heading)
                            },
                            rows = group.rows.map { row ->
                                val key = "pizza:${group.group.name}:${row.name}"
                                val madeId = row.madeIngredientId
                                val madeName = madeId?.let { id ->
                                    MadeIngredientCatalog.find(id)?.let { stringResource(it.nameRes) }
                                }
                                IngredientRowData(
                                    name = row.name,
                                    amount = RecipeFormat.amountText(context, row.quantity, row.unit, unitSystem),
                                    checked = key in checked,
                                    onCheckedChange = { toggleCheck(key) },
                                    arrowDescription = madeName?.let {
                                        stringResource(R.string.recipe_open_made_cd, it.uppercase())
                                    },
                                    onArrowClick = madeId?.let { id -> { onOpenIngredient(id) } },
                                )
                            },
                        )
                    }.filter { it.rows.isNotEmpty() }
                }
                if (groups.any { it.rows.isNotEmpty() }) {
                    Spacer(modifier = Modifier.height(22.dp))
                    RedesignRecipeHeading(title = stringResource(R.string.recipe_ingredients_heading))
                    Spacer(modifier = Modifier.height(10.dp))
                    RedesignIngredientsCard(groups = groups)
                }
                if (steps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(22.dp))
                    RedesignRecipeHeading(
                        title = stringResource(R.string.recipe_instructions_heading),
                        hint = stringResource(R.string.redesign_dough_tap_step),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    RedesignStepCards(
                        steps = steps.mapIndexed { index, step ->
                            val key = if (showDoughNow) {
                                TimerKeys.recipeDoughStep(index + 1)
                            } else {
                                TimerKeys.recipePizzaStep(index + 1)
                            }
                            RecipeStepCardData(
                                number = index + 1,
                                text = RecipeFormat.formatStepText(
                                    context = context,
                                    text = step.text,
                                    units = temperatureUnits,
                                    sizeInches = sizeInches,
                                    count = count,
                                    bakeMinutes = bakeMinutes,
                                    preheatMinutes = preheatMinutes,
                                    bakeTempC = bake.bakeTempC,
                                    lengthUnit = lengthUnit,
                                ),
                                timer = timerUi.timers.firstOrNull { it.stepNumber == key },
                                hasTimer = step.timerSeconds != null && step.timerSeconds > 0,
                                onClick = { timerUi.onOpenStep(key) },
                            )
                        },
                        nowMillis = timerUi.nowMillis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        val tempText = RecipeFormat.formatTemp(context, bake.bakeTempC, temperatureUnits)
        val bakingRows = buildList {
            add(
                InfoRowData(
                    label = stringResource(R.string.redesign_recipe_oven),
                    sub = stringResource(R.string.redesign_recipe_preheat, preheatMinutes),
                    value = tempText,
                    valueBig = true,
                ),
            )
            if (!bake.surface.isNullOrBlank()) {
                add(
                    InfoRowData(
                        label = stringResource(R.string.redesign_recipe_surface),
                        value = bake.surface,
                        valueBig = false,
                    ),
                )
            }
        }
        RedesignInfoRowsCard(
            title = stringResource(R.string.recipe_baking_title),
            rows = bakingRows,
        )

        Spacer(modifier = Modifier.height(22.dp))
        val tip = recipe.tips ?: bake.notes
        RedesignTipsCard(
            tip = tip?.takeIf { it.isNotBlank() }?.let {
                RecipeFormat.convertTemperatures(context, it, temperatureUnits)
            },
            note = note,
            onAddNote = onAddNote,
            onEditNote = onEditNote,
            onRemoveNote = onRemoveNote,
        )

        if (related.isNotEmpty()) {
            Spacer(modifier = Modifier.height(22.dp))
            RedesignRelatedRow(
                related = related,
                onOpenRecipe = onOpenRecipe,
                onOpenRelated = onOpenRelated,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    val openKey = timerUi.openStepKey
    if (openKey != null) {
        val isDoughKey = openKey <= -100 && openKey > -200
        val popupSteps = remember(recipe, isDoughKey, count, sizeInches, bakeMinutes, preheatMinutes) {
            val raw = if (isDoughKey) doughSteps else pizzaSteps
            raw.map { step ->
                RecipePopupStep(
                    text = RecipeFormat.formatStepText(
                        context = context,
                        text = step.text,
                        units = temperatureUnits,
                        sizeInches = sizeInches,
                        count = count,
                        bakeMinutes = bakeMinutes,
                        preheatMinutes = preheatMinutes,
                        bakeTempC = bake.bakeTempC,
                        lengthUnit = lengthUnit,
                    ),
                    timerSeconds = step.timerSeconds,
                )
            }
        }
        RecipeStepTimerPopup(
            openKey = openKey,
            steps = popupSteps,
            keyForIndex = { index ->
                if (isDoughKey) TimerKeys.recipeDoughStep(index + 1) else TimerKeys.recipePizzaStep(index + 1)
            },
            timerUi = timerUi,
            animationsEnabled = animationsEnabled,
        )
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
