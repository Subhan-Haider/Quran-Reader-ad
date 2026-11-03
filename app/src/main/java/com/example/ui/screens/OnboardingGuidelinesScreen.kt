package tech.subhan.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

data class OnboardingFeature(
    val icon: ImageVector,
    val text: String
)

data class OnboardingPageData(
    val categoryBadge: String,
    val title: String,
    val description: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color,
    val cardBgColor: Color,
    val features: List<OnboardingFeature>
)

@Composable
fun OnboardingGuidelinesScreen(
    onFinish: () -> Unit
) {
    val pages = remember {
        listOf(
            OnboardingPageData(
                categoryBadge = "THE NOBLE QURAN • القُرْآن الكَرِيم",
                title = "Welcome to Quran Reader",
                description = "Experience the Holy Quran with authentic Uthmani script, crystal-clear recitation, and inspiring verse-by-verse translations.",
                primaryColor = Color(0xFF1B4332), // Deep Emerald
                secondaryColor = Color(0xFF2D6A4F),
                accentColor = Color(0xFFD4AF37), // Islamic Gold
                cardBgColor = Color(0xFFF4F9F6),
                features = listOf(
                    OnboardingFeature(Icons.Default.MenuBook, "114 Complete Surahs"),
                    OnboardingFeature(Icons.Default.VolumeUp, "Audio Recitations")
                )
            ),
            OnboardingPageData(
                categoryBadge = "INTELLIGENT SEARCH • بَحْثٌ شَامِل",
                title = "Explore & Discover",
                description = "Instantly find guidance across all 114 Surahs with comprehensive thematic search, Juz navigation, and revelation insights.",
                primaryColor = Color(0xFF0F4C5C), // Oceanic Teal
                secondaryColor = Color(0xFF1B6B7D),
                accentColor = Color(0xFF2EC4B6),
                cardBgColor = Color(0xFFF0F7F9),
                features = listOf(
                    OnboardingFeature(Icons.Default.Search, "Instant Ayah Search"),
                    OnboardingFeature(Icons.Default.Explore, "Thematic Topics")
                )
            ),
            OnboardingPageData(
                categoryBadge = "PRAYER COMPANION • مَوَاقِيت الصَّلَاة",
                title = "Prayer Times & Adhan",
                description = "Stay connected with Allah through highly accurate GPS-based prayer calculations, background Adhan alerts, and precise Qibla finder.",
                primaryColor = Color(0xFFB45309), // Warm Amber
                secondaryColor = Color(0xFFD97706),
                accentColor = Color(0xFFF59E0B),
                cardBgColor = Color(0xFFFDF8F2),
                features = listOf(
                    OnboardingFeature(Icons.Default.Schedule, "Accurate GPS Times"),
                    OnboardingFeature(Icons.Default.NotificationsActive, "Adhan Audio Alerts")
                )
            ),
            OnboardingPageData(
                categoryBadge = "PERSONAL DESK • حِفْظٌ وَتَدَبُّر",
                title = "Reflect & Memorize",
                description = "Build a lasting daily habit. Bookmark your meaningful verses, write personal reflections, and track your recitation journey.",
                primaryColor = Color(0xFF581C87), // Royal Amethyst
                secondaryColor = Color(0xFF7C3AED),
                accentColor = Color(0xFFA855F7),
                cardBgColor = Color(0xFFF9F5FD),
                features = listOf(
                    OnboardingFeature(Icons.Default.Bookmark, "Quick Bookmarks"),
                    OnboardingFeature(Icons.Default.EditNote, "Personal Notes")
                )
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val currentPageData = pages[pagerState.currentPage]

    Scaffold(
        containerColor = Color(0xFFFAFAF7),
        topBar = {
            // Elegant top branding & skip button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Subtle Islamic Emblem / Branding
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(currentPageData.primaryColor.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = currentPageData.primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "QURAN READER",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp,
                        color = currentPageData.primaryColor
                    )
                }

                // Sleek Skip Pill
                if (pagerState.currentPage < pages.size - 1) {
                    Surface(
                        onClick = onFinish,
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shadowElevation = 1.dp
                    ) {
                        Text(
                            text = "Skip",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF64748B),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }
        },
        bottomBar = {
            // High-End Modern Action Bar with generous bottom spacing so it NEVER gets cut off by navigation bars
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFFAFAF7).copy(alpha = 0f),
                                Color(0xFFFAFAF7).copy(alpha = 0.95f),
                                Color(0xFFFAFAF7)
                            )
                        )
                    )
                    .padding(horizontal = 24.dp)
                    .padding(top = 8.dp, bottom = 84.dp) // Elevated cleanly above system navigation bar and gesture bar
            ) {
                // Page Indicator Dots with Smooth Spring Animation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pages.size) { index ->
                        val isSelected = pagerState.currentPage == index
                        val animatedWidth by animateDpAsState(
                            targetValue = if (isSelected) 28.dp else 7.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "indicator_width"
                        )
                        val indicatorColor by animateColorAsState(
                            targetValue = if (isSelected) currentPageData.primaryColor else Color(0xFFCBD5E1),
                            label = "indicator_color"
                        )

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.5.dp)
                                .height(6.dp)
                                .width(animatedWidth)
                                .clip(RoundedCornerShape(3.dp))
                                .background(indicatorColor)
                        )
                    }
                }

                // Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Back button if past page 0
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFF475569)
                            ),
                            modifier = Modifier
                                .height(52.dp)
                                .width(52.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Main Primary Button
                    Button(
                        onClick = {
                            if (pagerState.currentPage < pages.size - 1) {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            } else {
                                onFinish()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = currentPageData.primaryColor,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 4.dp,
                            pressedElevation = 8.dp
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (pagerState.currentPage == pages.size - 1) "Start Your Journey" else "Continue",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.3.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = if (pagerState.currentPage == pages.size - 1) {
                                    Icons.Default.AutoAwesome
                                } else {
                                    Icons.AutoMirrored.Filled.ArrowForward
                                },
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { pageIndex ->
            val page = pages[pageIndex]

            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                // Subtle Islamic Art Geometric Background Pattern Watermark
                IslamicGeometricBackground(
                    accentColor = page.primaryColor,
                    modifier = Modifier.fillMaxSize()
                )

                // Page Content
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp)
                        .padding(top = 4.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 1. Ornate Category Badge
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = page.primaryColor.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, page.primaryColor.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = page.categoryBadge,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            color = page.primaryColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. Rich Visual Centerpiece Card (sized gracefully so everything fits effortlessly)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(235.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when (pageIndex) {
                            0 -> QuranWelcomeShowcase(page)
                            1 -> QuranExploreShowcase(page)
                            2 -> PrayerTimesShowcase(page)
                            3 -> PersonalStudyShowcase(page)
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // 3. Title with tightened typography
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 24.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        textAlign = TextAlign.Center,
                        color = Color(0xFF0F172A),
                        letterSpacing = (-0.4).sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // 4. Description
                    Text(
                        text = page.description,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp
                        ),
                        textAlign = TextAlign.Center,
                        color = Color(0xFF475569),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 5. Feature Highlight Pills - 2 balanced, perfectly fitted chips (Never wraps or crushes vertically!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        page.features.forEach { feature ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                shadowElevation = 1.dp,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = feature.icon,
                                        contentDescription = null,
                                        tint = page.primaryColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = feature.text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF334155),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// SLIDE 1 SHOWCASE: WELCOME & THE NOBLE QURAN
// -------------------------------------------------------------
@Composable
private fun QuranWelcomeShowcase(page: OnboardingPageData) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = RoundedCornerShape(24.dp),
        color = page.cardBgColor,
        border = BorderStroke(1.dp, page.primaryColor.copy(alpha = 0.18f)),
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            // Ambient Aura Glow
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            page.primaryColor.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.width * 0.45f
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Sacred Bismillah Calligraphy Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, page.accentColor.copy(alpha = 0.35f)),
                    shadowElevation = 1.dp
                ) {
                    Text(
                        text = "بِسْمِ ٱللَّٰهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        color = page.primaryColor,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                // Center Illuminated Quran Emblem
                Box(
                    modifier = Modifier.size(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(2.dp, page.accentColor.copy(alpha = 0.45f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(76.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            page.primaryColor.copy(alpha = 0.08f),
                                            page.accentColor.copy(alpha = 0.12f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = page.primaryColor,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }

                // Ayah Showcase Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = page.primaryColor.copy(alpha = 0.1f),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "١",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = page.primaryColor
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Surah Al-Fatihah",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF1E293B)
                                )
                                Text(
                                    text = "The Opening • 7 Verses",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }

                        Text(
                            text = "سُورَةُ الفَاتِحَة",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif,
                            color = page.primaryColor
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// SLIDE 2 SHOWCASE: EXPLORE & THEMATIC SEARCH
// -------------------------------------------------------------
@Composable
private fun QuranExploreShowcase(page: OnboardingPageData) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = RoundedCornerShape(24.dp),
        color = page.cardBgColor,
        border = BorderStroke(1.dp, page.primaryColor.copy(alpha = 0.18f)),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Mock Search Bar
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, page.primaryColor.copy(alpha = 0.25f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = page.primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Search Surah, Ayah, or Topic...",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8),
                        fontWeight = FontWeight.Normal
                    )
                }
            }

            // Quick Topic Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Al-Kahf", "Ayat Al-Kursi", "Juz 'Amma").forEach { topic ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                    ) {
                        Text(
                            text = topic,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = page.primaryColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Featured Surah Item Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = page.primaryColor,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "18",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "Al-Kahf (The Cave)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = Color(0xFF1E293B)
                            )
                            Text(
                                text = "110 Verses • Makki • Revelation #69",
                                fontSize = 10.5.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }

                    Text(
                        text = "الكهف",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        color = page.primaryColor
                    )
                }
            }

            // Juz & Thematic Info Footer Banner
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = page.primaryColor.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = page.primaryColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Full Index: 30 Juz • 114 Surahs • 6,236 Ayahs",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = page.primaryColor
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// SLIDE 3 SHOWCASE: PRAYER TIMES & ADHAN
// -------------------------------------------------------------
@Composable
private fun PrayerTimesShowcase(page: OnboardingPageData) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = RoundedCornerShape(24.dp),
        color = page.cardBgColor,
        border = BorderStroke(1.dp, page.primaryColor.copy(alpha = 0.18f)),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Next Prayer Banner Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, page.primaryColor.copy(alpha = 0.2f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF16A34A))
                            )
                            Text(
                                text = "NEXT PRAYER: ASR",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = page.primaryColor,
                                letterSpacing = 0.8.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "03:45 PM",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1E293B)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = page.primaryColor.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = "In 24 mins",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = page.primaryColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // 5 Daily Prayers Preview Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(
                    Pair("Fajr", "05:12"),
                    Pair("Dhuhr", "12:30"),
                    Pair("Asr", "15:45"),
                    Pair("Maghrib", "18:15"),
                    Pair("Isha", "19:40")
                ).forEach { (name, time) ->
                    val isCurrent = name == "Asr"
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCurrent) page.primaryColor else Color.White,
                        border = BorderStroke(1.dp, if (isCurrent) page.primaryColor else Color(0xFFE2E8F0)),
                        modifier = Modifier.width(52.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = name,
                                fontSize = 10.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCurrent) Color.White else Color(0xFF64748B)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = time,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCurrent) Color.White.copy(alpha = 0.9f) else Color(0xFF1E293B)
                            )
                        }
                    }
                }
            }

            // Features Dual Badge: Adhan & Qibla
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = page.primaryColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Adhan Alerts",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Navigation,
                            contentDescription = null,
                            tint = page.primaryColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Qibla Direction",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// SLIDE 4 SHOWCASE: PERSONAL STUDY & DESK
