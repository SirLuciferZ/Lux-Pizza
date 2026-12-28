package com.lux.app.feature.ingredient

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
import androidx.compose.material.icons.rounded.Restaurant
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.lux.app.domain.ingredient.MadeIngredientCatalog
import com.lux.app.domain.ingredient.MadeIngredientDefinition
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.UnitSystem
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.redesign.recipeTitle
import com.lux.app.feature.components.AppTopBar
import com.lux.app.feature.components.EmptyState
import com.lux.app.feature.components.LoadingState
import com.lux.app.feature.components.RecipeSection
import com.lux.app.feature.components.RecipeSectionUi
import com.lux.app.feature.doughmaker.DoughBookmarkEvent
import com.lux.app.feature.doughmaker.DoughFormat
import com.lux.app.feature.doughmaker.DoughSlider
import com.lux.app.feature.doughmaker.DoughSnackbarHost
import com.lux.app.feature.doughmaker.RollingText
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.recipe.RecipeDivider
import com.lux.app.feature.recipe.RecipeFormat
import com.lux.app.feature.recipe.RecipeHeader
import com.lux.app.feature.recipe.RecipeHeaderControls
import com.lux.app.feature.recipe.RecipeInfoCard
import com.lux.app.feature.recipe.RecipeIngredientRow
import com.lux.app.feature.recipe.RecipeNoteDialog
import com.lux.app.feature.recipe.RecipeNoteSection
import com.lux.app.feature.recipe.RecipeSectionHeading
import com.lux.app.feature.recipe.RecipeStatsRow
import com.lux.app.feature.recipe.RecipeStepRow
import kotlinx.coroutines.flow.collectLatest

@Composable
fun MadeIngredientRoute(
    onBack: () -> Unit,
    onOpenRecipe: (String) -> Unit,
    onOpenIngredient: (String) -> Unit,
    onOpenRecipes: () -> Unit,
    onOpenUsedIn: () -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    viewModel: MadeIngredientViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ingredientName = state.ingredient?.let { recipeTitle(stringResource(it.nameRes), uppercase = false) }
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

    MadeIngredientScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onOpenRecipe = onOpenRecipe,
        onOpenIngredient = onOpenIngredient,
        onOpenRecipes = onOpenRecipes,
        onOpenUsedIn = onOpenUsedIn,
        onToggleSave = viewModel::toggleSaved,
        onSaveLongPress = {
            picker(PickerRequest(SavedItemRef.madeIngredient(viewModel.ingredientId), title = ingredientName))
        },
        onSaveNote = viewModel::saveNote,
        onRemoveNote = viewModel::removeNote,
        chrome = chrome,
        modifier = modifier,
    )
}

/**
 * Made-ingredient page (Fresh Mozzarella). Same header and parts as the recipe page:
 * description, three stat columns, amount slider, live ingredients and instructions,
 * storage and tips cards, and USED IN recipe cards.
 */
