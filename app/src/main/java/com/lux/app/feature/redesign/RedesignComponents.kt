package com.lux.app.feature.redesign

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LocalHazeState
import com.lux.app.core.designsystem.theme.luxInputFontFamily
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.components.RecipePlaceholderPhoto
import com.lux.app.feature.components.isPlaceholderImageRef
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource

/**
 * The dark frosted glass gradient: white 20% at the top, then #171213 28% → 45%.
 * In light mode the dark stops are stronger so the white icons stay readable over
 * the light background.
 */
@Composable
fun glassGradient(): Brush {
    val light = RedesignTheme.colors.isLight
    return if (light) {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.12f),
            0.28f to Color(0xFF171213).copy(alpha = 0.55f),
            0.45f to Color(0xFF171213).copy(alpha = 0.72f),
            1f to Color(0xFF171213).copy(alpha = 0.72f),
        )
    } else {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.20f),
            0.28f to Color(0xFF171213).copy(alpha = 0.28f),
            0.45f to Color(0xFF171213).copy(alpha = 0.45f),
            1f to Color(0xFF171213).copy(alpha = 0.45f),
        )
    }
}

/**
 * Frosted glass surface: Haze blur 14 on Android 12+, solid dark fallback below.
 * Draw the gradient, border and content after this modifier.
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape,
    blurRadius: Dp = RedesignDimens.glassBlur,
): Modifier {
    val hazeState = LocalHazeState.current
    val blurEnabled = hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val style = remember(blurRadius) {
        HazeBlurStyle { blurRadius(blurRadius) }
    }
    return this
        .clip(shape)
        .then(
            if (blurEnabled) {
                Modifier.hazeBlur(input = HazeInput.Backdrop(hazeState), style = style)
            } else {
                Modifier.background(Color(0xFF171213).copy(alpha = 0.92f))
            },
        )
}

/** Marks the content behind the glass surfaces as the Haze source. */
@Composable
fun Modifier.redesignHazeSource(): Modifier {
    val hazeState = LocalHazeState.current ?: return this
    return this.hazeSource(hazeState)
}

/** Image model for a recipe card: placeholder refs stay strings, real refs become Coil requests. */
@Composable
fun rememberRecipeImageModel(recipe: Recipe): Any? {
    val context = LocalContext.current
    return remember(recipe.imageRef) {
        when {
            recipe.imageRef.isBlank() -> null
            isPlaceholderImageRef(recipe.imageRef) -> recipe.imageRef
            else -> ImageRequest.Builder(context)
                .data(recipe.imageRef)
                .build()
        }
    }
}

/** Long press on a recipe card opens the category picker, like the old cards. */
@Composable
fun rememberRecipeLongClick(recipe: Recipe): () -> Unit {
    val haptic = LocalHapticFeedback.current
    val picker = LocalCategoryPicker.current
    return remember(recipe.id, haptic, picker) {
        {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            picker(PickerRequest(SavedItemRef.recipe(recipe.id), title = recipeTitle(recipe.name, uppercase = false)))
        }
    }
}

