package com.lux.app.feature.recipe

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.luxInputFontFamily
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.dough.DoughTimer
import com.lux.app.domain.dough.TimerPhase
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.feature.components.RecipePlaceholderPhoto
import com.lux.app.feature.components.isPlaceholderImageRef
import com.lux.app.feature.doughmaker.DoughFormat
import com.lux.app.feature.doughmaker.StepTimerSheet
import com.lux.app.timer.TimerKeys
import com.lux.app.feature.redesign.DialogBlurBehind
import com.lux.app.feature.redesign.RedesignCancelButton
import com.lux.app.feature.redesign.RedesignLightButton
import com.lux.app.feature.redesign.RedesignMoreCard
import com.lux.app.feature.redesign.RedesignPhotoCard
import com.lux.app.feature.redesign.RedesignSectionHeading
import com.lux.app.feature.redesign.glassGradient
import com.lux.app.feature.redesign.glassSurface
import com.lux.app.feature.redesign.headerTopPadding
import com.lux.app.feature.redesign.recipeMeta
import com.lux.app.feature.redesign.recipeTitle
import com.lux.app.feature.redesign.rememberRecipeImageModel
import com.lux.app.feature.redesign.rememberRecipeLongClick
import androidx.compose.ui.platform.LocalContext
import com.lux.app.core.locale.luxDigits
import com.lux.app.core.locale.mirrorInRtl
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.lux.app.core.locale.LuxLocalizedContent

/**
 * Hero photo: at least 420 high (grows so the name and description always fit), bottom corners 36,
 * dark fade from 45%, name 40/900 and description. Tapping anywhere on the hero opens the name popup.
 */
