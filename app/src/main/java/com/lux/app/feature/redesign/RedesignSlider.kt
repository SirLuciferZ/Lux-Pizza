package com.lux.app.feature.redesign

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.RedesignTheme
import kotlin.math.roundToInt

/**
 * Redesign slider: track 24 high, radius 12, filled #49111C, unfilled #171213, thumb 32 light.
 * Ticks show on the unfilled side. Drag, tap and TalkBack set the value. In RTL the minimum is
 * at the right end, the maximum at the left, the fill runs from the right end to the thumb and
 * dragging left increases the value.
 */
@Composable
fun RedesignSlider(
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    contentDescription: String,
    stateDescription: String,
    modifier: Modifier = Modifier,
    step: Int = 1,
    showTicks: Boolean = true,
    filledColor: Color = RedesignTheme.colors.red,
    unfilledColor: Color = RedesignTheme.colors.dark,
    thumbColor: Color = RedesignTheme.colors.light,
    trackHeight: Dp = 24.dp,
    thumbSize: Dp = 32.dp,
) {
    val colors = RedesignTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val first = range.first
    val last = range.last
    val span = (last - first).coerceAtLeast(1)
    val steps = (span / step).coerceAtLeast(1)
    val snappedProgress = ((value - first).toFloat() / span).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = snappedProgress,
        animationSpec = if (animationsEnabled) {
            spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
        } else {
            snap()
        },
        label = "redesignSliderProgress",
    )
    var dragging by remember { mutableStateOf(false) }
    val thumbScale by animateFloatAsState(
        targetValue = if (dragging && animationsEnabled) 1.1f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "redesignSliderThumbScale",
    )
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onValueChange)
    val thumbPx = with(density) { thumbSize.toPx() }
    val trackPx = with(density) { trackHeight.toPx() }
    val totalHeight = maxOf(trackHeight, thumbSize)
    val totalHeightPx = with(density) { totalHeight.toPx() }

    fun snap(x: Float, widthPx: Float): Int {
        val usable = (widthPx - thumbPx).coerceAtLeast(1f)
        val along = ((x - thumbPx / 2f) / usable).coerceIn(0f, 1f)
        val fraction = if (rtl) 1f - along else along
        val raw = first + (fraction * steps).roundToInt() * step
        return raw.coerceIn(first, last)
    }

    fun emit(next: Int) {
        if (next != currentValue) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentOnChange(next)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight)
            .semantics {
                this.contentDescription = contentDescription
                this.stateDescription = stateDescription
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = currentValue.toFloat(),
                    range = first.toFloat()..last.toFloat(),
                    steps = (steps - 1).coerceAtLeast(0),
                )
                setProgress { target ->
                    val snapped = (first + ((target - first) / step).roundToInt() * step)
                        .coerceIn(first, last)
                    emit(snapped)
                    true
                }
            }
            .pointerInput(first, last, step) {
                detectTapGestures { offset -> emit(snap(offset.x, size.width.toFloat())) }
            }
            .pointerInput(first, last, step) {
                var dragX = 0f
                var lastTick = currentValue
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragX = offset.x
                        lastTick = snap(offset.x, size.width.toFloat())
                        emit(lastTick)
                    },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragX += dragAmount
                        val next = snap(dragX, size.width.toFloat())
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
        val visualProgress = if (rtl) 1f - animatedProgress else animatedProgress
        val thumbCenterX = startX + visualProgress * (endX - startX)
        Canvas(modifier = Modifier.matchParentSize()) {
            val centerY = size.height / 2f
            val top = centerY - trackPx / 2f
            val corner = CornerRadius(trackPx / 2f, trackPx / 2f)
            drawRoundRect(
                color = unfilledColor,
                topLeft = Offset(startX, top),
                size = Size((endX - startX).coerceAtLeast(0f), trackPx),
                cornerRadius = corner,
            )
            if (rtl) {
                if (endX > thumbCenterX + 0.5f) {
                    drawRoundRect(
                        color = filledColor,
                        topLeft = Offset(thumbCenterX, top),
                        size = Size(endX - thumbCenterX, trackPx),
                        cornerRadius = corner,
                    )
                }
            } else if (thumbCenterX > startX + 0.5f) {
                drawRoundRect(
                    color = filledColor,
                    topLeft = Offset(startX, top),
                    size = Size(thumbCenterX - startX, trackPx),
                    cornerRadius = corner,
                )
            }
            if (showTicks && steps <= 16) {
                val tickHeight = 8.dp.toPx()
                for (index in 0..steps) {
                    val tickFraction = if (rtl) 1f - index.toFloat() / steps else index.toFloat() / steps
                    val tickX = startX + (endX - startX) * tickFraction
                    if (index > animatedProgress * steps + 0.001f) {
                        drawLine(
                            color = colors.gray.copy(alpha = 0.55f),
                            start = Offset(tickX, centerY - tickHeight / 2f),
                            end = Offset(tickX, centerY + tickHeight / 2f),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .layout { measurable, constraints ->
                    val thumb = measurable.measure(
                        Constraints.fixed(thumbPx.roundToInt(), thumbPx.roundToInt()),
                    )
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        thumb.place(
                            (thumbCenterX - thumbPx / 2f).roundToInt(),
                            ((totalHeightPx - thumbPx) / 2f).roundToInt(),
                        )
                    }
                }
                .size(thumbSize)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .shadow(
                    elevation = 4.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.35f),
                )
                .background(thumbColor, CircleShape),
        )
    }
}
