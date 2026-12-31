package com.lux.app.feature.newrecipe

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LuxNight
import com.lux.app.core.designsystem.theme.LuxPaper
import com.lux.app.core.designsystem.theme.LuxSettingDivider
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.core.designsystem.theme.luxInputFontFamily
import com.lux.app.core.designsystem.theme.LuxWhite
import com.lux.app.domain.model.BakeryCategory
import com.lux.app.domain.model.BakeryTimeKind
import com.lux.app.domain.model.DrinkCategory
import com.lux.app.domain.model.DrinkMethod
import com.lux.app.domain.model.OvenSurface
import com.lux.app.domain.model.RecipeIngredientUnit
import com.lux.app.domain.model.RecipeMeal
import com.lux.app.domain.model.UserRecipeType
import java.io.File
import kotlinx.coroutines.delay
import com.lux.app.core.locale.mirrorInRtl
import com.lux.app.core.locale.LuxLocalizedContent

val FormPageMaxWidth = 600.dp
val FormSideMargin = 20.dp
val FormCardCorner = 18.dp
val FormCardPadding = 14.dp
val FormCardGap = 10.dp
val FormTextSpacing = 0.3.sp
val FormPlaceholderColor = Color(0xFF8F8B8A)
val FormDashedColor = Color(0xFF8A8584)
private val FormFieldHeight = 44.dp
private val FormFieldCorner = 14.dp

/** Shows typed text in capitals without changing what is stored. */
private val UppercaseTransformation = VisualTransformation { text ->
    TransformedText(
        AnnotatedString(text.text.uppercase()),
        OffsetMapping.Identity,
    )
}

// ---- Text fields ----

@Composable
fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    error: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    textAlign: TextAlign = TextAlign.Start,
    singleLine: Boolean = true,
    height: Dp = FormFieldHeight,
    horizontalPadding: Dp = 12.dp,
    textSize: TextUnit = 20.sp,
) {
    val colors = LuxTheme.colors
    val shape = RoundedCornerShape(FormFieldCorner)
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val bringIntoView = remember { BringIntoViewRequester() }

    LaunchedEffect(focused) {
        if (focused) {
            bringIntoView.bringIntoView()
            delay(280)
            bringIntoView.bringIntoView()
        }
    }

    val textStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = textSize,
        lineHeight = (textSize.value + 4).sp,
        letterSpacing = FormTextSpacing,
        color = LuxWhite,
        textAlign = textAlign,
    )
    Box(
        modifier = modifier
            .height(height)
            .bringIntoViewRequester(bringIntoView)
            .clip(shape)
            .background(LuxNight, shape)
            .then(
                if (error) {
                    Modifier.border(1.dp, colors.errorText, shape)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = horizontalPadding, vertical = if (singleLine) 0.dp else 10.dp),
        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (singleLine) Modifier else Modifier.height(height - 20.dp)),
            textStyle = textStyle.copy(fontFamily = luxInputFontFamily(value)),
            cursorBrush = SolidColor(LuxWhite),
            visualTransformation = UppercaseTransformation,
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else Int.MAX_VALUE,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = if (singleLine) imeAction else ImeAction.Default,
            ),
            interactionSource = interactionSource,
            decorationBox = { inner ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = textStyle.copy(color = FormPlaceholderColor),
                            maxLines = if (singleLine) 1 else 4,
                            softWrap = singleLine,
                            overflow = TextOverflow.Clip,
                        )
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
fun FormErrorText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall.copy(
            fontSize = 18.sp,
            lineHeight = 22.sp,
            letterSpacing = FormTextSpacing,
        ),
        color = LuxTheme.colors.errorText,
        modifier = modifier,
    )
}

// ---- Cards and titles ----

@Composable
fun FormSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineLarge.copy(
            fontSize = 28.sp,
            lineHeight = 32.sp,
            letterSpacing = FormTextSpacing,
        ),
        color = LuxTheme.colors.mutedText,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = FormSideMargin, end = FormSideMargin, top = 22.dp, bottom = 8.dp),
    )
}

@Composable
fun FormCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FormSideMargin)
            .clip(RoundedCornerShape(FormCardCorner))
            .background(LuxTheme.colors.cardSurface),
        content = content,
    )
}

