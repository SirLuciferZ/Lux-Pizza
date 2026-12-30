package com.lux.app.feature.doughmaker

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.dough.DoughRecipeCatalog
import com.lux.app.domain.dough.DoughStyle
import kotlin.math.roundToInt
import com.lux.app.core.locale.mirrorInRtl

/** Shrinks a single line of text just enough to fit its box, even at large font scales. */
@Composable
fun FitSingleLineText(
    text: String,
    style: TextStyle,
    color: Color,
    maxFontSize: TextUnit,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
    minFontSize: TextUnit = 8.sp,
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val em = text.length.coerceAtLeast(1) * 0.62f + 0.4f
        val fitSp = with(density) { (maxWidth / em).toSp() }
        val size = minOf(maxFontSize.value, fitSp.value).coerceAtLeast(minFontSize.value).sp
        Text(
            text = text,
            style = style.copy(fontSize = size, lineHeight = size * 1.08f),
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A value that slides up and fades when it changes. It fits its width as well. */
@Composable
fun RollingFitText(
    text: String,
    style: TextStyle,
    color: Color,
    maxFontSize: TextUnit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current

        @Composable
        fun ValueText(value: String) {
            val em = value.length.coerceAtLeast(1) * 0.62f + 0.4f
            val fitSp = with(density) { (maxWidth / em).toSp() }
            val size = minOf(maxFontSize.value, fitSp.value).coerceAtLeast(8f).sp
            Text(
                text = value,
                style = style.copy(fontSize = size, lineHeight = size * 1.08f),
                color = color,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                textAlign = textAlign,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!enabled) {
            ValueText(text)
        } else {
            AnimatedContent(
                targetState = text,
                transitionSpec = {
                    (slideInVertically(animationSpec = tween(220)) { height -> height / 2 } +
                        fadeIn(animationSpec = tween(180))) togetherWith
                        (slideOutVertically(animationSpec = tween(160)) { height -> -height / 2 } +
                            fadeOut(animationSpec = tween(120))) using SizeTransform(clip = false)
                },
                contentAlignment = Alignment.Center,
                label = "rollingFitText",
            ) { value ->
                ValueText(value)
            }
        }
    }
}

/** Plain vertical slide + fade swap for short labels. */
@Composable
fun RollingText(
    text: String,
    style: TextStyle,
    color: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
) {
    if (!enabled) {
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = 1,
            textAlign = textAlign,
            modifier = modifier,
        )
        return
    }
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(animationSpec = tween(220)) { height -> -height / 2 } +
                fadeIn(animationSpec = tween(180))) togetherWith
                (slideOutVertically(animationSpec = tween(160)) { height -> height / 2 } +
                    fadeOut(animationSpec = tween(120))) using SizeTransform(clip = false)
        },
        contentAlignment = Alignment.Center,
        label = "rollingText",
        modifier = modifier,
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            maxLines = 1,
            textAlign = textAlign,
        )
    }
}

@Composable
fun DoughDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(LuxDimens.doughDivider)
            .background(LuxTheme.colors.divider),
    )
}

