package com.lux.app.feature.doughmaker

import android.Manifest
import android.app.AlarmManager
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.domain.dough.DoughRecipeCatalog
import com.lux.app.domain.dough.DoughStepDef
import com.lux.app.domain.dough.DoughTimer
import com.lux.app.domain.dough.StepTiming
import com.lux.app.domain.dough.TimerPhase

/**
 * Step popup: step number and full text. Timed steps add a progress ring, a range stepper,
 * and Start/Pause/Reset. A finished timer shows TIME'S UP and a big Stop button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepTimerSheet(
    step: DoughStepDef,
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
) {
    val colors = LuxTheme.colors
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val timing = step.timing
    val hasTimer = timing != StepTiming.None
    val defaultDuration = remember(step) { DoughRecipeCatalog.defaultTimerMillis(step) ?: 0L }
    val phase = timer?.phase ?: TimerPhase.IDLE
    val selectedDuration = timer?.durationMs ?: defaultDuration
    val remaining = timer?.remainingAt(nowMillis) ?: defaultDuration
    val progressTarget = timer?.progressAt(nowMillis) ?: 0f
    val progress by animateFloatAsState(
        targetValue = progressTarget.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 300),
        label = "timerProgress",
    )
    val timeText = DoughFormat.formatRemaining(context, remaining)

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
            // Do not ask again and again. The sheet shows an ALLOW note while access is off.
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface,
        contentColor = colors.cardContent,
        scrimColor = colors.sheetScrim,
        shape = RoundedCornerShape(
            topStart = LuxDimens.doughSheetCorner,
            topEnd = LuxDimens.doughSheetCorner,
        ),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.cardMuted) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = LuxDimens.doughSheetHorizontal)
                .padding(bottom = LuxDimens.doughSheetBottom),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.dough_step_of, step.number, stepCount),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.cardMuted,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.dough_close_cd),
                        tint = colors.cardContent,
                    )
                }
            }

            Text(
                text = stepText,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.cardContent,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            )

            if (!hasTimer) {
                Spacer(modifier = Modifier.height(24.dp))
                DoughPrimaryButton(
                    text = stringResource(R.string.dough_hydration_done),
                    onClick = onDismiss,
                )
                return@Column
            }

            Spacer(modifier = Modifier.height(14.dp))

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
            val ringScale = if (phase == TimerPhase.RINGING && animationsEnabled) pulse else 1f

            Box(
                modifier = Modifier.size(LuxDimens.doughTimerRingSize),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .size(LuxDimens.doughTimerRingSize)
                        .graphicsLayer {
                            scaleX = ringScale
                            scaleY = ringScale
                        },
                ) {
                    val stroke = LuxDimens.doughTimerRingStroke.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(inset, inset)
                    drawArc(
                        color = colors.divider,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    if (progress > 0f) {
                        drawArc(
                            color = colors.accent,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                        // Thin light line keeps the dark accent visible on the dark sheet.
                        drawArc(
                            color = colors.accentThumbRing.copy(alpha = 0.85f),
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (phase == TimerPhase.RINGING) {
                        RollingFitText(
                            text = stringResource(R.string.dough_timer_times_up),
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.cardContent,
                            maxFontSize = 26.sp,
                            enabled = false,
                            modifier = Modifier.width(138.dp),
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        RollingFitText(
                            text = timeText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 34.sp,
                                lineHeight = 38.sp,
                            ),
                            color = colors.cardContent,
                            maxFontSize = 34.sp,
                            enabled = animationsEnabled,
                            modifier = Modifier.width(138.dp),
                            textAlign = TextAlign.Center,
                        )
                        if (phase == TimerPhase.PAUSED) {
                            Text(
                                text = stringResource(R.string.dough_timer_paused),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.cardMuted,
                            )
                        }
                    }
                }
            }

            if (timing is StepTiming.Range && phase == TimerPhase.IDLE) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SheetStepButton(
                        icon = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.dough_timer_decrease_cd),
                        enabled = selectedDuration > timing.minMillis,
                        onClick = {
                            onAdjustDuration(
                                (selectedDuration - timing.stepMillis).coerceAtLeast(timing.minMillis),
                            )
                        },
                    )
                    Text(
                        text = DoughFormat.formatRange(context, timing),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.cardContent,
                        textAlign = TextAlign.Center,
                    )
                    SheetStepButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.dough_timer_increase_cd),
                        enabled = selectedDuration < timing.maxMillis,
                        onClick = {
                            onAdjustDuration(
                                (selectedDuration + timing.stepMillis).coerceAtMost(timing.maxMillis),
                            )
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (phase == TimerPhase.RINGING) {
                DoughPrimaryButton(
                    text = stringResource(R.string.dough_timer_stop),
                    onClick = onStopRinging,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (timer != null) {
                        TextButton(onClick = onReset) {
                            Text(
                                text = stringResource(R.string.dough_timer_reset),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.cardContent,
                            )
                        }
                    }
                    DoughPrimaryButton(
                        text = stringResource(
                            when (phase) {
                                TimerPhase.RUNNING -> R.string.dough_timer_pause
                                TimerPhase.PAUSED -> R.string.dough_timer_resume
                                else -> R.string.dough_timer_start
                            },
                        ),
                        onClick = {
                            when (phase) {
                                TimerPhase.RUNNING -> onPause()
                                TimerPhase.PAUSED -> onResume()
                                else -> startWithPermissionCheck()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.dough_timer_background_note),
                style = MaterialTheme.typography.bodySmall,
                color = colors.cardMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            if (!permissions.canScheduleExactAlarms) {
                Spacer(modifier = Modifier.height(8.dp))
                PermissionNote(
                    text = stringResource(R.string.dough_timer_exact_off_note),
                    onAllow = { openExactAlarmSettings() },
                )
            }
            if (!permissions.notificationsGranted) {
                Spacer(modifier = Modifier.height(4.dp))
                PermissionNote(
                    text = stringResource(R.string.dough_timer_notifications_off_note),
                    onAllow = { openNotificationSettings(context) },
                )
            }
        }
    }

    if (showPermissionIntro) {
        AlertDialog(
            onDismissRequest = { showPermissionIntro = false },
            containerColor = colors.cardSurface,
            titleContentColor = colors.cardContent,
            textContentColor = colors.cardContent,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = stringResource(R.string.dough_timer_permission_title),
                    style = MaterialTheme.typography.headlineMedium,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dough_timer_permission_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showPermissionIntro = false
                    continueFromIntro()
                }) {
                    Text(
                        text = stringResource(R.string.dough_timer_permission_continue),
                        color = colors.cardContent,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPermissionIntro = false
                    onPermissionsOffered()
                    onStart()
                }) {
                    Text(
                        text = stringResource(R.string.dough_timer_permission_not_now),
                        color = colors.cardMuted,
                    )
                }
            },
        )
    }
}

@Composable
private fun PermissionNote(
    text: String,
    onAllow: () -> Unit,
) {
    val colors = LuxTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.errorText,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onAllow) {
            Text(
                text = stringResource(R.string.dough_timer_allow),
                style = MaterialTheme.typography.labelLarge,
                color = colors.cardContent,
            )
        }
    }
}

@Composable
private fun SheetStepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(
                width = 1.dp,
                color = if (enabled) colors.divider else colors.divider.copy(alpha = 0.15f),
                shape = CircleShape,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) colors.cardContent else colors.cardMuted.copy(alpha = 0.4f),
            modifier = Modifier.size(24.dp),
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
