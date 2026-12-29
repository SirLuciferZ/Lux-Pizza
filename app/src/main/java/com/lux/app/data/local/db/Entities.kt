package com.lux.app.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.SyncStatus

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String?,
    val imageRef: String,
    val heroImageRef: String?,
    val difficulty: Difficulty,
    val cookTimeMinutes: Int,
    val isPreloaded: Boolean,
    val isUserCreated: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val ownerId: String?,
    val syncStatus: SyncStatus,
    val revision: Long,
    val deletedAt: Long?,
    val sortOrder: Int,
    val heroRank: Int?,
    val doughJson: String,
    val pizzaJson: String,
    val tips: String? = null,
    val prepMinutes: Int? = null,
    val userRecipeJson: String? = null,
    @ColumnInfo(defaultValue = "PIZZA")
    val kind: RecipeKind = RecipeKind.PIZZA,
    val drinkJson: String? = null,
    val bakeryJson: String? = null,
    val dishJson: String? = null,
)

/** Light row used to tell which recipes changed without reading their payload columns. */
data class RecipeStamp(
    val id: String,
    val updatedAt: Long,
)

@Entity(tableName = "sections")
data class SectionEntity(
    @PrimaryKey val id: String,
    val titleKey: String?,
    val sortOrder: Int,
    val showOnHome: Boolean,
    val showOnRecipes: Boolean,
)

@Entity(
    tableName = "recipe_sections",
    primaryKeys = ["recipeId", "sectionId"],
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = SectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sectionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sectionId")],
)
data class RecipeSectionEntity(
    val recipeId: String,
    val sectionId: String,
)

/** Recipes the user opened. No foreign key: a removed recipe simply drops out of History. */
@Entity(tableName = "viewed_recipes")
data class ViewedRecipeEntity(
    @PrimaryKey val recipeId: String,
    val viewedAt: Long,
)