/** Square-touch header button with press scale and ripple. */
@Composable
fun DoughIconButton(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = LuxDimens.doughHeaderIcon,
    tint: Color = LuxTheme.colors.topBarContent,
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && animationsEnabled) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "doughIconScale",
    )
    Box(
        modifier = modifier
            .size(LuxDimens.doughIconButton)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

private const val MAX_TICK_INTERVALS = 16

private fun snapSliderValue(
    x: Float,
    widthPx: Float,
    thumbPx: Float,
    first: Int,
    intervals: Int,
): Int {
    val usable = (widthPx - thumbPx).coerceAtLeast(1f)
    val fraction = ((x - thumbPx / 2f) / usable).coerceIn(0f, 1f)
    return first + (fraction * intervals).roundToInt()
}

/**
 * Discrete slider. The thumb snaps to ticks, drags change value live with a light haptic tick,
 * and the keyboard/D-pad can move it one tick at a time. TalkBack sees a slider with a range.
 */
@Composable
fun DoughSlider(
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    label: String,
    contentDescription: String,
    stateDescription: String,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val first = range.first
    val last = range.last
    val intervals = (last - first).coerceAtLeast(1)
    val snappedProgress = (value - first).toFloat() / intervals
    val animatedProgress by animateFloatAsState(
        targetValue = snappedProgress,
        animationSpec = if (animationsEnabled) {
            spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
        } else {
            snap()
        },
        label = "doughSliderProgress",
    )
    var dragging by remember { mutableStateOf(false) }
    val thumbScale by animateFloatAsState(
        targetValue = if (dragging && animationsEnabled) LuxDimens.doughSliderThumbDragScale else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "doughSliderThumbScale",
    )
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onValueChange)
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    val thumbPx = with(density) { LuxDimens.doughSliderThumb.toPx() }
    val trackHeightPx = with(density) { LuxDimens.doughSliderTrackHeight.toPx() }
    val tickHeightPx = with(density) { LuxDimens.doughSliderTickHeight.toPx() }
    val tickStrokePx = with(density) { 1.2.dp.toPx() }
    val focusStrokePx = with(density) { 1.5.dp.toPx() }
    val totalHeightPx = with(density) { LuxDimens.doughSliderHeight.toPx() }

    fun emit(next: Int) {
        if (next != currentValue) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentOnChange(next)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .mirrorInRtl()
            .fillMaxWidth()
            .height(LuxDimens.doughSliderHeight)
            .focusable(interactionSource = interactionSource)
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val delta = when (event.key) {
                    Key.DirectionLeft, Key.DirectionDown -> -1
                    Key.DirectionRight, Key.DirectionUp -> 1
                    else -> 0
                }
                if (delta == 0) return@onKeyEvent false
                emit((currentValue + delta).coerceIn(first, last))
                true
            }
            .semantics {
                this.contentDescription = contentDescription
                this.stateDescription = stateDescription
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = currentValue.toFloat(),
                    range = first.toFloat()..last.toFloat(),
                    steps = (intervals - 1).coerceAtLeast(0),
                )
                setProgress { target ->
                    emit(target.roundToInt().coerceIn(first, last))
                    true
                }
            }
            .pointerInput(first, last) {
                detectTapGestures { offset ->
                    emit(
                        snapSliderValue(
                            offset.x,
                            size.width.toFloat(),
                            thumbPx,
                            first,
                            intervals,
                        ).coerceIn(first, last),
                    )
                }
            }
            .pointerInput(first, last) {
                var dragX = 0f
                var lastTick = currentValue
                fun valueAt(x: Float): Int = snapSliderValue(
                    x,
                    size.width.toFloat(),
                    thumbPx,
                    first,
                    intervals,
                ).coerceIn(first, last)

                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragX = offset.x
                        lastTick = valueAt(offset.x)
                        emit(lastTick)
                    },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragX += dragAmount
                        val next = valueAt(dragX)
                        if (next != lastTick) {
                            lastTick = next
                            emit(next)
                        }
                    },
                )
            },
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val startX = thumbPx / 2f
        val endX = (widthPx - thumbPx / 2f).coerceAtLeast(startX + 1f)
        val thumbCenterX = startX + animatedProgress * (endX - startX)

        Canvas(modifier = Modifier.matchParentSize()) {
            val centerY = size.height / 2f
            val top = centerY - trackHeightPx / 2f
            val corner = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)

            drawRoundRect(
                color = colors.sliderUnfilled,
                topLeft = Offset(startX, top),
                size = Size((endX - startX).coerceAtLeast(0f), trackHeightPx),
                cornerRadius = corner,
            )
            if (thumbCenterX > startX + 0.5f) {
                drawRoundRect(
                    color = colors.sliderFilled,
                    topLeft = Offset(startX, top),
                    size = Size(thumbCenterX - startX, trackHeightPx),
                    cornerRadius = corner,
                )
            }

            // One tick line per position, including both ends. Sliders with many steps
            // (such as 50 g steps) stay clean and draw no tick lines.
            if (intervals <= MAX_TICK_INTERVALS) {
                for (index in 0..intervals) {
                    val tickX = startX + (endX - startX) * index / intervals
                    val onFilled = index <= animatedProgress * intervals + 0.001f
                    drawLine(
                        color = if (onFilled) colors.sliderTickOnFilled else colors.sliderTickOnUnfilled,
                        start = Offset(tickX, centerY - tickHeightPx / 2f),
                        end = Offset(tickX, centerY + tickHeightPx / 2f),
                        strokeWidth = tickStrokePx,
                        cap = StrokeCap.Round,
                    )
                }
            }

            if (focused) {
                drawRoundRect(
                    color = colors.mutedText,
                    topLeft = Offset(startX - 3.dp.toPx(), top - 3.dp.toPx()),
                    size = Size(
                        (endX - startX) + 6.dp.toPx(),
                        trackHeightPx + 6.dp.toPx(),
                    ),
                    cornerRadius = CornerRadius(trackHeightPx / 2f + 3.dp.toPx()),
                    style = Stroke(width = focusStrokePx),
                )
            }
        }

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (thumbCenterX - thumbPx / 2f).roundToInt(),
                        y = ((totalHeightPx - thumbPx) / 2f).roundToInt(),
                    )
                }
                .size(LuxDimens.doughSliderThumb)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .background(colors.accent, CircleShape)
                .border(
                    width = LuxDimens.doughSliderThumbRing,
                    color = colors.sliderThumbBorder,
                    shape = CircleShape,
                ),
        )
    }
}