@Composable
fun RedesignRecipeHero(
    title: String,
    description: String?,
    imageModel: Any?,
    photoDescription: String,
    modifier: Modifier = Modifier,
    tagText: String? = null,
    placeholderKind: RecipeKind? = null,
    placeholderLabel: String? = null,
    onHeroClick: (() -> Unit)? = null,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)
    val openNameLabel = stringResource(R.string.recipe_name_open_cd)
    val heroClick = if (onHeroClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClickLabel = openNameLabel,
            role = Role.Button,
            onClick = onHeroClick,
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 420.dp)
            .clip(shape)
            .background(colors.scrim)
            .then(heroClick),
    ) {
        if (imageModel != null) {
            if (isPlaceholderImageRef(imageModel)) {
                RecipePlaceholderPhoto(
                    kind = placeholderKind ?: RecipeKind.PIZZA,
                    seed = imageModel as String,
                    label = placeholderLabel,
                    modifier = Modifier.matchParentSize(),
                )
            } else {
                AsyncImage(
                    model = imageModel,
                    contentDescription = photoDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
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
                        0.72f to Color(0xFF171213).copy(alpha = 0.55f),
                        1f to Color(0xFF171213).copy(alpha = 0.96f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp),
        ) {
            if (!tagText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.red)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = tagText,
                        style = RedesignType.pill,
                        color = colors.onRed,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text(
                text = title,
                style = RedesignType.recipeHeroTitle,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = description,
                    style = RedesignType.heroDescription,
                    color = colors.onRedMuted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Pinned controls over the hero: 48 glass circles for back, edit (user recipes) and save.
 * A status bar scrim fades in as the hero scrolls away.
 */
@Composable
fun RedesignRecipeControls(
    isSaved: Boolean,
    scrimAlpha: Float,
    onBack: () -> Unit,
    onSaveClick: () -> Unit,
    onSaveLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    onEditClick: (() -> Unit)? = null,
) {
    val colors = RedesignTheme.colors
    val top = headerTopPadding()
    val backLabel = stringResource(R.string.cd_back)
    val saveLabel = stringResource(
        if (isSaved) R.string.dough_remove_saved_cd else R.string.dough_save_cd,
    )
    val longClickLabel = stringResource(R.string.cd_choose_categories)
    val editLabel = stringResource(R.string.redesign_recipe_edit_cd)
    val haptic = LocalHapticFeedback.current
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(96.dp)
                .graphicsLayer { alpha = scrimAlpha.coerceIn(0f, 1f) }
                .background(
                    Brush.verticalGradient(
                        0f to colors.statusBarScrim.copy(alpha = 0.92f),
                        0.65f to colors.statusBarScrim.copy(alpha = 0.72f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = top),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassCircleButton(
                onClick = onBack,
                contentDescription = backLabel,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp).mirrorInRtl(),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (onEditClick != null) {
                GlassCircleButton(
                    onClick = onEditClick,
                    contentDescription = editLabel,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .glassSurface(CircleShape)
                    .background(glassGradient())
                    .border(1.dp, Color.White.copy(alpha = 0.40f), CircleShape)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onLongClickLabel = longClickLabel,
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSaveLongClick()
                        },
                        onClick = onSaveClick,
                    )
                    .semantics {
                        contentDescription = saveLabel
                        customActions = listOf(
                            CustomAccessibilityAction(longClickLabel) {
                                onSaveLongClick()
                                true
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        if (isSaved) R.drawable.ic_dough_bookmark_filled else R.drawable.ic_dough_bookmark_outline,
                    ),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun GlassCircleButton(
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .glassSurface(CircleShape)
            .background(glassGradient())
            .border(1.dp, Color.White.copy(alpha = 0.40f), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** One of the three tiles under the hero. */
data class RecipeStatTile(
    val label: String,
    val value: String? = null,
    val sub: String? = null,
    val light: Boolean = false,
    val stars: Int? = null,
    val starsDescription: String? = null,
)

/** Three 92 high tiles, radius 20, gap 10: Difficulty (light, stars) and two number tiles. */
@Composable
fun RedesignStatTiles(
    tiles: List<RecipeStatTile>,
    modifier: Modifier = Modifier,
    height: Dp = 92.dp,
    valueStyle: TextStyle = RedesignType.statValue,
) {
    val colors = RedesignTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        tiles.forEach { tile ->
            val shape = RoundedCornerShape(20.dp)
            val background = if (tile.light) colors.light else colors.card
            val content = if (tile.light) colors.onLight else colors.title
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = height)
                    .clip(shape)
                    .background(background, shape)
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = tile.label,
                    style = RedesignType.statLabel,
                    color = content,
                    maxLines = 1,
                )
                if (tile.stars != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.semantics {
                            if (tile.starsDescription != null) {
                                contentDescription = tile.starsDescription
                            }
                        },
                    ) {
                        repeat(3) { index ->
                            val filled = index < tile.stars
                            Icon(
                                imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = null,
                                tint = if (filled) content else content.copy(alpha = 0.55f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    if (tile.sub != null) {
                        Text(
                            text = tile.sub,
                            style = RedesignType.statLabel,
                            color = content,
                            maxLines = 1,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tile.value.orEmpty(),
                        style = valueStyle,
                        color = content,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (tile.sub != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tile.sub,
                            style = RedesignType.statSub,
                            color = content,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** Section heading 24/900 with an optional right hint ("Tap a step for a timer", "1451 g total"). */
@Composable
fun RedesignRecipeHeading(
    title: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
) {
    val colors = RedesignTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = title,
            style = RedesignType.recipeHeading,
            color = colors.title,
            modifier = Modifier.weight(1f),
        )
        if (hint != null) {
            Text(
                text = hint,
                style = RedesignType.subtitle,
                color = colors.gray,
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp, bottom = 2.dp),
            )
        }
    }
}

/** One ingredient row inside the ingredients card. */
data class IngredientRowData(
    val name: String,
    val amount: String,
    val checked: Boolean,
    val onCheckedChange: (Boolean) -> Unit,
    val arrowDescription: String? = null,
    val onArrowClick: (() -> Unit)? = null,
)

data class IngredientGroupData(
    val title: String?,
    val rows: List<IngredientRowData>,
)

/** Ingredients card: radius 24, group labels 12/800 gray, 48 high rows with a 20 checkbox. */
@Composable
fun RedesignIngredientsCard(
    groups: List<IngredientGroupData>,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        groups.forEach { group ->
            if (!group.title.isNullOrBlank()) {
                Text(
                    text = group.title,
                    style = RedesignType.groupLabel,
                    color = colors.gray,
                    modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                )
            }
            group.rows.forEachIndexed { index, row ->
                IngredientRow(row = row)
                if (index < group.rows.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.dividerLine),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun IngredientRow(row: IngredientRowData) {
    val colors = RedesignTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RedesignCheckbox(
            checked = row.checked,
            onCheckedChange = row.onCheckedChange,
            description = row.name,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = row.name,
                style = RedesignType.ingredientName,
                color = colors.title,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (row.onArrowClick != null) {
                val arrowLabel = row.arrowDescription
                Box(
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = row.onArrowClick,
                        )
                        .then(
                            if (arrowLabel != null) {
                                Modifier.semantics { contentDescription = arrowLabel }
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (LocalLayoutDirection.current == LayoutDirection.Rtl) "\u2190" else "\u2192",
                        style = RedesignType.ingredientName,
                        color = colors.title,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = row.amount,
            style = RedesignType.ingredientAmount,
            color = colors.title,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** 20dp rounded-square checkbox: radius 7, 2dp border; red with a white check when checked. */
@Composable
fun RedesignCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(shape)
            .background(if (checked) colors.red else Color.Transparent, shape)
            .border(2.dp, if (checked) colors.red else colors.gray, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Checkbox,
                onClick = { onCheckedChange(!checked) },
            )
            .semantics {
                contentDescription = description
                stateDescription = if (checked) "Checked" else "Not checked"
            },
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.onRed,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

/** One step card: number circle 32 red, text 14/600, optional timer badge. */
data class RecipeStepCardData(
    val number: Int,
    val text: String,
    val timer: DoughTimer? = null,
    val hasTimer: Boolean = false,
    val onClick: () -> Unit,
)

/** Step cards: radius 20, min 60 high, gap 8. */
@Composable
fun RedesignStepCards(
    steps: List<RecipeStepCardData>,
    nowMillis: Long,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        steps.forEach { step ->
            val phase = step.timer?.phase ?: TimerPhase.IDLE
            val showBadge = step.hasTimer &&
                (phase == TimerPhase.RUNNING || phase == TimerPhase.PAUSED || phase == TimerPhase.RINGING)
            val remaining = step.timer?.remainingAt(nowMillis) ?: 0L
            val remainingText = DoughFormat.formatRemaining(context, remaining)
            val stateText = when {
                showBadge && phase == TimerPhase.RUNNING -> stringResource(
                    R.string.dough_timer_row_running_cd,
                    step.text,
                    remainingText,
                )
                showBadge && phase == TimerPhase.PAUSED -> stringResource(
                    R.string.dough_timer_row_paused_cd,
                    step.text,
                    remainingText,
                )
                showBadge && phase == TimerPhase.RINGING -> stringResource(
                    R.string.dough_timer_row_ringing_cd,
                    step.text,
                )
                else -> null
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.card)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = step.onClick,
                    )
                    .semantics {
                        if (stateText != null) stateDescription = stateText
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.red),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = step.number.luxDigits(),
                        style = RedesignType.pill.copy(fontSize = 14.sp),
                        color = colors.onRed,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = step.text,
                    style = RedesignType.stepText,
                    color = colors.title,
                    modifier = Modifier.weight(1f),
                )
                if (showBadge) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (phase == TimerPhase.RINGING) {
                            stringResource(R.string.dough_timer_times_up_title)
                        } else {
                            remainingText
                        },
                        style = RedesignType.pill,
                        color = if (phase == TimerPhase.RINGING) colors.ringProgress else colors.gray,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** One row of an info card: label 15/800, optional sub 12/500, value on the right. */
data class InfoRowData(
    val label: String,
    val value: String,
    val sub: String? = null,
    val valueBig: Boolean = true,
)

/** Heading 24/900 + card with label/value rows separated by 1dp lines. */
@Composable
fun RedesignInfoRowsCard(
    title: String,
    rows: List<InfoRowData>,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        RedesignRecipeHeading(title = title)
        Spacer(modifier = Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.card)
                .padding(horizontal = 16.dp),
        ) {
            rows.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    ) {
                        Text(
                            text = row.label,
                            style = RedesignType.settingLabel,
                            color = colors.title,
                        )
                        if (row.sub != null) {
                            Text(
                                text = row.sub,
                                style = RedesignType.settingSub,
                                color = colors.gray,
                            )
                        }
                    }
                    Text(
                        text = row.value,
                        style = if (row.valueBig) RedesignType.infoValue else RedesignType.infoText,
                        color = colors.title,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.2f, fill = false),
                    )
                }
                if (index < rows.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.dividerLine),
                    )
                }
            }
        }
    }
}

/** Tips heading + card: tip text 15/800, divider, "+ Add my note" or the saved note. */
@Composable
fun RedesignTipsCard(
    tip: String?,
    note: String?,
    onAddNote: () -> Unit,
    onEditNote: () -> Unit,
    onRemoveNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        RedesignRecipeHeading(title = stringResource(R.string.recipe_tips_title))
        Spacer(modifier = Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.card)
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            if (!tip.isNullOrBlank()) {
                Text(
                    text = tip,
                    style = RedesignType.tipText,
                    color = colors.title,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.dividerLine),
                )
                Spacer(modifier = Modifier.height(14.dp))
            }
            if (note.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.recipe_add_note),
                    style = RedesignType.noteLink,
                    color = colors.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onAddNote,
                        )
                        .padding(vertical = 4.dp),
                )
            } else {
                Text(
                    text = note,
                    style = RedesignType.tipText,
                    color = colors.title,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.redesign_recipe_edit_note),
                        style = RedesignType.subtitle,
                        color = colors.gray,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onEditNote,
                            )
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = stringResource(R.string.redesign_recipe_remove_note),
                        style = RedesignType.subtitle,
                        color = colors.ringProgress,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onRemoveNote,
                            )
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

/** "You might also like" heading with "All →" and a sideways row of 150x200 photo cards. */
@Composable
fun RedesignRelatedRow(
    related: List<Recipe>,
    onOpenRecipe: (String) -> Unit,
    onOpenRelated: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.recipe_you_might_also_like),
) {
    Column(modifier = modifier.fillMaxWidth()) {
        RedesignSectionHeading(
            title = title,
            onAllClick = onOpenRelated,
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(related, key = { it.id }) { recipe ->
                val chooseCategories = stringResource(R.string.cd_choose_categories)
                RedesignPhotoCard(
                    title = recipeTitle(recipe.name, uppercase = false),
                    meta = recipeMeta(recipe),
                    imageModel = rememberRecipeImageModel(recipe),
                    placeholderKind = recipe.kind,
                    placeholderSeed = recipe.id,
                    titleStyle = RedesignType.tileTitle.copy(fontSize = 22.sp, lineHeight = 24.sp),
                    onClick = { onOpenRecipe(recipe.id) },
                    onLongClick = rememberRecipeLongClick(recipe),
                    longClickLabel = chooseCategories,
                    modifier = Modifier.size(width = 150.dp, height = 200.dp),
                )
            }
            item(key = "more") {
                RedesignMoreCard(
                    sectionTitle = title,
                    onClick = onOpenRelated,
                    modifier = Modifier.size(width = 150.dp, height = 200.dp),
                )
            }
        }
    }
}

/** Centered note dialog: radius 32 card, title, text field, Cancel and Save. */
@Composable
fun RedesignNoteDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = RedesignTheme.colors
    var text by remember { mutableStateOf(initial) }
    val noteLabel = stringResource(R.string.recipe_note_cd)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        LuxLocalizedContent {
        DialogBlurBehind()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(colors.card)
                .padding(24.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.redesign_recipe_note_title),
                    style = RedesignType.confirmTitle,
                    color = colors.title,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.fieldBackground)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .semantics { contentDescription = noteLabel },
                ) {
                    if (text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.redesign_recipe_note_hint),
                            style = RedesignType.body,
                            color = colors.gray,
                        )
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = { next -> if (next.length <= NOTE_MAX_LENGTH) text = next },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = RedesignType.body.copy(
                            color = colors.fieldText,
                            fontFamily = luxInputFontFamily(text),
                        ),
                        cursorBrush = SolidColor(colors.fieldText),
                        maxLines = 6,
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RedesignCancelButton(
                        text = stringResource(R.string.redesign_cancel),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    RedesignLightButton(
                        text = stringResource(R.string.redesign_recipe_note_save),
                        onClick = {
                            onSave(text)
                            onDismiss()
                        },
                        enabled = text.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        height = 56.dp,
                        radius = 18.dp,
                    )
                }
            }
        }
            }
    }
}

/** One step as shown in the step timer popup. */
data class RecipePopupStep(
    val text: String,
    val timerSeconds: Int?,
)

/**
 * Step timer popup for recipe steps. [openKey] is the timer key of the open step;
 * [keyForIndex] maps a 0-based step index to its timer key.
 */
@Composable
fun RecipeStepTimerPopup(
    openKey: Int?,
    steps: List<RecipePopupStep>,
    keyForIndex: (Int) -> Int,
    timerUi: RecipeTimerUi,
    animationsEnabled: Boolean,
) {
    if (openKey == null) return
    val index = TimerKeys.displayStep(openKey) - 1
    val step = steps.getOrNull(index) ?: return
    val defaultDuration = step.timerSeconds?.takeIf { it > 0 }?.let { it * 1000L }
    val hasNext = index < steps.lastIndex
    StepTimerSheet(
        stepNumber = index + 1,
        stepCount = steps.size,
        stepText = step.text,
        timer = timerUi.timers.firstOrNull { it.stepNumber == openKey },
        nowMillis = timerUi.nowMillis,
        animationsEnabled = animationsEnabled,
        permissions = timerUi.permissions,
        hasOfferedPermissions = timerUi.hasOfferedPermissions,
        onPermissionsOffered = timerUi.onPermissionsOffered,
        onRefreshPermissions = timerUi.onRefreshPermissions,
        onStart = { defaultDuration?.let { timerUi.onStart(openKey, it) } },
        onPause = { timerUi.onPause(openKey) },
        onResume = { timerUi.onResume(openKey) },
        onReset = { timerUi.onReset(openKey) },
        onStopRinging = { timerUi.onStopRinging(openKey) },
        onAdjustDuration = {},
        onDismiss = timerUi.onCloseStep,
        defaultDurationMillis = defaultDuration,
        range = null,
        hasNext = hasNext,
        onNext = { if (hasNext) timerUi.onOpenStep(keyForIndex(index + 1)) },
    )
}

private const val NOTE_MAX_LENGTH = 500
