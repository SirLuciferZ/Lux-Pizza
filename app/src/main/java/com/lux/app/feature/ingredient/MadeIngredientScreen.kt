package com.lux.app.feature.ingredient

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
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
import com.lux.app.domain.ingredient.MadeIngredientDefinition
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.UnitSystem
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.doughmaker.DoughBookmarkEvent
import com.lux.app.feature.doughmaker.DoughSnackbarHost
import com.lux.app.feature.doughmaker.RollingText
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.recipe.IngredientGroupData
import com.lux.app.feature.recipe.IngredientRowData
import com.lux.app.feature.recipe.RecipeFormat
import com.lux.app.feature.recipe.RecipeStatTile
import com.lux.app.feature.recipe.RecipeStepCardData
import com.lux.app.feature.recipe.RedesignIngredientsCard
import com.lux.app.feature.recipe.RedesignNoteDialog
import com.lux.app.feature.recipe.RedesignRecipeControls
import com.lux.app.feature.recipe.RedesignRecipeHeading
import com.lux.app.feature.recipe.RedesignRecipeHero
import com.lux.app.feature.recipe.RedesignRelatedRow
import com.lux.app.feature.recipe.RedesignStatTiles
import com.lux.app.feature.recipe.RedesignStepCards
import com.lux.app.feature.recipe.RedesignTipsCard
import com.lux.app.feature.recipe.minutesSub
import com.lux.app.feature.redesign.RedesignLoadErrorState
import com.lux.app.feature.redesign.RedesignLoadingState
import com.lux.app.feature.redesign.RedesignSlider
import com.lux.app.feature.redesign.difficultyLabel
import com.lux.app.feature.redesign.recipeTitle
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
 * Made-ingredient page (Fresh Mozzarella). Same layout as the single recipe page: 420 photo
 * hero with the name and description, pinned glass back / save, three stat tiles, amount
 * slider card, scaled ingredients, step cards, storage, tips with note, and the USED IN row.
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
    val colors = RedesignTheme.colors
    KeepScreenOnEffect(enabled = LocalAppSettings.current.keepScreenOn)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance = RedesignDimens.bottomBarHeight +
        RedesignDimens.bottomBarBottom +
        navBottom +
        RedesignDimens.bottomClearanceExtra
    val ingredient = state.ingredient
    var noteDialogOpen by rememberSaveable(ingredient?.id) { mutableStateOf(false) }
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
        if (ingredient == null) {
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
            val name = stringResource(ingredient.nameRes)
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomClearance),
            ) {
                item(key = "hero") {
                    RedesignRecipeHero(
                        title = recipeTitle(name, uppercase = false),
                        description = stringResource(ingredient.descriptionRes),
                        imageModel = ingredient.imageRef?.takeIf { it.isNotBlank() },
                        photoDescription = stringResource(R.string.cd_made_ingredient_photo, name),
                        placeholderKind = RecipeKind.INGREDIENT,
                    )
                }
                item(key = "content") {
                    MadeIngredientContent(
                        ingredient = ingredient,
                        usedIn = state.usedIn,
                        note = state.note,
                        unitSystem = state.unitSystem,
                        onOpenRecipe = onOpenRecipe,
                        onOpenUsedIn = onOpenUsedIn,
                        onAddNote = { noteDialogOpen = true },
                        onEditNote = { noteDialogOpen = true },
                        onRemoveNote = onRemoveNote,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            RedesignRecipeControls(
                isSaved = state.isSaved,
                scrimAlpha = scrimAlpha,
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
                    bottom = RedesignDimens.bottomBarHeight +
                        RedesignDimens.bottomBarBottom +
                        16.dp,
                ),
        )
    }

    if (noteDialogOpen && ingredient != null) {
        RedesignNoteDialog(
            initial = state.note.orEmpty(),
            onDismiss = { noteDialogOpen = false },
            onSave = onSaveNote,
        )
    }
}