@Composable
fun FormDivider(modifier: Modifier = Modifier, inset: Dp = 0.dp) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = inset)
            .height(1.dp)
            .background(LuxSettingDivider),
    )
}

// ---- Fit value text ----

@Composable
fun FitValueText(
    text: String,
    modifier: Modifier = Modifier,
    maxFontSize: TextUnit = 22.sp,
    color: Color = LuxWhite,
    textAlign: TextAlign = TextAlign.Center,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val baseStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = maxFontSize,
        lineHeight = (maxFontSize.value + 4).sp,
        letterSpacing = FormTextSpacing,
    )
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val widthPx = with(density) { maxWidth.toPx() }
        val measured = measurer.measure(
            text = text,
            style = baseStyle,
            maxLines = 1,
            softWrap = false,
        )
        val fitted = if (widthPx > 0f && measured.size.width > widthPx) {
            (maxFontSize.value * widthPx / measured.size.width).coerceAtLeast(12f).sp
        } else {
            maxFontSize
        }
        Text(
            text = text,
            style = baseStyle.copy(fontSize = fitted, lineHeight = (fitted.value + 4).sp),
            color = color,
            maxLines = 1,
            softWrap = false,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// ---- Steppers ----

@Composable
fun FormStepperRow(
    label: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val decreaseDescription = stringResource(R.string.new_recipe_decrease_cd)
    val increaseDescription = stringResource(R.string.new_recipe_increase_cd)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 22.sp,
                lineHeight = 26.sp,
                letterSpacing = FormTextSpacing,
            ),
            color = LuxWhite,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StepperRoundButton(
                isPlus = false,
                enabled = canDecrease,
                description = decreaseDescription,
                onClick = onDecrease,
            )
            FitValueText(
                text = valueText,
                modifier = Modifier.width(76.dp),
            )
            StepperRoundButton(
                isPlus = true,
                enabled = canIncrease,
                description = increaseDescription,
                onClick = onIncrease,
            )
        }
    }
}

