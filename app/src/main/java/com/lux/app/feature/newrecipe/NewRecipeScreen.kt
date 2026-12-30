package com.lux.app.feature.newrecipe

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.dough.DoughUnits
import com.lux.app.domain.dough.LengthUnit
import com.lux.app.domain.model.BakeryCategory
import com.lux.app.domain.model.BakeryScaleMode
import com.lux.app.domain.model.BakeryTimeKind
import com.lux.app.domain.model.DrinkCategory
import com.lux.app.domain.model.DrinkMethod
import com.lux.app.domain.model.OvenSettings
import com.lux.app.domain.model.OvenSurface
import com.lux.app.domain.model.RecipeIngredientLine
import com.lux.app.domain.model.RecipeMeal
import com.lux.app.domain.model.UnitSystem
import com.lux.app.domain.model.UserDoughMode
import com.lux.app.domain.model.UserRecipeType
import com.lux.app.domain.recipe.DoughAmount
import com.lux.app.domain.recipe.DoughAmountKey
import com.lux.app.domain.recipe.UserRecipeCalculator
import com.lux.app.feature.components.EmptyState
import com.lux.app.feature.components.LoadingState
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.recipe.RecipeFormat
import java.io.File
import kotlin.math.roundToInt
import com.lux.app.core.locale.luxDigits
import com.lux.app.core.locale.localizeDigits

@Composable
fun NewRecipeRoute(
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
    chrome: BottomChromeState,
    modifier: Modifier = Modifier,
    viewModel: NewRecipeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var photoSheetOpen by rememberSaveable { mutableStateOf(false) }
    var pendingCameraPath by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.setPhoto(uri.toString())
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        if (success) pendingCameraPath?.let { viewModel.setPhoto(it) }
    }
    val launchCamera: () -> Unit = {
        runCatching {
            val dir = File(context.cacheDir, "recipe_photo").apply { mkdirs() }
            val file = File(dir, "camera_${System.currentTimeMillis()}.jpg")
            pendingCameraPath = file.absolutePath
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            cameraLauncher.launch(uri)
        }
    }

    LaunchedEffect(state.savedRecipeId) {
        state.savedRecipeId?.let { id -> onSaved(id) }
    }

    NewRecipeScreen(
        state = state,
        chrome = chrome,
        onBack = onBack,
        onOpenPhotoSheet = { photoSheetOpen = true },
        viewModel = viewModel,
        modifier = modifier,
    )

    if (photoSheetOpen) {
        RecipePhotoSheet(
            hasPhoto = state.form.photo != null,
            onCamera = {
                photoSheetOpen = false
                launchCamera()
            },
            onGallery = {
                photoSheetOpen = false
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onRemove = {
                photoSheetOpen = false
                viewModel.setPhoto(null)
            },
            onDismiss = { photoSheetOpen = false },
        )
    }
}

