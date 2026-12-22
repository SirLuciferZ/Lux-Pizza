package com.lux.app.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/**
 * Text with a stroke behind the fill. The text node stays a normal Text, so accessibility reads it.
 */
@Composable
fun OutlinedText(
    text: String,
    style: TextStyle,
    fillColor: Color,
    outlineColor: Color,
    outlineWidth: Dp,
    modifier: Modifier = Modifier,
    maxLines: Int = 2,
    textAlign: TextAlign = TextAlign.Center,
) {
    val textMeasurer = rememberTextMeasurer()
    val layoutDirection = LocalLayoutDirection.current
    val strokeWidthPx = with(LocalDensity.current) { outlineWidth.toPx() }

    Box(
        modifier = modifier.drawBehind {
            val layout = textMeasurer.measureText(
                text = text,
                style = style,
                maxLines = maxLines,
                maxWidth = size.width.toInt().coerceAtLeast(0),
                layoutDirection = layoutDirection,
            )
            if (layout.size.width > 0 && layout.size.height > 0) {
                val topLeft = Offset(
                    x = (size.width - layout.size.width) / 2f,
                    y = (size.height - layout.size.height) / 2f,
                )
                drawText(
                    textLayoutResult = layout,
                    color = outlineColor,
                    topLeft = topLeft,
                    drawStyle = Stroke(
                        width = strokeWidthPx,
                        join = StrokeJoin.Round,
                        cap = StrokeCap.Round,
                    ),
                )
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = style,
            color = fillColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun TextMeasurer.measureText(
    text: String,
    style: TextStyle,
    maxLines: Int,
    maxWidth: Int,
    layoutDirection: androidx.compose.ui.unit.LayoutDirection,
) = measure(
    text = text,
    style = style,
    overflow = TextOverflow.Ellipsis,
    softWrap = true,
    maxLines = maxLines,
    constraints = Constraints(maxWidth = maxWidth),
    layoutDirection = layoutDirection,
)
