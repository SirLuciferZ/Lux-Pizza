package com.lux.app.feature.redesign

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.staticCompositionLocalOf
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.model.Category
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemContent
import com.lux.app.feature.bookmarks.categoryImageModel
import com.lux.app.feature.bookmarks.doughDefinitionFor
import com.lux.app.feature.bookmarks.doughImageModel
import com.lux.app.feature.components.RecipePlaceholderPhoto
import com.lux.app.feature.components.isPlaceholderImageRef
import com.lux.app.feature.education.LearnTopicBackground
import com.lux.app.feature.education.learnTopicBrush
import androidx.compose.ui.res.stringArrayResource

/** One row of the search popup while typing: a result of the screen's own search. */
sealed interface SearchPopupRow {
    val onClick: () -> Unit

    data class RecipeRow(val recipe: Recipe, override val onClick: () -> Unit) : SearchPopupRow
    data class LessonRow(val lesson: Lesson, override val onClick: () -> Unit) : SearchPopupRow
    data class SavedRow(val item: SavedItem, override val onClick: () -> Unit) : SearchPopupRow
    data class CategoryRow(
        val category: Category,
        val items: List<SavedItem>,
        override val onClick: () -> Unit,
    ) : SearchPopupRow
}

/** "Cook with what I have" entry of the empty popup (Home only). */
class SearchPopupCook(val active: Boolean, val onClick: () -> Unit)

/** What the popup shows for the current query. Rows are already limited to the first four. */
class SearchPopupContent(
    val rows: List<SearchPopupRow> = emptyList(),
    val total: Int = 0,
    val correction: String? = null,
    val onSeeAll: () -> Unit = {},
    val onCorrection: (String) -> Unit = {},
    val cook: SearchPopupCook? = null,
) {
    /** True when the typing state has something to show: a correction, rows or a result count. */
    val hasTypingContent: Boolean get() = rows.isNotEmpty() || total > 0 || correction != null
}

/** Fixed popular queries shown in the empty popup, in mockup order. */
val searchPopularChips: List<String> = listOf(
    "Margherita",
    "Cinnamon rolls",
    "Focaccia",
    "Chocolate cake",
    "Quick bake",
)

/** Tap, keyboard-search and focus callbacks of a search field, provided by the header hosting the popup. */
class SearchFieldActions(
    val onTap: () -> Unit,
    val onSubmit: () -> Unit,
    val onFocusChanged: (Boolean) -> Unit = {},
)

val LocalSearchFieldActions = staticCompositionLocalOf<SearchFieldActions?> { null }

/** Focus requester of the active search field, so the header can bring focus back when the page rebuilds the field. */
val LocalSearchFieldFocus = staticCompositionLocalOf<FocusRequester?> { null }

/**
 * Observes every touch on a search field without consuming it, so tapping the bar (even when
 * it already has focus) opens the popup. The field still handles the tap for focus and cursor.
 */
@Composable
fun Modifier.searchFieldTap(onTap: (() -> Unit)?): Modifier {
    if (onTap == null) return this
    val current = rememberUpdatedState(onTap)
    return pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            current.value()
        }
    }
}

private const val MAX_POPUP_ROWS = 4

/**
 * The search popup panel: rounded 24, popup panel color, soft shadow, grows from the search
 * bar's bottom edge. Empty query: Recent / Cook with what I have / Popular chips.
 * Typing: "Did you mean" pill, up to four result rows and "See all N results".
 */
