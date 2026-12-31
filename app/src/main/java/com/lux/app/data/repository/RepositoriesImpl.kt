package com.lux.app.data.repository

import com.lux.app.core.locale.LuxLanguage
import com.lux.app.core.locale.LuxLocaleState
import com.lux.app.data.local.db.BookmarkItemDao
import com.lux.app.data.local.db.CategoryItemDao
import com.lux.app.data.local.db.ViewedRecipeDao
import com.lux.app.data.local.db.ViewedRecipeEntity
import com.lux.app.data.local.seed.SeedRecipeLoader
import com.lux.app.data.localization.RecipeLocalizer
import com.lux.app.data.local.source.RecipeDataSource
import com.lux.app.data.settings.SeedVersionStore
import com.lux.app.di.ApplicationScope
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.SavedItemType
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.RecipeSection
import com.lux.app.domain.model.RecipeSectionIds
import com.lux.app.domain.model.SectionSurface
import com.lux.app.domain.model.SectionWithRecipes
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.search.PersianCollation
import com.lux.app.domain.search.RecipeOriginals
import com.lux.app.domain.search.RecipeSearch
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class RecipeRepositoryImpl @Inject constructor(
    private val dataSource: RecipeDataSource,
    private val seedLoader: SeedRecipeLoader,
    private val localizer: RecipeLocalizer,
    private val seedVersionStore: SeedVersionStore,
    private val viewedRecipeDao: ViewedRecipeDao,
    private val bookmarkItemDao: BookmarkItemDao,
    private val categoryItemDao: CategoryItemDao,
    @ApplicationScope private val appScope: CoroutineScope,
) : RecipeRepository {

    private val syncMutex = Mutex()

    @Volatile
    private var synced = false

    init {
        RecipeSearch.persianContent = { recipe -> localizer.localize(recipe, LuxLanguage.PERSIAN) }
        appScope.launch { localizer.warmUp() }
    }

    /**
     * One decoded recipe list shared by every collector (Home, Recipes, All recipes, Saved, ...).
     * The data source reuses unchanged [Recipe] instances between emissions, so this is decoded
     * once per change instead of once per screen.
     */
    private val rawRecipes: Flow<List<Recipe>> = dataSource.observeRecipes()
        .shareIn(appScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), replay = 1)

    /**
     * The recipes shown on screen: the English originals in English, and Persian copies of the
     * preloaded recipes in Persian. User recipes are never translated.
     */
    private val recipes: Flow<List<Recipe>> = combine(rawRecipes, LuxLocaleState.languageFlow) { list, language ->
        RecipeOriginals.remember(list)
        if (language == LuxLanguage.PERSIAN) list.map { localizer.localize(it, language) } else list
    }.shareIn(appScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), replay = 1)

    /** Every section with its recipes, built in one pass per emission and shared by all screens. */
    private val sectionsWithRecipes: Flow<List<SectionWithRecipes>> =
        combine(dataSource.observeSections(), recipes) { sections, allRecipes ->
            val ordered = allRecipes.sortedWith(recipeOrder)
            val bySection = HashMap<String, MutableList<Recipe>>(sections.size)
            for (recipe in ordered) {
                for (sectionId in sectionIdsOf(recipe)) {
                    bySection.getOrPut(sectionId) { ArrayList() } += recipe
                }
            }
            sections.sortedWith(sectionOrder).map { section ->
                SectionWithRecipes(
                    section = section,
                    recipes = bySection[section.id].orEmpty(),
                )
            }
        }.shareIn(appScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), replay = 1)

    override fun observeRecipes(): Flow<List<Recipe>> = recipes

    override fun observeRecipe(id: String): Flow<Recipe?> =
        combine(dataSource.observeRecipe(id), LuxLocaleState.languageFlow) { recipe, language ->
            recipe?.let { localizer.localize(it, language) }
        }

    override fun observeSections(): Flow<List<RecipeSection>> = dataSource.observeSections()

    override fun observeSectionsWithRecipes(surface: SectionSurface): Flow<List<SectionWithRecipes>> =
        sectionsWithRecipes.map { list ->
            list.filter { section ->
                if (surface == SectionSurface.HOME) section.section.showOnHome else section.section.showOnRecipes
            }
        }

    override fun observeSection(sectionId: String): Flow<SectionWithRecipes?> =
        sectionsWithRecipes.map { list -> list.firstOrNull { it.section.id == sectionId } }

    override suspend fun getRecipe(id: String): Recipe? =
        dataSource.getRecipe(id)?.let { localizer.localize(it, LuxLocaleState.language) }

    override suspend fun saveRecipe(recipe: Recipe) {
        dataSource.upsertAll(listOf(recipe))
    }

    override fun observeRecentlyViewed(): Flow<List<Recipe>> =
        combine(viewedRecipeDao.observeIds(), recipes) { ids, recipes ->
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
            val appliedVersion = seedVersionStore.appliedVersion()
            val preloadedCount = dataSource.countPreloaded()
            if (appliedVersion == SeedRecipeLoader.SEED_VERSION && preloadedCount > 0) {
                // The stored seed is already the bundled one: skip reading and parsing the assets.
                synced = true
                return
            }
            val seed = seedLoader.load()
            if (shouldReplacePreloaded(appliedVersion, seed.version, preloadedCount)) {
                dataSource.replacePreloaded(seed.sections, seed.recipes)
                seedVersionStore.setAppliedVersion(seed.version)
            }
            synced = true
        }
    }

    /** Section ids a recipe belongs to: its own links plus the one for its kind. */
    private fun sectionIdsOf(recipe: Recipe): Set<String> {
        val kindSection = when (recipe.kind) {
            RecipeKind.PIZZA -> null
            RecipeKind.FOOD -> RecipeSectionIds.FOOD
            RecipeKind.DRINK -> RecipeSectionIds.DRINKS
            RecipeKind.BAKERY -> RecipeSectionIds.BAKERY
            RecipeKind.DOUGH -> RecipeSectionIds.DOUGH
            RecipeKind.INGREDIENT -> RecipeSectionIds.INGREDIENTS
            RecipeKind.DESSERT -> RecipeSectionIds.DESSERTS
            RecipeKind.STARTER -> RecipeSectionIds.STARTERS
            RecipeKind.SIDE_DISH -> RecipeSectionIds.SIDE_DISHES
        }
        return if (kindSection == null || kindSection in recipe.sectionIds) recipe.sectionIds else recipe.sectionIds + kindSection
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        val sectionOrder = compareBy<RecipeSection>({ it.sortOrder }, { it.id })
        val recipeOrder = compareBy<Recipe> { it.sortOrder }.then(PersianCollation.byName { it.name })
    }
}