/** THIN / REGULAR / THICK: three equal pills, exactly one selected. */
@Composable
fun DoughStylePills(
    selected: DoughStyle,
    onSelect: (DoughStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val groupDescription = stringResource(R.string.dough_style_group_cd)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // 100 dp wide pills spaced evenly. On very narrow screens they shrink to fit.
        val styles = DoughRecipeCatalog.current.styles
        val gapsWidth = LuxDimens.doughPillGap * (styles.size - 1).coerceAtLeast(0)
        val pillWidth = minOf(
            LuxDimens.doughPillWidth,
            ((maxWidth - gapsWidth) / styles.size.coerceAtLeast(1)).coerceAtLeast(1.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .semantics { contentDescription = groupDescription },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            styles.forEach { def ->
                val label = stringResource(def.labelRes)
                val isSelected = def.style == selected
                DoughStylePill(
                    label = label,
                    selected = isSelected,
                    onClick = { onSelect(def.style) },
                    modifier = Modifier.width(pillWidth),
                )
            }
        }
    }
}

@Composable
private fun DoughStylePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val background by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.pillSurface,
        animationSpec = tween(260),
        label = "pillColor",
    )
    val ringColor by animateColorAsState(
        targetValue = if (selected) colors.accentSelectedRing else Color.Transparent,
        animationSpec = tween(260),
        label = "pillRing",
    )
    val scale = remember { Animatable(1f) }
    var firstPass by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) { firstPass = false }
    LaunchedEffect(selected, animationsEnabled) {
        if (selected && animationsEnabled && !firstPass) {
            scale.snapTo(0.92f)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    val stateText = stringResource(
        if (selected) R.string.dough_style_selected else R.string.dough_style_not_selected,
        label,
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .heightIn(min = LuxDimens.doughPillHeight)
            .clip(CircleShape)
            .background(background, CircleShape)
            .then(
                if (ringColor.alpha > 0f) {
                    Modifier.border(1.dp, ringColor, CircleShape)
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
            .padding(horizontal = 8.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        FitSingleLineText(
            text = label,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.pillContent,
            maxFontSize = 20.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
    }
}

/** Themed snackbar with a bookmark icon and an optional action, used by Dough Maker and History. */
@Composable
fun DoughSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        val actionLabel = data.visuals.actionLabel
        Snackbar(
            modifier = Modifier.padding(horizontal = 16.dp),
            shape = RoundedCornerShape(12.dp),
            containerColor = colors.cardSurface,
            contentColor = colors.cardContent,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_dough_bookmark_filled),
                    contentDescription = null,
                    tint = colors.cardContent,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.cardContent,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp, end = 6.dp),
                )
                if (actionLabel != null) {
                    TextButton(onClick = { data.performAction() }) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.cardContent,
                        )
                    }
                }
            }
        }
    }
}