@Composable
fun SearchPopupPanel(
    query: String,
    content: SearchPopupContent,
    recent: List<String>,
    onRecentClick: (String) -> Unit,
    onRecentRemove: (String) -> Unit,
    onRecentClear: () -> Unit,
    onPopularClick: (String) -> Unit,
    onRowClick: (SearchPopupRow) -> Unit,
    onSeeAllClick: () -> Unit,
    onCookClick: (SearchPopupCook) -> Unit,
    modifier: Modifier = Modifier,
    maxHeight: Dp = Dp.Unspecified,
) {
    val colors = RedesignTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val progress = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    LaunchedEffect(animationsEnabled) {
        if (animationsEnabled) {
            progress.animateTo(1f, tween(durationMillis = 190, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(1f)
        }
    }
    val shape = RoundedCornerShape(RedesignDimens.popupRadius)
    Box(
        modifier = modifier
            .graphicsLayer {
                val value = progress.value
                alpha = value
                scaleX = 0.94f + 0.06f * value
                scaleY = 0.72f + 0.28f * value
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
            .shadow(
                elevation = 24.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.22f),
                spotColor = Color.Black.copy(alpha = 0.26f),
            )
            .clip(shape)
            .background(colors.searchPopupPanel),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .verticalScroll(rememberScrollState()),
        ) {
            if (query.isBlank()) {
                SearchPopupEmptyState(
                    recent = recent,
                    cook = content.cook,
                    onRecentClick = onRecentClick,
                    onRecentRemove = onRecentRemove,
                    onRecentClear = onRecentClear,
                    onPopularClick = onPopularClick,
                    onCookClick = onCookClick,
                )
            } else {
                SearchPopupTypingState(
                    content = content,
                    onRowClick = onRowClick,
                    onSeeAllClick = onSeeAllClick,
                )
            }
            Spacer(modifier = Modifier.height(RedesignDimens.popupBottom))
        }
    }
}

@Composable
private fun SearchPopupEmptyState(
    recent: List<String>,
    cook: SearchPopupCook?,
    onRecentClick: (String) -> Unit,
    onRecentRemove: (String) -> Unit,
    onRecentClear: () -> Unit,
    onPopularClick: (String) -> Unit,
    onCookClick: (SearchPopupCook) -> Unit,
) {
    val colors = RedesignTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        if (recent.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = RedesignDimens.popupInset,
                        end = RedesignDimens.popupInset,
                        top = RedesignDimens.popupHeaderTop,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.redesign_recent_searches),
                    style = RedesignType.chip,
                    color = colors.gray,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.redesign_search_clear),
                    style = RedesignType.chip,
                    color = colors.searchPopupClear,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClick = onRecentClear,
                        )
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
            Spacer(modifier = Modifier.height(RedesignDimens.popupHeaderBottom))
            recent.forEachIndexed { index, text ->
                RecentSearchRow(
                    text = text,
                    onClick = { onRecentClick(text) },
                    onRemove = { onRecentRemove(text) },
                )
                if (index < recent.lastIndex) SearchPopupDivider()
            }
            Spacer(modifier = Modifier.height(RedesignDimens.popupSectionGap))
        }
        if (cook != null) {
            Box(
                modifier = Modifier.padding(
                    start = RedesignDimens.popupInset,
                    end = RedesignDimens.popupInset,
                    top = if (recent.isEmpty()) RedesignDimens.popupHeaderTop else 0.dp,
                ),
            ) {
                CookChip(cook = cook, onClick = { onCookClick(cook) })
            }
            Spacer(modifier = Modifier.height(RedesignDimens.popupSectionGap))
        }
        Text(
            text = stringResource(R.string.redesign_search_popular),
            style = RedesignType.chip,
            color = colors.gray,
            modifier = Modifier.padding(
                start = RedesignDimens.popupInset,
                end = RedesignDimens.popupInset,
                top = if (recent.isEmpty() && cook == null) RedesignDimens.popupHeaderTop else 0.dp,
            ),
        )
        Spacer(modifier = Modifier.height(RedesignDimens.popupChipTop))
        PopularChips(onPopularClick = onPopularClick)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PopularChips(onPopularClick: (String) -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RedesignDimens.popupInset),
        horizontalArrangement = Arrangement.spacedBy(RedesignDimens.chipGap),
        verticalArrangement = Arrangement.spacedBy(RedesignDimens.chipGap),
    ) {
        val chips = stringArrayResource(R.array.search_popular_chips)
        chips.forEach { chip ->
            SearchPopupChip(
                label = chip,
                active = false,
                onClick = { onPopularClick(chip) },
            )
        }
    }
}