@Composable
private fun StepperRoundButton(
    isPlus: Boolean,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    Canvas(
        modifier = Modifier
            .size(36.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clip(CircleShape)
            .background(LuxNight, CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
    ) {
        val stroke = 2.5.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        val arm = 6.dp.toPx()
        val color = colors.cardContent
        drawLine(
            color = color,
            start = Offset(center.x - arm, center.y),
            end = Offset(center.x + arm, center.y),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        if (isPlus) {
            drawLine(
                color = color,
                start = Offset(center.x, center.y - arm),
                end = Offset(center.x, center.y + arm),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

// ---- Segmented and grid choices ----

@Composable
fun <T> FormSegmented(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val trackShape = RoundedCornerShape(22.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(trackShape)
            .background(LuxNight)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val background by animateColorAsState(
                targetValue = if (isSelected) colors.accent else Color.Transparent,
                animationSpec = if (animationsEnabled) tween(180) else snap(),
                label = "formSegmentBackground",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.onAccent else colors.cardContent,
                animationSpec = if (animationsEnabled) tween(180) else snap(),
                label = "formSegmentText",
            )
            val optionShape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(optionShape)
                    .background(background, optionShape)
                    .selectable(
                        selected = isSelected,
                        onClick = { onSelect(value) },
                        role = Role.RadioButton,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    )
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 19.sp,
                        lineHeight = 22.sp,
                        letterSpacing = FormTextSpacing,
                    ),
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun <T> FormChoiceGrid(
    options: List<Pair<T, String>>,
    selected: T,
    columns: Int,
    onSelect: (T) -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { (value, label) ->
                    val isSelected = value == selected
                    val background by animateColorAsState(
                        targetValue = if (isSelected) colors.accent else LuxNight,
                        animationSpec = if (animationsEnabled) tween(180) else snap(),
                        label = "gridChoiceBackground",
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) colors.onAccent else colors.cardContent,
                        animationSpec = if (animationsEnabled) tween(180) else snap(),
                        label = "gridChoiceText",
                    )
                    val shape = RoundedCornerShape(22.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(shape)
                            .background(background, shape)
                            .selectable(
                                selected = isSelected,
                                onClick = { onSelect(value) },
                                role = Role.RadioButton,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            )
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 19.sp,
                                lineHeight = 22.sp,
                                letterSpacing = FormTextSpacing,
                            ),
                            color = textColor,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FormCheckbox(
    checked: Boolean,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val duration = if (animationsEnabled) 180 else 0
    val fill by animateColorAsState(
        targetValue = if (checked) colors.accent else Color.Transparent,
        animationSpec = tween(duration),
        label = "formCheckFill",
    )
    val border by animateColorAsState(
        targetValue = if (checked) LuxPaper else FormDashedColor,
        animationSpec = tween(duration),
        label = "formCheckBorder",
    )
    val tickScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.3f,
        animationSpec = if (animationsEnabled) tween(180) else snap(),
        label = "formCheckScale",
    )
    val tickAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (animationsEnabled) tween(140) else snap(),
        label = "formCheckAlpha",
    )
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(shape)
            .background(fill, shape)
            .border(2.dp, border, shape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(14.dp)
                .graphicsLayer {
                    scaleX = tickScale
                    scaleY = tickScale
                    alpha = tickAlpha
                },
        ) {
            val path = Path().apply {
                moveTo(size.width * 0.05f, size.height * 0.52f)
                lineTo(size.width * 0.40f, size.height * 0.86f)
                lineTo(size.width * 0.96f, size.height * 0.14f)
            }
            drawPath(
                path = path,
                color = LuxPaper,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
fun FormCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FormCheckbox(checked = checked, animationsEnabled = animationsEnabled)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 22.sp,
                lineHeight = 26.sp,
                letterSpacing = FormTextSpacing,
            ),
            color = LuxWhite,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun ExtrasCheckboxCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LuxTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FormSideMargin)
            .clip(RoundedCornerShape(FormCardCorner))
            .background(colors.cardSurface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .toggleable(
                    value = checked,
                    role = Role.Checkbox,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onValueChange = onCheckedChange,
                )
                .padding(horizontal = FormCardPadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FormCheckbox(checked = checked, animationsEnabled = animationsEnabled)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 23.sp,
                        lineHeight = 27.sp,
                        letterSpacing = FormTextSpacing,
                    ),
                    color = colors.cardContent,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 16.sp,
                        lineHeight = 19.sp,
                        letterSpacing = FormTextSpacing,
                    ),
                    color = colors.cardMuted,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        AnimatedVisibility(
            visible = checked,
            enter = if (animationsEnabled) {
                expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180))
            } else {
                EnterTransition.None
            },
            exit = if (animationsEnabled) {
                shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(140))
            } else {
                ExitTransition.None
            },
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                FormDivider(inset = FormCardPadding)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = FormCardPadding,
                            end = FormCardPadding,
                            top = 12.dp,
                            bottom = 14.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(FormCardGap),
                    content = content,
                )
            }
        }
    }
}

// ---- Dashed add button ----

@Composable
fun DashedAddButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .drawBehind {
                val stroke = 1.dp.toPx()
                drawRoundRect(
                    color = FormDashedColor,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
                        ),
                    ),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 19.sp,
                lineHeight = 22.sp,
                letterSpacing = FormTextSpacing,
            ),
            color = LuxWhite,
            maxLines = 1,
        )
    }
}

// ---- Animated row list ----

private class RowPresence<T>(val key: Any, item: T, visible: Boolean) {
    var item by mutableStateOf(item)
    var visible by mutableStateOf(visible)
}

/**
 * Column that animates rows in and out. A removed row stays composed for the short exit
 * animation, then drops out. With animations off the list changes at once.
 */
