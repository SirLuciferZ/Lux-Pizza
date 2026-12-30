package com.lux.app.domain.model

import kotlinx.serialization.Serializable

/** Rows of the recipe name popup's translation card, in the order they are shown. */
enum class RecipeNameLanguage(val key: String) {
    ITALIAN("it"),
    PERSIAN("fa"),
    ARABIC("ar"),
    SPANISH("es"),
    FRENCH("fr"),
}

data class LocalizedRecipeName(
    val language: RecipeNameLanguage,
    val name: String,
)

/** Origin and the five names of one preloaded recipe, shown in the recipe name popup. */
data class RecipeNameInfo(
    val country: String,
    val countryPersian: String,
    val flag: String,
    val names: List<LocalizedRecipeName>,
)

@Serializable
data class RecipeNameEntry(
    val country: String,
    val it: String,
    val fa: String,
    val ar: String,
    val es: String,
    val fr: String,
)

@Serializable
data class RecipeCountryEntry(
    val fa: String,
    val code: String,
)

/** `assets/translations/recipe_names.json`: country names in Persian + ISO code, and per recipe names. */
@Serializable
data class RecipeNamesFile(
    val countries: Map<String, RecipeCountryEntry> = emptyMap(),
    val recipes: Map<String, RecipeNameEntry> = emptyMap(),
) {
    /** Null for user recipes and unknown ids: the popup then shows only the name and description. */
    fun info(recipeId: String): RecipeNameInfo? {
        val entry = recipes[recipeId] ?: return null
        val country = countries[entry.country]
        return RecipeNameInfo(
            country = entry.country,
            countryPersian = country?.fa ?: entry.country,
            flag = flagEmoji(country?.code),
            names = listOf(
                LocalizedRecipeName(RecipeNameLanguage.ITALIAN, entry.it),
                LocalizedRecipeName(RecipeNameLanguage.PERSIAN, entry.fa),
                LocalizedRecipeName(RecipeNameLanguage.ARABIC, entry.ar),
                LocalizedRecipeName(RecipeNameLanguage.SPANISH, entry.es),
                LocalizedRecipeName(RecipeNameLanguage.FRENCH, entry.fr),
            ),
        )
    }
}

/** Flag emoji of a two-letter ISO country code (regional indicator symbols); blank for anything else. */
fun flagEmoji(code: String?): String {
    if (code == null || code.length != 2 || code.any { it !in 'A'..'Z' }) return ""
    val base = 0x1F1E6 - 'A'.code
    return String(Character.toChars(base + code[0].code)) + String(Character.toChars(base + code[1].code))
}
