package com.lux.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        RecipeEntity::class,
        SectionEntity::class,
        RecipeSectionEntity::class,
        BookmarkEntity::class,
        ViewedRecipeEntity::class,
        SavedDoughRecipeEntity::class,
        DoughHistoryEntity::class,
        DoughTimerEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class LuxDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun sectionDao(): SectionDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun viewedRecipeDao(): ViewedRecipeDao
    abstract fun doughDao(): DoughDao
}
