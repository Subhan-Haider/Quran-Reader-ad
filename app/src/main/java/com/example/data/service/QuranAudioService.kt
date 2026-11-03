package tech.subhan.data.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import tech.subhan.MainActivity
import tech.subhan.data.database.QuranDatabase
import tech.subhan.data.repository.QuranRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class QuranAudioService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val repository: QuranRepository by lazy {
        val database = QuranDatabase.getDatabase(applicationContext)
        QuranRepository(
            surahDao = database.surahDao(),
            ayahDao = database.ayahDao(),
            bookmarkDao = database.bookmarkDao(),
            readingHistoryDao = database.readingHistoryDao(),
            reflectionNoteDao = database.reflectionNoteDao(),
            memorizationDao = database.memorizationDao(),
            dailyGoalDao = database.dailyGoalDao()
        )
    }

    companion object {
        const val CHANNEL_ID = "quran_audio_playback_channel"
        const val NOTIFICATION_ID = 2026

        const val ACTION_PLAY = "tech.subhan.action.PLAY"
        const val ACTION_PAUSE = "tech.subhan.action.PAUSE"
        const val ACTION_PREV = "tech.subhan.action.PREV"
        const val ACTION_NEXT = "tech.subhan.action.NEXT"
        const val ACTION_STOP = "tech.subhan.action.STOP"
        const val ACTION_START_NEW_SURAH = "tech.subhan.action.START_NEW_SURAH"
        const val ACTION_SEEK_AYAH = "tech.subhan.action.SEEK_AYAH"
        const val ACTION_SET_SPEED = "tech.subhan.action.SET_SPEED"
        const val ACTION_SET_RECITER = "tech.subhan.action.SET_RECITER"

        const val EXTRA_SURAH_NUMBER = "extra_surah_number"
        const val EXTRA_SURAH_NAME = "extra_surah_name"
        const val EXTRA_SURAH_ENGLISH_NAME = "extra_surah_english_name"
        const val EXTRA_TOTAL_AYAHS = "extra_total_ayahs"
        const val EXTRA_AYAH_INDEX = "extra_ayah_index"
        const val EXTRA_RECITER = "extra_reciter"
        const val EXTRA_SPEED = "extra_speed"

        // Static states for UI binding
        private val _isPlaying = MutableStateFlow(false)
        val isPlaying = _isPlaying.asStateFlow()

        private val _currentSurahNumber = MutableStateFlow<Int?>(null)
        val currentSurahNumber = _currentSurahNumber.asStateFlow()

        private val _currentSurahName = MutableStateFlow<String?>(null)
        val currentSurahName = _currentSurahName.asStateFlow()

        private val _currentSurahEnglishName = MutableStateFlow<String?>(null)
        val currentSurahEnglishName = _currentSurahEnglishName.asStateFlow()

        private val _currentAyahIndex = MutableStateFlow(0) // 0-based
        val currentAyahIndex = _currentAyahIndex.asStateFlow()

        private val _totalAyahs = MutableStateFlow(0)
        val totalAyahs = _totalAyahs.asStateFlow()

        private val _reciter = MutableStateFlow("Sheikh Mishary Alafasy")
        val reciter = _reciter.asStateFlow()

        private val _playbackSpeed = MutableStateFlow(1.0f)
        val playbackSpeed = _playbackSpeed.asStateFlow()

        // Helper methods to start/control service from viewModel/UI
        fun startNewSurah(
            context: Context,
            surahNumber: Int,
            surahName: String,
            surahEnglishName: String,
            totalAyahs: Int,
            initialAyahIndex: Int,
            reciter: String,
            speed: Float
        ) {
            val intent = Intent(context, QuranAudioService::class.java).apply {
                action = ACTION_START_NEW_SURAH
                putExtra(EXTRA_SURAH_NUMBER, surahNumber)
                putExtra(EXTRA_SURAH_NAME, surahName)
                putExtra(EXTRA_SURAH_ENGLISH_NAME, surahEnglishName)
                putExtra(EXTRA_TOTAL_AYAHS, totalAyahs)
                putExtra(EXTRA_AYAH_INDEX, initialAyahIndex)
                putExtra(EXTRA_RECITER, reciter)
                putExtra(EXTRA_SPEED, speed)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun play(context: Context) {
            val intent = Intent(context, QuranAudioService::class.java).apply { action = ACTION_PLAY }
            context.startService(intent)
        }

        fun pause(context: Context) {
            val intent = Intent(context, QuranAudioService::class.java).apply { action = ACTION_PAUSE }
            context.startService(intent)
        }

        fun next(context: Context) {
            val intent = Intent(context, QuranAudioService::class.java).apply { action = ACTION_NEXT }
            context.startService(intent)
        }

        fun previous(context: Context) {
            val intent = Intent(context, QuranAudioService::class.java).apply { action = ACTION_PREV }
            context.startService(intent)
        }

        fun seek(context: Context, ayahIndex: Int) {
            val intent = Intent(context, QuranAudioService::class.java).apply {
                action = ACTION_SEEK_AYAH
                putExtra(EXTRA_AYAH_INDEX, ayahIndex)
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, QuranAudioService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }

        fun setSpeed(context: Context, speed: Float) {
            val intent = Intent(context, QuranAudioService::class.java).apply {
                action = ACTION_SET_SPEED
                putExtra(EXTRA_SPEED, speed)
            }
            context.startService(intent)
        }

        fun setReciter(context: Context, reciterName: String) {
            val intent = Intent(context, QuranAudioService::class.java).apply {
                action = ACTION_SET_RECITER
                putExtra(EXTRA_RECITER, reciterName)
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent != null) {
            when (intent.action) {
                ACTION_START_NEW_SURAH -> {
                    _currentSurahNumber.value = intent.getIntExtra(EXTRA_SURAH_NUMBER, 1)
                    _currentSurahName.value = intent.getStringExtra(EXTRA_SURAH_NAME) ?: "Surah"
                    _currentSurahEnglishName.value = intent.getStringExtra(EXTRA_SURAH_ENGLISH_NAME) ?: ""
                    _totalAyahs.value = intent.getIntExtra(EXTRA_TOTAL_AYAHS, 7)
                    _currentAyahIndex.value = intent.getIntExtra(EXTRA_AYAH_INDEX, 0)
                    _reciter.value = intent.getStringExtra(EXTRA_RECITER) ?: "Sheikh Mishary Alafasy"
                    _playbackSpeed.value = intent.getFloatExtra(EXTRA_SPEED, 1.0f)
                    _isPlaying.value = true
                    playCurrentAyah()
                }
                ACTION_PLAY -> {
                    if (mediaPlayer != null) {
                        resumeMediaPlayer()
                    } else {
                        playCurrentAyah()
                    }
                }
                ACTION_PAUSE -> {
                    pauseMediaPlayer()
                }
                ACTION_PREV -> {
                    if (_currentAyahIndex.value > 0) {
                        _currentAyahIndex.value -= 1
                        playCurrentAyah()
                    }
                }
                ACTION_NEXT -> {
                    if (_currentAyahIndex.value < _totalAyahs.value - 1) {
                        _currentAyahIndex.value += 1
                        playCurrentAyah()
                    } else {
                        stopServiceAndPlayback()
                    }
                }
                ACTION_SEEK_AYAH -> {
                    val targetIndex = intent.getIntExtra(EXTRA_AYAH_INDEX, 0)
                    if (targetIndex >= 0 && targetIndex < _totalAyahs.value) {
                        _currentAyahIndex.value = targetIndex
                        playCurrentAyah()
                    }
                }
                ACTION_SET_SPEED -> {
                    val speed = intent.getFloatExtra(EXTRA_SPEED, 1.0f)
                    _playbackSpeed.value = speed
                    applySpeed(speed)
                }
                ACTION_SET_RECITER -> {
                    val reciterName = intent.getStringExtra(EXTRA_RECITER) ?: "Sheikh Mishary Alafasy"
                    _reciter.value = reciterName
                    if (_isPlaying.value) {
                        playCurrentAyah()
                    }
                }
                ACTION_STOP -> {
                    stopServiceAndPlayback()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun playCurrentAyah() {
        val surahNo = _currentSurahNumber.value ?: return
        val ayahNo = _currentAyahIndex.value + 1

        val folder = when (_reciter.value) {
            "Sheikh Mishary Alafasy" -> "Alafasy_128kbps"
            "Sheikh Abdul Rahman Al-Sudais" -> "Abdurrahmaan_As-Sudais_192kbps"
            "Sheikh Saad Al-Ghamdi" -> "Ghamadi_40kbps"
            else -> "Alafasy_128kbps"
        }
        val formattedSurah = String.format("%03d", surahNo)
        val formattedAyah = String.format("%03d", ayahNo)
        val url = "https://everyayah.com/data/$folder/$formattedSurah$formattedAyah.mp3"

        _isPlaying.value = true
        startForegroundWithNotification()

        serviceScope.launch {
            try {
                // Save progress in the database
                repository.saveReadingPosition(surahNo, ayahNo, _currentSurahEnglishName.value ?: "Quran")
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { mp ->
                    if (_isPlaying.value) {
                        applySpeed(_playbackSpeed.value)
                        mp.start()
                    }
                }
                setOnCompletionListener {
                    if (_currentAyahIndex.value < _totalAyahs.value - 1) {
                        _currentAyahIndex.value += 1
                        playCurrentAyah()
                    } else {
                        stopServiceAndPlayback()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    // Auto advance fallback on error after a short delay
                    serviceScope.launch {
                        delay(2000)
                        if (_isPlaying.value) {
                            if (_currentAyahIndex.value < _totalAyahs.value - 1) {
                                _currentAyahIndex.value += 1
                                playCurrentAyah()
                            } else {
                                stopServiceAndPlayback()
                            }
                        }
                    }
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Try to advance on exception
            serviceScope.launch {
                delay(2000)
                if (_currentAyahIndex.value < _totalAyahs.value - 1) {
                    _currentAyahIndex.value += 1
                    playCurrentAyah()
                }
            }
        }
    }

    private fun pauseMediaPlayer() {
        _isPlaying.value = false
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        startForegroundWithNotification() // Update notification button to show Play
    }

    private fun resumeMediaPlayer() {
        _isPlaying.value = true
        try {
            applySpeed(_playbackSpeed.value)
            mediaPlayer?.start()
        } catch (e: Exception) {
            playCurrentAyah()
            return
        }
        startForegroundWithNotification() // Update notification button to show Pause
    }

    private fun applySpeed(speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                mediaPlayer?.let { mp ->
                    mp.playbackParams = mp.playbackParams.setSpeed(speed)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun stopServiceAndPlayback() {
        _isPlaying.value = false
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        mediaPlayer = null
        stopForeground(true)
        stopSelf()
    }

    private fun startForegroundWithNotification() {
        val notification = buildNotification()
        startForeground(NOTIFICATION_ID, notification)
    }

    private fun buildNotification(): Notification {
        val title = _currentSurahName.value ?: "Quran Recitation"
        val subtitle = "Ayah ${_currentAyahIndex.value + 1} of ${_totalAyahs.value} • ${_reciter.value}"

        // Intent to open MainActivity when clicking notification
        val mainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val mainPendingIntent = PendingIntent.getActivity(
            this,
            0,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Control PendingIntents
        val prevPendingIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, QuranAudioService::class.java).apply { action = ACTION_PREV },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseAction = if (_isPlaying.value) ACTION_PAUSE else ACTION_PLAY
        val playPausePendingIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, QuranAudioService::class.java).apply { action = playPauseAction },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nextPendingIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, QuranAudioService::class.java).apply { action = ACTION_NEXT },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPendingIntent = PendingIntent.getService(
            this,
            4,
            Intent(this, QuranAudioService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseIcon = if (_isPlaying.value) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val playPauseText = if (_isPlaying.value) "Pause" else "Play"

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(mainPendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(_isPlaying.value)
            .addAction(android.R.drawable.ic_media_previous, "Previous", prevPendingIntent)
            .addAction(playPauseIcon, playPauseText, playPausePendingIntent)
            .addAction(android.R.drawable.ic_media_next, "Next", nextPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Close", stopPendingIntent)
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setShowActionsInCompactView(0, 1, 2)
            )

        return builder.build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Quran Background Recitation",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notification with player controls for background recitation playback."
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        _isPlaying.value = false
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        mediaPlayer = null
    }
}
