package com.lux.app.feature.recipe

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lux.app.R
import com.lux.app.core.designsystem.component.DifficultyBadge
import com.lux.app.core.designsystem.component.labelRes
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.luxInputFontFamily
import com.lux.app.core.designsystem.theme.LuxShapes
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.model.Difficulty
import com.lux.app.feature.doughmaker.RollingFitText
import com.lux.app.core.locale.luxDigits
import com.lux.app.core.locale.mirrorInRtl
import com.lux.app.core.locale.LuxLocalizedContent

private const val NOTE_MAX_LENGTH = 600

/** Gray section title, for example INGREDIENTS or INSTRUCTIONS. */
@Composable
fun RecipeSectionHeading(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displaySmall,
) {
    Text(
        text = text.uppercase(),
        style = style,
        color = LuxTheme.colors.mutedText,
        modifier = modifier,
    )
}

/** Small gray group title inside the ingredients, for example SAUCE or CHEESE. */
@Composable
fun RecipeSubHeading(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelLarge,
) {
    Text(
        text = text.uppercase(),
        style = style,
        color = LuxTheme.colors.mutedText,
        modifier = modifier,
    )
}

@Composable
fun RecipeDivider(
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    color: Color = LuxTheme.colors.divider,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color.copy(alpha = alpha)),
    )
}

/** Three columns: difficulty with stars, then two minute values, each with a label and a sub label. */
@Composable
fun RecipeStatsRow(
    difficulty: Difficulty,
    middleLabel: String,
    middleMinutes: Int,
    endLabel: String,
    endMinutes: Int,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val difficultyText = stringResource(difficulty.labelRes)
    val difficultyDescription = stringResource(R.string.cd_recipe_difficulty, difficultyText)
    val minutesText = stringResource(R.string.recipe_minutes_label).uppercase()
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        StatColumn(
            label = stringResource(R.string.recipe_difficulty_label),
            sub = difficultyText,
            subMuted = false,
            modifier = Modifier.weight(1f),
        ) {
            DifficultyBadge(
                difficulty = difficulty,
                animateStars = animationsEnabled,
                contentDescription = difficultyDescription,
                horizontalPadding = 12.dp,
                verticalPadding = 5.dp,
                starSize = 16.dp,
                starGap = 3.dp,
                startDelayMillis = 160L,
            )
        }
        StatColumn(
            label = middleLabel,
            sub = minutesText,
            subMuted = true,
            modifier = Modifier.weight(1f),
        ) {
            StatNumber(middleMinutes)
        }
        StatColumn(
            label = endLabel,
            sub = minutesText,
            subMuted = true,
            modifier = Modifier.weight(1f),
        ) {
            StatNumber(endMinutes)
        }
    }
}

@Composable
private fun StatColumn(
    label: String,
    sub: String,
    subMuted: Boolean,
    modifier: Modifier = Modifier,
    value: @Composable () -> Unit,
) {
    val colors = LuxTheme.colors
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = colors.mutedText,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier.height(LuxDimens.recipeStatsValueHeight),
            contentAlignment = Alignment.Center,
        ) {
            value()
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = sub.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = if (subMuted) colors.mutedText else colors.topBarContent,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StatNumber(value: Int) {
    Text(
        text = value.luxDigits(),
        style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp, lineHeight = 36.sp),
        color = LuxTheme.colors.topBarContent,
        maxLines = 1,
    )
}

/** DOUGH / PIZZA pair of pills. Exactly one is selected. */
@Composable
fun RecipeModePills(
    isDoughSelected: Boolean,
    onSelect: (Boolean) -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val groupDescription = stringResource(R.string.recipe_mode_group_cd)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup()
            .semantics { contentDescription = groupDescription },
        horizontalArrangement = Arrangement.spacedBy(LuxDimens.recipeModeGap),
    ) {
        ModePill(
            label = stringResource(R.string.recipe_mode_dough),
            selected = isDoughSelected,
            animationsEnabled = animationsEnabled,
            onClick = { onSelect(true) },
            modifier = Modifier.weight(1f),
        )
        ModePill(
            label = stringResource(R.string.recipe_mode_pizza),
            selected = !isDoughSelected,
            animationsEnabled = animationsEnabled,
            onClick = { onSelect(false) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val duration = if (animationsEnabled) 260 else 0
    val background by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.pillSurface,
        animationSpec = tween(duration),
        label = "modePillBackground",
    )
    val contentColor = colors.pillContent
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && animationsEnabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "modePillScale",
    )
    val upperLabel = label.uppercase()
    val stateText = stringResource(
        if (selected) R.string.recipe_mode_selected else R.string.recipe_mode_not_selected,
        upperLabel,
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = LuxDimens.recipeModePillHeight)
            .clip(CircleShape)
            .background(background, CircleShape)
            .then(
                if (selected && colors.accentSelectedRing.alpha > 0f) {
                    Modifier.border(1.dp, colors.accentSelectedRing, CircleShape)
                } else {
                    Modifier
                },
            )
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { stateDescription = stateText }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = upperLabel,
            style = MaterialTheme.typography.headlineSmall,
            color = contentColor,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** Rounded card that holds the baking, storage or tips text. */
@Composable
fun RecipeInfoCard(
    title: String,
    modifier: Modifier = Modifier,
    corner: Dp = LuxDimens.recipeCardCorner,
    titleStyle: TextStyle = MaterialTheme.typography.headlineSmall,
    titleSpacing: Dp = 8.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LuxTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner))
            .background(colors.cardSurface)
            .padding(LuxDimens.recipeCardPadding),
    ) {
        Text(
            text = title.uppercase(),
            style = titleStyle,
            color = colors.cardContent,
        )
        Spacer(modifier = Modifier.height(titleSpacing))
        content()
    }
}