@Composable
fun <T> AnimatedRowColumn(
    items: List<T>,
    keyOf: (T) -> Any,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    gap: Dp = 10.dp,
    content: @Composable (T) -> Unit,
) {
    val entries = remember { mutableStateListOf<RowPresence<T>>() }
    LaunchedEffect(items, animationsEnabled) {
        val wanted = items.associateBy(keyOf)
        entries.forEach { entry ->
            val match = wanted[entry.key]
            if (match != null) {
                entry.item = match
                entry.visible = true
            } else {
                entry.visible = false
            }
        }
        val known = entries.map { it.key }.toSet()
        val added = items.filter { keyOf(it) !in known }
            .map { RowPresence(key = keyOf(it), item = it, visible = !animationsEnabled) }
        if (added.isNotEmpty()) {
            entries.addAll(added)
            if (animationsEnabled) {
                withFrameNanos { }
                added.forEach { it.visible = true }
            }
        }
        if (entries.any { keyOf(it.item) !in wanted }) {
            if (animationsEnabled) delay(240)
            val iterator = entries.iterator()
            while (iterator.hasNext()) {
                if (keyOf(iterator.next().item) !in wanted) iterator.remove()
            }
        }
    }
    Column(modifier = modifier.fillMaxWidth()) {
        entries.forEachIndexed { index, entry ->
            key(entry.key) {
                AnimatedVisibility(
                    visible = entry.visible,
                    enter = if (animationsEnabled) {
                        expandVertically(animationSpec = tween(200)) +
                            fadeIn(animationSpec = tween(160))
                    } else {
                        EnterTransition.None
                    },
                    exit = if (animationsEnabled) {
                        shrinkVertically(animationSpec = tween(180)) +
                            fadeOut(animationSpec = tween(120))
                    } else {
                        ExitTransition.None
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (index > 0) gap else 0.dp),
                    ) {
                        content(entry.item)
                    }
                }
            }
        }
    }
}

// ---- Ingredient rows ----

@Composable
fun ingredientUnitLabel(unit: RecipeIngredientUnit): String = when (unit) {
    RecipeIngredientUnit.GRAM -> stringResource(R.string.new_recipe_unit_g)
    RecipeIngredientUnit.MILLILITER -> stringResource(R.string.new_recipe_unit_ml)
    RecipeIngredientUnit.LITER -> stringResource(R.string.new_recipe_unit_l)
    RecipeIngredientUnit.TEASPOON -> stringResource(R.string.new_recipe_unit_tsp)
    RecipeIngredientUnit.PIECE -> stringResource(R.string.new_recipe_unit_pcs)
    RecipeIngredientUnit.OUNCE -> stringResource(R.string.new_recipe_unit_oz)
}

