package com.lux.app.data.repository

import com.lux.app.data.local.db.BookmarkItemDao
import com.lux.app.data.local.db.CategoryItemDao
import com.lux.app.data.local.db.ViewedRecipeDao
import com.lux.app.data.local.db.ViewedRecipeEntity
import com.lux.app.data.local.seed.SeedRecipeLoader
import com.lux.app.data.local.source.RecipeDataSource
import com.lux.app.data.settings.SeedVersionStore
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.SavedItemType
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.RecipeSection
import com.lux.app.domain.model.RecipeSectionIds
import com.lux.app.domain.model.SectionSurface
import com.lux.app.domain.model.SectionWithRecipes
import com.lux.app.domain.repository.RecipeRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class RecipeRepositoryImpl @Inject constructor(
    private val dataSource: RecipeDataSource,
    private val seedLoader: SeedRecipeLoader,
    private val seedVersionStore: SeedVersionStore,
    private val viewedRecipeDao: ViewedRecipeDao,
    private val bookmarkItemDao: BookmarkItemDao,
    private val categoryItemDao: CategoryItemDao,
) : RecipeRepository {

    private val syncMutex = Mutex()

    @Volatile
    private var synced = false

    override fun observeRecipes(): Flow<List<Recipe>> = dataSource.observeRecipes()

    override fun observeRecipe(id: String): Flow<Recipe?> = dataSource.observeRecipe(id)

    override fun observeSections(): Flow<List<RecipeSection>> = dataSource.observeSections()

    override fun observeSectionsWithRecipes(surface: SectionSurface): Flow<List<SectionWithRecipes>> =
        combine(dataSource.observeSections(), dataSource.observeRecipes()) { sections, recipes ->
            sections
                .filter { section ->
                    if (surface == SectionSurface.HOME) section.showOnHome else section.showOnRecipes
                }
                .sortedWith(sectionOrder)
                .map { section ->
                    SectionWithRecipes(
                        section = section,
                        recipes = recipesFor(section.id, recipes),
                    )
                }
        }

    override fun observeSection(sectionId: String): Flow<SectionWithRecipes?> =
        combine(dataSource.observeSections(), dataSource.observeRecipes()) { sections, recipes ->
            sections.firstOrNull { it.id == sectionId }?.let { section ->
                SectionWithRecipes(
                    section = section,
                    recipes = recipesFor(sectionId, recipes),
                )
            }
        }

    override suspend fun getRecipe(id: String): Recipe? = dataSource.getRecipe(id)

    override suspend fun saveRecipe(recipe: Recipe) {
        dataSource.upsertAll(listOf(recipe))
    }

    override fun observeRecentlyViewed(): Flow<List<Recipe>> =
        combine(viewedRecipeDao.observeIds(), dataSource.observeRecipes()) { ids, recipes ->
            val byId = recipes.associateBy { it.id }
            ids.mapNotNull { id -> byId[id] }
        }

    override suspend fun recordViewed(recipeId: String) {
        viewedRecipeDao.upsert(
            ViewedRecipeEntity(
                recipeId = recipeId,
                viewedAt = System.currentTimeMillis(),
            ),
        )
    }

    override fun observeHistoryCount(): Flow<Int> = viewedRecipeDao.observeCount()

    override suspend fun clearHistory() {
        viewedRecipeDao.clear()
    }

    override suspend fun removeViewed(recipeId: String) {
        viewedRecipeDao.delete(recipeId)
    }

    override suspend fun deleteUserRecipe(id: String) {
        dataSource.deleteUserRecipe(id)
        val type = SavedItemType.RECIPE.name
        bookmarkItemDao.delete(type, id)
        categoryItemDao.deleteForItem(type, id)
        viewedRecipeDao.delete(id)
    }

    override suspend fun syncPreloaded() {
        syncMutex.withLock {
            if (synced) return
            val seed = seedLoader.load()
            val appliedVersion = seedVersionStore.appliedVersion()
            val preloadedCount = dataSource.countPreloaded()
            if (shouldReplacePreloaded(appliedVersion, seed.version, preloadedCount)) {
                dataSource.replacePreloaded(seed.sections, seed.recipes)
                seedVersionStore.setAppliedVersion(seed.version)
            }
            synced = true
        }
    }

    private fun recipesFor(sectionId: String, recipes: List<Recipe>): List<Recipe> =
        recipes
            .filter { recipe ->
                sectionId in recipe.sectionIds ||
                    (sectionId == RecipeSectionIds.DRINKS && recipe.kind == RecipeKind.DRINK) ||
                    (sectionId == RecipeSectionIds.BAKERY && recipe.kind == RecipeKind.BAKERY) ||
                    (sectionId == RecipeSectionIds.FOOD && recipe.kind == RecipeKind.FOOD) ||
                    (sectionId == RecipeSectionIds.DOUGH && recipe.kind == RecipeKind.DOUGH) ||
                    (sectionId == RecipeSectionIds.INGREDIENTS && recipe.kind == RecipeKind.INGREDIENT) ||
                    (sectionId == RecipeSectionIds.DESSERTS && recipe.kind == RecipeKind.DESSERT) ||
                    (sectionId == RecipeSectionIds.STARTERS && recipe.kind == RecipeKind.STARTER) ||
                    (sectionId == RecipeSectionIds.SIDE_DISHES && recipe.kind == RecipeKind.SIDE_DISH)
            }
            .sortedWith(recipeOrder)

    private companion object {
        val sectionOrder = compareBy<RecipeSection>({ it.sortOrder }, { it.id })
        val recipeOrder = compareBy<Recipe>({ it.sortOrder }, { it.name })
    }
}

