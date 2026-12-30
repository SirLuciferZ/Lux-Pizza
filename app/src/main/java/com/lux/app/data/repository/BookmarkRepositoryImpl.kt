package com.lux.app.data.repository

import androidx.room.withTransaction
import com.lux.app.core.locale.LuxLocaleState
import com.lux.app.data.localization.RecipeLocalizer
import com.lux.app.data.local.db.BookmarkItemDao
import com.lux.app.data.local.db.BookmarkItemEntity
import com.lux.app.data.local.db.CategoryCount
import com.lux.app.data.local.db.CategoryDao
import com.lux.app.data.local.db.CategoryEntity
import com.lux.app.data.local.db.CategoryItemDao
import com.lux.app.data.local.db.CategoryItemEntity
import com.lux.app.data.local.db.DoughDao
import com.lux.app.data.local.db.LuxDatabase
import com.lux.app.data.local.db.SavedDoughRecipeEntity
import com.lux.app.data.local.source.RecipeDataSource
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughSnapshot
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.dough.SavedDoughRecipe
import com.lux.app.domain.model.BookmarkRow
import com.lux.app.domain.model.CATEGORY_NAME_MAX_LENGTH
import com.lux.app.domain.model.Category
import com.lux.app.domain.model.CategoryLastUsed
import com.lux.app.domain.model.CategoryLink
import com.lux.app.domain.model.CategoryMergeOutcome
import com.lux.app.domain.model.CategoryMergeUndo
import com.lux.app.domain.model.CategoryResult
import com.lux.app.domain.model.DoughDraft
import com.lux.app.domain.model.DoughSaveRow
import com.lux.app.domain.model.ItemSaveSnapshot
import com.lux.app.domain.model.PIZZA_DOUGH_ID
import com.lux.app.domain.model.SaveToggleResult
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemContent
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.SavedItemType
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.data.repository.LessonRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

