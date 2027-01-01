package com.example.ui.viewmodels

import android.app.Application
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.BookmarkEntity
import com.example.data.database.DhikrSessionEntity
import com.example.data.database.CustomDhikrEntity
import com.example.data.database.FavoriteEntity
import com.example.data.database.ReadingSessionEntity
import com.example.data.database.ReadingStatsEntity
import com.example.data.models.*
import com.example.data.models.SearchResult
import com.example.data.repository.*

import com.example.sensors.CompassEngine
import com.example.sensors.LocationProvider
import com.example.sensors.QiblaEngine
import com.example.sensors.CalibrationAssistant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@kotlinx.coroutines.ExperimentalCoroutinesApi
class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app: Application = application
    val prayerPreferencesManager = com.example.data.preferences.PrayerPreferencesManager(application)
    // Phase 3.21: regional-profile proposal + explicit confirmation (additive store).
    val regionalProfileConfirmationManager =
        com.example.data.preferences.RegionalProfileConfirmationManager(application)
    // P3.6E: the application-level repository owns the only settings collector.
    val locationRepository = com.example.di.AppDependencies.locationRepository(application)

    // KMSH official prayer-time source (separate layer; does not touch the Prayer Engine).
    val kmshPreferencesManager = com.example.data.preferences.KmshPreferencesManager(application)
    val kmshPrayerRepository = com.example.data.kmsh.KmshPrayerRepository(
        application, kmshPreferencesManager, com.example.data.kmsh.KmshApiClient()
    )
    val kmshGpsCityResolver = com.example.data.kmsh.KmshGpsCityResolver(kmshPrayerRepository)
    val prayerTimeSource: kotlinx.coroutines.flow.StateFlow<com.example.data.kmsh.PrayerTimeSource> =
        kmshPreferencesManager.sourceFlow.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, com.example.data.kmsh.PrayerTimeSource.REGIONAL_CALCULATION)

    // KMSH today times (source-aware countdown support). Updated when KMSH is selected and city changes.
    private val _kmshTodayTimes = kotlinx.coroutines.flow.MutableStateFlow<com.example.data.kmsh.KmshPrayerTimes?>(null)
    val kmshTodayTimes: kotlinx.coroutines.flow.StateFlow<com.example.data.kmsh.KmshPrayerTimes?> =
        _kmshTodayTimes.asStateFlow()
    // Phase 3.21: coordinator must be initialized after locationRepository.
    private val regionalProfileCoordinator =
        com.example.data.repository.RegionalProfileConfirmationCoordinator(
            locationRepository, regionalProfileConfirmationManager
        )
    private val _regionalProposal =
        MutableStateFlow<com.example.engine.profiles.RegionalProfileProposal?>(null)
    val regionalProposal: StateFlow<com.example.engine.profiles.RegionalProfileProposal?> =
        _regionalProposal.asStateFlow()

    /** Phase 3.21: explicit acceptance (VERIFIED profiles only); never activates parameters. */
    fun acceptRegionalProposal() {
        viewModelScope.launch {
            val proposal = _regionalProposal.value ?: return@launch
            if (regionalProfileCoordinator.accept(proposal)) _regionalProposal.value = null
        }
    }

    /** Phase 3.21: dismiss the proposal, keeping the active method and all preferences. */
    fun rejectRegionalProposal() {
        viewModelScope.launch {
            val proposal = _regionalProposal.value ?: return@launch
            regionalProfileCoordinator.reject(proposal)
            _regionalProposal.value = null
        }
    }

    /** Phase 3.21: defer without accepting; the current method stays active. */
    fun deferRegionalProposal() {
        viewModelScope.launch {
            val proposal = _regionalProposal.value ?: return@launch
            regionalProfileCoordinator.defer(proposal)
            _regionalProposal.value = null
        }
    }

    val readingProgressRepository = ReadingProgressRepository(application)
    val eventsRepository = com.example.data.repository.EventsRepository(application)
    private val assetRepository = com.example.data.repository.AssetRepository(application, locationRepository)

    private val mediaSessionToken = androidx.media3.session.SessionToken(
        application,
        android.content.ComponentName(application, com.example.data.audio.QuranAudioService::class.java)
    )
    private val mediaControllerFuture = androidx.media3.session.MediaController.Builder(application, mediaSessionToken).buildAsync()
    private var mediaController: androidx.media3.common.Player? = null

    init {
        mediaControllerFuture.addListener({
            try {
                mediaController = mediaControllerFuture.get()
                android.util.Log.d("QuranAudio", "MediaController connected")
            } catch (e: Exception) {
                android.util.Log.e("QuranAudio", "MediaController connection failed", e)
            }
            mediaController?.addListener(object : androidx.media3.common.Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    android.util.Log.d("QuranAudio", "isPlaying=$isPlaying")
                    _isPlayingAudio.value = isPlaying
                }
                override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                    val title = mediaItem?.mediaMetadata?.title?.toString() ?: return
                    val parts = title.split(":")
                    if (parts.size == 2) {
                        _currentlyPlayingSurah.value = parts[0].toIntOrNull()
                        _currentlyPlayingVerse.value = parts[1].toIntOrNull()
                    }
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    android.util.Log.d("QuranAudio", "playbackState=$playbackState")
                    if (playbackState == androidx.media3.common.Player.STATE_ENDED) {
                        _isPlayingAudio.value = false
                    }
                }
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    android.util.Log.e("QuranAudio", "Player error: ${error.message}", error)
                    _isPlayingAudio.value = false
                }
            })
        }, androidx.core.content.ContextCompat.getMainExecutor(application))
    }
    val canonicalPrayerRepository = com.takvimi.shqiptaret.data.PrayerRepository(application)
    val citySelectionRepository: com.takvimi.shqiptaret.data.CitySelectionRepository = com.takvimi.shqiptaret.data.CitySelectionRepositoryImpl(application, canonicalPrayerRepository)
    val prayerRepository = canonicalPrayerRepository
    val locationState = locationRepository.locationSettings
    val initializationState = locationRepository.initializationState
    var showRegionSelector = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val appDatabase = AppDatabase.getDatabase(application)
    private val dao = appDatabase.appDao()

    // Real-time Busulla Engines & Architecture
    val qiblaPreferencesRepository = com.example.data.repository.QiblaPreferencesRepository(application)
    val selectedQiblaStyle: StateFlow<com.example.ui.screens.setup.qibla.QiblaStyle> = qiblaPreferencesRepository.selectedStyle.stateIn(viewModelScope, SharingStarted.Eagerly, com.example.ui.screens.setup.qibla.QiblaStyle.ModernMinimalist)
    val compassEngine = CompassEngine(application)
    val locationProvider = LocationProvider(application, locationRepository)
    val qiblaEngine = QiblaEngine(compassEngine, locationRepository, viewModelScope)
    val calibrationAssistant = CalibrationAssistant(compassEngine)

    // UI State variables
    val surahs: List<Surah> = assetRepository.getSurahs()
    val eventDefinitions: Map<String, EventDefinition> = assetRepository.getEventDefinitions()

    private val _selectedYearMonth = MutableStateFlow<java.time.YearMonth>(java.time.YearMonth.now())
    val selectedYearMonth: StateFlow<java.time.YearMonth> = _selectedYearMonth.asStateFlow()

    val currentSelectedMonth: StateFlow<Int> = _selectedYearMonth
        .map { it.monthValue }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _selectedYearMonth.value.monthValue)

    private val _monthPrayers = MutableStateFlow<List<DayPrayerTimes>>(emptyList())
    val monthPrayers: StateFlow<List<DayPrayerTimes>> = _monthPrayers.asStateFlow()

    private val _monthTakvimiDays = MutableStateFlow<List<TakvimiDayData>>(emptyList())
    val monthTakvimiDays: StateFlow<List<TakvimiDayData>> = _monthTakvimiDays.asStateFlow()

    private val _holidayYearEvents = MutableStateFlow<List<HolidayEvent>>(emptyList())
    val holidayYearEvents: StateFlow<List<HolidayEvent>> = _holidayYearEvents.asStateFlow()

    private val _qiblaConfig = MutableStateFlow(com.example.data.models.QiblaConfig(0.0, 0.0, "Prishtinë", 0.0))
    val qiblaConfig: StateFlow<QiblaConfig> = _qiblaConfig.asStateFlow()

    // Repositories for Quran, Bookmarks, Favorites, and Search
    val bookmarkRepository: BookmarkRepository = BookmarkRepositoryImpl(dao)
    val favoriteRepository: FavoriteRepository = FavoriteRepositoryImpl(dao)
    val quranRepository: QuranRepository = QuranRepositoryImpl(dao, assetRepository)
    val searchRepository: SearchRepository = SearchRepositoryImpl(assetRepository)

    // New Dhikr, Dua, and Hadith Sub-architectures
    val dailyContentEngine = com.example.data.repository.DailyContentEngine(assetRepository)
    val dhikrRepository: com.example.data.repository.DhikrRepository = com.example.data.repository.DhikrRepositoryImpl(dao, assetRepository)
    val duaRepository: com.example.data.repository.DuaRepository = com.example.data.repository.DuaRepositoryImpl(assetRepository)

    // Verification infrastructure (technical workflow only — NOT religious certification)
    val verificationRepository: com.example.data.repository.VerificationRepository = com.example.data.repository.VerificationRepositoryImpl(
        appDatabase.verificationHistoryDao(),
        appDatabase.verificationStateDao(),
        appDatabase
    )
    val verificationTransitionService: com.example.data.verification.VerificationTransitionService = com.example.data.verification.VerificationTransitionService(
        appDatabase.verificationHistoryDao(),
        appDatabase.verificationStateDao(),
        appDatabase
    )

    // Verification status query (technical workflow status, NOT religious certification)
    fun getVerificationStatusFlow(contentId: String, contentType: String): kotlinx.coroutines.flow.Flow<String> {
        val contentKey = "$contentType:$contentId"
        return appDatabase.verificationStateDao().getStateFlow(contentKey).map { entity ->
            entity?.verificationStatus ?: "NOT_VERIFIED"
        }.flowOn(Dispatchers.IO)
    }

    // Room Persistence Flows
    val allBookmarks: Flow<List<BookmarkEntity>> = dao.getAllBookmarks().flowOn(Dispatchers.IO)
    val allFavorites: Flow<List<FavoriteEntity>> = dao.getAllFavorites().flowOn(Dispatchers.IO)
    val dhikrSessions: Flow<List<DhikrSessionEntity>> = dhikrRepository.getDhikrSessions().flowOn(Dispatchers.IO)
    val dhikrHistory = dhikrRepository.getDhikrHistory().flowOn(Dispatchers.IO)
    val dhikrStatistics = dhikrRepository.getDhikrStatistics().flowOn(Dispatchers.IO)
    val customDhikrs: Flow<List<CustomDhikrEntity>> = dao.getAllCustomDhikrs().flowOn(Dispatchers.IO)
    val notificationHistory: Flow<List<com.example.data.database.NotificationHistoryEntity>> = dao.getAllNotifications().flowOn(Dispatchers.IO)
    val legacyHadithRepository: com.example.data.repository.LegacyHadithRepository = com.example.data.repository.LegacyHadithRepositoryImpl(assetRepository)
    val hadithRepository: com.example.data.repository.HadithRepository by lazy { com.example.data.repository.HadithRepository(application, com.example.data.preferences.HadithPreferencesManager(application)) }

    // State representation for newly introduced assets
    private val _dailyDhikr = MutableStateFlow<com.example.data.models.Dhikr?>(null)
    val dailyDhikr: StateFlow<com.example.data.models.Dhikr?> = _dailyDhikr.asStateFlow()

    private val _dailyDua = MutableStateFlow<com.example.data.models.Dua?>(null)
    val dailyDua: StateFlow<com.example.data.models.Dua?> = _dailyDua.asStateFlow()

    private val _dailyHadith = MutableStateFlow<com.example.data.models.Hadith?>(null)
    val dailyHadith: StateFlow<com.example.data.models.Hadith?> = _dailyHadith.asStateFlow()

    // Reading statistics and streaks
    private val _readingStats = MutableStateFlow(ReadingStatsEntity())
    val readingStats: StateFlow<ReadingStatsEntity> = _readingStats.asStateFlow()

    val readingSessions: Flow<List<ReadingSessionEntity>> = quranRepository.getAllReadingSessions().flowOn(Dispatchers.IO)

    // Daily Ayah state representation
    private val _dailyAyah = MutableStateFlow<Pair<Surah, Verse>?>(null)
    val dailyAyah: StateFlow<Pair<Surah, Verse>?> = _dailyAyah.asStateFlow()

    // Offline Search state
    private val _quranSearchQuery = MutableStateFlow("")
    val quranSearchQuery: StateFlow<String> = _quranSearchQuery.asStateFlow()

    private val _quranSearchResults = MutableStateFlow<List<SearchResult>>(emptyList())
    val quranSearchResults: StateFlow<List<SearchResult>> = _quranSearchResults.asStateFlow()

    private var searchJob: Job? = null

    // Typography customization & Interactive reading modes
    private val _readingMode = MutableStateFlow("default") // "default", "translation_focus", "arabic_focus"
    val readingMode: StateFlow<String> = _readingMode.asStateFlow()

    private val _arabicFontSize = MutableStateFlow(24f) // range 18f - 36f
    val arabicFontSize: StateFlow<Float> = _arabicFontSize.asStateFlow()

    private val _albanianFontSize = MutableStateFlow(16f) // range 12f - 24f
    val albanianFontSize: StateFlow<Float> = _albanianFontSize.asStateFlow()

    private val _isTranslationEnabled = MutableStateFlow(true)
    val isTranslationEnabled: StateFlow<Boolean> = _isTranslationEnabled.asStateFlow()

    private val _isAmoledMode = MutableStateFlow(false)
    val isAmoledMode: StateFlow<Boolean> = _isAmoledMode.asStateFlow()

    fun setReadingMode(mode: String) {
        _readingMode.value = mode
    }

    fun setArabicFontSize(size: Float) {
        _arabicFontSize.value = size
    }

    fun setAlbanianFontSize(size: Float) {
        _albanianFontSize.value = size
    }

    fun setTranslationEnabled(enabled: Boolean) {
        _isTranslationEnabled.value = enabled
    }

    fun setAmoledMode(enabled: Boolean) {
        _isAmoledMode.value = enabled
    }

    fun searchQuran(query: String) {
        _quranSearchQuery.value = query
        searchJob?.cancel()
        if (query.isBlank()) {
            _quranSearchResults.value = emptyList()
            return
        }
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            val results = searchRepository.searchQuran(query)
            _quranSearchResults.value = results
        }
    }

    fun recordReadingSession(surahNumber: Int, ayahsRead: Int, durationMs: Long) {
        viewModelScope.launch {
            quranRepository.recordReadingSession(surahNumber, ayahsRead, durationMs)
            quranRepository.getReadingStatsFlow().collect { stats ->
                _readingStats.value = stats
            }
        }
    }

    // Pending Deep Link Routing
    data class PendingDeepLink(
        val destination: String,
        val extras: Map<String, String> = emptyMap()
    )

    private val _pendingDeepLink = MutableStateFlow<PendingDeepLink?>(null)
    val pendingDeepLink: StateFlow<PendingDeepLink?> = _pendingDeepLink.asStateFlow()

    fun triggerDeepLink(destination: String, extras: Map<String, String> = emptyMap()) {
        _pendingDeepLink.value = PendingDeepLink(destination, extras)
    }

    fun clearPendingDeepLink() {
        _pendingDeepLink.value = null
    }

    // Location / Adjustment variables
    private val _currentRegionName = MutableStateFlow("Kosova (Prishtinë)")
    val currentRegionName: StateFlow<String> = _currentRegionName.asStateFlow()

    // Engine Locator Integration
    val prayerEngine = com.example.engine.EngineLocator.getPrayerEngine(application)

    // KMSH: sync today times when KMSH is selected and city changes (for source-aware countdown).
    init {
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                prayerTimeSource,
                kmshPrayerRepository.citySelectionFlow
            ) { src, city -> src to city }
                .collect { (src, city) ->
                    if (src != com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL || city == null) {
                        _kmshTodayTimes.value = null
                        return@collect
                    }
                    val res = kmshPrayerRepository.syncToday(city.countryCode, city.cityKey, city.cityName, city.timezone)
                    _kmshTodayTimes.value = res.getOrNull()
                }
        }
    }

    fun refreshKmshTodayForCivilDate() {
        viewModelScope.launch {
            if (prayerTimeSource.value != com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL) return@launch
            val city = kmshPrayerRepository.citySelectionFlow.firstOrNull() ?: return@launch
            val res = kmshPrayerRepository.syncToday(city.countryCode, city.cityKey, city.cityName, city.timezone)
            res.getOrNull()?.let { _kmshTodayTimes.value = it }
        }
    }

    // KMSH: when GPS is active and KMSH is selected, resolve the nearest supported city
    // automatically. Only persist when the resolved city actually changes.
    init {
        viewModelScope.launch {
            locationRepository.locationSettings.collect { loc ->
                if (!loc.isLiveLocation) return@collect
                if (prayerTimeSource.value != com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL) return@collect
                val current = kmshPrayerRepository.citySelectionFlow.firstOrNull()
                val resolved = kmshGpsCityResolver.resolve(loc.latitude, loc.longitude)
                if (resolved == null) return@collect
                if (current != null && current.cityKey == resolved.key) return@collect
                kmshPrayerRepository.saveCitySelection(
                    com.example.data.kmsh.KmshCitySelection(
                        countryCode = resolved.resolvedCountryCode(),
                        cityKey = resolved.key,
                        cityName = resolved.name,
                        latitude = resolved.lat,
                        longitude = resolved.lng,
                        timezone = resolved.resolvedTimezone(),
                        resolvedAutomatically = true,
                        lastSyncedAt = System.currentTimeMillis()
                    )
                )
                refreshAllData()
            }
        }
    }
    
    val prayerState = prayerEngine.prayerState

    // Keep backwards compatible flows for other screens that might still use them
    // Source-aware next-prayer / countdown. When KMSH is selected, derived from KMSH times + ticker.
    private fun kmshNextPrayerFlow(): kotlinx.coroutines.flow.Flow<Triple<String, String, String>> = kotlinx.coroutines.flow.flow {
        while (true) {
            val times = _kmshTodayTimes.value
            if (times != null) {
                val result = com.example.data.kmsh.KmshCountdownCalculator.computeNext(times)
                if (result != null) {
                    val (name, time, remaining) = result
                    emit(Triple(name, time, com.example.data.kmsh.KmshCountdownCalculator.formatCountdown(remaining)))
                } else {
                    // Safe invalid-data state: empty strings, not "00:00:00".
                    emit(Triple("", "", ""))
                }
            } else {
                // Unavailable (no cached KMSH schedule): empty strings, never "00:00:00".
                // "00:00:00" is ambiguous with a real zero countdown and caused a
                // misleading hybrid UI (Regional next prayer + "0 sek").
                emit(Triple("", "", ""))
            }
            kotlinx.coroutines.delay(1000)
        }
    }

    val nextPrayerName: StateFlow<String> = prayerTimeSource.flatMapLatest { source ->
        if (source == com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL) {
            kmshNextPrayerFlow().map { it.first }
        } else {
            prayerState.map { it.nextPrayer }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, "Imsaku")

    val nextPrayerTime: StateFlow<String> = prayerTimeSource.flatMapLatest { source ->
        if (source == com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL) {
            kmshNextPrayerFlow().map { it.second }
        } else {
            prayerState.map { it.nextPrayerTime }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, "")

    val nextPrayerCountdown: StateFlow<String> = prayerTimeSource.flatMapLatest { source ->
        if (source == com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL) {
            kmshNextPrayerFlow().map { it.third }
        } else {
            prayerState.map {
                String.format(Locale.getDefault(), "%02d:%02d:%02d", it.remainingHours, it.remainingMinutes, it.remainingSeconds)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, "")
    val todayPrayerList: StateFlow<List<Pair<String, String?>>> = prayerTimeSource.flatMapLatest { source ->
        if (source == com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL) {
            kmshPrayerRepository.citySelectionFlow.flatMapLatest { city ->
                if (city == null) kotlinx.coroutines.flow.flowOf(emptyList())
                else kotlinx.coroutines.flow.flow {
                    val res = kmshPrayerRepository.syncToday(city.countryCode, city.cityKey, city.cityName, city.timezone)
                    val t = res.getOrNull()
                    if (t != null) {
                        emit(listOf(
                            "Fajri" to t.fajr,
                            "Lindja" to t.sunrise,
                            "Dreka" to t.dhuhr,
                            "Ikindia" to t.asr,
                            "Akshami" to t.maghrib,
                            "Jacia" to t.isha
                        ))
                    } else {
                        emit(emptyList())
                    }
                }
            }
        } else {
            prayerState.map { it.todayPrayers }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Quran Media Player Engine
    private var mediaPlayer: MediaPlayer? = null
    
    private val _isPlayingAudio = MutableStateFlow(false)
    val isPlayingAudio: StateFlow<Boolean> = _isPlayingAudio.asStateFlow()

    private val _repeatAyah = MutableStateFlow(false)
    val repeatAyah: StateFlow<Boolean> = _repeatAyah.asStateFlow()

    fun toggleRepeatAyah() { _repeatAyah.value = !_repeatAyah.value }

    private val _currentlyPlayingSurah = MutableStateFlow<Int?>(null)
    val currentlyPlayingSurah: StateFlow<Int?> = _currentlyPlayingSurah.asStateFlow()

    private val _currentlyPlayingVerse = MutableStateFlow<Int?>(null)
    val currentlyPlayingVerse: StateFlow<Int?> = _currentlyPlayingVerse.asStateFlow()

    val recitersList = listOf(
        Reciter("ar.alafasy", "Mishary Rashid Alafasy", "Zë i qetë dhe i ëmbël"),
        Reciter("ar.abdulbasitmurattal", "Abdul Basit (Murattal)", "Klasike dhe melodioze"),
        Reciter("ar.maheralmuaiqly", "Maher Al-Muaiqly", "Ish-imam i Mekës"),
        Reciter("ar.saadghamidi", "Saad Al-Ghamdi", "Ritmik dhe rrjedhshëm"),
        Reciter("ar.shahtri", "Abu Bakr Al-Shatri", "Zë i ngrohtë dhe emocionues"),
        Reciter("ar.hudhaify", "Ali Al-Huthaify", "Përpikëri në Texhvid")
    )

    // QUL reciters are excluded while their packaged assets are NOT_CLEARED.
    // Default only to a non-QUL reciter.
    private val _selectedReciter = MutableStateFlow(recitersList.first())
    val selectedReciter: StateFlow<Reciter> = _selectedReciter.asStateFlow()

    fun selectReciter(reciter: Reciter) {
        _selectedReciter.value = reciter
        val surah = _currentlyPlayingSurah.value
        val verse = _currentlyPlayingVerse.value
        if (_isPlayingAudio.value && surah != null && verse != null) {
            playQuranVerseAudio(surah, verse)
        }
    }

    fun playNextAyah() {
        val s = _currentlyPlayingSurah.value ?: return
        val v = _currentlyPlayingVerse.value ?: return
        val surahObj = assetRepository.getSurahs().find { it.number == s }
        if (surahObj != null && v < surahObj.verses) {
            playQuranVerseAudio(s, v + 1)
        }
    }

    fun playPreviousAyah() {
        val s = _currentlyPlayingSurah.value ?: return
        val v = _currentlyPlayingVerse.value ?: return
        if (v > 1) {
            playQuranVerseAudio(s, v - 1)
        }
    }

    private fun playWithMedia3(controller: androidx.media3.common.Player, surah: Int, verse: Int) {
        try {
            val serviceIntent = android.content.Intent(app, com.example.data.audio.QuranAudioService::class.java)
            androidx.core.content.ContextCompat.startForegroundService(app, serviceIntent)
        } catch (e: Exception) {
            // ignore
        }
        _currentlyPlayingSurah.value = surah
        _currentlyPlayingVerse.value = verse
        _isPlayingAudio.value = true

        val reciterId = _selectedReciter.value.id
        val surahObj = assetRepository.getSurahs().find { it.number == surah } ?: return
        val items = (verse..surahObj.verses).mapNotNull { v ->
            // QUL packaged recitation URLs are blocked (NOT_CLEARED); only non-QUL streaming is used.
            if (reciterId.startsWith("qul_")) return@mapNotNull null
            val globalVerseNum = getGlobalVerseNumber(surah, v)
            val url = "https://cdn.alquran.cloud/media/audio/ayah/$reciterId/$globalVerseNum"
            android.util.Log.d("QuranAudio", "Legacy url for $reciterId $surah:$v = $url")
            if (url.isBlank()) null else androidx.media3.common.MediaItem.Builder()
                .setUri(url)
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder()
                        .setTitle("$surah:$v")
                        .build()
                )
                .build()
        }
        if (items.isEmpty()) {
            _isPlayingAudio.value = false
            return
        }
        controller.setMediaItems(items, 0, 0)
        controller.repeatMode = if (_repeatAyah.value) androidx.media3.common.Player.REPEAT_MODE_ONE else androidx.media3.common.Player.REPEAT_MODE_OFF
        controller.prepare()
        controller.play()
    }

    fun toggleQuranAudio() {
        val surah = _currentlyPlayingSurah.value
        val verse = _currentlyPlayingVerse.value
        if (_isPlayingAudio.value) {
            stopQuranAudio()
        } else {
            if (surah != null && verse != null) {
                playQuranVerseAudio(surah, verse)
            } else {
                playQuranVerseAudio(1, 1)
            }
        }
    }


    private var countdownJob: Job? = null

    init {
        // P3.6E: initial month/events data must wait for the shared repository's first
        // persisted settings, otherwise the UI would briefly use placeholder coordinates.
        viewModelScope.launch {
            locationRepository.awaitInitialized()
            if (!locationRepository.isReady) return@launch
            prayerEngine.initialize()
            val zoneId = prayerEngine.getEffectiveZoneId()
            _selectedYearMonth.value = java.time.YearMonth.from(java.time.LocalDate.now(zoneId))
            loadMonthData(_selectedYearMonth.value)
            _holidayYearEvents.value = kotlinx.coroutines.withContext(Dispatchers.IO) {
                assetRepository.getEventsForYear()
            }
        }

        // Observe canonical city selection changes and auto-refresh active Qibla configurations and calculated prayers
        viewModelScope.launch {
            citySelectionRepository.selectedCityIdFlow.collect { cityId ->
                try {
                    val qibla = canonicalPrayerRepository.loadQibla(cityId)
                    val meta = canonicalPrayerRepository.loadCityMetadata(cityId)
                    _currentRegionName.value = "${meta.country} (${meta.nativeName ?: meta.name})"
                    _qiblaConfig.value = com.example.data.models.QiblaConfig(
                        latitude = meta.latitude,
                        longitude = meta.longitude,
                        name = meta.nativeName ?: meta.name,
                        degreesFromNorth = qibla.azimuth.toDouble()
                    )
                } catch (e: Exception) {
                    _qiblaConfig.value = com.example.data.models.QiblaConfig(42.6629, 21.1655, "Prishtinë", 137.3)
                }
                qiblaEngine.triggerManualRecalculate()
                loadMonthData(_selectedYearMonth.value)
            }
        }

        // Observe calculation preferences changes and auto-refresh calculations
        viewModelScope.launch {
            prayerPreferencesManager.preferencesFlow.collect {
                loadMonthData(_selectedYearMonth.value)
            }
        }

        // Observe location transitions (manual selection or a live GPS move). The
        // canonical context, the month data, the events and the widgets must all move
        // together; otherwise one surface would keep showing the previous place. Only
        // validated Ready snapshots are allowed to trigger calculations; Unavailable
        // clears stale month data while the recovery surface is shown.
        viewModelScope.launch {
            locationRepository.initializationState.collect { state ->
                when (state) {
                    is LocationInitializationState.Ready -> {
                        loadMonthData(_selectedYearMonth.value)
                        _holidayYearEvents.value = kotlinx.coroutines.withContext(Dispatchers.IO) {
                            assetRepository.getEventsForYear()
                        }
                        com.example.widgets.BasePrayerWidgetProvider.updateAllWidgets(getApplication())
                    }

                    is LocationInitializationState.Unavailable -> {
                        _monthPrayers.value = emptyList()
                        _monthTakvimiDays.value = emptyList()
                    }

                    LocationInitializationState.Loading -> Unit
                }
            }
        }

        // Phase 3.21: surface a regional-profile proposal only for an eligible, undecided
        // region change on a validated Ready snapshot. Loading/Unavailable clear it; a
        // restart in the same region never re-proposes (presented/decided state persists).
        viewModelScope.launch {
            locationRepository.initializationState.collect { state ->
                if (state !is LocationInitializationState.Ready) {
                    _regionalProposal.value = null
                    return@collect
                }
                val existing = _regionalProposal.value
                val proposal = regionalProfileCoordinator.evaluate(existing)
                android.util.Log.d("RegionalProfileConfirm", "evaluate: ready=${locationRepository.isReady} existing=${existing?.detectedProfile?.id} result=${proposal?.detectedProfile?.id}")
                if (proposal != null &&
                    (existing == null ||
                        com.example.data.repository.RegionalProfileConfirmationCoordinator.regionKey(existing.detectedProfile) !=
                        com.example.data.repository.RegionalProfileConfirmationCoordinator.regionKey(proposal.detectedProfile))
                ) {
                    regionalProfileCoordinator.markPresented(proposal)
                }
                _regionalProposal.value = proposal
            }
        }

        // Load Quran statistics and Daily Ayah
        viewModelScope.launch {
            quranRepository.getDailyAyah().collect { pair ->
                _dailyAyah.value = pair
            }
        }
        viewModelScope.launch {
            quranRepository.getReadingStatsFlow().collect { stats ->
                _readingStats.value = stats
            }
        }

        // Initialize Daily Content
        viewModelScope.launch(Dispatchers.IO) {
            _dailyDhikr.value = dailyContentEngine.getDailyDhikr()
            _dailyDua.value = dailyContentEngine.getDailyDua()
            _dailyHadith.value = dailyContentEngine.getDailyHadith()
        }

        // Trigger initial battery-efficient Local Alarm scheduling. The scheduler runs
        // on the application scope; this call is fire-and-forget and non-blocking.
        try {
            com.example.data.notifications.AppNotificationScheduler(application).scheduleTodayAlarms()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun markNotificationAsRead(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.markNotificationAsRead(id)
        }
    }

    fun markAllNotificationsAsRead() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.markAllNotificationsAsRead()
        }
    }

    fun clearNotificationHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.clearNotificationHistory()
        }
    }


    fun refreshAllData() {
        loadMonthData(_selectedYearMonth.value)
    }

    fun loadMonthData(yearMonth: java.time.YearMonth) {
        _selectedYearMonth.value = yearMonth
        viewModelScope.launch(Dispatchers.IO) {
            if (!locationRepository.isReady) {
                _monthPrayers.value = emptyList()
                _monthTakvimiDays.value = emptyList()
                return@launch
            }

            // Authoritative calculation. KMSH source uses the official API (no regional
            // calculation). REGIONAL keeps the existing Prayer Engine behaviour untouched.
            val calculatedPrayers = if (prayerTimeSource.value == com.example.data.kmsh.PrayerTimeSource.KMSH_OFFICIAL) {
                try {
                    val city = kmshPrayerRepository.citySelectionFlow.firstOrNull()
                    if (city == null) emptyList()
                    else {
                        val res = kmshPrayerRepository.syncMonth(city.countryCode, city.cityKey, yearMonth.year, yearMonth.monthValue)
                        res.getOrElse { emptyList() }.map { kt ->
                            com.example.data.models.DayPrayerTimes(
                                date = kt.date,
                                imsak = null,
                                fajr = kt.fajr,
                                sunrise = kt.sunrise,
                                dhuhr = kt.dhuhr,
                                asr = kt.asr,
                                maghrib = kt.maghrib,
                                isha = kt.isha
                            )
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.e("AppViewModel", "Unable to load KMSH month prayer data", e)
                    emptyList()
                }
            } else {
                try {
                    prayerEngine.getPrayerTimesForMonth(yearMonth.year, yearMonth.monthValue)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.e("AppViewModel", "Unable to load month prayer data", e)
                    emptyList()
                }
            }

            if (calculatedPrayers.isEmpty()) {
                _monthPrayers.value = emptyList()
                _monthTakvimiDays.value = emptyList()
                return@launch
            }
            _monthPrayers.value = calculatedPrayers

            // Load Takvimi days for Hijri metadata & events
            val daysInMonth = yearMonth.lengthOfMonth()
            val takvimiDays = ArrayList<TakvimiDayData>(daysInMonth)
            for (day in 1..daysInMonth) {
                val localDate = java.time.LocalDate.of(yearMonth.year, yearMonth.monthValue, day)
                val dateStr = localDate.format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE)
                val weekday = localDate.dayOfWeek.value
                val hijrahDate = com.example.data.hijri.HijriConverter.toHijri(localDate)
                val hijriDay = hijrahDate.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
                takvimiDays.add(TakvimiDayData(dateStr, weekday, hijriDay, emptyList()))
            }
            _monthTakvimiDays.value = takvimiDays
        }
    }

    fun loadMonthData(month: Int) {
        if (!locationRepository.isReady) return
        val zoneId = prayerEngine.getEffectiveZoneId()
        loadMonthData(java.time.YearMonth.from(java.time.LocalDate.now(zoneId)).withMonth(month))
    }

    fun changeRegion(region: String) {
        _currentRegionName.value = region
        
        getApplication<Application>().getSharedPreferences("location_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("selected_region_name", region)
            .apply()

        viewModelScope.launch {
            if (region == "Luginë (Preshevë)") {
                // Presheva is not a bundled city dataset. Using the Prishtina dataset
                // would fabricate coordinates for a different place, so the documented
                // Presheva profile is used instead. The Prishtina dataset remains the
                // deterministic offline calendar fallback.
                val profile = com.example.engine.profiles.KosovoRegionalPrayerProfile.Presheva
                citySelectionRepository.setSelectedCity("prishtina")
                locationRepository.setManualLocation(
                    country = profile.countryCode,
                    city = profile.locality,
                    lat = profile.latitude,
                    lng = profile.longitude,
                    timezone = profile.timezone,
                    municipality = profile.municipality,
                    locality = profile.locality,
                    selectedProfileId = profile.profileId
                )
                prayerEngine.initialize()
                com.example.widgets.BasePrayerWidgetProvider.updateAllWidgets(getApplication())
                return@launch
            }

            val cityId = when (region) {
                "Shqipëri (Tiranë)" -> "tirane"
                "Maqedoni (Shkup)" -> "skopje"
                "Mali i Zi (Podgoricë)" -> "katun"
                "Gjermani (Hamburg)" -> "hamburg"
                "Serbi (Beograd)" -> "beograd"
                else -> "prishtina"
            }
            val countryCode = when (region) {
                "Shqipëri (Tiranë)" -> "al"
                "Maqedoni (Shkup)" -> "mk"
                "Mali i Zi (Podgoricë)" -> "me"
                "Gjermani (Hamburg)" -> "de"
                "Serbi (Beograd)" -> "rs"
                else -> "xk"
            }
            citySelectionRepository.setSelectedCity(cityId)
            locationRepository.selectManualCity(countryCode, cityId)
            prayerEngine.initialize()

            com.example.widgets.BasePrayerWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    // Room persistence methods
    fun toggleFavorite(id: String, type: String, title: String, subtitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (dao.isFavoriteExists(id)) {
                dao.deleteFavoriteById(id)
            } else {
                dao.insertFavorite(FavoriteEntity(id, type, title, subtitle))
            }
        }
    }

    fun addBookmark(type: String, refId: String, surah: Int, verse: Int, title: String, subtitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            // Keep last read position singular
            if (type == "last_read") {
                dao.deleteBookmarkByRef("last_read", refId)
            }
            dao.insertBookmark(
                BookmarkEntity(
                    type = type,
                    referenceId = refId,
                    surahNumber = surah,
                    verseNumber = verse,
                    title = title,
                    subtitle = subtitle
                )
            )
        }
    }

    fun deleteBookmark(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteBookmarkById(id)
        }
    }

    fun toggleBookmark(type: String, refId: String, title: String, subtitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (dao.isBookmarkExists(type, refId)) {
                dao.deleteBookmarkByRef(type, refId)
            } else {
                dao.insertBookmark(
                    com.example.data.database.BookmarkEntity(
                        type = type,
                        referenceId = refId,
                        surahNumber = 0,
                        verseNumber = 0,
                        title = title,
                        subtitle = subtitle
                    )
                )
            }
        }
    }

    // Digital Tasbih State methods
    fun incrementDhikr(dhikrId: String, currentTarget: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dhikrRepository.incrementDhikrCount(dhikrId, 1, currentTarget)
        }
    }

    suspend fun incrementDhikrSync(dhikrId: String, currentTarget: Int): com.example.data.database.DhikrIncrementResult {
        return dhikrRepository.incrementDhikrCount(dhikrId, 1, currentTarget)
    }

    fun resetDhikr(dhikrId: String, currentTarget: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dhikrRepository.resetDhikrSession(dhikrId)
            // also log session end if necessary
        }
    }

    fun decrementDhikr(dhikrId: String, currentTarget: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dhikrRepository.decrementDhikrCount(dhikrId)
        }
    }

    fun endDhikrSession(dhikrId: String, name: String, count: Int, durationMs: Long = 0L) {
        viewModelScope.launch(Dispatchers.IO) {
            dhikrRepository.logDhikrSessionEnd(dhikrId, name, count, durationMs)
        }
    }

    fun addCustomDhikr(name: String, translation: String, target: Int, notes: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            val id = "custom_" + UUID.randomUUID().toString()
            dao.insertCustomDhikr(
                CustomDhikrEntity(
                    id = id,
                    name = name,
                    translation = translation,
                    defaultTarget = target,
                    notes = notes
                )
            )
        }
    }

    fun deleteCustomDhikr(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteCustomDhikrById(id)
            dao.deleteDhikrSessionById(id)
        }
    }

    private fun getGlobalVerseNumber(surahNumber: Int, verseNumber: Int): Int {
        val surahList = assetRepository.getSurahs()
        var count = 0
        for (s in surahList) {
            if (s.number < surahNumber) {
                count += s.verses
            } else {
                break
            }
        }
        return count + verseNumber
    }

    // Audio Player controls
    fun playQuranVerseAudio(surah: Int, verse: Int) {
        val controller = mediaController
        if (controller == null) {
            // Controller not connected yet; retry shortly
            viewModelScope.launch(Dispatchers.Main) {
                kotlinx.coroutines.delay(300)
                playQuranVerseAudio(surah, verse)
            }
            return
        }
        viewModelScope.launch(Dispatchers.Main) { playWithMedia3(controller, surah, verse) }
    }

    fun stopQuranAudio() {
        viewModelScope.launch(Dispatchers.Main) {
            mediaController?.stop()
            mediaController?.clearMediaItems()
            _isPlayingAudio.value = false
            _currentlyPlayingSurah.value = null
            _currentlyPlayingVerse.value = null
        }
    }

    fun loadQuranSurahVerses(surahNumber: Int): List<Verse> {
        return assetRepository.getSurahVerses(surahNumber)
    }

    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
        compassEngine.stop()
        locationProvider.cancelActiveRequest()
        locationProvider.close()
        try {
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (ex: Exception) {
            // Safe release
        }
    }
}