@Composable
private fun NewRecipeScreen(
    state: NewRecipeUiState,
    chrome: BottomChromeState,
    onBack: () -> Unit,
    onOpenPhotoSheet: () -> Unit,
    viewModel: NewRecipeViewModel,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val form = state.form
    val listState = rememberLazyListState()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val bottomClearance = LuxDimens.bottomBarHeight +
        LuxDimens.archRise +
        navBottom +
        LuxDimens.bottomContentClearance
    val listBottomPadding = if (imeBottom > 0.dp) 16.dp else bottomClearance

    var typePillOpen by rememberSaveable { mutableStateOf(false) }
    var discardDialogOpen by rememberSaveable { mutableStateOf(false) }
    var pillBounds by remember { mutableStateOf<Rect?>(null) }
    var listCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val requestBack: () -> Unit = {
        if (state.hasChanges) discardDialogOpen = true else onBack()
    }
    BackHandler { requestBack() }

    LaunchedEffect(state.scrollRequest) {
        val request = state.scrollRequest ?: return@LaunchedEffect
        val index = form.sectionKeys().indexOf(request.section)
        if (index >= 0) {
            if (animationsEnabled) {
                listState.animateScrollToItem(index)
            } else {
                listState.scrollToItem(index)
            }
        }
    }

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
            NewRecipeHeader(
                title = stringResource(
                    if (state.isEdit) R.string.edit_recipe_title else R.string.new_recipe_title,
                ),
                onBack = requestBack,
            )
            when {
                state.isLoading -> Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingState(animationsEnabled = animationsEnabled)
                }
                state.loadFailed -> Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = stringResource(R.string.recipe_load_error_title),
                        body = stringResource(R.string.recipe_load_error_body),
                        icon = Icons.Rounded.LocalPizza,
                    )
                }
                else -> Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .widthIn(max = FormPageMaxWidth)
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .imePadding()
                            .onGloballyPositioned { listCoordinates = it }
                            .pointerInput(typePillOpen) {
                                if (!typePillOpen) return@pointerInput
                                awaitEachGesture {
                                    val down = awaitFirstDown(
                                        requireUnconsumed = false,
                                        pass = PointerEventPass.Initial,
                                    )
                                    val root = listCoordinates
                                        ?.takeIf { it.isAttached }
                                        ?.localToRoot(down.position)
                                    val pill = pillBounds
                                    val inside = root != null && pill != null && pill.contains(root)
                                    if (!inside) {
                                        down.consume()
                                        do {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            event.changes.forEach { change -> change.consume() }
                                        } while (event.changes.any { change -> change.pressed })
                                        typePillOpen = false
                                    }
                                }
                            },
                        contentPadding = PaddingValues(bottom = listBottomPadding),
                    ) {
                        item(key = FormSections.TYPE) {
                            Box(modifier = Modifier.padding(top = 6.dp)) {
                                RecipeTypePill(
                                    open = typePillOpen,
                                    selected = form.type,
                                    onToggle = { typePillOpen = !typePillOpen },
                                    onSelect = { type ->
                                        typePillOpen = false
                                        viewModel.setType(type)
                                    },
                                    animationsEnabled = animationsEnabled,
                                    onBoundsChange = { pillBounds = it },
                                )
                            }
                        }
                        item(key = FormSections.PHOTO) {
                            Box(modifier = Modifier.padding(top = 16.dp)) {
                                RecipePhotoBox(
                                    photo = form.photo,
                                    onClick = onOpenPhotoSheet,
                                    modifier = Modifier.padding(horizontal = FormSideMargin),
                                )
                            }
                        }
                        item(key = FormSections.BASICS) {
                            BasicsSection(form = form, error = state.error, viewModel = viewModel)
                        }

                        when (form.type) {
                            UserRecipeType.PIZZA -> {
                                item(key = FormSections.DOUGH) {
                                    PizzaDoughSection(
                                        form = form,
                                        error = state.error,
                                        viewModel = viewModel,
                                        animationsEnabled = animationsEnabled,
                                    )
                                }
                                item(key = FormSections.SAUCE) {
                                    IngredientsCard(
                                        title = stringResource(R.string.new_recipe_sauce),
                                        rows = form.pizza.sauce,
                                        section = FormRowSection.SAUCE,
                                        errorSection = FormSections.SAUCE,
                                        addLabel = stringResource(R.string.new_recipe_add_ingredient),
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.CHEESE) {
                                    IngredientsCard(
                                        title = stringResource(R.string.new_recipe_cheese),
                                        rows = form.pizza.cheese,
                                        section = FormRowSection.CHEESE,
                                        errorSection = FormSections.CHEESE,
                                        addLabel = stringResource(R.string.new_recipe_add_ingredient),
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.TOPPINGS) {
                                    IngredientsCard(
                                        title = stringResource(R.string.new_recipe_toppings),
                                        rows = form.pizza.toppings,
                                        section = FormRowSection.TOPPINGS,
                                        errorSection = FormSections.TOPPINGS,
                                        addLabel = stringResource(R.string.new_recipe_add_topping),
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.INSTRUCTIONS) {
                                    InstructionsSection(
                                        form = form,
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.BAKING) {
                                    BakingSection(
                                        oven = form.pizza.oven,
                                        onTemp = viewModel::setPizzaOvenTemp,
                                        onPreheat = viewModel::setPizzaOvenPreheat,
                                        onSurface = viewModel::setPizzaOvenSurface,
                                        animationsEnabled = animationsEnabled,
                                    )
                                }
                                item(key = FormSections.TIPS) {
                                    TipsSection(form = form, viewModel = viewModel)
                                }
                            }

                            UserRecipeType.FOOD -> {
                                item(key = FormSections.MEAL) {
                                    MealSection(
                                        form = form,
                                        viewModel = viewModel,
                                        animationsEnabled = animationsEnabled,
                                    )
                                }
                                item(key = FormSections.INGREDIENTS) {
                                    IngredientsCard(
                                        title = stringResource(R.string.new_recipe_ingredients),
                                        rows = form.food.ingredients,
                                        section = FormRowSection.FOOD_INGREDIENTS,
                                        errorSection = FormSections.INGREDIENTS,
                                        addLabel = stringResource(R.string.new_recipe_add_ingredient),
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.EXTRAS_DOUGH) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        FormSectionTitle(stringResource(R.string.new_recipe_extras))
                                        FoodAddDoughCard(
                                            form = form,
                                            error = state.error,
                                            viewModel = viewModel,
                                            animationsEnabled = animationsEnabled,
                                        )
                                    }
                                }
                                item(key = FormSections.EXTRAS_OVEN) {
                                    Box(modifier = Modifier.padding(top = 10.dp)) {
                                        ExtrasCheckboxCard(
                                            title = stringResource(R.string.new_recipe_add_oven),
                                            subtitle = stringResource(R.string.new_recipe_add_oven_sub),
                                            checked = form.food.addOven,
                                            onCheckedChange = { viewModel.toggleFoodAddOven() },
                                            animationsEnabled = animationsEnabled,
                                        ) {
                                            OvenControls(
                                                oven = form.food.oven,
                                                onTemp = viewModel::setFoodOvenTemp,
                                                onPreheat = viewModel::setFoodOvenPreheat,
                                                onSurface = viewModel::setFoodOvenSurface,
                                                animationsEnabled = animationsEnabled,
                                            )
                                        }
                                    }
                                }
                                item(key = FormSections.INSTRUCTIONS) {
                                    InstructionsSection(
                                        form = form,
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.TIPS) {
                                    TipsSection(form = form, viewModel = viewModel)
                                }
                            }

                            UserRecipeType.DOUGH -> {
                                item(key = FormSections.MAKES) {
                                    MakesSection(
                                        form = form,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.INGREDIENTS) {
                                    val hydration = UserRecipeCalculator.hydrationPercent(
                                        draftLines(form.dough.ingredients),
                                    )
                                    IngredientsCard(
                                        title = stringResource(R.string.new_recipe_ingredients),
                                        rows = form.dough.ingredients,
                                        section = FormRowSection.DOUGH_INGREDIENTS,
                                        errorSection = FormSections.INGREDIENTS,
                                        addLabel = stringResource(R.string.new_recipe_add_ingredient),
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                        extraContent = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.new_recipe_hydration),
                                                    style = MaterialTheme.typography.headlineSmall.copy(
                                                        fontSize = 20.sp,
                                                        lineHeight = 24.sp,
                                                        letterSpacing = FormTextSpacing,
                                                    ),
                                                    color = LuxTheme.colors.cardMuted,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Text(
                                                    text = stringResource(
                                                        R.string.new_recipe_hydration_value,
                                                        hydration,
                                                    ),
                                                    style = MaterialTheme.typography.headlineSmall.copy(
                                                        fontSize = 20.sp,
                                                        lineHeight = 24.sp,
                                                        letterSpacing = FormTextSpacing,
                                                    ),
                                                    color = LuxTheme.colors.cardMuted,
                                                )
                                            }
                                        },
                                    )
                                }
                                item(key = FormSections.INSTRUCTIONS) {
                                    InstructionsSection(
                                        form = form,
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.EXTRAS_OVEN) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        FormSectionTitle(stringResource(R.string.new_recipe_extras))
                                        ExtrasCheckboxCard(
                                            title = stringResource(R.string.new_recipe_add_oven),
                                            subtitle = stringResource(R.string.new_recipe_add_oven_sub),
                                            checked = form.dough.addOven,
                                            onCheckedChange = { viewModel.toggleDoughOven() },
                                            animationsEnabled = animationsEnabled,
                                        ) {
                                            OvenControls(
                                                oven = form.dough.oven,
                                                onTemp = viewModel::setDoughOvenTemp,
                                                onPreheat = viewModel::setDoughOvenPreheat,
                                                onSurface = viewModel::setDoughOvenSurface,
                                                animationsEnabled = animationsEnabled,
                                            )
                                        }
                                    }
                                }
                                item(key = FormSections.TIPS) {
                                    TipsSection(form = form, viewModel = viewModel)
                                }
                            }

                            UserRecipeType.INGREDIENT -> {
                                item(key = FormSections.MAKES) {
                                    IngredientMakesSection(form = form, viewModel = viewModel)
                                }
                                item(key = FormSections.INGREDIENTS) {
                                    IngredientsCard(
                                        title = stringResource(R.string.new_recipe_ingredients),
                                        rows = form.ingredient.ingredients,
                                        section = FormRowSection.INGREDIENT_INGREDIENTS,
                                        errorSection = FormSections.INGREDIENTS,
                                        addLabel = stringResource(R.string.new_recipe_add_ingredient),
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.INSTRUCTIONS) {
                                    InstructionsSection(
                                        form = form,
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.STORAGE) {
                                    StorageSection(form = form, viewModel = viewModel)
                                }
                                item(key = FormSections.TIPS) {
                                    TipsSection(form = form, viewModel = viewModel)
                                }
                            }

                            UserRecipeType.DRINK -> {
                                item(key = FormSections.DRINK) {
                                    DrinkSection(
                                        form = form,
                                        viewModel = viewModel,
                                        animationsEnabled = animationsEnabled,
                                    )
                                }
                                item(key = FormSections.INGREDIENTS) {
                                    IngredientsCard(
                                        title = stringResource(R.string.new_recipe_ingredients),
                                        rows = form.drink.ingredients,
                                        section = FormRowSection.DRINK_INGREDIENTS,
                                        errorSection = FormSections.INGREDIENTS,
                                        addLabel = stringResource(R.string.new_recipe_add_ingredient),
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.INSTRUCTIONS) {
                                    InstructionsSection(
                                        form = form,
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.TIPS) {
                                    TipsSection(form = form, viewModel = viewModel)
                                }
                            }

                            UserRecipeType.BAKERY -> {
                                item(key = FormSections.BAKERY) {
                                    BakerySection(
                                        form = form,
                                        viewModel = viewModel,
                                        animationsEnabled = animationsEnabled,
                                    )
                                }
                                item(key = FormSections.INGREDIENTS) {
                                    IngredientsCard(
                                        title = stringResource(R.string.new_recipe_ingredients),
                                        rows = form.bakery.ingredients,
                                        section = FormRowSection.BAKERY_INGREDIENTS,
                                        errorSection = FormSections.INGREDIENTS,
                                        addLabel = stringResource(R.string.new_recipe_add_ingredient),
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.INSTRUCTIONS) {
                                    InstructionsSection(
                                        form = form,
                                        error = state.error,
                                        animationsEnabled = animationsEnabled,
                                        viewModel = viewModel,
                                    )
                                }
                                item(key = FormSections.TIPS) {
                                    TipsSection(form = form, viewModel = viewModel)
                                }
                            }
                        }

                        item(key = "save") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = FormSideMargin),
                            ) {
                                if (state.saveFailed) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        FormErrorText(
                                            text = stringResource(R.string.new_recipe_save_failed),
                                        )
                                    }
                                }
                                SaveRecipeButton(
                                    text = stringResource(
                                        if (state.isEdit) {
                                            R.string.new_recipe_save_changes
                                        } else {
                                            R.string.new_recipe_save
                                        },
                                    ),
                                    enabled = !state.saving,
                                    onClick = viewModel::trySave,
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                                Spacer(modifier = Modifier.height(30.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (discardDialogOpen) {
        DiscardRecipeDialog(
            title = stringResource(
                if (state.isEdit) {
                    R.string.new_recipe_discard_changes_title
                } else {
                    R.string.new_recipe_discard_title
                },
            ),
            onDismiss = { discardDialogOpen = false },
            onDiscard = {
                discardDialogOpen = false
                onBack()
            },
        )
    }
}

// ---- Shared sections ----

@Composable
private fun BasicsSection(
    form: RecipeFormData,
    error: FormError?,
    viewModel: NewRecipeViewModel,
) {
    val colors = LuxTheme.colors
    val labelStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = FormTextSpacing,
    )
    FormSectionTitle(stringResource(R.string.new_recipe_basics))
    FormCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FormCardPadding),
            verticalArrangement = Arrangement.spacedBy(FormCardGap),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                FormTextField(
                    value = form.name,
                    onValueChange = viewModel::setName,
                    placeholder = stringResource(R.string.new_recipe_name_hint),
                    modifier = Modifier.fillMaxWidth(),
                    error = error?.kind == FormErrorKind.NAME,
                )
                if (error?.kind == FormErrorKind.NAME) {
                    FormErrorText(
                        text = stringResource(R.string.new_recipe_error_name),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
            FormTextField(
                value = form.description,
                onValueChange = viewModel::setDescription,
                placeholder = stringResource(R.string.new_recipe_description_hint),
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                height = 72.dp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.new_recipe_difficulty),
                    style = labelStyle,
                    color = colors.cardContent,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                DifficultyStars(
                    stars = form.difficultyStars,
                    onStarClick = viewModel::setDifficulty,
                )
            }
            FormStepperRow(
                label = stringResource(R.string.new_recipe_prep_time),
                valueText = stringResource(R.string.new_recipe_minutes, form.prepMinutes),
                canDecrease = form.prepMinutes > 0,
                canIncrease = form.prepMinutes < 600,
                onDecrease = { viewModel.setPrepMinutes(form.prepMinutes - 5) },
                onIncrease = { viewModel.setPrepMinutes(form.prepMinutes + 5) },
            )
            if (form.type != UserRecipeType.DRINK) {
                FormStepperRow(
                    label = stringResource(secondTimeLabelRes(form.type)),
                    valueText = stringResource(R.string.new_recipe_minutes, form.secondMinutes),
                    canDecrease = form.secondMinutes > 0,
                    canIncrease = form.secondMinutes < 600,
                    onDecrease = { viewModel.setSecondMinutes(form.secondMinutes - 1) },
                    onIncrease = { viewModel.setSecondMinutes(form.secondMinutes + 1) },
                )
            }
        }
    }
}

private fun secondTimeLabelRes(type: UserRecipeType): Int = when (type) {
    UserRecipeType.PIZZA -> R.string.new_recipe_bake_time
    UserRecipeType.FOOD -> R.string.new_recipe_cook_time
    UserRecipeType.DOUGH -> R.string.new_recipe_rest_time
    UserRecipeType.INGREDIENT -> R.string.new_recipe_cook_time
    UserRecipeType.DRINK -> R.string.new_recipe_cook_time
    UserRecipeType.BAKERY -> R.string.new_recipe_bake_time
}

@Composable
private fun PizzaDoughSection(
    form: RecipeFormData,
    error: FormError?,
    viewModel: NewRecipeViewModel,
    animationsEnabled: Boolean,
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val colors = LuxTheme.colors
    val dough = form.pizza
    FormSectionTitle(stringResource(R.string.new_recipe_type_dough))
    FormCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FormCardPadding),
            verticalArrangement = Arrangement.spacedBy(FormCardGap),
        ) {
            FormSegmented(
                options = listOf(
                    UserDoughMode.DOUGH_MAKER to stringResource(R.string.new_recipe_dough_maker),
                    UserDoughMode.MY_OWN to stringResource(R.string.new_recipe_my_own),
                ),
                selected = dough.doughMode,
                onSelect = viewModel::setPizzaDoughMode,
                animationsEnabled = animationsEnabled,
            )
            if (dough.doughMode == UserDoughMode.DOUGH_MAKER) {
                FormStepperRow(
                    label = stringResource(R.string.new_recipe_pizzas),
                    valueText = dough.pizzas.luxDigits(),
                    canDecrease = dough.pizzas > 1,
                    canIncrease = dough.pizzas < 6,
                    onDecrease = { viewModel.setPizzaCount(dough.pizzas - 1) },
                    onIncrease = { viewModel.setPizzaCount(dough.pizzas + 1) },
                )
                FormStepperRow(
                    label = stringResource(R.string.new_recipe_size),
                    valueText = pizzaSizeText(context, dough.sizeInches, settings.lengthUnit),
                    canDecrease = dough.sizeInches > 10,
                    canIncrease = dough.sizeInches < 18,
                    onDecrease = { viewModel.setPizzaSize(dough.sizeInches - 1) },
                    onIncrease = { viewModel.setPizzaSize(dough.sizeInches + 1) },
                )
                FormSegmented(
                    options = listOf(
                        DoughStyle.THIN to stringResource(R.string.dough_style_thin),
                        DoughStyle.REGULAR to stringResource(R.string.dough_style_regular),
                        DoughStyle.THICK to stringResource(R.string.dough_style_thick),
                    ),
                    selected = dough.style,
                    onSelect = viewModel::setPizzaStyle,
                    animationsEnabled = animationsEnabled,
                )
                val ballSize = UserRecipeCalculator.ballWeightAtSize(dough.style, dough.sizeInches)
                Text(
                    text = ballsLineText(
                        count = dough.pizzas,
                        weightText = weightText(context, ballSize.toDouble(), settings.unitSystem),
                    ),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        letterSpacing = FormTextSpacing,
                    ),
                    color = colors.cardMuted,
                    modifier = Modifier.fillMaxWidth(),
                )
                CalculatedAmountRows(
                    rows = doughAmountRows(
                        context = context,
                        amounts = UserRecipeCalculator.pizzaDoughAmounts(
                            pizzas = dough.pizzas,
                            sizeInches = dough.sizeInches,
                            style = dough.style,
                        ),
                        unitSystem = settings.unitSystem,
                    ),
                )
            } else {
                AnimatedRowColumn(
                    items = dough.doughRows,
                    keyOf = { it.id },
                    animationsEnabled = animationsEnabled,
                ) { row ->
                    IngredientRow(
                        row = row,
                        placeholder = stringResource(R.string.new_recipe_ingredient_hint),
                        errorMessage = ingredientErrorMessage(
                            error = error,
                            section = FormSections.DOUGH,
                            rowId = row.id,
                        ),
                        onNameChange = { viewModel.setRowName(FormRowSection.PIZZA_DOUGH, row.id, it) },
                        onAmountChange = { viewModel.setRowAmount(FormRowSection.PIZZA_DOUGH, row.id, it) },
                        onCycleUnit = { viewModel.cycleRowUnit(FormRowSection.PIZZA_DOUGH, row.id) },
                        onRemove = { viewModel.removeRow(FormRowSection.PIZZA_DOUGH, row.id) },
                    )
                }
                DashedAddButton(
                    text = stringResource(R.string.new_recipe_add_ingredient),
                    onClick = { viewModel.addRow(FormRowSection.PIZZA_DOUGH) },
                )
            }
        }
    }
}

