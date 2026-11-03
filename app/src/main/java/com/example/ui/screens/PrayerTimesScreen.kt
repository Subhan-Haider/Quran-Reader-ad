package tech.subhan.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.subhan.data.prayer.PrayerTimeCalculator
import tech.subhan.data.service.AzanService
import tech.subhan.ui.viewmodel.QuranViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerTimesScreen(
    viewModel: QuranViewModel,
    onNavigateToQibla: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    val lat by viewModel.latitude.collectAsState()
    val lng by viewModel.longitude.collectAsState()
    val locationName by viewModel.locationName.collectAsState()
    val calculationMethod by viewModel.calculationMethod.collectAsState()
    val asrJuristic by viewModel.asrJuristic.collectAsState()
    val prayerTimes by viewModel.prayerTimes.collectAsState()
    val nextPrayerName by viewModel.nextPrayerName.collectAsState()
    val nextPrayerRemaining by viewModel.nextPrayerRemaining.collectAsState()
    val isAzanPlaying by viewModel.isAzanPlaying.collectAsState()
    val selectedAzanUrl by viewModel.selectedAzanUrl.collectAsState()
    val azanNotificationEnabled by viewModel.azanNotificationEnabled.collectAsState()
    val isGeocoding by viewModel.isGeocoding.collectAsState()
    val prayerNotificationModes by viewModel.prayerNotificationModes.collectAsState()
    val use24HourFormat by viewModel.use24HourFormat.collectAsState()

    var showCitySelector by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var isTestingAzanService by remember { mutableStateOf(false) }

    // Location Permission Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            viewModel.requestLocationUpdate()
        }
    }

    // Cities List
    val presetCities = listOf(
        CityInfo("Mecca", 21.4225, 39.8262, "Saudi Arabia"),
        CityInfo("Medina", 24.4672, 39.6111, "Saudi Arabia"),
        CityInfo("Cairo", 30.0444, 31.2357, "Egypt"),
        CityInfo("London", 51.5074, -0.1278, "United Kingdom"),
        CityInfo("New York", 40.7128, -74.0060, "United States"),
        CityInfo("Istanbul", 41.0082, 28.9784, "Turkey"),
        CityInfo("Karachi", 24.8607, 67.0011, "Pakistan"),
        CityInfo("Jakarta", -6.2088, 106.8456, "Indonesia"),
        CityInfo("Kuala Lumpur", 3.1390, 101.6869, "Malaysia"),
        CityInfo("Sydney", -33.8688, 151.2093, "Australia")
    )

    // Azans List
    val presetAzans = listOf(
        AzanInfo("Medina Adhan (Beautiful & Calm)", "https://www.islamcan.com/audio/adhan/azan1.mp3"),
        AzanInfo("Makkah Adhan (Powerful)", "https://www.islamcan.com/audio/adhan/azan2.mp3"),
        AzanInfo("Yusuf Islam Adhan", "https://www.islamcan.com/audio/adhan/azan3.mp3"),
        AzanInfo("Mishary Alafasy Adhan", "https://www.islamcan.com/audio/adhan/azan4.mp3"),
        AzanInfo("Egypt Adhan (Classical)", "https://www.islamcan.com/audio/adhan/azan5.mp3")
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Prayer Times", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                actions = {
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.testTag("prayer_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Calculation Settings"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            // 1. GPS Location Header Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Location",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = locationName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isGeocoding) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 1.5.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { showCitySelector = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Cities", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                IconButton(
                                    onClick = {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .background(
                                            MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MyLocation,
                                        contentDescription = "Auto Detect GPS Location",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = String.format(Locale.US, "Coordinates: %.4f°N, %.4f°E", lat, lng),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            // 1b. Qibla Compass Card
            item {
                Card(
                    onClick = onNavigateToQibla,
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.15f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
                    modifier = Modifier.fillMaxWidth().testTag("qibla_compass_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Explore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Qibla Finder",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Find correct direction towards the Kaaba (Mecca)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open Qibla Finder",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // 2. Countdown Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                )
                            )
                        )
                        .padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Next Prayer",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = nextPrayerName,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        // Digital Clock countdown container
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = Color.Black.copy(alpha = 0.2f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = nextPrayerRemaining,
                                fontSize = 28.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        
                        val hijriStr = remember {
                            // Quick approximation: Gregorian date + Hijri calculation representation
                            val sdfGregorian = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())
                            sdfGregorian.format(Date())
                        }
                        Text(
                            text = hijriStr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // 3. Today's Timings List with interactive notifications
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "How would you like to be notified?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                    Text(
                        text = "Tap the notification icon next to each prayer to change its alarm style.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp)
                    )

                    val activePrayer = nextPrayerName
                    
                    val items = listOf(
                        PrayerTimeItem("Fajr", formatPrayerTime(prayerTimes.fajr, use24HourFormat), Icons.Outlined.WbTwilight, "Fajr"),
                        PrayerTimeItem("Sunrise", formatPrayerTime(prayerTimes.sunrise, use24HourFormat), Icons.Outlined.WbSunny, "Sunrise"),
                        PrayerTimeItem("Dhuhr", formatPrayerTime(prayerTimes.dhuhr, use24HourFormat), Icons.Filled.WbSunny, "Dhuhr"),
                        PrayerTimeItem("Asr", formatPrayerTime(prayerTimes.asr, use24HourFormat), Icons.Outlined.WbSunny, "Asr"),
                        PrayerTimeItem("Maghrib", formatPrayerTime(prayerTimes.maghrib, use24HourFormat), Icons.Outlined.WbTwilight, "Maghrib"),
                        PrayerTimeItem("Isha", formatPrayerTime(prayerTimes.isha, use24HourFormat), Icons.Outlined.NightsStay, "Isha")
                    )

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            items.forEachIndexed { index, item ->
                                val isCurrent = getIsCurrentPrayer(item.name, activePrayer)
                                val isNotificationPrayer = item.name != "Sunrise"
                                val mode = if (isNotificationPrayer) {
                                    prayerNotificationModes[item.name] ?: QuranViewModel.NotificationMode.ATHAN
                                } else {
                                    QuranViewModel.NotificationMode.MUTE
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Left side: Icon & Label
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1.5f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .background(
                                                    color = if (isCurrent) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f)
                                                    },
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = null,
                                                tint = if (isCurrent) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        Column {
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                            if (isCurrent) {
                                                Text(
                                                    text = "Active Now",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    // Time
                                    Text(
                                        text = item.time,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isCurrent) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onBackground
                                        },
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.End
                                    )

                                    // Right side: Interactive Notification Button
                                    Box(
                                        modifier = Modifier
                                            .weight(1f),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        if (isNotificationPrayer) {
                                            IconButton(
                                                onClick = {
                                                    viewModel.cycleNotificationMode(item.name)
                                                },
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .background(
                                                        color = when (mode) {
                                                            QuranViewModel.NotificationMode.ATHAN -> Color(0xFF2E7D32).copy(alpha = 0.1f)
                                                            QuranViewModel.NotificationMode.BEEP -> Color(0xFF1976D2).copy(alpha = 0.1f)
                                                            QuranViewModel.NotificationMode.MUTE -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                                        },
                                                        shape = CircleShape
                                                    )
                                            ) {
                                                Icon(
                                                    imageVector = when (mode) {
                                                        QuranViewModel.NotificationMode.ATHAN -> Icons.Default.VolumeUp
                                                        QuranViewModel.NotificationMode.BEEP -> Icons.Default.NotificationsActive
                                                        QuranViewModel.NotificationMode.MUTE -> Icons.Default.VolumeOff
                                                    },
                                                    contentDescription = "Notification Mode: ${mode.name}",
                                                    tint = when (mode) {
                                                        QuranViewModel.NotificationMode.ATHAN -> Color(0xFF2E7D32)
                                                        QuranViewModel.NotificationMode.BEEP -> Color(0xFF1976D2)
                                                        QuranViewModel.NotificationMode.MUTE -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            // Spacer for Sunrise
                                            Spacer(modifier = Modifier.size(40.dp))
                                        }
                                    }
                                }

                                if (index < items.size - 1) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                                    )
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            )

                            // Legend inside the Card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Athan Legend
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VolumeUp,
                                        contentDescription = null,
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Athan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF2E7D32),
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Beep Legend
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = Color(0xFF1976D2),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Beep",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF1976D2),
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Mute Legend
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VolumeOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Mute",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Test Azan Alert Controls
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isTestingAzanService) {
                                    AzanService.stop(context)
                                    isTestingAzanService = false
                                } else {
                                    if (isAzanPlaying) {
                                        viewModel.stopAzan()
                                    }
                                    AzanService.start(context, selectedAzanUrl, "Test Prayer", "ATHAN")
                                    isTestingAzanService = true
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isTestingAzanService) MaterialTheme.colorScheme.error else Color(0xFF2E7D32),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = if (isTestingAzanService) Icons.Filled.Stop else Icons.Filled.NotificationsActive,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isTestingAzanService) "Stop Azan Alert (Vibrating)" else "Test Azan Alert (Sound & Vibration)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (isAzanPlaying) {
                                    viewModel.stopAzan()
                                } else {
                                    if (isTestingAzanService) {
                                        AzanService.stop(context)
                                        isTestingAzanService = false
                                    }
                                    viewModel.playAzan()
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Icon(
                                imageVector = if (isAzanPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isAzanPlaying) "Stop Audio Preview" else "Quick Audio Preview Only",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // 4. Integrated Azan Player
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Azan Recitation Player",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            // Pulsing active visualizer when azan plays
                            if (isAzanPlaying) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val infiniteTransition = rememberInfiniteTransition(label = "equalizer")
                                    val heights = listOf(14f, 24f, 18f, 22f)
                                    heights.forEachIndexed { index, baseHeight ->
                                        val animHeight by infiniteTransition.animateFloat(
                                            initialValue = 4f,
                                            targetValue = baseHeight,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(400 + (index * 150), easing = FastOutSlowInEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "bar_$index"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(animHeight.dp)
                                                .background(
                                                    MaterialTheme.colorScheme.secondary,
                                                    shape = RoundedCornerShape(1.dp)
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Selected Adhan Track Selector Dropdown
                        var expandedAzanDropdown by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedCard(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = MaterialTheme.colorScheme.background
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedAzanDropdown = true }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val currentAzanInfo = presetAzans.find { it.url == selectedAzanUrl }
                                    Text(
                                        text = currentAzanInfo?.name ?: "Select Adhan Recitation",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = expandedAzanDropdown,
                                onDismissRequest = { expandedAzanDropdown = false },
                                modifier = Modifier.fillMaxWidth(0.9f)
                            ) {
                                presetAzans.forEach { azan ->
                                    DropdownMenuItem(
                                        text = { Text(azan.name, fontWeight = FontWeight.Medium) },
                                        onClick = {
                                            viewModel.updateSelectedAzan(azan.url)
                                            expandedAzanDropdown = false
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (selectedAzanUrl == azan.url) Icons.Default.VolumeUp else Icons.Outlined.VolumeUp,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Controls Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    if (isAzanPlaying) {
                                        viewModel.stopAzan()
                                    } else {
                                        viewModel.playAzan()
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isAzanPlaying) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isAzanPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isAzanPlaying) "Stop Adhan" else "Play Test Adhan",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // A. Preset City Selection Bottom Sheet / Dialog
    if (showCitySelector) {
        var searchQuery by remember { mutableStateOf("") }
        val isGeocodingLocal by viewModel.isGeocoding.collectAsState()
        val geocodingError by viewModel.geocodingError.collectAsState()

        var manualLat by remember { mutableStateOf("") }
        var manualLng by remember { mutableStateOf("") }
        var manualName by remember { mutableStateOf("") }

        var activeTab by remember { mutableIntStateOf(0) } // 0: Search & Presets, 1: Manual coordinates

        Dialog(
            onDismissRequest = { showCitySelector = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = "Configure Location",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Set your location for accurate prayer times",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { showCitySelector = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                },
                containerColor = MaterialTheme.colorScheme.surface
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Improved Tab Styling
                    TabRow(
                        selectedTabIndex = activeTab,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp)),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        divider = {},
                        indicator = { tabPositions ->
                            if (activeTab < tabPositions.size) {
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                                    height = 3.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    ) {
                        Tab(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            text = { 
                                Text(
                                    "Search & Presets", 
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Medium
                                ) 
                            }
                        )
                        Tab(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            text = { 
                                Text(
                                    "Manual Entry", 
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Medium
                                ) 
                            }
                        )
                    }

                    if (activeTab == 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // 1. Current Location Quick Action
                            OutlinedCard(
                                onClick = {
                                    viewModel.requestLocationUpdate()
                                    showCitySelector = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MyLocation,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Use Current GPS Location",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            // 2. Search Field
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search city (e.g. London, Makkah)") },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                trailingIcon = {
                                    if (isGeocodingLocal) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                                    } else if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(20.dp))
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                )
                            )

                            if (geocodingError != null) {
                                Text(
                                    text = geocodingError ?: "",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }

                            Button(
                                onClick = {
                                    viewModel.searchLocation(searchQuery) {
                                        showCitySelector = false
                                    }
                                },
                                enabled = searchQuery.isNotBlank() && !isGeocodingLocal,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                            ) {
                                Text("Search & Set Location", fontWeight = FontWeight.ExtraBold)
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            )

                            // 3. Preset Cities Section
                            Text(
                                text = "Popular Preset Cities",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(presetCities.size) { index ->
                                    val city = presetCities[index]
                                    Surface(
                                        onClick = {
                                            viewModel.updateLocation(city.lat, city.lng, "${city.name}, ${city.country}")
                                            showCitySelector = false
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.LocationCity,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(
                                                        city.name,
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.bodyMedium
                                                    )
                                                    Text(
                                                        city.country,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    String.format(Locale.US, "Lat: %.2f", city.lat),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                                )
                                                Text(
                                                    String.format(Locale.US, "Lng: %.2f", city.lng),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = manualLat,
                                onValueChange = { if (it.isEmpty() || it.matches(Regex("^-?\\d*\\.?\\d*$"))) manualLat = it },
                                label = { Text("Latitude (e.g. 21.4225)") },
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = manualLng,
                                onValueChange = { if (it.isEmpty() || it.matches(Regex("^-?\\d*\\.?\\d*$"))) manualLng = it },
                                label = { Text("Longitude (e.g. 39.8262)") },
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = manualName,
                                onValueChange = { manualName = it },
                                label = { Text("Location Name (e.g. Mecca)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            val isManualValid = manualLat.toDoubleOrNull() != null && manualLng.toDoubleOrNull() != null

                            Button(
                                onClick = {
                                    val latVal = manualLat.toDoubleOrNull() ?: 0.0
                                    val lngVal = manualLng.toDoubleOrNull() ?: 0.0
                                    val nameVal = manualName.trim().ifEmpty { "Manual Location" }
                                    viewModel.updateLocation(latVal, lngVal, nameVal)
                                    showCitySelector = false
                                },
                                enabled = isManualValid,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                            ) {
                                Text("Apply Custom Coordinates", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    // B. Advanced Prayer calculation settings Modal Bottom Sheet
    if (showSettingsDialog) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val devPrefs = remember { context.getSharedPreferences("prayer_prefs", android.content.Context.MODE_PRIVATE) }
        var isDevUnlocked by remember { mutableStateOf(devPrefs.getBoolean("is_dev_mode_unlocked", false)) }
        var devTapCount by remember { mutableIntStateOf(0) }

        ModalBottomSheet(
            onDismissRequest = { showSettingsDialog = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Calculation Parameters",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clickable {
                            devTapCount++
                            if (devTapCount >= 5) {
                                isDevUnlocked = !isDevUnlocked
                                devTapCount = 0
                                devPrefs.edit().putBoolean("is_dev_mode_unlocked", isDevUnlocked).apply()
                                android.widget.Toast.makeText(
                                    context,
                                    if (isDevUnlocked) "Developer Mode Unlocked! 🛠️" else "Developer Mode Hidden",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                    TextButton(onClick = { showSettingsDialog = false }) {
                        Text(
                            text = "Done",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                )

                // Method Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Calculation Method",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                    
                    var methodExpanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { methodExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when(calculationMethod) {
                                        PrayerTimeCalculator.CalculationMethod.MWL -> "Muslim World League (MWL)"
                                        PrayerTimeCalculator.CalculationMethod.ISNA -> "Islamic Society of N. America (ISNA)"
                                        PrayerTimeCalculator.CalculationMethod.EGYPT -> "Egyptian General Authority"
                                        PrayerTimeCalculator.CalculationMethod.UMM_AL_QURA -> "Umm Al-Qura (Makkah)"
                                        PrayerTimeCalculator.CalculationMethod.KARACHI -> "Univ. of Islamic Sci (Karachi)"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(Icons.Default.ExpandMore, null)
                            }
                        }
                        
                        DropdownMenu(
                            expanded = methodExpanded,
                            onDismissRequest = { methodExpanded = false }
                        ) {
                            PrayerTimeCalculator.CalculationMethod.values().forEach { method ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = when(method) {
                                                PrayerTimeCalculator.CalculationMethod.MWL -> "Muslim World League (MWL)"
                                                PrayerTimeCalculator.CalculationMethod.ISNA -> "Islamic Society of N. America (ISNA)"
                                                PrayerTimeCalculator.CalculationMethod.EGYPT -> "Egyptian General Authority"
                                                PrayerTimeCalculator.CalculationMethod.UMM_AL_QURA -> "Umm Al-Qura (Makkah)"
                                                PrayerTimeCalculator.CalculationMethod.KARACHI -> "Univ. of Islamic Sci (Karachi)"
                                            }
                                        )
                                    },
                                    onClick = {
                                        viewModel.updateCalculationMethod(method)
                                        methodExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Asr Juristic Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Asr School of Jurisprudence",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                    
                    var asrExpanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { asrExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when(asrJuristic) {
                                        PrayerTimeCalculator.AsrJuristic.STANDARD -> "Standard (Shafi'i, Maliki, Hanbali)"
                                        PrayerTimeCalculator.AsrJuristic.HANAFI -> "Hanafi (Double Shadow)"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(Icons.Default.ExpandMore, null)
                            }
                        }
                        
                        DropdownMenu(
                            expanded = asrExpanded,
                            onDismissRequest = { asrExpanded = false }
                        ) {
                            PrayerTimeCalculator.AsrJuristic.values().forEach { juristic ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = when(juristic) {
                                                PrayerTimeCalculator.AsrJuristic.STANDARD -> "Standard (Shafi'i, Maliki, Hanbali)"
                                                PrayerTimeCalculator.AsrJuristic.HANAFI -> "Hanafi (Double Shadow)"
                                            }
                                        )
                                    },
                                    onClick = {
                                        viewModel.updateAsrJuristic(juristic)
                                        asrExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setUse24HourFormat(!use24HourFormat) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "24-Hour Time Format",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            "Display prayer times in 24-hour style (e.g. 13:18) or 12-hour style (e.g. 01:18 PM)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }
                    Switch(
                        checked = use24HourFormat,
                        onCheckedChange = { viewModel.setUse24HourFormat(it) }
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                )

                // Reliability Settings for Android 12/13/14 and OEM Battery Savers
                val azanScheduler = remember { tech.subhan.data.prayer.AzanSchedulingManager(context) }
                val isBatteryIgnoring = remember { azanScheduler.isIgnoringBatteryOptimizations() }
                val canExactAlarm = remember { azanScheduler.canScheduleExactAlarms() }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        "Azan Reliability & Battery",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Ensure Azan plays on time when your screen is locked or battery saver is active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { azanScheduler.requestIgnoreBatteryOptimizations() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isBatteryIgnoring) Icons.Filled.CheckCircle else Icons.Outlined.Warning,
                            contentDescription = null,
                            tint = if (isBatteryIgnoring) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isBatteryIgnoring) "Battery Optimization: Unrestricted ✓" else "Disable Battery Optimization (Recommended)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (!canExactAlarm) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { azanScheduler.openExactAlarmSettings() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Alarm,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Allow Exact Alarms",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = {
                            if (isTestingAzanService) {
                                AzanService.stop(context)
                                isTestingAzanService = false
                            } else {
                                AzanService.start(context, selectedAzanUrl, "Test Prayer", "ATHAN")
                                isTestingAzanService = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isTestingAzanService) Icons.Filled.Stop else Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isTestingAzanService) "Stop Running Test Alert" else "Instant Azan Sound Test",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isDevUnlocked) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                        )

                        // 🛠️ Developer & Testing Mode Section
                        val isDevCustomEnabled by viewModel.devCustomTimesEnabled.collectAsState()
                        var devTestPrayer by remember { mutableStateOf("Dhuhr") }
                        var devTestStyle by remember { mutableStateOf("ATHAN") }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BugReport,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    "Developer & Testing Mode",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Text(
                                "Schedule exact background Azan alarms to test lock screen, sound, and notification behavior.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )

                            // Selection for Test Prayer
                            Text("Select Prayer to Test:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").forEach { pName ->
                                    FilterChip(
                                        selected = devTestPrayer == pName,
                                        onClick = { devTestPrayer = pName },
                                        label = { Text(pName, fontSize = 10.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Selection for Test Style
                            Text("Select Style to Test:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("ATHAN", "BEEP", "MUTE").forEach { mode ->
                                    FilterChip(
                                        selected = devTestStyle == mode,
                                        onClick = { devTestStyle = mode },
                                        label = { Text(mode, fontSize = 10.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Countdown Test Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.scheduleTestAzanAlarm(10, devTestPrayer, devTestStyle)
                                        android.widget.Toast.makeText(
                                            context,
                                            "Azan scheduled in 10s for $devTestPrayer ($devTestStyle)! Lock screen now.",
                                            android.widget.Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(2.dp)
                                ) {
                                    Text("⏰ In 10s", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        viewModel.scheduleTestAzanAlarm(30, devTestPrayer, devTestStyle)
                                        android.widget.Toast.makeText(
                                            context,
                                            "Azan scheduled in 30s for $devTestPrayer ($devTestStyle)! Lock screen now.",
                                            android.widget.Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(2.dp)
                                ) {
                                    Text("⏰ In 30s", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        viewModel.scheduleTestAzanAlarm(60, devTestPrayer, devTestStyle)
                                        android.widget.Toast.makeText(
                                            context,
                                            "Azan scheduled in 60s for $devTestPrayer ($devTestStyle)! Lock screen now.",
                                            android.widget.Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(2.dp)
                                ) {
                                    Text("⏰ In 1 Min", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Custom Prayer Time Overrides
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setDevCustomTimesEnabled(!isDevCustomEnabled) }
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Override Prayer Times Manually",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Switch(
                                    checked = isDevCustomEnabled,
                                    onCheckedChange = { viewModel.setDevCustomTimesEnabled(it) }
                                )
                            }

                            if (isDevCustomEnabled) {
                                Text(
                                    "Enter custom HH:MM times (24-hour style, e.g. 15:30) to test exact times:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                )

                                listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").forEach { pName ->
                                    var customVal by remember { mutableStateOf("") }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = pName,
                                            modifier = Modifier.width(60.dp),
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        OutlinedTextField(
                                            value = customVal,
                                            onValueChange = { customVal = it },
                                            placeholder = { Text("HH:MM (e.g. 15:30)", fontSize = 11.sp) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp),
                                            singleLine = true
                                        )
                                        Button(
                                            onClick = {
                                                if (customVal.isNotBlank()) {
                                                    viewModel.setCustomPrayerTime(pName, customVal.trim())
                                                    android.widget.Toast.makeText(context, "$pName time set to $customVal", android.widget.Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp)
                                        ) {
                                            Text("Set", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getIsCurrentPrayer(prayerName: String, nextPrayerName: String): Boolean {
    // Determine current prayer from the next prayer name
    return when (nextPrayerName) {
        "Fajr" -> prayerName == "Isha" // Fajr is next, so Isha is currently active (or late night)
        "Sunrise" -> prayerName == "Fajr"
        "Dhuhr" -> prayerName == "Sunrise" // sunrise technically finishes Fajr but sunrise/Duha is active
        "Asr" -> prayerName == "Dhuhr"
        "Maghrib" -> prayerName == "Asr"
        "Isha" -> prayerName == "Maghrib"
        else -> false
    }
}

private fun formatPrayerTime(timeStr: String, use24Hour: Boolean): String {
    if (timeStr == "--:--" || !timeStr.contains(":")) return timeStr
    try {
        val parts = timeStr.split(":")
        if (parts.size != 2) return timeStr
        val hours = parts[0].toIntOrNull() ?: return timeStr
        val minutes = parts[1].toIntOrNull() ?: return timeStr
        
        if (use24Hour) {
            return String.format(Locale.US, "%02d:%02d", hours, minutes)
        } else {
            val isPm = hours >= 12
            val displayHour = when {
                hours == 0 -> 12
                hours > 12 -> hours - 12
                else -> hours
            }
            val amPm = if (isPm) "PM" else "AM"
            return String.format(Locale.US, "%02d:%02d %s", displayHour, minutes, amPm)
        }
    } catch (e: Exception) {
        return timeStr
    }
}

data class PrayerTimeItem(
    val name: String,
    val time: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String
)

data class CityInfo(
    val name: String,
    val lat: Double,
    val lng: Double,
    val country: String
)

data class AzanInfo(
    val name: String,
    val url: String
)
