package com.lux.app.timer

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.lux.app.domain.dough.DoughLimits
import com.lux.app.domain.dough.DoughTimer
import com.lux.app.domain.dough.TimerPhase
import com.lux.app.domain.repository.DoughRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * All timer state changes go through here. The finish time is an absolute wall-clock value.
 * The timer derives the countdown from it, so ticks are never counted.
 */
@Singleton
class DoughTimerEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: DoughRepository,
    private val scheduler: DoughTimerScheduler,
    private val notifier: DoughTimerNotifier,
) {

    fun canScheduleExactAlarms(): Boolean = scheduler.canScheduleExactAlarms()

    fun areNotificationsGranted(): Boolean = notifier.areNotificationsGranted()

    /** Starts or restarts a timer. Returns how the alarm was scheduled. */
    suspend fun startTimer(stepNumber: Int, durationMs: Long): DoughTimerScheduler.ScheduleMode {
        val now = System.currentTimeMillis()
        val safeDuration = durationMs.coerceAtLeast(1000L)
        scheduler.cancelAll(stepNumber)
        repository.upsertTimer(
            DoughTimer(
                stepNumber = stepNumber,
                durationMs = safeDuration,
                remainingMs = safeDuration,
                endAtMillis = now + safeDuration,
                phase = TimerPhase.RUNNING,
                ringStartedAtMillis = null,
            ),
        )
        val mode = scheduler.scheduleAlarm(stepNumber, now + safeDuration)
        startService()
        refreshNow(repository.getTimers())
        return mode
    }

    suspend fun pauseTimer(stepNumber: Int) {
        val timer = repository.getTimer(stepNumber) ?: return
        if (timer.phase != TimerPhase.RUNNING) return
        val now = System.currentTimeMillis()
        val remaining = timer.remainingAt(now)
        scheduler.cancelAlarm(stepNumber)
        repository.upsertTimer(
            timer.copy(
                remainingMs = remaining,
                endAtMillis = null,
                phase = TimerPhase.PAUSED,
            ),
        )
        val timers = repository.getTimers()
        refreshNow(timers)
        updateServiceFor(timers)
    }

    suspend fun resumeTimer(stepNumber: Int): DoughTimerScheduler.ScheduleMode? {
        val timer = repository.getTimer(stepNumber) ?: return null
        if (timer.phase != TimerPhase.PAUSED) return null
        val now = System.currentTimeMillis()
        val remaining = timer.remainingMs.coerceAtLeast(1000L)
        val endAt = now + remaining
        repository.upsertTimer(
            timer.copy(
                durationMs = maxOf(timer.durationMs, remaining),
                remainingMs = remaining,
                endAtMillis = endAt,
                phase = TimerPhase.RUNNING,
            ),
        )
        val mode = scheduler.scheduleAlarm(stepNumber, endAt)
        startService()
        refreshNow(repository.getTimers())
        return mode
    }

    /** Stops the timer and returns it to its default state. */
    suspend fun resetTimer(stepNumber: Int) {
        scheduler.cancelAll(stepNumber)
        repository.deleteTimer(stepNumber)
        val timers = repository.getTimers()
        refreshNow(timers)
        updateServiceFor(timers)
    }

    /** Remembers a chosen range value while the timer is idle. */
    suspend fun adjustDuration(stepNumber: Int, durationMs: Long) {
        val timer = repository.getTimer(stepNumber)
        if (timer != null && timer.phase != TimerPhase.IDLE) return
        repository.upsertTimer(
            DoughTimer(
                stepNumber = stepNumber,
                durationMs = durationMs,
                remainingMs = durationMs,
                endAtMillis = null,
                phase = TimerPhase.IDLE,
                ringStartedAtMillis = null,
            ),
        )
    }

    /** Called by the alarm receiver when a timer reaches its end time. */
    suspend fun onAlarm(stepNumber: Int) {
        val now = System.currentTimeMillis()
        val timers = repository.getTimers()
        val timer = timers.firstOrNull { it.stepNumber == stepNumber } ?: return
        if (timer.phase != TimerPhase.RUNNING) return
        val endAt = timer.endAtMillis ?: return
        if (endAt > now + 1000L) {
            scheduler.scheduleAlarm(stepNumber, endAt)
            return
        }
        val ringing = timer.copy(
            remainingMs = 0L,
            endAtMillis = null,
            phase = TimerPhase.RINGING,
            ringStartedAtMillis = now,
        )
        scheduler.cancelAlarm(stepNumber)
        scheduler.scheduleAutoStop(stepNumber, now + DoughLimits.ALARM_AUTO_STOP_MILLIS)
        repository.upsertTimer(ringing)
        startService()
        refreshNow(repository.getTimers())
    }

    /** Ends a ringing timer at five minutes, or when the user taps Stop. */
    suspend fun stopRinging(stepNumber: Int) {
        val timer = repository.getTimer(stepNumber) ?: return
        if (timer.phase != TimerPhase.RINGING) return
        scheduler.cancelAll(stepNumber)
        repository.deleteTimer(stepNumber)
        val timers = repository.getTimers()
        refreshNow(timers)
        updateServiceFor(timers)
    }

    /** Receives the five-minute auto-stop alarm. */
    suspend fun onAutoStop(stepNumber: Int) {
        val now = System.currentTimeMillis()
        val timer = repository.getTimer(stepNumber) ?: return
        if (timer.phase != TimerPhase.RINGING) return
        val started = timer.ringStartedAtMillis ?: now
        val stopAt = started + DoughLimits.ALARM_AUTO_STOP_MILLIS
        if (now < stopAt - 1000L) {
            scheduler.scheduleAutoStop(stepNumber, stopAt)
            return
        }
        stopRinging(stepNumber)
    }

    /**
     * Runs after the app opens, after a reboot, and when exact-alarm access changes.
     * It drops expired timers, turns just-finished timers into ringing timers, and
     * reschedules every running timer.
     */
    suspend fun reconcile() {
        val now = System.currentTimeMillis()
        for (timer in repository.getTimers()) {
            when (timer.phase) {
                TimerPhase.RUNNING -> {
                    val endAt = timer.endAtMillis
                    if (endAt == null) {
                        repository.upsertTimer(
                            timer.copy(phase = TimerPhase.PAUSED, remainingMs = timer.remainingMs),
                        )
                    } else if (endAt <= now) {
                        if (now - endAt <= DoughLimits.ALARM_AUTO_STOP_MILLIS) {
                            scheduler.cancelAlarm(timer.stepNumber)
                            scheduler.scheduleAutoStop(
                                timer.stepNumber,
                                now + DoughLimits.ALARM_AUTO_STOP_MILLIS,
                            )
                            repository.upsertTimer(
                                timer.copy(
                                    remainingMs = 0L,
                                    endAtMillis = null,
                                    phase = TimerPhase.RINGING,
                                    ringStartedAtMillis = now,
                                ),
                            )
                        } else {
                            scheduler.cancelAll(timer.stepNumber)
                            repository.deleteTimer(timer.stepNumber)
                        }
                    } else {
                        scheduler.scheduleAlarm(timer.stepNumber, endAt)
                    }
                }
                TimerPhase.PAUSED -> scheduler.cancelAlarm(timer.stepNumber)
                TimerPhase.RINGING -> {
                    val started = timer.ringStartedAtMillis ?: now
                    if (now - started >= DoughLimits.ALARM_AUTO_STOP_MILLIS) {
                        scheduler.cancelAll(timer.stepNumber)
                        repository.deleteTimer(timer.stepNumber)
                    } else {
                        if (timer.ringStartedAtMillis == null) {
                            repository.upsertTimer(timer.copy(ringStartedAtMillis = started))
                        }
                        scheduler.scheduleAutoStop(
                            timer.stepNumber,
                            started + DoughLimits.ALARM_AUTO_STOP_MILLIS,
                        )
                    }
                }
                TimerPhase.IDLE -> Unit
            }
        }
        val timers = repository.getTimers()
        refreshNow(timers)
        updateServiceFor(timers)
    }

    /**
     * Called by the foreground service every second. It also catches a timer whose alarm
     * was late: when the end time has passed, the service starts the ring itself.
     * Returns true while any timer still needs the service.
     */
    suspend fun serviceTick(): Boolean {
        val now = System.currentTimeMillis()
        var changed = false
        for (timer in repository.getTimers()) {
            when (timer.phase) {
                TimerPhase.RUNNING -> {
                    val endAt = timer.endAtMillis
                    if (endAt == null || endAt <= now) {
                        scheduler.cancelAlarm(timer.stepNumber)
                        scheduler.scheduleAutoStop(
                            timer.stepNumber,
                            now + DoughLimits.ALARM_AUTO_STOP_MILLIS,
                        )
                        repository.upsertTimer(
                            timer.copy(
                                remainingMs = 0L,
                                endAtMillis = null,
                                phase = TimerPhase.RINGING,
                                ringStartedAtMillis = now,
                            ),
                        )
                        changed = true
                    }
                }
                TimerPhase.RINGING -> {
                    val started = timer.ringStartedAtMillis ?: now
                    if (now - started >= DoughLimits.ALARM_AUTO_STOP_MILLIS) {
                        scheduler.cancelAll(timer.stepNumber)
                        repository.deleteTimer(timer.stepNumber)
                        changed = true
                    }
                }
                TimerPhase.PAUSED, TimerPhase.IDLE -> Unit
            }
        }
        val timers = repository.getTimers()
        refreshNow(timers)
        if (changed) {
            // A notification may have been removed; refreshNow already synced every surface.
        }
        return timers.any { it.phase == TimerPhase.RUNNING || it.phase == TimerPhase.RINGING }
    }

    private suspend fun refreshNow(timers: List<DoughTimer>) {
        val now = System.currentTimeMillis()
        val running = timers.filter { it.phase == TimerPhase.RUNNING }
        val ringing = timers.filter { it.phase == TimerPhase.RINGING }
        withContext(Dispatchers.Main.immediate) {
            notifier.syncRunningNotification(running, now)
            notifier.syncRingingNotifications(ringing.map { it.stepNumber }.toSet())
            notifier.syncAlarmOutput(ringing.isNotEmpty())
        }
    }

    private fun updateServiceFor(timers: List<DoughTimer>) {
        val needsService = timers.any {
            it.phase == TimerPhase.RUNNING || it.phase == TimerPhase.RINGING
        }
        if (needsService) {
            startService()
        } else {
            stopServiceQuietly()
        }
    }

    private fun startService() {
        val intent = Intent(context, DoughTimerService::class.java).apply {
            action = DoughTimerService.ACTION_SYNC
        }
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (e: Exception) {
            // Android may block a background service start. The alarm notification still posts.
            Log.w(TAG, "Could not start the timer service; relying on the alarm notification", e)
        }
    }

    private fun stopServiceQuietly() {
        runCatching { context.stopService(Intent(context, DoughTimerService::class.java)) }
            .onFailure { Log.w(TAG, "Could not stop the timer service", it) }
    }

    @Suppress("unused")
    private val serviceType: Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }

    private companion object {
        const val TAG = "DoughTimerEngine"
    }
}
