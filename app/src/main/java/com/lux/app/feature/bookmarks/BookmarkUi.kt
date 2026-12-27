package com.lux.app.feature.bookmarks

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.component.pressScale
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxShapes
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.dough.DoughRecipeCatalog
import com.lux.app.domain.dough.DoughRecipeDefinition
import com.lux.app.domain.dough.SavedDoughRecipe
import com.lux.app.domain.model.Category
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemContent
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.SavedItemType
import com.lux.app.feature.components.RecipeCard
import com.lux.app.feature.components.RecipeCardMode
import com.lux.app.feature.components.isPlaceholderImageRef
import com.lux.app.feature.doughmaker.DoughFormat
import com.lux.app.feature.education.SavedLessonCard
import com.lux.app.feature.ingredient.MadeIngredientCard
import com.lux.app.feature.redesign.RedesignPhotoCard
import com.lux.app.feature.redesign.RedesignSavedBadge
import com.lux.app.feature.redesign.recipeMeta
import com.lux.app.feature.redesign.recipeTitle
import com.lux.app.feature.redesign.rememberRecipeImageModel
import com.lux.app.feature.redesign.savedCountLabel
import java.io.File
import kotlin.math.roundToInt

/** A category and the saved items in it, newest saved first. Used for the tile picture fallback. */
data class CategoryWithItems(
    val category: Category,
    val items: List<SavedItem>,
)

/** Column count for grids: 2 on phones, 3 or 4 on tablets and in landscape. */
fun gridColumnsFor(availableWidth: Dp): Int = (
    (availableWidth + LuxDimens.gridGapHorizontal) /
        (LuxDimens.gridColumnTargetWidth + LuxDimens.gridGapHorizontal)
    ).roundToInt().coerceIn(LuxDimens.gridColumnsMin, LuxDimens.gridColumnsMax)

/** The dough recipe definition that a saved dough uses. */
fun doughDefinitionFor(dough: SavedDoughRecipe): DoughRecipeDefinition =
    DoughRecipeCatalog.find(dough.config.recipeId)

/** Photo for a saved dough: the recipe's own image, or the bundled placeholder picture. */
fun doughImageModel(definition: DoughRecipeDefinition): Any =
    definition.imageRef?.takeIf { it.isNotBlank() } ?: R.drawable.dough_placeholder

/** Name of a saved item, for search and accessibility. Dough names come from the dough recipes. */
fun savedItemName(context: Context, item: SavedItem): String = when (val content = item.content) {
    is SavedItemContent.RecipeItem -> content.recipe.name
    is SavedItemContent.DoughItem -> context.getString(doughDefinitionFor(content.dough).nameRes)
    is SavedItemContent.MadeIngredientItem -> context.getString(content.ingredient.nameRes)
    is SavedItemContent.LessonItem -> content.lesson.title
}

/** Photo of a saved item, or null when it is not ready yet. */
fun savedItemImageModel(item: SavedItem): Any? = when (val content = item.content) {
    is SavedItemContent.RecipeItem -> content.recipe.imageRef
    is SavedItemContent.DoughItem -> doughImageModel(doughDefinitionFor(content.dough))
    is SavedItemContent.MadeIngredientItem -> content.ingredient.imageRef
    is SavedItemContent.LessonItem -> content.lesson.thumbnailUrl
}

/** Category picture: chosen photo, else the first saved item's photo, else a gray square. */
@Composable
fun CategoryPicture(
    category: Category,
    items: List<SavedItem>,
    modifier: Modifier = Modifier,
    corner: Dp = LuxDimens.categoryPictureCorner,
) {
    val colors = LuxTheme.colors
    val model: Any? = category.pictureUri?.takeIf { it.isNotBlank() }?.let { File(it) }
        ?: items.firstNotNullOfOrNull { item -> savedItemImageModel(item) }
    val shape = RoundedCornerShape(corner)
    val description = stringResource(R.string.cd_category_picture, category.name)
    if (model != null) {
        AsyncImage(
            model = model,
            contentDescription = description,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(shape)
                .background(colors.categoryPicturePlaceholder),
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(colors.categoryPicturePlaceholder),
        )
    }
}

