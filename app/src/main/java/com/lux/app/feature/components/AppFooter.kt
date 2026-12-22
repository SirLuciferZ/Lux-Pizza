package com.lux.app.feature.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme

/**
 * Shared footer strip: a soft scrim in the page background color with the project line.
 * The scaffold shows it only where the route asks for it. It is plain text, so TalkBack
 * reads it once and never gets stuck on it.
 */
@Composable
fun AppFooter(modifier: Modifier = Modifier) {
    val colors = LuxTheme.colors
    val footerText = stringResource(R.string.app_footer)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = LuxDimens.footerHeight)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, colors.background),
                ),
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Text(
            text = footerText,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
            color = colors.placeholderBody,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = LuxDimens.placeholderHorizontal,
                    end = LuxDimens.placeholderHorizontal,
                    bottom = LuxDimens.footerTextBottom,
                ),
        )
    }
}
