package com.lux.app.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Version 1 stored recipe groups as a `categories` text column on `recipes`.
 * Version 2 stores groups as real tables: `sections` plus `recipe_sections` links.
 *
 * This migration rebuilds `recipes` without `categories` and keeps all existing rows
 * and bookmarks. Sections and links are filled from the seed JSON on the next app start.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Bookmarks point at recipes with ON DELETE CASCADE. Drop the old child table first
        // and keep a copy, so rebuilding the parent table cannot remove bookmarks.
        db.execSQL(
            "CREATE TABLE `bookmarks_backup` (`recipeId` TEXT NOT NULL, `bookmarkedAt` INTEGER NOT NULL, PRIMARY KEY(`recipeId`))",
        )
        db.execSQL("INSERT INTO `bookmarks_backup` (`recipeId`, `bookmarkedAt`) SELECT `recipeId`, `bookmarkedAt` FROM `bookmarks`")
        db.execSQL("DROP TABLE `bookmarks`")

        db.execSQL(
            "CREATE TABLE `recipes_new` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `description` TEXT, " +
                "`imageRef` TEXT NOT NULL, `heroImageRef` TEXT, `difficulty` TEXT NOT NULL, " +
                "`cookTimeMinutes` INTEGER NOT NULL, `isPreloaded` INTEGER NOT NULL, `isUserCreated` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `ownerId` TEXT, `syncStatus` TEXT NOT NULL, " +
                "`revision` INTEGER NOT NULL, `deletedAt` INTEGER, `sortOrder` INTEGER NOT NULL, `heroRank` INTEGER, " +
                "`doughJson` TEXT NOT NULL, `pizzaJson` TEXT NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "INSERT INTO `recipes_new` (`id`, `name`, `description`, `imageRef`, `heroImageRef`, `difficulty`, " +
                "`cookTimeMinutes`, `isPreloaded`, `isUserCreated`, `createdAt`, `updatedAt`, `ownerId`, `syncStatus`, " +
                "`revision`, `deletedAt`, `sortOrder`, `heroRank`, `doughJson`, `pizzaJson`) " +
                "SELECT `id`, `name`, `description`, `imageRef`, `heroImageRef`, `difficulty`, `cookTimeMinutes`, " +
                "`isPreloaded`, `isUserCreated`, `createdAt`, `updatedAt`, `ownerId`, `syncStatus`, `revision`, " +
                "`deletedAt`, `sortOrder`, `heroRank`, `doughJson`, `pizzaJson` FROM `recipes`",
        )
        db.execSQL("DROP TABLE `recipes`")
        db.execSQL("ALTER TABLE `recipes_new` RENAME TO `recipes`")

        db.execSQL(
            "CREATE TABLE `bookmarks` (`recipeId` TEXT NOT NULL, `bookmarkedAt` INTEGER NOT NULL, PRIMARY KEY(`recipeId`), " +
                "FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL("INSERT INTO `bookmarks` (`recipeId`, `bookmarkedAt`) SELECT `recipeId`, `bookmarkedAt` FROM `bookmarks_backup`")
        db.execSQL("DROP TABLE `bookmarks_backup`")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `sections` (`id` TEXT NOT NULL, `titleKey` TEXT, `sortOrder` INTEGER NOT NULL, " +
                "`showOnHome` INTEGER NOT NULL, `showOnRecipes` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `recipe_sections` (`recipeId` TEXT NOT NULL, `sectionId` TEXT NOT NULL, " +
                "PRIMARY KEY(`recipeId`, `sectionId`), " +
                "FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`sectionId`) REFERENCES `sections`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recipe_sections_sectionId` ON `recipe_sections` (`sectionId`)")
    }
}

/**
 * Version 3 adds `viewed_recipes` for the History page. Existing recipes, sections and
 * bookmarks stay unchanged. History starts empty after the update.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `viewed_recipes` (`recipeId` TEXT NOT NULL, " +
                "`viewedAt` INTEGER NOT NULL, PRIMARY KEY(`recipeId`))",
        )
    }
}

/**
 * Version 4 adds saved dough recipes, dough history, and step timers.
 * Recipes, sections, bookmarks and viewed recipes stay unchanged.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `saved_dough_recipes` (`configKey` TEXT NOT NULL, " +
                "`recipeId` TEXT NOT NULL, `count` INTEGER NOT NULL, `sizeInches` INTEGER NOT NULL, " +
                "`style` TEXT NOT NULL, `hydrationTenths` INTEGER NOT NULL, `snapshotJson` TEXT NOT NULL, " +
                "`savedAt` INTEGER NOT NULL, PRIMARY KEY(`configKey`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `dough_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`configKey` TEXT NOT NULL, `recipeId` TEXT NOT NULL, `count` INTEGER NOT NULL, " +
                "`sizeInches` INTEGER NOT NULL, `style` TEXT NOT NULL, `hydrationTenths` INTEGER NOT NULL, " +
                "`snapshotJson` TEXT NOT NULL, `recordedAt` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `dough_timers` (`stepNumber` INTEGER NOT NULL, " +
                "`durationMs` INTEGER NOT NULL, `remainingMs` INTEGER NOT NULL, `endAtMillis` INTEGER, " +
                "`phase` TEXT NOT NULL, `ringStartedAtMillis` INTEGER, PRIMARY KEY(`stepNumber`))",
        )
    }
}