// -------------------------------------------------------------
@Composable
private fun PersonalStudyShowcase(page: OnboardingPageData) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        shape = RoundedCornerShape(24.dp),
        color = page.cardBgColor,
        border = BorderStroke(1.dp, page.primaryColor.copy(alpha = 0.18f)),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Streak Header Bar
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(1.dp, page.primaryColor.copy(alpha = 0.2f)),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "7-Day Reading Streak!",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                    }
                    Text(
                        text = "Active 🔥",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = page.primaryColor
                    )
                }
            }

            // Inspiring Reflection Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = page.primaryColor.copy(alpha = 0.1f)
                        ) {
                            Text(
                                text = "Surah Ash-Sharh (94:6)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = page.primaryColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = null,
                            tint = page.primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        color = Color(0xFF1E293B),
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "\"Indeed, with hardship comes ease.\"",
                        fontSize = 11.sp,
                        color = Color(0xFF475569),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Note Saved Tag Banner
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = page.primaryColor.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = null,
                        tint = page.primaryColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Personal notes & bookmarks synced offline",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = page.primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// ISLAMIC GEOMETRIC BACKGROUND WATERMARK
// -------------------------------------------------------------
@Composable
private fun IslamicGeometricBackground(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val patternColor = accentColor.copy(alpha = 0.045f)
        val stroke = Stroke(width = 1.2f)

        // Draw soft ambient radial glow at the top center
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(width * 0.5f, height * 0.2f),
                radius = width * 0.6f
            )
        )

        // Draw ornamental concentric rings & 8-point Islamic star motif in background
        val centerX = width * 0.5f
        val centerY = height * 0.28f
        val starRadius = width * 0.32f

        drawCircle(
            color = patternColor,
            radius = starRadius * 1.25f,
            center = Offset(centerX, centerY),
            style = stroke
        )
        drawCircle(
            color = patternColor,
            radius = starRadius,
            center = Offset(centerX, centerY),
            style = stroke
        )

        // Draw 8-point Islamic star paths
        val path1 = Path().apply {
            val s = starRadius * 0.9f
            moveTo(centerX, centerY - s)
            lineTo(centerX + s, centerY)
            lineTo(centerX, centerY + s)
            lineTo(centerX - s, centerY)
            close()
        }
        drawPath(path1, color = patternColor, style = stroke)

        val path2 = Path().apply {
            val d = starRadius * 0.9f * 0.7071f
            moveTo(centerX - d, centerY - d)
            lineTo(centerX + d, centerY - d)
            lineTo(centerX + d, centerY + d)
            lineTo(centerX - d, centerY + d)
            close()
        }
        drawPath(path2, color = patternColor, style = stroke)
    }
}