@Composable
private fun CookChip(cook: SearchPopupCook, onClick: () -> Unit) {
    SearchPopupChip(
        label = stringResource(R.string.redesign_cook_with_what_i_have),
        active = cook.active,
        onClick = onClick,
    )
}

@Composable
private fun SearchPopupChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = RedesignTheme.colors
    val background = if (active) colors.popupChipSelected else colors.searchPopupChip
    val textColor = if (active) colors.popupChipSelectedText else colors.searchPopupChipText
    Box(
        modifier = Modifier
            .height(RedesignDimens.chipHeight)
            .clip(RoundedCornerShape(RedesignDimens.chipRadius))
            .background(background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = RedesignDimens.chipHorizontal),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = RedesignType.chip,
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun RecentSearchRow(
    text: String,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = RedesignTheme.colors
    val description = stringResource(R.string.redesign_search_recent_cd, text)
    val removeLabel = stringResource(R.string.redesign_remove_recent)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(RedesignDimens.popupRecentRowHeight)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description }
            .padding(start = RedesignDimens.popupInset, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = colors.gray,
            modifier = Modifier.size(RedesignDimens.popupRecentIcon),
        )
        Spacer(modifier = Modifier.width(RedesignDimens.popupRecentGap))
        Text(
            text = text,
            style = RedesignType.popupRecentTitle,
            color = colors.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(RedesignDimens.popupRecentCloseTouch)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onRemove,
                )
                .semantics { contentDescription = removeLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = colors.gray,
                modifier = Modifier.size(RedesignDimens.popupRecentClose),
            )
        }
    }
}

@Composable
private fun SearchPopupTypingState(
    content: SearchPopupContent,
    onRowClick: (SearchPopupRow) -> Unit,
    onSeeAllClick: () -> Unit,
) {
    val colors = RedesignTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        content.correction?.let { correction ->
            val shown = correction.lowercase()
            Box(
                modifier = Modifier
                    .padding(
                        start = RedesignDimens.popupInset,
                        end = RedesignDimens.popupInset,
                        top = RedesignDimens.popupBannerTop,
                    )
                    .fillMaxWidth()
                    .height(RedesignDimens.popupBannerHeight)
                    .clip(RoundedCornerShape(RedesignDimens.popupBannerRadius))
                    .background(colors.red)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = { content.onCorrection(shown) },
                    )
                    .padding(horizontal = RedesignDimens.popupBannerHorizontal),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.search_did_you_mean),
                        style = RedesignType.popupBanner,
                        color = colors.searchPopupBannerText,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(RedesignDimens.popupBannerGap))
                    Text(
                        text = stringResource(R.string.redesign_search_did_you_mean_tail, shown),
                        style = RedesignType.popupBannerStrong,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
            Spacer(modifier = Modifier.height(RedesignDimens.popupBannerGap))
        }
        content.rows.take(MAX_POPUP_ROWS).forEach { row ->
            SearchPopupRowView(row = row, onClick = { onRowClick(row) })
            SearchPopupDivider()
        }
        if (content.total > 0) {
            SeeAllRow(total = content.total, onClick = onSeeAllClick)
        }
    }
}

@Composable
private fun SeeAllRow(total: Int, onClick: () -> Unit) {
    val colors = RedesignTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(RedesignDimens.popupSeeAllHeight)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(start = RedesignDimens.popupInset, end = RedesignDimens.popupInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = colors.searchPopupSeeAllIcon,
            modifier = Modifier.size(RedesignDimens.popupSeeAllIcon),
        )
        Spacer(modifier = Modifier.width(RedesignDimens.popupSeeAllGap))
        Text(
            text = stringResource(R.string.redesign_search_see_all, total),
            style = RedesignType.more,
            color = colors.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchPopupDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RedesignDimens.popupInset)
            .height(RedesignDimens.popupDividerHeight)
            .background(RedesignTheme.colors.searchPopupDivider),
    )
}

