package com.lux.app.timer

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * A small foreground service that keeps a running or ringing timer alive.
 * It was approved by the user so the alarm can play audio when the app is closed,
 * including on Android 17 with its stricter background audio rules.
 */
@AndroidEntryPoint
class DoughTimerService : Service() {

    @Inject
    lateinit var engine: DoughTimerEngine

    @Inject
    lateinit var notifier: DoughTimerNotifier

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var ticker: Job? = null

    override fun onCreate() {
        super.onCreate()
        notifier.ensureChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            ServiceCompat.startForeground(
                this,
                DoughTimerNotifier.NOTIFICATION_ONGOING_ID,
                notifier.placeholderOngoingNotification(),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                },
            )
        } catch (e: Exception) {
            Log.w(TAG, "Could not enter the foreground; stopping the timer service", e)
            stopSelf()
            return START_NOT_STICKY
        }
        startTicker()
        return START_STICKY
    }

    private fun startTicker() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive) {
                val active = try {
                    engine.serviceTick()
                } catch (e: Exception) {
                    Log.e(TAG, "Timer tick failed; stopping the timer service", e)
                    false
                }
                if (!active) {
                    stopSelf()
                    break
                }
                delay(1000L)
            }
        }
    }

    override fun onDestroy() {
        ticker?.cancel()
        scope.cancel()
        notifier.stopAlarmOutput()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_SYNC = "com.lux.app.action.DOUGH_TIMER_SYNC"
        private const val TAG = "DoughTimerService"
    }
}