/** 48 dp round frosted glass button (back, search, +). */
@Composable
fun RedesignGlassButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = RedesignDimens.glassButton,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.35f),
            )
            .glassSurface(shape)
            .background(glassGradient())
            .border(1.dp, Color.White.copy(alpha = 0.40f), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** The three-line filter glyph from the mockups. */
@Composable
fun FilterGlyph(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val stroke = 2.2.dp.toPx()
        val widths = listOf(0.86f, 0.58f, 0.30f)
        val ys = listOf(0.26f, 0.50f, 0.74f)
        for (index in widths.indices) {
            val lineWidth = size.width * widths[index]
            val y = size.height * ys[index]
            drawLine(
                color = color,
                start = Offset((size.width - lineWidth) / 2f, y),
                end = Offset((size.width + lineWidth) / 2f, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** 52×52 dark filter button next to the search field. Light when the popup is open. */
@Composable
fun RedesignFilterButton(
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBounds: ((Rect) -> Unit)? = null,
) {
    val colors = RedesignTheme.colors
    val description = stringResource(R.string.redesign_filter_cd)
    Box(
        modifier = modifier
            .then(
                if (onBounds != null) {
                    Modifier.onGloballyPositioned { onBounds(it.boundsInRoot()) }
                } else {
                    Modifier
                },
            )
            .size(RedesignDimens.filterSize)
            .clip(RoundedCornerShape(RedesignDimens.filterRadius))
            .background(if (active) colors.filterButtonActive else colors.filterButton)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        FilterGlyph(
            color = if (active) colors.filterButtonActiveIcon else colors.filterButtonIcon,
            modifier = Modifier.size(RedesignDimens.filterIcon),
        )
    }
}

/** Search field: 52 high, radius 16, light background, dark text 15, icon 18. */
@Composable
fun RedesignSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
) {
    val colors = RedesignTheme.colors
    val keyboardController = LocalSoftwareKeyboardController.current
    val clearLabel = stringResource(R.string.cd_clear_search)
    val fieldActions = LocalSearchFieldActions.current
    val focusTarget = focusRequester ?: LocalSearchFieldFocus.current
    val currentActions = rememberUpdatedState(fieldActions)
    DisposableEffect(Unit) {
        onDispose { currentActions.value?.onFocusChanged?.invoke(false) }
    }
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .then(if (focusTarget != null) Modifier.focusRequester(focusTarget) else Modifier)
            .onFocusChanged { currentActions.value?.onFocusChanged?.invoke(it.isFocused) }
            .height(RedesignDimens.searchHeight)
            .clip(RoundedCornerShape(RedesignDimens.searchRadius))
            .background(colors.searchSurface)
            .searchFieldTap(fieldActions?.onTap),
        singleLine = true,
        textStyle = RedesignType.searchText.copy(
            color = colors.searchText,
            fontFamily = luxInputFontFamily(query),
        ),
        cursorBrush = SolidColor(colors.searchText),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                fieldActions?.onSubmit?.invoke()
                keyboardController?.hide()
            },
        ),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = RedesignDimens.searchIconStart,
                        end = 6.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.searchIcon,
                    modifier = Modifier.size(RedesignDimens.searchIcon),
                )
                Spacer(modifier = Modifier.width(RedesignDimens.searchIconGap))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = RedesignType.searchText,
                            color = colors.searchPlaceholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = LocalIndication.current,
                                role = Role.Button,
                                onClick = { if (onClear != null) onClear() else onQueryChange("") },
                            )
                            .semantics { contentDescription = clearLabel },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = colors.searchIcon,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
    )
}

/** Search field + 8 gap + 52×52 filter button. */
@Composable
fun RedesignSearchRow(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    filterActive: Boolean,
    onFilterClick: () -> Unit,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    onFilterBounds: ((Rect) -> Unit)? = null,
) {
    val boundsHolder = LocalSearchBarBounds.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (boundsHolder != null) {
                    Modifier.onGloballyPositioned { boundsHolder.update(it.boundsInRoot()) }
                } else {
                    Modifier
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RedesignSearchField(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = placeholder,
            onClear = onClear,
            focusRequester = focusRequester,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(RedesignDimens.searchGap))
        RedesignFilterButton(active = filterActive, onClick = onFilterClick, onBounds = onFilterBounds)
    }
}

