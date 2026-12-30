package com.lux.app.feature.redesign

import android.os.Build
import android.view.View
import android.view.ViewParent
import android.view.Window
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import kotlinx.coroutines.launch
import com.lux.app.core.locale.LuxLocalizedContent

private fun findDialogWindow(view: View): Window? {
    var current: ViewParent? = view.parent
    while (current != null) {
        if (current is DialogWindowProvider) return current.window
        current = (current as? View)?.parent
    }
    return null
}

/**
 * Blurs the screen behind a dialog window on Android 12+ (plain dim below).
 * Also clears the window dim so the screen's own 68% scrim is the only dim.
 */
@Composable
fun DialogBlurBehind(radiusDp: Int = 24) {
    val view = LocalView.current
    val window = remember(view) { findDialogWindow(view) } ?: return
    SideEffect {
        window.setDimAmount(0f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            val attrs = window.attributes
            attrs.blurBehindRadius = (radiusDp * view.resources.displayMetrics.density).toInt()
            window.attributes = attrs
        }
    }
}

/** 44x5 handle, 12 from the top of the sheet. */
@Composable
fun RedesignSheetHandle(modifier: Modifier = Modifier) {
    val colors = RedesignTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 5.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.dividerLine),
        )
    }
}

/**
 * Shared bottom sheet: top corners 36, #242323, handle, dimmed 68% and blurred screen,
 * covers the bottom bar, swipe down or Back closes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RedesignSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = RedesignTheme.colors.background,
    contentColor: Color = RedesignTheme.colors.title,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = containerColor,
        contentColor = contentColor,
        scrimColor = RedesignTheme.colors.scrim,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
        dragHandle = { RedesignSheetHandle() },
    ) {
        LuxLocalizedContent {
        DialogBlurBehind()
        content()
            }
    }
}

/** Round close button with a 1dp border: 40dp by default, 44dp on the recipe name popup. */
@Composable
fun RedesignCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = RedesignTheme.colors.title,
    borderColor: Color = RedesignTheme.colors.outline,
    size: Dp = 40.dp,
    iconSize: Dp = 18.dp,
) {
    val label = stringResource(R.string.dough_close_cd)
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
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Sheet title 32/900 (up to 2 lines), subtitle 13/600 gray, close button on the right. */
@Composable
fun RedesignSheetHeader(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleColor: Color = RedesignTheme.colors.title,
    subtitleColor: Color = RedesignTheme.colors.gray,
    closeTint: Color = RedesignTheme.colors.title,
    closeBorder: Color = RedesignTheme.colors.outline,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = RedesignType.sheetTitle,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = RedesignType.subtitle,
                    color = subtitleColor,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        RedesignCloseButton(onClick = onClose, tint = closeTint, borderColor = closeBorder)
    }
}

/**
 * Red confirm button: hold for about 2 seconds to confirm. The fill grows while holding and
 * resets when released early. TalkBack users can activate it with one tap.
 */
@Composable
fun HoldToConfirmButton(
    text: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = RedesignTheme.colors.red,
    contentColor: Color = RedesignTheme.colors.onRed,
    height: Dp = 56.dp,
    radius: Dp = 18.dp,
    holdMillis: Int = 2000,
) {
    val shape = RoundedCornerShape(radius)
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val currentOnConfirm by rememberUpdatedState(onConfirm)
    val currentEnabled by rememberUpdatedState(enabled)
    var completed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (enabled) containerColor else containerColor.copy(alpha = 0.5f), shape)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        completed = false
                        val job = scope.launch {
                            progress.animateTo(1f, tween(holdMillis, easing = LinearEasing))
                            if (!completed) {
                                completed = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentOnConfirm()
                            }
                        }
                        tryAwaitRelease()
                        if (!completed) {
                            job.cancel()
                            scope.launch { progress.animateTo(0f, tween(180)) }
                        }
                    },
                )
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = text
                if (currentEnabled) {
                    onClick(label = text) {
                        currentOnConfirm()
                        true
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(progress.value)
                .clip(shape)
                .background(Color.White.copy(alpha = 0.24f)),
        )
        Text(
            text = text,
            style = RedesignType.button,
            color = contentColor,
            maxLines = 1,
        )
    }
}

/** Dark cancel button: 56 high, radius 18, #171213, white text. */
@Composable
fun RedesignCancelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    radius: Dp = 18.dp,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(colors.dark, shape)
            .clickable(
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
            color = colors.onDark,
            maxLines = 1,
        )
    }
}

/**
 * Centered confirm card: radius 32, #3D3837, title 900, body 13/500 gray, Cancel (dark) and
 * a hold-to-confirm red action. Dimmed and blurred screen behind.
 */
@Composable
fun RedesignConfirmCard(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmEnabled: Boolean = true,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = RedesignTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        LuxLocalizedContent {
        DialogBlurBehind()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .padding(horizontal = 30.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp))
                    .background(colors.card)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(24.dp),
            ) {
                Text(
                    text = title,
                    style = RedesignType.confirmTitle,
                    color = colors.title,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = body,
                    style = RedesignType.body,
                    color = colors.gray,
                )
                if (extraContent != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    extraContent()
                }
                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RedesignCancelButton(
                        text = stringResource(R.string.redesign_cancel),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    HoldToConfirmButton(
                        text = confirmLabel,
                        onConfirm = onConfirm,
                        enabled = confirmEnabled,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
            }
    }
}

/** Row in an action sheet: title 20/900, subtitle 13/500 gray, arrow on the right. */
@Composable
fun RedesignActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(if (destructive) colors.red else colors.card, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = RedesignType.rowTitle,
                color = if (destructive) colors.onRed else colors.title,
            )
            Text(
                text = subtitle,
                style = RedesignType.body,
                color = if (destructive) colors.onRedMuted else colors.gray,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = if (destructive) colors.onRed else colors.title,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Selectable row for the merge dialog: light with a check when selected, dark otherwise. */
@Composable
fun RedesignSelectRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(if (selected) colors.light else colors.dark, shape)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = RedesignType.settingLabel,
            color = if (selected) colors.onLight else colors.onDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.onLight,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Centered info card with one light button (Privacy). */
@Composable
fun RedesignInfoCard(
    title: String,
    body: String,
    buttonText: String,
    onDismiss: () -> Unit,
) {
    val colors = RedesignTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        LuxLocalizedContent {
        DialogBlurBehind()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .padding(horizontal = 30.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp))
                    .background(colors.card)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(24.dp),
            ) {
                Text(
                    text = title,
                    style = RedesignType.confirmTitle,
                    color = colors.title,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = body,
                    style = RedesignType.body,
                    color = colors.gray,
                )
                Spacer(modifier = Modifier.height(22.dp))
                RedesignLightButton(
                    text = buttonText,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    height = 56.dp,
                    radius = 18.dp,
                )
            }
        }
            }
    }
}