/**
 * One category tile: rounded square picture on the left, name on the right.
 * Tap opens the category. Long-press opens the Edit / Merge / Delete menu, and TalkBack
 * gets the same menu through a custom action.
 */
@Composable
fun CategoryTile(
    category: Category,
    items: List<SavedItem>,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onMerge: () -> Unit,
    onDelete: () -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val actionsLabel = stringResource(R.string.cd_category_actions)
    var menuOpen by remember(category.id) { mutableStateOf(false) }
    val openMenu: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        menuOpen = true
    }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = LuxDimens.categoryTileHeight)
                .pressScale(
                    interactionSource = interactionSource,
                    pressedScale = if (animationsEnabled) 0.96f else 1f,
                )
                .clip(LuxShapes.card)
                .background(colors.cardSurface)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onLongClickLabel = actionsLabel,
                    onLongClick = openMenu,
                    onClick = onClick,
                )
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(actionsLabel) {
                            openMenu()
                            true
                        },
                    )
                }
                .padding(LuxDimens.categoryTilePadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryPicture(
                category = category,
                items = items,
                modifier = Modifier.size(LuxDimens.categoryPicture),
            )
            Spacer(modifier = Modifier.width(LuxDimens.categoryTileGap))
            Text(
                text = category.name.uppercase(),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.cardContent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            shape = RoundedCornerShape(LuxDimens.categoryMenuCorner),
            containerColor = colors.cardSurface,
        ) {
            val itemColors = MenuDefaults.itemColors(
                textColor = colors.cardContent,
                leadingIconColor = colors.cardContent,
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.category_actions_edit)) },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                colors = itemColors,
                onClick = {
                    menuOpen = false
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.category_actions_merge)) },
                leadingIcon = { Icon(Icons.Rounded.Merge, contentDescription = null) },
                colors = itemColors,
                onClick = {
                    menuOpen = false
                    onMerge()
                },
            )
            // The built-in Pizza Dough category can never be deleted.
            if (!category.isBuiltIn) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.category_actions_delete),
                            color = colors.errorText,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.errorText,
                        )
                    },
                    colors = itemColors,
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

/**
 * Grid-size card for a saved dough. It has the recipe card layout, but the bottom row shows
 * pizza count, size and style in place of the stars and cook time.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DoughCard(
    dough: SavedDoughRecipe,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = rememberAnimationsEnabled(),
) {
    val colors = LuxTheme.colors
    val haptic = LocalHapticFeedback.current
    val picker = LocalCategoryPicker.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val definition = doughDefinitionFor(dough)
    val name = stringResource(definition.nameRes).uppercase()
    val imageModel = remember(definition.imageRef) { doughImageModel(definition) }
    val photoDescription = stringResource(R.string.cd_saved_dough_photo, name)
    val extraHeight = LuxDimens.cardFontScaleExtra * ((density.fontScale - 1f).coerceIn(0f, 1f))
    val chooseCategoriesLabel = stringResource(R.string.cd_choose_categories)
    val pickDough: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        picker(PickerRequest(SavedItemRef.dough(dough.config.configKey)))
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val minHeight = maxWidth / LuxDimens.cardGridAspectRatio + extraHeight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .pressScale(
                    interactionSource = interactionSource,
                    pressedScale = if (animationsEnabled) LuxDimens.cardPressScale else 1f,
                )
                .clip(LuxShapes.card)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onLongClickLabel = chooseCategoriesLabel,
                    onLongClick = pickDough,
                    onClick = onClick,
                )
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(chooseCategoriesLabel) {
                            pickDough()
                            true
                        },
                    )
                },
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.cardImagePlaceholder),
            )
            AsyncImage(
                model = imageModel,
                contentDescription = photoDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.42f to Color.Transparent,
                            0.70f to colors.scrim.copy(alpha = 0.72f),
                            1f to colors.scrim.copy(alpha = 0.96f),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(LuxDimens.gridCardPadding),
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.overlayPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.size(LuxDimens.gridTitleToInfo))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(LuxDimens.gridInfoGap),
                    verticalArrangement = Arrangement.spacedBy(LuxDimens.gridInfoRowGap),
                ) {
                    val infoStyle = MaterialTheme.typography.labelMedium
                    Text(
                        text = pluralStringResource(
                            R.plurals.dough_card_pizzas,
                            dough.config.count,
                            dough.config.count,
                        ).uppercase(),
                        style = infoStyle,
                        color = colors.overlayPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = DoughFormat.formatPizzaSize(
                            context,
                            dough.config.sizeInches,
                            LocalAppSettings.current.lengthUnit,
                        ).uppercase(),
                        style = infoStyle,
                        color = colors.overlayPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = DoughFormat.styleLabel(context, dough.config.style)
                            .uppercase(),
                        style = infoStyle,
                        color = colors.overlayPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/** One card for a bookmarked recipe or a saved dough. */
