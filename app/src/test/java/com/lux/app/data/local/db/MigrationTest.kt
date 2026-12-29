package com.lux.app.data.local.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.lux.app.domain.model.RecipeKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Room migration tests for the whole schema history (1 to 10), run on the JVM with Robolectric.
 *
 * Version 7, 8, 9 and 10 schemas are exported JSON under `app/schemas` and merged into debug assets.
 * Versions 1 and 4 were never exported, so their databases are created from the historical
 * DDL in `Migrations.kt` and then upgraded through the real migration objects and validated
 * against the exported version 10 schema.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], shadows = [ShadowSupportSqliteDriver::class])
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        LuxDatabase::class.java,
    )

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun migrate7To8_keepsExistingDataAndDefaultsToPizza() {
        val db = helper.createDatabase(DB_NAME, 7)
        db.execSQL(
            "INSERT INTO recipes (id, name, description, imageRef, heroImageRef, difficulty, cookTimeMinutes, " +
                "isPreloaded, isUserCreated, createdAt, updatedAt, ownerId, syncStatus, revision, deletedAt, " +
                "sortOrder, heroRank, doughJson, pizzaJson, tips, prepMinutes, userRecipeJson) VALUES " +
                "('margherita', 'MARGHERITA', NULL, 'img', NULL, 'EASY', 20, 1, 0, 1, 2, NULL, 'LOCAL_ONLY', 0, " +
                "NULL, 1, 1, '{}', '{}', NULL, NULL, NULL)",
        )
        db.execSQL(
            "INSERT INTO sections (id, titleKey, sortOrder, showOnHome, showOnRecipes) " +
                "VALUES ('recommended', 'section_recommended', 1, 0, 1)",
        )
        db.execSQL("INSERT INTO recipe_sections (recipeId, sectionId) VALUES ('margherita', 'recommended')")
        db.execSQL(
            "INSERT INTO categories (id, name, pictureUri, isBuiltIn, lastUsedAt, createdAt) " +
                "VALUES ('pizza_dough', 'Pizza Dough', NULL, 1, 0, 0)",
        )
        db.execSQL("INSERT INTO bookmark_items (itemType, itemId, createdAt) VALUES ('RECIPE', 'margherita', 10)")
        db.execSQL(
            "INSERT INTO category_items (categoryId, itemType, itemId, addedAt) " +
                "VALUES ('pizza_dough', 'RECIPE', 'margherita', 10)",
        )
        db.execSQL("INSERT INTO viewed_recipes (recipeId, viewedAt) VALUES ('margherita', 20)")
        db.execSQL(
            "INSERT INTO dough_history (configKey, recipeId, count, sizeInches, style, hydrationTenths, " +
                "snapshotJson, recordedAt) VALUES ('dough_maker|3|16|REGULAR|620', 'dough_maker', 3, 16, " +
                "'REGULAR', 620, '{}', 30)",
        )
        db.close()

        val migrated = helper.runMigrationsAndValidate(DB_NAME, 8, true, MIGRATION_7_8)

        assertEquals("MARGHERITA", migrated.stringValue("SELECT name FROM recipes WHERE id = 'margherita'"))
        assertEquals("PIZZA", migrated.stringValue("SELECT kind FROM recipes WHERE id = 'margherita'"))
        assertNull(migrated.stringValue("SELECT drinkJson FROM recipes WHERE id = 'margherita'"))
        assertNull(migrated.stringValue("SELECT bakeryJson FROM recipes WHERE id = 'margherita'"))
        assertEquals("{}", migrated.stringValue("SELECT doughJson FROM recipes WHERE id = 'margherita'"))
        assertEquals(
            "recommended",
            migrated.stringValue("SELECT sectionId FROM recipe_sections WHERE recipeId = 'margherita'"),
        )
        assertEquals(
            1,
            migrated.intValue(
                "SELECT COUNT(*) FROM bookmark_items WHERE itemType = 'RECIPE' AND itemId = 'margherita'",
            ),
        )
        assertEquals(
            1,
            migrated.intValue(
                "SELECT COUNT(*) FROM category_items WHERE categoryId = 'pizza_dough' " +
                    "AND itemType = 'RECIPE' AND itemId = 'margherita'",
            ),
        )
        assertEquals(1, migrated.intValue("SELECT COUNT(*) FROM viewed_recipes WHERE recipeId = 'margherita'"))
        assertEquals(
            1,
            migrated.intValue(
                "SELECT COUNT(*) FROM dough_history WHERE configKey = 'dough_maker|3|16|REGULAR|620'",
            ),
        )

        // New non-pizza rows can be stored in the added columns.
        migrated.execSQL(
            "INSERT INTO recipes (id, name, description, imageRef, heroImageRef, difficulty, cookTimeMinutes, " +
                "isPreloaded, isUserCreated, createdAt, updatedAt, ownerId, syncStatus, revision, deletedAt, " +
                "sortOrder, heroRank, doughJson, pizzaJson, kind, drinkJson, bakeryJson) VALUES " +
                "('classic_martini', 'CLASSIC MARTINI', NULL, 'placeholder://drink', 'placeholder://drink', " +
                "'EASY', 5, 1, 0, 1, 2, NULL, 'LOCAL_ONLY', 0, NULL, 1, NULL, '{}', '{}', 'DRINK', " +
                "'{\"category\":\"COCKTAIL\"}', NULL)",
        )
        assertEquals("DRINK", migrated.stringValue("SELECT kind FROM recipes WHERE id = 'classic_martini'"))
        assertEquals(
            "{\"category\":\"COCKTAIL\"}",
            migrated.stringValue("SELECT drinkJson FROM recipes WHERE id = 'classic_martini'"),
        )
        migrated.close()
    }

    @Test
    fun migrate8To9_addsDishJsonAndKeepsExistingData() {
        val db = helper.createDatabase(DB_NAME, 8)
        db.execSQL(
            "INSERT INTO recipes (id, name, description, imageRef, heroImageRef, difficulty, cookTimeMinutes, " +
                "isPreloaded, isUserCreated, createdAt, updatedAt, ownerId, syncStatus, revision, deletedAt, " +
                "sortOrder, heroRank, doughJson, pizzaJson, tips, prepMinutes, userRecipeJson, kind, drinkJson, " +
                "bakeryJson) VALUES " +
                "('classic_martini', 'CLASSIC MARTINI', NULL, 'placeholder://drink', 'placeholder://drink', " +
                "'EASY', 5, 1, 0, 1, 2, NULL, 'LOCAL_ONLY', 0, NULL, 1, NULL, '{}', '{}', NULL, NULL, NULL, " +
                "'DRINK', '{\"category\":\"COCKTAIL\"}', NULL)",
        )
        db.execSQL(
            "INSERT INTO sections (id, titleKey, sortOrder, showOnHome, showOnRecipes) " +
                "VALUES ('drinks', 'section_drinks', 5, 0, 1)",
        )
        db.execSQL("INSERT INTO recipe_sections (recipeId, sectionId) VALUES ('classic_martini', 'drinks')")
        db.close()

        val migrated = helper.runMigrationsAndValidate(DB_NAME, 9, true, MIGRATION_8_9)

        assertEquals("CLASSIC MARTINI", migrated.stringValue("SELECT name FROM recipes WHERE id = 'classic_martini'"))
        assertEquals("DRINK", migrated.stringValue("SELECT kind FROM recipes WHERE id = 'classic_martini'"))
        assertEquals(
            "{\"category\":\"COCKTAIL\"}",
            migrated.stringValue("SELECT drinkJson FROM recipes WHERE id = 'classic_martini'"),
        )
        assertNull(migrated.stringValue("SELECT dishJson FROM recipes WHERE id = 'classic_martini'"))
        assertEquals(
            "drinks",
            migrated.stringValue("SELECT sectionId FROM recipe_sections WHERE recipeId = 'classic_martini'"),
        )

        // Dish rows can be stored in the added column.
        migrated.execSQL(
            "INSERT INTO recipes (id, name, description, imageRef, heroImageRef, difficulty, cookTimeMinutes, " +
                "isPreloaded, isUserCreated, createdAt, updatedAt, ownerId, syncStatus, revision, deletedAt, " +
                "sortOrder, heroRank, doughJson, pizzaJson, kind, dishJson) VALUES " +
                "('chocolate_brownies', 'CHOCOLATE BROWNIES', NULL, 'placeholder://dessert', " +
                "'placeholder://dessert', 'NORMAL', 40, 1, 0, 1, 2, NULL, 'LOCAL_ONLY', 0, NULL, 1, NULL, '{}', " +
                "'{}', 'DESSERT', '{\"servings\":9}')",
        )
        assertEquals("DESSERT", migrated.stringValue("SELECT kind FROM recipes WHERE id = 'chocolate_brownies'"))
        assertEquals(
            "{\"servings\":9}",
            migrated.stringValue("SELECT dishJson FROM recipes WHERE id = 'chocolate_brownies'"),
        )
        migrated.close()
    }

    @Test
    fun migrate9To10_deletesMadeIngredientBookmarks() {
        val db = helper.createDatabase(DB_NAME, 9)
        db.execSQL(
            "INSERT INTO categories (id, name, pictureUri, isBuiltIn, lastUsedAt, createdAt) " +
                "VALUES ('pizza_dough', 'Pizza Dough', NULL, 1, 0, 0)",
        )
        db.execSQL("INSERT INTO bookmark_items (itemType, itemId, createdAt) VALUES ('RECIPE', 'margherita', 1)")
        db.execSQL("INSERT INTO bookmark_items (itemType, itemId, createdAt) VALUES ('MADE_INGREDIENT', 'fresh_mozzarella', 2)")
        db.execSQL("INSERT INTO bookmark_items (itemType, itemId, createdAt) VALUES ('DOUGH', 'dough_maker|3|16|REGULAR|620', 3)")
        db.execSQL("INSERT INTO bookmark_items (itemType, itemId, createdAt) VALUES ('LESSON', 'lesson_dough_basics', 4)")
        db.execSQL("INSERT INTO category_items (categoryId, itemType, itemId, addedAt) VALUES ('pizza_dough', 'MADE_INGREDIENT', 'fresh_mozzarella', 5)")
        db.execSQL("INSERT INTO category_items (categoryId, itemType, itemId, addedAt) VALUES ('pizza_dough', 'RECIPE', 'margherita', 6)")
        db.close()

        val migrated = helper.runMigrationsAndValidate(DB_NAME, 10, true, MIGRATION_9_10)

        assertEquals(0, migrated.intValue("SELECT COUNT(*) FROM bookmark_items WHERE itemType = 'MADE_INGREDIENT'"))
        assertEquals(0, migrated.intValue("SELECT COUNT(*) FROM category_items WHERE itemType = 'MADE_INGREDIENT'"))
        assertEquals(1, migrated.intValue("SELECT COUNT(*) FROM bookmark_items WHERE itemType = 'RECIPE' AND itemId = 'margherita'"))
        assertEquals(1, migrated.intValue("SELECT COUNT(*) FROM bookmark_items WHERE itemType = 'DOUGH'"))
        assertEquals(1, migrated.intValue("SELECT COUNT(*) FROM bookmark_items WHERE itemType = 'LESSON'"))
        assertEquals(1, migrated.intValue("SELECT COUNT(*) FROM category_items WHERE itemType = 'RECIPE' AND itemId = 'margherita'"))
        migrated.close()
    }

    @Test
    fun migrate1To10_keepsRecipesAndBookmarksAndOpensWithLuxDatabase() {
        createVersion1Database()

        val migrated = helper.runMigrationsAndValidate(DB_NAME, 10, true, *ALL_MIGRATIONS)

        assertEquals("MARGHERITA", migrated.stringValue("SELECT name FROM recipes WHERE id = 'margherita'"))
        assertEquals("PIZZA", migrated.stringValue("SELECT kind FROM recipes WHERE id = 'margherita'"))
        assertNull(migrated.stringValue("SELECT dishJson FROM recipes WHERE id = 'margherita'"))
        assertEquals(
            1,
            migrated.intValue(
                "SELECT COUNT(*) FROM bookmark_items WHERE itemType = 'RECIPE' AND itemId = 'margherita'",
            ),
        )
        assertEquals("Pizza Dough", migrated.stringValue("SELECT name FROM categories WHERE id = 'pizza_dough'"))
        assertEquals(0, migrated.intValue("SELECT COUNT(*) FROM viewed_recipes"))
        migrated.close()

        // The upgraded file opens through LuxDatabase with the app's full migration list.
        val database = Room.databaseBuilder(context, LuxDatabase::class.java, DB_NAME)
            .addMigrations(*ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val recipe = runBlocking { database.recipeDao().getById("margherita") }
            assertNotNull(recipe)
            assertEquals("MARGHERITA", recipe?.name)
            assertEquals(RecipeKind.PIZZA, recipe?.kind)
        } finally {
            database.close()
        }
    }

    @Test
    fun migrate4To10_turnsBookmarksAndSavedDoughsIntoBookmarkItems() {
        createVersion4Database()

        val migrated = helper.runMigrationsAndValidate(
            DB_NAME,
            10,
            true,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
        )

        assertNull(
            migrated.stringValue("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'bookmarks'"),
        )
        assertEquals(
            1,
            migrated.intValue(
                "SELECT COUNT(*) FROM bookmark_items WHERE itemType = 'RECIPE' AND itemId = 'margherita'",
            ),
        )
        assertEquals(
            1,
            migrated.intValue(
                "SELECT COUNT(*) FROM bookmark_items WHERE itemType = 'DOUGH' " +
                    "AND itemId = 'dough_maker|3|16|REGULAR|620'",
            ),
        )
        assertEquals(
            1,
            migrated.intValue(
                "SELECT COUNT(*) FROM category_items WHERE categoryId = 'pizza_dough' " +
                    "AND itemType = 'DOUGH' AND itemId = 'dough_maker|3|16|REGULAR|620'",
            ),
        )
        assertEquals("Pizza Dough", migrated.stringValue("SELECT name FROM categories WHERE id = 'pizza_dough'"))
        assertEquals(
            1,
            migrated.intValue(
                "SELECT COUNT(*) FROM saved_dough_recipes WHERE configKey = 'dough_maker|3|16|REGULAR|620'",
            ),
        )
        assertEquals(1, migrated.intValue("SELECT COUNT(*) FROM viewed_recipes WHERE recipeId = 'margherita'"))
        assertEquals("PIZZA", migrated.stringValue("SELECT kind FROM recipes WHERE id = 'margherita'"))
        migrated.close()
    }

    private fun createVersion1Database() {
        openEmptyDatabase(VERSION_1_DDL).use { db ->
            db.execSQL(
                "INSERT INTO recipes (id, name, description, imageRef, heroImageRef, difficulty, cookTimeMinutes, " +
                    "isPreloaded, isUserCreated, createdAt, updatedAt, ownerId, syncStatus, revision, deletedAt, " +
                    "sortOrder, heroRank, doughJson, pizzaJson, categories) VALUES " +
                    "('margherita', 'MARGHERITA', NULL, 'img', NULL, 'EASY', 20, 1, 0, 1, 2, NULL, 'LOCAL_ONLY', " +
                    "0, NULL, 1, 1, '{}', '{}', '[]')",
            )
            db.execSQL("INSERT INTO bookmarks (recipeId, bookmarkedAt) VALUES ('margherita', 100)")
            db.version = 1
        }
    }

    private fun createVersion4Database() {
        openEmptyDatabase(VERSION_4_DDL).use { db ->
            db.execSQL(
                "INSERT INTO recipes (id, name, description, imageRef, heroImageRef, difficulty, cookTimeMinutes, " +
                    "isPreloaded, isUserCreated, createdAt, updatedAt, ownerId, syncStatus, revision, deletedAt, " +
                    "sortOrder, heroRank, doughJson, pizzaJson) VALUES " +
                    "('margherita', 'MARGHERITA', NULL, 'img', NULL, 'EASY', 20, 1, 0, 1, 2, NULL, 'LOCAL_ONLY', " +
                    "0, NULL, 1, 1, '{}', '{}')",
            )
            db.execSQL("INSERT INTO bookmarks (recipeId, bookmarkedAt) VALUES ('margherita', 100)")
            db.execSQL(
                "INSERT INTO saved_dough_recipes (configKey, recipeId, count, sizeInches, style, hydrationTenths, " +
                    "snapshotJson, savedAt) VALUES ('dough_maker|3|16|REGULAR|620', 'dough_maker', 3, 16, " +
                    "'REGULAR', 620, '{}', 200)",
            )
            db.execSQL("INSERT INTO viewed_recipes (recipeId, viewedAt) VALUES ('margherita', 150)")
            db.version = 4
        }
    }

    /** Creates an empty database file at the requested historical version. */
    private fun openEmptyDatabase(ddl: List<String>): SQLiteDatabase {
        context.deleteDatabase(DB_NAME)
        val file = context.getDatabasePath(DB_NAME)
        file.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        ddl.forEach { statement -> db.execSQL(statement) }
        return db
    }

    private fun SupportSQLiteDatabase.stringValue(sql: String): String? =
        query(sql).use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

    private fun SupportSQLiteDatabase.intValue(sql: String): Int =
        query(sql).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else -1
        }

    private companion object {
        const val DB_NAME = "migration-test.db"

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
        )

        /** Schema created by the first release: one `recipes` table with a `categories` column. */
        val VERSION_1_DDL = listOf(
            "CREATE TABLE `recipes` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `description` TEXT, " +
                "`imageRef` TEXT NOT NULL, `heroImageRef` TEXT, `difficulty` TEXT NOT NULL, " +
                "`cookTimeMinutes` INTEGER NOT NULL, `isPreloaded` INTEGER NOT NULL, " +
                "`isUserCreated` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "`ownerId` TEXT, `syncStatus` TEXT NOT NULL, `revision` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                "`sortOrder` INTEGER NOT NULL, `heroRank` INTEGER, `doughJson` TEXT NOT NULL, " +
                "`pizzaJson` TEXT NOT NULL, `categories` TEXT, PRIMARY KEY(`id`))",
            "CREATE TABLE `bookmarks` (`recipeId` TEXT NOT NULL, `bookmarkedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`recipeId`), FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )

        /** Schema at version 4: sections, viewed recipes and the first dough tables exist. */
        val VERSION_4_DDL = listOf(
            "CREATE TABLE `recipes` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `description` TEXT, " +
                "`imageRef` TEXT NOT NULL, `heroImageRef` TEXT, `difficulty` TEXT NOT NULL, " +
                "`cookTimeMinutes` INTEGER NOT NULL, `isPreloaded` INTEGER NOT NULL, " +
                "`isUserCreated` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "`ownerId` TEXT, `syncStatus` TEXT NOT NULL, `revision` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                "`sortOrder` INTEGER NOT NULL, `heroRank` INTEGER, `doughJson` TEXT NOT NULL, " +
                "`pizzaJson` TEXT NOT NULL, PRIMARY KEY(`id`))",
            "CREATE TABLE `bookmarks` (`recipeId` TEXT NOT NULL, `bookmarkedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`recipeId`), FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE TABLE `sections` (`id` TEXT NOT NULL, `titleKey` TEXT, `sortOrder` INTEGER NOT NULL, " +
                "`showOnHome` INTEGER NOT NULL, `showOnRecipes` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            "CREATE TABLE `recipe_sections` (`recipeId` TEXT NOT NULL, `sectionId` TEXT NOT NULL, " +
                "PRIMARY KEY(`recipeId`, `sectionId`), FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`sectionId`) REFERENCES `sections`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE INDEX `index_recipe_sections_sectionId` ON `recipe_sections` (`sectionId`)",
            "CREATE TABLE `viewed_recipes` (`recipeId` TEXT NOT NULL, `viewedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`recipeId`))",
            "CREATE TABLE `saved_dough_recipes` (`configKey` TEXT NOT NULL, `recipeId` TEXT NOT NULL, " +
                "`count` INTEGER NOT NULL, `sizeInches` INTEGER NOT NULL, `style` TEXT NOT NULL, " +
                "`hydrationTenths` INTEGER NOT NULL, `snapshotJson` TEXT NOT NULL, `savedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`configKey`))",
            "CREATE TABLE `dough_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`configKey` TEXT NOT NULL, `recipeId` TEXT NOT NULL, `count` INTEGER NOT NULL, " +
                "`sizeInches` INTEGER NOT NULL, `style` TEXT NOT NULL, `hydrationTenths` INTEGER NOT NULL, " +
                "`snapshotJson` TEXT NOT NULL, `recordedAt` INTEGER NOT NULL)",
            "CREATE TABLE `dough_timers` (`stepNumber` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, " +
                "`remainingMs` INTEGER NOT NULL, `endAtMillis` INTEGER, `phase` TEXT NOT NULL, " +
                "`ringStartedAtMillis` INTEGER, PRIMARY KEY(`stepNumber`))",
        )
    }
}
