package com.lux.app.feature.education

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import com.lux.app.core.designsystem.theme.RedesignTheme

private val UrlRegex = Regex("""https?://[^\s<>"']+""")
private const val TRAILING_PUNCTUATION = ".,;:!?)]}»…"

/** Character ranges of the URLs in [text], without trailing sentence punctuation. */
fun urlRanges(text: String): List<IntRange> = UrlRegex.findAll(text).mapNotNull { match ->
    var end = match.range.last
    while (end > match.range.first && text[end] in TRAILING_PUNCTUATION) end--
    if (end >= match.range.first) match.range.first..end else null
}.toList()

/** Text with its URLs styled as links; tapping one opens the browser. */
@OptIn(ExperimentalTextApi::class)
@Composable
fun LinkedText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    linkColor: Color = RedesignTheme.colors.ringProgress,
    textAlign: TextAlign? = null,
) {
    val ranges = remember(text) { urlRanges(text) }
    if (ranges.isEmpty()) {
        Text(
            text = text,
            style = style,
            color = color,
            modifier = modifier,
            textAlign = textAlign,
        )
        return
    }
    val linkStyle = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
    val annotated = buildAnnotatedString {
        var cursor = 0
        ranges.forEach { range ->
            if (range.first > cursor) append(text.substring(cursor, range.first))
            val url = text.substring(range.first, range.last + 1)
            withLink(LinkAnnotation.Url(url = url, styles = TextLinkStyles(style = linkStyle))) {
                append(url)
            }
            cursor = range.last + 1
        }
        if (cursor < text.length) append(text.substring(cursor))
    }
    Text(
        text = annotated,
        style = style,
        color = color,
        modifier = modifier,
        textAlign = textAlign,
    )
}
