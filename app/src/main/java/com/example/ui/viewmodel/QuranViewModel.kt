package tech.subhan.ui.viewmodel

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import java.util.Locale
import java.util.Calendar
import java.util.TimeZone
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import tech.subhan.data.database.QuranDatabase
import tech.subhan.data.model.*
import android.location.Geocoder
import android.location.Address
import com.android.billingclient.api.ProductDetails
import tech.subhan.data.billing.BillingManager
import tech.subhan.data.prayer.AzanSchedulingManager
import tech.subhan.data.prayer.PrayerTimeCalculator
import tech.subhan.data.repository.QuranRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class QuranViewModel(
    application: Application,
    private val repository: QuranRepository
) : AndroidViewModel(application) {

    private var azanMediaPlayer: MediaPlayer? = null
    private var flashcardMediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var fallbackJob: Job? = null

    private val attributionContext: Context by lazy {
        val context = getApplication<Application>()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            context.createAttributionContext("quran_reader")
        } else {
            context
        }
    }

    // --- Prayer Times State ---
    private val prefs: SharedPreferences by lazy {
        getApplication<Application>().getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)
    }
    private val azanSchedulingManager = AzanSchedulingManager(application)
    private val billingManager = BillingManager(application)

    val isPremium = billingManager.isPremium
    val premiumProducts = billingManager.productDetails
    val billingError = billingManager.billingError
    val isBillingConnecting = billingManager.isConnecting

    fun retryBilling() {
        billingManager.retry()
    }

    private val _latitude = MutableStateFlow(prefs.getFloat("latitude", 21.4225f).toDouble())
    val latitude = _latitude.asStateFlow()

    private val _longitude = MutableStateFlow(prefs.getFloat("longitude", 39.8262f).toDouble())
    val longitude = _longitude.asStateFlow()

    private val _locationName = MutableStateFlow(prefs.getString("location_name", "Mecca, Saudi Arabia") ?: "Mecca, Saudi Arabia")
    val locationName = _locationName.asStateFlow()

    private val _calculationMethod = MutableStateFlow(
        try {
            PrayerTimeCalculator.CalculationMethod.valueOf(
                prefs.getString("calc_method", PrayerTimeCalculator.CalculationMethod.MWL.name) ?: PrayerTimeCalculator.CalculationMethod.MWL.name
            )
        } catch (e: Exception) {
            PrayerTimeCalculator.CalculationMethod.MWL
        }
    )
    val calculationMethod = _calculationMethod.asStateFlow()

    private val _asrJuristic = MutableStateFlow(
        try {
            PrayerTimeCalculator.AsrJuristic.valueOf(
                prefs.getString("asr_juristic", PrayerTimeCalculator.AsrJuristic.STANDARD.name) ?: PrayerTimeCalculator.AsrJuristic.STANDARD.name
            )
        } catch (e: Exception) {
            PrayerTimeCalculator.AsrJuristic.STANDARD
        }
    )
    val asrJuristic = _asrJuristic.asStateFlow()

    private val _prayerTimes = MutableStateFlow(calculateCurrentPrayerTimes())
    val prayerTimes = _prayerTimes.asStateFlow()

    private val _nextPrayerName = MutableStateFlow("")
    val nextPrayerName = _nextPrayerName.asStateFlow()

    private val _nextPrayerRemaining = MutableStateFlow("")
    val nextPrayerRemaining = _nextPrayerRemaining.asStateFlow()

    private val _isAzanPlaying = MutableStateFlow(false)
    val isAzanPlaying = _isAzanPlaying.asStateFlow()

    private val _selectedAzanUrl = MutableStateFlow(
        prefs.getString("selected_azan_url", "https://www.islamcan.com/audio/adhan/azan1.mp3") ?: "https://www.islamcan.com/audio/adhan/azan1.mp3"
    )
    val selectedAzanUrl = _selectedAzanUrl.asStateFlow()

    enum class NotificationMode {
        ATHAN,
        BEEP,
        MUTE
    }

    private val _prayerNotificationModes = MutableStateFlow<Map<String, NotificationMode>>(emptyMap())
    val prayerNotificationModes = _prayerNotificationModes.asStateFlow()

    private val _azanNotificationEnabled = MutableStateFlow(prefs.getBoolean("azan_notification_enabled", true))
    val azanNotificationEnabled = _azanNotificationEnabled.asStateFlow()

    private val _use24HourFormat = MutableStateFlow(prefs.getBoolean("use_24_hour_format", false))
    val use24HourFormat = _use24HourFormat.asStateFlow()

    private val _hasPromptedNotifications = MutableStateFlow(prefs.getBoolean("has_prompted_notifications", false))
    val hasPromptedNotifications = _hasPromptedNotifications.asStateFlow()

    private val _hasPromptedLocation = MutableStateFlow(prefs.getBoolean("has_prompted_location", false))
    val hasPromptedLocation = _hasPromptedLocation.asStateFlow()

    private val _isGeocoding = MutableStateFlow(false)
    val isGeocoding = _isGeocoding.asStateFlow()

    private val _geocodingError = MutableStateFlow<String?>(null)
    val geocodingError = _geocodingError.asStateFlow()

    private fun calculateCurrentPrayerTimes(): PrayerTimeCalculator.PrayerTimes {
        val lat = _latitude.value
        val lng = _longitude.value
        val method = _calculationMethod.value
        val juristic = _asrJuristic.value
        
        val calendar = Calendar.getInstance()
        val tz = calendar.timeZone
        val deviceOffsetHours = (tz.rawOffset + if (tz.inDaylightTime(calendar.time)) tz.dstSavings else 0).toDouble() / 3600000.0
        
        // Approximate timezone offset from longitude (15 degrees longitude per hour)
        val approxOffsetHours = kotlin.math.round(lng / 15.0)
        
        // Use device offset for GPS / local detection or locations within ~1.5 hours of device timezone
        val finalOffset = if (_locationName.value.contains("GPS", ignoreCase = true) || _locationName.value.contains("Detected", ignoreCase = true)) {
            deviceOffsetHours
        } else {
            if (kotlin.math.abs(approxOffsetHours - deviceOffsetHours) <= 1.5) {
                deviceOffsetHours
            } else {
                approxOffsetHours
            }
        }
        
        val times = PrayerTimeCalculator.calculateTimes(
            latitude = lat,
            longitude = lng,
            timezoneOffset = finalOffset,
            calendar = calendar,
            method = method,
            asrJuristic = juristic
        )

        val isDevCustomEnabled = prefs.getBoolean("dev_custom_times_enabled", false)
        val finalTimes = if (isDevCustomEnabled) {
            val f = prefs.getString("dev_custom_fajr", null) ?: times.fajr
            val d = prefs.getString("dev_custom_dhuhr", null) ?: times.dhuhr
            val a = prefs.getString("dev_custom_asr", null) ?: times.asr
            val m = prefs.getString("dev_custom_maghrib", null) ?: times.maghrib
            val i = prefs.getString("dev_custom_isha", null) ?: times.isha
            times.copy(fajr = f, dhuhr = d, asr = a, maghrib = m, isha = i)
        } else {
            times
        }
        
        // Schedule next azan based on new calculation
        scheduleNextAzan()
        
        return finalTimes
    }

    private fun scheduleNextAzan() {
        azanSchedulingManager.scheduleNextPrayer()
    }

    private fun updateNextPrayerCountdown() {
        val times = _prayerTimes.value
        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        val currentMinute = calendar.get(Calendar.MINUTE)
        val currentSeconds = calendar.get(Calendar.SECOND)
        
        val currentMinutesToday = currentHour * 60 + currentMinute
        
        fun parseTimeToMinutes(timeStr: String): Int {
            val parts = timeStr.split(":")
            if (parts.size < 2) return 0
            val h = parts[0].toIntOrNull() ?: 0
            val m = parts[1].toIntOrNull() ?: 0
            return h * 60 + m
        }
        
        val fMin = parseTimeToMinutes(times.fajr)
        val sMin = parseTimeToMinutes(times.sunrise)
        val dMin = parseTimeToMinutes(times.dhuhr)
        val aMin = parseTimeToMinutes(times.asr)
        val mMin = parseTimeToMinutes(times.maghrib)
        val iMin = parseTimeToMinutes(times.isha)
        
        var nextName = "Fajr"
        var nextMinutes = fMin
        var isTomorrow = false
        
        if (currentMinutesToday < fMin) {
            nextName = "Fajr"
            nextMinutes = fMin
        } else if (currentMinutesToday < sMin) {
            nextName = "Sunrise"
            nextMinutes = sMin
        } else if (currentMinutesToday < dMin) {
            nextName = "Dhuhr"
            nextMinutes = dMin
        } else if (currentMinutesToday < aMin) {
            nextName = "Asr"
            nextMinutes = aMin
        } else if (currentMinutesToday < mMin) {
            nextName = "Maghrib"
            nextMinutes = mMin
        } else if (currentMinutesToday < iMin) {
            nextName = "Isha"
            nextMinutes = iMin
        } else {
            nextName = "Fajr"
            nextMinutes = fMin
            isTomorrow = true
        }
        
        var diffMinutes = if (isTomorrow) {
            (24 * 60 - currentMinutesToday) + nextMinutes
        } else {
            nextMinutes - currentMinutesToday
        }
        
        val remainingSec = 60 - currentSeconds
        val totalSec = (diffMinutes - 1) * 60 + remainingSec
        
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        
        _nextPrayerName.value = nextName
        _nextPrayerRemaining.value = String.format("%02dh %02dm %02ds", h, m, s)
    }

    fun updateLocation(lat: Double, lng: Double, name: String) {
        _latitude.value = lat
        _longitude.value = lng
        _locationName.value = name
        
        prefs.edit().apply {
            putFloat("latitude", lat.toFloat())
            putFloat("longitude", lng.toFloat())
            putString("location_name", name)
            apply()
        }
        
        _prayerTimes.value = calculateCurrentPrayerTimes()
        updateNextPrayerCountdown()
    }

    fun updateCalculationMethod(method: PrayerTimeCalculator.CalculationMethod) {
        _calculationMethod.value = method
        prefs.edit().putString("calc_method", method.name).apply()
        _prayerTimes.value = calculateCurrentPrayerTimes()
        updateNextPrayerCountdown()
    }

    fun updateAsrJuristic(juristic: PrayerTimeCalculator.AsrJuristic) {
        _asrJuristic.value = juristic
        prefs.edit().putString("asr_juristic", juristic.name).apply()
        _prayerTimes.value = calculateCurrentPrayerTimes()
        updateNextPrayerCountdown()
    }

    fun updateSelectedAzan(url: String) {
        _selectedAzanUrl.value = url
        prefs.edit().putString("selected_azan_url", url).apply()
        if (_isAzanPlaying.value) {
            stopAzan()
            playAzan()
        }
        scheduleNextAzan()
    }

    fun toggleAzanNotification(enabled: Boolean) {
        _azanNotificationEnabled.value = enabled
        prefs.edit().putBoolean("azan_notification_enabled", enabled).apply()
        scheduleNextAzan()
    }

    fun setUse24HourFormat(use24Hour: Boolean) {
        _use24HourFormat.value = use24Hour
        prefs.edit().putBoolean("use_24_hour_format", use24Hour).apply()
    }

    fun setHasPromptedNotifications(prompted: Boolean) {
        _hasPromptedNotifications.value = prompted
        prefs.edit().putBoolean("has_prompted_notifications", prompted).apply()
    }

    fun setHasPromptedLocation(prompted: Boolean) {
        _hasPromptedLocation.value = prompted
        prefs.edit().putBoolean("has_prompted_location", prompted).apply()
    }

    val devCustomTimesEnabled = MutableStateFlow(prefs.getBoolean("dev_custom_times_enabled", false))

    fun setDevCustomTimesEnabled(enabled: Boolean) {
        devCustomTimesEnabled.value = enabled
        prefs.edit().putBoolean("dev_custom_times_enabled", enabled).apply()
        _prayerTimes.value = calculateCurrentPrayerTimes()
    }

    fun setCustomPrayerTime(prayerName: String, timeStr: String) {
        prefs.edit().putString("dev_custom_${prayerName.lowercase()}", timeStr).apply()
        if (devCustomTimesEnabled.value) {
            _prayerTimes.value = calculateCurrentPrayerTimes()
        }
    }

    fun scheduleTestAzanAlarm(delaySeconds: Int, prayerName: String = "Dhuhr", mode: String = "ATHAN") {
        azanSchedulingManager.scheduleTestAlarm(delaySeconds, prayerName, mode)
    }

    fun cycleNotificationMode(prayerName: String) {
        val currentModes = _prayerNotificationModes.value.toMutableMap()
        val currentMode = currentModes[prayerName] ?: NotificationMode.ATHAN
        val nextMode = when (currentMode) {
            NotificationMode.ATHAN -> NotificationMode.BEEP
            NotificationMode.BEEP -> NotificationMode.MUTE
            NotificationMode.MUTE -> NotificationMode.ATHAN
        }
        currentModes[prayerName] = nextMode
        _prayerNotificationModes.value = currentModes
        prefs.edit().putString("notification_mode_$prayerName", nextMode.name).apply()

        // Reschedule next prayer alarm to apply the updated notification mode immediately
        scheduleNextAzan()

        // Physical feedback: play a short beep if they selected Beep!
        if (nextMode == NotificationMode.BEEP) {
            try {
                val toneGen = android.media.ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION, 100)
                toneGen.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 150)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun playAzan() {
        stopRecitation()
        viewModelScope.launch(Dispatchers.Main) {
            try {
                azanMediaPlayer?.release()
                val url = _selectedAzanUrl.value
                val context = getApplication<Application>()

                azanMediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )

                    var loadedFromRaw = false
                    if (url.isBlank() || url.contains("azan1.mp3")) {
                        try {
                            val afd = context.resources.openRawResourceFd(tech.subhan.R.raw.azan)
                            if (afd != null) {
                                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                afd.close()
                                loadedFromRaw = true
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }

                    if (!loadedFromRaw) {
                        try {
                            setDataSource(url)
                        } catch (e: Exception) {
                            val afd = context.resources.openRawResourceFd(tech.subhan.R.raw.azan)
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            afd.close()
                        }
                    }

                    setOnPreparedListener {
                        it.start()
                        _isAzanPlaying.value = true
                    }
                    setOnCompletionListener {
                        _isAzanPlaying.value = false
                    }
                    setOnErrorListener { mp, what, extra ->
                        _isAzanPlaying.value = false
                        mp.release()
                        if (azanMediaPlayer == mp) {
                            azanMediaPlayer = null
                        }
                        true
                    }
                    prepareAsync()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _isAzanPlaying.value = false
            }
        }
    }

    fun stopAzan() {
        azanMediaPlayer?.let {
            if (it.isPlaying) {
                it.stop()
            }
            it.release()
        }
        azanMediaPlayer = null
        _isAzanPlaying.value = false
    }

    fun reverseGeocodeAndSetLocation(lat: Double, lng: Double) {
        _isGeocoding.value = true
        _geocodingError.value = null
        viewModelScope.launch(Dispatchers.IO) {
            var locationNameResolved = "Detected Location"
            try {
                val geocoder = android.location.Geocoder(getApplication<Application>(), Locale.getDefault())
                val addresses = geocoder.getFromLocation(lat, lng, 1)
                if (!addresses.isNullOrEmpty()) {
                    val address = addresses[0]
                    val city = address.locality ?: address.subAdminArea ?: address.adminArea ?: ""
                    val country = address.countryName ?: ""
                    locationNameResolved = if (city.isNotEmpty() && country.isNotEmpty()) {
                        "$city, $country"
                    } else if (city.isNotEmpty()) {
                        city
                    } else if (country.isNotEmpty()) {
                        country
                    } else {
                        "Detected Location"
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            viewModelScope.launch(Dispatchers.Main) {
                updateLocation(lat, lng, locationNameResolved)
                _isGeocoding.value = false
            }
        }
    }

    fun searchLocation(query: String, onSuccess: () -> Unit = {}) {
        if (query.isBlank()) return
        _isGeocoding.value = true
        _geocodingError.value = null
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val geocoder = android.location.Geocoder(getApplication<Application>(), Locale.getDefault())
                val addresses = geocoder.getFromLocationName(query, 1)
                if (!addresses.isNullOrEmpty()) {
                    val address = addresses[0]
                    val lat = address.latitude
                    val lng = address.longitude
                    val city = address.locality ?: address.subAdminArea ?: address.adminArea ?: ""
                    val country = address.countryName ?: ""
                    val resolvedName = if (city.isNotEmpty() && country.isNotEmpty()) {
                        "$city, $country"
                    } else if (city.isNotEmpty()) {
                        city
                    } else if (country.isNotEmpty()) {
                        country
                    } else {
                        query.trim().replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                    }
                    viewModelScope.launch(Dispatchers.Main) {
                        updateLocation(lat, lng, resolvedName)
                        _isGeocoding.value = false
                        onSuccess()
                    }
                } else {
                    viewModelScope.launch(Dispatchers.Main) {
                        _geocodingError.value = "Location not found"
                        _isGeocoding.value = false
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                viewModelScope.launch(Dispatchers.Main) {
                    _geocodingError.value = "Failed to find location"
                    _isGeocoding.value = false
                }
            }
        }
    }

    fun requestLocationUpdate() {
        val context = getApplication<Application>()
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            val fusedLocationClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(attributionContext)
            _isGeocoding.value = true
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    reverseGeocodeAndSetLocation(location.latitude, location.longitude)
                } else {
                    try {
                        val locationRequest = com.google.android.gms.location.LocationRequest.Builder(
                            com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY, 1000
                        ).setMaxUpdates(1).build()
                        
                        fusedLocationClient.requestLocationUpdates(
                            locationRequest,
                            object : com.google.android.gms.location.LocationCallback() {
                                override fun onLocationResult(result: com.google.android.gms.location.LocationResult) {
                                    val loc = result.lastLocation
                                    if (loc != null) {
                                        reverseGeocodeAndSetLocation(loc.latitude, loc.longitude)
                                    } else {
                                        _isGeocoding.value = false
                                    }
                                }
                            },
                            android.os.Looper.getMainLooper()
                        )
                    } catch (e: SecurityException) {
                        e.printStackTrace()
                        _isGeocoding.value = false
                    }
                }
            }.addOnFailureListener {
                _isGeocoding.value = false
            }
        }
    }

    init {
        // Migrate legacy/dead Adhan URLs if they are currently saved in prefs
        val savedAzanUrl = _selectedAzanUrl.value
        if (savedAzanUrl.contains("quranicaudio.com")) {
            val migratedUrl = when {
                savedAzanUrl.contains("azan_madinah") -> "https://www.islamcan.com/audio/adhan/azan1.mp3"
                savedAzanUrl.contains("azan_egypt") -> "https://www.islamcan.com/audio/adhan/azan5.mp3"
                savedAzanUrl.contains("azan_alafasy") -> "https://www.islamcan.com/audio/adhan/azan4.mp3"
                else -> "https://www.islamcan.com/audio/adhan/azan1.mp3"
            }
            _selectedAzanUrl.value = migratedUrl
            prefs.edit().putString("selected_azan_url", migratedUrl).apply()
        }

        val modes = mapOf(
            "Fajr" to (prefs.getString("notification_mode_Fajr", NotificationMode.ATHAN.name)?.let {
                try { NotificationMode.valueOf(it) } catch (e: Exception) { NotificationMode.ATHAN }
            } ?: NotificationMode.ATHAN),
            "Dhuhr" to (prefs.getString("notification_mode_Dhuhr", NotificationMode.ATHAN.name)?.let {
                try { NotificationMode.valueOf(it) } catch (e: Exception) { NotificationMode.ATHAN }
            } ?: NotificationMode.ATHAN),
            "Asr" to (prefs.getString("notification_mode_Asr", NotificationMode.ATHAN.name)?.let {
                try { NotificationMode.valueOf(it) } catch (e: Exception) { NotificationMode.ATHAN }
            } ?: NotificationMode.ATHAN),
            "Maghrib" to (prefs.getString("notification_mode_Maghrib", NotificationMode.ATHAN.name)?.let {
                try { NotificationMode.valueOf(it) } catch (e: Exception) { NotificationMode.ATHAN }
            } ?: NotificationMode.ATHAN),
            "Isha" to (prefs.getString("notification_mode_Isha", NotificationMode.ATHAN.name)?.let {
                try { NotificationMode.valueOf(it) } catch (e: Exception) { NotificationMode.ATHAN }
            } ?: NotificationMode.ATHAN)
        )
        _prayerNotificationModes.value = modes

        try {
            tts = TextToSpeech(application) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // Start live prayer times countdown
        _prayerTimes.value = calculateCurrentPrayerTimes()
        viewModelScope.launch {
            while (true) {
                updateNextPrayerCountdown()
                delay(1000)
            }
        }
    }

    // --- Search & Filtering Surahs ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    val surahs: StateFlow<List<SurahEntity>> = repository.allSurahs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSurahs: StateFlow<List<SurahEntity>> = combine(surahs, _searchQuery) { list, query ->
        if (query.isBlank()) {
            list
        } else {
            list.filter {
                it.englishName.contains(query, ignoreCase = true) ||
                it.englishNameTranslation.contains(query, ignoreCase = true) ||
                it.number.toString() == query ||
                it.revelationType.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Selected Surah & Reading State ---
    private val _selectedSurah = MutableStateFlow<SurahEntity?>(null)
    val selectedSurah = _selectedSurah.asStateFlow()

    private val _isLoadingAyahs = MutableStateFlow(false)
    val isLoadingAyahs = _isLoadingAyahs.asStateFlow()

    private val _ayahsError = MutableStateFlow<String?>(null)
    val ayahsError = _ayahsError.asStateFlow()

    // Dynamically observe ayahs for the selected Surah
    val ayahs: StateFlow<List<AyahEntity>> = _selectedSurah
        .flatMapLatest { surah ->
            if (surah == null) flowOf(emptyList())
            else repository.getAyahsForSurah(surah.number)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Bookmarks State ---
    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.allBookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Reading History State ---
    val lastRead: StateFlow<ReadingHistoryEntity?> = repository.readingHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // --- Notes State ---
    val allNotes: StateFlow<List<ReflectionNoteEntity>> = repository.allNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Recitation simulated player ---
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()

    private val _currentAyahPlayingIndex = MutableStateFlow(0)
    val currentAyahPlayingIndex = _currentAyahPlayingIndex.asStateFlow()

    private val _reciterSpeed = MutableStateFlow(1.0f)
    val reciterSpeed = _reciterSpeed.asStateFlow()

    private val _selectedReciter = MutableStateFlow("Sheikh Mishary Alafasy")
    val selectedReciter = _selectedReciter.asStateFlow()

    private val _selectedTranslationCode = MutableStateFlow(prefs.getString("selected_translation_code", "en.sahih") ?: "en.sahih")
    val selectedTranslationCode = _selectedTranslationCode.asStateFlow()

    private val _hasSelectedInitialLanguage = MutableStateFlow(prefs.getBoolean("has_selected_initial_language", false))
    val hasSelectedInitialLanguage = _hasSelectedInitialLanguage.asStateFlow()

    private val _hasCompletedOnboarding = MutableStateFlow(prefs.getBoolean("has_completed_onboarding_guidelines", false))
    val hasCompletedOnboarding = _hasCompletedOnboarding.asStateFlow()

    fun setTranslationLanguage(code: String) {
        if (_selectedTranslationCode.value != code) {
            _selectedTranslationCode.value = code
            prefs.edit().putString("selected_translation_code", code).apply()
            
            viewModelScope.launch {
                repository.clearAllAyahs()
                _quranDownloadedCompletely.value = false
                prefs.edit().putBoolean("quran_downloaded_completely", false).apply()
                
                _selectedSurah.value?.let { currentSurah ->
                    selectSurah(currentSurah)
                }
            }
        }
    }

    fun setHasSelectedInitialLanguage(selected: Boolean) {
        _hasSelectedInitialLanguage.value = selected
        prefs.edit().putBoolean("has_selected_initial_language", selected).apply()
    }

    fun setHasCompletedOnboarding(completed: Boolean) {
        _hasCompletedOnboarding.value = completed
        prefs.edit().putBoolean("has_completed_onboarding_guidelines", completed).apply()
    }

    private var audioJob: Job? = null

    // --- Thematic Search State ---
    private val _thematicQuery = MutableStateFlow("")
    val thematicQuery = _thematicQuery.asStateFlow()

    val filteredThemes: StateFlow<List<ThemeTopic>> = _thematicQuery
        .map { query ->
            if (query.isBlank()) {
                ThematicData.topics
            } else {
                ThematicData.topics.filter { topic ->
                    topic.name.contains(query, ignoreCase = true) ||
                    topic.description.contains(query, ignoreCase = true) ||
                    topic.keyTerms.any { it.contains(query, ignoreCase = true) } ||
                    topic.verses.any { it.englishText.contains(query, ignoreCase = true) }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThematicData.topics)

    // --- Daily Goal State ---
    private val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
    
    val currentLocalDateString: String
        get() = sdf.format(java.util.Date())

    val currentDailyGoal: StateFlow<DailyGoalEntity?> = repository.getGoalForDate(currentLocalDateString)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val recentGoals: StateFlow<List<DailyGoalEntity>> = repository.getRecentGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Memorization System State ---
    val memorizationItems: StateFlow<List<MemorizationEntity>> = repository.allMemorizationItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memorizedCount: StateFlow<Int> = repository.memorizedCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val learningCount: StateFlow<Int> = repository.learningCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // --- Simulated Flashcard Audio Playback ---
    private val _isFlashcardPlaying = MutableStateFlow<String?>(null) // holds entity id
    val isFlashcardPlaying = _isFlashcardPlaying.asStateFlow()

    private var flashcardAudioJob: Job? = null

    init {
        // Refresh Surahs on startup
        viewModelScope.launch {
            repository.refreshSurahs()
            seedInitialGoalIfEmpty()
        }

        // Sync with QuranAudioService states for real-time background playback updates
        viewModelScope.launch {
            tech.subhan.data.service.QuranAudioService.isPlaying.collect { playing ->
                _isPlaying.value = playing
            }
        }
        viewModelScope.launch {
            tech.subhan.data.service.QuranAudioService.currentAyahIndex.collect { index ->
                _currentAyahPlayingIndex.value = index
            }
        }
        viewModelScope.launch {
            tech.subhan.data.service.QuranAudioService.reciter.collect { reciterName ->
                _selectedReciter.value = reciterName
            }
        }
        viewModelScope.launch {
            tech.subhan.data.service.QuranAudioService.playbackSpeed.collect { speed ->
                _reciterSpeed.value = speed
            }
        }
        viewModelScope.launch {
            combine(
                tech.subhan.data.service.QuranAudioService.currentSurahNumber,
                surahs
            ) { surahNum, surahList ->
                Pair(surahNum, surahList)
            }.collect { (surahNum, surahList) ->
                if (surahNum != null && surahList.isNotEmpty()) {
                    val currentSelectedNum = _selectedSurah.value?.number
                    if (currentSelectedNum != surahNum) {
                        val matchingSurah = surahList.find { it.number == surahNum }
                        if (matchingSurah != null) {
                            _selectedSurah.value = matchingSurah
                        }
                    }
                }
            }
        }
    }

    private suspend fun seedInitialGoalIfEmpty() {
        // Ensure there is a daily goal entry for today
        val today = currentLocalDateString
        repository.saveGoal(
            DailyGoalEntity(
                date = today,
                targetVersesCount = 5, // Default target
                completedVersesCount = 0
            )
        )
    }

    fun onThematicQueryChanged(query: String) {
        _thematicQuery.value = query
    }

    // Daily Goals Actions
    fun setDailyTarget(target: Int) {
        viewModelScope.launch {
            val today = currentLocalDateString
            val currentGoal = currentDailyGoal.value
            val currentCompleted = currentGoal?.completedVersesCount ?: 0
            repository.saveGoal(
                DailyGoalEntity(
                    date = today,
                    targetVersesCount = target,
                    completedVersesCount = currentCompleted,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        }
    }

    fun incrementDailyProgress(amount: Int = 1) {
        viewModelScope.launch {
            val today = currentLocalDateString
            val currentGoal = currentDailyGoal.value
            val currentTarget = currentGoal?.targetVersesCount ?: 5
            val currentCompleted = currentGoal?.completedVersesCount ?: 0
            repository.saveGoal(
                DailyGoalEntity(
                    date = today,
                    targetVersesCount = currentTarget,
                    completedVersesCount = currentCompleted + amount,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        }
    }

    // Memorization system Actions
    fun addToMemorization(ayah: AyahEntity, surahName: String) {
        viewModelScope.launch {
            val id = ayah.id
            val existing = repository.getMemorizationItem(id)
            if (existing == null) {
                repository.saveMemorizationItem(
                    MemorizationEntity(
                        id = id,
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.numberInSurah,
                        surahName = surahName,
                        boxNumber = 1,
                        nextReviewTimestamp = System.currentTimeMillis(),
                        lastReviewedTimestamp = System.currentTimeMillis(),
                        status = "learning",
                        arabicText = ayah.arabicText,
                        englishText = ayah.englishText
                    )
                )
            }
        }
    }

    fun reviewMemorizationItem(item: MemorizationEntity, remembered: Boolean) {
        viewModelScope.launch {
            val nextBox = if (remembered) (item.boxNumber + 1).coerceAtMost(5) else 1
            val daysToNextReview = when (nextBox) {
                1 -> 1
                2 -> 3
                3 -> 7
                4 -> 14
                5 -> 30
                else -> 1
            }
            
            val calendar = java.util.Calendar.getInstance()
            calendar.add(java.util.Calendar.DAY_OF_YEAR, daysToNextReview)
            
            val updated = item.copy(
                boxNumber = nextBox,
                lastReviewedTimestamp = System.currentTimeMillis(),
                nextReviewTimestamp = calendar.timeInMillis,
                status = if (nextBox == 5) "memorized" else "learning"
            )
            repository.saveMemorizationItem(updated)
            
            // Increment daily progress when reviewing/learning a verse
            incrementDailyProgress(1)
        }
    }

    fun removeMemorizationItem(id: String) {
        viewModelScope.launch {
            repository.deleteMemorizationItem(id)
        }
    }

    // Playback simulator / Real Audio Recitation for flashcards
    fun toggleFlashcardAudio(item: MemorizationEntity) {
        val id = item.id
        if (_isFlashcardPlaying.value == id) {
            stopFlashcardAudio()
        } else {
            stopFlashcardAudio()
            stopRecitation() // stop main recitation to prevent overlapping audio
            _isFlashcardPlaying.value = id
            
            val folder = when (_selectedReciter.value) {
                "Sheikh Mishary Alafasy" -> "Alafasy_128kbps"
                "Sheikh Abdul Rahman Al-Sudais" -> "Abdurrahmaan_As-Sudais_192kbps"
                "Sheikh Saad Al-Ghamdi" -> "Ghamadi_40kbps"
                else -> "Alafasy_128kbps"
            }
            val formattedSurah = String.format("%03d", item.surahNumber)
            val formattedAyah = String.format("%03d", item.ayahNumber)
            val url = "https://everyayah.com/data/$folder/$formattedSurah$formattedAyah.mp3"

            viewModelScope.launch(Dispatchers.Main) {
                try {
                    flashcardMediaPlayer?.release()
                    flashcardMediaPlayer = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .build()
                        )
                        setDataSource(url)
                        setOnPreparedListener { mp ->
                            if (_isFlashcardPlaying.value == id) {
                                mp.start()
                            }
                        }
                        setOnCompletionListener {
                            stopFlashcardAudio()
                        }
                        setOnErrorListener { _, _, _ ->
                            stopFlashcardAudio()
                            true
                        }
                        prepareAsync()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    stopFlashcardAudio()
                }
            }
        }
    }

    fun toggleFlashcardAudio(id: String, text: String) {
        if (_isFlashcardPlaying.value == id) {
            stopFlashcardAudio()
        } else {
            stopFlashcardAudio()
            _isFlashcardPlaying.value = id
            try {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "flashcard_audio_$id")
            } catch (e: Exception) {
                e.printStackTrace()
            }
            flashcardAudioJob = viewModelScope.launch {
                val duration = (text.length * 130L).coerceIn(3000L, 8000L)
                delay(duration)
                stopFlashcardAudio()
            }
        }
    }

    fun stopFlashcardAudio() {
        _isFlashcardPlaying.value = null
        try {
            flashcardMediaPlayer?.stop()
        } catch (e: Exception) {
            // ignore
        }
        try {
            flashcardMediaPlayer?.release()
            flashcardMediaPlayer = null
        } catch (e: Exception) {
            // ignore
        }
        try {
            tts?.stop()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        flashcardAudioJob?.cancel()
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun selectSurah(surah: SurahEntity) {
        _selectedSurah.value = surah
        _currentAyahPlayingIndex.value = 0
        stopRecitation()
        viewModelScope.launch {
            _isLoadingAyahs.value = true
            _ayahsError.value = null
            try {
                repository.refreshAyahsForSurah(surah.number, _selectedTranslationCode.value)
            } catch (e: Exception) {
                _ayahsError.value = "Failed to load verses: ${e.localizedMessage}"
            } finally {
                _isLoadingAyahs.value = false
            }
        }
    }

    // Bookmarks Actions
    fun toggleBookmark(ayah: AyahEntity, surahName: String) {
        viewModelScope.launch {
            val isBookmarkedCurrently = bookmarks.value.any { it.id == ayah.id }
            if (isBookmarkedCurrently) {
                repository.removeBookmark(ayah.surahNumber, ayah.numberInSurah)
            } else {
                repository.toggleBookmark(ayah.surahNumber, ayah.numberInSurah, surahName)
            }
        }
    }

    // Save reading position
    fun saveLastRead(surahNumber: Int, ayahNumber: Int, surahName: String) {
        viewModelScope.launch {
            repository.saveReadingPosition(surahNumber, ayahNumber, surahName)
        }
    }

    // Reflection Notes Actions
    fun saveNoteForAyah(ayah: AyahEntity, surahName: String, text: String) {
        viewModelScope.launch {
            repository.saveNote(ayah.surahNumber, ayah.numberInSurah, surahName, text)
        }
    }

    fun deleteNoteForAyah(ayah: AyahEntity) {
        viewModelScope.launch {
            repository.deleteNote(ayah.surahNumber, ayah.numberInSurah)
        }
    }

    fun getNoteForAyah(surahNumber: Int, ayahNumber: Int): Flow<ReflectionNoteEntity?> {
        return repository.getNoteForAyah(surahNumber, ayahNumber)
    }

    // --- Real Recitation Audio Actions (delegated to QuranAudioService) ---
    private fun playAyahAudio(index: Int) {
        val surah = _selectedSurah.value ?: return
        val ayahsList = ayahs.value
        if (ayahsList.isEmpty()) return

        tech.subhan.data.service.QuranAudioService.startNewSurah(
            getApplication(),
            surahNumber = surah.number,
            surahName = surah.englishName,
            surahEnglishName = surah.englishName,
            totalAyahs = ayahsList.size,
            initialAyahIndex = index,
            reciter = _selectedReciter.value,
            speed = _reciterSpeed.value
        )
    }

    fun toggleRecitation() {
        if (_isPlaying.value) {
            pauseRecitation()
        } else {
            resumeRecitation()
        }
    }

    private fun pauseRecitation() {
        tech.subhan.data.service.QuranAudioService.pause(getApplication())
    }

    private fun resumeRecitation() {
        if (tech.subhan.data.service.QuranAudioService.currentSurahNumber.value != null) {
            tech.subhan.data.service.QuranAudioService.play(getApplication())
        } else {
            playAyahAudio(_currentAyahPlayingIndex.value)
        }
    }

    fun stopRecitation() {
        tech.subhan.data.service.QuranAudioService.stop(getApplication())
    }

    fun selectAyahForRecitation(index: Int) {
        _currentAyahPlayingIndex.value = index
        if (_isPlaying.value) {
            tech.subhan.data.service.QuranAudioService.seek(getApplication(), index)
        } else {
            playAyahAudio(index)
        }
    }

    fun setReciterSpeed(speed: Float) {
        _reciterSpeed.value = speed
        tech.subhan.data.service.QuranAudioService.setSpeed(getApplication(), speed)
    }

    fun changeReciter(reciter: String) {
        _selectedReciter.value = reciter
        tech.subhan.data.service.QuranAudioService.setReciter(getApplication(), reciter)
    }

    fun purchasePremium(activity: Activity, productDetails: ProductDetails) {
        billingManager.launchBillingFlow(activity, productDetails)
    }

    fun restorePurchases() {
        billingManager.queryPurchases()
    }

    private val _downloadProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val downloadProgress = _downloadProgress.asStateFlow()

    private val _isDownloadingFullQuran = MutableStateFlow(false)
    val isDownloadingFullQuran = _isDownloadingFullQuran.asStateFlow()

    private val _quranDownloadedCompletely = MutableStateFlow(prefs.getBoolean("quran_downloaded_completely", false))
    val quranDownloadedCompletely = _quranDownloadedCompletely.asStateFlow()

    fun downloadFullQuran() {
        if (_isDownloadingFullQuran.value) return
        _isDownloadingFullQuran.value = true
        viewModelScope.launch {
            try {
                repository.downloadAllSurahs(_selectedTranslationCode.value) { current, total ->
                    _downloadProgress.value = Pair(current, total)
                }
                _quranDownloadedCompletely.value = true
                prefs.edit().putBoolean("quran_downloaded_completely", true).apply()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isDownloadingFullQuran.value = false
                _downloadProgress.value = null
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioJob?.cancel()
        fallbackJob?.cancel()
        try {
            azanMediaPlayer?.release()
            azanMediaPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            flashcardMediaPlayer?.release()
            flashcardMediaPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            tts?.stop()
            tts?.shutdown()
            tts = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

class QuranViewModelFactory(
    private val application: Application,
    private val repository: QuranRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(QuranViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return QuranViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

data class TranslationLanguage(
    val code: String,
    val language: String,
    val nativeName: String,
    val flagEmoji: String,
    val translator: String
)

val SUPPORTED_TRANSLATION_LANGUAGES = listOf(
    TranslationLanguage("en.sahih", "English", "English", "🇺🇸", "Sahih International"),
    TranslationLanguage("fr.hamidullah", "French", "Français", "🇫🇷", "Muhammad Hamidullah"),
    TranslationLanguage("es.cortes", "Spanish", "Español", "🇪🇸", "Julio Cortes"),
    TranslationLanguage("id.indonesian", "Indonesian", "Bahasa Indonesia", "🇮🇩", "Indonesian Ministry of Affairs"),
    TranslationLanguage("ur.jalandhry", "Urdu", "اردو", "🇵🇰", "Fateh Muhammad Jalandhry"),
    TranslationLanguage("bn.bengali", "Bengali", "বাংলা", "🇧🇩", "Muhiuddin Khan"),
    TranslationLanguage("tr.ates", "Turkish", "Türkçe", "🇹🇷", "Suleyman Ates"),
    TranslationLanguage("ru.kuliev", "Russian", "Русский", "🇷🇺", "Elmir Kuliev"),
    TranslationLanguage("de.aburida", "German", "Deutsch", "🇩🇪", "Abu Rida")
)
