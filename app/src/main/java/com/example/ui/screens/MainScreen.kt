package tech.subhan.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import tech.subhan.ui.components.AdBanner
import tech.subhan.ui.screens.OnboardingGuidelinesScreen
import tech.subhan.ui.viewmodel.QuranViewModel

sealed class Screen(val route: String, val title: String) {
    object SurahList : Screen("surah_list", "Explore")
    object SurahDetail : Screen("surah_detail", "Reader")
    object PrayerTimes : Screen("prayer_times", "Prayer Times")
    object Desk : Screen("desk", "My Desk")
    object QiblaCompass : Screen("qibla_compass", "Qibla Finder")
    object Premium : Screen("premium", "Go Premium")
}

@Composable
fun MainScreen(
    viewModel: QuranViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    
    val isPremium by viewModel.isPremium.collectAsState()

    var showNotificationPrompt by remember { mutableStateOf(false) }
    val hasPromptedNotifications by viewModel.hasPromptedNotifications.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.toggleAzanNotification(isGranted)
        viewModel.setHasPromptedNotifications(true)
    }

    var showLocationPrompt by remember { mutableStateOf(false) }
    val hasPromptedLocation by viewModel.hasPromptedLocation.collectAsState()

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[android.Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            viewModel.requestLocationUpdate()
        }
        viewModel.setHasPromptedLocation(true)
    }

    val hasCompletedOnboarding by viewModel.hasCompletedOnboarding.collectAsState()
    var showGuidelines by remember { mutableStateOf(false) }

    val hasSelectedInitialLanguage by viewModel.hasSelectedInitialLanguage.collectAsState()
    var showLanguageOnboarding by remember { mutableStateOf(false) }

    LaunchedEffect(hasCompletedOnboarding, hasSelectedInitialLanguage, hasPromptedLocation, hasPromptedNotifications) {
        if (!hasCompletedOnboarding) {
            showGuidelines = true
        } else if (!hasSelectedInitialLanguage) {
            showLanguageOnboarding = true
        } else if (!hasPromptedLocation) {
            showLocationPrompt = true
        } else if (!hasPromptedNotifications) {
            showNotificationPrompt = true
        }
    }

    // Show bottom navigation bar only for the main tabs
    val showBottomBar = currentRoute in listOf(
        Screen.SurahList.route,
        Screen.PrayerTimes.route,
        Screen.Desk.route
    )

    Scaffold(
        bottomBar = {
            Column {
                if (!isPremium) {
                    AdBanner()
                }
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp,
                        modifier = Modifier.testTag("main_navigation_bar")
                    ) {
                        // Item 1: Explore Surahs
                        NavigationBarItem(
                            selected = currentRoute == Screen.SurahList.route,
                            onClick = {
                                navController.navigate(Screen.SurahList.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == Screen.SurahList.route) Icons.Filled.Book else Icons.Outlined.Book,
                                    contentDescription = Screen.SurahList.title
                                )
                            },
                            label = { Text(Screen.SurahList.title) },
                            modifier = Modifier.testTag("nav_explore")
                        )

                        // Item 2: Prayer Times
                        NavigationBarItem(
                            selected = currentRoute == Screen.PrayerTimes.route,
                            onClick = {
                                navController.navigate(Screen.PrayerTimes.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == Screen.PrayerTimes.route) Icons.Filled.Schedule else Icons.Outlined.Schedule,
                                    contentDescription = Screen.PrayerTimes.title
                                )
                            },
                            label = { Text(Screen.PrayerTimes.title) },
                            modifier = Modifier.testTag("nav_prayer_times")
                        )

                        // Item 3: Personal Desk
                        NavigationBarItem(
                            selected = currentRoute == Screen.Desk.route,
                            onClick = {
                                navController.navigate(Screen.Desk.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == Screen.Desk.route) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = Screen.Desk.title
                                )
                            },
                            label = { Text(Screen.Desk.title) },
                            modifier = Modifier.testTag("nav_desk")
                        )
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.SurahList.route,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            // Screen 1: Surah Explorer List
            composable(Screen.SurahList.route) {
                SurahListScreen(
                    viewModel = viewModel,
                    onSurahSelected = {
                        navController.navigate(Screen.SurahDetail.route)
                    },
                    onNavigateToPremium = {
                        navController.navigate(Screen.Premium.route)
                    }
                )
            }

            // Screen 2: Reading View Detail
            composable(Screen.SurahDetail.route) {
                SurahDetailScreen(
                    viewModel = viewModel,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            // Screen 3: Prayer Times
            composable(Screen.PrayerTimes.route) {
                PrayerTimesScreen(
                    viewModel = viewModel,
                    onNavigateToQibla = {
                        navController.navigate(Screen.QiblaCompass.route)
                    }
                )
            }

            // Screen 4: Personal Desk (Bookmarks & Reflections)
            composable(Screen.Desk.route) {
                BookmarksNotesScreen(
                    viewModel = viewModel,
                    onNavigateToSurah = { _, _ ->
                        navController.navigate(Screen.SurahDetail.route)
                    }
                )
            }

            // Screen 5: Qibla Compass
            composable(Screen.QiblaCompass.route) {
                QiblaCompassScreen(
                    viewModel = viewModel,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }

            // Screen 6: Premium
            composable(Screen.Premium.route) {
                PremiumScreen(
                    viewModel = viewModel,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }

    if (showNotificationPrompt) {
        Dialog(
            onDismissRequest = {
                viewModel.setHasPromptedNotifications(true)
                showNotificationPrompt = false
            },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false
            )
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(horizontal = 12.dp, vertical = 16.dp),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Icon inside a circle background
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // Title
                    Text(
                        text = "Enable Prayer Notifications?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    // Text Body
                    Text(
                        text = "Get timely Azan alerts and notification reminders for each prayer. You can easily customize or mute notifications for specific prayers at any time in the Prayer Times settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Custom-styled vertical stack of buttons
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            onClick = {
                                if (android.os.Build.VERSION.SDK_INT >= 33) {
                                    permissionLauncher.launch("android.permission.POST_NOTIFICATIONS")
                                } else {
                                    viewModel.toggleAzanNotification(true)
                                    viewModel.setHasPromptedNotifications(true)
                                }
                                showNotificationPrompt = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            Text(
                                text = "Allow Notifications",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }

                        TextButton(
                            onClick = {
                                viewModel.toggleAzanNotification(false)
                                viewModel.setHasPromptedNotifications(true)
                                showNotificationPrompt = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Text(
                                text = "Mute for Now",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLanguageOnboarding) {
        LanguageSelectionDialog(
            viewModel = viewModel,
            isOnboarding = true,
            onDismiss = {
                showLanguageOnboarding = false
            }
        )
    }

    if (showGuidelines) {
        Dialog(
            onDismissRequest = { /* Prevent dismiss */ },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        ) {
            OnboardingGuidelinesScreen(
                onFinish = {
                    viewModel.setHasCompletedOnboarding(true)
                    showGuidelines = false
                }
            )
        }
    }

    if (showLocationPrompt) {
        var showCitySelectorInDialog by remember { mutableStateOf(false) }

        val presetCitiesList = listOf(
            Triple("Mecca, Saudi Arabia", 21.4225, 39.8262),
            Triple("Medina, Saudi Arabia", 24.4672, 39.6111),
            Triple("Cairo, Egypt", 30.0444, 31.2357),
            Triple("London, United Kingdom", 51.5074, -0.1278),
            Triple("New York, United States", 40.7128, -74.0060),
            Triple("Istanbul, Turkey", 41.0082, 28.9784),
            Triple("Karachi, Pakistan", 24.8607, 67.0011),
            Triple("Jakarta, Indonesia", -6.2088, 106.8456),
            Triple("Kuala Lumpur, Malaysia", 3.1390, 101.6869),
            Triple("Sydney, Australia", -33.8688, 151.2093)
        )

        Dialog(
            onDismissRequest = {
                viewModel.setHasPromptedLocation(true)
                showLocationPrompt = false
            },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false
            )
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .padding(horizontal = 12.dp, vertical = 16.dp),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!showCitySelectorInDialog) {
                        // Icon inside a circle background
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        // Title
                        Text(
                            text = "Set Up Your Location",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        // Text Body
                        Text(
                            text = "To calculate highly accurate Azan & prayer times, please enable your device's location, or select a preset city manually.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Custom-styled vertical stack of buttons
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Button(
                                onClick = {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                    showLocationPrompt = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MyLocation,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Enable Automatic Location",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    showCitySelectorInDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = "Select Preset City",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                            }

                            TextButton(
                                onClick = {
                                    // Use Mecca as default
                                    viewModel.updateLocation(21.4225, 39.8262, "Mecca, Saudi Arabia")
                                    viewModel.setHasPromptedLocation(true)
                                    showLocationPrompt = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = RoundedCornerShape(22.dp)
                            ) {
                                Text(
                                    text = "Use Default (Mecca)",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        // City selection screen inside the dialog!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { showCitySelectorInDialog = false }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Select Preset City",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Scrollable list of cities inside the Dialog card!
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(presetCitiesList) { city ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                viewModel.updateLocation(city.second, city.third, city.first)
                                                viewModel.setHasPromptedLocation(true)
                                                showLocationPrompt = false
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = Color(0xFF2E7D32).copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = city.first,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                        thickness = 1.dp,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }

                        TextButton(
                            onClick = { showCitySelectorInDialog = false },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Text(
                                text = "Go Back",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f)
                            )
                        }
                    }
                }
            }
        }
    }
}
