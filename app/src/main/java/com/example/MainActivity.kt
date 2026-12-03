package com.example

import com.example.ui.screens.PrayerCompletionScreen
import com.example.ui.screens.TrackingStatisticsScreen
import com.example.ui.viewmodels.TrackingViewModel


import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.mosque.MosqueMapScreen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.navigation.*
import com.example.ui.screens.*
import com.example.ui.theme.TakvimiTheme
import com.example.ui.viewmodels.AppViewModel
import com.example.ui.viewmodels.MainViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.DynamicBottomNavigation
import com.example.ui.components.NavTabItem

import android.content.Intent
import androidx.lifecycle.ViewModelProvider
import androidx.compose.runtime.collectAsState

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: AppViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            org.maplibre.android.MapLibre.getInstance(this)
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Error initializing MapLibre: ${e.message}")
        }

        viewModel = ViewModelProvider(this)[AppViewModel::class.java]
        intent?.let { handleIntent(it, viewModel) }

        enableEdgeToEdge()
        setContent {
            val themeViewModel: com.example.ui.viewmodels.ThemeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
            val primaryColor by themeViewModel.primaryColor.collectAsStateWithLifecycle()
            val accentColor by themeViewModel.accentColor.collectAsStateWithLifecycle()

            com.example.ui.theme.AppTheme(
                primaryColor = primaryColor,
                accentColor = accentColor
            ) {
                val locState by viewModel.locationState.collectAsState()
                val initState by viewModel.initializationState.collectAsState()
                if (locState.isFirstLaunch) {
                    OnboardingScreen(viewModel = viewModel)
                } else {
                    when (initState) {
                        is com.example.data.repository.LocationInitializationState.Ready ->
                            MainNavigationContainer(viewModel = viewModel)

                        is com.example.data.repository.LocationInitializationState.Unavailable ->
                            com.example.ui.screens.setup.LocationRecoveryScreen(viewModel = viewModel)

                        com.example.data.repository.LocationInitializationState.Loading ->
                            // Readiness gate: do not show main navigation until Ready.
                            androidx.compose.material3.CircularProgressIndicator()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (::viewModel.isInitialized) {
            handleIntent(intent, viewModel)
        }
    }

    private fun handleIntent(intent: Intent, vm: AppViewModel) {
        val dest = intent.getStringExtra("destination") ?: return
        val extras = mutableMapOf<String, String>()
        intent.extras?.keySet()?.forEach { key ->
            if (key != "destination") {
                extras[key] = intent.extras?.get(key)?.toString() ?: ""
            }
        }
        vm.triggerDeepLink(dest, extras)
        com.example.data.notifications.AppNotificationManager(this).recordOpenAnalytics(intent)
    }
}

@Composable
fun MainNavigationContainer(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Deep Linking Router
    val pendingLink by viewModel.pendingDeepLink.collectAsState()
    LaunchedEffect(pendingLink) {
        val link = pendingLink ?: return@LaunchedEffect
        when (link.destination) {
            "prayer_completion", "PrayerCompletionRoute" -> navController.navigate(PrayerCompletionRoute)
            "tracking_statistics", "TrackingStatisticsRoute" -> navController.navigate(TrackingStatisticsRoute)
            "HomeRoute" -> {
                navController.navigate(HomeRoute) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            "DhikrRoute" -> navController.navigate(DhikrRoute)
            "DuaRoute" -> navController.navigate(DuaRoute)
            "QuranRoute" -> navController.navigate(QuranRoute)
            "MoreRoute" -> navController.navigate(MoreRoute)
            "SettingsRoute" -> navController.navigate(SettingsRoute)
            "TakvimiRoute" -> navController.navigate(TakvimiRoute)
            "BusullaRoute" -> navController.navigate(BusullaRoute)
            "CommunityHomeRoute" -> navController.navigate(CommunityHomeRoute)
            "SupporterOnboardingRoute" -> navController.navigate(SupporterOnboardingRoute)
            else -> {
                if (link.destination.startsWith("QuranReaderRoute.Surah")) {
                    val surahNumber = link.extras["surahNumber"]?.toIntOrNull() ?: 1
                    val startingVerse = link.extras["startingVerse"]?.toIntOrNull() ?: 1
                    navController.navigate(QuranReaderRoute.Surah(surahNumber = surahNumber, startingVerse = startingVerse))
                } else if (link.destination == "CommunityPostDetailRoute" || link.destination == "community_post") {
                    val postId = link.extras["postId"] ?: ""
                    if (postId.isNotBlank()) {
                        navController.navigate(CommunityPostDetailRoute(postId = postId))
                    }
                } else if (link.destination == "CommunityChallengeDetailRoute" || link.destination == "community_challenge") {
                    val challengeId = link.extras["challengeId"] ?: ""
                    if (challengeId.isNotBlank()) {
                        navController.navigate(CommunityChallengeDetailRoute(challengeId = challengeId))
                    }
                }
            }
        }
        viewModel.clearPendingDeepLink()
    }

    val mainViewModel: MainViewModel = viewModel()
    val activeNavigationStyle by mainViewModel.navigationStyle.collectAsStateWithLifecycle()

    // Local Helper to avoid tuples
    class TabItem(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val route: Any)

    val tabs = listOf(
        TabItem("Kreu", Icons.Default.Home, HomeRoute),
        TabItem("Takvimi", Icons.Default.DateRange, TakvimiRoute),
        TabItem("Kurani", Icons.Default.Book, QuranRoute),
        TabItem("Kibla", Icons.Default.Explore, BusullaRoute),
        TabItem("Të Tjera", Icons.Default.Menu, MoreRoute)
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            DynamicBottomNavigation(
                style = activeNavigationStyle,
                tabs = tabs.map { tab ->
                    NavTabItem(
                        label = tab.label,
                        icon = tab.icon,
                        route = tab.route,
                        isSelected = currentDestination?.hierarchy?.any { 
                            it.hasRoute(tab.route::class)
                        } == true,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            )
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(durationMillis = 350)
                ) + fadeIn(animationSpec = tween(durationMillis = 350))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it },
                    animationSpec = tween(durationMillis = 350)
                ) + fadeOut(animationSpec = tween(durationMillis = 350))
            },
            popEnterTransition = {
                slideInHorizontally(
                    initialOffsetX = { -it },
                    animationSpec = tween(durationMillis = 350)
                ) + fadeIn(animationSpec = tween(durationMillis = 350))
            },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(durationMillis = 350)
                ) + fadeOut(animationSpec = tween(durationMillis = 350))
            }
        ) {

            composable<PrayerCompletionRoute> {
                val trackingViewModel: TrackingViewModel = viewModel()
                PrayerCompletionScreen(
                    trackingViewModel = trackingViewModel,
                    onNavigateHome = {
                        navController.navigate(HomeRoute) {
                            popUpTo(HomeRoute) { inclusive = true }
                        }
                    },
                    onNavigateStats = {
                        navController.navigate(TrackingStatisticsRoute) {
                            popUpTo(HomeRoute)
                        }
                    }
                )
            }
            
            composable<TrackingStatisticsRoute> {
                val trackingViewModel: TrackingViewModel = viewModel()
                val analyticsViewModel: com.example.ui.viewmodels.PrayerAnalyticsViewModel = viewModel()
                TrackingStatisticsScreen(
                    trackingViewModel = trackingViewModel,
                    analyticsViewModel = analyticsViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<HijriCalendarRoute> {
                com.example.ui.screens.hijri.HijriCalendarScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToEventDetail = { eventId ->
                        navController.navigate(IslamicEventDetailRoute(eventId))
                    },
                    onNavigateToBirthdateConverter = { navController.navigate(BirthdateConverterRoute) }
                )
            }
            composable<IslamicEventDetailRoute> { backStackEntry ->
                val route: IslamicEventDetailRoute = backStackEntry.toRoute()
                com.example.ui.screens.hijri.IslamicEventDetailScreen(
                    eventId = route.eventId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable<BirthdateConverterRoute> {
                com.example.ui.screens.hijri.BirthdateConverterScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable<HomeRoute> { 
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToSettings = { navController.navigate(SettingsRoute) },
                    onNavigateToRamadanKnowledge = { navController.navigate(RamadanKnowledgeRoute) },
                    onNavigateToArticle = { catId, artId -> navController.navigate(LibraryArticleRoute(catId, artId)) },
                    onNavigateToHijriCalendar = { navController.navigate(HijriCalendarRoute) },
                    onNavigateToBirthdateConverter = { navController.navigate(BirthdateConverterRoute) },
                    onNavigateToMasjids = { navController.navigate(NearbyMasjidsRoute) },
                    onNavigateToTab = { target ->
                        when(target) {
                            "takvimi" -> navController.navigate(TakvimiRoute)
                            "quran" -> navController.navigate(QuranRoute)
                            "busulla" -> navController.navigate(BusullaRoute)
                            "more_tasbih", "dhikr", "adhkar" -> navController.navigate(DhikrRoute)
                            "tracking", "worship_tracking", "prayer_completion" -> navController.navigate(WorshipTrackingDashboardRoute)
                            "library" -> navController.navigate(LibraryRoute)
                            "more" -> navController.navigate(MoreRoute)
                            else -> navController.navigate(MoreRoute)
                        }
                    }
                ) 
            }
            composable<TakvimiRoute> { 
                TakvimiScreen(
                    viewModel = viewModel,
                    onNavigateToMore = { navController.navigate(MoreRoute) },
                    onNavigateToCommunityEvent = { eventId -> navController.navigate(CommunityEventDiscussionRoute(eventId)) }
                ) 
            }
            composable<QuranRoute> { 
                QuranScreen(
                    appViewModel = viewModel,
                    onNavigateToSurah = { surah, verse ->
                        navController.navigate(QuranReaderRoute.Surah(surahNumber = surah, startingVerse = verse))
                    },
                    onNavigateToAnalytics = { navController.navigate(QuranAnalyticsRoute) },
                    onNavigateToHifdh = { navController.navigate(HifdhRoute) },
                    onNavigateToReflection = { navController.navigate(QuranReflectionRoute) },
                    onNavigateToCollections = { navController.navigate(QuranCollectionsRoute) },
                    onNavigateToStudyPlans = { navController.navigate(QuranStudyPlansRoute) },
                    onNavigateToExport = { navController.navigate(QuranExportRoute) }
                ) 
            }
            composable<QuranAnalyticsRoute> {
                QuranAnalyticsScreen(onBack = { navController.popBackStack() })
            }
            composable<HifdhRoute> {
                HifdhScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToVerse = { surah, verse ->
                        navController.navigate(QuranReaderRoute.Surah(surahNumber = surah, startingVerse = verse))
                    }
                )
            }
            composable<QuranReflectionRoute> {
                QuranReflectionScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToVerse = { surah, verse ->
                        navController.navigate(QuranReaderRoute.Surah(surahNumber = surah, startingVerse = verse))
                    }
                )
            }
            composable<QuranCollectionsRoute> {
                QuranCollectionsScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToVerse = { surah, verse ->
                        navController.navigate(QuranReaderRoute.Surah(surahNumber = surah, startingVerse = verse))
                    }
                )
            }
            composable<QuranStudyPlansRoute> {
                QuranStudyPlansScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToVerse = { surah, verse ->
                        navController.navigate(QuranReaderRoute.Surah(surahNumber = surah, startingVerse = verse))
                    }
                )
            }
            composable<QuranExportRoute> {
                QuranExportScreen(onBack = { navController.popBackStack() })
            }
            composable<QuranReaderRoute.Surah> { backStackEntry ->
                val route = backStackEntry.toRoute<QuranReaderRoute.Surah>()
                QuranReaderScreen(
                    surahNumber = route.surahNumber,
                    startingVerseNumber = route.startingVerse,
                    appViewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToStudyMode = { sNum, vNum ->
                        navController.navigate(QuranStudyRoute(surahNumber = sNum, verseNumber = vNum))
                    },
                    onNavigateToWordLearning = { sNum, vNum ->
                        navController.navigate(WordLearningRoute(surahNumber = sNum, verseNumber = vNum))
                    }
                )
            }
            composable<QuranStudyRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<QuranStudyRoute>()
                QuranStudyScreen(
                    surahNumber = route.surahNumber,
                    verseNumber = route.verseNumber,
                    appViewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToVerse = { sNum, vNum ->
                        navController.navigate(QuranStudyRoute(surahNumber = sNum, verseNumber = vNum))
                    },
                    onNavigateToWordLearning = { sNum, vNum ->
                        navController.navigate(WordLearningRoute(surahNumber = sNum, verseNumber = vNum))
                    }
                )
            }
            composable<WordLearningRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<WordLearningRoute>()
                WordLearningScreen(
                    surahNumber = route.surahNumber,
                    verseNumber = route.verseNumber,
                    appViewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable<BusullaRoute> { BusullaScreen(viewModel) }
            composable<MoreRoute> { 
                MoreScreen(
                    viewModel = viewModel,
                    onNavigateToDhikr = { navController.navigate(DhikrRoute) },
                    onNavigateToQuran = { 
                        navController.navigate(QuranRoute) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToSettings = { navController.navigate(SettingsRoute) },
                    onNavigateToMasjids = { navController.navigate(NearbyMasjidsRoute) },
                    onNavigateToCommunity = { navController.navigate(CommunityHomeRoute) },
                    onNavigateToWorshipTracking = { navController.navigate(WorshipTrackingDashboardRoute) },
                    onNavigateToTrivia = { navController.navigate(TriviaQuizRoute) },
                    onNavigateToProphetTree = { navController.navigate(ProphetFamilyTreeRoute) },
                    onNavigateToBackupRestore = { navController.navigate(BackupRestoreRoute) },
                    onNavigateToAchievements = { navController.navigate(AchievementsRoute) },
                    onNavigateToLibrary = { navController.navigate(LibraryRoute) }
                ) 
            }

            composable<CommunityHomeRoute> {
                val communityViewModel: com.example.ui.viewmodels.CommunityViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.community.CommunityHomeScreen(
                    viewModel = communityViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToQuran = { 
                        navController.navigate(QuranRoute) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToHadith = { navController.navigate(HadithRoute) },
                    onNavigateToPostDetail = { postId -> navController.navigate(CommunityPostDetailRoute(postId)) },
                    onNavigateToChallengeDetail = { challengeId -> navController.navigate(CommunityChallengeDetailRoute(challengeId)) },
                    onNavigateToCreateChallenge = { navController.navigate(CreateDhikrChallengeRoute) },
                    onNavigateToEventDiscussion = { eventId -> navController.navigate(CommunityEventDiscussionRoute(eventId)) }
                )
            }

            composable<CommunityPostDetailRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<CommunityPostDetailRoute>()
                val communityViewModel: com.example.ui.viewmodels.CommunityViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.community.CommunityPostDetailScreen(
                    postId = route.postId,
                    viewModel = communityViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToQuranReader = { surah, verse ->
                        navController.navigate(QuranReaderRoute.Surah(surahNumber = surah, startingVerse = verse))
                    },
                    onNavigateToHadithDetail = { hadithId ->
                        navController.navigate(HadithDetailRoute(hadithId))
                    }
                )
            }

            composable<CommunityChallengeDetailRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<CommunityChallengeDetailRoute>()
                val communityViewModel: com.example.ui.viewmodels.CommunityViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.community.CommunityChallengeDetailScreen(
                    challengeId = route.challengeId,
                    viewModel = communityViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToCounter = { challengeId ->
                        navController.navigate(DhikrCounterRoute(challengeId))
                    }
                )
            }

            composable<CreateDhikrChallengeRoute> {
                val communityViewModel: com.example.ui.viewmodels.CommunityViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.community.CreateDhikrChallengeScreen(
                    viewModel = communityViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable<DhikrCounterRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<DhikrCounterRoute>()
                val communityViewModel: com.example.ui.viewmodels.CommunityViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.community.CommunityDhikrCounterScreen(
                    challengeId = route.challengeId,
                    viewModel = communityViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable<CommunityEventDiscussionRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<CommunityEventDiscussionRoute>()
                val communityViewModel: com.example.ui.viewmodels.CommunityViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.community.CommunityEventDiscussionScreen(
                    eventId = route.eventId,
                    viewModel = communityViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToPostDetail = { postId ->
                        navController.navigate(CommunityPostDetailRoute(postId))
                    }
                )
            }

            composable<WorshipTrackingDashboardRoute> {
                com.example.ui.screens.WorshipTrackingDashboardScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAchievements = { navController.navigate(AchievementsRoute) }
                )
            }

            composable<TriviaQuizRoute> {
                com.example.ui.screens.TriviaQuizScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable<ProphetFamilyTreeRoute> {
                com.example.ui.screens.ProphetFamilyTreeScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable<BackupRestoreRoute> {
                com.example.ui.screens.BackupRestoreScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable<AchievementsRoute> {
                com.example.ui.screens.AchievementsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToCosmetics = { navController.navigate(CosmeticCatalogRoute) }
                )
            }

            composable<OfflineCitySelectionRoute> {
                val context = androidx.compose.ui.platform.LocalContext.current
                val prayerRepo = remember { com.takvimi.shqiptaret.data.PrayerRepository(context) }
                val citySelectionRepo = remember { com.takvimi.shqiptaret.data.CitySelectionRepositoryImpl(context, prayerRepo) }
                com.takvimi.shqiptaret.ui.CitySelectionScreen(
                    prayerRepository = prayerRepo,
                    citySelectionRepository = citySelectionRepo,
                    onBack = { navController.popBackStack() },
                    onCitySelected = { _ -> }
                )
            }

            composable<OfflinePrayerRoute> {
                val context = androidx.compose.ui.platform.LocalContext.current
                val prayerRepo = remember { com.takvimi.shqiptaret.data.PrayerRepository(context) }
                val citySelectionRepo = remember { com.takvimi.shqiptaret.data.CitySelectionRepositoryImpl(context, prayerRepo) }
                val prayerEngine = remember { com.example.engine.EngineLocator.getPrayerEngine(context) }
                com.takvimi.shqiptaret.ui.OfflinePrayerScreen(
                    prayerRepository = prayerRepo,
                    citySelectionRepository = citySelectionRepo,
                    prayerEngine = prayerEngine,
                    onNavigateToCitySelection = { navController.navigate(OfflineCitySelectionRoute) }
                )
            }
            
            composable<SettingsRoute> {
                SettingsScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenThemeCustomization = { navController.navigate(ThemeCustomizationRoute) },
                    onOpenNavigationStyle = { navController.navigate(NavigationStyleRoute) },
                    onOpenUserProfile = { navController.navigate(UserProfileRoute) },
                    onOpenCosmetics = { navController.navigate(CosmeticCatalogRoute) },
                    onOpenAchievements = { navController.navigate(AchievementsRoute) },
                    onOpenOfflineCitySelection = { navController.navigate(OfflineCitySelectionRoute) },
                    onOpenSupporter = { navController.navigate(SupporterOnboardingRoute) }
                )
            }

            composable<ThemeCustomizationRoute> {
                val onboardingViewModel: com.example.ui.viewmodels.OnboardingViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.setup.theme.ThemeCustomizationScreen(
                    onboardingViewModel = onboardingViewModel,
                    onContinueToProfile = { navController.popBackStack() },
                    isOnboarding = false,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<NavigationStyleRoute> {
                val onboardingViewModel: com.example.ui.viewmodels.OnboardingViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.setup.theme.NavigationStyleScreen(
                    onboardingViewModel = onboardingViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<UserProfileRoute> {
                val onboardingViewModel: com.example.ui.viewmodels.OnboardingViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                val cosmeticViewModel: com.example.ui.viewmodels.CosmeticCollectionViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                val cosmeticState by cosmeticViewModel.uiState.collectAsState()
                com.example.ui.screens.setup.theme.UserProfileSetupScreen(
                    onboardingViewModel = onboardingViewModel,
                    onCompleteSetup = { navController.popBackStack() },
                    isOnboarding = false,
                    onBack = { navController.popBackStack() },
                    onNavigateToCosmetics = { navController.navigate(CosmeticCatalogRoute) },
                    equippedFrameId = cosmeticState.equipped.activeAvatarFrameId,
                    equippedBackgroundId = cosmeticState.equipped.activeProfileBackgroundId
                )
            }

            composable<CosmeticCatalogRoute> {
                val cosmeticViewModel: com.example.ui.viewmodels.CosmeticCollectionViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                val onboardingViewModel: com.example.ui.viewmodels.OnboardingViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.cosmetics.CosmeticCatalogScreen(
                    cosmeticViewModel = cosmeticViewModel,
                    onboardingViewModel = onboardingViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            // Other top-level destinations mapped for More screen links
            composable<DhikrRoute> { 
                DhikrScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            
            composable<DuaRoute> {
                val adhkarViewModel: com.example.ui.viewmodels.AdhkarViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.AdhkarCenterScreen(
                    viewModel = adhkarViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            
            composable<RamadanKnowledgeRoute> {
                val ramadanViewModel: com.example.ui.viewmodels.RamadanViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.RamadanKnowledgeScreen(
                    viewModel = ramadanViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<HadithRoute> {
                val hadithViewModel: com.example.ui.viewmodels.HadithViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.HadithCenterScreen(
                    viewModel = hadithViewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToDetail = { id -> navController.navigate(HadithDetailRoute(id)) }
                )
            }

            composable<HadithDetailRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<HadithDetailRoute>()
                val hadithViewModel: com.example.ui.viewmodels.HadithViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.HadithDetailScreen(
                    hadithId = route.hadithId,
                    viewModel = hadithViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<LibraryRoute> {
                val libraryViewModel: com.example.ui.viewmodels.LibraryViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                com.example.ui.screens.LibraryMainScreen(
                    viewModel = libraryViewModel,
                    onNavigateToCategory = { categoryId -> navController.navigate(LibraryCategoryRoute(categoryId)) }
                )
            }

            composable<LibraryCategoryRoute> { backStackEntry ->
                val libraryViewModel: com.example.ui.viewmodels.LibraryViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                val route = backStackEntry.toRoute<LibraryCategoryRoute>()
                if (route.categoryId == "hadith") {
                    val hadithViewModel: com.example.ui.viewmodels.HadithViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    com.example.ui.screens.HadithCenterScreen(
                        viewModel = hadithViewModel,
                        onBack = { navController.popBackStack() },
                        onNavigateToDetail = { id -> navController.navigate(HadithDetailRoute(id)) }
                    )
                } else {
                    com.example.ui.screens.LibraryCategoryScreen(
                        categoryId = route.categoryId,
                        viewModel = libraryViewModel,
                        onBack = { navController.popBackStack() },
                        onNavigateToArticle = { catId, artId -> navController.navigate(LibraryArticleRoute(catId, artId)) }
                    )
                }
            }
            
            composable<LibraryArticleRoute> { backStackEntry ->
                val libraryViewModel: com.example.ui.viewmodels.LibraryViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                val route = backStackEntry.toRoute<LibraryArticleRoute>()
                if (route.categoryId == "adhurimet") {
                    val worshipViewModel: com.example.ui.viewmodels.WorshipViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    com.example.ui.screens.WorshipArticleScreen(
                        articleId = route.articleId,
                        viewModel = worshipViewModel,
                        onBack = { navController.popBackStack() }
                    )
                } else if (route.categoryId == "events") {
                    val eventsViewModel: com.example.ui.viewmodels.EventsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    com.example.ui.screens.EventsArticleScreen(
                        articleId = route.articleId,
                        viewModel = eventsViewModel,
                        onBack = { navController.popBackStack() }
                    )
                } else if (route.categoryId == "prophets") {
                    val prophetsViewModel: com.example.ui.viewmodels.ProphetsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    com.example.ui.screens.ProphetArticleScreen(
                        articleId = route.articleId,
                        viewModel = prophetsViewModel,
                        onBack = { navController.popBackStack() },
                        onNavigateToProphet = { relId -> navController.navigate(LibraryArticleRoute("prophets", relId)) }
                    )
                } else if (route.categoryId == "companions") {
                    val companionsViewModel: com.example.ui.viewmodels.CompanionsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    com.example.ui.screens.CompanionArticleScreen(
                        articleId = route.articleId,
                        viewModel = companionsViewModel,
                        onBack = { navController.popBackStack() },
                        onNavigateToCompanion = { relId -> navController.navigate(LibraryArticleRoute("companions", relId)) },
                        onNavigateToProphet = { relId -> navController.navigate(LibraryArticleRoute("prophets", relId)) }
                    )
                } else if (route.categoryId == "fiqh") {
                    val fiqhViewModel: com.example.ui.viewmodels.FiqhViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    com.example.ui.screens.FiqhArticleScreen(
                        articleId = route.articleId,
                        viewModel = fiqhViewModel,
                        onBack = { navController.popBackStack() },
                        onNavigateToFiqh = { relId -> navController.navigate(LibraryArticleRoute("fiqh", relId)) }
                    )
                } else if (route.categoryId == "aqidah") {
                    val aqidahViewModel: com.example.ui.viewmodels.AqidahViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    com.example.ui.screens.AqidahArticleScreen(
                        articleId = route.articleId,
                        viewModel = aqidahViewModel,
                        onBack = { navController.popBackStack() },
                        onNavigateToAqidah = { relId -> navController.navigate(LibraryArticleRoute("aqidah", relId)) }
                    )
                } else if (route.categoryId == "tawhid") {
                    val tawhidViewModel: com.example.ui.viewmodels.TawhidViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    com.example.ui.screens.TawhidArticleScreen(
                        articleId = route.articleId,
                        viewModel = tawhidViewModel,
                        onBack = { navController.popBackStack() },
                        onNavigateToTawhid = { relId -> navController.navigate(LibraryArticleRoute("tawhid", relId)) }
                    )
                } else if (route.categoryId == "allah_names" || route.categoryId == "asmaul_husna") {
                    val asmaViewModel: com.example.ui.viewmodels.AsmaulHusnaViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    com.example.ui.screens.AsmaulHusnaArticleScreen(
                        articleId = route.articleId,
                        viewModel = asmaViewModel,
                        onBack = { navController.popBackStack() },
                        onNavigateToName = { relId -> navController.navigate(LibraryArticleRoute(route.categoryId, relId)) }
                    )
                } else if (route.categoryId == "history") {
                    val historyViewModel: com.example.ui.viewmodels.HistoryViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    com.example.ui.screens.HistoryArticleScreen(
                        articleId = route.articleId,
                        viewModel = historyViewModel,
                        onBack = { navController.popBackStack() },
                        onNavigateToHistory = { relId -> navController.navigate(LibraryArticleRoute("history", relId)) },
                        onNavigateToProphet = { relId -> navController.navigate(LibraryArticleRoute("prophets", relId)) },
                        onNavigateToCompanion = { relId -> navController.navigate(LibraryArticleRoute("companions", relId)) }
                    )
                } else if (route.categoryId == "adhkar") {
                    val adhkarViewModel: com.example.ui.viewmodels.AdhkarViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    adhkarViewModel.selectCategory(route.articleId)
                    com.example.ui.screens.AdhkarCenterScreen(
                        viewModel = adhkarViewModel,
                        onBack = { navController.popBackStack() }
                    )
                } else {
                    com.example.ui.screens.LibraryArticleScreen(
                        categoryId = route.categoryId,
                        articleId = route.articleId,
                        viewModel = libraryViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable<NearbyMasjidsRoute> {
                val mosqueViewModel: com.example.ui.viewmodels.MosqueViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                MosqueMapScreen(
                    viewModel = mosqueViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<SupporterOnboardingRoute> {
                com.example.ui.screens.supporter.SupporterOnboardingScreen(
                    onContinueClicked = { navController.popBackStack() }
                )
            }
        }
    }
}
