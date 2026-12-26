package com.lux.app.feature.newrecipe

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.data.repository.RecipeImageStore
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.model.BakeInstruction
import com.lux.app.domain.model.BakeryCategory
import com.lux.app.domain.model.BakeryIngredient
import com.lux.app.domain.model.BakeryOven
import com.lux.app.domain.model.BakeryRecipe
import com.lux.app.domain.model.BakeryScaleMode
import com.lux.app.domain.model.BakeryTimeKind
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.DrinkCategory
import com.lux.app.domain.model.DrinkIngredient
import com.lux.app.domain.model.DrinkMethod
import com.lux.app.domain.model.DrinkRecipe
import com.lux.app.domain.model.DoughFormula
import com.lux.app.domain.model.DoughRecipe
import com.lux.app.domain.model.DoughThickness
import com.lux.app.domain.model.ExtraIngredient
import com.lux.app.domain.model.FlourPart
import com.lux.app.domain.model.OvenSettings
import com.lux.app.domain.model.OvenSurface
import com.lux.app.domain.model.PizzaRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeIngredientUnit
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.RecipeMeal
import com.lux.app.domain.model.RecipeSectionIds
import com.lux.app.domain.model.RecipeStep
import com.lux.app.domain.model.SyncStatus
import com.lux.app.domain.model.UserDoughMode
import com.lux.app.domain.model.UserRecipeType
import com.lux.app.domain.repository.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScrollRequest(
    val id: Long,
    val section: String,
)

data class NewRecipeUiState(
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val isEdit: Boolean = false,
    val form: RecipeFormData,
    val initialSnapshot: FormSnapshot,
    val originalPhoto: String? = null,
    val hasChanges: Boolean = false,
    val error: FormError? = null,
    val scrollRequest: ScrollRequest? = null,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val savedRecipeId: String? = null,
)

