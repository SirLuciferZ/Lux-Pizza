package com.lux.app.feature.bookmarks

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxShapes
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.data.repository.CategoryPictureStore
import com.lux.app.domain.model.CATEGORY_NAME_MAX_LENGTH
import com.lux.app.domain.model.Category
import com.lux.app.domain.model.CategoryMergeOutcome
import com.lux.app.domain.model.CategoryMergeUndo
import com.lux.app.domain.model.CategoryResult
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.isSavedItemVisible
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.SettingsRepository
import com.lux.app.feature.doughmaker.DoughPrimaryButton
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.util.Locale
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

    fun createCategory(name: String, onResult: (CategoryResult) -> Unit) {
        viewModelScope.launch { onResult(repository.createCategory(name)) }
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
    val context = androidx.compose.ui.platform.LocalContext.current
    val undoLabel = stringResource(R.string.dough_undo)
    val deletedMessage = stringResource(R.string.category_deleted_message)
    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is CategoryActionEvent.Merged -> {
                    val message = context.getString(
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
    data class Merge(val category: Category) : CategoryDialogState
    data class Delete(val category: Category) : CategoryDialogState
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
        CategoryDialogState.New -> NewCategoryDialog(
            onDismiss = onDismiss,
            create = { name, onResult -> viewModel.createCategory(name, onResult) },
            onCreated = { onDismiss() },
        )
        is CategoryDialogState.Edit -> EditCategoryDialog(
            category = dialog.category,
            viewModel = viewModel,
            onDismiss = onDismiss,
        )
        is CategoryDialogState.Merge -> MergeSheet(
            source = dialog.category,
            categories = categories,
            viewModel = viewModel,
            onDismiss = onDismiss,
        )
        is CategoryDialogState.Delete -> DeleteCategoryDialog(
            category = dialog.category,
            onDismiss = onDismiss,
            onConfirm = {
                viewModel.deleteCategory(dialog.category.id)
                onDismiss()
            },
        )
    }
}

/** Shared text field for category names. Styled with theme tokens only. */
@Composable
fun CategoryNameField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
) {
    val colors = LuxTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = { next ->
            if (next.length <= CATEGORY_NAME_MAX_LENGTH) onValueChange(next)
        },
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        isError = isError,
        shape = RoundedCornerShape(LuxDimens.dialogFieldCorner),
        textStyle = MaterialTheme.typography.titleLarge.copy(color = colors.cardContent),
        placeholder = {
            Text(
                text = stringResource(R.string.category_name_hint).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.titleMedium,
                color = colors.cardMuted,
            )
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.cardContent,
            unfocusedTextColor = colors.cardContent,
            disabledTextColor = colors.cardContent,
            focusedContainerColor = colors.navSurface,
            unfocusedContainerColor = colors.navSurface,
            disabledContainerColor = colors.navSurface,
            cursorColor = colors.cardContent,
            focusedBorderColor = colors.cardContent,
            unfocusedBorderColor = colors.cardMuted,
            disabledBorderColor = colors.cardMuted,
            errorBorderColor = colors.errorText,
            focusedPlaceholderColor = colors.cardMuted,
            unfocusedPlaceholderColor = colors.cardMuted,
        ),
    )
}

/** New category dialog: name only. Max 30 characters, no duplicate names (ignoring case). */
@Composable
fun NewCategoryDialog(
    onDismiss: () -> Unit,
    create: (String, (CategoryResult) -> Unit) -> Unit,
    onCreated: (Category) -> Unit,
) {
    val colors = LuxTheme.colors
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val blankMessage = stringResource(R.string.category_name_blank)
    val longMessage = stringResource(R.string.category_name_too_long)
    val duplicateMessage = stringResource(R.string.category_name_duplicate)

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = colors.cardSurface,
        shape = RoundedCornerShape(LuxDimens.dialogCorner),
        title = {
            Text(
                text = stringResource(R.string.new_category_title).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.cardContent,
            )
        },
        text = {
            Column {
                CategoryNameField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    isError = error != null,
                )
                if (error != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.errorText,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && name.isNotBlank(),
                onClick = {
                    busy = true
                    create(name) { result ->
                        busy = false
                        when (result) {
                            is CategoryResult.Success -> {
                                onCreated(result.category)
                                onDismiss()
                            }
                            CategoryResult.BlankName -> error = blankMessage
                            CategoryResult.NameTooLong -> error = longMessage
                            CategoryResult.DuplicateName -> error = duplicateMessage
                            else -> error = blankMessage
                        }
                    }
                },
            ) {
                Text(
                    text = stringResource(R.string.category_create),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.cardContent,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.category_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.cardMuted,
                )
            }
        },
    )
}

