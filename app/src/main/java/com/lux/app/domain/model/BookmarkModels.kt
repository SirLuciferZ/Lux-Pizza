package com.lux.app.domain.model

import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughSnapshot
import com.lux.app.domain.dough.SavedDoughRecipe
import com.lux.app.domain.ingredient.MadeIngredientDefinition
import com.lux.app.domain.model.Lesson

/** A bookmarked item is a recipe, a saved dough configuration or a made ingredient. */
enum class SavedItemType { RECIPE, DOUGH, MADE_INGREDIENT, LESSON }

/** Points at one bookmarked item. Recipes use the recipe id, doughs the dough config key. */
data class SavedItemRef(val type: SavedItemType, val id: String) {
    companion object {
        fun recipe(recipeId: String): SavedItemRef = SavedItemRef(SavedItemType.RECIPE, recipeId)
        fun dough(configKey: String): SavedItemRef = SavedItemRef(SavedItemType.DOUGH, configKey)
        fun madeIngredient(ingredientId: String): SavedItemRef =
            SavedItemRef(SavedItemType.MADE_INGREDIENT, ingredientId)
        fun lesson(lessonId: String): SavedItemRef = SavedItemRef(SavedItemType.LESSON, lessonId)
    }
}

sealed interface SavedItemContent {
    data class RecipeItem(val recipe: Recipe) : SavedItemContent
    data class DoughItem(val dough: SavedDoughRecipe) : SavedItemContent
    data class MadeIngredientItem(val ingredient: MadeIngredientDefinition) : SavedItemContent
    data class LessonItem(val lesson: Lesson) : SavedItemContent
}

/** One row in ALL BOOKMARKS. [categoryIds] are the categories the item is assigned to. */
data class SavedItem(
    val ref: SavedItemRef,
    val savedAt: Long,
    val categoryIds: Set<String>,
    val content: SavedItemContent,
)

/** A user category or the built-in "Pizza Dough" category. [pictureUri] is a file path in app storage. */
data class Category(
    val id: String,
    val name: String,
    val pictureUri: String?,
    val isBuiltIn: Boolean,
    val lastUsedAt: Long,
    val createdAt: Long,
) {
    val isPizzaDough: Boolean get() = id == PIZZA_DOUGH_ID
}

/** Id of the built-in category. Doughs always stay in it. */
const val PIZZA_DOUGH_ID = "pizza_dough"
const val PIZZA_DOUGH_NAME = "Pizza Dough"
const val CATEGORY_NAME_MAX_LENGTH = 30

/** A dough configuration for saving. It may not have a saved row yet, for example in Dough Maker. */
data class DoughDraft(
    val config: DoughConfig,
    val snapshot: DoughSnapshot,
    val savedAt: Long = 0L,
)

/** One link between a category and a bookmarked item. Kept for merge undo. */
data class CategoryLink(
    val categoryId: String,
    val type: SavedItemType,
    val itemId: String,
    val addedAt: Long,
)

/** Plain copy of a saved dough row, used to restore it on UNDO. */
data class DoughSaveRow(
    val configKey: String,
    val recipeId: String,
    val count: Int,
    val sizeInches: Int,
    val style: String,
    val hydrationTenths: Int,
    val snapshotJson: String,
    val savedAt: Long,
)

/** Plain copy of a bookmark row, used to restore it on UNDO. */
data class BookmarkRow(
    val type: SavedItemType,
    val itemId: String,
    val createdAt: Long,
)

data class CategoryLastUsed(val categoryId: String, val lastUsedAt: Long)

/**
 * Everything that defines the saved state of one item. [undo] puts the item back exactly as it was:
 * bookmark, saved dough row, category links, and when each category was last used.
 */
data class ItemSaveSnapshot(
    val ref: SavedItemRef,
    val doughRow: DoughSaveRow?,
    val bookmark: BookmarkRow?,
    val links: List<CategoryLink>,
    val categoryLastUsed: List<CategoryLastUsed>,
)

/** Result of a save tap or of the category picker Done button. */
data class SaveToggleResult(
    val snapshot: ItemSaveSnapshot,
    val wasSaved: Boolean,
    val nowSaved: Boolean,
)

/** Result of creating or renaming a category. */
sealed interface CategoryResult {
    data class Success(val category: Category) : CategoryResult
    data object BlankName : CategoryResult
    data object NameTooLong : CategoryResult
    data object DuplicateName : CategoryResult
    data object NotFound : CategoryResult
    data object BuiltInLocked : CategoryResult
}

/** Everything needed to reverse a merge. */
data class CategoryMergeUndo(
    val source: Category,
    val survivorBefore: Category,
    val sourceLinks: List<CategoryLink>,
    val survivorLinksBefore: List<CategoryLink>,
)

/** One saved item together with the result of a category action, for snackbars. */
data class CategoryMergeOutcome(
    val sourceName: String,
    val survivorName: String,
    val undo: CategoryMergeUndo,
)