@HiltViewModel
class NewRecipeViewModel @Inject constructor(
    private val repository: RecipeRepository,
    private val imageStore: RecipeImageStore,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val ids = FormIds()
    private val recipeId: String? = savedStateHandle.get<String>("recipeId")
        ?.takeIf { it.isNotBlank() }
    private var existingRecipe: Recipe? = null
    private var scrollCounter = 0L

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<NewRecipeUiState> = _uiState.asStateFlow()

    init {
        if (recipeId != null) {
            viewModelScope.launch {
                val recipe = runCatching { repository.getRecipe(recipeId) }.getOrNull()
                if (recipe?.userRecipe != null) {
                    existingRecipe = recipe
                    val form = formFromUserRecipe(recipe, ids)
                    _uiState.value = NewRecipeUiState(
                        isLoading = false,
                        isEdit = true,
                        form = form,
                        initialSnapshot = form.toSnapshot(),
                        originalPhoto = form.photo,
                    )
                } else {
                    _uiState.update { it.copy(isLoading = false, loadFailed = true) }
                }
            }
        }
    }

    private fun createInitialState(): NewRecipeUiState {
        val form = newRecipeForm(ids)
        val loading = recipeId != null
        return NewRecipeUiState(
            isLoading = loading,
            isEdit = recipeId != null,
            form = form,
            initialSnapshot = form.toSnapshot(),
        )
    }

    private fun updateForm(transform: (RecipeFormData) -> RecipeFormData) {
        _uiState.update { state ->
            if (state.isLoading || state.saving || state.savedRecipeId != null) return@update state
            val next = transform(state.form)
            val nextError = if (state.error != null) RecipeFormValidator.validate(next) else null
            state.copy(
                form = next,
                error = nextError,
                hasChanges = next.toSnapshot() != state.initialSnapshot,
                saveFailed = false,
            )
        }
    }

    // ---- Shared fields ----

    fun setType(type: UserRecipeType) = updateForm { it.copy(type = type) }

    fun setName(value: String) = updateForm { it.copy(name = value.take(NAME_MAX)) }

    fun setDescription(value: String) = updateForm { it.copy(description = value.take(DESCRIPTION_MAX)) }

    fun setDifficulty(stars: Int) = updateForm { it.copy(difficultyStars = stars.coerceIn(1, 3)) }

    fun setPrepMinutes(minutes: Int) = updateForm { it.copy(prepMinutes = minutes.coerceIn(0, 600)) }

    fun setSecondMinutes(minutes: Int) = updateForm { it.copy(secondMinutes = minutes.coerceIn(0, 600)) }

    fun setTips(value: String) = updateForm { it.copy(tips = value.take(TIPS_MAX)) }

    fun setPhoto(path: String?) = updateForm { it.copy(photo = path) }

    // ---- Steps ----

    fun addStep() = updateForm { form ->
        form.copy(steps = form.steps + ids.step())
    }

    fun removeStep(id: Long) = updateForm { form ->
        form.copy(steps = form.steps.filterNot { it.id == id })
    }

    fun setStepText(id: Long, text: String) = updateForm { form ->
        form.copy(
            steps = form.steps.map { step ->
                if (step.id == id) step.copy(text = text.take(STEP_MAX)) else step
            },
        )
    }

    fun setStepTimer(id: Long, raw: String) = updateForm { form ->
        val digits = raw.filter { it.isDigit() }.take(3)
        val clamped = digits.toIntOrNull()?.let { value ->
            if (value > TIMER_MAX_MINUTES) TIMER_MAX_MINUTES.toString() else value.toString()
        }.orEmpty()
        form.copy(
            steps = form.steps.map { step ->
                if (step.id == id) step.copy(timerMinutes = clamped) else step
            },
        )
    }

    // ---- Ingredient rows ----

    fun addRow(section: FormRowSection) = updateForm { form ->
        val unit = defaultUnitFor(section)
        form.withRows(section, form.rowsOf(section) + ids.row(unit = unit))
    }

    fun removeRow(section: FormRowSection, id: Long) = updateForm { form ->
        form.withRows(section, form.rowsOf(section).filterNot { it.id == id })
    }

    fun setRowName(section: FormRowSection, id: Long, name: String) = updateRow(section, id) {
        it.copy(name = name.take(ROW_NAME_MAX))
    }

    fun setRowAmount(section: FormRowSection, id: Long, raw: String) = updateRow(section, id) { row ->
        row.copy(amount = filterAmount(raw))
    }

    fun cycleRowUnit(section: FormRowSection, id: Long) = updateRow(section, id) { row ->
        row.copy(unit = nextUnit(section, row.unit))
    }

    private fun updateRow(
        section: FormRowSection,
        id: Long,
        transform: (IngredientRowDraft) -> IngredientRowDraft,
    ) = updateForm { form ->
        form.withRows(
            section,
            form.rowsOf(section).map { row -> if (row.id == id) transform(row) else row },
        )
    }

    private fun filterAmount(raw: String): String {
        val builder = StringBuilder()
        var dot = false
        for (char in raw) {
            if (char.isDigit()) {
                builder.append(char)
            } else if (char == '.' && !dot) {
                dot = true
                builder.append(char)
            }
            if (builder.length >= 7) break
        }
        val text = builder.toString()
        return if (text.startsWith(".")) "0$text" else text
    }

    private fun defaultUnitFor(section: FormRowSection): RecipeIngredientUnit = when (section) {
        FormRowSection.FOOD_INGREDIENTS -> {
            val rows = _uiState.value.form.food.ingredients
            if (rows.isEmpty()) RecipeIngredientUnit.GRAM
            else if (rows.last().unit == RecipeIngredientUnit.GRAM) {
                RecipeIngredientUnit.PIECE
            } else {
                RecipeIngredientUnit.GRAM
            }
        }
        FormRowSection.DRINK_INGREDIENTS -> RecipeIngredientUnit.MILLILITER
        FormRowSection.BAKERY_INGREDIENTS -> RecipeIngredientUnit.GRAM
        else -> RecipeIngredientUnit.GRAM
    }

    private fun nextUnit(section: FormRowSection, unit: RecipeIngredientUnit): RecipeIngredientUnit {
        val order = if (
            section == FormRowSection.DRINK_INGREDIENTS ||
            section == FormRowSection.BAKERY_INGREDIENTS
        ) {
            listOf(
                RecipeIngredientUnit.GRAM,
                RecipeIngredientUnit.MILLILITER,
                RecipeIngredientUnit.LITER,
                RecipeIngredientUnit.TEASPOON,
                RecipeIngredientUnit.PIECE,
                RecipeIngredientUnit.OUNCE,
            )
        } else {
            listOf(
                RecipeIngredientUnit.GRAM,
                RecipeIngredientUnit.MILLILITER,
                RecipeIngredientUnit.LITER,
                RecipeIngredientUnit.TEASPOON,
                RecipeIngredientUnit.PIECE,
            )
        }
        val index = order.indexOf(unit).takeIf { it >= 0 } ?: 0
        return order[(index + 1) % order.size]
    }

    // ---- Pizza ----

    fun setPizzaDoughMode(mode: UserDoughMode) = updateForm {
        it.copy(pizza = it.pizza.copy(doughMode = mode))
    }

    fun setPizzaCount(count: Int) = updateForm {
        it.copy(pizza = it.pizza.copy(pizzas = count.coerceIn(1, 6)))
    }

    fun setPizzaSize(sizeInches: Int) = updateForm {
        it.copy(pizza = it.pizza.copy(sizeInches = sizeInches.coerceIn(10, 18)))
    }

    fun setPizzaStyle(style: DoughStyle) = updateForm {
        it.copy(pizza = it.pizza.copy(style = style))
    }

    fun setPizzaOvenTemp(tempC: Int) = updateForm {
        it.copy(pizza = it.pizza.copy(oven = it.pizza.oven.copy(tempC = tempC.coerceIn(150, 550))))
    }

    fun setPizzaOvenPreheat(minutes: Int) = updateForm {
        it.copy(pizza = it.pizza.copy(oven = it.pizza.oven.copy(preheatMinutes = minutes.coerceIn(0, 90))))
    }

    fun setPizzaOvenSurface(surface: OvenSurface) = updateForm {
        it.copy(pizza = it.pizza.copy(oven = it.pizza.oven.copy(surface = surface)))
    }

    // ---- Food ----

    fun setMeal(meal: RecipeMeal) = updateForm { it.copy(food = it.food.copy(meal = meal)) }

    fun setServings(servings: Int) = updateForm {
        it.copy(food = it.food.copy(servings = servings.coerceIn(1, 20)))
    }

    fun toggleAddDough() = updateForm { it.copy(food = it.food.copy(addDough = !it.food.addDough)) }

    fun setFoodDoughMode(mode: UserDoughMode) = updateForm {
        it.copy(food = it.food.copy(doughMode = mode))
    }

    fun setFoodDoughBalls(balls: Int) = updateForm {
        it.copy(food = it.food.copy(doughBalls = balls.coerceIn(1, 12)))
    }

    fun setFoodBallWeight(grams: Int) = updateForm { form ->
        val stepped = grams.coerceIn(50, 900)
        form.copy(food = form.food.copy(ballWeightG = stepped))
    }

    fun toggleFoodAddOven() = updateForm {
        it.copy(food = it.food.copy(addOven = !it.food.addOven))
    }

    fun setFoodOvenTemp(tempC: Int) = updateForm {
        it.copy(food = it.food.copy(oven = it.food.oven.copy(tempC = tempC.coerceIn(150, 550))))
    }

    fun setFoodOvenPreheat(minutes: Int) = updateForm {
        it.copy(food = it.food.copy(oven = it.food.oven.copy(preheatMinutes = minutes.coerceIn(0, 90))))
    }

    fun setFoodOvenSurface(surface: OvenSurface) = updateForm {
        it.copy(food = it.food.copy(oven = it.food.oven.copy(surface = surface)))
    }

    // ---- Dough type ----

    fun setDoughBalls(balls: Int) = updateForm {
        it.copy(dough = it.dough.copy(balls = balls.coerceIn(1, 12)))
    }

    fun setDoughBallWeight(grams: Int) = updateForm {
        it.copy(dough = it.dough.copy(ballWeightG = grams.coerceIn(150, 900)))
    }

    fun toggleDoughOven() = updateForm {
        it.copy(dough = it.dough.copy(addOven = !it.dough.addOven))
    }

    fun setDoughOvenTemp(tempC: Int) = updateForm {
        it.copy(dough = it.dough.copy(oven = it.dough.oven.copy(tempC = tempC.coerceIn(150, 550))))
    }

    fun setDoughOvenPreheat(minutes: Int) = updateForm {
        it.copy(dough = it.dough.copy(oven = it.dough.oven.copy(preheatMinutes = minutes.coerceIn(0, 90))))
    }

    fun setDoughOvenSurface(surface: OvenSurface) = updateForm {
        it.copy(dough = it.dough.copy(oven = it.dough.oven.copy(surface = surface)))
    }

    // ---- Ingredient type ----

    fun setIngredientAmount(grams: Int) = updateForm {
        it.copy(ingredient = it.ingredient.copy(amountG = grams.coerceIn(50, 5000)))
    }

    fun setStorage(value: String) = updateForm {
        it.copy(ingredient = it.ingredient.copy(storage = value.take(STORAGE_MAX)))
    }

    // ---- Drink ----

    fun setDrinkCategory(category: DrinkCategory) = updateForm {
        it.copy(drink = it.drink.copy(category = category))
    }

    fun setDrinkAlcoholic(enabled: Boolean) = updateForm {
        it.copy(
            drink = it.drink.copy(
                alcoholic = enabled,
                strengthPercent = if (enabled) it.drink.strengthPercent else "",
            ),
        )
    }

    fun setDrinkStrength(raw: String) = updateForm { form ->
        val digits = raw.filter { it.isDigit() }.take(3)
        val clamped = digits.toIntOrNull()?.coerceIn(0, 100)?.toString().orEmpty()
        form.copy(drink = form.drink.copy(strengthPercent = clamped))
    }

    fun setDrinkGlasses(glasses: Int) = updateForm {
        it.copy(drink = it.drink.copy(glasses = glasses.coerceIn(1, 12)))
    }

    fun setDrinkMethod(method: DrinkMethod) = updateForm {
        it.copy(drink = it.drink.copy(method = method))
    }

    fun setDrinkGlassType(value: String) = updateForm {
        it.copy(drink = it.drink.copy(glassType = value.take(GLASS_TYPE_MAX)))
    }

    fun setDrinkGarnish(value: String) = updateForm {
        it.copy(drink = it.drink.copy(garnish = value.take(GARNISH_MAX)))
    }

    // ---- Bakery ----

    fun setBakeryCategory(category: BakeryCategory) = updateForm {
        it.copy(bakery = it.bakery.copy(category = category))
    }

    fun setBakeryScaleMode(mode: BakeryScaleMode) = updateForm {
        it.copy(bakery = it.bakery.copy(scaleMode = mode))
    }

    fun setBakeryPanSize(cm: Int) = updateForm {
        it.copy(bakery = it.bakery.copy(panSizeCm = cm.coerceIn(14, 32)))
    }

    fun setBakeryPieces(pieces: Int) = updateForm {
        it.copy(bakery = it.bakery.copy(pieces = pieces.coerceIn(1, 48)))
    }

    fun setBakeryTimeKind(kind: BakeryTimeKind) = updateForm {
        it.copy(bakery = it.bakery.copy(timeKind = kind))
    }

    fun setBakeryTimeMinutes(minutes: Int) = updateForm {
        it.copy(bakery = it.bakery.copy(timeMinutes = minutes.coerceIn(0, 1440)))
    }

    fun setBakeryOvenTemp(tempC: Int) = updateForm {
        it.copy(bakery = it.bakery.copy(oven = it.bakery.oven.copy(tempC = tempC.coerceIn(100, 300))))
    }

    fun setBakeryOvenPreheat(minutes: Int) = updateForm {
        it.copy(
            bakery = it.bakery.copy(
                oven = it.bakery.oven.copy(preheatMinutes = minutes.coerceIn(0, 90)),
            ),
        )
    }

    fun setBakeryShelf(value: String) = updateForm {
        it.copy(bakery = it.bakery.copy(shelf = value.take(SHELF_MAX)))
    }

    fun setBakeryStorage(value: String) = updateForm {
        it.copy(bakery = it.bakery.copy(storage = value.take(STORAGE_MAX)))
    }

    // ---- Save ----

    fun trySave() {
        val state = _uiState.value
        if (state.isLoading || state.saving || state.savedRecipeId != null) return
        val error = RecipeFormValidator.validate(state.form)
        if (error != null) {
            _uiState.update {
                it.copy(
                    error = error,
                    scrollRequest = ScrollRequest(++scrollCounter, error.section),
                    saveFailed = false,
                )
            }
            return
        }
        _uiState.update { it.copy(error = null, saving = true, saveFailed = false) }
        viewModelScope.launch {
            val form = _uiState.value.form
            val existing = existingRecipe
            val originalPhoto = _uiState.value.originalPhoto
            val photoPath = if (form.photo != originalPhoto) {
                if (originalPhoto != null) imageStore.delete(originalPhoto)
                imageStore.import(form.photo)
            } else {
                originalPhoto
            }
            val now = System.currentTimeMillis()
            val id = recipeId ?: "user_${UUID.randomUUID()}"
            val recipe = buildRecipe(id, form, existing, photoPath, now)
            val saved = runCatching { repository.saveRecipe(recipe) }.isSuccess
            _uiState.update { current ->
                current.copy(
                    saving = false,
                    saveFailed = !saved,
                    savedRecipeId = if (saved) id else null,
                )
            }
        }
    }

    private fun buildRecipe(
        id: String,
        form: RecipeFormData,
        existing: Recipe?,
        photoPath: String?,
        now: Long,
    ): Recipe {
        val prep = form.prepMinutes
        val second = if (form.type == UserRecipeType.DRINK) 0 else form.secondMinutes
        val oven = when (form.type) {
            UserRecipeType.PIZZA -> form.pizza.oven
            UserRecipeType.FOOD -> form.food.oven
            UserRecipeType.DOUGH -> form.dough.oven
            UserRecipeType.INGREDIENT -> OvenSettings()
            UserRecipeType.DRINK -> OvenSettings()
            UserRecipeType.BAKERY -> form.bakery.oven
        }
        val kind = when (form.type) {
            UserRecipeType.DRINK -> RecipeKind.DRINK
            UserRecipeType.BAKERY -> RecipeKind.BAKERY
            else -> RecipeKind.PIZZA
        }
        val surfaceName = oven.surface.name.lowercase()
            .replaceFirstChar { it.uppercase() }
        val sectionIds = when (kind) {
            RecipeKind.DRINK -> existing?.sectionIds.orEmpty() + RecipeSectionIds.DRINKS
            RecipeKind.BAKERY -> existing?.sectionIds.orEmpty() + RecipeSectionIds.BAKERY
            else -> existing?.sectionIds ?: emptySet()
        }
        return Recipe(
            id = id,
            kind = kind,
            name = form.name.trim(),
            description = form.description.trim().takeIf { it.isNotEmpty() },
            imageRef = photoPath.orEmpty(),
            heroImageRef = photoPath,
            difficulty = Difficulty.entries.firstOrNull { it.stars == form.difficultyStars }
                ?: Difficulty.EASY,
            cookTimeMinutes = prep + second,
            sectionIds = sectionIds,
            dough = if (kind == RecipeKind.PIZZA) {
                DoughRecipe(
                    formula = DoughFormula(
                        flours = listOf(FlourPart(name = "Flour")),
                        waterBakerPercent = 62.0,
                        saltBakerPercent = 2.5,
                        yeastBakerPercent = 0.4,
                        extras = listOf(
                            ExtraIngredient(name = "Sugar", bakerPercent = 2.0),
                            ExtraIngredient(name = "Olive oil", bakerPercent = 3.3),
                        ),
                    ),
                    thickness = DoughThickness.REGULAR,
                )
            } else {
                null
            },
            pizza = if (kind == RecipeKind.PIZZA) {
                PizzaRecipe(
                    baking = BakeInstruction(
                        surface = surfaceName,
                        preheatTempC = oven.tempC,
                        bakeTempC = oven.tempC,
                        bakeSeconds = second * 60,
                        preheatMinutes = oven.preheatMinutes,
                        bakeMinutes = second,
                    ),
                )
            } else {
                null
            },
            drink = if (kind == RecipeKind.DRINK) buildDrinkRecipe(form) else null,
            bakery = if (kind == RecipeKind.BAKERY) buildBakeryRecipe(form) else null,
            isPreloaded = false,
            isUserCreated = true,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            ownerId = null,
            syncStatus = SyncStatus.LOCAL_ONLY,
            revision = (existing?.revision ?: 0L) + 1L,
            deletedAt = null,
            sortOrder = existing?.sortOrder ?: 0,
            heroRank = null,
            prepMinutes = prep,
            tips = form.tips.trim().takeIf { it.isNotEmpty() },
            userRecipe = form.toUserRecipeData(),
        )
    }

    private fun buildDrinkRecipe(form: RecipeFormData): DrinkRecipe {
        val drink = form.drink
        return DrinkRecipe(
            category = drink.category,
            alcoholic = drink.alcoholic,
            strengthPercent = if (drink.alcoholic) {
                drink.strengthPercent.toIntOrNull()?.coerceIn(0, 100)
            } else {
                null
            },
            prepMinutes = form.prepMinutes,
            glasses = drink.glasses,
            ingredients = drink.ingredients.map { row ->
                DrinkIngredient(
                    name = row.name.trim(),
                    amount = row.amount.toDoubleOrNull() ?: 0.0,
                    unit = row.unit,
                )
            },
            method = drink.method,
            glassType = drink.glassType.trim(),
            garnish = drink.garnish.trim(),
            steps = form.steps.mapIndexed { index, step ->
                RecipeStep(
                    order = index + 1,
                    text = step.text.trim(),
                    timerSeconds = step.timerMinutes.toIntOrNull()?.takeIf { it > 0 }?.times(60),
                )
            },
        )
    }

    private fun buildBakeryRecipe(form: RecipeFormData): BakeryRecipe {
        val bakery = form.bakery
        return BakeryRecipe(
            category = bakery.category,
            scaleMode = bakery.scaleMode,
            panSizeCm = if (bakery.scaleMode == BakeryScaleMode.PAN_SIZE) bakery.panSizeCm else null,
            pieces = if (bakery.scaleMode == BakeryScaleMode.PIECES) bakery.pieces else null,
            prepMinutes = form.prepMinutes,
            bakeMinutes = form.secondMinutes,
            timeKind = bakery.timeKind,
            timeMinutes = bakery.timeMinutes,
            ingredients = bakery.ingredients.map { row ->
                BakeryIngredient(
                    name = row.name.trim(),
                    amount = row.amount.toDoubleOrNull() ?: 0.0,
                    unit = row.unit,
                )
            },
            oven = BakeryOven(
                tempC = bakery.oven.tempC,
                preheatMinutes = bakery.oven.preheatMinutes,
                shelf = bakery.shelf.trim().ifEmpty { "middle shelf" },
            ),
            storage = bakery.storage.trim().takeIf { it.isNotEmpty() },
            steps = form.steps.mapIndexed { index, step ->
                RecipeStep(
                    order = index + 1,
                    text = step.text.trim(),
                    timerSeconds = step.timerMinutes.toIntOrNull()?.takeIf { it > 0 }?.times(60),
                )
            },
        )
    }

    private companion object {
        const val NAME_MAX = 80
        const val DESCRIPTION_MAX = 240
        const val TIPS_MAX = 600
        const val STEP_MAX = 600
        const val ROW_NAME_MAX = 60
        const val STORAGE_MAX = 600
        const val GLASS_TYPE_MAX = 60
        const val GARNISH_MAX = 60
        const val SHELF_MAX = 60
        const val TIMER_MAX_MINUTES = 600
    }
}
