package com.lux.app.domain.dough

import com.lux.app.R

/**
 * The dough recipes, kept as data. Change a number or a string resource here to change the recipe.
 * Nothing in the calculator or the screen hard-codes these values.
 */
object DoughRecipeCatalog {

    private const val MINUTE = 60_000L
    private const val HOUR = 60 * MINUTE
    private const val DAY = 24 * HOUR

    val doughMaker: DoughRecipeDefinition = DoughRecipeDefinition(
        id = "dough_maker",
        nameRes = R.string.dough_recipe_name,
        imageRef = null,
        defaultHydrationTenths = 620,
        minHydrationTenths = 500,
        maxHydrationTenths = 900,
        styles = listOf(
            DoughStyleDef(
                style = DoughStyle.THIN,
                labelRes = R.string.dough_style_thin,
                baseFlourGrams = 727.0,
                baseBallGrams = 409.0,
            ),
            DoughStyleDef(
                style = DoughStyle.REGULAR,
                labelRes = R.string.dough_style_regular,
                baseFlourGrams = 853.0,
                baseBallGrams = 480.0,
            ),
            DoughStyleDef(
                style = DoughStyle.THICK,
                labelRes = R.string.dough_style_thick,
                baseFlourGrams = 1111.0,
                baseBallGrams = 626.0,
            ),
        ),
        ingredients = listOf(
            DoughIngredientDef(
                id = DoughIngredientId.FLOUR,
                nameRes = R.string.dough_ingredient_flour,
                subLabelRes = R.string.dough_ingredient_flour_sub,
            ),
            DoughIngredientDef(
                id = DoughIngredientId.WATER,
                nameRes = R.string.dough_ingredient_water,
                subLabelRes = R.string.dough_ingredient_water_sub,
                subLabelTempF = 60.0,
            ),
            DoughIngredientDef(
                id = DoughIngredientId.YEAST,
                nameRes = R.string.dough_ingredient_yeast,
                subLabelRes = R.string.dough_ingredient_yeast_sub,
            ),
            DoughIngredientDef(
                id = DoughIngredientId.SALT,
                nameRes = R.string.dough_ingredient_salt,
            ),
            DoughIngredientDef(
                id = DoughIngredientId.SUGAR,
                nameRes = R.string.dough_ingredient_sugar,
            ),
            DoughIngredientDef(
                id = DoughIngredientId.OLIVE_OIL,
                nameRes = R.string.dough_ingredient_olive_oil,
            ),
        ),
        steps = listOf(
            DoughStepDef(
                number = 1,
                textRes = R.string.dough_step_1,
                argKind = StepArgKind.WATER_TEMPERATURE,
                tempF = 60.0,
            ),
            DoughStepDef(
                number = 2,
                textRes = R.string.dough_step_2,
            ),
            DoughStepDef(
                number = 3,
                textRes = R.string.dough_step_3,
                timing = StepTiming.Fixed(seconds = 2 * 60),
                argKind = StepArgKind.FIXED_MINUTES,
            ),
            DoughStepDef(
                number = 4,
                textRes = R.string.dough_step_4,
            ),
            DoughStepDef(
                number = 5,
                textRes = R.string.dough_step_5,
                timing = StepTiming.Fixed(seconds = 10 * 60),
                argKind = StepArgKind.FIXED_MINUTES,
            ),
            DoughStepDef(
                number = 6,
                textRes = R.string.dough_step_6,
                timing = StepTiming.Range(
                    minMillis = 1 * HOUR,
                    defaultMillis = 2 * HOUR,
                    maxMillis = 3 * HOUR,
                    stepMillis = 15 * MINUTE,
                    unit = TimerUnit.HOURS,
                ),
                argKind = StepArgKind.RANGE_TEXT,
            ),
            DoughStepDef(
                number = 7,
                textRes = R.string.dough_step_7,
            ),
            DoughStepDef(
                number = 8,
                textRes = R.string.dough_step_8,
                timing = StepTiming.Range(
                    minMillis = 2 * DAY,
                    defaultMillis = 3 * DAY,
                    maxMillis = 4 * DAY,
                    stepMillis = DAY,
                    unit = TimerUnit.DAYS,
                ),
                argKind = StepArgKind.RANGE_TEXT_AND_IDEAL,
            ),
            DoughStepDef(
                number = 9,
                textRes = R.string.dough_step_9,
            ),
        ),
    )

    val current: DoughRecipeDefinition = doughMaker

    fun find(recipeId: String): DoughRecipeDefinition =
        if (recipeId == doughMaker.id) doughMaker else current

    fun step(recipe: DoughRecipeDefinition, stepNumber: Int): DoughStepDef? =
        recipe.steps.firstOrNull { it.number == stepNumber }

    /** The range or fixed timer duration used before the user changes anything. */
    fun defaultTimerMillis(step: DoughStepDef): Long? = when (val timing = step.timing) {
        StepTiming.None -> null
        is StepTiming.Fixed -> timing.seconds * 1000L
        is StepTiming.Range -> timing.defaultMillis
    }
}
