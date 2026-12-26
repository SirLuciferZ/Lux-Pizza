package com.lux.app.timer

import android.app.AlarmManager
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
 * Receives system broadcasts that need the timers to be scheduled again: after a reboot
 * and when the user allows exact alarms. It is exported so the system can reach it, and
 * it accepts only these protected system broadcasts.
 */
@AndroidEntryPoint
class DoughBootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var engine: DoughTimerEngine

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        ) {
            return
        }
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                engine.reconcile()
            } catch (e: Exception) {
                // A failed background update must never crash the receiver.
                Log.e(TAG, "Timer reconcile failed after $action", e)
            } finally {
                runCatching { pending.finish() }
                    .onFailure { Log.w(TAG, "Could not finish receiver result", it) }
            }
        }
    }

    private companion object {
        const val TAG = "DoughBootReceiver"
    }
}