/** Edit dialog: name (locked for the built-in category) and picture from the Android photo picker. */
@Composable
fun EditCategoryDialog(
    category: Category,
    viewModel: CategoryActionsViewModel,
    onDismiss: () -> Unit,
) {
    val colors = LuxTheme.colors
    var name by remember(category.id) { mutableStateOf(category.name) }
    var picture by remember(category.id) { mutableStateOf(category.pictureUri) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val blankMessage = stringResource(R.string.category_name_blank)
    val longMessage = stringResource(R.string.category_name_too_long)
    val duplicateMessage = stringResource(R.string.category_name_duplicate)

    // A picture picked but not saved yet is removed when the dialog closes.
    val dismiss: () -> Unit = {
        if (picture != category.pictureUri) viewModel.deletePicture(picture)
        onDismiss()
    }

    val pickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.importPicture(uri) { path ->
                if (path != null) {
                    val previousNew = picture
                    picture = path
                    if (previousNew != category.pictureUri) viewModel.deletePicture(previousNew)
                }
            }
        }
    }

    val nameChanged = !category.isBuiltIn && name.trim() != category.name
    val canSave = !busy && (category.isBuiltIn || name.isNotBlank())

    AlertDialog(
        onDismissRequest = { if (!busy) dismiss() },
        containerColor = colors.cardSurface,
        shape = RoundedCornerShape(LuxDimens.dialogCorner),
        title = {
            Text(
                text = stringResource(R.string.edit_category_title).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.cardContent,
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                CategoryNameField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    enabled = !category.isBuiltIn,
                    isError = error != null,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        if (category.isBuiltIn) {
                            R.string.edit_category_built_in_name
                        } else {
                            R.string.edit_category_no_picture
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.cardMuted,
                )
                if (error != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.errorText,
                    )
                }
                Spacer(modifier = Modifier.height(LuxDimens.sheetButtonGap))
                Text(
                    text = stringResource(R.string.edit_category_picture),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.cardMuted,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val current = picture
                    if (current != null) {
                        AsyncImage(
                            model = File(current),
                            contentDescription = stringResource(
                                R.string.cd_category_picture,
                                stringResource(R.string.edit_category_picture),
                            ),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(LuxDimens.categoryCoverSize)
                                .clip(RoundedCornerShape(LuxDimens.categoryCoverCorner))
                                .background(colors.categoryPicturePlaceholder),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(LuxDimens.categoryCoverSize)
                                .clip(RoundedCornerShape(LuxDimens.categoryCoverCorner))
                                .background(colors.categoryPicturePlaceholder),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        TextButton(
                            onClick = {
                                pickLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.edit_category_choose_picture),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.cardContent,
                            )
                        }
                        if (picture != null) {
                            TextButton(onClick = { picture = null }) {
                                Text(
                                    text = stringResource(R.string.edit_category_remove_picture),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.errorText,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    busy = true
                    viewModel.updateCategory(category.id, name, picture) { result ->
                        busy = false
                        when (result) {
                            is CategoryResult.Success -> {
                                // The old picture file is no longer used.
                                if (category.pictureUri != picture) viewModel.deletePicture(category.pictureUri)
                                onDismiss()
                            }
                            CategoryResult.BlankName -> error = blankMessage
                            CategoryResult.NameTooLong -> error = longMessage
                            CategoryResult.DuplicateName -> error = duplicateMessage
                            else -> error = blankMessage
                        }
                    }
                },
            ) {
                Text(
                    text = stringResource(R.string.category_save),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (canSave) colors.cardContent else colors.cardMuted,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = dismiss) {
                Text(
                    text = stringResource(R.string.category_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.cardMuted,
                )
            }
        },
    )
}

@Composable
private fun DeleteCategoryDialog(
    category: Category,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = LuxTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        shape = RoundedCornerShape(LuxDimens.dialogCorner),
        title = {
            Text(
                text = stringResource(
                    R.string.delete_category_title,
                    category.name.uppercase(Locale.getDefault()),
                ),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.cardContent,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.delete_category_body),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.cardMuted,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.delete_category_confirm),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.errorText,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.category_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.cardMuted,
                )
            }
        },
    )
}

private enum class MergeStep { SELECT, CHOOSE, CONFIRM }

