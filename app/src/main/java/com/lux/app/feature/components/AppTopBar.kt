package com.lux.app.feature.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme

/**
 * Shared top bar: "LUX" on the left, bell and avatar on the right.
 * With [showBack], a back chevron sits immediately left of "LUX".
 */
@Composable
fun AppTopBar(
    modifier: Modifier = Modifier,
    showBack: Boolean = false,
    onBack: () -> Unit = {},
    animationsEnabled: Boolean = rememberAnimationsEnabled(),
) {
    val colors = LuxTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = if (showBack) LuxDimens.topBarBackStart else LuxDimens.topBarStart,
                end = LuxDimens.topBarEnd,
                top = LuxDimens.topBarTop,
                bottom = LuxDimens.topBarBottom,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBack) {
            BackButton(
                onBack = onBack,
                animationsEnabled = animationsEnabled,
            )
        }
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayMedium,
            color = colors.topBarContent,
            maxLines = 1,
            modifier = Modifier.heightIn(min = LuxDimens.topBarIcon),
        )
        Spacer(modifier = Modifier.weight(1f))
        Icon(
            painter = painterResource(R.drawable.ic_notification),
            contentDescription = stringResource(R.string.cd_notifications),
            tint = colors.topBarContent,
            modifier = Modifier.size(LuxDimens.topBarIcon),
        )
        Spacer(modifier = Modifier.size(LuxDimens.bellGap))
        Image(
            painter = painterResource(R.drawable.avatar_default),
            contentDescription = stringResource(R.string.cd_profile_avatar),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(LuxDimens.avatarSize)
                .clip(CircleShape),
        )
    }
}

@Composable
private fun BackButton(
    onBack: () -> Unit,
    animationsEnabled: Boolean,
) {
    val colors = LuxTheme.colors
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val active = pressed && animationsEnabled
    val scale by animateFloatAsState(
        targetValue = if (active) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "backScale",
    )
    val nudge by animateDpAsState(
        targetValue = if (active) -LuxDimens.topBarBackNudge else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "backNudge",
    )

    Box(
        modifier = Modifier
            .size(LuxDimens.topBarBackSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = with(density) { nudge.toPx() }
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onBack,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // A bold chevron drawn here, so its weight matches the design. It stays one accessible button.
        val backLabel = stringResource(R.string.cd_back)
        val tint = colors.topBarContent
        Canvas(
            modifier = Modifier
                .size(LuxDimens.topBarBackIcon)
                .semantics { contentDescription = backLabel },
        ) {
            val stroke = LuxDimens.topBarBackStroke.toPx()
            val inset = size.height * 0.06f + stroke / 2f
            val chevron = Path().apply {
                moveTo(size.width * 0.66f, inset)
                lineTo(size.width * 0.30f, size.height * 0.5f)
                lineTo(size.width * 0.66f, size.height - inset)
            }
            drawPath(
                path = chevron,
                color = tint,
                style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}
