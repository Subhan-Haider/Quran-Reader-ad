package tech.subhan.data.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import tech.subhan.MainActivity
import tech.subhan.R

class AzanService : Service() {
    private var mediaPlayer: MediaPlayer? = null
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var vibrator: Vibrator? = null

    companion object {
        private const val TAG = "AzanService"
        const val CHANNEL_ID = "azan_notification_channel_v3"
        const val NOTIFICATION_ID = 2027
        const val ACTION_PLAY_AZAN = "tech.subhan.action.PLAY_AZAN"
        const val ACTION_STOP_AZAN = "tech.subhan.action.STOP_AZAN"
        const val EXTRA_AZAN_URL = "extra_azan_url"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_NOTIFICATION_MODE = "extra_notification_mode"

        val VIBRATION_PATTERN = longArrayOf(0, 800, 500, 800, 500, 1000, 500, 1000)

        fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Azan & Prayer Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Plays Azan recitation and vibrates at scheduled prayer times"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setBypassDnd(true)
                    enableVibration(true)
                    vibrationPattern = VIBRATION_PATTERN
                    setSound(null, null) // Sound is handled explicitly via MediaPlayer with USAGE_ALARM
                }
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.createNotificationChannel(channel)
            }
        }

        fun start(context: Context, azanUrl: String, prayerName: String, notificationMode: String = "ATHAN") {
            createNotificationChannel(context)
            val intent = Intent(context, AzanService::class.java).apply {
                action = ACTION_PLAY_AZAN
                putExtra(EXTRA_AZAN_URL, azanUrl)
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_NOTIFICATION_MODE, notificationMode)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start AzanService as foreground service, falling back to direct notification", e)
                if (!notificationMode.equals("MUTE", ignoreCase = true)) {
                    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    val soundUri = if (notificationMode.equals("BEEP", ignoreCase = true)) {
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    } else {
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    }
                    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                        .setContentTitle("Prayer Time: $prayerName")
                        .setContentText("Time for $prayerName prayer")
                        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                        .setPriority(NotificationCompat.PRIORITY_MAX)
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setSound(soundUri)
                        .setVibrate(VIBRATION_PATTERN)
                        .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
                        .setAutoCancel(true)
                        .build()
                    notificationManager?.notify(NOTIFICATION_ID, notification)
                }
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, AzanService::class.java).apply {
                action = ACTION_STOP_AZAN
            }
            try {
                context.startService(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to stop AzanService", e)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        initVibrator()
        createNotificationChannel(this)
    }

    private fun initVibrator() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun startVibration(isBeep: Boolean) {
        try {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return

            if (isBeep) {
                val pattern = longArrayOf(0, 350, 200, 350)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(pattern, -1)
                }
            } else {
                // Repeating rhythmic vibration pattern while Azan recites
                val pattern = longArrayOf(0, 800, 500, 800, 500, 1000, 500, 1000)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createWaveform(pattern, 0)) // 0 repeats from start
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(pattern, 0)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to trigger vibration", e)
        }
    }

    private fun stopVibration() {
        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping vibration", e)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_AZAN -> {
                val url = intent.getStringExtra(EXTRA_AZAN_URL)
                val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Prayer"
                val prefs = getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)
                val notificationMode = intent.getStringExtra(EXTRA_NOTIFICATION_MODE)
                    ?: prefs.getString("notification_mode_$prayerName", "ATHAN")
                    ?: "ATHAN"

                Log.d(TAG, "AzanService started for $prayerName with mode=$notificationMode")

                val notification = buildNotification(prayerName, notificationMode)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceCompat.startForeground(
                        this,
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                when (notificationMode.uppercase()) {
                    "MUTE" -> {
                        Log.d(TAG, "Prayer $prayerName is Muted. Posting notification and stopping service.")
                        postStickyNotification(prayerName, "MUTE")
                        stopForeground(STOP_FOREGROUND_DETACH)
                        stopSelf()
                    }
                    "BEEP" -> {
                        Log.d(TAG, "Prayer $prayerName is set to Beep. Playing beep and vibrating.")
                        requestAudioFocus()
                        playBeepSound(prayerName)
                    }
                    else -> { // ATHAN
                        Log.d(TAG, "Prayer $prayerName is set to Athan. Playing Azan audio and vibrating.")
                        requestAudioFocus()
                        playAzan(url, prayerName)
                    }
                }
            }
            ACTION_STOP_AZAN -> {
                stopVibration()
                releaseMediaPlayer()
                abandonAudioFocus()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun requestAudioFocus() {
        try {
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(audioAttributes)
                    .setOnAudioFocusChangeListener { /* maintain focus */ }
                    .build()
                audioFocusRequest = request
                audioManager?.requestAudioFocus(request)
            } else {
                @Suppress("DEPRECATION")
                audioManager?.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting audio focus", e)
        }
    }

    private fun abandonAudioFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager?.abandonAudioFocus(null)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error abandoning audio focus", e)
        }
    }

    private fun ensureAudibleVolume() {
        try {
            val am = audioManager ?: return
            // Ensure both Media (STREAM_MUSIC) and Alarm streams are audible
            val maxMediaVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val currentMediaVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (currentMediaVol < (maxMediaVol * 0.5f).toInt()) {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, (maxMediaVol * 0.8f).toInt().coerceAtLeast(1), 0)
            }

            val maxAlarmVol = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val currentAlarmVol = am.getStreamVolume(AudioManager.STREAM_ALARM)
            if (currentAlarmVol < (maxAlarmVol * 0.5f).toInt()) {
                am.setStreamVolume(AudioManager.STREAM_ALARM, (maxAlarmVol * 0.8f).toInt().coerceAtLeast(1), 0)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to adjust stream volume", e)
        }
    }

    private fun postStickyNotification(prayerName: String, notificationMode: String) {
        try {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val notification = buildNotification(prayerName, notificationMode)
            notificationManager?.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            Log.w(TAG, "Error posting sticky notification", e)
        }
    }

    private fun playAzan(url: String?, prayerName: String) {
        releaseMediaPlayer()
        ensureAudibleVolume()
        startVibration(isBeep = false)

        val targetUrl = url?.ifBlank { "https://www.islamcan.com/audio/adhan/azan1.mp3" }
            ?: "https://www.islamcan.com/audio/adhan/azan1.mp3"

        var isPrepared = false
        val handler = Handler(Looper.getMainLooper())
        val timeoutRunnable = Runnable {
            if (!isPrepared) {
                Log.w(TAG, "Azan remote stream timed out, playing fallback alarm sound")
                releaseMediaPlayer()
                playFallbackAlarmSound(prayerName)
            }
        }

        try {
            mediaPlayer = MediaPlayer().apply {
                setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setVolume(1.0f, 1.0f)
                setDataSource(this@AzanService, Uri.parse(targetUrl))

                setOnPreparedListener { mp ->
                    isPrepared = true
                    handler.removeCallbacks(timeoutRunnable)
                    try {
                        mp.start()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error starting prepared remote Azan", e)
                        playFallbackAlarmSound(prayerName)
                    }
                }
                setOnCompletionListener {
                    Log.d(TAG, "Remote Azan playback finished")
                    stopVibration()
                    postStickyNotification(prayerName, "ATHAN")
                    stopForeground(STOP_FOREGROUND_DETACH)
                    stopSelf()
                }
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "Remote MediaPlayer error ($what, $extra)")
                    handler.removeCallbacks(timeoutRunnable)
                    playFallbackAlarmSound(prayerName)
                    true
                }

                handler.postDelayed(timeoutRunnable, 12000L)
                prepareAsync()
            }
            return
        } catch (e: Exception) {
            Log.e(TAG, "Exception initializing remote MediaPlayer, falling back", e)
            handler.removeCallbacks(timeoutRunnable)
            playFallbackAlarmSound(prayerName)
        }
    }

    private fun playFallbackAlarmSound(prayerName: String) {
        releaseMediaPlayer()
        ensureAudibleVolume()
        try {
            val defaultAlarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

            if (defaultAlarmUri != null) {
                mediaPlayer = MediaPlayer().apply {
                    setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setVolume(1.0f, 1.0f)
                    setDataSource(this@AzanService, defaultAlarmUri)
                    setOnPreparedListener { it.start() }
                    setOnCompletionListener {
                        stopVibration()
                        postStickyNotification(prayerName, "ATHAN")
                        stopForeground(STOP_FOREGROUND_DETACH)
                        stopSelf()
                    }
                    setOnErrorListener { _, _, _ ->
                        playToneFallback(prayerName)
                        true
                    }
                    prepareAsync()
                }
            } else {
                playToneFallback(prayerName)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fallback alarm playback failed, using tone generator", e)
            playToneFallback(prayerName)
        }
    }

    private fun playToneFallback(prayerName: String) {
        releaseMediaPlayer()
        try {
            val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            if (ringtoneUri != null) {
                val ringtone = RingtoneManager.getRingtone(applicationContext, ringtoneUri)
                if (ringtone != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        ringtone.audioAttributes = AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    }
                    ringtone.play()
                    Handler(Looper.getMainLooper()).postDelayed({
                        try { if (ringtone.isPlaying) ringtone.stop() } catch (_: Exception) {}
                        stopVibration()
                        postStickyNotification(prayerName, "ATHAN")
                        stopForeground(STOP_FOREGROUND_DETACH)
                        stopSelf()
                    }, 6000L)
                    return
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Ringtone fallback failed", e)
        }

        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 3000)
            Handler(Looper.getMainLooper()).postDelayed({
                try { toneGen.release() } catch (_: Exception) {}
                stopVibration()
                postStickyNotification(prayerName, "ATHAN")
                stopForeground(STOP_FOREGROUND_DETACH)
                stopSelf()
            }, 3500L)
        } catch (e: Exception) {
            Log.e(TAG, "Tone fallback failed", e)
            stopVibration()
            postStickyNotification(prayerName, "ATHAN")
            stopForeground(STOP_FOREGROUND_DETACH)
            stopSelf()
        }
    }

    private fun playBeepSound(prayerName: String) {
        releaseMediaPlayer()
        ensureAudibleVolume()
        startVibration(isBeep = true)

        Log.d(TAG, "Executing playBeepSound() for $prayerName")

        val finishAndPost = {
            stopVibration()
            postStickyNotification(prayerName, "BEEP")
            stopForeground(STOP_FOREGROUND_DETACH)
            stopSelf()
        }

        // Step 1: Attempt to play short system notification sound via RingtoneManager
        try {
            val notificationUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

            if (notificationUri != null) {
                val ringtone = RingtoneManager.getRingtone(applicationContext, notificationUri)
                if (ringtone != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        ringtone.audioAttributes = AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    }
                    ringtone.play()

                    Handler(Looper.getMainLooper()).postDelayed({
                        try { if (ringtone.isPlaying) ringtone.stop() } catch (_: Exception) {}
                        finishAndPost()
                    }, 1200L)
                    return
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Ringtone player failed for beep sound, falling back to tone generator", e)
        }

        // Step 2: Fallback - 1 single short tone beep (300ms)
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            toneGen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 300)
            Handler(Looper.getMainLooper()).postDelayed({
                try { toneGen.release() } catch (_: Exception) {}
                finishAndPost()
            }, 1200L)
        } catch (e: Exception) {
            Log.e(TAG, "ToneGenerator failed for beep sound", e)
            finishAndPost()
        }
    }

    private fun releaseMediaPlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
    }

    private fun buildNotification(prayerName: String, notificationMode: String): Notification {
        val stopIntent = Intent(this, AzanService::class.java).apply {
            action = ACTION_STOP_AZAN
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val mainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val mainPendingIntent = PendingIntent.getActivity(
            this, 0, mainIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isMute = notificationMode.equals("MUTE", ignoreCase = true)
        val isBeep = notificationMode.equals("BEEP", ignoreCase = true)

        val title = when {
            isMute -> "Prayer Time: $prayerName"
            isBeep -> "Prayer Time: $prayerName"
            else -> "Azan: $prayerName"
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText("Time for $prayerName prayer")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(mainPendingIntent)

        if (isMute) {
            builder.setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
        } else if (isBeep) {
            builder.setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_EVENT)
                .setVibrate(longArrayOf(0, 300, 150, 300))
        } else { // ATHAN
            builder.setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setOngoing(true)
                .setFullScreenIntent(mainPendingIntent, true)
                .setVibrate(VIBRATION_PATTERN)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Azan", stopPendingIntent)
        }

        return builder.build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        stopVibration()
        releaseMediaPlayer()
        abandonAudioFocus()
    }
}

