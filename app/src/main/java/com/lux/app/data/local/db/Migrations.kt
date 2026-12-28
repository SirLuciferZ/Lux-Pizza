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
 * Version 5 adds categories, bookmarks of recipes and doughs, and category-item links.
 *
 * Old recipe bookmarks become ALL BOOKMARKS entries with no category.
 * Old saved doughs become bookmarks of type DOUGH and join the built-in "Pizza Dough" category.
 * The old `bookmarks` table is replaced by `bookmark_items`.
 */
/**
 * Version 10 removes the made-ingredient bookmarks and category links. Existing recipes,
 * doughs and lessons stay unchanged.
 */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DELETE FROM `bookmark_items` WHERE `itemType` = 'MADE_INGREDIENT'")
        db.execSQL("DELETE FROM `category_items` WHERE `itemType` = 'MADE_INGREDIENT'")
    }
}

/**
 * Version 9 adds dish recipes (Dessert, Starter, Side dish). Existing recipes stay unchanged.
 */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `recipes` ADD COLUMN `dishJson` TEXT")
    }
}

/**
 * Version 8 adds drink and bakery recipes. Existing recipes stay PIZZA.
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `recipes` ADD COLUMN `kind` TEXT NOT NULL DEFAULT 'PIZZA'")
        db.execSQL("ALTER TABLE `recipes` ADD COLUMN `drinkJson` TEXT")
        db.execSQL("ALTER TABLE `recipes` ADD COLUMN `bakeryJson` TEXT")
    }
}

/**
 * Version 7 adds the user-recipe JSON column. Preloaded recipes keep it empty.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `recipes` ADD COLUMN `userRecipeJson` TEXT")
    }
}

/**
 * Version 6 adds the recipe tip line and the explicit prep minutes.
 * Existing recipes start with no tip and a calculated prep time.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `recipes` ADD COLUMN `tips` TEXT")
        db.execSQL("ALTER TABLE `recipes` ADD COLUMN `prepMinutes` INTEGER")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `categories` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`pictureUri` TEXT, `isBuiltIn` INTEGER NOT NULL, `lastUsedAt` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `bookmark_items` (`itemType` TEXT NOT NULL, " +
                "`itemId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`itemType`, `itemId`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `category_items` (`categoryId` TEXT NOT NULL, " +
                "`itemType` TEXT NOT NULL, `itemId` TEXT NOT NULL, `addedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`categoryId`, `itemType`, `itemId`), " +
                "FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_category_items_categoryId` ON `category_items` (`categoryId`)")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_category_items_itemType_itemId` ON `category_items` (`itemType`, `itemId`)",
        )
        db.execSQL(
            "INSERT OR IGNORE INTO `categories` (`id`, `name`, `pictureUri`, `isBuiltIn`, `lastUsedAt`, `createdAt`) " +
                "VALUES ('pizza_dough', 'Pizza Dough', NULL, 1, 0, 0)",
        )
        db.execSQL(
            "INSERT OR IGNORE INTO `bookmark_items` (`itemType`, `itemId`, `createdAt`) " +
                "SELECT 'RECIPE', `recipeId`, `bookmarkedAt` FROM `bookmarks`",
        )
        db.execSQL(
            "INSERT OR IGNORE INTO `bookmark_items` (`itemType`, `itemId`, `createdAt`) " +
                "SELECT 'DOUGH', `configKey`, `savedAt` FROM `saved_dough_recipes`",
        )
        db.execSQL(
            "INSERT OR IGNORE INTO `category_items` (`categoryId`, `itemType`, `itemId`, `addedAt`) " +
                "SELECT 'pizza_dough', 'DOUGH', `configKey`, `savedAt` FROM `saved_dough_recipes`",
        )
        db.execSQL("DROP TABLE IF EXISTS `bookmarks`")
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
