package com.lux.app.feature.redesign

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.core.locale.mirrorInRtl

/** 22/800 section title with an optional 13/600 gray hint on the right. */
@Composable
fun RedesignSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
) {
    val colors = RedesignTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 22.dp, bottom = 12.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = text,
            style = RedesignType.sectionTitle,
            color = colors.title,
            modifier = Modifier.weight(1f),
        )
        if (hint != null) {
            Text(
                text = hint,
                style = RedesignType.subtitle,
                color = colors.gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 12.dp, bottom = 2.dp),
            )
        }
    }
}

/** Radius 24 card, #3D3837, padding 4 vertical and 16 horizontal. */
@Composable
fun RedesignCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = RedesignTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .padding(vertical = 4.dp, horizontal = 16.dp),
        content = content,
    )
}

@Composable
fun RedesignDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(RedesignTheme.colors.dividerLine),
    )
}

/** Row at least 60 high: label 15/800, sublabel 12/500 gray, trailing control on the right. */
@Composable
fun RedesignSettingRow(
    label: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    labelColor: Color = RedesignTheme.colors.title,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = RedesignTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(text = label, style = RedesignType.settingLabel, color = labelColor)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = RedesignType.settingSub,
                    color = colors.gray,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (trailing != null) trailing()
    }
}

/** Tappable row with a thin arrow on the right. */
@Composable
fun RedesignArrowRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    labelColor: Color = RedesignTheme.colors.title,
    showArrow: Boolean = true,
) {
    val colors = RedesignTheme.colors
    RedesignSettingRow(
        label = label,
        subtitle = subtitle,
        labelColor = labelColor,
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = onClick,
        ),
        trailing = if (showArrow) {
            {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colors.gray,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            null
        },
    )
}

/** #171213 track, radius 18, padding 4, gap 4; items 36 high, radius 14, 13/800. */
@Composable
fun <T> RedesignSegmented(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = true,
) {
    val colors = RedesignTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val trackShape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .clip(trackShape)
            .background(colors.dark)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val background by animateColorAsState(
                targetValue = if (isSelected) colors.light else Color.Transparent,
                animationSpec = if (animationsEnabled) tween(180) else snap(),
                label = "redesignSegmentBackground",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) colors.onLight else Color.White,
                animationSpec = if (animationsEnabled) tween(180) else snap(),
                label = "redesignSegmentText",
            )
            val optionShape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .then(
                        if (fillWidth) {
                            Modifier.weight(1f)
                        } else {
                            Modifier.widthIn(min = 52.dp)
                        },
                    )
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
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = RedesignType.segment,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Two 36dp round #171213 buttons with a 52 wide 16/900 value between them. */
@Composable
fun RedesignStepper(
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    decreaseDescription: String? = null,
    increaseDescription: String? = null,
) {
    val colors = RedesignTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        StepperCircleButton(
            icon = Icons.Rounded.Remove,
            enabled = canDecrease,
            description = decreaseDescription,
            onClick = onDecrease,
        )
        Text(
            text = valueText,
            style = RedesignType.stepperValue,
            color = colors.title,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(52.dp),
        )
        StepperCircleButton(
            icon = Icons.Rounded.Add,
            enabled = canIncrease,
            description = increaseDescription,
            onClick = onIncrease,
        )
    }
}

@Composable
private fun StepperCircleButton(
    icon: ImageVector,
    enabled: Boolean,
    description: String?,
    onClick: () -> Unit,
) {
    val colors = RedesignTheme.colors
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(colors.dark)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .then(
                if (description != null) {
                    Modifier.semantics { contentDescription = description }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) colors.onDark else colors.onDark.copy(alpha = 0.35f),
            modifier = Modifier.size(18.dp),
        )
    }
}

/** 52x30 switch: on #49111C, off #6B6868, thumb 24 #D2CEC7. */
@Composable
fun RedesignSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = RedesignTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val trackShape = RoundedCornerShape(15.dp)
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.red else colors.switchOff,
        animationSpec = if (animationsEnabled) tween(160) else snap(),
        label = "redesignSwitchTrack",
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 25.dp else 3.dp,
        animationSpec = if (animationsEnabled) tween(160) else snap(),
        label = "redesignSwitchKnob",
    )
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(trackShape)
            .background(trackColor, trackShape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = onCheckedChange,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .padding(start = knobOffset)
                .size(24.dp)
                .background(colors.light, CircleShape),
        )
    }
}

/** Red pill: padding 8x14, radius 16, #49111C, 12/800. */
@Composable
fun RedesignPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = RedesignTheme.colors.red,
    contentColor: Color = RedesignTheme.colors.onRed,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor, shape)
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
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = RedesignType.pill,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Light button: 58 high, radius 22, #D2CEC7, dark text. */
@Composable
fun RedesignLightButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 58.dp,
    radius: Dp = 22.dp,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (enabled) colors.light else colors.light.copy(alpha = 0.45f), shape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = RedesignType.button,
            color = colors.onLight,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** Red button: 58 high, radius 22, #49111C, light text. */
@Composable
fun RedesignRedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 58.dp,
    radius: Dp = 22.dp,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (enabled) colors.red else colors.red.copy(alpha = 0.5f), shape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = RedesignType.button,
            color = colors.onRed,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/** Header pill button: 40 high, radius 20, 1dp white border (Clear all). */
@Composable
fun RedesignHeaderPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .border(1.dp, if (enabled) colors.outline else colors.outline.copy(alpha = 0.15f), shape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = RedesignType.segment,
            color = if (enabled) colors.onRed else colors.onRed.copy(alpha = 0.4f),
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** 40dp round header button with a 1dp white 35% border. */
@Composable
fun RedesignCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    tint: Color = RedesignTheme.colors.onRed,
    borderColor: Color = RedesignTheme.colors.outline,
    mirrorIcon: Boolean = false,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .then(if (mirrorIcon) Modifier.mirrorInRtl() else Modifier),
        )
    }
}

/** 40dp dark circle with a light icon (Menu tiles). */
@Composable
fun RedesignIconCircle(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    background: Color = RedesignTheme.colors.dark,
    tint: Color = RedesignTheme.colors.onDark,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Small spacer used between card rows. */
@Composable
fun RedesignGap(height: Dp) {
    Spacer(modifier = Modifier.height(height))
}

/** Footer: "A LUX PROJECT . MADE BY LUCIFER", centered, 11/600 gray, letter spacing 1. */
@Composable
fun RedesignFooter(modifier: Modifier = Modifier) {
    val colors = RedesignTheme.colors
    Text(
        text = androidx.compose.ui.res.stringResource(com.lux.app.R.string.app_footer),
        style = RedesignType.note.copy(
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        ),
        color = colors.gray,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
    )
}

/** 40dp round back button with a chevron (red header). */
@Composable
fun RedesignBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RedesignCircleButton(
        icon = Icons.Rounded.ChevronLeft,
        contentDescription = androidx.compose.ui.res.stringResource(com.lux.app.R.string.cd_back),
        onClick = onClick,
        modifier = modifier,
        iconSize = 22.dp,
        mirrorIcon = true,
    )
}
