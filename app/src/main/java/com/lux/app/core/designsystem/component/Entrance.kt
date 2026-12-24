package com.lux.app.core.designsystem.component

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.LuxDimens
import kotlinx.coroutines.delay

/**
 * Reads the system animator scale, which the "Remove animations" accessibility setting also changes.
 */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(readAnimationsEnabled(context)) }

    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                enabled = readAnimationsEnabled(context)
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer,
        )
        onDispose {
            context.contentResolver.unregisterContentObserver(observer)
        }
    }

    // Reduce motion in Settings turns every app animation off as well.
    val reduceMotion = LocalAppSettings.current.reduceMotion
    return enabled && !reduceMotion
}

private fun readAnimationsEnabled(context: Context): Boolean =
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) > 0f

/**
 * Fade and slide-up progress from 0 to 1.
 * [baseDelayMillis] lets a card wait for its section to start first.
 * [index] is capped at 8, so long lists keep a short total stagger.
 */
@Composable
fun rememberEntranceProgress(
    key: Any?,
    enabled: Boolean,
    index: Int = 0,
    stepMillis: Long = 55L,
    durationMillis: Int = 360,
    baseDelayMillis: Long = 0L,
): Float {
    val progress = remember(key) { Animatable(if (enabled) 0f else 1f) }

    LaunchedEffect(key, enabled) {
        if (enabled) {
            delay(baseDelayMillis + index.coerceIn(0, 8) * stepMillis)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = durationMillis,
                    easing = FastOutSlowInEasing,
                ),
            )
        } else {
            progress.snapTo(1f)
        }
    }

    return progress.value
}

fun Modifier.entranceTransform(progress: Float): Modifier = graphicsLayer {
    alpha = progress
    translationY = (1f - progress) * LuxDimens.entranceOffset.toPx()
}

@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.7f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "pressScale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
