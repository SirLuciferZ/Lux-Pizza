package com.lux.app.timer

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lux.app.MainActivity
import com.lux.app.core.locale.localizedForApp
import com.lux.app.R
import com.lux.app.domain.dough.DoughTimer
import com.lux.app.domain.repository.SettingsRepository
import com.lux.app.feature.doughmaker.DoughFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Creates channels, posts timer notifications, and plays/vibrates the alarm.
 * Channels are silent because this class plays the alarm sound itself with the alarm stream.
 */
@Singleton
class DoughTimerNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    settingsRepository: SettingsRepository,
) {
    private val manager = NotificationManagerCompat.from(context)
    private val strings: Context get() = context.localizedForApp()

    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: android.media.Ringtone? = null
    private var vibrator: Vibrator? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var lastRingingSteps: Set<Int>? = null

    // The two channels stay silent. The app plays the alarm sound and vibration itself, so the
    // Settings switches can turn each one on and off on every Android version.
    @Volatile
    private var alarmSoundEnabled: Boolean = true

    @Volatile
    private var vibrationEnabled: Boolean = true

    private var ringing: Boolean = false
    private var testing: Boolean = false
    private var testJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    init {
        ensureChannels()
        scope.launch {
            settingsRepository.settings.collect { settings ->
                synchronized(this@DoughTimerNotifier) {
                    alarmSoundEnabled = settings.alarmSound
                    vibrationEnabled = settings.vibration
                    updateOutput()
                }
            }
        }
    }

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val systemManager = context.getSystemService(NotificationManager::class.java) ?: return
        val running = NotificationChannel(
            CHANNEL_RUNNING,
            strings.getString(R.string.dough_notification_channel_running),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = strings.getString(R.string.dough_notification_channel_running_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        val alarm = NotificationChannel(
            CHANNEL_ALARM,
            strings.getString(R.string.dough_notification_channel_alarm),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = strings.getString(R.string.dough_notification_channel_alarm_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
        }
        systemManager.createNotificationChannels(listOf(running, alarm))
    }

    fun areNotificationsGranted(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    private fun openDoughPendingIntent(stepNumber: Int?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (stepNumber != null) {
                putExtra(DoughStepOpener.EXTRA_STEP, stepNumber)
            }
        }
        val requestCode = OPEN_REQUEST_BASE + (stepNumber ?: 0)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun stopPendingIntent(stepNumber: Int): PendingIntent {
        val intent = Intent(context, DoughTimerReceiver::class.java).apply {
            action = DoughTimerReceiver.ACTION_STOP
            putExtra(DoughTimerReceiver.EXTRA_STEP, stepNumber)
        }
        return PendingIntent.getBroadcast(
            context,
            STOP_REQUEST_BASE + stepNumber,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun placeholderOngoingNotification(): Notification =
        NotificationCompat.Builder(context, CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(strings.getString(R.string.dough_notification_running_title))
            .setContentText(strings.getString(R.string.dough_notification_running_placeholder))
            .setContentIntent(openDoughPendingIntent(null))
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()

    private fun buildRunningNotification(running: List<DoughTimer>, now: Long): Notification {
        val sorted = running.sortedBy { it.endAtMillis ?: Long.MAX_VALUE }
        val nearest = sorted.firstOrNull()
        val text = if (running.size == 1 && nearest != null) {
            strings.getString(
                R.string.dough_notification_running_one,
                TimerKeys.displayStep(nearest.stepNumber),
                DoughFormat.formatRemaining(context, nearest.remainingAt(now)),
            )
        } else if (nearest != null) {
            strings.getString(
                R.string.dough_notification_running_many,
                running.size,
                DoughFormat.formatRemaining(context, nearest.remainingAt(now)),
            )
        } else {
            strings.getString(R.string.dough_notification_running_placeholder)
        }
        return NotificationCompat.Builder(context, CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(strings.getString(R.string.dough_notification_running_title))
            .setContentText(text)
            .setContentIntent(openDoughPendingIntent(null))
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun buildRingingNotification(stepNumber: Int): Notification =
        NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(strings.getString(R.string.dough_notification_alarm_title))
            .setContentText(strings.getString(R.string.dough_notification_alarm_text, TimerKeys.displayStep(stepNumber)))
            .setContentIntent(openDoughPendingIntent(stepNumber))
            .addAction(
                0,
                strings.getString(R.string.dough_notification_stop),
                stopPendingIntent(stepNumber),
            )
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setSound(null)
            .setVibrate(null)
            .setGroup(GROUP_KEY)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setShowWhen(false)
            .build()

    private fun buildGroupSummaryNotification(): Notification =
        NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(strings.getString(R.string.dough_notification_group))
            .setContentIntent(openDoughPendingIntent(null))
            .setGroup(GROUP_KEY)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setSound(null)
            .setVibrate(null)
            .setShowWhen(false)
            .build()

    /** Posts the nearest running timer, or removes the running notification when none runs. */
    @SuppressLint("MissingPermission")
    fun syncRunningNotification(running: List<DoughTimer>, now: Long) {
        if (running.isEmpty()) {
            manager.cancel(NOTIFICATION_ONGOING_ID)
            return
        }
        val notification = buildRunningNotification(running, now)
        try {
            manager.notify(NOTIFICATION_ONGOING_ID, notification)
        } catch (e: SecurityException) {
            // Notification permission was removed. The foreground service can still run.
            Log.w(TAG, "Missing notification permission; running timer notification not posted", e)
        }
    }

    /** Keeps one grouped alarm notification per ringing step. */
    @SuppressLint("MissingPermission")
    fun syncRingingNotifications(ringingSteps: Set<Int>) {
        if (!areNotificationsGranted()) {
            for (step in lastRingingSteps.orEmpty()) manager.cancel(NOTIFICATION_ALARM_BASE + step)
            lastRingingSteps = emptySet()
            manager.cancel(NOTIFICATION_SUMMARY_ID)
            return
        }
        if (ringingSteps == lastRingingSteps) return
        val previous = lastRingingSteps.orEmpty()
        lastRingingSteps = ringingSteps
        for (step in previous - ringingSteps) {
            manager.cancel(NOTIFICATION_ALARM_BASE + step)
        }
        for (step in ringingSteps) {
            try {
                manager.notify(NOTIFICATION_ALARM_BASE + step, buildRingingNotification(step))
            } catch (e: SecurityException) {
                // Try again on the next sync.
                Log.w(TAG, "Could not post alarm notification for step $step", e)
            }
        }
        if (ringingSteps.size > 1) {
            try {
                manager.notify(NOTIFICATION_SUMMARY_ID, buildGroupSummaryNotification())
            } catch (e: SecurityException) {
                Log.w(TAG, "Could not post alarm summary notification", e)
            }
        } else {
            manager.cancel(NOTIFICATION_SUMMARY_ID)
        }
    }

    /** Starts or stops the single shared alarm sound and vibration for real timers. */
    @Synchronized
    fun syncAlarmOutput(shouldRing: Boolean) {
        ringing = shouldRing
        updateOutput()
    }

    @Synchronized
    fun stopAlarmOutput() {
        ringing = false
        testing = false
        testJob?.cancel()
        testJob = null
        updateOutput()
    }

    /** Test alarm from Settings: rings sound and vibration (when enabled) for about 3 seconds. */
    @Synchronized
    fun playTestAlarm() {
        testing = true
        testJob?.cancel()
        testJob = scope.launch {
            delay(TEST_ALARM_MILLIS)
            synchronized(this@DoughTimerNotifier) {
                if (testing) {
                    testing = false
                    updateOutput()
                }
            }
        }
        updateOutput()
    }

    @Synchronized
    fun stopTestAlarm() {
        testing = false
        testJob?.cancel()
        testJob = null
        updateOutput()
    }

    @Synchronized
    fun isTestAlarmPlaying(): Boolean = testing

    private fun updateOutput() {
        val wanted = ringing || testing
        if (wanted && alarmSoundEnabled) startSound() else stopSound()
        if (wanted && vibrationEnabled) startVibration() else stopVibration()
    }

    private fun startSound() {
        if (mediaPlayer != null || fallbackRingtone != null) return
        val uri = runCatching {
            android.media.RingtoneManager.getActualDefaultRingtoneUri(
                context,
                android.media.RingtoneManager.TYPE_ALARM,
            )
        }.getOrNull() ?: android.media.RingtoneManager.getDefaultUri(
            android.media.RingtoneManager.TYPE_ALARM,
        ) ?: runCatching {
            android.media.RingtoneManager.getActualDefaultRingtoneUri(
                context,
                android.media.RingtoneManager.TYPE_NOTIFICATION,
            )
        }.getOrNull() ?: android.media.RingtoneManager.getDefaultUri(
            android.media.RingtoneManager.TYPE_NOTIFICATION,
        )

        if (uri == null) return

        requestAlarmFocus()
        try {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(attributes)
                setDataSource(context, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Alarm sound could not be played by MediaPlayer; trying Ringtone fallback", e)
            mediaPlayer?.release()
            mediaPlayer = null
            // Fall back to a non-looping alarm tone when MediaPlayer cannot read the default sound.
            try {
                val ringtone = android.media.RingtoneManager.getRingtone(context, uri)
                if (ringtone != null) {
                    ringtone.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) ringtone.isLooping = true
                    ringtone.play()
                    fallbackRingtone = ringtone
                }
            } catch (e: Exception) {
                // Vibration and the notification still run.
                Log.e(TAG, "Alarm sound could not be played; vibration and notification remain", e)
            }
        }
    }

    /**
     * Asks for alarm audio focus and uses the alarm attributes. Even if Android 17 denies the
     * request while the app is in the background, this call lets the audio service refresh its
     * exact-alarm permission cache, so the alarm stream can play after a reboot.
     */
    private fun requestAlarmFocus() {
        if (audioFocusRequest != null) return
        runCatching {
            val audioManager = context.getSystemService(AudioManager::class.java) ?: return
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAcceptsDelayedFocusGain(false)
                .setWillPauseWhenDucked(false)
                .setOnAudioFocusChangeListener { }
                .build()
            audioFocusRequest = request
            audioManager.requestAudioFocus(request)
        }
    }

    private fun abandonAlarmFocus() {
        val request = audioFocusRequest ?: return
        audioFocusRequest = null
        runCatching {
            context.getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(request)
        }
    }

    private fun stopSound() {
        abandonAlarmFocus()
        val player = mediaPlayer
        mediaPlayer = null
        if (player != null) {
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.release() }
        }
        val ringtone = fallbackRingtone
        fallbackRingtone = null
        runCatching { ringtone?.stop() }
    }

    private fun currentVibrator(): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private fun startVibration() {
        if (vibrator != null) return
        val deviceVibrator = currentVibrator() ?: return
        if (!deviceVibrator.hasVibrator()) return
        runCatching {
            deviceVibrator.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0L, 700L, 500L), 0),
            )
        }
        vibrator = deviceVibrator
    }

    private fun stopVibration() {
        val deviceVibrator = vibrator
        vibrator = null
        runCatching { deviceVibrator?.cancel() }
    }

    companion object {
        const val CHANNEL_RUNNING = "dough_timer_running"
        const val CHANNEL_ALARM = "dough_timer_alarm"
        const val NOTIFICATION_ONGOING_ID = 7100
        const val NOTIFICATION_ALARM_BASE = 7300
        const val NOTIFICATION_SUMMARY_ID = 7399
        const val GROUP_KEY = "com.lux.app.DOUGH_TIMERS"
        private const val OPEN_REQUEST_BASE = 5000
        private const val STOP_REQUEST_BASE = 6000
        private const val TEST_ALARM_MILLIS = 3_000L
        private const val TAG = "DoughTimerNotifier"
    }
}