/** Solid light square that fills with the accent color and a tick when checked. */
@Composable
fun IngredientCheckbox(
    checked: Boolean,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = rememberAnimationsEnabled(),
) {
    val colors = LuxTheme.colors
    val duration = if (animationsEnabled) 180 else 0
    val fill by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.topBarContent,
        animationSpec = tween(duration),
        label = "ingredientCheckFill",
    )
    val tickColor by animateColorAsState(
        targetValue = if (checked) colors.onAccent else Color.Transparent,
        animationSpec = tween(duration),
        label = "ingredientCheckTick",
    )
    val tickScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.3f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "ingredientCheckScale",
    )
    Box(
        modifier = modifier
            .size(LuxDimens.recipeCheckbox)
            .clip(RoundedCornerShape(LuxDimens.recipeCheckboxCorner))
            .background(fill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = tickColor,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer {
                    scaleX = tickScale
                    scaleY = tickScale
                },
        )
    }
}

/**
 * One ingredient row: checkbox (optional), name, optional ">" chevron and the amount on the
 * right. The whole row toggles the checkbox; the chevron is its own button.
 */
@Composable
fun RecipeIngredientRow(
    name: String,
    amountText: String,
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    chevron: (() -> Unit)? = null,
    chevronDescription: String? = null,
    animationsEnabled: Boolean = rememberAnimationsEnabled(),
) {
    val colors = LuxTheme.colors
    val nameColor by animateColorAsState(
        targetValue = if (checked) colors.mutedText else colors.topBarContent,
        animationSpec = tween(if (animationsEnabled) 200 else 0),
        label = "ingredientNameColor",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val rowModifier = if (onCheckedChange != null) {
        modifier
            .fillMaxWidth()
            .heightIn(min = LuxDimens.recipeRowMinHeight)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
    } else {
        modifier
            .fillMaxWidth()
            .heightIn(min = LuxDimens.recipeRowMinHeight)
    }
    Row(modifier = rowModifier, verticalAlignment = Alignment.CenterVertically) {
        if (onCheckedChange != null) {
            IngredientCheckbox(checked = checked, animationsEnabled = animationsEnabled)
            Spacer(modifier = Modifier.width(12.dp))
        }
        Row(modifier = Modifier.weight(0.58f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = name.uppercase(),
                style = MaterialTheme.typography.headlineSmall,
                color = nameColor,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (chevron != null) {
                val chevronInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = chevronInteraction,
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClick = chevron,
                        )
                        .semantics {
                            if (chevronDescription != null) {
                                contentDescription = chevronDescription
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.topBarContent,
                        modifier = Modifier.size(22.dp).mirrorInRtl(),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        RollingFitText(
            text = amountText.uppercase(),
            style = MaterialTheme.typography.headlineSmall,
            color = if (checked) colors.mutedText else colors.topBarContent,
            maxFontSize = 20.sp,
            enabled = animationsEnabled,
            modifier = Modifier.weight(0.42f),
            textAlign = TextAlign.Start,
        )
    }
}

/** Wide ingredient row for drink and bakery pages: 20 dp checkbox, 200 dp name, amount on the right. */
@Composable
fun RecipeIngredientRowWide(
    name: String,
    amountText: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    nameWidth: Dp = 200.dp,
) {
    val colors = LuxTheme.colors
    val nameColor by animateColorAsState(
        targetValue = if (checked) colors.mutedText else colors.topBarContent,
        animationSpec = tween(if (animationsEnabled) 200 else 0),
        label = "wideIngredientNameColor",
    )
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IngredientCheckbox(checked = checked, animationsEnabled = animationsEnabled)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = name.uppercase(),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 23.sp,
                lineHeight = 27.sp,
            ),
            color = nameColor,
            maxLines = 2,
            modifier = Modifier.width(nameWidth),
        )
        RollingFitText(
            text = amountText.uppercase(),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 23.sp,
                lineHeight = 27.sp,
            ),
            color = if (checked) colors.mutedText else colors.topBarContent,
            maxFontSize = 23.sp,
            enabled = animationsEnabled,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
        )
    }
}

/** One numbered instruction: gray number, white text. */
@Composable
fun RecipeStepRow(
    number: Int,
    text: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.titleLarge,
    numberStyle: TextStyle = MaterialTheme.typography.titleLarge,
    numberWidth: Dp = LuxDimens.recipeStepNumberWidth,
    verticalPadding: Dp = 0.dp,
    timerSeconds: Int? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = LuxTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .padding(vertical = verticalPadding),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = number.luxDigits() + ".",
            style = numberStyle,
            color = colors.mutedText,
            modifier = Modifier.width(numberWidth),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = text.uppercase(),
                style = textStyle,
                color = colors.topBarContent,
            )
            if (timerSeconds != null && timerSeconds > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.recipe_step_timer,
                        (timerSeconds / 60).coerceAtLeast(1),
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.mutedText,
                )
            }
        }
    }
}