@Composable
private fun IngredientsCard(
    title: String,
    rows: List<IngredientRowDraft>,
    section: FormRowSection,
    errorSection: String,
    addLabel: String,
    error: FormError?,
    animationsEnabled: Boolean,
    viewModel: NewRecipeViewModel,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    FormSectionTitle(title)
    FormCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FormCardPadding),
            verticalArrangement = Arrangement.spacedBy(FormCardGap),
        ) {
            AnimatedRowColumn(
                items = rows,
                keyOf = { it.id },
                animationsEnabled = animationsEnabled,
            ) { row ->
                IngredientRow(
                    row = row,
                    placeholder = stringResource(R.string.new_recipe_ingredient_hint),
                    errorMessage = ingredientErrorMessage(
                        error = error,
                        section = errorSection,
                        rowId = row.id,
                    ),
                    onNameChange = { viewModel.setRowName(section, row.id, it) },
                    onAmountChange = { viewModel.setRowAmount(section, row.id, it) },
                    onCycleUnit = { viewModel.cycleRowUnit(section, row.id) },
                    onRemove = { viewModel.removeRow(section, row.id) },
                )
            }
            DashedAddButton(
                text = addLabel,
                onClick = { viewModel.addRow(section) },
            )
            extraContent?.invoke(this)
        }
    }
}

