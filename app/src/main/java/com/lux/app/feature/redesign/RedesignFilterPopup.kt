package com.lux.app.feature.redesign

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LocalHazeState
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import kotlin.math.roundToInt

/**
 * The recipes filter popup (Type / Level / Time / Apply) from the mockup.
 *
 * Drawn over the screen: blurred backdrop, the filter button kept sharp and light,
 * an arrow pointing at it, and the panel anchored below it. Used on Saved, All
 * categories, Recipes and All recipes. The Learn tab keeps its own filter.
 */
@Composable
fun RedesignFilterPopup(
    visible: Boolean,
    filters: RecipeFilters,
    anchorBounds: Rect?,
    onApply: (RecipeFilters) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    /** Extra Category group for section pages (Drinks / Bakery old chips); empty hides it. */
    sectionOptions: List<Pair<String, String>> = emptyList(),
) {
    if (!visible) return
    val colors = RedesignTheme.colors
    val hazeState = LocalHazeState.current
    val blurEnabled = hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val blurStyle = remember { HazeBlurStyle { blurRadius(16.dp) } }
    var pending by remember(filters) { mutableStateOf(filters) }
    BackHandler(onBack = onDismiss)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val gapPx = with(density) { 12.dp.toPx() }
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val bottomReserved = navBottom + RedesignDimens.bottomBarHeight +
            RedesignDimens.bottomBarBottom + 8.dp
        val fallbackTopPx = with(density) { 120.dp.toPx() }
        val panelTopPx = anchorBounds?.let { it.bottom + gapPx } ?: fallbackTopPx
        val panelTopDp = with(density) { panelTopPx.toDp() }
        val panelMaxHeight = (maxHeight - panelTopDp - bottomReserved).coerceAtLeast(180.dp)
        val fallbackAnchorCx = with(density) {
            (maxWidth - RedesignDimens.glassSide - RedesignDimens.filterSize / 2).toPx()
        }
        val anchorCenterPx = anchorBounds?.center?.x ?: fallbackAnchorCx
        val arrowWidthPx = with(density) { RedesignDimens.filterArrowWidth.toPx() }
        val arrowHeightPx = with(density) { RedesignDimens.filterArrowHeight.toPx() }

        // Blurred backdrop + scrim. Tapping outside closes without applying.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (blurEnabled) {
                        Modifier.hazeBlur(input = HazeInput.Backdrop(hazeState), style = blurStyle)
                    } else {
                        Modifier
                    },
                )
                .background(colors.backdropScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )

        // The filter button stays sharp and light above the blur, at its real bounds.
        if (anchorBounds != null) {
            RedesignFilterButton(
                active = true,
                onClick = onDismiss,
                modifier = Modifier.placeAt(
                    anchorBounds.left.roundToInt(),
                    anchorBounds.top.roundToInt(),
                ),
            )
        }

        // Arrow pointing up at the filter button.
        val arrowColor = colors.popupPanel
        Canvas(
            modifier = Modifier
                .placeAt(
                    (anchorCenterPx - arrowWidthPx / 2f).roundToInt(),
                    (panelTopPx - arrowHeightPx).roundToInt(),
                )
                .size(RedesignDimens.filterArrowWidth, RedesignDimens.filterArrowHeight),
        ) {
            val path = Path().apply {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path = path, color = arrowColor)
        }

        // Panel: bounded to the space above the bottom bar; the groups scroll, Apply stays pinned.
        Column(
            modifier = Modifier
                .padding(top = panelTopDp)
                .padding(horizontal = RedesignDimens.pageHorizontal)
                .fillMaxWidth()
                .heightIn(max = panelMaxHeight)
                .clip(RoundedCornerShape(RedesignDimens.filterPanelRadius))
                .background(colors.popupPanel)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(
                    start = RedesignDimens.filterPanelPadding,
                    end = RedesignDimens.filterPanelPadding,
                    top = RedesignDimens.filterPanelTop,
                    bottom = RedesignDimens.filterPanelBottom,
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.redesign_filter_title),
                    style = RedesignType.filterTitle,
                    color = colors.title,
                    modifier = Modifier.weight(1f),
                )
                val resetLabel = stringResource(R.string.redesign_filter_reset)
                Text(
                    text = resetLabel,
                    style = RedesignType.reset,
                    color = colors.popupReset,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClick = { pending = RecipeFilters() },
                        )
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
            FilterGroupLabel(stringResource(R.string.redesign_filter_type))
            Spacer(modifier = Modifier.height(RedesignDimens.filterLabelGap))
            FilterChipRow(
                options = listOf(
                    RecipeTypeFilter.ALL to stringResource(R.string.redesign_filter_all),
                    RecipeTypeFilter.PIZZA to stringResource(R.string.redesign_filter_pizza),
                    RecipeTypeFilter.DOUGH to stringResource(R.string.redesign_filter_dough),
                ),
                selected = pending.type,
                onSelect = { pending = pending.copy(type = it) },
            )
            Spacer(modifier = Modifier.height(RedesignDimens.filterChipGap))
            FilterChipRow(
                options = listOf(
                    RecipeTypeFilter.FOOD to stringResource(R.string.redesign_filter_food),
                    RecipeTypeFilter.DRINKS to stringResource(R.string.redesign_filter_drinks),
                    RecipeTypeFilter.BAKERY to stringResource(R.string.redesign_filter_bakery),
                ),
                selected = pending.type,
                onSelect = { pending = pending.copy(type = it) },
            )
            Spacer(modifier = Modifier.height(RedesignDimens.filterChipGap))
            FilterChipRow(
                options = listOf(
                    RecipeTypeFilter.DESSERT to stringResource(R.string.redesign_filter_desserts),
                    RecipeTypeFilter.STARTER to stringResource(R.string.redesign_filter_starters),
                    RecipeTypeFilter.SIDE_DISH to stringResource(R.string.redesign_filter_side_dishes),
                ),
                selected = pending.type,
                onSelect = { pending = pending.copy(type = it) },
            )

            Spacer(modifier = Modifier.height(RedesignDimens.filterGroupGap))
            FilterGroupLabel(stringResource(R.string.redesign_filter_level))
            Spacer(modifier = Modifier.height(RedesignDimens.filterLabelGap))
            FilterChipRow(
                options = listOf(
                    LevelFilter.ANY to stringResource(R.string.redesign_filter_any),
                    LevelFilter.EASY to stringResource(R.string.redesign_filter_easy),
                    LevelFilter.NORMAL to stringResource(R.string.redesign_filter_normal),
                    LevelFilter.HARD to stringResource(R.string.redesign_filter_hard),
                ),
                selected = pending.level,
                onSelect = { pending = pending.copy(level = it) },
            )

            Spacer(modifier = Modifier.height(RedesignDimens.filterGroupGap))
            FilterGroupLabel(stringResource(R.string.redesign_filter_time))
            Spacer(modifier = Modifier.height(RedesignDimens.filterLabelGap))
            FilterChipRow(
                options = listOf(
                    TimeFilter.ANY to stringResource(R.string.redesign_filter_any),
                    TimeFilter.UNDER_30 to stringResource(R.string.redesign_filter_under_30),
                    TimeFilter.BETWEEN_30_60 to stringResource(R.string.redesign_filter_30_60),
                    TimeFilter.OVER_60 to stringResource(R.string.redesign_filter_over_60),
                ),
                selected = pending.time,
                onSelect = { pending = pending.copy(time = it) },
            )

            Spacer(modifier = Modifier.height(RedesignDimens.filterGroupGap))
            FilterGroupLabel(stringResource(R.string.redesign_filter_sort))
            Spacer(modifier = Modifier.height(RedesignDimens.filterLabelGap))
            FilterChipRow(
                options = listOf(
                    SortFilter.BEST_MATCH to stringResource(R.string.redesign_filter_sort_best),
                    SortFilter.QUICKEST_FIRST to stringResource(R.string.redesign_filter_sort_quickest),
                    SortFilter.A_Z to stringResource(R.string.redesign_filter_sort_az),
                ),
                selected = pending.sort,
                onSelect = { pending = pending.copy(sort = it) },
            )

            if (sectionOptions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(RedesignDimens.filterGroupGap))
                FilterGroupLabel(stringResource(R.string.redesign_filter_category))
                Spacer(modifier = Modifier.height(RedesignDimens.filterLabelGap))
                FilterFlowChipRow(
                    options = sectionOptions,
                    selected = pending.section,
                    onSelect = { pending = pending.copy(section = it) },
                )
            }
            }

            Spacer(modifier = Modifier.height(RedesignDimens.filterApplyTop))
            val applyText = when (pending.activeCount) {
                0 -> stringResource(R.string.redesign_filter_apply)
                1 -> stringResource(R.string.redesign_filter_apply_one)
                else -> stringResource(R.string.redesign_filter_apply_many, pending.activeCount)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(RedesignDimens.filterApplyHeight)
                    .clip(RoundedCornerShape(RedesignDimens.filterApplyRadius))
                    .background(colors.applyButton)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = { onApply(pending) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = applyText,
                    style = RedesignType.applyButton,
                    color = colors.applyButtonText,
                )
            }
        }
    }
}

