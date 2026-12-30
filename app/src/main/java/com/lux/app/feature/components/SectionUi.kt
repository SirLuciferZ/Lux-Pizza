package com.lux.app.feature.components

import android.annotation.SuppressLint
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.lux.app.core.locale.LocalLuxLanguage
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.SectionWithRecipes
import java.util.Locale

/** One row of recipes on Home or the Recipes tab. */
data class RecipeSectionUi(
    val id: String,
    val titleKey: String?,
    val recipes: List<Recipe>,
)

fun SectionWithRecipes.toRowUi(): RecipeSectionUi = RecipeSectionUi(
    id = section.id,
    titleKey = section.titleKey,
    recipes = recipes,
)

/**
 * Section title from data. The JSON gives a string resource name in `titleKey`.
 * If that string does not exist (and `section_<id>` does not exist), the title is
 * built from the id, for example `easy_options` becomes "Easy Options".
 * So a new section needs only a JSON change.
 */
@Composable
fun rememberSectionTitle(id: String, titleKey: String?): String {
    val context = LocalContext.current
    val language = LocalLuxLanguage.current
    return remember(id, titleKey, language) {
        resolveSectionTitle(context.resources, context.packageName, id, titleKey)
    }
}

@SuppressLint("DiscouragedApi")
private fun resolveSectionTitle(
    resources: Resources,
    packageName: String,
    id: String,
    titleKey: String?,
): String {
    val candidates = listOfNotNull(
        titleKey?.takeIf { it.isNotBlank() },
        "section_$id",
    ).distinct()
    for (key in candidates) {
        val resId = resources.getIdentifier(key, "string", packageName)
        if (resId != 0) return resources.getString(resId)
    }
    return prettifySectionId(id)
}

fun prettifySectionId(id: String): String =
    id.split('_', '-', ' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part ->
            part.replaceFirstChar { char ->
                if (char.isLowerCase()) char.titlecase(Locale.getDefault()) else char.toString()
            }
        }
        .ifBlank { id }