@Composable
private fun InstructionsSection(
    form: RecipeFormData,
    error: FormError?,
    animationsEnabled: Boolean,
    viewModel: NewRecipeViewModel,
) {
    FormSectionTitle(stringResource(R.string.new_recipe_instructions))
    FormCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FormCardPadding),
            verticalArrangement = Arrangement.spacedBy(FormCardGap),
        ) {
            AnimatedRowColumn(
                items = form.steps,
                keyOf = { it.id },
                animationsEnabled = animationsEnabled,
                gap = 12.dp,
            ) { step ->
                val index = form.steps.indexOfFirst { it.id == step.id }.coerceAtLeast(0)
                Column(modifier = Modifier.fillMaxWidth()) {
                    StepItem(
                        index = index,
                        step = step,
                        errorMessage = stepErrorMessage(error = error, stepId = step.id),
                        onTextChange = { viewModel.setStepText(step.id, it) },
                        onTimerChange = { viewModel.setStepTimer(step.id, it) },
                        onRemove = { viewModel.removeStep(step.id) },
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FormDivider()
                }
            }
            DashedAddButton(
                text = stringResource(R.string.new_recipe_add_step),
                onClick = viewModel::addStep,
            )
        }
    }
}

@Composable
private fun TipsSection(form: RecipeFormData, viewModel: NewRecipeViewModel) {
    FormSectionTitle(stringResource(R.string.new_recipe_tips))
    FormCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FormCardPadding),
        ) {
            FormTextField(
                value = form.tips,
                onValueChange = viewModel::setTips,
                placeholder = stringResource(R.string.new_recipe_your_tips),
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                height = 72.dp,
            )
        }
    }
}

