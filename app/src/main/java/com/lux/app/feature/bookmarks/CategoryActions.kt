package com.lux.app.feature.bookmarks

import android.net.Uri
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.R
import com.lux.app.data.repository.CategoryPictureStore
import com.lux.app.domain.model.Category
import com.lux.app.domain.model.CategoryMergeOutcome
import com.lux.app.domain.model.CategoryMergeUndo
import com.lux.app.domain.model.CategoryResult
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.isSavedItemVisible
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CategoryActionEvent {
    data class Merged(val outcome: CategoryMergeOutcome) : CategoryActionEvent
    data object Deleted : CategoryActionEvent
}

@HiltViewModel
class CategoryActionsViewModel @Inject constructor(
    private val repository: BookmarkRepository,
    private val pictureStore: CategoryPictureStore,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _events = MutableSharedFlow<CategoryActionEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val categories: StateFlow<List<Category>> = repository.categories.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    /** Creates the category, then attaches the imported picture when one was picked. */
    fun createCategory(
        name: String,
        pictureUri: String?,
        onResult: (CategoryResult) -> Unit,
    ) {
        viewModelScope.launch {
            val created = repository.createCategory(name)
            if (created is CategoryResult.Success && pictureUri != null) {
                onResult(repository.updateCategory(created.category.id, created.category.name, pictureUri))
            } else {
                onResult(created)
            }
        }
    }

    fun updateCategory(
        categoryId: String,
        name: String,
        pictureUri: String?,
        onResult: (CategoryResult) -> Unit,
    ) {
        viewModelScope.launch { onResult(repository.updateCategory(categoryId, name, pictureUri)) }
    }

    /** Copies a picked picture into app storage. The callback gets the new file path, or null. */
    fun importPicture(uri: Uri, onResult: (String?) -> Unit) {
        viewModelScope.launch { onResult(pictureStore.import(uri)) }
    }

    fun deletePicture(path: String?) {
        viewModelScope.launch { pictureStore.delete(path) }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
            _events.emit(CategoryActionEvent.Deleted)
        }
    }

    fun merge(
        sourceId: String,
        targetId: String,
        keepSourceName: Boolean,
        keepSourcePicture: Boolean,
    ) {
        viewModelScope.launch {
            val outcome = repository.mergeCategories(
                sourceId = sourceId,
                targetId = targetId,
                keepSourceName = keepSourceName,
                keepSourcePicture = keepSourcePicture,
            ) ?: return@launch
            _events.emit(CategoryActionEvent.Merged(outcome))
        }
    }

    fun undoMerge(undo: CategoryMergeUndo) {
        viewModelScope.launch { repository.undoMerge(undo) }
    }

    suspend fun mergedItemCount(sourceId: String, targetId: String): Int =
        repository.mergedItemCount(sourceId, targetId)

    fun categoryItems(categoryId: String): Flow<List<SavedItem>> = combine(
        repository.observeCategoryItems(categoryId),
        settingsRepository.settings,
    ) { items, settings ->
        items.filter { settings.isSavedItemVisible(it) }
    }
}

/** Shows snackbars for category actions. Merge has an UNDO action; delete has none. */
@Composable
fun CategoryEventsEffect(
    viewModel: CategoryActionsViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val resources = LocalResources.current
    val undoLabel = stringResource(R.string.dough_undo)
    val deletedMessage = stringResource(R.string.category_deleted_message)
    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is CategoryActionEvent.Merged -> {
                    val message = resources.getString(
                        R.string.merge_merged_message,
                        event.outcome.sourceName,
                        event.outcome.survivorName,
                    )
                    val result = snackbarHostState.showSnackbar(
                        message = message,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoMerge(event.outcome.undo)
                    }
                }
                CategoryActionEvent.Deleted -> {
                    snackbarHostState.showSnackbar(
                        message = deletedMessage,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }
}

/** Which category dialog or sheet is open on a screen. */
sealed interface CategoryDialogState {
    data object New : CategoryDialogState
    data class Edit(val category: Category) : CategoryDialogState
    data class Merge(val category: Category, val itemCount: Int) : CategoryDialogState
    data class Delete(val category: Category, val itemCount: Int) : CategoryDialogState
}

/** Renders the open category dialog or sheet. Only one can be open at a time. */
@Composable
fun CategoryDialogs(
    dialog: CategoryDialogState?,
    categories: List<Category>,
    viewModel: CategoryActionsViewModel,
    onDismiss: () -> Unit,
) {
    when (dialog) {
        null -> Unit
        CategoryDialogState.New -> RedesignNewCategorySheet(
            onDismiss = onDismiss,
            create = { name, picture, onResult -> viewModel.createCategory(name, picture, onResult) },
            importPicture = { uri, onResult -> viewModel.importPicture(uri, onResult) },
            deletePicture = viewModel::deletePicture,
            onCreated = { onDismiss() },
        )
        is CategoryDialogState.Edit -> RedesignEditCategorySheet(
            category = dialog.category,
            viewModel = viewModel,
            onDismiss = onDismiss,
        )
        is CategoryDialogState.Merge -> RedesignMergeDialog(
            source = dialog.category,
            itemCount = dialog.itemCount,
            categories = categories,
            onDismiss = onDismiss,
            onMerge = { targetId ->
                viewModel.merge(
                    sourceId = dialog.category.id,
                    targetId = targetId,
                    keepSourceName = false,
                    keepSourcePicture = false,
                )
                onDismiss()
            },
        )
        is CategoryDialogState.Delete -> RedesignDeleteCategoryDialog(
            category = dialog.category,
            itemCount = dialog.itemCount,
            onDismiss = onDismiss,
            onConfirm = {
                viewModel.deleteCategory(dialog.category.id)
                onDismiss()
            },
        )
    }
}
