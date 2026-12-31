package com.lux.app.feature.bookmarks

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.luxInputFontFamily
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.model.CATEGORY_NAME_MAX_LENGTH
import com.lux.app.domain.model.Category
import com.lux.app.domain.model.CategoryResult
import com.lux.app.domain.model.SavedItem
import com.lux.app.feature.redesign.RedesignActionRow
import com.lux.app.feature.redesign.RedesignConfirmCard
import com.lux.app.feature.redesign.RedesignLightButton
import com.lux.app.feature.redesign.RedesignSelectRow
import com.lux.app.feature.redesign.RedesignSheet
import com.lux.app.feature.redesign.RedesignSheetHeader
import com.lux.app.feature.redesign.savedCountLabel
import java.io.File

private val PickerRowName: TextStyle
    @Composable @ReadOnlyComposable get() = RedesignType.rowTitle.copy(fontSize = 18.sp, lineHeight = 22.sp)
private val FieldText: TextStyle
    @Composable @ReadOnlyComposable get() = RedesignType.settingLabel.copy(fontWeight = FontWeight.SemiBold)

/** Picker row: 76 high, radius 24, picture 56, name 18/800, "N saved", round check on the right. */
@Composable
fun RedesignPickerCategoryRow(
    category: Category,
    items: List<SavedItem>,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(24.dp)
    val model = remember(category.pictureUri, items) { categoryImageModel(category, items) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(shape)
            .background(if (checked) colors.red else colors.card, shape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Checkbox,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.dark),
        ) {
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(modifier = Modifier.width(13.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        ) {
            Text(
                text = category.name,
                style = PickerRowName,
                color = if (checked) colors.onRed else colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = savedCountLabel(items.size),
                style = RedesignType.note,
                color = if (checked) colors.onRedMuted else colors.gray,
                maxLines = 1,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .then(
                    if (checked) {
                        Modifier.background(colors.light, CircleShape)
                    } else {
                        Modifier.border(2.dp, colors.gray, CircleShape)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.onLight,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Light "New category" row: 76 high, radius 24, dark 56 square with a plus, 18/800 dark text. */
@Composable
fun RedesignNewCategoryRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(shape)
            .background(colors.light, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.dark),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = colors.onDark,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(modifier = Modifier.width(13.dp))
        Text(
            text = stringResource(R.string.redesign_picker_new_category),
            style = PickerRowName,
            color = colors.onLight,
            maxLines = 1,
        )
    }
}

/** Rounded name field: 56 high, radius 20, field background, 15/600 text, gray placeholder. */
@Composable
fun RedesignCategoryNameField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    placeholder: String = stringResource(R.string.redesign_category_name_hint),
    maxLength: Int = CATEGORY_NAME_MAX_LENGTH,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(20.dp)
    BasicTextField(
        value = value,
        onValueChange = { next ->
            if (next.length <= maxLength) onValueChange(next)
        },
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        textStyle = FieldText.copy(
            color = if (enabled) colors.fieldText else colors.gray,
            fontFamily = luxInputFontFamily(value),
        ),
        cursorBrush = SolidColor(colors.fieldText),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(shape)
                    .background(colors.fieldBackground, shape)
                    .then(
                        if (isError) {
                            Modifier.border(1.dp, colors.red, shape)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = FieldText,
                        color = colors.gray,
                        maxLines = 1,
                    )
                }
                inner()
            }
        },
    )
}

/** 132dp rounded-square picture box with a label under it. */
@Composable
fun CategoryPicturePicker(
    model: Any?,
    description: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showAddIcon: Boolean = false,
    onRemove: (() -> Unit)? = null,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(32.dp)
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(132.dp)
                .clip(shape)
                .background(colors.card, shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = description,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (showAddIcon) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colors.title,
                    modifier = Modifier.size(44.dp),
                )
            }
        }
        Text(
            text = label,
            style = RedesignType.subtitle,
            color = colors.gray,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
        if (onRemove != null) {
            Text(
                text = stringResource(R.string.redesign_category_remove_picture),
                style = RedesignType.note,
                color = colors.gray,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onRemove,
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * New category sheet: title, subtitle, big picture picker, name field and a light Create button.
 * [create] receives the name and the imported picture path (or null).
 */
@Composable
fun RedesignNewCategorySheet(
    onDismiss: () -> Unit,
    create: (String, String?, (CategoryResult) -> Unit) -> Unit,
    importPicture: (Uri, (String?) -> Unit) -> Unit,
    deletePicture: (String?) -> Unit,
    onCreated: (Category) -> Unit,
) {
    val colors = RedesignTheme.colors
    var name by remember { mutableStateOf("") }
    var picture by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val blankMessage = stringResource(R.string.category_name_blank)
    val longMessage = stringResource(R.string.category_name_too_long)
    val duplicateMessage = stringResource(R.string.category_name_duplicate)
    val pictureDescription = stringResource(R.string.cd_category_picture, stringResource(R.string.redesign_new_category_title))

    val dismiss: () -> Unit = {
        if (!busy) {
            if (picture != null) deletePicture(picture)
            onDismiss()
        }
    }

    val pickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            importPicture(uri) { path ->
                if (path != null) {
                    val previous = picture
                    picture = path
                    if (previous != null) deletePicture(previous)
                }
            }
        }
    }
    val pick: () -> Unit = {
        pickLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    RedesignSheet(onDismiss = dismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 40.dp),
        ) {
            RedesignSheetHeader(
                title = stringResource(R.string.redesign_new_category_title),
                subtitle = stringResource(R.string.redesign_new_category_sub),
                onClose = dismiss,
            )
            Spacer(modifier = Modifier.height(24.dp))
            CategoryPicturePicker(
                model = picture?.let { File(it) },
                description = pictureDescription,
                label = stringResource(
                    if (picture == null) R.string.redesign_category_add_picture else R.string.redesign_category_change_picture,
                ),
                onClick = pick,
                showAddIcon = true,
            )
            Spacer(modifier = Modifier.height(24.dp))
            RedesignCategoryNameField(
                value = name,
                onValueChange = {
                    name = it
                    error = null
                },
                enabled = !busy,
                isError = error != null,
            )
            if (error != null) {
                Text(
                    text = error.orEmpty(),
                    style = RedesignType.note,
                    color = colors.red,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            RedesignLightButton(
                text = stringResource(R.string.redesign_category_create),
                enabled = !busy && name.isNotBlank(),
                onClick = {
                    busy = true
                    create(name, picture) { result ->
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
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Edit category sheet: title, "<name> · N saved", picture with Change / Remove, name field
 * (locked for the built-in category) and a light Save changes button.
 */
@Composable
fun RedesignEditCategorySheet(
    category: Category,
    viewModel: CategoryActionsViewModel,
    onDismiss: () -> Unit,
) {
    val colors = RedesignTheme.colors
    var name by remember(category.id) { mutableStateOf(category.name) }
    var picture by remember(category.id) { mutableStateOf(category.pictureUri) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val blankMessage = stringResource(R.string.category_name_blank)
    val longMessage = stringResource(R.string.category_name_too_long)
    val duplicateMessage = stringResource(R.string.category_name_duplicate)
    val itemsFlow = remember(category.id) { viewModel.categoryItems(category.id) }
    val items by itemsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val pictureDescription = stringResource(R.string.cd_category_picture, category.name)

    // A picture picked but not saved yet is removed when the sheet closes.
    val dismiss: () -> Unit = {
        if (!busy) {
            if (picture != category.pictureUri) viewModel.deletePicture(picture)
            onDismiss()
        }
    }

    val pickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.importPicture(uri) { path ->
                if (path != null) {
                    val previous = picture
                    picture = path
                    if (previous != null && previous != category.pictureUri) viewModel.deletePicture(previous)
                }
            }
        }
    }
    val pick: () -> Unit = {
        pickLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    val model: Any? = picture?.takeIf { it.isNotBlank() }?.let { File(it) }
        ?: categoryImageModel(category.copy(pictureUri = null), items)
    val canSave = !busy && (category.isBuiltIn || name.isNotBlank())

    RedesignSheet(onDismiss = dismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 40.dp),
        ) {
            RedesignSheetHeader(
                title = stringResource(R.string.redesign_edit_category_title),
                subtitle = stringResource(R.string.redesign_edit_category_sub, category.name, items.size),
                onClose = dismiss,
            )
            Spacer(modifier = Modifier.height(24.dp))
            CategoryPicturePicker(
                model = model,
                description = pictureDescription,
                label = stringResource(R.string.redesign_category_change_picture),
                onClick = pick,
                onRemove = if (picture != null) {
                    { picture = null }
                } else {
                    null
                },
            )
            Spacer(modifier = Modifier.height(24.dp))
            RedesignCategoryNameField(
                value = name,
                onValueChange = {
                    name = it
                    error = null
                },
                enabled = !category.isBuiltIn && !busy,
                isError = error != null,
            )
            if (category.isBuiltIn) {
                Text(
                    text = stringResource(R.string.edit_category_built_in_name),
                    style = RedesignType.note,
                    color = colors.gray,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                )
            }
            if (error != null) {
                Text(
                    text = error.orEmpty(),
                    style = RedesignType.note,
                    color = colors.red,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            RedesignLightButton(
                text = stringResource(R.string.redesign_edit_category_save),
                enabled = canSave,
                onClick = {
                    busy = true
                    viewModel.updateCategory(category.id, name, picture) { result ->
                        busy = false
                        when (result) {
                            is CategoryResult.Success -> {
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
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Long-press action sheet for a category: Edit, Merge, Delete (built-in has Edit only). */
@Composable
fun RedesignCategoryActionSheet(
    category: Category,
    itemCount: Int,
    onEdit: () -> Unit,
    onMerge: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    RedesignSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 40.dp),
        ) {
            RedesignSheetHeader(
                title = category.name,
                subtitle = savedCountLabel(itemCount),
                onClose = onDismiss,
            )
            Spacer(modifier = Modifier.height(24.dp))
            RedesignActionRow(
                title = stringResource(R.string.category_actions_edit),
                subtitle = stringResource(R.string.redesign_category_edit_sub),
                onClick = {
                    onDismiss()
                    onEdit()
                },
            )
            if (!category.isBuiltIn) {
                Spacer(modifier = Modifier.height(8.dp))
                RedesignActionRow(
                    title = stringResource(R.string.category_actions_merge),
                    subtitle = stringResource(R.string.redesign_category_merge_sub),
                    onClick = {
                        onDismiss()
                        onMerge()
                    },
                )
                Spacer(modifier = Modifier.height(8.dp))
                RedesignActionRow(
                    title = stringResource(R.string.category_actions_delete),
                    subtitle = stringResource(R.string.redesign_category_delete_sub),
                    onClick = {
                        onDismiss()
                        onDelete()
                    },
                    destructive = true,
                )
            }
        }
    }
}

/** Confirm delete card: "Delete <name>?" / "The N recipes stay saved. Only the category is removed." */
@Composable
fun RedesignDeleteCategoryDialog(
    category: Category,
    itemCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    RedesignConfirmCard(
        title = stringResource(R.string.redesign_delete_category_title, category.name),
        body = pluralStringResource(R.plurals.redesign_delete_category_body, itemCount, itemCount),
        confirmLabel = stringResource(R.string.redesign_delete_category_confirm),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

/**
 * Single merge dialog: "Merge <name>", "Its N recipes move into the category you pick.",
 * selectable target rows (built-in Pizza Dough is never a target) and a hold-to-confirm Merge.
 */
@Composable
fun RedesignMergeDialog(
    source: Category,
    itemCount: Int,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onMerge: (targetId: String) -> Unit,
) {
    val targets = remember(categories, source.id) {
        categories.filter { it.id != source.id && !it.isBuiltIn }
    }
    var selectedId by remember(source.id) { mutableStateOf(targets.firstOrNull()?.id) }
    RedesignConfirmCard(
        title = stringResource(R.string.redesign_merge_category_title, source.name),
        body = if (targets.isEmpty()) {
            stringResource(R.string.redesign_merge_no_targets)
        } else {
            pluralStringResource(R.plurals.redesign_merge_category_body, itemCount, itemCount)
        },
        confirmLabel = stringResource(R.string.redesign_merge_category_confirm),
        confirmEnabled = selectedId != null,
        onConfirm = { selectedId?.let(onMerge) },
        onDismiss = onDismiss,
        extraContent = if (targets.isEmpty()) {
            null
        } else {
            {
                Column(
                    modifier = Modifier
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    targets.forEach { target ->
                        RedesignSelectRow(
                            text = target.name,
                            selected = target.id == selectedId,
                            onClick = { selectedId = target.id },
                        )
                    }
                }
            }
        },
    )
}