/** Places the content at an absolute pixel position from the top-left, whatever the layout direction. */
private fun Modifier.placeAt(xPx: Int, yPx: Int): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(xPx, yPx)
    }
}

@Composable
internal fun FilterGroupLabel(text: String) {
    val colors = RedesignTheme.colors
    Text(
        text = text,
        style = RedesignType.filterLabel,
        color = colors.popupLabel,
    )
}

@Composable
internal fun <T> FilterChipRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    val colors = RedesignTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(RedesignDimens.filterChipGap),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(RedesignDimens.filterChipHeight)
                    .clip(RoundedCornerShape(RedesignDimens.filterChipRadius))
                    .background(if (isSelected) colors.popupChipSelected else colors.popupChipUnselected)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = LocalIndication.current,
                        role = Role.RadioButton,
                        onClick = { onSelect(value) },
                    )
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = RedesignType.filterChip,
                    color = if (isSelected) colors.popupChipSelectedText else colors.popupChipUnselectedText,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** Wrapping chips for groups with many options (the section Category group). */
@Composable
internal fun FilterFlowChipRow(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    val colors = RedesignTheme.colors
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(RedesignDimens.filterChipGap),
        verticalArrangement = Arrangement.spacedBy(RedesignDimens.filterChipGap),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .height(RedesignDimens.filterChipHeight)
                    .clip(RoundedCornerShape(RedesignDimens.filterChipRadius))
                    .background(if (isSelected) colors.popupChipSelected else colors.popupChipUnselected)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = LocalIndication.current,
                        role = Role.RadioButton,
                        onClick = { onSelect(value) },
                    )
                    .semantics { contentDescription = label }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = RedesignType.filterChip,
                    color = if (isSelected) colors.popupChipSelectedText else colors.popupChipUnselectedText,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