@Composable
fun SavedItemCard(
    item: SavedItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = rememberAnimationsEnabled(),
    starStartDelayMillis: Long = 140L,
) {
    when (val content = item.content) {
        is SavedItemContent.RecipeItem -> RecipeCard(
            recipe = content.recipe,
            mode = RecipeCardMode.GRID,
            onClick = onClick,
            animationsEnabled = animationsEnabled,
            starStartDelayMillis = starStartDelayMillis,
            modifier = modifier,
        )
        is SavedItemContent.DoughItem -> DoughCard(
            dough = content.dough,
            onClick = onClick,
            animationsEnabled = animationsEnabled,
            modifier = modifier,
        )
        is SavedItemContent.MadeIngredientItem -> MadeIngredientCard(
            ingredient = content.ingredient,
            onClick = onClick,
            animationsEnabled = animationsEnabled,
            modifier = modifier,
        )
        is SavedItemContent.LessonItem -> SavedLessonCard(content.lesson, onClick, modifier)
    }
}

/**
 * Save button with the shared rules: a tap saves or removes the item, a long-press opens the
 * category picker. The icon pops in when saved and shrinks away when removed.
 */
@Composable
fun SaveToggleButton(
    isSaved: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = LuxDimens.doughHeaderIcon,
    tint: Color = LuxTheme.colors.topBarContent,
) {
    val colors = LuxTheme.colors
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && animationsEnabled) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "savePressScale",
    )
    val burst = remember { Animatable(0f) }
    var previousSaved by remember { mutableStateOf(isSaved) }
    LaunchedEffect(isSaved, animationsEnabled) {
        if (isSaved && !previousSaved && animationsEnabled) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
        previousSaved = isSaved
    }
    val description = stringResource(
        if (isSaved) R.string.dough_remove_saved_cd else R.string.dough_save_cd,
    )
    val longClickLabel = stringResource(R.string.cd_choose_categories)

    Box(
        modifier = modifier
            .size(LuxDimens.doughIconButton)
            .pressScale(
                interactionSource = interactionSource,
                pressedScale = if (animationsEnabled) 0.86f else 1f,
            )
            .clip(androidx.compose.foundation.shape.CircleShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onLongClickLabel = longClickLabel,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
                onClick = onClick,
            )
            .semantics {
                contentDescription = description
                customActions = listOf(
                    CustomAccessibilityAction(longClickLabel) {
                        onLongClick()
                        true
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (burst.value > 0f && burst.value < 1f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val progress = burst.value
                val center = Offset(size.width / 2f, size.height / 2f)
                val inner = 13.dp.toPx() + 8.dp.toPx() * progress
                val outer = inner + 5.dp.toPx()
                val alpha = (1f - progress).coerceIn(0f, 1f)
                for (index in 0 until 8) {
                    val angle = Math.toRadians((index * 45.0))
                    val direction = Offset(
                        x = kotlin.math.cos(angle).toFloat(),
                        y = kotlin.math.sin(angle).toFloat(),
                    )
                    drawLine(
                        color = colors.topBarContent.copy(alpha = alpha),
                        start = center + direction * inner,
                        end = center + direction * outer,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        Box(modifier = Modifier.graphicsLayer { scaleX = pressScale; scaleY = pressScale }) {
            AnimatedContent(
                targetState = isSaved,
                transitionSpec = {
                    if (animationsEnabled) {
                        (scaleIn(initialScale = 0.6f, animationSpec = tween(200)) +
                            fadeIn(animationSpec = tween(150))) togetherWith
                            (scaleOut(targetScale = 0.6f, animationSpec = tween(140)) +
                                fadeOut(animationSpec = tween(110)))
                    } else {
                        fadeIn(animationSpec = tween(0)) togetherWith fadeOut(animationSpec = tween(0))
                    }
                },
                label = "saveIconSwap",
            ) { saved ->
                Icon(
                    painter = painterResource(
                        if (saved) R.drawable.ic_dough_bookmark_filled else R.drawable.ic_dough_bookmark_outline,
                    ),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

/** Checkbox that animates its fill and tick, used by the category picker and merge sheet. */
@Composable
fun AnimatedCheckbox(
    checked: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val fill by animateColorAsState(
        targetValue = if (checked) colors.accent else Color.Transparent,
        animationSpec = tween(if (animationsEnabled) 180 else 0),
        label = "checkboxFill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.cardMuted,
        animationSpec = tween(if (animationsEnabled) 180 else 0),
        label = "checkboxBorder",
    )
    Box(
        modifier = modifier
            .size(LuxDimens.pickerCheckbox)
            .clip(RoundedCornerShape(6.dp))
            .background(fill)
            .border(2.dp, borderColor, RoundedCornerShape(6.dp))
            .graphicsLayer { alpha = if (enabled) 1f else 0.6f },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = checked,
            enter = if (animationsEnabled) {
                scaleIn(initialScale = 0.5f, animationSpec = spring(dampingRatio = 0.6f)) +
                    fadeIn(animationSpec = tween(140))
            } else {
                scaleIn(initialScale = 1f) + fadeIn(animationSpec = tween(0))
            },
            exit = if (animationsEnabled) {
                scaleOut(targetScale = 0.5f, animationSpec = tween(120)) +
                    fadeOut(animationSpec = tween(100))
            } else {
                fadeOut(animationSpec = tween(0))
            },
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.onAccent,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** Checkbox row: picture, name, checkbox. Whole row toggles, with a checkbox role for TalkBack. */
@Composable
fun CategoryCheckRow(
    category: Category,
    items: List<SavedItem>,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = LuxDimens.pickerRowHeight)
            .clip(LuxShapes.card)
            .toggleableRow(
                checked = checked,
                enabled = enabled,
                interactionSource = interactionSource,
                onCheckedChange = onCheckedChange,
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryPicture(
            category = category,
            items = items,
            modifier = Modifier.size(LuxDimens.pickerPicture),
            corner = LuxDimens.pickerPictureCorner,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = category.name.uppercase(),
            style = MaterialTheme.typography.headlineSmall,
            color = if (enabled) colors.cardContent else colors.cardMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        AnimatedCheckbox(checked = checked, enabled = enabled)
    }
}

@Composable
private fun Modifier.toggleableRow(
    checked: Boolean,
    enabled: Boolean,
    interactionSource: MutableInteractionSource,
    onCheckedChange: (Boolean) -> Unit,
): Modifier = this.toggleable(
    value = checked,
    enabled = enabled,
    role = Role.Checkbox,
    interactionSource = interactionSource,
    indication = LocalIndication.current,
    onValueChange = onCheckedChange,
)

/** Category picture for the redesigned card: chosen photo, else the first item photo with an image. */
fun categoryImageModel(category: Category, items: List<SavedItem>): Any? {
    category.pictureUri?.takeIf { it.isNotBlank() }?.let { return File(it) }
    return items.firstNotNullOfOrNull { item ->
        val model = savedItemImageModel(item)
        if (model is String && isPlaceholderImageRef(model)) null else model
    }
}

/**
 * Redesigned category card: 116 high, photo crop, title 17/800, "N saved" 12/600.
 * Tap opens the category; long press opens the Edit / Merge / Delete menu.
 */
@Composable
fun RedesignCategoryCard(
    category: Category,
    items: List<SavedItem>,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onMerge: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = RedesignDimens.savedCategoryHeight,
) {
    val colors = LuxTheme.colors
    val haptic = LocalHapticFeedback.current
    val actionsLabel = stringResource(R.string.cd_category_actions)
    var menuOpen by remember(category.id) { mutableStateOf(false) }
    val openMenu: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        menuOpen = true
    }
    val model = remember(category.pictureUri, items) { categoryImageModel(category, items) }
    Box(modifier = modifier) {
        RedesignPhotoCard(
            title = category.name,
            meta = savedCountLabel(items.size),
            imageModel = model,
            onClick = onClick,
            onLongClick = openMenu,
            longClickLabel = actionsLabel,
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
        )
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            shape = RoundedCornerShape(LuxDimens.categoryMenuCorner),
            containerColor = colors.cardSurface,
        ) {
            val itemColors = MenuDefaults.itemColors(
                textColor = colors.cardContent,
                leadingIconColor = colors.cardContent,
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.category_actions_edit)) },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                colors = itemColors,
                onClick = {
                    menuOpen = false
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.category_actions_merge)) },
                leadingIcon = { Icon(Icons.Rounded.Merge, contentDescription = null) },
                colors = itemColors,
                onClick = {
                    menuOpen = false
                    onMerge()
                },
            )
            if (!category.isBuiltIn) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.category_actions_delete),
                            color = colors.errorText,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.errorText,
                        )
                    },
                    colors = itemColors,
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

/**
 * Redesigned saved card: 200 high, photo crop, title 17/800 title case, meta
 * "time · difficulty" (or "18+"), 34 round glass saved badge top right.
 * Tap opens the item; the badge tap unsaves; long press opens the category picker.
 */
@Composable
fun RedesignSavedItemCard(
    item: SavedItem,
    onClick: () -> Unit,
    onUnsave: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chooseCategories = stringResource(R.string.cd_choose_categories)
    val title: String
    val meta: String
    val imageModel: Any?
    val placeholderKind: RecipeKind?
    val placeholderSeed: String
    when (val content = item.content) {
        is SavedItemContent.RecipeItem -> {
            title = recipeTitle(content.recipe.name, uppercase = false)
            meta = recipeMeta(content.recipe)
            imageModel = rememberRecipeImageModel(content.recipe)
            placeholderKind = content.recipe.kind
            placeholderSeed = content.recipe.id
        }
        is SavedItemContent.DoughItem -> {
            val definition = doughDefinitionFor(content.dough)
            title = recipeTitle(stringResource(definition.nameRes), uppercase = false)
            meta = doughMeta(content.dough)
            imageModel = doughImageModel(definition)
            placeholderKind = RecipeKind.DOUGH
            placeholderSeed = content.dough.config.configKey
        }
        is SavedItemContent.MadeIngredientItem -> {
            title = stringResource(content.ingredient.nameRes)
            meta = stringResource(R.string.redesign_saved_made_ingredient)
            imageModel = content.ingredient.imageRef?.takeIf { it.isNotBlank() }
            placeholderKind = RecipeKind.INGREDIENT
            placeholderSeed = content.ingredient.id
        }
        is SavedItemContent.LessonItem -> {
            title = content.lesson.title
            meta = stringResource(R.string.redesign_saved_lesson)
            imageModel = content.lesson.thumbnailUrl?.takeIf { it.isNotBlank() }
            placeholderKind = null
            placeholderSeed = content.lesson.id
        }
    }
    RedesignPhotoCard(
        title = title,
        meta = meta,
        imageModel = imageModel,
        placeholderKind = placeholderKind,
        placeholderSeed = placeholderSeed,
        onClick = onClick,
        onLongClick = onLongClick,
        longClickLabel = chooseCategories,
        badge = {
            RedesignSavedBadge(onClick = onUnsave, onLongClick = onLongClick)
        },
        modifier = modifier.height(RedesignDimens.savedCardHeight),
    )
}

@Composable
private fun doughMeta(dough: SavedDoughRecipe): String {
    val context = LocalContext.current
    val pizzas = pluralStringResource(R.plurals.dough_card_pizzas, dough.config.count, dough.config.count)
    val size = DoughFormat.formatPizzaSize(context, dough.config.sizeInches, LocalAppSettings.current.lengthUnit)
    val style = DoughFormat.styleLabel(context, dough.config.style)
    return "$pizzas · $size · $style"
}
