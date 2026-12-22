package com.lux.app.timer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Schedules the exact alarm, or an inexact fallback when the user has not allowed exact alarms. */
@Singleton
class DoughTimerScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val alarmManager: AlarmManager = context.getSystemService(AlarmManager::class.java)

    fun canScheduleExactAlarms(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

    fun scheduleAlarm(stepNumber: Int, triggerAtMillis: Long): ScheduleMode =
        schedule(
            stepNumber = stepNumber,
            triggerAtMillis = triggerAtMillis,
            action = DoughTimerReceiver.ACTION_ALARM,
            requestBase = ALARM_REQUEST_BASE,
        )

    fun scheduleAutoStop(stepNumber: Int, triggerAtMillis: Long): ScheduleMode =
        schedule(
            stepNumber = stepNumber,
            triggerAtMillis = triggerAtMillis,
            action = DoughTimerReceiver.ACTION_AUTO_STOP,
            requestBase = AUTO_STOP_REQUEST_BASE,
        )

    private fun schedule(
        stepNumber: Int,
        triggerAtMillis: Long,
        action: String,
        requestBase: Int,
    ): ScheduleMode {
        val pendingIntent = pendingIntent(stepNumber, action, requestBase)
        val safeTrigger = maxOf(triggerAtMillis, System.currentTimeMillis() + 50L)
        return if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                safeTrigger,
                pendingIntent,
            )
            ScheduleMode.EXACT
        } else {
            // Android may move an inexact alarm by up to one hour.
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                safeTrigger,
                pendingIntent,
            )
            ScheduleMode.INEXACT
        }
    }

    fun cancelAlarm(stepNumber: Int) {
        alarmManager.cancel(pendingIntent(stepNumber, DoughTimerReceiver.ACTION_ALARM, ALARM_REQUEST_BASE))
    }

    fun cancelAutoStop(stepNumber: Int) {
        alarmManager.cancel(
            pendingIntent(stepNumber, DoughTimerReceiver.ACTION_AUTO_STOP, AUTO_STOP_REQUEST_BASE),
        )
    }

    fun cancelAll(stepNumber: Int) {
        cancelAlarm(stepNumber)
        cancelAutoStop(stepNumber)
    }

    private fun pendingIntent(stepNumber: Int, action: String, requestBase: Int): PendingIntent {
        val intent = Intent(context, DoughTimerReceiver::class.java).apply {
            this.action = action
            putExtra(DoughTimerReceiver.EXTRA_STEP, stepNumber)
        }
        return PendingIntent.getBroadcast(
            context,
            requestBase + stepNumber,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    enum class ScheduleMode {
        EXACT,
        INEXACT,
    }

    private companion object {
        const val ALARM_REQUEST_BASE = 1000
        const val AUTO_STOP_REQUEST_BASE = 2000
    }
}