@Composable
private fun BakingSection(
    oven: OvenSettings,
    onTemp: (Int) -> Unit,
    onPreheat: (Int) -> Unit,
    onSurface: (OvenSurface) -> Unit,
    animationsEnabled: Boolean,
) {
    FormSectionTitle(stringResource(R.string.new_recipe_baking))
    FormCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FormCardPadding),
            verticalArrangement = Arrangement.spacedBy(FormCardGap),
        ) {
            OvenControls(
                oven = oven,
                onTemp = onTemp,
                onPreheat = onPreheat,
                onSurface = onSurface,
                animationsEnabled = animationsEnabled,
            )
        }
    }
}

@Composable
private fun OvenControls(
    oven: OvenSettings,
    onTemp: (Int) -> Unit,
    onPreheat: (Int) -> Unit,
    onSurface: (OvenSurface) -> Unit,
    animationsEnabled: Boolean,
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    FormStepperRow(
        label = stringResource(R.string.new_recipe_oven),
        valueText = ovenTempText(context, oven.tempC, settings.temperatureSystem),
        canDecrease = oven.tempC > 150,
        canIncrease = oven.tempC < 550,
        onDecrease = { onTemp(oven.tempC - 10) },
        onIncrease = { onTemp(oven.tempC + 10) },
    )
    FormStepperRow(
        label = stringResource(R.string.new_recipe_preheat),
        valueText = stringResource(R.string.new_recipe_minutes, oven.preheatMinutes),
        canDecrease = oven.preheatMinutes > 0,
        canIncrease = oven.preheatMinutes < 90,
        onDecrease = { onPreheat(oven.preheatMinutes - 5) },
        onIncrease = { onPreheat(oven.preheatMinutes + 5) },
    )
    FormSegmented(
        options = listOf(
            OvenSurface.STONE to stringResource(R.string.new_recipe_surface_stone),
            OvenSurface.STEEL to stringResource(R.string.new_recipe_surface_steel),
            OvenSurface.PAN to stringResource(R.string.new_recipe_surface_pan),
        ),
        selected = oven.surface,
        onSelect = onSurface,
        animationsEnabled = animationsEnabled,
    )
}

