package com.lux.app.feature.doughmaker

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.dough.DoughTimer
import com.lux.app.domain.dough.StepTiming
import com.lux.app.domain.dough.TimerPhase
import com.lux.app.feature.redesign.DialogBlurBehind
import com.lux.app.feature.redesign.RedesignCancelButton
import com.lux.app.feature.redesign.RedesignCloseButton
import com.lux.app.feature.redesign.RedesignLightButton
import com.lux.app.feature.redesign.RedesignRedButton
import com.lux.app.feature.redesign.RedesignSheet
import com.lux.app.core.locale.LuxLocalizedContent

/**
 * Step popup: step number pill, step text, timer ring and the main action.
 *
 * Ready: full ring, time, "Ready", light Start timer. Running: red ring that shrinks with the
 * time left, "of M:SS left", red Stop timer and a small Pause. Paused: Resume. Ringing: the
 * whole sheet turns red, the ring is full and pulses, "Time's up" and Stop alarm.
 *
 * Every step opens the sheet. Steps without a timer show the step text and Next step (or Done
 * on the last step). Timed steps keep the timer buttons and add a small Next step / Done link.
 */
@Composable
fun StepTimerSheet(
    stepNumber: Int,
    stepCount: Int,
    stepText: String,
    timer: DoughTimer?,
    nowMillis: Long,
    animationsEnabled: Boolean,
    permissions: DoughSystemPermissions,
    hasOfferedPermissions: Boolean,
    onPermissionsOffered: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onReset: () -> Unit,
    onStopRinging: () -> Unit,
    onAdjustDuration: (Long) -> Unit,
    onDismiss: () -> Unit,
    defaultDurationMillis: Long? = null,
    range: StepTiming.Range? = null,
    hasNext: Boolean = false,
    onNext: (() -> Unit)? = null,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    val hasTimer = defaultDurationMillis != null && defaultDurationMillis > 0L
    val phase = timer?.phase ?: TimerPhase.IDLE
    val ringing = hasTimer && phase == TimerPhase.RINGING
    val selectedDuration = timer?.durationMs ?: (defaultDurationMillis ?: 0L)
    val remaining = timer?.remainingAt(nowMillis) ?: (defaultDurationMillis ?: 0L)
    val remainingFraction = if (hasTimer && selectedDuration > 0L) {
        (remaining.toFloat() / selectedDuration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val ringFraction by animateFloatAsState(
        targetValue = remainingFraction,
        animationSpec = tween(durationMillis = 300),
        label = "timerRingFraction",
    )
    val timeText = DoughFormat.formatRemaining(context, remaining)
    val totalText = DoughFormat.formatRemaining(context, selectedDuration)

    var showPermissionIntro by remember { mutableStateOf(false) }
    var pendingStart by remember { mutableStateOf(false) }

    fun openExactAlarmSettings() {
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            openAppDetails(context)
        }
    }

    val exactLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        onRefreshPermissions()
        if (pendingStart) {
            pendingStart = false
            onStart()
        }
    }

    fun launchExactForResult() {
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        try {
            exactLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            pendingStart = false
            onStart()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        onRefreshPermissions()
        if (pendingStart) {
            val needsExact = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !permissions.canScheduleExactAlarms
            if (needsExact) {
                launchExactForResult()
            } else {
                pendingStart = false
                onStart()
            }
        }
    }

    fun startWithPermissionCheck() {
        val notificationsOk = permissions.notificationsGranted
        val exactOk = permissions.canScheduleExactAlarms
        if (notificationsOk && exactOk) {
            onStart()
        } else if (hasOfferedPermissions) {
            onStart()
        } else {
            showPermissionIntro = true
        }
    }

    fun continueFromIntro() {
        onPermissionsOffered()
        pendingStart = true
        val needsNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !permissions.notificationsGranted
        val needsExact = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !permissions.canScheduleExactAlarms
        when {
            needsNotification -> notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            needsExact -> launchExactForResult()
            else -> {
                pendingStart = false
                onStart()
            }
        }
    }

    val sheetColor = if (ringing) colors.red else colors.background
    val contentColor = if (ringing) colors.onRed else colors.title
    val mutedColor = if (ringing) colors.onRedMuted else colors.gray

    RedesignSheet(
        onDismiss = onDismiss,
        containerColor = sheetColor,
        contentColor = contentColor,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val tall = maxHeight >= 720.dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (tall) {
                        Modifier.height(maxHeight * 0.78f)
                    } else {
                        Modifier.heightIn(max = maxHeight)
                    },
                )
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 58.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (ringing) colors.dark.copy(alpha = 0.45f) else colors.red)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.dough_step_of_new, stepNumber, stepCount),
                        style = RedesignType.pill,
                        color = colors.onRed,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                RedesignCloseButton(
                    onClick = onDismiss,
                    tint = contentColor,
                    borderColor = if (ringing) Color.White.copy(alpha = 0.35f) else colors.outline,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f, fill = tall)
                    .fillMaxWidth(),
            ) {
            val density = LocalDensity.current
            var stepTextHeight by remember { mutableStateOf(0.dp) }
            val showRange = hasTimer && range != null && phase == TimerPhase.IDLE
            val fixedHeight = stepTextHeight +
                (if (hasTimer) 20.dp else 0.dp) +
                (if (showRange) 62.dp else 0.dp)
            val ringSize = (maxHeight - fixedHeight).coerceIn(150.dp, 260.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            Text(
                text = stepText,
                style = RedesignType.stepTitle,
                color = contentColor,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .onSizeChanged { stepTextHeight = with(density) { it.height.toDp() } },
            )

            if (hasTimer) {
            Spacer(modifier = Modifier.height(20.dp))

            val infinite = rememberInfiniteTransition(label = "ringPulse")
            val pulse by infinite.animateFloat(
                initialValue = 0.975f,
                targetValue = 1.025f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "ringPulseValue",
            )
            val ringScale = if (ringing && animationsEnabled) pulse else 1f

            Box(
                modifier = Modifier.size(ringSize),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .size(ringSize)
                        .graphicsLayer {
                            scaleX = ringScale
                            scaleY = ringScale
                        },
                ) {
                    val stroke = 18.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(inset, inset)
                    if (ringing) {
                        // Thin outer ring that pulses with the main ring.
                        val outerInset = stroke / 2f + 10.dp.toPx()
                        drawArc(
                            color = colors.ringingRing.copy(alpha = 0.35f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(outerInset, outerInset),
                            size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                        drawArc(
                            color = colors.ringingRing,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    } else {
                        drawArc(
                            color = colors.ringTrack,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                        if (phase == TimerPhase.RUNNING || phase == TimerPhase.PAUSED) {
                            val sweep = 360f * ringFraction
                            if (sweep > 0.5f) {
                                drawArc(
                                    color = colors.ringProgress,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                                )
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (ringing) {
                        Text(
                            text = stringResource(R.string.dough_timer_times_up_title),
                            style = RedesignType.timerTitle,
                            color = colors.onRed,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.dough_timer_step_done, stepNumber),
                            style = RedesignType.subtitle,
                            color = colors.onRedMuted,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        RollingFitText(
                            text = timeText,
                            style = RedesignType.timerTime,
                            color = contentColor,
                            maxFontSize = 58.sp,
                            enabled = animationsEnabled,
                            modifier = Modifier.width(ringSize * 0.77f),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when (phase) {
                                TimerPhase.RUNNING -> stringResource(
                                    R.string.dough_timer_of_left,
                                    totalText,
                                )
                                TimerPhase.PAUSED -> stringResource(R.string.dough_timer_paused_title)
                                else -> stringResource(R.string.dough_timer_ready)
                            },
                            style = RedesignType.subtitle,
                            color = mutedColor,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            if (showRange && range != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SheetStepButton(
                        icon = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.dough_timer_decrease_cd),
                        enabled = selectedDuration > range.minMillis,
                        onClick = {
                            onAdjustDuration(
                                (selectedDuration - range.stepMillis).coerceAtLeast(range.minMillis),
                            )
                        },
                    )
                    Text(
                        text = DoughFormat.formatRange(context, range),
                        style = RedesignType.settingLabel,
                        color = contentColor,
                        textAlign = TextAlign.Center,
                    )
                    SheetStepButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.dough_timer_increase_cd),
                        enabled = selectedDuration < range.maxMillis,
                        onClick = {
                            onAdjustDuration(
                                (selectedDuration + range.stepMillis).coerceAtMost(range.maxMillis),
                            )
                        },
                    )
                }
            }
            }
            }
            }

            if (!hasTimer) {
                Spacer(modifier = Modifier.height(20.dp))
                StepAdvanceButton(
                    hasNext = hasNext,
                    onNext = onNext,
                    onDone = onDismiss,
                    light = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                return@Column
            }

            if (!tall) {
                Spacer(modifier = Modifier.height(26.dp))
            }

            when (phase) {
                TimerPhase.RINGING -> {
                    RedesignLightButton(
                        text = stringResource(R.string.dough_timer_stop_alarm),
                        onClick = onStopRinging,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                TimerPhase.RUNNING -> {
                    RedesignRedButton(
                        text = stringResource(R.string.dough_timer_stop_timer),
                        onClick = onReset,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                TimerPhase.PAUSED -> {
                    RedesignLightButton(
                        text = stringResource(R.string.dough_timer_resume),
                        onClick = onResume,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                TimerPhase.IDLE -> {
                    RedesignLightButton(
                        text = stringResource(R.string.dough_timer_start_timer),
                        onClick = { startWithPermissionCheck() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(
                    if (ringing) {
                        R.string.dough_timer_ring_note
                    } else {
                        R.string.dough_timer_background_note_new
                    },
                ),
                style = RedesignType.note,
                color = mutedColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (phase == TimerPhase.RUNNING) {
                    StepLink(
                        text = stringResource(R.string.dough_timer_pause_new),
                        color = contentColor,
                        onClick = onPause,
                    )
                    Spacer(modifier = Modifier.width(18.dp))
                } else if (phase == TimerPhase.PAUSED) {
                    StepLink(
                        text = stringResource(R.string.dough_timer_stop_timer),
                        color = colors.ringProgress,
                        onClick = onReset,
                    )
                    Spacer(modifier = Modifier.width(18.dp))
                }
                StepLink(
                    text = stringResource(
                        if (hasNext) R.string.dough_timer_next_step else R.string.dough_timer_done,
                    ),
                    color = contentColor,
                    onClick = { if (hasNext && onNext != null) onNext() else onDismiss() },
                )
            }

            if (!permissions.canScheduleExactAlarms) {
                Spacer(modifier = Modifier.height(8.dp))
                PermissionNote(
                    text = stringResource(R.string.dough_timer_exact_off_note),
                    onAllow = { openExactAlarmSettings() },
                    light = ringing,
                )
            }
            if (!permissions.notificationsGranted) {
                Spacer(modifier = Modifier.height(4.dp))
                PermissionNote(
                    text = stringResource(R.string.dough_timer_notifications_off_note),
                    onAllow = { openNotificationSettings(context) },
                    light = ringing,
                )
            }
        }
        }
    }

    if (showPermissionIntro) {
        PermissionIntroDialog(
            onContinue = {
                showPermissionIntro = false
                continueFromIntro()
            },
            onNotNow = {
                showPermissionIntro = false
                onPermissionsOffered()
                onStart()
            },
            onDismiss = { showPermissionIntro = false },
        )
    }
}

@Composable
private fun StepAdvanceButton(
    hasNext: Boolean,
    onNext: (() -> Unit)?,
    onDone: () -> Unit,
    light: Boolean,
    modifier: Modifier = Modifier,
) {
    RedesignLightButton(
        text = stringResource(
            if (hasNext) R.string.dough_timer_next_step else R.string.dough_timer_done,
        ),
        onClick = { if (hasNext && onNext != null) onNext() else onDone() },
        modifier = modifier,
    )
}

@Composable
private fun StepLink(
    text: String,
    color: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = RedesignType.subtitle,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun PermissionNote(
    text: String,
    onAllow: () -> Unit,
    light: Boolean,
) {
    val colors = RedesignTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = text,
            style = RedesignType.note,
            color = if (light) colors.onRedMuted else colors.ringProgress,
            modifier = Modifier.weight(1f),
        )
        StepLink(
            text = stringResource(R.string.dough_timer_allow_new),
            color = if (light) colors.onRed else colors.title,
            onClick = onAllow,
        )
    }
}

@Composable
private fun PermissionIntroDialog(
    onContinue: () -> Unit,
    onNotNow: () -> Unit,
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
                    text = stringResource(R.string.dough_timer_permission_title_new),
                    style = RedesignType.confirmTitle,
                    color = colors.title,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.dough_timer_permission_body),
                    style = RedesignType.body,
                    color = colors.gray,
                )
                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RedesignCancelButton(
                        text = stringResource(R.string.dough_timer_permission_not_now_new),
                        onClick = onNotNow,
                        modifier = Modifier.weight(1f),
                    )
                    RedesignLightButton(
                        text = stringResource(R.string.dough_timer_permission_continue_new),
                        onClick = onContinue,
                        modifier = Modifier.weight(1f),
                        height = 56.dp,
                        radius = 18.dp,
                    )
                }
            }
        }
            }
    }
}

@Composable
private fun SheetStepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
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
            .semantics { this.contentDescription = contentDescription },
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

private fun openExactAlarmSettings(context: Context) {
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = Uri.parse("package:${context.packageName}")
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        openAppDetails(context)
    }
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        openAppDetails(context)
    }
}

private fun openAppDetails(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.parse("package:${context.packageName}")
    }
    runCatching { context.startActivity(intent) }
}
