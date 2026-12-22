package com.lux.app.core.designsystem.component

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxShapes
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.model.Difficulty
import kotlinx.coroutines.delay

@get:StringRes
val Difficulty.labelRes: Int
    get() = when (this) {
        Difficulty.EASY -> R.string.difficulty_easy
        Difficulty.NORMAL -> R.string.difficulty_normal
        Difficulty.HARD -> R.string.difficulty_hard
    }

/**
 * Difficulty pill with three stars. Row cards use the default sizes.
 * Grid cards pass larger sizes, so the pill and stars scale with the card.
 */
@Composable
fun DifficultyBadge(
    difficulty: Difficulty,
    animateStars: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = LuxDimens.badgeHorizontal,
    verticalPadding: Dp = LuxDimens.badgeVertical,
    starSize: Dp = LuxDimens.starSize,
    starGap: Dp = LuxDimens.starGap,
    startDelayMillis: Long = 140L,
) {
    val colors = LuxTheme.colors
    Row(
        modifier = modifier
            .clip(LuxShapes.pill)
            .background(colors.badgeSurface)
            .padding(
                horizontal = horizontalPadding,
                vertical = verticalPadding,
            )
            .clearAndSetSemantics { this.contentDescription = contentDescription },
        horizontalArrangement = Arrangement.spacedBy(starGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val filled = index < difficulty.stars
            var visible by remember(difficulty, animateStars) { mutableStateOf(!animateStars) }

            LaunchedEffect(difficulty, animateStars) {
                if (animateStars) {
                    delay(startDelayMillis + index * 70L)
                    visible = true
                }
            }

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(animationSpec = tween(160)) +
                    scaleIn(
                        initialScale = 0.4f,
                        animationSpec = tween(200),
                    ),
            ) {
                Icon(
                    imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = null,
                    tint = if (filled) {
                        colors.badgeContent
                    } else {
                        colors.badgeContent.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.size(starSize),
                )
            }
        }
    }
}