// ---- Drink and bakery sections ----

@Composable
private fun FormLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall.copy(
            fontSize = 22.sp,
            lineHeight = 26.sp,
            letterSpacing = FormTextSpacing,
        ),
        color = LuxTheme.colors.cardContent,
        maxLines = 1,
    )
}

@Composable
private fun DrinkSection(
    form: RecipeFormData,
    viewModel: NewRecipeViewModel,
    animationsEnabled: Boolean,
) {
    val drink = form.drink
    FormSectionTitle(stringResource(R.string.new_recipe_drink_details))
    FormCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FormCardPadding),
            verticalArrangement = Arrangement.spacedBy(FormCardGap),
        ) {
            FormLabel(stringResource(R.string.new_recipe_category))
            FormChoiceGrid(
                options = DrinkCategory.entries.map { category ->
                    category to drinkCategoryLabel(category)
                },
                selected = drink.category,
                columns = 2,
                onSelect = viewModel::setDrinkCategory,
                animationsEnabled = animationsEnabled,
            )
            FormCheckboxRow(
                label = stringResource(R.string.new_recipe_contains_alcohol),
                checked = drink.alcoholic,
                onCheckedChange = viewModel::setDrinkAlcoholic,
                animationsEnabled = animationsEnabled,
            )
            if (drink.alcoholic) {
                FormTextField(
                    value = localizeDigits(drink.strengthPercent),
                    onValueChange = viewModel::setDrinkStrength,
                    placeholder = stringResource(R.string.new_recipe_strength_hint),
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            FormStepperRow(
                label = stringResource(R.string.new_recipe_glasses),
                valueText = drink.glasses.luxDigits(),
                canDecrease = drink.glasses > 1,
                canIncrease = drink.glasses < 12,
                onDecrease = { viewModel.setDrinkGlasses(drink.glasses - 1) },
                onIncrease = { viewModel.setDrinkGlasses(drink.glasses + 1) },
            )
            FormLabel(stringResource(R.string.new_recipe_method))
            FormChoiceGrid(
                options = DrinkMethod.entries.map { method ->
                    method to drinkMethodLabel(method)
                },
                selected = drink.method,
                columns = 2,
                onSelect = viewModel::setDrinkMethod,
                animationsEnabled = animationsEnabled,
            )
            FormTextField(
                value = drink.glassType,
                onValueChange = viewModel::setDrinkGlassType,
                placeholder = stringResource(R.string.new_recipe_glass_type_hint),
                modifier = Modifier.fillMaxWidth(),
            )
            FormTextField(
                value = drink.garnish,
                onValueChange = viewModel::setDrinkGarnish,
                placeholder = stringResource(R.string.new_recipe_garnish_hint),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun BakerySection(
    form: RecipeFormData,
    viewModel: NewRecipeViewModel,
    animationsEnabled: Boolean,
) {
    val bakery = form.bakery
    FormSectionTitle(stringResource(R.string.new_recipe_bakery_details))
    FormCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FormCardPadding),
            verticalArrangement = Arrangement.spacedBy(FormCardGap),
        ) {
            FormLabel(stringResource(R.string.new_recipe_category))
            FormChoiceGrid(
                options = BakeryCategory.entries.map { category ->
                    category to bakeryCategoryLabel(category)
                },
                selected = bakery.category,
                columns = 2,
                onSelect = viewModel::setBakeryCategory,
                animationsEnabled = animationsEnabled,
            )
            FormLabel(stringResource(R.string.new_recipe_scale_by))
            FormSegmented(
                options = listOf(
                    BakeryScaleMode.PAN_SIZE to stringResource(R.string.new_recipe_pan_size),
                    BakeryScaleMode.PIECES to stringResource(R.string.new_recipe_pieces),
                ),
                selected = bakery.scaleMode,
                onSelect = viewModel::setBakeryScaleMode,
                animationsEnabled = animationsEnabled,
            )
            if (bakery.scaleMode == BakeryScaleMode.PAN_SIZE) {
                FormStepperRow(
                    label = stringResource(R.string.new_recipe_pan_size),
                    valueText = stringResource(R.string.new_recipe_value_cm, bakery.panSizeCm),
                    canDecrease = bakery.panSizeCm > 14,
                    canIncrease = bakery.panSizeCm < 32,
                    onDecrease = { viewModel.setBakeryPanSize(bakery.panSizeCm - 1) },
                    onIncrease = { viewModel.setBakeryPanSize(bakery.panSizeCm + 1) },
                )
            } else {
                FormStepperRow(
                    label = stringResource(R.string.new_recipe_pieces),
                    valueText = bakery.pieces.luxDigits(),
                    canDecrease = bakery.pieces > 1,
                    canIncrease = bakery.pieces < 48,
                    onDecrease = { viewModel.setBakeryPieces(bakery.pieces - 1) },
                    onIncrease = { viewModel.setBakeryPieces(bakery.pieces + 1) },
                )
            }
            FormLabel(stringResource(R.string.new_recipe_rise_cool))
            FormSegmented(
                options = listOf(
                    BakeryTimeKind.RISE to stringResource(R.string.new_recipe_rise),
                    BakeryTimeKind.COOL to stringResource(R.string.new_recipe_cool),
                ),
                selected = bakery.timeKind,
                onSelect = viewModel::setBakeryTimeKind,
                animationsEnabled = animationsEnabled,
            )
            FormStepperRow(
                label = stringResource(R.string.new_recipe_rise_cool_time),
                valueText = stringResource(R.string.new_recipe_minutes, bakery.timeMinutes),
                canDecrease = bakery.timeMinutes > 0,
                canIncrease = bakery.timeMinutes < 1440,
                onDecrease = { viewModel.setBakeryTimeMinutes(bakery.timeMinutes - 5) },
                onIncrease = { viewModel.setBakeryTimeMinutes(bakery.timeMinutes + 5) },
            )
            FormStepperRow(
                label = stringResource(R.string.new_recipe_oven),
                valueText = stringResource(R.string.dough_temp_celsius, bakery.oven.tempC),
                canDecrease = bakery.oven.tempC > 100,
                canIncrease = bakery.oven.tempC < 300,
                onDecrease = { viewModel.setBakeryOvenTemp(bakery.oven.tempC - 5) },
                onIncrease = { viewModel.setBakeryOvenTemp(bakery.oven.tempC + 5) },
            )
            FormStepperRow(
                label = stringResource(R.string.new_recipe_preheat),
                valueText = stringResource(R.string.new_recipe_minutes, bakery.oven.preheatMinutes),
                canDecrease = bakery.oven.preheatMinutes > 0,
                canIncrease = bakery.oven.preheatMinutes < 90,
                onDecrease = { viewModel.setBakeryOvenPreheat(bakery.oven.preheatMinutes - 5) },
                onIncrease = { viewModel.setBakeryOvenPreheat(bakery.oven.preheatMinutes + 5) },
            )
            FormTextField(
                value = bakery.shelf,
                onValueChange = viewModel::setBakeryShelf,
                placeholder = stringResource(R.string.new_recipe_shelf_hint),
                modifier = Modifier.fillMaxWidth(),
            )
            FormTextField(
                value = bakery.storage,
                onValueChange = viewModel::setBakeryStorage,
                placeholder = stringResource(R.string.new_recipe_storage_hint),
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                height = 72.dp,
            )
        }
    }
}

// ---- Food sections ----

@Composable
private fun MealSection(
    form: RecipeFormData,
    viewModel: NewRecipeViewModel,
    animationsEnabled: Boolean,
) {
    val food = form.food
    FormSectionTitle(stringResource(R.string.new_recipe_meal))
    FormCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FormCardPadding),
            verticalArrangement = Arrangement.spacedBy(FormCardGap),
        ) {
            FormChoiceGrid(
                options = RecipeMeal.entries
                    .filter { it != RecipeMeal.DRINK || food.meal == RecipeMeal.DRINK }
                    .map { meal -> meal to mealLabel(meal) },
                selected = food.meal,
                columns = 3,
                onSelect = viewModel::setMeal,
                animationsEnabled = animationsEnabled,
            )
            FormStepperRow(
                label = stringResource(R.string.new_recipe_servings),
                valueText = food.servings.luxDigits(),
                canDecrease = food.servings > 1,
                canIncrease = food.servings < 20,
                onDecrease = { viewModel.setServings(food.servings - 1) },
                onIncrease = { viewModel.setServings(food.servings + 1) },
            )
        }
    }
}

