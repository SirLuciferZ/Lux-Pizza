package com.lux.app.feature.section

import androidx.annotation.StringRes
import com.lux.app.R
import com.lux.app.domain.model.BakeryCategory
import com.lux.app.domain.model.DrinkCategory
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeSectionIds
import com.lux.app.domain.model.isAlcoholic

data class SectionFilterOption(
    val id: String,
    @StringRes val labelRes: Int,
)

/** Filter chips shown on the full DRINKS and BAKERY pages. Other sections have no chips. */
object SectionFilters {
    const val ALL = "all"
    private const val COCKTAIL = "cocktail"
    private const val MILKSHAKE = "milkshake"
    private const val SMOOTHIE = "smoothie"
    private const val OTHER = "other"
    private const val ALCOHOLIC = "alcoholic"
    private const val NON_ALCOHOLIC = "non_alcoholic"
    private const val CAKE = "cake"
    private const val BREAD = "bread"
    private const val PASTRY = "pastry"
    private const val COOKIES = "cookies"

    fun optionsFor(sectionId: String?): List<SectionFilterOption> = when (sectionId) {
        RecipeSectionIds.DRINKS -> listOf(
            SectionFilterOption(ALL, R.string.section_filter_all),
            SectionFilterOption(COCKTAIL, R.string.section_filter_cocktail),
            SectionFilterOption(MILKSHAKE, R.string.section_filter_milkshake),
            SectionFilterOption(SMOOTHIE, R.string.section_filter_smoothie),
            SectionFilterOption(OTHER, R.string.section_filter_other),
            SectionFilterOption(ALCOHOLIC, R.string.section_filter_alcoholic),
            SectionFilterOption(NON_ALCOHOLIC, R.string.section_filter_non_alcoholic),
        )
        RecipeSectionIds.BAKERY -> listOf(
            SectionFilterOption(ALL, R.string.section_filter_all),
            SectionFilterOption(CAKE, R.string.section_filter_cake),
            SectionFilterOption(BREAD, R.string.section_filter_bread),
            SectionFilterOption(PASTRY, R.string.section_filter_pastry),
            SectionFilterOption(COOKIES, R.string.section_filter_cookies),
        )
        else -> emptyList()
    }

    fun matches(recipe: Recipe, sectionId: String?, filterId: String): Boolean {
        if (filterId == ALL) return true
        return when (sectionId) {
            RecipeSectionIds.DRINKS -> matchesDrink(recipe, filterId)
            RecipeSectionIds.BAKERY -> matchesBakery(recipe, filterId)
            else -> true
        }
    }

    private fun matchesDrink(recipe: Recipe, filterId: String): Boolean {
        val category = recipe.drink?.category ?: recipe.userRecipe?.drink?.category
        return when (filterId) {
            COCKTAIL -> category == DrinkCategory.COCKTAIL
            MILKSHAKE -> category == DrinkCategory.MILKSHAKE
            SMOOTHIE -> category == DrinkCategory.SMOOTHIE
            OTHER -> category == DrinkCategory.OTHER
            ALCOHOLIC -> recipe.isAlcoholic()
            NON_ALCOHOLIC -> !recipe.isAlcoholic()
            else -> true
        }
    }

    private fun matchesBakery(recipe: Recipe, filterId: String): Boolean {
        val category = recipe.bakery?.category ?: recipe.userRecipe?.bakery?.category
        return when (filterId) {
            CAKE -> category == BakeryCategory.CAKE
            BREAD -> category == BakeryCategory.BREAD
            PASTRY -> category == BakeryCategory.PASTRY
            COOKIES -> category == BakeryCategory.COOKIES
            else -> true
        }
    }
}