/**
 * Photo card: radius 24, photo crop, fade from transparent at 45% to #171213 (92%),
 * title and meta at bottom left (14 from left, 12 from bottom).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RedesignPhotoCard(
    title: String,
    meta: String,
    imageModel: Any?,
    modifier: Modifier = Modifier,
    placeholderKind: RecipeKind? = null,
    placeholderSeed: String = title,
    titleStyle: TextStyle = RedesignType.cardTitle,
    titleMaxLines: Int = CARD_NAME_MAX_LINES,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    badge: (@Composable BoxScope.() -> Unit)? = null,
    reason: String? = null,
    highlightQuery: String? = null,
) {
    val colors = RedesignTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val clickableModifier = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            role = Role.Button,
            onLongClickLabel = longClickLabel,
            onLongClick = onLongClick,
            onClick = { onClick?.invoke() },
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(RedesignDimens.cardRadius))
            .background(colors.card)
            .then(clickableModifier),
    ) {
        when {
            imageModel is String && isPlaceholderImageRef(imageModel) -> {
                RecipePlaceholderPhoto(
                    kind = placeholderKind ?: RecipeKind.PIZZA,
                    seed = placeholderSeed,
                    modifier = Modifier.matchParentSize(),
                )
            }
            imageModel != null -> {
                AsyncImage(
                    model = imageModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                listOf(colors.card, colors.dark),
                            ),
                        ),
                )
            }
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to Color.Transparent,
                        1f to Color(0xFF171213).copy(alpha = 0.92f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = RedesignDimens.cardTextStart,
                    end = RedesignDimens.cardTextStart,
                    bottom = RedesignDimens.cardTextBottom,
                ),
        ) {
            if (!reason.isNullOrBlank()) {
                Text(
                    text = reason,
                    style = RedesignType.meta,
                    color = colors.light,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(RedesignDimens.cardReasonGap))
            }
            RedesignCardName(
                text = title,
                style = titleStyle,
                color = colors.titleOnPhoto,
                maxLines = titleMaxLines,
                highlightQuery = highlightQuery,
            )
            if (meta.isNotEmpty()) {
                Spacer(modifier = Modifier.height(RedesignDimens.cardTitleToMeta))
                Text(
                    text = meta,
                    style = RedesignType.meta,
                    color = colors.metaOnPhoto,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (badge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(RedesignDimens.savedBadgeInset),
                content = badge,
            )
        }
    }
}

/** Last card in a row: card colour, arrow 28, "More" 16. */
@Composable
fun RedesignMoreCard(
    sectionTitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val description = stringResource(R.string.cd_more_recipes, sectionTitle)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(RedesignDimens.cardRadius))
            .background(colors.moreCard)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = colors.moreCardContent,
                modifier = Modifier.size(RedesignDimens.moreArrow),
            )
            Spacer(modifier = Modifier.height(RedesignDimens.moreGap))
            Text(
                text = stringResource(R.string.redesign_more),
                style = RedesignType.more,
                color = colors.moreCardContent,
            )
        }
    }
}

/** Section heading: title 22/800 with "All →" 13 gray (or a trailing label like "Newest"). */
@Composable
fun RedesignSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    onAllClick: (() -> Unit)? = null,
    trailingText: String? = null,
    allLabel: String? = null,
) {
    val colors = RedesignTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RedesignDimens.allLinkTouch)
            .padding(horizontal = RedesignDimens.pageHorizontal),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = RedesignType.sectionTitle,
            color = colors.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onAllClick != null) {
            val description = stringResource(R.string.cd_more_recipes, title)
            Row(
                modifier = Modifier
                    .heightIn(min = RedesignDimens.allLinkTouch)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = onAllClick,
                    )
                    .semantics { contentDescription = description }
                    .padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = allLabel ?: stringResource(R.string.redesign_all),
                    style = RedesignType.allLink,
                    color = colors.gray,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colors.gray,
                    modifier = Modifier.size(14.dp),
                )
            }
        } else if (trailingText != null) {
            Text(
                text = trailingText,
                style = RedesignType.allLink,
                color = colors.gray,
            )
        }
    }
}