/** "+ ADD MY NOTE" line, or the saved note with edit and remove actions. */
@Composable
fun RecipeNoteSection(
    note: String?,
    onAdd: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        if (note.isNullOrBlank()) {
            NoteAction(
                text = stringResource(R.string.recipe_add_note),
                color = colors.cardMuted,
                onClick = onAdd,
            )
        } else {
            Text(
                text = note.uppercase(),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.cardContent,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                NoteAction(
                    text = stringResource(R.string.recipe_edit_note),
                    color = colors.cardMuted,
                    onClick = onEdit,
                )
                Spacer(modifier = Modifier.width(18.dp))
                NoteAction(
                    text = stringResource(R.string.recipe_remove_note),
                    color = colors.errorText,
                    onClick = onRemove,
                )
            }
        }
    }
}

@Composable
private fun NoteAction(
    text: String,
    color: Color,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .clip(LuxShapes.card)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = 44.dp)
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = color,
        )
    }
}

/** Small popup that edits the note. SAVE keeps the text, CANCEL changes nothing. */
@Composable
fun RecipeNoteDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = LuxTheme.colors
    var text by remember { mutableStateOf(initial) }
    val noteLabel = stringResource(R.string.recipe_note_cd)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        shape = RoundedCornerShape(LuxDimens.dialogCorner),
        title = {

            LuxLocalizedContent {
            Text(
                text = stringResource(R.string.recipe_note_title).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.cardContent,
            )
        
            }

        },
        text = {

            LuxLocalizedContent {
            OutlinedTextField(
                value = text,
                onValueChange = { next ->
                    if (next.length <= NOTE_MAX_LENGTH) text = next
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = noteLabel },
                placeholder = {
                    Text(
                        text = stringResource(R.string.recipe_note_hint).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.cardMuted,
                    )
                },
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    color = colors.cardContent,
                    fontFamily = luxInputFontFamily(text),
                ),
                minLines = LuxDimens.recipeNoteFieldMinLines,
                maxLines = 6,
                shape = RoundedCornerShape(LuxDimens.dialogFieldCorner),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.cardContent,
                    unfocusedTextColor = colors.cardContent,
                    cursorColor = colors.cardContent,
                    focusedContainerColor = colors.navSurface,
                    unfocusedContainerColor = colors.navSurface,
                    focusedBorderColor = colors.cardContent,
                    unfocusedBorderColor = colors.cardMuted,
                    focusedPlaceholderColor = colors.cardMuted,
                    unfocusedPlaceholderColor = colors.cardMuted,
                ),
            )
        
            }

        },
        confirmButton = {

            LuxLocalizedContent {
            TextButton(
                enabled = text.isNotBlank(),
                onClick = {
                    onSave(text)
                    onDismiss()
                },
            ) {
                Text(
                    text = stringResource(R.string.recipe_note_save).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (text.isNotBlank()) colors.cardContent else colors.cardMuted,
                )
            }
        
            }

        },
        dismissButton = {

            LuxLocalizedContent {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.recipe_note_cancel).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.cardMuted,
                )
            }
        
            }

        },
    )
}

/** Heading with a ">" chevron, for example YOU MIGHT ALSO LIKE > or USED IN >. */
@Composable
fun RecipeHeadingLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = LuxTheme.colors.topBarContent,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(LuxShapes.card)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text.uppercase(),
            style = style,
            color = color,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(24.dp).mirrorInRtl(),
        )
    }
}

