package com.lux.app.domain.ingredient

import androidx.annotation.StringRes
import com.lux.app.R
import com.lux.app.domain.model.Difficulty

/** Units for made-ingredient amounts. Grams follow the app unit setting; liters and ml convert too. */
enum class MadeIngredientUnit { GRAM, LITER, MILLILITER }

data class MadeIngredientItem(
    @StringRes val nameRes: Int,
    /** Amount for the default batch size, in [unit]. */
    val baseAmount: Double,
    val unit: MadeIngredientUnit,
)

data class MadeIngredientStep(@StringRes val textRes: Int)

/** One made-ingredient page, kept as data. All text lives in strings.xml. */
data class MadeIngredientDefinition(
    val id: String,
    @StringRes val nameRes: Int,
    @StringRes val descriptionRes: Int,
    /** Any Coil model string: asset URI, file path or URL. */
    val imageRef: String?,
    val difficulty: Difficulty,
    val prepMinutes: Int,
    val cookMinutes: Int,
    val amountMinGrams: Int,
    val amountMaxGrams: Int,
    val amountStepGrams: Int,
    val defaultAmountGrams: Int,
    val ingredients: List<MadeIngredientItem>,
    val steps: List<MadeIngredientStep>,
    @StringRes val storageRes: Int,
    @StringRes val tipsRes: Int,
    /** Recipes with these ids are listed first under USED IN. */
    val preferredRecipeIds: List<String> = emptyList(),
) {
    /** Slider positions: 0 is [amountMinGrams], the last is [amountMaxGrams]. */
    val sliderSteps: Int
        get() = ((amountMaxGrams - amountMinGrams) / amountStepGrams).coerceAtLeast(1)

    fun gramsForSlider(position: Int): Int =
        amountMinGrams + position.coerceIn(0, sliderSteps) * amountStepGrams

    fun sliderPositionFor(grams: Int): Int =
        ((grams - amountMinGrams) / amountStepGrams).coerceIn(0, sliderSteps)

    /** Amount of one ingredient at [amountGrams], scaled from the default batch. */
    fun scaledAmount(item: MadeIngredientItem, amountGrams: Int): Double =
        item.baseAmount * amountGrams / defaultAmountGrams.toDouble()
}

object MadeIngredientCatalog {
    private const val MOZZARELLA_IMAGE = "file:///android_asset/images/fresh_mozzarella.jpg"

    val mozzarella = MadeIngredientDefinition(
        id = RAW_ID,
        nameRes = R.string.ingredient_mozzarella_name,
        descriptionRes = R.string.ingredient_mozzarella_description,
        imageRef = MOZZARELLA_IMAGE,
        difficulty = Difficulty.NORMAL,
        prepMinutes = 15,
        cookMinutes = 45,
        amountMinGrams = 100,
        amountMaxGrams = 2000,
        amountStepGrams = 50,
        defaultAmountGrams = 450,
        ingredients = listOf(
            MadeIngredientItem(R.string.ingredient_mozzarella_whole_milk, 4.0, MadeIngredientUnit.LITER),
            MadeIngredientItem(R.string.ingredient_mozzarella_citric_acid, 7.0, MadeIngredientUnit.GRAM),
            MadeIngredientItem(R.string.ingredient_mozzarella_rennet, 1.25, MadeIngredientUnit.MILLILITER),
            MadeIngredientItem(R.string.ingredient_mozzarella_salt, 10.0, MadeIngredientUnit.GRAM),
        ),
        steps = listOf(
            MadeIngredientStep(R.string.ingredient_mozzarella_step_1),
            MadeIngredientStep(R.string.ingredient_mozzarella_step_2),
            MadeIngredientStep(R.string.ingredient_mozzarella_step_3),
            MadeIngredientStep(R.string.ingredient_mozzarella_step_4),
            MadeIngredientStep(R.string.ingredient_mozzarella_step_5),
        ),
        storageRes = R.string.ingredient_mozzarella_storage,
        tipsRes = R.string.ingredient_mozzarella_tips,
        preferredRecipeIds = listOf("spicy-margherita"),
    )

    val all: List<MadeIngredientDefinition> = listOf(mozzarella)

    fun find(id: String): MadeIngredientDefinition? = all.firstOrNull { it.id == id }

    /**
     * The made ingredient that a recipe ingredient name points at, or null.
     * "Mozzarella" and its Italian name "fior di latte" open the Fresh Mozzarella page.
     */
    fun forIngredientName(name: String): MadeIngredientDefinition? {
        val normalized = name.lowercase()
        return if (
            normalized.contains("mozzarella") || normalized.contains("fior di latte")
        ) {
            mozzarella
        } else {
            null
        }
    }

    private const val RAW_ID = "fresh-mozzarella"
}
