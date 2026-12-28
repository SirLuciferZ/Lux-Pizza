package com.lux.app.feature.bookmarks

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.data.repository.CategoryPictureStore
import com.lux.app.domain.model.Category
import com.lux.app.domain.model.CategoryResult
import com.lux.app.domain.model.DoughDraft
import com.lux.app.domain.model.PIZZA_DOUGH_ID
import com.lux.app.domain.model.SaveToggleResult
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.SavedItemType
import com.lux.app.domain.model.isSavedItemVisible
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.SettingsRepository
import com.lux.app.feature.doughmaker.DoughSnackbarHost
import com.lux.app.feature.redesign.RedesignCloseButton
import com.lux.app.feature.redesign.RedesignLightButton
import com.lux.app.feature.redesign.RedesignSheet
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

/** What the category picker should show. [dough] is set when the item is not saved yet. */
data class PickerRequest(
    val ref: SavedItemRef,
    val dough: DoughDraft? = null,
    val title: String? = null,
)

/**
 * Opens the category picker from anywhere in the app. Long-pressing a save icon or a card
 * calls this with the item's [PickerRequest]. Provided once at the app root.
 */
val LocalCategoryPicker = androidx.compose.runtime.staticCompositionLocalOf<(PickerRequest) -> Unit> { {} }

sealed interface PickerEvent {
    /** The picker saved an item that was not saved before, so the snackbar offers UNDO. */
    data class Saved(val change: SaveToggleResult) : PickerEvent
}

@HiltViewModel
class CategoryPickerViewModel @Inject constructor(
    private val repository: BookmarkRepository,
    private val pictureStore: CategoryPictureStore,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _events = MutableSharedFlow<PickerEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val categories: StateFlow<List<Category>> = repository.categories.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    /** Saved items per category, only used to pick the fallback picture for each row. */
    val categoryItems: StateFlow<Map<String, List<SavedItem>>> = combine(
        repository.categories,
        repository.savedItems,
        settingsRepository.settings,
    ) { categories, items, settings ->
        val visibleItems = items.filter { settings.isSavedItemVisible(it) }
        categories.associate { category ->
            category.id to visibleItems.filter { item -> category.id in item.categoryIds }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyMap(),
    )

    fun observeLinks(ref: SavedItemRef): Flow<Set<String>> = repository.observeCategoryIds(ref)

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

    fun importPicture(uri: Uri, onResult: (String?) -> Unit) {
        viewModelScope.launch { onResult(pictureStore.import(uri)) }
    }

    fun deletePicture(path: String?) {
        viewModelScope.launch { pictureStore.delete(path) }
    }

    /** Done: saves the item if needed, then applies the checked categories. */
    fun apply(request: PickerRequest, checked: Set<String>) {
        viewModelScope.launch {
            val result = repository.applyCategories(request.ref, checked, request.dough) ?: return@launch
            if (!result.wasSaved) {
                _events.emit(PickerEvent.Saved(result))
            }
        }
    }

    fun undo(change: SaveToggleResult) {
        viewModelScope.launch { repository.undo(change.snapshot) }
    }
}

/**
 * Bottom sheet with every category: picture, name, "N saved" and a round check.
 * "New category" sits at the top. Unchecking everything keeps a recipe in ALL BOOKMARKS.
 * A dough always stays checked in the built-in Pizza Dough category and cannot be unchecked
 * there. Dismissing without Done changes nothing. Done saves the item when needed and applies
 * the checkboxes.
 */
@Composable
fun CategoryPickerHost(
    request: PickerRequest,
    viewModel: CategoryPickerViewModel,
    onDismiss: () -> Unit,
) {
    val colors = RedesignTheme.colors
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val itemsByCategory by viewModel.categoryItems.collectAsStateWithLifecycle()
    val linksFlow = remember(request.ref) { viewModel.observeLinks(request.ref) }
    val storedLinks by linksFlow.collectAsStateWithLifecycle(initialValue = null)
    val isDough = request.ref.type == SavedItemType.DOUGH
    var checked by remember(request) { mutableStateOf<Set<String>?>(null) }
    var showNewCategory by remember { mutableStateOf(false) }

    // Load the current links once. After that the sheet edits a local copy until Done.
    LaunchedEffect(storedLinks) {
        if (checked == null && storedLinks != null) {
            checked = storedLinks.orEmpty() +
                if (isDough) setOf(PIZZA_DOUGH_ID) else emptySet()
        }
    }

    val subtitle = if (request.title != null) {
        stringResource(R.string.redesign_picker_sub, request.title)
    } else {
        stringResource(R.string.redesign_picker_sub_plain)
    }
    val selectedCount = checked?.size ?: 0

    RedesignSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.redesign_picker_title),
                        style = RedesignType.sheetTitle,
                        color = colors.title,
                    )
                    Text(
                        text = subtitle,
                        style = RedesignType.subtitle,
                        color = colors.gray,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    if (isDough) {
                        Text(
                            text = stringResource(R.string.picker_pizza_dough_locked),
                            style = RedesignType.note,
                            color = colors.gray,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                RedesignCloseButton(onClick = onDismiss)
            }
            Spacer(modifier = Modifier.height(24.dp))

            RedesignNewCategoryRow(onClick = { showNewCategory = true })
            Spacer(modifier = Modifier.height(8.dp))

            if (categories.isEmpty()) {
                Text(
                    text = stringResource(R.string.picker_empty),
                    style = RedesignType.body,
                    color = colors.gray,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(categories, key = { it.id }) { category ->
                        val current = checked.orEmpty()
                        val locked = category.isBuiltIn && isDough
                        RedesignPickerCategoryRow(
                            category = category,
                            items = itemsByCategory[category.id].orEmpty(),
                            checked = if (locked) true else category.id in current,
                            enabled = !locked && checked != null,
                            onCheckedChange = { on ->
                                checked = if (on) current + category.id else current - category.id
                            },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            RedesignLightButton(
                text = stringResource(R.string.redesign_picker_done, selectedCount),
                enabled = checked != null,
                onClick = {
                    val selected = checked ?: return@RedesignLightButton
                    viewModel.apply(request, selected)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showNewCategory) {
        RedesignNewCategorySheet(
            onDismiss = { showNewCategory = false },
            create = { name, picture, onResult -> viewModel.createCategory(name, picture, onResult) },
            importPicture = { uri, onResult -> viewModel.importPicture(uri, onResult) },
            deletePicture = viewModel::deletePicture,
            onCreated = { category -> checked = checked.orEmpty() + category.id },
        )
    }
}

/** Snackbar for the picker: "Saved to Bookmarks" with UNDO when Done saved a new item. */
@Composable
fun PickerSnackbarHost(
    viewModel: CategoryPickerViewModel,
    modifier: Modifier = Modifier,
) {
    val hostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.dough_saved_message)
    val undoLabel = stringResource(R.string.dough_undo)

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is PickerEvent.Saved -> {
                    val result = hostState.showSnackbar(
                        message = savedMessage,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undo(event.change)
                    }
                }
            }
        }
    }
    DoughSnackbarHost(hostState = hostState, modifier = modifier)
}