/**
 * Merge flow in one bottom sheet:
 * 1. choose the second category,
 * 2. choose which name and picture to keep,
 * 3. confirm, with the number of items the merged category will hold.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MergeSheet(
    source: Category,
    categories: List<Category>,
    viewModel: CategoryActionsViewModel,
    onDismiss: () -> Unit,
) {
    val colors = LuxTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var step by remember(source.id) { mutableStateOf(MergeStep.SELECT) }
    var targetId by remember(source.id) { mutableStateOf<String?>(null) }
    var keepSourceName by remember(source.id) { mutableStateOf(true) }
    var keepSourcePicture by remember(source.id) { mutableStateOf(true) }
    val others = categories.filter { it.id != source.id }
    val target = others.firstOrNull { it.id == targetId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface,
        contentColor = colors.cardContent,
        shape = RoundedCornerShape(topStart = LuxDimens.sheetCorner, topEnd = LuxDimens.sheetCorner),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.merge_title).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.cardContent,
            )
            Spacer(modifier = Modifier.height(LuxDimens.sheetButtonGap))
            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "mergeStep",
            ) { current ->
                when (current) {
                    MergeStep.SELECT -> Column {
                        Text(
                            text = stringResource(R.string.merge_pick_target),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.cardMuted,
                        )
                        Spacer(modifier = Modifier.height(LuxDimens.sheetButtonGap))
                        if (others.isEmpty()) {
                            Text(
                                text = stringResource(R.string.merge_no_targets),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.cardContent,
                            )
                        } else {
                            LazyColumn(modifier = Modifier.heightIn(max = LuxDimens.pickerSheetMaxHeight)) {
                                items(others, key = { it.id }) { category ->
                                    MergeTargetRow(
                                        category = category,
                                        onClick = {
                                            targetId = category.id
                                            val survivorIsSource = source.isBuiltIn
                                            keepSourceName = survivorIsSource
                                            keepSourcePicture = survivorIsSource
                                            step = MergeStep.CHOOSE
                                        },
                                        modifier = Modifier.padding(vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }

                    MergeStep.CHOOSE -> if (target != null) {
                        val survivor = if (source.isBuiltIn) source else target
                        val nameLocked = survivor.isBuiltIn
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            Text(
                                text = stringResource(R.string.merge_keep_title),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.cardMuted,
                            )
                            Spacer(modifier = Modifier.height(LuxDimens.sheetButtonGap))
                            if (nameLocked) {
                                Text(
                                    text = stringResource(R.string.merge_built_in_name_note),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.cardMuted,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            Text(
                                text = stringResource(R.string.merge_name_label, source.name.uppercase(Locale.getDefault())),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.cardMuted,
                            )
                            MergeNameOption(
                                label = source.name,
                                selected = if (nameLocked) source.isBuiltIn else keepSourceName,
                                enabled = !nameLocked,
                                onClick = { keepSourceName = true },
                            )
                            MergeNameOption(
                                label = target.name,
                                selected = if (nameLocked) target.isBuiltIn else !keepSourceName,
                                enabled = !nameLocked,
                                onClick = { keepSourceName = false },
                            )
                            Spacer(modifier = Modifier.height(LuxDimens.sheetButtonGap))
                            Text(
                                text = stringResource(R.string.merge_picture_label, source.name.uppercase(Locale.getDefault())),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.cardMuted,
                            )
                            MergePictureOption(
                                category = source,
                                viewModel = viewModel,
                                selected = keepSourcePicture,
                                onClick = { keepSourcePicture = true },
                            )
                            MergePictureOption(
                                category = target,
                                viewModel = viewModel,
                                selected = !keepSourcePicture,
                                onClick = { keepSourcePicture = false },
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                TextButton(
                                    onClick = { step = MergeStep.SELECT },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = stringResource(R.string.category_cancel),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.cardMuted,
                                    )
                                }
                                DoughPrimaryButton(
                                    text = stringResource(R.string.merge_next),
                                    onClick = { step = MergeStep.CONFIRM },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    MergeStep.CONFIRM -> if (target != null) {
                        val survivor = if (source.isBuiltIn) source else target
                        val absorbed = if (survivor.id == source.id) target else source
                        val count by produceState<Int?>(initialValue = null, source.id, target.id) {
                            value = viewModel.mergedItemCount(source.id, target.id)
                        }
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            Text(
                                text = stringResource(
                                    R.string.merge_confirm_title,
                                    absorbed.name,
                                    survivor.name,
                                ),
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.cardContent,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val itemCount = count
                            if (itemCount != null) {
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.merge_confirm_count,
                                        itemCount,
                                        itemCount,
                                        survivor.name,
                                    ),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.cardMuted,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.merge_confirm_undo_note),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.cardMuted,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.category_cancel),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.cardMuted,
                                    )
                                }
                                DoughPrimaryButton(
                                    text = stringResource(R.string.merge_confirm_button),
                                    onClick = {
                                        viewModel.merge(
                                            sourceId = source.id,
                                            targetId = target.id,
                                            keepSourceName = keepSourceName,
                                            keepSourcePicture = keepSourcePicture,
                                        )
                                        onDismiss()
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MergeTargetRow(
    category: Category,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = LuxDimens.pickerRowHeight)
            .clip(LuxShapes.card)
            .background(colors.navSurface)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryPicture(
            category = category,
            items = emptyList(),
            modifier = Modifier.size(LuxDimens.pickerPicture),
            corner = LuxDimens.pickerPictureCorner,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = category.name.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.cardContent,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MergeNameOption(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .selectable(
                selected = selected,
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.cardContent,
                unselectedColor = colors.cardMuted,
                disabledSelectedColor = colors.cardContent,
                disabledUnselectedColor = colors.cardMuted,
            ),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = if (enabled) colors.cardContent else colors.cardMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MergePictureOption(
    category: Category,
    viewModel: CategoryActionsViewModel,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    val itemsFlow = remember(category.id) { viewModel.categoryItems(category.id) }
    val items by itemsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.cardContent,
                unselectedColor = colors.cardMuted,
            ),
        )
        Spacer(modifier = Modifier.width(6.dp))
        CategoryPicture(
            category = category,
            items = items,
            modifier = Modifier.size(LuxDimens.categoryCoverSize),
            corner = LuxDimens.categoryCoverCorner,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = category.name,
            style = MaterialTheme.typography.titleLarge,
            color = colors.cardContent,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