@Singleton
class BookmarkRepositoryImpl @Inject constructor(
    private val database: LuxDatabase,
    private val categoryDao: CategoryDao,
    private val bookmarkDao: BookmarkItemDao,
    private val categoryItemDao: CategoryItemDao,
    private val recipeDataSource: RecipeDataSource,
    private val doughDao: DoughDao,
    private val lessonRepository: LessonRepository,
    private val recipeLocalizer: RecipeLocalizer,
) : BookmarkRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override val savedItems: Flow<List<SavedItem>> = combine(
        bookmarkDao.observeAll(),
        recipeDataSource.observeRecipes(),
        doughDao.observeSaved(),
        categoryItemDao.observeAll(),
        LuxLocaleState.languageFlow,
    ) { bookmarks, recipes, doughRows, links, language ->
        buildSavedItems(bookmarks, recipes.map { recipeLocalizer.localize(it, language) }, doughRows, links)
    }

    override val categories: Flow<List<Category>> = combine(categoryDao.observeAll(), LuxLocaleState.languageFlow) { rows, language ->
        rows.map { recipeLocalizer.localizeCategory(it.toDomain(), language) }
    }

    override val categoryCounts: Flow<Map<String, Int>> = categoryItemDao.observeCounts()
        .map { counts -> counts.associate { it.categoryId to it.count } }

    override fun observeRecentCategories(limit: Int): Flow<List<Category>> =
        combine(categoryDao.observeRecent(limit), LuxLocaleState.languageFlow) { rows, language ->
            rows.map { recipeLocalizer.localizeCategory(it.toDomain(), language) }
        }

    override fun observeCategory(categoryId: String): Flow<Category?> =
        combine(categoryDao.observeById(categoryId), LuxLocaleState.languageFlow) { row, language ->
            row?.let { recipeLocalizer.localizeCategory(it.toDomain(), language) }
        }

    override fun observeCategoryItems(categoryId: String): Flow<List<SavedItem>> = combine(
        categoryItemDao.observeForCategory(categoryId),
        savedItems,
    ) { links, items ->
        val byRef = items.associateBy { it.ref }
        links.mapNotNull { link ->
            link.itemType.storedType?.let { type -> byRef[SavedItemRef(type, link.itemId)] }
        }
    }

    override fun observeSaved(ref: SavedItemRef): Flow<Boolean> =
        bookmarkDao.observeSaved(ref.type.name, ref.id)

    override fun observeCategoryIds(ref: SavedItemRef): Flow<Set<String>> =
        categoryItemDao.observeCategoryIds(ref.type.name, ref.id).map { it.toSet() }

    override fun observeDoughSaved(configKey: String): Flow<Boolean> =
        doughDao.observeSaved().map { rows -> rows.any { it.configKey == configKey } }

    override suspend fun isSaved(ref: SavedItemRef): Boolean =
        bookmarkDao.get(ref.type.name, ref.id) != null

    override suspend fun toggleSaved(ref: SavedItemRef, dough: DoughDraft?): SaveToggleResult? =
        database.withTransaction {
            val snapshot = snapshotLocked(ref)
            val wasSaved = snapshot.bookmark != null
            val now = System.currentTimeMillis()
            if (wasSaved) {
                if (ref.type == SavedItemType.DOUGH) {
                    doughDao.deleteSaved(ref.id)
                }
                bookmarkDao.delete(ref.type.name, ref.id)
                categoryItemDao.deleteForItem(ref.type.name, ref.id)
                SaveToggleResult(snapshot = snapshot, wasSaved = true, nowSaved = false)
            } else {
                if (ref.type == SavedItemType.DOUGH) {
                    val draft = dough ?: return@withTransaction null
                    if (doughDao.getSaved(ref.id) == null) {
                        doughDao.upsertSaved(draft.toEntity(now))
                    }
                }
                bookmarkDao.upsert(
                    BookmarkItemEntity(itemType = ref.type.name, itemId = ref.id, createdAt = now),
                )
                if (ref.type == SavedItemType.DOUGH) {
                    categoryItemDao.upsertAll(
                        listOf(
                            CategoryItemEntity(
                                categoryId = PIZZA_DOUGH_ID,
                                itemType = ref.type.name,
                                itemId = ref.id,
                                addedAt = now,
                            ),
                        ),
                    )
                    categoryDao.setLastUsedAt(PIZZA_DOUGH_ID, now)
                }
                SaveToggleResult(snapshot = snapshot, wasSaved = false, nowSaved = true)
            }
        }

    override suspend fun applyCategories(
        ref: SavedItemRef,
        categoryIds: Set<String>,
        dough: DoughDraft?,
    ): SaveToggleResult? = database.withTransaction {
        val snapshot = snapshotLocked(ref)
        val now = System.currentTimeMillis()
        val realIds = categoryDao.getAll().map { it.id }.toSet()
        var checked = categoryIds.filter { it in realIds }.toSet()

        // Save the item first when needed. Done on an unsaved item saves it.
        if (snapshot.bookmark == null) {
            if (ref.type == SavedItemType.DOUGH) {
                if (snapshot.doughRow != null) {
                    doughDao.upsertSaved(snapshot.doughRow.toEntity())
                } else {
                    val draft = dough ?: return@withTransaction null
                    doughDao.upsertSaved(draft.toEntity(now))
                }
            }
            bookmarkDao.upsert(
                BookmarkItemEntity(itemType = ref.type.name, itemId = ref.id, createdAt = now),
            )
        }
        if (ref.type == SavedItemType.DOUGH) {
            checked = checked + PIZZA_DOUGH_ID
        }

        categoryItemDao.deleteForItem(ref.type.name, ref.id)
        if (checked.isNotEmpty()) {
            categoryItemDao.upsertAll(
                checked.map { categoryId ->
                    CategoryItemEntity(
                        categoryId = categoryId,
                        itemType = ref.type.name,
                        itemId = ref.id,
                        addedAt = now,
                    )
                },
            )
            checked.forEach { categoryId -> categoryDao.setLastUsedAt(categoryId, now) }
        }
        SaveToggleResult(
            snapshot = snapshot,
            wasSaved = snapshot.bookmark != null,
            nowSaved = true,
        )
    }

    override suspend fun undo(snapshot: ItemSaveSnapshot) {
        database.withTransaction {
            val ref = snapshot.ref
            if (ref.type == SavedItemType.DOUGH) {
                if (snapshot.doughRow != null) {
                    doughDao.upsertSaved(snapshot.doughRow.toEntity())
                } else {
                    doughDao.deleteSaved(ref.id)
                }
            }
            if (snapshot.bookmark != null) {
                bookmarkDao.upsert(
                    BookmarkItemEntity(
                        itemType = snapshot.bookmark.type.name,
                        itemId = snapshot.bookmark.itemId,
                        createdAt = snapshot.bookmark.createdAt,
                    ),
                )
            } else {
                bookmarkDao.delete(ref.type.name, ref.id)
            }
            categoryItemDao.deleteForItem(ref.type.name, ref.id)
            val existingIds = categoryDao.getAll().map { it.id }.toSet()
            val links = snapshot.links.filter { it.categoryId in existingIds }
            if (links.isNotEmpty()) {
                categoryItemDao.upsertAll(links.map { it.toEntity() })
            }
            snapshot.categoryLastUsed.forEach { entry ->
                if (entry.categoryId in existingIds) {
                    categoryDao.setLastUsedAt(entry.categoryId, entry.lastUsedAt)
                }
            }
        }
    }

    override suspend fun markCategoryUsed(categoryId: String) {
        database.withTransaction {
            if (categoryDao.getById(categoryId) != null) {
                categoryDao.setLastUsedAt(categoryId, System.currentTimeMillis())
            }
        }
    }

    override suspend fun createCategory(name: String): CategoryResult = database.withTransaction {
        val trimmed = name.trim()
        validateNameLocked(trimmed, exceptId = null)?.let { return@withTransaction it }
        val now = System.currentTimeMillis()
        val category = Category(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            pictureUri = null,
            isBuiltIn = false,
            lastUsedAt = now,
            createdAt = now,
        )
        categoryDao.upsert(category.toEntity())
        CategoryResult.Success(category)
    }

    override suspend fun updateCategory(
        categoryId: String,
        name: String,
        pictureUri: String?,
    ): CategoryResult = database.withTransaction {
        val existing = categoryDao.getById(categoryId)?.toDomain()
            ?: return@withTransaction CategoryResult.NotFound
        // The built-in category keeps its name. Its picture can change.
        val finalName = if (existing.isBuiltIn) existing.name else name.trim()
        if (!existing.isBuiltIn) {
            validateNameLocked(finalName, exceptId = categoryId)?.let { return@withTransaction it }
        }
        categoryDao.update(categoryId, finalName, pictureUri)
        CategoryResult.Success(existing.copy(name = finalName, pictureUri = pictureUri))
    }

    override suspend fun deleteCategory(categoryId: String) {
        database.withTransaction {
            val existing = categoryDao.getById(categoryId) ?: return@withTransaction
            if (!existing.isBuiltIn) {
                categoryDao.deleteNonBuiltIn(categoryId)
            }
        }
    }

    override suspend fun mergeCategories(
        sourceId: String,
        targetId: String,
        keepSourceName: Boolean,
        keepSourcePicture: Boolean,
    ): CategoryMergeOutcome? = database.withTransaction {
        if (sourceId == targetId) return@withTransaction null
        val source = categoryDao.getById(sourceId)?.toDomain() ?: return@withTransaction null
        val target = categoryDao.getById(targetId)?.toDomain() ?: return@withTransaction null
        val builtIn = listOf(source, target).firstOrNull { it.isBuiltIn }
        val survivor = builtIn ?: target
        val absorbed = if (survivor.id == source.id) target else source
        val survivorName = if (survivor.isBuiltIn) {
            survivor.name
        } else if (keepSourceName) {
            source.name
        } else {
            target.name
        }
        val survivorPicture = if (keepSourcePicture) source.pictureUri else target.pictureUri

        val sourceLinks = categoryItemDao.getForCategory(absorbed.id).map { it.toLink() }
        val survivorLinksBefore = categoryItemDao.getForCategory(survivor.id).map { it.toLink() }
        val existingRefs = survivorLinksBefore.map { it.type to it.itemId }.toSet()
        val now = System.currentTimeMillis()
        val moved = sourceLinks
            .filter { (it.type to it.itemId) !in existingRefs }
            .map {
                CategoryItemEntity(
                    categoryId = survivor.id,
                    itemType = it.type.name,
                    itemId = it.itemId,
                    addedAt = now,
                )
            }
        if (moved.isNotEmpty()) {
            categoryItemDao.upsertAll(moved)
        }
        val survivorAfter = survivor.copy(
            name = survivorName,
            pictureUri = survivorPicture,
            lastUsedAt = maxOf(survivor.lastUsedAt, absorbed.lastUsedAt),
        )
        categoryDao.upsert(survivorAfter.toEntity())
        // Deletes the absorbed category and its links (ON DELETE CASCADE).
        categoryDao.deleteNonBuiltIn(absorbed.id)

        CategoryMergeOutcome(
            sourceName = absorbed.name,
            survivorName = survivorAfter.name,
            undo = CategoryMergeUndo(
                source = absorbed,
                survivorBefore = survivor,
                sourceLinks = sourceLinks,
                survivorLinksBefore = survivorLinksBefore,
            ),
        )
    }

    override suspend fun undoMerge(undo: CategoryMergeUndo) {
        database.withTransaction {
            categoryDao.upsert(undo.source.toEntity())
            categoryDao.upsert(undo.survivorBefore.toEntity())
            categoryItemDao.deleteForCategory(undo.survivorBefore.id)
            val restored = undo.survivorLinksBefore + undo.sourceLinks
            if (restored.isNotEmpty()) {
                categoryItemDao.upsertAll(restored.map { it.toEntity() })
            }
        }
    }

    override suspend fun mergedItemCount(sourceId: String, targetId: String): Int =
        categoryItemDao.countDistinctForCategories(sourceId, targetId)

    override suspend fun clearBookmarks() {
        database.withTransaction {
            bookmarkDao.deleteAll()
            categoryItemDao.deleteAllLinks()
            doughDao.deleteAllSaved()
        }
    }

    private suspend fun snapshotLocked(ref: SavedItemRef): ItemSaveSnapshot {
        val type = ref.type.name
        val doughRow = if (ref.type == SavedItemType.DOUGH) {
            doughDao.getSaved(ref.id)?.toSaveRow()
        } else {
            null
        }
        val bookmark = bookmarkDao.get(type, ref.id)?.let {
            BookmarkRow(ref.type, it.itemId, it.createdAt)
        }
        val links = categoryItemDao.getLinksForItem(type, ref.id).map { it.toLink() }
        val lastUsed = categoryDao.getAll().map { CategoryLastUsed(it.id, it.lastUsedAt) }
        return ItemSaveSnapshot(
            ref = ref,
            doughRow = doughRow,
            bookmark = bookmark,
            links = links,
            categoryLastUsed = lastUsed,
        )
    }

    private suspend fun validateNameLocked(name: String, exceptId: String?): CategoryResult? = when {
        name.isEmpty() -> CategoryResult.BlankName
        name.length > CATEGORY_NAME_MAX_LENGTH -> CategoryResult.NameTooLong
        categoryDao.countWithName(name, exceptId.orEmpty()) > 0 -> CategoryResult.DuplicateName
        else -> null
    }

    private fun buildSavedItems(
        bookmarks: List<BookmarkItemEntity>,
        recipes: List<com.lux.app.domain.model.Recipe>,
        doughRows: List<SavedDoughRecipeEntity>,
        links: List<CategoryItemEntity>,
    ): List<SavedItem> {
        val recipeById = recipes.associateBy { it.id }
        val doughByKey = doughRows.mapNotNull { row -> row.toDomainOrNull()?.let { row.configKey to it } }.toMap()
        val linksByRef: Map<SavedItemRef, Set<String>> = links
            .mapNotNull { link ->
                link.itemType.storedType?.let { type ->
                    SavedItemRef(type, link.itemId) to link.categoryId
                }
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, ids) -> ids.toSet() }
        return bookmarks.mapNotNull { bookmark ->
            val type = bookmark.itemType.storedType ?: return@mapNotNull null
            val ref = SavedItemRef(type, bookmark.itemId)
            val content = when (type) {
                SavedItemType.RECIPE -> recipeById[bookmark.itemId]
                    ?.let { SavedItemContent.RecipeItem(it) }
                SavedItemType.DOUGH -> doughByKey[bookmark.itemId]
                    ?.let { SavedItemContent.DoughItem(it) }
                SavedItemType.LESSON -> lessonRepository.findLocalized(bookmark.itemId)
                    ?.let { SavedItemContent.LessonItem(it) }
            } ?: return@mapNotNull null
            SavedItem(
                ref = ref,
                savedAt = bookmark.createdAt,
                categoryIds = linksByRef[ref].orEmpty(),
                content = content,
            )
        }
    }

    private val String.storedType: SavedItemType?
        get() = SavedItemType.entries.firstOrNull { it.name == this }

    private fun CategoryEntity.toDomain() = Category(
        id = id,
        name = name,
        pictureUri = pictureUri,
        isBuiltIn = isBuiltIn,
        lastUsedAt = lastUsedAt,
        createdAt = createdAt,
    )

    private fun Category.toEntity() = CategoryEntity(
        id = id,
        name = name,
        pictureUri = pictureUri,
        isBuiltIn = isBuiltIn,
        lastUsedAt = lastUsedAt,
        createdAt = createdAt,
    )

    private fun CategoryItemEntity.toLink() = CategoryLink(
        categoryId = categoryId,
        type = itemType.storedType ?: SavedItemType.RECIPE,
        itemId = itemId,
        addedAt = addedAt,
    )

    private fun CategoryLink.toEntity() = CategoryItemEntity(
        categoryId = categoryId,
        itemType = type.name,
        itemId = itemId,
        addedAt = addedAt,
    )

    private fun SavedDoughRecipeEntity.toSaveRow() = DoughSaveRow(
        configKey = configKey,
        recipeId = recipeId,
        count = count,
        sizeInches = sizeInches,
        style = style,
        hydrationTenths = hydrationTenths,
        snapshotJson = snapshotJson,
        savedAt = savedAt,
    )

    private fun DoughSaveRow.toEntity() = SavedDoughRecipeEntity(
        configKey = configKey,
        recipeId = recipeId,
        count = count,
        sizeInches = sizeInches,
        style = style,
        hydrationTenths = hydrationTenths,
        snapshotJson = snapshotJson,
        savedAt = savedAt,
    )

    private fun DoughDraft.toEntity(now: Long) = SavedDoughRecipeEntity(
        configKey = config.configKey,
        recipeId = config.recipeId,
        count = config.count,
        sizeInches = config.sizeInches,
        style = config.style.name,
        hydrationTenths = config.hydrationTenths,
        snapshotJson = json.encodeToString(DoughSnapshot.serializer(), snapshot),
        savedAt = if (savedAt > 0L) savedAt else now,
    )

    private fun SavedDoughRecipeEntity.toDomainOrNull(): SavedDoughRecipe? = runCatching {
        SavedDoughRecipe(
            config = DoughConfig(
                recipeId = recipeId,
                count = count,
                sizeInches = sizeInches,
                style = DoughStyle.valueOf(style),
                hydrationTenths = hydrationTenths,
            ),
            snapshot = json.decodeFromString(DoughSnapshot.serializer(), snapshotJson),
            savedAt = savedAt,
        )
    }.getOrNull()
}
