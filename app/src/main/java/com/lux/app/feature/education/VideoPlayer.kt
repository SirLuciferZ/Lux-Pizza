package com.lux.app.feature.education

import android.content.Context
import android.content.pm.ActivityInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lux.app.R
import com.lux.app.core.locale.findActivity
import com.lux.app.core.designsystem.theme.LuxAccent
import com.lux.app.core.designsystem.theme.LuxWhite
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.feature.redesign.RedesignLightButton
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.FullscreenListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import kotlinx.coroutines.delay

/** Lets the timestamp rows drive the player. Null while no player is ready. */
class PlayerHandle {
    var player: YouTubePlayer? = null

    fun jumpTo(seconds: Int) {
        player?.seekTo(seconds.toFloat())
        player?.play()
    }
}

private enum class PlayerProblem(val messageRes: Int) {
    OFFLINE(R.string.redesign_learn_offline),
    UNAVAILABLE(R.string.redesign_learn_unavailable),
    NOT_LOADING(R.string.redesign_learn_not_loading),
}

/** YouTube's own embedded player, with its controls. Nothing is drawn over it. */
@Composable
fun VideoPlayer(
    videoId: String,
    startSeconds: Int,
    handle: PlayerHandle,
    onProgress: (position: Int, duration: Int) -> Unit,
    modifier: Modifier = Modifier,
    onPosition: (position: Int, duration: Int) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val colors = RedesignTheme.colors
    var attempt by remember { mutableIntStateOf(0) }
    var problem by remember(attempt) { mutableStateOf(if (isOnline(context)) null else PlayerProblem.OFFLINE) }

    Box(modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        if (videoId.isBlank()) {
            Text(
                text = stringResource(R.string.redesign_learn_video_coming),
                style = RedesignType.learnTitle,
                color = colors.metaOnPhoto,
            )
        } else if (problem != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(20.dp),
            ) {
                Text(
                    text = stringResource(problem!!.messageRes),
                    style = RedesignType.learnTitle,
                    color = colors.metaOnPhoto,
                    textAlign = TextAlign.Center,
                )
                RedesignLightButton(
                    text = stringResource(R.string.redesign_learn_retry),
                    onClick = { attempt++ },
                    modifier = Modifier.width(160.dp),
                    height = 44.dp,
                    radius = 22.dp,
                )
            }
        } else {
            key(attempt) {
                EmbeddedPlayer(videoId, startSeconds, handle, onProgress, onPosition, onProblem = { problem = it })
            }
        }
    }
}

private fun isOnline(context: Context): Boolean {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    return manager.getNetworkCapabilities(manager.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}

@Composable
private fun EmbeddedPlayer(
    videoId: String,
    startSeconds: Int,
    handle: PlayerHandle,
    onProgress: (Int, Int) -> Unit,
    onPosition: (Int, Int) -> Unit,
    onProblem: (PlayerProblem) -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val report by rememberUpdatedState(onProgress)
    val reportPosition by rememberUpdatedState(onPosition)
    val fail by rememberUpdatedState(onProblem)
    var exitFullscreen by remember { mutableStateOf<(() -> Unit)?>(null) }
    // Position, duration, and the last position written.
    val state = remember { intArrayOf(startSeconds, 0, startSeconds) }
    var ready by remember { mutableStateOf(false) }

    fun flush() {
        if (state[1] > 0 && state[0] != state[2]) {
            state[2] = state[0]
            report(state[0], state[1])
        }
    }

    val view = remember {
        val activity = context.findActivity() ?: return@remember null
        YouTubePlayerView(context).apply {
            enableAutomaticInitialization = false
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            var fullscreenChild: View? = null
            val insets = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            addFullscreenListener(object : FullscreenListener {
                override fun onEnterFullscreen(fullscreenView: View, exit: () -> Unit) {
                    fullscreenChild = fullscreenView
                    fullscreenView.setBackgroundColor(android.graphics.Color.BLACK)
                    (activity.window.decorView as ViewGroup).addView(
                        fullscreenView,
                        ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        ),
                    )
                    insets.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    insets.hide(WindowInsetsCompat.Type.systemBars())
                    activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    exitFullscreen = exit
                }

                override fun onExitFullscreen() {
                    fullscreenChild?.let { (it.parent as? ViewGroup)?.removeView(it) }
                    fullscreenChild = null
                    exitFullscreen = null
                    insets.show(WindowInsetsCompat.Type.systemBars())
                    activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            })
            initialize(
                object : AbstractYouTubePlayerListener() {
                    override fun onReady(youTubePlayer: YouTubePlayer) {
                        ready = true
                        handle.player = youTubePlayer
                        youTubePlayer.cueVideo(videoId, startSeconds.toFloat())
                    }

                    override fun onVideoDuration(youTubePlayer: YouTubePlayer, duration: Float) {
                        state[1] = duration.toInt()
                        reportPosition(state[0], state[1])
                    }

                    override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) {
                        state[0] = second.toInt()
                        reportPosition(state[0], state[1])
                        if (kotlin.math.abs(state[0] - state[2]) >= 5) flush()
                    }

                    override fun onStateChange(youTubePlayer: YouTubePlayer, playerState: PlayerConstants.PlayerState) {
                        if (playerState == PlayerConstants.PlayerState.PAUSED ||
                            playerState == PlayerConstants.PlayerState.ENDED
                        ) {
                            flush()
                        }
                    }

                    override fun onError(youTubePlayer: YouTubePlayer, error: PlayerConstants.PlayerError) {
                        fail(PlayerProblem.UNAVAILABLE)
                    }
                },
                false,
                IFramePlayerOptions.Builder(context).controls(1).fullscreen(1).build(),
            )
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        delay(15_000)
        if (!ready) fail(PlayerProblem.NOT_LOADING)
    }
    DisposableEffect(view) {
        // Pauses when the app leaves the screen, so nothing plays in the background.
        if (view != null) lifecycle.addObserver(view)
        onDispose {
            flush()
            exitFullscreen?.invoke()
            handle.player = null
            if (view != null) {
                lifecycle.removeObserver(view)
                view.release()
            }
        }
    }
    BackHandler(enabled = exitFullscreen != null) { exitFullscreen?.invoke() }
    if (view != null) {
        AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
    }
}