/** Category circle: 62, ring 2 (light if selected, else card), label 12. */
@Composable
fun RedesignCategoryCircle(
    label: String,
    imageModel: Any?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholderKind: RecipeKind? = null,
    placeholderSeed: String = label,
) {
    val colors = RedesignTheme.colors
    Column(
        modifier = modifier
            .width(70.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(RedesignDimens.circleSize)
                .clip(CircleShape)
                .background(if (selected) colors.circleRingSelected else colors.circleRingUnselected)
                .padding(RedesignDimens.circleRing + RedesignDimens.circleRingGap)
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            when {
                imageModel is List<*> && imageModel.isNotEmpty() -> {
                    Column(modifier = Modifier.matchParentSize()) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            CollageCell(imageModel.getOrNull(0))
                            CollageCell(imageModel.getOrNull(1))
                        }
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            CollageCell(imageModel.getOrNull(2))
                            CollageCell(imageModel.getOrNull(3))
                        }
                    }
                }
                imageModel is String && isPlaceholderImageRef(imageModel) -> {
                    RecipePlaceholderPhoto(
                        kind = placeholderKind ?: RecipeKind.PIZZA,
                        seed = placeholderSeed,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                imageModel != null -> {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.linearGradient(listOf(colors.card, colors.dark)),
                            ),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(RedesignDimens.circleLabelTop))
        Text(
            text = label,
            style = RedesignType.circleLabel,
            color = if (selected) colors.circleLabelSelected else colors.circleLabelUnselected,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** One photo of the All circle collage (a gradient cell when the kind has no photo). */
@Composable
private fun RowScope.CollageCell(model: Any?) {
    val colors = RedesignTheme.colors
    if (model == null || isPlaceholderImageRef(model)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Brush.linearGradient(listOf(colors.card, colors.dark))),
        )
    } else {
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
    }
}

/** Chip: 36 high, radius 18, 13/800; selected is light with dark text. */
@Composable
fun RedesignChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    Box(
        modifier = modifier
            .height(RedesignDimens.chipHeight)
            .clip(RoundedCornerShape(RedesignDimens.chipRadius))
            .background(if (selected) colors.chipSelected else colors.chipUnselected)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = RedesignDimens.chipHorizontal),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = RedesignType.chip,
            color = if (selected) colors.chipSelectedText else colors.chipUnselectedText,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** 34 round glass saved badge at the top right of a saved card. Tap unsaves, long press picks categories. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RedesignSavedBadge(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = CircleShape
    val haptic = LocalHapticFeedback.current
    val description = stringResource(R.string.dough_remove_saved_cd)
    val longClickLabel = stringResource(R.string.cd_choose_categories)
    Box(
        modifier = modifier
            .size(RedesignDimens.savedBadge)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.35f),
            )
            .glassSurface(shape, blurRadius = 10.dp)
            .background(glassGradient())
            .border(1.dp, Color.White.copy(alpha = 0.40f), shape)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onLongClickLabel = longClickLabel,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_dough_bookmark_filled),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(RedesignDimens.savedBadgeIcon),
        )
    }
}

/** Empty state in the redesign style. */
@Composable
fun RedesignEmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.SearchOff,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = RedesignTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.emptyIcon,
            modifier = Modifier.size(RedesignDimens.emptyIcon),
        )
        Spacer(modifier = Modifier.height(RedesignDimens.emptyGap))
        Text(
            text = title,
            style = RedesignType.sectionTitle,
            color = colors.emptyTitle,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(RedesignDimens.emptyBodyGap))
        Text(
            text = body,
            style = RedesignType.subtitle,
            color = colors.emptyBody,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(RedesignDimens.emptyActionGap))
            action()
        }
    }
}

@Composable
fun RedesignLoadingState(modifier: Modifier = Modifier) {
    val colors = RedesignTheme.colors
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier.size(36.dp),
            color = colors.light,
            strokeWidth = 3.dp,
        )
    }
}

@Composable
fun RedesignLoadErrorState(modifier: Modifier = Modifier) {
    val colors = RedesignTheme.colors
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.home_load_error_title),
                style = RedesignType.sectionTitle,
                color = colors.emptyTitle,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.home_load_error_body),
                style = RedesignType.subtitle,
                color = colors.emptyBody,
                textAlign = TextAlign.Center,
            )
        }
    }
}
