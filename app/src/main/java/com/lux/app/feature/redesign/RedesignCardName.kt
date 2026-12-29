package com.lux.app.feature.redesign

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.feature.components.highlightMatch

/** Longest one-word name shown whole; longer words keep their first 10 letters and "...". */
internal const val CARD_NAME_WORD_LIMIT = 10

/** Most lines a multi-word card name may use. */
internal const val CARD_NAME_MAX_LINES = 3

/** What a card name looks like after wrapping, scaling and cutting. */
internal data class CardNameLayout(
    val text: String,
    val style: TextStyle,
    val lineCount: Int,
)

/**
 * Card name text rules, shared by every photo card:
 * - Words only break at spaces, never in the middle.
 * - One-word names stay on one line and scale down to fit; a word longer than 10 letters
 *   shows its first 10 letters and "...".
 * - Multi-word names wrap at spaces over at most 3 lines; the rest is cut and ends with "...".
 * - The text scales down when a word would not fit the card width.
 */
internal fun layoutCardName(
    raw: String,
    style: TextStyle,
    availablePx: Int,
    maxLines: Int = CARD_NAME_MAX_LINES,
    measure: (String, TextStyle) -> Int,
): CardNameLayout {
    val name = raw.trim()
    if (name.isEmpty() || availablePx <= 0) return CardNameLayout(name, style, 1)
    val words = name.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val baseSize = style.fontSize
    val baseLine = style.lineHeight

    fun scaled(factor: Float): TextStyle = if (factor >= 0.999f) {
        style
    } else {
        style.copy(fontSize = baseSize * factor, lineHeight = baseLine * factor)
    }

    if (words.size == 1) {
        val word = words[0]
        val shown = if (word.length > CARD_NAME_WORD_LIMIT) {
            word.take(CARD_NAME_WORD_LIMIT) + "..."
        } else {
            word
        }
        val width = measure(shown, style)
        val factor = if (width > availablePx) availablePx.toFloat() / width * 0.98f else 1f
        return CardNameLayout(shown, scaled(factor), 1)
    }

    // Multi-word: scale down only when the widest word cannot fit on a line by itself.
    val widest = words.maxOf { measure(it, style) }
    val factor = if (widest > availablePx) availablePx.toFloat() / widest * 0.98f else 1f
    val lineStyle = scaled(factor)

    val lines = mutableListOf<String>()
    var current = ""
    for (word in words) {
        val candidate = if (current.isEmpty()) word else "$current $word"
        if (current.isNotEmpty() && measure(candidate, lineStyle) > availablePx) {
            lines.add(current)
            current = word
        } else {
            current = candidate
        }
    }
    if (current.isNotEmpty()) lines.add(current)

    if (lines.size <= maxLines) {
        return CardNameLayout(lines.joinToString("\n"), lineStyle, lines.size)
    }

    // Too many lines: keep the first lines and end the last one with "...".
    val kept = lines.take(maxLines).toMutableList()
    var last = kept.last()
    while (kept.size > 1 && measure("$last...", lineStyle) > availablePx) {
        val parts = last.split(" ")
        if (parts.size > 1) {
            last = parts.dropLast(1).joinToString(" ")
        } else {
            kept.removeAt(kept.lastIndex)
            last = kept.last()
        }
    }
    kept[kept.lastIndex] = "$last..."
    val lastWidth = measure(kept.last(), lineStyle)
    val finalStyle = if (lastWidth > availablePx) {
        val shrink = availablePx.toFloat() / lastWidth * 0.98f
        lineStyle.copy(fontSize = lineStyle.fontSize * shrink, lineHeight = lineStyle.lineHeight * shrink)
    } else {
        lineStyle
    }
    return CardNameLayout(kept.joinToString("\n"), finalStyle, kept.size)
}

/** Card name with the shared text rules: no mid-word breaks, scale to fit, at most 3 lines. */
@Composable
fun RedesignCardName(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = CARD_NAME_MAX_LINES,
    highlightQuery: String? = null,
) {
    val measurer: TextMeasurer = rememberTextMeasurer()
    val colors = RedesignTheme.colors
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val availablePx = constraints.maxWidth
        val layout = remember(text, style, availablePx, maxLines) {
            layoutCardName(
                raw = text,
                style = style,
                availablePx = availablePx,
                maxLines = maxLines,
                measure = { value, textStyle ->
                    measurer.measure(
                        text = value,
                        style = textStyle,
                        maxLines = 1,
                        softWrap = false,
                    ).size.width
                },
            )
        }
        val displayText = remember(layout.text, highlightQuery, color, colors.light) {
            if (highlightQuery.isNullOrBlank()) {
                AnnotatedString(layout.text)
            } else {
                highlightMatch(
                    text = layout.text,
                    query = highlightQuery,
                    highlight = colors.light,
                    normal = color,
                )
            }
        }
        Text(
            text = displayText,
            style = layout.style,
            color = color,
            maxLines = layout.lineCount,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
    }
}
