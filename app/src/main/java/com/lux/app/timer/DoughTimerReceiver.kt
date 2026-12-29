package com.lux.app.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles the explicit timer alarms, the notification Stop action and the five-minute
 * auto-stop. Only this app sends these intents, so the receiver is not exported.
 */
@AndroidEntryPoint
class DoughTimerReceiver : BroadcastReceiver() {

    @Inject
    lateinit var engine: DoughTimerEngine

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val stepNumber = intent.getIntExtra(EXTRA_STEP, 0)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_ALARM -> if (stepNumber != 0) engine.onAlarm(stepNumber)
                    ACTION_AUTO_STOP -> if (stepNumber != 0) engine.onAutoStop(stepNumber)
                    ACTION_STOP -> if (stepNumber != 0) engine.stopRinging(stepNumber)
                }
            } catch (e: Exception) {
                // A failed background update must never crash the receiver.
                Log.e(TAG, "Timer action failed: action=$action step=$stepNumber", e)
            } finally {
                runCatching { pending.finish() }
                    .onFailure { Log.w(TAG, "Could not finish receiver result", it) }
            }
        }
    }

    companion object {
        const val ACTION_ALARM = "com.lux.app.action.DOUGH_TIMER_ALARM"
        const val ACTION_AUTO_STOP = "com.lux.app.action.DOUGH_TIMER_AUTO_STOP"
        const val ACTION_STOP = "com.lux.app.action.DOUGH_TIMER_STOP"
        const val EXTRA_STEP = "step_number"
        private const val TAG = "DoughTimerReceiver"
    }
}