@Composable
fun IngredientRow(
    row: IngredientRowDraft,
    placeholder: String,
    errorMessage: String?,
    onNameChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onCycleUnit: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val unitDescription = stringResource(R.string.new_recipe_unit_cd)
    val removeDescription = stringResource(R.string.new_recipe_remove_ingredient_cd)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FormTextField(
                value = row.name,
                onValueChange = onNameChange,
                placeholder = placeholder,
                modifier = Modifier.weight(1f),
                error = errorMessage != null,
            )
            FormTextField(
                value = row.amount,
                onValueChange = onAmountChange,
                placeholder = stringResource(R.string.new_recipe_amount_hint),
                modifier = Modifier.width(62.dp),
                keyboardType = KeyboardType.Decimal,
                textAlign = TextAlign.Center,
                horizontalPadding = 4.dp,
            )
            val unitShape = RoundedCornerShape(FormFieldCorner)
            Box(
                modifier = Modifier
                    .size(width = 52.dp, height = FormFieldHeight)
                    .clip(unitShape)
                    .background(colors.accent, unitShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onCycleUnit,
                    )
                    .semantics { contentDescription = unitDescription }
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ingredientUnitLabel(row.unit),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 18.sp,
                        lineHeight = 20.sp,
                        letterSpacing = FormTextSpacing,
                    ),
                    color = colors.onAccent,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            RemoveXButton(
                description = removeDescription,
                onClick = onRemove,
            )
        }
        if (errorMessage != null) {
            FormErrorText(
                text = errorMessage,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun RemoveXButton(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = FormFieldHeight,
) {
    Box(
        modifier = modifier
            .width(24.dp)
            .height(height)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "×",
            style = TextStyle(
                fontFamily = MaterialTheme.typography.headlineSmall.fontFamily,
                fontSize = 28.sp,
                lineHeight = 28.sp,
                letterSpacing = FormTextSpacing,
            ),
            color = LuxTheme.colors.cardMuted,
            maxLines = 1,
        )
    }
}

// ---- Instructions ----

@Composable
fun StepItem(
    index: Int,
    step: StepDraft,
    errorMessage: String?,
    onTextChange: (String) -> Unit,
    onTimerChange: (String) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val labelStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = 21.sp,
        lineHeight = 24.sp,
        letterSpacing = FormTextSpacing,
    )
    val smallStyle = MaterialTheme.typography.labelLarge.copy(
        fontSize = 17.sp,
        lineHeight = 20.sp,
        letterSpacing = FormTextSpacing,
    )
    val removeDescription = stringResource(R.string.new_recipe_remove_step_cd)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.new_recipe_step, index + 1),
                style = labelStyle,
                color = colors.cardMuted,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.new_recipe_timer),
                style = smallStyle,
                color = colors.cardMuted,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(6.dp))
            FormTextField(
                value = step.timerMinutes,
                onValueChange = onTimerChange,
                placeholder = "0",
                modifier = Modifier.width(56.dp),
                keyboardType = KeyboardType.Number,
                textAlign = TextAlign.Center,
                height = 34.dp,
                horizontalPadding = 4.dp,
                imeAction = ImeAction.Done,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.new_recipe_min),
                style = smallStyle,
                color = colors.cardMuted,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(4.dp))
            RemoveXButton(
                description = removeDescription,
                onClick = onRemove,
                height = 34.dp,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        FormTextField(
            value = step.text,
            onValueChange = onTextChange,
            placeholder = stringResource(R.string.new_recipe_what_to_do),
            modifier = Modifier.fillMaxWidth(),
            error = errorMessage != null,
            singleLine = false,
            height = 64.dp,
        )
        if (errorMessage != null) {
            FormErrorText(
                text = errorMessage,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

// ---- Difficulty stars ----

@Composable
fun DifficultyStars(
    stars: Int,
    onStarClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        for (index in 1..3) {
            val selected = index <= stars
            val description = stringResource(R.string.new_recipe_star_cd, index)
            Canvas(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { onStarClick(index) },
                    )
                    .semantics { contentDescription = description },
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outer = 13.dp.toPx()
                val inner = 5.8.dp.toPx()
                val path = Path()
                for (point in 0 until 10) {
                    val radius = if (point % 2 == 0) outer else inner
                    val angle = Math.toRadians((-90 + point * 36).toDouble())
                    val x = center.x + (radius * Math.cos(angle)).toFloat()
                    val y = center.y + (radius * Math.sin(angle)).toFloat()
                    if (point == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                if (selected) {
                    drawPath(path = path, color = LuxPaper)
                } else {
                    drawPath(
                        path = path,
                        color = colors.cardContent,
                        style = Stroke(
                            width = 1.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }
        }
    }
}

// ---- Calculated amount rows ----

@Composable
fun CalculatedAmountRows(
    rows: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        rows.forEach { (label, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 21.sp,
                        lineHeight = 24.sp,
                        letterSpacing = FormTextSpacing,
                    ),
                    color = LuxWhite,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 21.sp,
                        lineHeight = 24.sp,
                        letterSpacing = FormTextSpacing,
                    ),
                    color = LuxWhite,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            FormDivider()
        }
    }
}

// ---- Save button ----

@Composable
fun SaveRecipeButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.6f }
            .clip(shape)
            .background(colors.accent, shape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 26.sp,
                lineHeight = 30.sp,
                letterSpacing = FormTextSpacing,
            ),
            color = colors.onAccent,
            maxLines = 1,
        )
    }
}

// ---- Recipe type pill ----

@Composable
fun recipeTypeLabel(type: UserRecipeType): String = stringResource(
    when (type) {
        UserRecipeType.PIZZA -> R.string.new_recipe_type_pizza
        UserRecipeType.FOOD -> R.string.new_recipe_type_food
        UserRecipeType.DRINK -> R.string.new_recipe_type_drink
        UserRecipeType.BAKERY -> R.string.new_recipe_type_bakery
        UserRecipeType.DOUGH -> R.string.new_recipe_type_dough
        UserRecipeType.INGREDIENT -> R.string.new_recipe_type_ingredient
    },
)