@Composable
private fun FoodAddDoughCard(
    form: RecipeFormData,
    error: FormError?,
    viewModel: NewRecipeViewModel,
    animationsEnabled: Boolean,
) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val food = form.food
    ExtrasCheckboxCard(
        title = stringResource(R.string.new_recipe_add_dough),
        subtitle = stringResource(R.string.new_recipe_add_dough_sub),
        checked = food.addDough,
        onCheckedChange = { viewModel.toggleAddDough() },
        animationsEnabled = animationsEnabled,
    ) {
        FormSegmented(
            options = listOf(
                UserDoughMode.DOUGH_MAKER to stringResource(R.string.new_recipe_dough_maker),
                UserDoughMode.MY_OWN to stringResource(R.string.new_recipe_my_own),
            ),
            selected = food.doughMode,
            onSelect = viewModel::setFoodDoughMode,
            animationsEnabled = animationsEnabled,
        )
        if (food.doughMode == UserDoughMode.DOUGH_MAKER) {
            FormStepperRow(
                label = stringResource(R.string.new_recipe_dough_balls),
                valueText = food.doughBalls.luxDigits(),
                canDecrease = food.doughBalls > 1,
                canIncrease = food.doughBalls < 12,
                onDecrease = { viewModel.setFoodDoughBalls(food.doughBalls - 1) },
                onIncrease = { viewModel.setFoodDoughBalls(food.doughBalls + 1) },
            )
            FormStepperRow(
                label = stringResource(R.string.new_recipe_ball_weight),
                valueText = weightText(context, food.ballWeightG.toDouble(), settings.unitSystem),
                canDecrease = food.ballWeightG > 50,
                canIncrease = food.ballWeightG < 900,
                onDecrease = { viewModel.setFoodBallWeight(food.ballWeightG - 10) },
                onIncrease = { viewModel.setFoodBallWeight(food.ballWeightG + 10) },
            )
            CalculatedAmountRows(
                rows = doughAmountRows(
                    context = context,
                    amounts = UserRecipeCalculator.foodDoughAmounts(
                        balls = food.doughBalls,
                        ballWeightG = food.ballWeightG,
                    ),
                    unitSystem = settings.unitSystem,
                ),
            )
        } else {
            AnimatedRowColumn(
                items = food.doughRows,
                keyOf = { it.id },
                animationsEnabled = animationsEnabled,
            ) { row ->
                IngredientRow(
                    row = row,
                    placeholder = stringResource(R.string.new_recipe_ingredient_hint),
                    errorMessage = ingredientErrorMessage(
                        error = error,
                        section = FormSections.EXTRAS_DOUGH,
                        rowId = row.id,
                    ),
                    onNameChange = { viewModel.setRowName(FormRowSection.FOOD_DOUGH, row.id, it) },
                    onAmountChange = { viewModel.setRowAmount(FormRowSection.FOOD_DOUGH, row.id, it) },
                    onCycleUnit = { viewModel.cycleRowUnit(FormRowSection.FOOD_DOUGH, row.id) },
                    onRemove = { viewModel.removeRow(FormRowSection.FOOD_DOUGH, row.id) },
                )
            }
            DashedAddButton(
                text = stringResource(R.string.new_recipe_add_ingredient),
                onClick = { viewModel.addRow(FormRowSection.FOOD_DOUGH) },
            )
        }
    }
}

