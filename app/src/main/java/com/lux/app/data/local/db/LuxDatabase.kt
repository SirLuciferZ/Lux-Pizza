package com.lux.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        RecipeEntity::class,
        SectionEntity::class,
        RecipeSectionEntity::class,
        CategoryEntity::class,
        BookmarkItemEntity::class,
        CategoryItemEntity::class,
        ViewedRecipeEntity::class,
        SavedDoughRecipeEntity::class,
        DoughHistoryEntity::class,
        DoughTimerEntity::class,
    ],
    version = 7,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class LuxDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun sectionDao(): SectionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun bookmarkItemDao(): BookmarkItemDao
    abstract fun categoryItemDao(): CategoryItemDao
    abstract fun viewedRecipeDao(): ViewedRecipeDao
    abstract fun doughDao(): DoughDao
}