@Composable
fun RecipeTypePill(
    open: Boolean,
    selected: UserRecipeType,
    onToggle: () -> Unit,
    onSelect: (UserRecipeType) -> Unit,
    animationsEnabled: Boolean,
    onBoundsChange: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val rotation by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = if (animationsEnabled) tween(200) else snap(),
        label = "recipeTypeArrow",
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FormSideMargin)
            .clip(RoundedCornerShape(26.dp))
            .background(colors.cardSurface)
            .onGloballyPositioned { onBoundsChange(it.boundsInRoot()) },
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = onToggle,
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.new_recipe_recipe_type),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        letterSpacing = FormTextSpacing,
                    ),
                    color = colors.cardMuted,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = recipeTypeLabel(selected),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 24.sp,
                        lineHeight = 28.sp,
                        letterSpacing = FormTextSpacing,
                    ),
                    color = colors.cardContent,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Canvas(
                    modifier = Modifier
                        .size(width = 20.dp, height = 12.dp)
                        .rotate(rotation),
                ) {
                    val stroke = 2.dp.toPx()
                    val path = Path().apply {
                        moveTo(stroke / 2f, stroke / 2f)
                        lineTo(size.width / 2f, size.height - stroke / 2f)
                        lineTo(size.width - stroke / 2f, stroke / 2f)
                    }
                    drawPath(
                        path = path,
                        color = colors.cardMuted,
                        style = Stroke(
                            width = stroke,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }
            AnimatedVisibility(
                visible = open,
                enter = if (animationsEnabled) {
                    expandVertically(animationSpec = tween(220)) +
                        fadeIn(animationSpec = tween(180))
                } else {
                    EnterTransition.None
                },
                exit = if (animationsEnabled) {
                    shrinkVertically(animationSpec = tween(180)) +
                        fadeOut(animationSpec = tween(140))
                } else {
                    ExitTransition.None
                },
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    FormDivider(modifier = Modifier.padding(top = 4.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        UserRecipeType.entries
                            .forEach { type ->
                            val isSelected = type == selected
                            val background by animateColorAsState(
                                targetValue = if (isSelected) colors.accent else Color.Transparent,
                                animationSpec = if (animationsEnabled) tween(180) else snap(),
                                label = "recipeTypeOptionBackground",
                            )
                            val textColor by animateColorAsState(
                                targetValue = if (isSelected) colors.onAccent else colors.cardContent,
                                animationSpec = if (animationsEnabled) tween(180) else snap(),
                                label = "recipeTypeOptionText",
                            )
                            val optionShape = RoundedCornerShape(22.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(optionShape)
                                    .background(background, optionShape)
                                    .selectable(
                                        selected = isSelected,
                                        onClick = { onSelect(type) },
                                        role = Role.RadioButton,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = recipeTypeLabel(type),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 22.sp,
                                        lineHeight = 26.sp,
                                        letterSpacing = FormTextSpacing,
                                    ),
                                    color = textColor,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---- Photo box ----

fun formPhotoModel(photo: String?): Any? {
    if (photo.isNullOrBlank()) return null
    return if (photo.startsWith("content://") || photo.startsWith("file://")) {
        photo
    } else {
        File(photo)
    }
}

@Composable
fun RecipePhotoBox(
    photo: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val shape = RoundedCornerShape(24.dp)
    val photoDescription = stringResource(R.string.new_recipe_photo_cd)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(shape)
            .background(colors.cardSurface, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = photoDescription }
            .then(
                if (photo == null) {
                    Modifier.drawBehind {
                        val stroke = 2.dp.toPx()
                        drawRoundRect(
                            color = FormDashedColor,
                            topLeft = Offset(stroke / 2f, stroke / 2f),
                            size = Size(size.width - stroke, size.height - stroke),
                            cornerRadius = CornerRadius(24.dp.toPx()),
                            style = Stroke(
                                width = stroke,
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(6.dp.toPx(), 5.dp.toPx()),
                                ),
                            ),
                        )
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            AsyncImage(
                model = formPhotoModel(photo),
                contentDescription = photoDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CameraIcon()
                Text(
                    text = stringResource(R.string.new_recipe_add_photo),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 24.sp,
                        lineHeight = 28.sp,
                        letterSpacing = FormTextSpacing,
                    ),
                    color = LuxWhite,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.new_recipe_camera_or_gallery),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 16.sp,
                        lineHeight = 19.sp,
                        letterSpacing = FormTextSpacing,
                    ),
                    color = colors.cardMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CameraIcon() {
    Canvas(modifier = Modifier.size(width = 46.dp, height = 38.dp)) {
        val stroke = 2.4.dp.toPx()
        val w = size.width
        val h = size.height
        val bodyTop = h * 0.24f
        val corner = 6.dp.toPx()
        val path = Path().apply {
            moveTo(w * 0.24f, bodyTop)
            lineTo(w * 0.34f, bodyTop)
            lineTo(w * 0.40f, h * 0.05f)
            lineTo(w * 0.60f, h * 0.05f)
            lineTo(w * 0.66f, bodyTop)
            lineTo(w - corner, bodyTop)
            quadraticTo(w, bodyTop, w, bodyTop + corner)
            lineTo(w, h - corner)
            quadraticTo(w, h, w - corner, h)
            lineTo(corner, h)
            quadraticTo(0f, h, 0f, h - corner)
            lineTo(0f, bodyTop + corner)
            quadraticTo(0f, bodyTop, w * 0.24f, bodyTop)
        }
        drawPath(
            path = path,
            color = LuxWhite,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(
            color = LuxWhite,
            radius = h * 0.20f,
            center = Offset(w / 2f, bodyTop + (h - bodyTop) / 2f),
            style = Stroke(width = stroke),
        )
    }
}

// ---- Header ----

@Composable
fun NewRecipeHeader(
    title: String,
    onBack: () -> Unit,
) {
    val colors = LuxTheme.colors
    val backDescription = stringResource(R.string.new_recipe_back_cd)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .background(colors.background),
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = FormPageMaxWidth)
                .fillMaxWidth()
                .padding(start = 16.dp, top = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(
                modifier = Modifier
                    .size(width = 20.dp, height = 30.dp)
                    .mirrorInRtl()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onBack,
                    )
                    .semantics { contentDescription = backDescription },
            ) {
                val strokeWidth = 5.dp.toPx()
                val half = strokeWidth / 2f
                val inset = 1.dp.toPx()
                val path = Path().apply {
                    moveTo(size.width - half - 2.dp.toPx(), half + inset)
                    lineTo(half + inset, size.height / 2f)
                    lineTo(size.width - half - 2.dp.toPx(), size.height - half - inset)
                }
                drawPath(
                    path = path,
                    color = colors.topBarContent,
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 40.sp,
                    lineHeight = 44.sp,
                    letterSpacing = FormTextSpacing,
                ),
                color = colors.topBarContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---- Photo sheet ----

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipePhotoSheet(
    hasPhoto: Boolean,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LuxTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface,
        contentColor = colors.cardContent,
        scrimColor = colors.sheetScrim,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.cardMuted) },
    ) {
        LuxLocalizedContent {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.new_recipe_photo_title),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 28.sp,
                    lineHeight = 32.sp,
                    letterSpacing = FormTextSpacing,
                ),
                color = colors.cardContent,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            PhotoSheetOption(
                text = stringResource(R.string.new_recipe_photo_camera),
                onClick = onCamera,
            )
            PhotoSheetOption(
                text = stringResource(R.string.new_recipe_photo_gallery),
                onClick = onGallery,
            )
            if (hasPhoto) {
                PhotoSheetOption(
                    text = stringResource(R.string.new_recipe_photo_remove),
                    color = colors.errorText,
                    onClick = onRemove,
                )
            }
        }
            }
    }
}

@Composable
private fun PhotoSheetOption(
    text: String,
    onClick: () -> Unit,
    color: Color = LuxTheme.colors.cardContent,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(LuxNight, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 22.sp,
                lineHeight = 26.sp,
                letterSpacing = FormTextSpacing,
            ),
            color = color,
            maxLines = 1,
        )
    }
}

// ---- Discard dialog ----

@Composable
fun DiscardRecipeDialog(
    title: String,
    onDismiss: () -> Unit,
    onDiscard: () -> Unit,
) {
    val colors = LuxTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        shape = RoundedCornerShape(20.dp),
        title = {

            LuxLocalizedContent {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = FormTextSpacing),
                color = colors.cardContent,
            )
        
            }

        },
        text = {

            LuxLocalizedContent {
            Text(
                text = stringResource(R.string.new_recipe_discard_body),
                style = MaterialTheme.typography.bodyMedium.copy(letterSpacing = FormTextSpacing),
                color = colors.cardContent,
            )
        
            }

        },
        confirmButton = {

            LuxLocalizedContent {
            TextButton(onClick = onDiscard) {
                Text(
                    text = stringResource(R.string.new_recipe_discard_confirm),
                    color = colors.errorText,
                )
            }
        
            }

        },
        dismissButton = {

            LuxLocalizedContent {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.new_recipe_cancel),
                    color = colors.cardContent,
                )
            }
        
            }

        },
    )
}