// ---- Dough type sections ----

@Composable
private fun MakesSection(form: RecipeFormData, viewModel: NewRecipeViewModel) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val dough = form.dough
    FormSectionTitle(stringResource(R.string.new_recipe_makes))
    FormCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FormCardPadding),
            verticalArrangement = Arrangement.spacedBy(FormCardGap),
        ) {
            FormStepperRow(
                label = stringResource(R.string.new_recipe_dough_balls),
                valueText = dough.balls.luxDigits(),
                canDecrease = dough.balls > 1,
                canIncrease = dough.balls < 12,
                onDecrease = { viewModel.setDoughBalls(dough.balls - 1) },
                onIncrease = { viewModel.setDoughBalls(dough.balls + 1) },
            )
            FormStepperRow(
                label = stringResource(R.string.new_recipe_ball_weight),
                valueText = weightText(context, dough.ballWeightG.toDouble(), settings.unitSystem),
                canDecrease = dough.ballWeightG > 150,
                canIncrease = dough.ballWeightG < 900,
                onDecrease = { viewModel.setDoughBallWeight(dough.ballWeightG - 10) },
                onIncrease = { viewModel.setDoughBallWeight(dough.ballWeightG + 10) },
            )
        }
    }
}

// ---- Ingredient type sections ----

@Composable
private fun IngredientMakesSection(form: RecipeFormData, viewModel: NewRecipeViewModel) {
    val context = LocalContext.current
    val settings = LocalAppSettings.current
    val ingredient = form.ingredient
    FormSectionTitle(stringResource(R.string.new_recipe_makes))
    FormCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FormCardPadding),
            verticalArrangement = Arrangement.spacedBy(FormCardGap),
        ) {
            FormStepperRow(
                label = stringResource(R.string.new_recipe_amount),
                valueText = weightText(context, ingredient.amountG.toDouble(), settings.unitSystem),
                canDecrease = ingredient.amountG > 50,
                canIncrease = ingredient.amountG < 5000,
                onDecrease = { viewModel.setIngredientAmount(ingredient.amountG - 50) },
                onIncrease = { viewModel.setIngredientAmount(ingredient.amountG + 50) },
            )
        }
    }
}

@Composable
private fun StorageSection(form: RecipeFormData, viewModel: NewRecipeViewModel) {
    FormSectionTitle(stringResource(R.string.new_recipe_storage))
    FormCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FormCardPadding),
        ) {
            FormTextField(
                value = form.ingredient.storage,
                onValueChange = viewModel::setStorage,
                placeholder = stringResource(R.string.new_recipe_storage_hint),
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                height = 72.dp,
            )
        }
    }
}

// ---- Formatting and error helpers ----

@Composable
private fun ingredientErrorMessage(error: FormError?, section: String, rowId: Long): String? =
    if (error?.kind == FormErrorKind.INGREDIENT &&
        error.section == section &&
        error.rowId == rowId
    ) {
        stringResource(R.string.new_recipe_error_ingredient)
    } else {
        null
    }

@Composable
private fun stepErrorMessage(error: FormError?, stepId: Long): String? =
    if (error?.kind == FormErrorKind.STEP &&
        error.section == FormSections.INSTRUCTIONS &&
        error.rowId == stepId
    ) {
        stringResource(R.string.new_recipe_error_step)
    } else {
        null
    }

private fun draftLines(rows: List<IngredientRowDraft>): List<RecipeIngredientLine> =
    rows.map { row ->
        RecipeIngredientLine(
            name = row.name,
            amount = row.amount.toDoubleOrNull() ?: 0.0,
            unit = row.unit,
        )
    }

@Composable
private fun doughAmountRows(
    context: Context,
    amounts: List<DoughAmount>,
    unitSystem: UnitSystem,
): List<Pair<String, String>> {
    val names = mapOf(
        DoughAmountKey.FLOUR to stringResource(R.string.dough_ingredient_flour),
        DoughAmountKey.WATER to stringResource(R.string.dough_ingredient_water),
        DoughAmountKey.YEAST to stringResource(R.string.dough_ingredient_yeast),
        DoughAmountKey.SALT to stringResource(R.string.dough_ingredient_salt),
        DoughAmountKey.SUGAR to stringResource(R.string.dough_ingredient_sugar),
        DoughAmountKey.OLIVE_OIL to stringResource(R.string.dough_ingredient_olive_oil),
    )
    return amounts.map { amount ->
        (names[amount.key].orEmpty()) to weightText(context, amount.grams, unitSystem)
    }
}

private fun weightText(context: Context, grams: Double, unitSystem: UnitSystem): String =
    RecipeFormat.gramsText(context, grams, unitSystem).uppercase()

private fun pizzaSizeText(context: Context, inches: Int, lengthUnit: LengthUnit): String =
    if (lengthUnit == LengthUnit.CENTIMETERS) {
        context.getString(
            R.string.new_recipe_value_cm,
            DoughUnits.inchesToCentimeters(inches).roundToInt(),
        )
    } else {
        context.getString(R.string.new_recipe_value_in, inches)
    }

private fun ovenTempText(context: Context, tempC: Int, temperatureSystem: UnitSystem): String =
    if (temperatureSystem == UnitSystem.IMPERIAL) {
        context.getString(
            R.string.dough_temp_fahrenheit,
            RecipeFormat.celsiusToFahrenheit(tempC.toDouble()),
        )
    } else {
        context.getString(R.string.dough_temp_celsius, tempC)
    }