@Composable
private fun SearchPopupRowView(row: SearchPopupRow, onClick: () -> Unit) {
    val colors = RedesignTheme.colors
    val title: String
    val subtitle: String
    when (row) {
        is SearchPopupRow.RecipeRow -> {
            title = recipeTitle(row.recipe.name, uppercase = false)
            subtitle = recipePopupMeta(row.recipe)
        }
        is SearchPopupRow.LessonRow -> {
            title = row.lesson.title
            subtitle = lessonPopupMeta(row.lesson)
        }
        is SearchPopupRow.SavedRow -> when (val content = row.item.content) {
            is SavedItemContent.RecipeItem -> {
                title = recipeTitle(content.recipe.name, uppercase = false)
                subtitle = recipePopupMeta(content.recipe)
            }
            is SavedItemContent.DoughItem -> {
                title = recipeTitle(stringResource(doughDefinitionFor(content.dough).nameRes), uppercase = false)
                subtitle = stringResource(R.string.redesign_search_dough)
            }
            is SavedItemContent.LessonItem -> {
                title = content.lesson.title
                subtitle = lessonPopupMeta(content.lesson)
            }
        }
        is SearchPopupRow.CategoryRow -> {
            title = row.category.name
            subtitle = savedCountLabel(row.items.size)
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(RedesignDimens.popupRowHeight)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(start = RedesignDimens.popupInset, end = RedesignDimens.popupInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchPopupThumb(row)
        Spacer(modifier = Modifier.width(RedesignDimens.popupThumbGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = RedesignType.popupTitle,
                color = colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(RedesignDimens.popupTitleGap))
            Text(
                text = subtitle,
                style = RedesignType.meta,
                color = colors.gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ArrowOutward,
            contentDescription = null,
            tint = colors.gray,
            modifier = Modifier.size(RedesignDimens.popupArrow),
        )
    }
}

@Composable
private fun lessonPopupMeta(lesson: Lesson): String = if (lesson.isVideo) {
    stringResource(R.string.redesign_search_lesson_video, lesson.length)
} else {
    stringResource(R.string.redesign_search_lesson_article, lesson.length)
}

@Composable
private fun SearchPopupThumb(row: SearchPopupRow) {
    val shape = RoundedCornerShape(RedesignDimens.popupThumbRadius)
    Box(
        modifier = Modifier
            .size(RedesignDimens.popupThumb)
            .clip(shape)
            .background(RedesignTheme.colors.card),
    ) {
        val fill = Modifier.matchParentSize()
        when (row) {
            is SearchPopupRow.RecipeRow -> RecipePopupPhoto(row.recipe, fill)
            is SearchPopupRow.LessonRow -> LessonPopupPhoto(row.lesson, fill)
            is SearchPopupRow.SavedRow -> when (val content = row.item.content) {
                is SavedItemContent.RecipeItem -> RecipePopupPhoto(content.recipe, fill)
                is SavedItemContent.DoughItem -> {
                    val definition = doughDefinitionFor(content.dough)
                    AsyncImage(
                        model = doughImageModel(definition),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = fill,
                    )
                }
                is SavedItemContent.LessonItem -> LessonPopupPhoto(content.lesson, fill)
            }
            is SearchPopupRow.CategoryRow -> {
                val model = remember(row.category, row.items) { categoryImageModel(row.category, row.items) }
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = fill,
                    )
                } else {
                    Box(modifier = fill, contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = RedesignTheme.colors.gray,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipePopupPhoto(recipe: Recipe, modifier: Modifier = Modifier) {
    val model = rememberRecipeImageModel(recipe)
    when {
        model is String && isPlaceholderImageRef(model) -> {
            RecipePlaceholderPhoto(
                kind = recipe.kind,
                seed = recipe.id,
                modifier = modifier,
            )
        }
        model != null -> {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun LessonPopupPhoto(lesson: Lesson, modifier: Modifier = Modifier) {
    if (lesson.isVideo) {
        LearnTopicBackground(lesson, modifier)
    } else {
        Box(
            modifier = modifier.background(learnTopicBrush(lesson.topic)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Article,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
