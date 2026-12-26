package com.lux.app.domain.model

fun Recipe.isAlcoholic(): Boolean {
    val isDrink = kind == RecipeKind.DRINK || userRecipe?.type == UserRecipeType.DRINK
    if (!isDrink) return false
    return drink?.alcoholic == true || userRecipe?.drink?.alcoholic == true
}

fun AppSettings.isAlcoholVisible(recipe: Recipe): Boolean =
    !recipe.isAlcoholic() || (showAlcoholicDrinks && alcoholAgeAnswer != AlcoholAgeAnswer.NO)

fun AppSettings.isSavedItemVisible(item: SavedItem): Boolean = when (val content = item.content) {
    is SavedItemContent.RecipeItem -> isAlcoholVisible(content.recipe)
    else -> true
}