// ---- Small label helpers ----

@Composable
fun surfaceLabel(surface: OvenSurface): String = stringResource(
    when (surface) {
        OvenSurface.STONE -> R.string.new_recipe_surface_stone
        OvenSurface.STEEL -> R.string.new_recipe_surface_steel
        OvenSurface.PAN -> R.string.new_recipe_surface_pan
    },
)

@Composable
fun drinkCategoryLabel(category: DrinkCategory): String = stringResource(
    when (category) {
        DrinkCategory.COCKTAIL -> R.string.new_recipe_drink_category_cocktail
        DrinkCategory.MILKSHAKE -> R.string.new_recipe_drink_category_milkshake
        DrinkCategory.SMOOTHIE -> R.string.new_recipe_drink_category_smoothie
        DrinkCategory.OTHER -> R.string.new_recipe_drink_category_other
    },
)

@Composable
fun drinkMethodLabel(method: DrinkMethod): String = stringResource(
    when (method) {
        DrinkMethod.SHAKE -> R.string.new_recipe_method_shake
        DrinkMethod.STIR -> R.string.new_recipe_method_stir
        DrinkMethod.BLEND -> R.string.new_recipe_method_blend
        DrinkMethod.BUILD -> R.string.new_recipe_method_build
    },
)

@Composable
fun bakeryCategoryLabel(category: BakeryCategory): String = stringResource(
    when (category) {
        BakeryCategory.CAKE -> R.string.new_recipe_bakery_category_cake
        BakeryCategory.BREAD -> R.string.new_recipe_bakery_category_bread
        BakeryCategory.PASTRY -> R.string.new_recipe_bakery_category_pastry
        BakeryCategory.COOKIES -> R.string.new_recipe_bakery_category_cookies
    },
)

@Composable
fun bakeryTimeKindLabel(kind: BakeryTimeKind): String = stringResource(
    when (kind) {
        BakeryTimeKind.RISE -> R.string.new_recipe_rise
        BakeryTimeKind.COOL -> R.string.new_recipe_cool
    },
)

@Composable
fun mealLabel(meal: RecipeMeal): String = stringResource(
    when (meal) {
        RecipeMeal.STARTER -> R.string.new_recipe_meal_starter
        RecipeMeal.MAIN -> R.string.new_recipe_meal_main
        RecipeMeal.SIDE -> R.string.new_recipe_meal_side
        RecipeMeal.DESSERT -> R.string.new_recipe_meal_dessert
        RecipeMeal.DRINK -> R.string.new_recipe_meal_drink
        RecipeMeal.SNACK -> R.string.new_recipe_meal_snack
        RecipeMeal.SOUP -> R.string.new_recipe_meal_soup
    },
)

/** "3 BALLS OF 480 G" line on the Dough Maker card and on the user recipe page. */
@Composable
fun ballsLineText(count: Int, weightText: String): String =
    pluralStringResource(R.plurals.new_recipe_balls_line, count, count, weightText)