@Composable
fun MadeIngredientScreen(
    state: MadeIngredientUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onOpenRecipe: (String) -> Unit,
    onOpenIngredient: (String) -> Unit,
    onOpenRecipes: () -> Unit,
    onOpenUsedIn: () -> Unit,
    onToggleSave: () -> Unit,
    onSaveLongPress: () -> Unit,
    onSaveNote: (String) -> Unit,
    onRemoveNote: () -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    KeepScreenOnEffect(enabled = LocalAppSettings.current.keepScreenOn)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance +
        16.dp
    val ingredient = state.ingredient
    var noteDialogOpen by rememberSaveable(ingredient?.id) { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    var headerSize by remember { mutableStateOf(IntSize.Zero) }
    val statusBarPx = with(density) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx()
    }
    val headerHeightPx = with(density) { LuxDimens.recipeHeaderHeight.toPx() }
    val controlsBottomPx = statusBarPx + with(density) {
        (LuxDimens.recipeGlassTop + LuxDimens.recipeGlassHeight).toPx()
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
        if (ingredient == null) {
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
                            icon = Icons.Rounded.Restaurant,
                        )
                    }
                }
            }
        } else {
            HeaderStatusBarIcons(overPhoto = overPhoto)
            val ingredientName = stringResource(ingredient.nameRes)
                .uppercase()
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomClearance),
            ) {
                item(key = "header") {
                    RecipeHeader(
                        title = ingredientName,
                        imageModel = ingredient.imageRef,
                        photoDescription = stringResource(
                            R.string.cd_made_ingredient_photo,
                            ingredientName,
                        ),
                        onHeaderSize = { headerSize = it },
                    )
                }
                item(key = "content") {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        MadeIngredientContent(
                            ingredient = ingredient,
                            usedIn = state.usedIn,
                            note = state.note,
                            unitSystem = state.unitSystem,
                            animationsEnabled = animationsEnabled,
                            onOpenRecipe = onOpenRecipe,
                            onOpenIngredient = onOpenIngredient,
                            onOpenRecipes = onOpenRecipes,
                            onOpenUsedIn = onOpenUsedIn,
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
            RecipeHeaderControls(
                imageModel = ingredient.imageRef,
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

    if (noteDialogOpen && ingredient != null) {
        RecipeNoteDialog(
            initial = state.note.orEmpty(),
            onDismiss = { noteDialogOpen = false },
            onSave = onSaveNote,
        )
    }
}

@Composable
private fun IngredientEntrance(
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
private fun MadeIngredientContent(
    ingredient: MadeIngredientDefinition,
    usedIn: List<com.lux.app.domain.model.Recipe>,
    note: String?,
    unitSystem: UnitSystem,
    animationsEnabled: Boolean,
    onOpenRecipe: (String) -> Unit,
    onOpenIngredient: (String) -> Unit,
    onOpenRecipes: () -> Unit,
    onOpenUsedIn: () -> Unit,
    onAddNote: () -> Unit,
    onEditNote: () -> Unit,
    onRemoveNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val temperatureUnits = LocalAppSettings.current.temperatureSystem
    var amountGrams by rememberSaveable(ingredient.id) {
        mutableIntStateOf(ingredient.defaultAmountGrams)
    }
    // Checked ingredient boxes last while the page is open and reset when it closes.
    var checkedKeys by rememberSaveable(ingredient.id) { mutableStateOf(ArrayList<String>()) }
    val checked = checkedKeys.toSet()

    fun toggleCheck(key: String) {
        val next = ArrayList(checkedKeys)
        if (!next.remove(key)) next.add(key)
        checkedKeys = next
    }

    val weight = DoughFormat.formatWeight(context, amountGrams.toDouble(), 0, unitSystem)
    val amountValue = listOfNotNull(weight.value, weight.unitLabel).joinToString(" ")
    val amountLabel = stringResource(R.string.recipe_amount_label, amountValue)
        .uppercase()
    val amountCd = stringResource(R.string.recipe_amount_cd)
    val sliderPosition = ingredient.sliderPositionFor(amountGrams)
    val sliderState = stringResource(
        R.string.recipe_slider_state,
        amountValue,
        sliderPosition + 1,
        ingredient.sliderSteps + 1,
    )
    val sliderLabelStyle = MaterialTheme.typography.bodyMedium.copy(letterSpacing = 0.5.sp)

    Column(modifier = modifier) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LuxDimens.recipeContentHorizontal),
    ) {
        IngredientEntrance(key = "ingredient_description", animationsEnabled = animationsEnabled, index = 0) {
            Text(
                text = stringResource(ingredient.descriptionRes).uppercase(),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.mutedText,
                modifier = Modifier.padding(top = LuxDimens.recipeContentTop),
            )
        }

        IngredientEntrance(key = "ingredient_stats", animationsEnabled = animationsEnabled, index = 1) {
            RecipeStatsRow(
                difficulty = ingredient.difficulty,
                middleLabel = stringResource(R.string.recipe_prep_label),
                middleMinutes = ingredient.prepMinutes,
                endLabel = stringResource(R.string.recipe_cook_label),
                endMinutes = ingredient.cookMinutes,
                animationsEnabled = animationsEnabled,
                modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
            )
            Spacer(modifier = Modifier.height(LuxDimens.recipeStatsDividerTop))
            RecipeDivider()
        }

        IngredientEntrance(key = "ingredient_slider", animationsEnabled = animationsEnabled, index = 2) {
            Column(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .padding(horizontal = LuxDimens.recipeSliderExtraInset),
            ) {
                DoughSlider(
                    value = sliderPosition,
                    range = 0..ingredient.sliderSteps,
                    onValueChange = { position -> amountGrams = ingredient.gramsForSlider(position) },
                    label = amountCd,
                    contentDescription = amountCd,
                    stateDescription = sliderState,
                )
                RollingText(
                    text = amountLabel,
                    style = sliderLabelStyle,
                    color = colors.topBarContent,
                    enabled = animationsEnabled,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        IngredientEntrance(key = "ingredient_rows", animationsEnabled = animationsEnabled, index = 3) {
            Column(modifier = Modifier.padding(top = LuxDimens.recipeBlockGap)) {
                RecipeSectionHeading(stringResource(R.string.recipe_ingredients_heading))
                Spacer(modifier = Modifier.height(6.dp))
                ingredient.ingredients.forEach { item ->
                    val itemName = stringResource(item.nameRes)
                    val key = "ingredient:${itemName.uppercase()}"
                    val scaled = ingredient.scaledAmount(item, amountGrams)
                    RecipeIngredientRow(
                        name = itemName,
                        amountText = RecipeFormat.madeIngredientAmountText(
                            context,
                            scaled,
                            item.unit,
                            unitSystem,
                        ),
                        checked = key in checked,
                        onCheckedChange = { toggleKey -> toggleCheck(key) },
                        animationsEnabled = animationsEnabled,
                    )
                    RecipeDivider(alpha = LuxDimens.recipeRowDividerAlpha)
                }
            }
        }

        IngredientEntrance(key = "ingredient_steps", animationsEnabled = animationsEnabled, index = 4) {
            Column(modifier = Modifier.padding(top = LuxDimens.recipeBlockGap)) {
                RecipeSectionHeading(stringResource(R.string.recipe_instructions_heading))
                Spacer(modifier = Modifier.height(8.dp))
                ingredient.steps.forEachIndexed { index, step ->
                    if (index > 0) Spacer(modifier = Modifier.height(LuxDimens.recipeStepGap))
                    RecipeStepRow(
                        number = index + 1,
                        text = RecipeFormat.convertTemperatures(
                            context,
                            stringResource(step.textRes),
                            temperatureUnits,
                        ),
                    )
                }
            }
        }

        IngredientEntrance(key = "ingredient_storage", animationsEnabled = animationsEnabled, index = 5) {
            RecipeInfoCard(
                title = stringResource(R.string.recipe_storage_title),
                modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
            ) {
                Text(
                    text = RecipeFormat.convertTemperatures(
                        context,
                        stringResource(ingredient.storageRes),
                        temperatureUnits,
                    ).uppercase(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.cardContent,
                )
            }
        }

        IngredientEntrance(key = "ingredient_tips", animationsEnabled = animationsEnabled, index = 6) {
            RecipeInfoCard(
                title = stringResource(R.string.recipe_tips_title),
                modifier = Modifier.padding(top = LuxDimens.recipeCardGap),
            ) {
                Text(
                    text = RecipeFormat.convertTemperatures(
                        context,
                        stringResource(ingredient.tipsRes),
                        temperatureUnits,
                    ).uppercase(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.cardContent,
                )
                Spacer(modifier = Modifier.height(8.dp))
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

        if (usedIn.isNotEmpty()) {
            IngredientEntrance(key = "ingredient_used_in", animationsEnabled = animationsEnabled, index = 7) {
                RecipeSection(
                    section = RecipeSectionUi(
                        id = "used_in_${ingredient.id}",
                        titleKey = "recipe_used_in",
                        recipes = usedIn,
                    ),
                    animationsEnabled = animationsEnabled,
                    onMoreClick = onOpenUsedIn,
                    onRecipeClick = onOpenRecipe,
                    horizontalInset = LuxDimens.recipeContentHorizontal,
                    modifier = Modifier.padding(top = LuxDimens.recipeBlockGap),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
