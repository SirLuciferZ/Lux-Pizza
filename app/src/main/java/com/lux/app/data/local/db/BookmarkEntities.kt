package com.lux.app.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A category tile. The built-in "Pizza Dough" category has [isBuiltIn] = 1 and id "pizza_dough".
 * [pictureUri] is a file path in app storage, or null to use the first saved item's photo.
 * [lastUsedAt] is 0 until the category is used, and is updated when it is saved to, opened,
 * created, or chosen in the picker.
 */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val pictureUri: String?,
    val isBuiltIn: Boolean,
    val lastUsedAt: Long,
    val createdAt: Long,
)

/** Every bookmarked recipe and dough. [itemType] is RECIPE or DOUGH; dough ids are config keys. */
@Entity(tableName = "bookmark_items", primaryKeys = ["itemType", "itemId"])
data class BookmarkItemEntity(
    val itemType: String,
    val itemId: String,
    val createdAt: Long,
)

/** Many-to-many link between categories and bookmarked items. */
@Entity(
    tableName = "category_items",
    primaryKeys = ["categoryId", "itemType", "itemId"],
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("categoryId"),
        Index(value = ["itemType", "itemId"]),
    ],
)
data class CategoryItemEntity(
    val categoryId: String,
    val itemType: String,
    val itemId: String,
    val addedAt: Long,
)

/** Number of saved items in one category. */
data class CategoryCount(
    val categoryId: String,
    val count: Int,
)