@Composable
private fun MadeIngredientContent(
    ingredient: MadeIngredientDefinition,
    usedIn: List<Recipe>,
    note: String?,
    unitSystem: UnitSystem,
    onOpenRecipe: (String) -> Unit,
    onOpenUsedIn: () -> Unit,
    onAddNote: () -> Unit,
    onEditNote: () -> Unit,
    onRemoveNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    val temperatureUnits = LocalAppSettings.current.temperatureSystem
    val animationsEnabled = rememberAnimationsEnabled()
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

    val amountValue = RecipeFormat.gramsText(context, amountGrams.toDouble(), unitSystem)
    val amountCd = stringResource(R.string.recipe_amount_cd)
    val sliderPosition = ingredient.sliderPositionFor(amountGrams)
    val sliderState = stringResource(
        R.string.recipe_slider_state,
        amountValue,
        sliderPosition + 1,
        ingredient.sliderSteps + 1,
    )
    val difficulty = difficultyLabel(ingredient.difficulty)
    val storageText = RecipeFormat.convertTemperatures(
        context,
        stringResource(ingredient.storageRes),
        temperatureUnits,
    )
    val tipsText = RecipeFormat.convertTemperatures(
        context,
        stringResource(ingredient.tipsRes),
        temperatureUnits,
    )

    Column(modifier = modifier) {
        Spacer(modifier = Modifier.height(16.dp))
        RedesignStatTiles(
            tiles = listOf(
                RecipeStatTile(
                    label = stringResource(R.string.recipe_difficulty_label),
                    sub = difficulty,
                    light = true,
                    stars = ingredient.difficulty.stars,
                    starsDescription = stringResource(R.string.cd_recipe_difficulty, difficulty),
                ),
                RecipeStatTile(
                    label = stringResource(R.string.recipe_prep_label),
                    value = ingredient.prepMinutes.toString(),
                    sub = minutesSub(ingredient.prepMinutes),
                ),
                RecipeStatTile(
                    label = stringResource(R.string.recipe_cook_label),
                    value = ingredient.cookMinutes.toString(),
                    sub = minutesSub(ingredient.cookMinutes),
                ),
            ),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.card)
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.redesign_made_amount_label),
                    style = RedesignType.settingLabel,
                    color = colors.title,
                    modifier = Modifier.weight(1f),
                )
                RollingText(
                    text = amountValue,
                    style = RedesignType.tileTitle,
                    color = colors.title,
                    enabled = animationsEnabled,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(120.dp),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            RedesignSlider(
                value = sliderPosition,
                range = 0..ingredient.sliderSteps,
                onValueChange = { position -> amountGrams = ingredient.gramsForSlider(position) },
                contentDescription = amountCd,
                stateDescription = sliderState,
            )
        }
        Spacer(modifier = Modifier.height(22.dp))
        RedesignRecipeHeading(title = stringResource(R.string.recipe_ingredients_heading))
        Spacer(modifier = Modifier.height(10.dp))
        RedesignIngredientsCard(
            groups = listOf(
                IngredientGroupData(
                    title = null,
                    rows = ingredient.ingredients.map { item ->
                        val itemName = stringResource(item.nameRes)
                        val key = "ingredient:${itemName.uppercase()}"
                        val scaled = ingredient.scaledAmount(item, amountGrams)
                        IngredientRowData(
                            name = itemName,
                            amount = RecipeFormat.madeIngredientAmountText(
                                context,
                                scaled,
                                item.unit,
                                unitSystem,
                            ),
                            checked = key in checked,
                            onCheckedChange = { toggleCheck(key) },
                        )
                    },
                ),
            ),
        )
        Spacer(modifier = Modifier.height(22.dp))
        RedesignRecipeHeading(title = stringResource(R.string.recipe_instructions_heading))
        Spacer(modifier = Modifier.height(10.dp))
        RedesignStepCards(
            steps = ingredient.steps.mapIndexed { index, step ->
                RecipeStepCardData(
                    number = index + 1,
                    text = RecipeFormat.convertTemperatures(
                        context,
                        stringResource(step.textRes),
                        temperatureUnits,
                    ),
                    hasTimer = false,
                    onClick = {},
                )
            },
            nowMillis = 0L,
        )
        Spacer(modifier = Modifier.height(22.dp))
        RedesignRecipeHeading(title = stringResource(R.string.recipe_storage_title))
        Spacer(modifier = Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.card)
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Text(
                text = storageText,
                style = RedesignType.tipText,
                color = colors.title,
            )
        }
        Spacer(modifier = Modifier.height(22.dp))
        RedesignTipsCard(
            tip = tipsText,
            note = note,
            onAddNote = onAddNote,
            onEditNote = onEditNote,
            onRemoveNote = onRemoveNote,
        )
        if (usedIn.isNotEmpty()) {
            Spacer(modifier = Modifier.height(22.dp))
            RedesignRelatedRow(
                title = stringResource(R.string.recipe_used_in),
                related = usedIn,
                onOpenRecipe = onOpenRecipe,
                onOpenRelated = onOpenUsedIn,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
